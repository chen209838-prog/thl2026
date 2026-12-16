package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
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
public final class NativeHuskControlTests {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockPos START = new BlockPos(2, 1, 2);
    private static final BlockPos TARGET = new BlockPos(2, 1, 5);

    @GameTest(template = "smoke", timeoutTicks = 70)
    public static void nativeHuskControlSandBind(GameTestHelper h) {
        var source = husk(h);
        var primary = h.spawnWithNoFreeWill(EntityType.VILLAGER, TARGET);
        var flank = h.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(3, 1, 4));
        var behind = h.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(4, 1, 1));
        var ally = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 4));
        ally.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        source.setTarget(primary);
        var skills = new NativeSkills((level, pos) -> true);
        float primaryHealth = primary.getHealth(), flankHealth = flank.getHealth();
        float behindHealth = behind.getHealth(), allyHealth = ally.getHealth();
        h.assertTrue(skills.begin(source, primary, "sand_zone", 0),
                "the husk control registry route begins its chain-and-lead sand bind");
        source.goalSelector.removeAllGoals(goal -> goal instanceof net.minecraft.world.entity.ai.goal.MeleeAttackGoal);
        h.assertTrue(!NativeSkills.enemy(source, ally), "the shared faction policy classifies nearby undead as allies");
        var goal = installed(source);
        long cooldown = source.getPersistentData().getLong(NativeSkills.NEXT);
        var loaded = EntityType.HUSK.create(h.getLevel());
        loaded.load(source.saveWithoutId(new CompoundTag()));
        h.assertTrue(cooldown == h.getLevel().getGameTime() + NativeHuskControl.COOLDOWN
                        && loaded.getPersistentData().getLong(NativeSkills.NEXT) == cooldown,
                "the skill consumes a persisted cooldown at the start of its windup");
        h.startSequence().thenExecuteAfter(NativeHuskControl.WINDUP - 3, () -> {
            h.assertTrue(goal.isRunning() && source.isAggressive() && source.getNavigation().isDone(),
                    "the husk holds a stationary chain windup");
            h.assertTrue(primary.getHealth() == primaryHealth && !primary.hasEffect(MobEffects.BLINDNESS),
                    "no damage or control effect is applied during the windup");
        }).thenWaitUntil(() -> h.assertTrue(primary.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                "the completed strike applies real movement control"))
                .thenExecute(() -> {
                    h.assertTrue(primary.getHealth() < primaryHealth && primary.hasEffect(MobEffects.BLINDNESS),
                            "the chain hit deals real damage and applies a brief sand bind");
                    h.assertTrue(flank.getHealth() < flankHealth && flank.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                            "a second enemy inside the forward sand strike is also bound");
                    h.assertTrue(behind.getHealth() == behindHealth,
                            "the strike cannot hit an entity behind the husk");
                    h.assertTrue(ally.getHealth() == allyHealth,
                            "the strike cannot damage an allied undead");
                    h.assertTrue(primary.getPersistentData().getLong(NativeSkills.CONTROL)
                                    >= h.getLevel().getGameTime(),
                            "the control protection deadline prevents immediate overlapping controls");
                    h.assertTrue(goal.isRunning() && !source.isAggressive() && source.swinging,
                            "the hit ends the raised-arm pose and enters recovery after a real swing");
                    h.assertTrue(!skills.begin(source, primary, "sand_zone", 0),
                            "recovery and cooldown prevent a duplicate sand strike");
                    LOGGER.info("TLN_GAMETEST_PASS nativeHuskControlSandBind");
                }).thenSucceed();
    }

    @GameTest(template = "smoke", timeoutTicks = 60)
    public static void nativeHuskControlRulesAndInterrupt(GameTestHelper h) {
        var source = husk(h);
        var target = h.spawnWithNoFreeWill(EntityType.VILLAGER, TARGET);
        var ally = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 1, 4));
        var skills = new NativeSkills((level, pos) -> true);
        source.setTarget(ally);
        h.assertTrue(!skills.begin(source, ally, "sand_zone", 0), "same-faction targets cannot trigger the strike");
        source.setTarget(target);
        var boss = h.spawnWithNoFreeWill(EntityType.WARDEN, new BlockPos(3, 1, 5));
        source.setTarget(boss);
        h.assertTrue(!skills.begin(source, boss, "sand_zone", 0), "world bosses remain outside the control skill");
        source.setTarget(target);
        var chain = source.getMainHandItem();
        var lead = source.getOffhandItem();
        source.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        h.assertTrue(!skills.begin(source, target, "sand_zone", 0), "the chain is required to start the cast");
        source.setItemSlot(EquipmentSlot.MAINHAND, chain);
        source.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        h.assertTrue(!skills.begin(source, target, "sand_zone", 0), "the registry lead is part of the control kit");
        source.setItemSlot(EquipmentSlot.OFFHAND, lead);
        var original = target.position();
        target.setPos(original.x, original.y + 2, original.z);
        h.assertTrue(!skills.begin(source, target, "sand_zone", 0), "targets above the vertical band are rejected");
        target.setPos(original.x, original.y, original.z);
        var blockedRegion = new NativeSkills((level, pos) -> false);
        h.assertTrue(!blockedRegion.begin(source, target, "sand_zone", 0), "the strike respects the region policy");
        h.runAfterDelay(1, () -> {
            var wall = h.absolutePos(new BlockPos(2, 1, 3));
            h.getLevel().setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
            h.assertTrue(!skills.begin(source, target, "sand_zone", 0), "a solid wall blocks the chain strike");
            h.getLevel().setBlockAndUpdate(wall, Blocks.AIR.defaultBlockState());
            h.runAfterDelay(1, () -> interruptCast(h, source, target, skills));
        });
    }

    private static void interruptCast(GameTestHelper h, Mob source, Mob target, NativeSkills skills) {
        float health = target.getHealth();
        h.assertTrue(skills.begin(source, target, "sand_zone", 0), "a legal kit and target can start the sand strike");
        var goal = installed(source);
        h.startSequence().thenExecuteAfter(4, () -> {
            h.assertTrue(goal.isRunning() && source.isAggressive(), "the chain windup remains interruptible");
            Consumer<LivingDamageEvent.Post> interrupt = event -> {
                if (event.getEntity() == source && event.getNewDamage() > 0) skills.interrupt(source);
            };
            NeoForge.EVENT_BUS.addListener(LivingDamageEvent.Post.class, interrupt);
            try {
                h.assertTrue(source.hurt(h.getLevel().damageSources().generic(), 1), "real incoming damage interrupts the skill");
            } finally {
                NeoForge.EVENT_BUS.unregister(interrupt);
            }
            h.assertTrue(goal.isRunning() && !source.isAggressive() && source.getNavigation().isDone(),
                    "interruption clears the raised pose and enters recovery");
            h.assertTrue(!skills.begin(source, target, "sand_zone", 0), "an interrupted cast cannot restart");
        }).thenExecuteAfter(NativeHuskControl.WINDUP + 2, () -> {
            h.assertTrue(target.getHealth() == health && !target.hasEffect(MobEffects.BLINDNESS),
                    "the interrupted cast never applies damage or sand effects");
            LOGGER.info("TLN_GAMETEST_PASS nativeHuskControlRulesAndInterrupt");
        }).thenSucceed();
    }

    @GameTest(template = "smoke", timeoutTicks = 70)
    public static void nativeHuskControlDodge(GameTestHelper h) {
        var source = husk(h);
        var target = h.spawnWithNoFreeWill(EntityType.VILLAGER, TARGET);
        source.setTarget(target);
        var skills = new NativeSkills((level, pos) -> true);
        float health = target.getHealth();
        h.assertTrue(skills.begin(source, target, "sand_zone", 0), "the cast locks a valid target direction");
        var goal = installed(source);
        h.startSequence().thenExecuteAfter(4, () -> place(h, target, new BlockPos(4, 1, 3)))
                .thenWaitUntil(() -> h.assertTrue(goal.isRunning() && !source.isAggressive(),
                        "a lateral dodge escapes the captured strike arc"))
                .thenExecute(() -> {
                    h.assertTrue(target.getHealth() == health && !target.hasEffect(MobEffects.BLINDNESS),
                            "an evaded strike deals no damage and applies no control");
                    h.assertTrue(source.swinging, "the committed chain strike still has a real swing animation");
                    LOGGER.info("TLN_GAMETEST_PASS nativeHuskControlDodge");
                }).thenSucceed();
    }

    @GameTest(template = "smoke", timeoutTicks = 50)
    public static void nativeHuskControlTargetLoss(GameTestHelper h) {
        var source = husk(h);
        var target = h.spawnWithNoFreeWill(EntityType.VILLAGER, TARGET);
        source.setTarget(target);
        var skills = new NativeSkills((level, pos) -> true);
        float health = target.getHealth();
        h.assertTrue(skills.begin(source, target, "sand_zone", 0), "a valid target can start the skill");
        var goal = installed(source);
        h.startSequence().thenExecuteAfter(4, () -> source.setTarget(null))
                .thenWaitUntil(() -> h.assertTrue(goal.isRunning() && !source.isAggressive(),
                        "losing the target cancels the chain windup"))
                .thenExecute(() -> {
                    h.assertTrue(target.getHealth() == health && !target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                            "an invalid target takes no damage and receives no bind");
                    LOGGER.info("TLN_GAMETEST_PASS nativeHuskControlTargetLoss");
                }).thenSucceed();
    }

    private static Mob husk(GameTestHelper h) {
        for (int x = 0; x < 6; x++) for (int z = 0; z < 6; z++) {
            h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            h.setBlock(new BlockPos(x, 1, z), Blocks.AIR);
            h.setBlock(new BlockPos(x, 2, z), Blocks.AIR);
        }
        var mob = h.spawn(EntityType.HUSK, START);
        mob.setBaby(false);
        mob.setNoAi(false);
        mob.goalSelector.removeAllGoals(goal -> !(goal instanceof net.minecraft.world.entity.ai.goal.MeleeAttackGoal));
        mob.targetSelector.removeAllGoals(goal -> true);
        place(h, mob, START);
        mob.setYRot(0);
        var species = CombatBootstrap.ROLES.species("minecraft:husk").orElseThrow();
        var state = new MobState(species.id(), "control", 0, 1, Optional.empty(), false);
        state.write(mob.getPersistentData());
        h.assertTrue(NativeEquipment.applyOnce(mob, state, species)
                        && mob.getMainHandItem().is(Items.CHAIN) && mob.getOffhandItem().is(Items.LEAD),
                "the real control kit comes from the profession equipment registry");
        return mob;
    }

    private static net.minecraft.world.entity.ai.goal.WrappedGoal installed(Mob mob) {
        return mob.goalSelector.getAvailableGoals().stream()
                .filter(wrapped -> wrapped.getGoal() instanceof NativeHuskControl)
                .findFirst().orElseThrow(() -> new AssertionError("husk control goal was not installed"));
    }

    private static void place(GameTestHelper h, Entity entity, BlockPos pos) {
        var absolute = h.absolutePos(pos);
        entity.moveTo(absolute.getX() + .5, absolute.getY(), absolute.getZ() + .5, 0, 0);
        entity.setOnGround(true);
    }
}

