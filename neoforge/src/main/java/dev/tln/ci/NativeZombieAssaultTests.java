package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.item.ItemStack;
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
public final class NativeZombieAssaultTests {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockPos START = new BlockPos(0, 1, 2);
    private static final BlockPos END = new BlockPos(4, 1, 2);

    @GameTest(template = "smoke", timeoutTicks = 75)
    public static void nativeZombieAssaultCharge(GameTestHelper h) {
        var source = assault(h);
        var target = h.spawnWithNoFreeWill(EntityType.VILLAGER, END);
        var skills = new NativeSkills((level, pos) -> true);
        var origin = source.position();
        float health = target.getHealth();
        source.setTarget(target);
        consider(skills, source);
        var goal = installed(source);
        var hitHealth = new org.apache.commons.lang3.mutable.MutableFloat();
        h.assertTrue(goal.getGoal().canUse(), "the registry dispatches the equipped zombie to its assault goal");
        h.startSequence().thenExecuteAfter(6, () -> {
            h.assertTrue(goal.isRunning() && source.isAggressive() && source.getNavigation().isDone(), "windup locks movement and raises the arms");
            h.assertTrue(NativeProfessionVisuals.state(source).outfit() == NativeProfessionVisuals.Outfit.ZOMBIE_ASSAULT
                            && NativeProfessionVisuals.state(source).phase() == NativeProfessionVisuals.Phase.ZOMBIE_AXE_READY,
                    "the equipped assault publishes its outfit and axe windup");
            h.assertTrue(source.distanceToSqr(origin) < .04 && target.getHealth() == health, "windup neither moves nor hits");
        }).thenWaitUntil(() -> h.assertTrue(NativeProfessionVisuals.state(source).phase() == NativeProfessionVisuals.Phase.ZOMBIE_AXE_RUN,
                "successful navigation publishes the run pose"))
                .thenWaitUntil(() -> h.assertTrue(target.getHealth() < health, "the approach ends with real melee damage"))
                .thenExecute(() -> {
                    hitHealth.setValue(target.getHealth());
                    h.assertTrue(source.distanceToSqr(origin) >= 2.25 && goal.isRunning() && source.getNavigation().isDone(),
                            "the attack requires real displacement and ends the navigation in recovery");
                    h.assertTrue(!source.isAggressive() && source.swinging && !vanillaMeleeRunning(source),
                            "the main hand swings once and the ordinary melee goal stays suspended in recovery");
                }).thenExecuteAfter(6, () -> {
                    h.assertTrue(goal.isRunning() && !vanillaMeleeRunning(source), "recovery retains the MOVE and LOOK controls");
                    h.assertTrue(target.getHealth() == hitHealth.getValue(), "health stays unchanged during recovery");
                }).thenExecute(() -> LOGGER.info("TLN_GAMETEST_PASS nativeZombieAssaultCharge")).thenSucceed();
    }

    @GameTest(template = "smoke", timeoutTicks = 50)
    public static void nativeZombieAssaultInterrupt(GameTestHelper h) {
        var source = assault(h);
        var target = h.spawnWithNoFreeWill(EntityType.VILLAGER, END);
        var ally = h.spawnWithNoFreeWill(EntityType.SKELETON, new BlockPos(4, 1, 0));
        var skills = new NativeSkills((level, pos) -> true);
        source.setTarget(ally);
        h.assertTrue(!skills.begin(source, ally, "advance", 0), "an ally cannot be charged");
        source.setTarget(target);
        var at = target.position();
        target.setPos(at.x, at.y + 2, at.z);
        h.assertTrue(!skills.begin(source, target, "advance", 0), "a two-block height gap rejects the charge");
        target.setPos(at.x, at.y, at.z);
        var noRegion = new NativeSkills((level, pos) -> false);
        h.assertTrue(!noRegion.begin(source, target, "advance", 0), "the route must remain in the permitted region");
        var axe = source.getMainHandItem();
        source.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        h.assertTrue(!skills.begin(source, target, "advance", 0), "a disarmed zombie cannot charge");
        source.setItemSlot(EquipmentSlot.MAINHAND, axe);
        var floor = new BlockPos(2, 0, 2);
        h.setBlock(floor, Blocks.AIR);
        h.assertTrue(!skills.begin(source, target, "advance", 0), "the charge cannot route around or jump over a floor gap");
        h.setBlock(floor, Blocks.STONE);
        float health = target.getHealth();
        long now = h.getLevel().getGameTime();
        consider(skills, source);
        var goal = installed(source);
        h.startSequence().thenExecuteAfter(4, () -> {
            h.assertTrue(goal.isRunning() && source.isAggressive(), "damage interrupts a running windup");
            Consumer<LivingDamageEvent.Post> interrupt = event -> {
                if (event.getEntity() == source && event.getNewDamage() > 0) skills.interrupt(source);
            };
            NeoForge.EVENT_BUS.addListener(LivingDamageEvent.Post.class, interrupt);
            try {
                h.assertTrue(source.hurt(h.getLevel().damageSources().generic(), 2), "real incoming damage applies");
            } finally {
                NeoForge.EVENT_BUS.unregister(interrupt);
            }
            h.assertTrue(goal.isRunning() && !source.isAggressive() && source.getNavigation().isDone(),
                    "interruption stops the windup and enters recovery");
            h.assertTrue(NativeProfessionVisuals.state(source).phase() == NativeProfessionVisuals.Phase.ZOMBIE_AXE_RECOVER,
                    "the interruption releases the raised axe pose");
            h.assertTrue(!skills.begin(source, target, "advance", 0), "the interrupted charge cannot restart");
            var reloaded = EntityType.ZOMBIE.create(h.getLevel());
            reloaded.load(source.saveWithoutId(new CompoundTag()));
            h.assertTrue(reloaded.getPersistentData().getLong(NativeSkills.NEXT) == now + NativeZombieAssault.COOLDOWN,
                    "the applied cooldown survives entity serialization");
        }).thenExecuteAfter(8, () -> h.assertTrue(target.getHealth() == health && !source.swinging,
                "the interrupted charge never applies a hit"))
                .thenExecute(() -> LOGGER.info("TLN_GAMETEST_PASS nativeZombieAssaultInterrupt")).thenSucceed();
    }

