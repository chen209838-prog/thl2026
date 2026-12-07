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
public final class NativeZombieBreachTests {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockPos START = new BlockPos(0, 1, 2);
    private static final BlockPos WALL = new BlockPos(2, 1, 2);
    private static final BlockPos END = new BlockPos(4, 1, 2);

    private record Scene(Mob source, Mob target, NativeSkills skills) {
        void begin() { skills.consider(source, CombatBootstrap.ROLES, -source.getUUID().hashCode()); }
    }

    @GameTest(template = "smoke", timeoutTicks = 120)
    public static void nativeZombieBreachOpening(GameTestHelper h) {
        var scene = scene(h);
        var source = scene.source();
        var original = source.position();
        var tool = source.getMainHandItem();
        int damage = tool.getDamageValue();
        long start = h.getLevel().getGameTime();
        var wall = h.absolutePos(WALL);
        scene.begin();
        var goal = installed(source);
        h.startSequence().thenExecuteAfter(10, () -> {
            h.assertBlockPresent(Blocks.COBBLESTONE_WALL, WALL);
            h.assertTrue(goal.isRunning() && source.isAggressive() && source.distanceToSqr(original) < .04,
                    "the breacher mines from a stationary windup before removing anything");
        }).thenWaitUntil(() -> h.assertBlockPresent(Blocks.AIR, WALL))
                .thenExecute(() -> {
                    h.assertTrue(h.getLevel().getGameTime() >= start + NativeZombieBreach.WINDUP && goal.isRunning()
                                    && !source.isAggressive(), "the barricade opens at the end of windup and starts recovery");
                    h.assertBlockPresent(Blocks.STONE, WALL.north());
                    h.assertBlockPresent(Blocks.STONE, WALL.south());
                    h.assertTrue(source.getMainHandItem() == tool && tool.getDamageValue() == damage + 1,
                            "successful mining wears the original tool once");
                    h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(wall).inflate(1)).isEmpty(),
                            "the removed barricade does not drop items");
                }).thenWaitUntil(() -> h.assertTrue(source.getX() > wall.getX() + .8,
                        "ordinary pathfinding carries the zombie through the opened gap"))
                .thenExecute(() -> pass("nativeZombieBreachOpening")).thenSucceed();
    }

    @GameTest(template = "smoke", timeoutTicks = 65)
    public static void nativeZombieBreachProtection(GameTestHelper h) {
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
        h.startSequence().thenExecuteAfter(6, () -> {
            h.assertTrue(installed(scene.source()).isRunning() && scene.source().isAggressive(), "a protection listener can join during windup");
            NeoForge.EVENT_BUS.addListener(LivingDestroyBlockEvent.class, veto);
        }).thenExecuteAfter(NativeZombieBreach.WINDUP, () -> {
            NeoForge.EVENT_BUS.unregister(veto);
            h.assertBlockPresent(Blocks.COBBLESTONE_WALL, WALL);
            h.assertTrue(count.get() == 1 && scene.source().getMainHandItem().getDamageValue() == wear,
                    "a real NeoForge veto preserves the block and tool");
            pass("nativeZombieBreachProtection");
        }).thenSucceed();
    }

    @GameTest(template = "smoke", timeoutTicks = 65)
    public static void nativeZombieBreachReplacement(GameTestHelper h) {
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
                .thenExecuteAfter(NativeZombieBreach.WINDUP, () -> {
                    NeoForge.EVENT_BUS.unregister(replace);
                    h.assertBlockPresent(Blocks.CHEST, WALL);
                    h.assertTrue(count.get() == 1 && scene.source().getMainHandItem().getDamageValue() == wear,
                            "an event callback's replacement block survives the original mining action");
                    pass("nativeZombieBreachReplacement");
                }).thenSucceed();
    }

    @GameTest(template = "smoke", timeoutTicks = 65)
    public static void nativeZombieBreachInterrupt(GameTestHelper h) {
        var scene = scene(h);
        long start = h.getLevel().getGameTime();
        scene.begin();
        var goal = installed(scene.source());
        h.startSequence().thenExecuteAfter(8, () -> {
            h.assertTrue(goal.isRunning() && scene.source().isAggressive(), "damage arrives during active mining");
            Consumer<LivingDamageEvent.Post> interrupt = event -> {
                if (event.getEntity() == scene.source() && event.getNewDamage() > 0) scene.skills().interrupt(scene.source());
            };
            NeoForge.EVENT_BUS.addListener(LivingDamageEvent.Post.class, interrupt);
            try {
                h.assertTrue(scene.source().hurt(h.getLevel().damageSources().generic(), 1), "real incoming damage");
            } finally {
                NeoForge.EVENT_BUS.unregister(interrupt);
            }
            var restored = EntityType.ZOMBIE.create(h.getLevel());
            restored.load(scene.source().saveWithoutId(new CompoundTag()));
            h.assertTrue(!scene.source().isAggressive()
                            && restored.getPersistentData().getLong(NativeSkills.NEXT) == start + NativeZombieBreach.COOLDOWN,
                    "interruption lowers the pose and preserves the spent cooldown after reload");
        }).thenExecuteAfter(NativeZombieBreach.WINDUP, () -> {
            h.assertBlockPresent(Blocks.COBBLESTONE_WALL, WALL);
            h.assertTrue(!goal.isRunning(), "recovery releases goal controls after an interruption");
            pass("nativeZombieBreachInterrupt");
        }).thenSucceed();
    }

    @GameTest(template = "smoke")
    public static void nativeZombieBreachRules(GameTestHelper h) {
        var scene = scene(h);
        var source = scene.source();
        var target = scene.target();
        var level = h.getLevel();
        var defaultTag = new NativeZombieBreach(source, level, (world, pos) -> true, state -> state.is(NativeZombieBreach.BARRICADES));
        h.assertTrue(!defaultTag.offer(target), "the shipped tag leaves world destruction disabled");
        var checked = new NativeZombieBreach(source, level, (world, pos) -> true, NativeZombieBreachTests::testBarricade);
        var gamerule = level.getGameRules().getRule(GameRules.RULE_MOBGRIEFING);
        boolean original = gamerule.get();
        gamerule.set(false, level.getServer());
        try {
            h.assertTrue(!checked.offer(target), "the allowlist cannot bypass disabled mobGriefing");
        } finally {
            gamerule.set(original, level.getServer());
        }
        var deniedRegion = new NativeZombieBreach(source, level, (world, pos) -> !pos.equals(h.absolutePos(WALL)),
                NativeZombieBreachTests::testBarricade);
        h.assertTrue(!deniedRegion.offer(target), "blocked region rejects mining even with an allowlisted wall");
        var tool = source.getMainHandItem();
        source.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        h.assertTrue(!checked.offer(target), "an empty main hand cannot mine");
        source.setItemSlot(EquipmentSlot.MAINHAND, tool);
        var ally = h.spawnWithNoFreeWill(EntityType.SKELETON, END);
        source.setTarget(ally);
        h.assertTrue(!checked.offer(ally), "the same faction cannot trigger a breach");
        source.setTarget(target);
        place(h, target, END.above(2));
        h.assertTrue(!checked.offer(target), "an opponent two blocks higher cannot trigger a breach");
        place(h, target, END);
        h.setBlock(WALL, Blocks.CHEST);
        var overbroadTag = new NativeZombieBreach(source, level, (world, pos) -> true, state -> true);
        h.assertTrue(!overbroadTag.offer(target), "an overbroad tag cannot allow a container");
        h.succeed();
        pass("nativeZombieBreachRules");
    }

    @GameTest(template = "smoke")
    public static void nativeZombieBreachDetour(GameTestHelper h) {
        var scene = scene(h);
        for (int x = 1; x <= 3; x++) {
            h.setBlock(new BlockPos(x, 1, 1), Blocks.AIR);
            h.setBlock(new BlockPos(x, 2, 1), Blocks.AIR);
        }
        var path = scene.source().getNavigation().createPath(scene.target(), 0);
        h.assertTrue(path != null && path.canReach(), "a real route around the barricade exists");
        scene.begin();
        h.assertTrue(scene.source().goalSelector.getAvailableGoals().stream().noneMatch(g -> g.getGoal() instanceof NativeZombieBreach),
                "reachable detours prevent a destruction goal");
        h.assertBlockPresent(Blocks.COBBLESTONE_WALL, WALL);
        h.succeed();
        pass("nativeZombieBreachDetour");
    }

    private static Scene scene(GameTestHelper h) {
        clearFloor(h);
        h.setBlock(WALL, Blocks.COBBLESTONE_WALL);
        var source = h.spawn(EntityType.ZOMBIE, START);
        var target = h.spawnWithNoFreeWill(EntityType.VILLAGER, END);
        source.setBaby(false);
        source.goalSelector.removeAllGoals(goal -> !(goal instanceof MeleeAttackGoal));
        source.targetSelector.removeAllGoals(goal -> true);
        place(h, source, START);
        place(h, target, END);
        var species = CombatBootstrap.ROLES.species("minecraft:zombie").orElseThrow();
        var state = new MobState(species.id(), "breach", 0, 3, Optional.empty(), false);
        state.write(source.getPersistentData());
        h.assertTrue(NativeEquipment.applyOnce(source, state, species) && source.getMainHandItem().is(ItemTags.PICKAXES),
                "the registry equips the breacher's actual pickaxe");
        source.setTarget(target);
        // Substitute the region and the opt-in tag only. Real paths, rules and protection hooks run in every fixture.
        return new Scene(source, target, new NativeSkills((level, pos) -> true, NativeZombieBreachTests::testBarricade));
    }

    private static boolean testBarricade(BlockState state) { return state.is(Blocks.COBBLESTONE_WALL); }

    private static void clearFloor(GameTestHelper h) {
        for (int x = -1; x <= 5; x++) {
            for (int z = 0; z <= 4; z++) {
                set(h, new BlockPos(x, 0, z), Blocks.STONE);
                var sides = x == -1 || x == 5 || z == 1 || z == 3 ? Blocks.STONE : Blocks.AIR;
                set(h, new BlockPos(x, 1, z), sides);
                set(h, new BlockPos(x, 2, z), sides);
                set(h, new BlockPos(x, 3, z), Blocks.STONE);
            }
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
        return source.goalSelector.getAvailableGoals().stream().filter(g -> g.getGoal() instanceof NativeZombieBreach)
                .findFirst().orElseThrow(() -> new AssertionError("breach goal was not installed"));
    }

    private static void pass(String name) { LOGGER.info("TLN_GAMETEST_PASS {}", name); }
}
