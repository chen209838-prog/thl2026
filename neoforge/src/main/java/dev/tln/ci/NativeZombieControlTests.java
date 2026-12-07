package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;

import java.util.Optional;
import java.util.function.Consumer;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeZombieControlTests {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockPos START = new BlockPos(0, 1, 2);
    private static final BlockPos END = new BlockPos(4, 1, 2);

    private record Scene(Mob source, Mob target, NativeSkills skills) {
        void begin() { skills.consider(source, CombatBootstrap.ROLES, -source.getUUID().hashCode()); }
    }

    @GameTest(template = "smoke", timeoutTicks = 60)
    public static void nativeZombieControlHit(GameTestHelper h) {
        var scene = scene(h);
        var source = scene.source();
        var target = scene.target();
        var origin = source.position();
        var targetOrigin = target.position();
        float health = target.getHealth();
        long now = h.getLevel().getGameTime();
        scene.begin();
        var goal = installed(source);
        h.startSequence().thenExecuteAfter(7, () -> {
            h.assertTrue(goal.isRunning() && source.isAggressive(), "the target is lined up during an exclusive windup");
            h.assertTrue(source.distanceToSqr(origin) < .04 && !slowed(target) && !source.swinging, "no motion or effect during windup");
        }).thenWaitUntil(() -> h.assertTrue(slowed(target), "the chain ray lands on the target"))
                .thenExecute(() -> {
                    h.assertTrue(goal.isRunning() && source.swinging && !source.isAggressive() && source.getNavigation().isDone(),
                            "one main-hand swing is followed by stationary recovery");
                    h.assertTrue(target.getHealth() == health && target.getPersistentData().getLong(NativeSkills.CONTROL) > now,
                            "the chain applies control, consumes its shared protection window, and leaves health intact");
                    h.assertTrue(!scene.skills().begin(source, target, "pull", 0), "the chain cannot be queued during recovery");
                }).thenExecuteAfter(5, () -> {
                    h.assertTrue(target.position().distanceTo(origin) < targetOrigin.distanceTo(origin) - .2,
                            "the pull produces real movement toward the controller");
                    h.assertTrue(goal.isRunning() && source.distanceToSqr(origin) < .04,
                            "the ordinary melee goal remains suspended in recovery");
                }).thenExecute(() -> pass("nativeZombieControlHit")).thenSucceed();
    }

    @GameTest(template = "smoke", timeoutTicks = 45)
    public static void nativeZombieControlDodge(GameTestHelper h) {
        var scene = scene(h);
        scene.begin();
        h.startSequence().thenExecuteAfter(5, () -> place(h, scene.target(), new BlockPos(4, 1, 4)))
                .thenWaitUntil(() -> h.assertTrue(scene.source().swinging, "the zombie throws down the original line"))
                .thenExecute(() -> {
                    h.assertTrue(!slowed(scene.target()), "a sidestep dodges the chain while still within normal range and sight");
                    pass("nativeZombieControlDodge");
                }).thenSucceed();
    }

    @GameTest(template = "smoke", timeoutTicks = 45)
    public static void nativeZombieControlCover(GameTestHelper h) {
        var scene = scene(h);
        var ally = h.spawnWithNoFreeWill(EntityType.SKELETON, new BlockPos(2, 1, 2));
        place(h, ally, new BlockPos(2, 1, 2));
        float health = ally.getHealth();
        scene.begin();
        h.startSequence().thenWaitUntil(() -> h.assertTrue(scene.source().swinging, "the throw is released along an occupied line"))
                .thenExecute(() -> {
                    h.assertTrue(!slowed(scene.target()) && !slowed(ally) && ally.getHealth() == health,
                            "an ally's hitbox blocks the chain without friendly damage or control");
                    pass("nativeZombieControlCover");
                }).thenSucceed();
    }

    @GameTest(template = "smoke", timeoutTicks = 45)
    public static void nativeZombieControlWall(GameTestHelper h) {
        var scene = scene(h);
        scene.begin();
        h.startSequence().thenExecuteAfter(6, () -> {
            h.assertTrue(installed(scene.source()).isRunning() && scene.source().isAggressive(),
                    "the chain winds up before a wall is placed");
            h.setBlock(new BlockPos(2, 2, 2), Blocks.STONE);
        }).thenExecuteAfter(NativeZombieControl.WINDUP, () -> {
            h.assertTrue(!slowed(scene.target()) && !scene.source().isAggressive(), "solid cover stops the control before release");
            pass("nativeZombieControlWall");
        }).thenSucceed();
    }

    @GameTest(template = "smoke", timeoutTicks = 45)
    public static void nativeZombieControlGap(GameTestHelper h) {
        var scene = scene(h);
        var position = scene.target().position();
        h.setBlock(new BlockPos(3, 0, 2), Blocks.AIR);
        scene.begin();
        h.startSequence().thenWaitUntil(() -> h.assertTrue(slowed(scene.target()), "the chain can reach past a floor gap"))
                .thenExecuteAfter(5, () -> {
                    h.assertTrue(scene.target().distanceToSqr(position) < .01, "the pull is withheld when the floor is unsafe");
                    pass("nativeZombieControlGap");
                }).thenSucceed();
    }

    @GameTest(template = "smoke", timeoutTicks = 65)
    public static void nativeZombieControlIce(GameTestHelper h) {
        var scene = scene(h);
        var target = scene.target();
        var start = target.position();
        h.setBlock(new BlockPos(4, 0, 2), Blocks.BLUE_ICE);
        h.setBlock(new BlockPos(3, 0, 2), Blocks.BLUE_ICE);
        h.setBlock(new BlockPos(2, 0, 2), Blocks.AIR);
        scene.begin();
        h.startSequence().thenWaitUntil(() -> h.assertTrue(slowed(target), "the chain hits on blue ice"))
                .thenExecute(() -> scene.source().setTarget(null))
                .thenExecuteAfter(30, () -> {
                    double distance = target.position().distanceTo(start);
                    h.assertTrue(distance > .2 && distance <= 1.2, "a real tug on blue ice stays inside the checked floor");
                    pass("nativeZombieControlIce");
                }).thenSucceed();
    }

    @GameTest(template = "smoke", timeoutTicks = 55)
    public static void nativeZombieControlInterrupt(GameTestHelper h) {
        var scene = scene(h);
        var source = scene.source();
        var target = scene.target();
        var skills = scene.skills();
        var ally = h.spawnWithNoFreeWill(EntityType.SKELETON, new BlockPos(4, 1, 0));
        place(h, ally, new BlockPos(4, 1, 0));
        source.setTarget(ally);
        h.assertTrue(!skills.begin(source, ally, "pull", 0), "an ally is not an eligible target");
        source.setTarget(target);
        place(h, target, END.above(2));
        h.assertTrue(!skills.begin(source, target, "pull", 0), "a two-block height gap prevents the throw");
        place(h, target, END);
        var chain = source.getMainHandItem();
        source.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        h.assertTrue(!skills.begin(source, target, "pull", 0), "the profession requires its actual chain");
        source.setItemSlot(EquipmentSlot.MAINHAND, chain);
        long now = h.getLevel().getGameTime();
        target.getPersistentData().putLong(NativeSkills.CONTROL, now + 20);
        h.assertTrue(!skills.begin(source, target, "pull", 0), "recently controlled targets cannot be chained again");
        target.getPersistentData().remove(NativeSkills.CONTROL);
        scene.begin();
        h.startSequence().thenExecuteAfter(5, () -> {
            h.assertTrue(source.isAggressive(), "interrupt a running windup");
            Consumer<LivingDamageEvent.Post> interrupt = event -> {
                if (event.getEntity() == source && event.getNewDamage() > 0) skills.interrupt(source);
            };
            NeoForge.EVENT_BUS.addListener(LivingDamageEvent.Post.class, interrupt);
            try {
                h.assertTrue(source.hurt(h.getLevel().damageSources().generic(), 1), "real incoming damage");
            } finally {
                NeoForge.EVENT_BUS.unregister(interrupt);
            }
            h.assertTrue(!source.isAggressive() && installed(source).isRunning(), "the hit cancels windup and leaves recovery");
            var loaded = EntityType.ZOMBIE.create(h.getLevel());
            loaded.load(source.saveWithoutId(new CompoundTag()));
            h.assertTrue(loaded.getPersistentData().getLong(NativeSkills.NEXT) == now + NativeZombieControl.COOLDOWN,
                    "saving and restoring the entity preserves the spent cooldown");
        }).thenExecuteAfter(NativeZombieControl.WINDUP, () -> {
            h.assertTrue(!slowed(target), "the cancelled throw has no later impact");
            pass("nativeZombieControlInterrupt");
        }).thenSucceed();
    }

    @GameTest(template = "smoke")
    public static void nativeZombieControlLegacyPull(GameTestHelper h) {
        clearFloor(h);
        var source = h.spawnWithNoFreeWill(EntityType.ZOMBIE_VILLAGER, START);
        var goal = new BlockPos(2, 1, 2);
        var target = h.spawnWithNoFreeWill(EntityType.VILLAGER, goal);
        place(h, source, START);
        place(h, target, goal);
        equip(h, source, "minecraft:zombie_villager");
        source.setTarget(target);
        var skills = new NativeSkills();
        int pulse = -source.getUUID().hashCode();
        skills.consider(source, CombatBootstrap.ROLES, pulse);
        skills.tick(pulse + 20);
        h.assertTrue(slowed(target) && source.goalSelector.getAvailableGoals().stream()
                .noneMatch(g -> g.getGoal() instanceof NativeZombieControl), "another species retains the shared pull at two blocks");
        h.succeed();
        pass("nativeZombieControlLegacyPull");
    }

    private static Scene scene(GameTestHelper h) {
        clearFloor(h);
        var source = h.spawn(EntityType.ZOMBIE, START);
        var target = h.spawnWithNoFreeWill(EntityType.VILLAGER, END);
        source.setBaby(false);
        source.goalSelector.removeAllGoals(goal -> !(goal instanceof MeleeAttackGoal));
        source.targetSelector.removeAllGoals(goal -> true);
        place(h, source, START);
        place(h, target, END);
        equip(h, source, "minecraft:zombie");
        source.setTarget(target);
        return new Scene(source, target, new NativeSkills());
    }

    private static void equip(GameTestHelper h, Mob mob, String speciesId) {
        var species = CombatBootstrap.ROLES.species(speciesId).orElseThrow();
        var state = new MobState(speciesId, "control", 0, 3, Optional.empty(), false);
        state.write(mob.getPersistentData());
        h.assertTrue(NativeEquipment.applyOnce(mob, state, species) && mob.getMainHandItem().is(Items.CHAIN)
                && mob.getOffhandItem().is(Items.LEAD), "the registry equips the controller's chain and lead");
    }

    private static void clearFloor(GameTestHelper h) {
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                h.setBlock(new BlockPos(x, 1, z), Blocks.AIR);
                h.setBlock(new BlockPos(x, 2, z), Blocks.AIR);
                h.getLevel().setBlockAndUpdate(h.absolutePos(new BlockPos(x, 3, z)), Blocks.STONE.defaultBlockState());
            }
        }
    }

    private static void place(GameTestHelper h, Mob mob, BlockPos pos) {
        var at = h.absolutePos(pos);
        mob.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        mob.setOnGround(true);
    }

    private static WrappedGoal installed(Mob source) {
        return source.goalSelector.getAvailableGoals().stream().filter(g -> g.getGoal() instanceof NativeZombieControl)
                .findFirst().orElseThrow(() -> new AssertionError("control goal was not installed"));
    }

    private static boolean slowed(Mob target) { return target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN); }
    private static void pass(String name) { LOGGER.info("TLN_GAMETEST_PASS {}", name); }
}