    @GameTest(template = "smoke", timeoutTicks = 75)
    public static void nativeZombieAssaultDodge(GameTestHelper h) {
        var source = assault(h);
        var target = h.spawnWithNoFreeWill(EntityType.VILLAGER, END);
        var skills = new NativeSkills((level, pos) -> true);
        float health = target.getHealth();
        source.setTarget(target);
        consider(skills, source);
        var goal = installed(source);
        var origin = source.position();
        h.startSequence().thenWaitUntil(() -> h.assertTrue(!source.getNavigation().isDone(), "charge starts real navigation"))
                .thenExecute(() -> place(h, target, new BlockPos(4, 1, 4)))
                .thenWaitUntil(() -> h.assertTrue(source.getNavigation().isDone(), "charge finishes on the original line"))
                .thenExecute(() -> {
                    h.assertTrue(source.distanceToSqr(origin) >= 2.25 && target.getHealth() == health && !source.swinging,
                            "the target can dodge the charge and is never hit outside its line");
                    h.assertTrue(goal.isRunning(), "a missed charge still goes through recovery");
                    LOGGER.info("TLN_GAMETEST_PASS nativeZombieAssaultDodge");
                }).thenSucceed();
    }

    private static Zombie assault(GameTestHelper h) {
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                h.setBlock(new BlockPos(x, 1, z), Blocks.AIR);
                h.setBlock(new BlockPos(x, 2, z), Blocks.AIR);
                h.getLevel().setBlockAndUpdate(h.absolutePos(new BlockPos(x, 3, z)), Blocks.STONE.defaultBlockState());
            }
        }
        var source = h.spawn(EntityType.ZOMBIE, START);
        source.setBaby(false);
        source.goalSelector.removeAllGoals(goal -> !(goal instanceof MeleeAttackGoal));
        source.targetSelector.removeAllGoals(goal -> true);
        place(h, source, START);
        var species = CombatBootstrap.ROLES.species("minecraft:zombie").orElseThrow();
        var state = new MobState(species.id(), "assault", 0, 3, Optional.empty(), false);
        state.write(source.getPersistentData());
        h.assertTrue(NativeEquipment.applyOnce(source, state, species) && source.getMainHandItem().is(ItemTags.AXES),
                "the axe comes from the existing profession equipment registry");
        return source;
    }

    private static void consider(NativeSkills skills, Mob source) {
        skills.consider(source, CombatBootstrap.ROLES, -source.getUUID().hashCode());
    }

    private static WrappedGoal installed(Mob source) {
        return source.goalSelector.getAvailableGoals().stream().filter(g -> g.getGoal() instanceof NativeZombieAssault)
                .findFirst().orElseThrow(() -> new AssertionError("assault goal was not installed"));
    }

    private static boolean vanillaMeleeRunning(Mob source) {
        return source.goalSelector.getAvailableGoals().stream().anyMatch(g -> g.isRunning() && g.getGoal() instanceof MeleeAttackGoal);
    }

    private static void place(GameTestHelper h, Mob mob, BlockPos pos) {
        var absolute = h.absolutePos(pos);
        mob.moveTo(absolute.getX() + .5, absolute.getY(), absolute.getZ() + .5, 0, 0);
        mob.setOnGround(true);
    }
}
