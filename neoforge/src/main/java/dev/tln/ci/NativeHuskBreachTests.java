package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDestroyBlockEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeHuskBreachTests {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockPos START = new BlockPos(0, 1, 2);
    private static final BlockPos WALL = new BlockPos(2, 1, 2);
    private static final BlockPos END = new BlockPos(4, 1, 2);

    private record Scene(Mob source, Mob target, NativeSkills skills) {
        void begin() { skills.consider(source, CombatBootstrap.ROLES, -source.getUUID().hashCode()); }
    }

    @GameTest(template = "smoke", timeoutTicks = 140)
    public static void nativeHuskBreachOpening(GameTestHelper h) {
        var scene = scene(h);
        var source = scene.source();
        var original = source.position();
        var tool = source.getMainHandItem();
        int damage = tool.getDamageValue();
        long start = h.getLevel().getGameTime();
        var wall = h.absolutePos(WALL);
        scene.begin();
        var goal = installed(source);
        h.startSequence().thenExecuteAfter(12, () -> {
            h.assertBlockPresent(Blocks.COBBLESTONE_WALL, WALL);
            h.assertTrue(goal.isRunning() && source.isAggressive() && source.distanceToSqr(original) < .04,
                    "the husk alternates its axe and pickaxe during a stationary pry windup");
        }).thenWaitUntil(() -> h.assertBlockPresent(Blocks.AIR, WALL))
                .thenExecute(() -> {
                    h.assertTrue(h.getLevel().getGameTime() >= start + NativeHuskBreach.WINDUP && goal.isRunning()
                                    && !source.isAggressive(), "the approved barricade opens only after its windup");
                    h.assertTrue(source.getMainHandItem() == tool && tool.getDamageValue() == damage + 1,
                            "the original pickaxe wears once after a successful pry");
                    h.assertTrue(source.getOffhandItem().is(ItemTags.AXES), "the husk retains its registry offhand axe");
                    h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(wall).inflate(1)).isEmpty(),
                            "a cleared barricade never drops loot");
                }).thenWaitUntil(() -> h.assertTrue(source.getX() > wall.getX() + .8,
                        "vanilla navigation uses the gap after the approved barrier is cleared"))
                .thenExecute(() -> pass("nativeHuskBreachOpening")).thenSucceed();
    }

    @GameTest(template = "smoke", timeoutTicks = 75)
    public static void nativeHuskBreachProtection(GameTestHelper h) {
        var scene = scene(h);
        int wear = scene.source().getMainHandItem().getDamageValue();
        var count = new AtomicInteger();
        var wall = h.absolutePos(WALL);
        Consumer<LivingDestroyBlockEvent> veto = event -> {
            if (event.getEntity() == scene.source() && wall.equals(event.getPos())) {
                count.incrementAndGet();
                event.setCanceled(true);
            }
        };
        scene.begin();
        h.startSequence().thenExecuteAfter(6, () -> NeoForge.EVENT_BUS.addListener(LivingDestroyBlockEvent.class, veto))
                .thenExecuteAfter(NativeHuskBreach.WINDUP, () -> {
                    NeoForge.EVENT_BUS.unregister(veto);
                    h.assertBlockPresent(Blocks.COBBLESTONE_WALL, WALL);
                    h.assertTrue(count.get() == 1 && scene.source().getMainHandItem().getDamageValue() == wear,
                            "a real NeoForge protection veto preserves the wall and both tools");
                    pass("nativeHuskBreachProtection");
                }).thenSucceed();
    }

    @GameTest(template = "smoke", timeoutTicks = 75)
    public static void nativeHuskBreachReplacement(GameTestHelper h) {
        var scene = scene(h);
        var wall = h.absolutePos(WALL);
        int wear = scene.source().getMainHandItem().getDamageValue();
        var count = new AtomicInteger();
        Consumer<LivingDestroyBlockEvent> replace = event -> {
            if (event.getEntity() == scene.source() && wall.equals(event.getPos())) {
                count.incrementAndGet();
                h.setBlock(WALL, Blocks.CHEST);
            }
        };
        scene.begin();
        h.startSequence().thenExecuteAfter(6, () -> NeoForge.EVENT_BUS.addListener(LivingDestroyBlockEvent.class, replace))
                .thenExecuteAfter(NativeHuskBreach.WINDUP, () -> {
                    NeoForge.EVENT_BUS.unregister(replace);
                    h.assertBlockPresent(Blocks.CHEST, WALL);
                    h.assertTrue(count.get() == 1 && scene.source().getMainHandItem().getDamageValue() == wear,
                            "a callback replacement survives and cannot consume either tool");
                    pass("nativeHuskBreachReplacement");
                }).thenSucceed();
    }

    @GameTest(template = "smoke", timeoutTicks = 75)
    public static void nativeHuskBreachInterrupt(GameTestHelper h) {
        var scene = scene(h);
        long start = h.getLevel().getGameTime();
        scene.begin();
        var goal = installed(scene.source());
        h.startSequence().thenExecuteAfter(8, () -> {
            h.assertTrue(goal.isRunning() && scene.source().isAggressive(), "damage arrives during the two-tool windup");
            Consumer<LivingDamageEvent.Post> interrupt = event -> {
                if (event.getEntity() == scene.source() && event.getNewDamage() > 0) scene.skills().interrupt(scene.source());
            };
            NeoForge.EVENT_BUS.addListener(LivingDamageEvent.Post.class, interrupt);
            try {
                h.assertTrue(scene.source().hurt(h.getLevel().damageSources().generic(), 1), "real incoming damage");
            } finally {
                NeoForge.EVENT_BUS.unregister(interrupt);
            }
            var restored = EntityType.HUSK.create(h.getLevel());
            restored.load(scene.source().saveWithoutId(new CompoundTag()));
            h.assertTrue(!scene.source().isAggressive()
                            && restored.getPersistentData().getLong(NativeSkills.NEXT) == start + NativeHuskBreach.COOLDOWN,
                    "interruption releases the pose and persisted cooldown survives entity reload");
        }).thenExecuteAfter(NativeHuskBreach.WINDUP, () -> {
            h.assertBlockPresent(Blocks.COBBLESTONE_WALL, WALL);
            h.assertTrue(!goal.isRunning(), "recovery releases the goal after interruption");
            pass("nativeHuskBreachInterrupt");
        }).thenSucceed();
    }

    @GameTest(template = "smoke")
    public static void nativeHuskBreachRules(GameTestHelper h) {
        var scene = scene(h);
        var source = scene.source();
        var target = scene.target();
        var level = h.getLevel();
        var defaultTag = new NativeHuskBreach(source, level, (world, pos) -> true,
                state -> state.is(NativeZombieBreach.BARRICADES));
        h.assertTrue(!defaultTag.offer(target), "the shipped empty tag keeps block destruction disabled");
        var checked = new NativeHuskBreach(source, level, (world, pos) -> true, NativeHuskBreachTests::testBarricade);
        var gamerule = level.getGameRules().getRule(GameRules.RULE_MOBGRIEFING);
        boolean original = gamerule.get();
        gamerule.set(false, level.getServer());
        try {
            h.assertTrue(!checked.offer(target), "an explicit barrier allowlist cannot bypass mobGriefing=false");
        } finally {
            gamerule.set(original, level.getServer());
        }
        var tool = source.getOffhandItem();
        source.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        h.assertTrue(!checked.offer(target), "the role must retain its offhand axe");
        source.setItemSlot(EquipmentSlot.OFFHAND, tool);
        var pick = source.getMainHandItem();
        source.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        h.assertTrue(!checked.offer(target), "the role must retain its main-hand pickaxe");
        source.setItemSlot(EquipmentSlot.MAINHAND, pick);
        var deniedRegion = new NativeHuskBreach(source, level,
                (world, pos) -> !pos.equals(h.absolutePos(WALL)), NativeHuskBreachTests::testBarricade);
        h.assertTrue(!deniedRegion.offer(target), "a region policy can reject the target barricade");
        var ally = h.spawnWithNoFreeWill(EntityType.SKELETON, END);
        source.setTarget(ally);
        h.assertTrue(!checked.offer(ally), "the same undead faction cannot trigger a breach");
        source.setTarget(target);
        var origin = target.position();
        target.setPos(origin.x, origin.y + 2, origin.z);
        h.assertTrue(!checked.offer(target), "a target above the allowed vertical band cannot trigger a breach");
        target.setPos(origin.x, origin.y, origin.z);
        h.setBlock(WALL, Blocks.CHEST);
        var overbroad = new NativeHuskBreach(source, level, (world, pos) -> true, state -> true);
        h.assertTrue(!overbroad.offer(target), "even an overbroad map tag cannot permit a container");
        h.succeed();
        pass("nativeHuskBreachRules");
    }

    @GameTest(template = "smoke")
    public static void nativeHuskBreachDetour(GameTestHelper h) {
        var scene = scene(h);
        for (int x = 1; x <= 3; x++) {
            h.setBlock(new BlockPos(x, 1, 1), Blocks.AIR);
            h.setBlock(new BlockPos(x, 2, 1), Blocks.AIR);
        }
        var path = scene.source().getNavigation().createPath(scene.target(), 0);
        h.assertTrue(path != null && path.canReach(), "a real route around the approved barricade exists");
        scene.begin();
        h.assertTrue(scene.source().goalSelector.getAvailableGoals().stream().noneMatch(g -> g.getGoal() instanceof NativeHuskBreach),
                "the desert breacher does not damage a barrier when vanilla has a reachable detour");
        h.assertBlockPresent(Blocks.COBBLESTONE_WALL, WALL);
        h.succeed();
        pass("nativeHuskBreachDetour");
    }

    private static Scene scene(GameTestHelper h) {
        clearFloor(h);
        h.setBlock(WALL, Blocks.COBBLESTONE_WALL);
        var source = h.spawn(EntityType.HUSK, START);
        var target = h.spawnWithNoFreeWill(EntityType.VILLAGER, END);
        source.setBaby(false);
        source.goalSelector.removeAllGoals(goal -> !(goal instanceof MeleeAttackGoal));
        source.targetSelector.removeAllGoals(goal -> true);
        place(h, source, START);
        place(h, target, END);
        var species = CombatBootstrap.ROLES.species("minecraft:husk").orElseThrow();
        var state = new MobState(species.id(), "breach", 0, 3, Optional.empty(), false);
        state.write(source.getPersistentData());
        h.assertTrue(NativeEquipment.applyOnce(source, state, species)
                        && source.getMainHandItem().is(ItemTags.PICKAXES) && source.getOffhandItem().is(ItemTags.AXES),
                "the registry equips the husk's real pickaxe and offhand axe");
        source.setTarget(target);
        return new Scene(source, target, new NativeSkills((level, pos) -> true, NativeHuskBreachTests::testBarricade));
    }

    private static boolean testBarricade(BlockState state) { return state.is(Blocks.COBBLESTONE_WALL); }

    private static void clearFloor(GameTestHelper h) {
        for (int x = -1; x <= 5; x++) for (int z = 0; z <= 4; z++) {
            set(h, new BlockPos(x, 0, z), Blocks.STONE);
            var sides = x == -1 || x == 5 || z == 1 || z == 3 ? Blocks.STONE : Blocks.AIR;
            set(h, new BlockPos(x, 1, z), sides);
            set(h, new BlockPos(x, 2, z), sides);
            set(h, new BlockPos(x, 3, z), Blocks.STONE);
        }
    }

    private static void set(GameTestHelper h, BlockPos pos, Block block) {
        h.getLevel().setBlockAndUpdate(h.absolutePos(pos), block.defaultBlockState());
    }

    private static void place(GameTestHelper h, Mob mob, BlockPos pos) {
        var at = h.absolutePos(pos);
        mob.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        mob.setOnGround(true);
    }

    private static WrappedGoal installed(Mob source) {
        return source.goalSelector.getAvailableGoals().stream().filter(g -> g.getGoal() instanceof NativeHuskBreach)
                .findFirst().orElseThrow(() -> new AssertionError("husk breach goal was not installed"));
    }

    private static void pass(String name) { LOGGER.info("TLN_GAMETEST_PASS {}", name); }
}

