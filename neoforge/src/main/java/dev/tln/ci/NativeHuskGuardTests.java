package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;

import java.util.Optional;
import java.util.function.Consumer;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeHuskGuardTests {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockPos START = new BlockPos(2, 1, 2);
    private static final BlockPos FRONT = new BlockPos(2, 1, 4);

    @GameTest(template = "smoke", timeoutTicks = 90)
    public static void nativeHuskGuardParryRiposte(GameTestHelper h) {
        var guard = guard(h);
        var attacker = h.spawnWithNoFreeWill(EntityType.IRON_GOLEM, FRONT);
        var ally = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 1, 3));
        ally.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        guard.setTarget(attacker);
        guard.setYRot(0);
        var skills = new NativeSkills((level, pos) -> true);
        final LivingShieldBlockEvent[] observed = {null};
        Consumer<LivingShieldBlockEvent> listener = event -> {
            if (event.getEntity() == guard) {
                observed[0] = event;
                skills.shieldBlock(event);
            }
        };
        NeoForge.EVENT_BUS.addListener(LivingShieldBlockEvent.class, listener);
        float guardHealth = guard.getHealth(), attackerHealth = attacker.getHealth(), allyHealth = ally.getHealth();
        h.assertTrue(skills.begin(guard, attacker, "shield", 0),
                "the registered husk guard sword-and-shield kit starts the parry skill");
        var goal = installed(guard);
        guard.goalSelector.tick();
        long cooldown = guard.getPersistentData().getLong(NativeSkills.NEXT);
        h.assertTrue(guard.isUsingItem() && guard.getUsedItemHand() == net.minecraft.world.InteractionHand.OFF_HAND,
                "the husk raises its real shield during the windup");
        h.assertTrue(cooldown == h.getLevel().getGameTime() + NativeHuskGuard.COOLDOWN,
                "the parry cooldown is persisted when the cast starts");

        h.startSequence().thenExecuteAfter(NativeHuskGuard.RAISE_TICKS + 1, () -> {
            h.assertTrue(goal.isRunning() && guard.isBlocking(),
                    "the shield only blocks after the vanilla raise window");
            h.assertTrue(!guard.hurt(h.getLevel().damageSources().mobAttack(attacker), 6),
                    "the frontal iron-golem hit is blocked by vanilla shield handling");
            h.assertTrue(observed[0] != null && observed[0].getBlocked(),
                    "the real NeoForge shield event arms a directional riposte");
            h.assertTrue(guard.getHealth() == guardHealth, "a frontal blocked hit deals no damage");
        }).thenExecuteAfter(NativeHuskGuard.COUNTER_DELAY + 1, () -> {
            h.assertTrue(attacker.getHealth() < attackerHealth,
                    "a successful parry produces a real registry-sword counterattack");
            h.assertTrue(!guard.isUsingItem() && goal.isRunning(),
                    "the counter lowers the shield and enters its recovery window");
            h.assertTrue(!skills.begin(guard, attacker, "shield", 0),
                    "recovery and the persisted cooldown prevent a second parry");
            h.assertTrue(ally.getHealth() == allyHealth, "the single-target riposte does not hit nearby allies");
            NeoForge.EVENT_BUS.unregister(listener);
            skills.leave(guard);
            skills.clear();
            LOGGER.info("TLN_GAMETEST_PASS nativeHuskGuardParryRiposte");
        }).thenSucceed();
    }

    @GameTest(template = "smoke", timeoutTicks = 60)
    public static void nativeHuskGuardRulesAndAlly(GameTestHelper h) {
        var guard = guard(h);
        var attacker = h.spawnWithNoFreeWill(EntityType.IRON_GOLEM, FRONT);
        var ally = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 1, 3));
        guard.setTarget(ally);
        var skills = new NativeSkills((level, pos) -> true);
        h.assertTrue(!skills.begin(guard, ally, "shield", 0), "the faction policy rejects allied undead");
        guard.setTarget(attacker);
        var main = guard.getMainHandItem();
        var off = guard.getOffhandItem();
        guard.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        h.assertTrue(!skills.begin(guard, attacker, "shield", 0), "the sword is required for a riposte");
        guard.setItemSlot(EquipmentSlot.MAINHAND, main);
        guard.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        h.assertTrue(!skills.begin(guard, attacker, "shield", 0), "the shield is required for a parry");
        guard.setItemSlot(EquipmentSlot.OFFHAND, off);
        var boss = h.spawnWithNoFreeWill(EntityType.WARDEN, new BlockPos(3, 1, 4));
        guard.setTarget(boss);
        h.assertTrue(!skills.begin(guard, boss, "shield", 0), "the guard skill cannot target a world boss");
        guard.setTarget(attacker);
        var origin = attacker.position();
        attacker.setPos(origin.x, origin.y + 2, origin.z);
        h.assertTrue(!skills.begin(guard, attacker, "shield", 0), "large vertical gaps are rejected");
        attacker.setPos(origin.x, origin.y, origin.z);
        var outside = new NativeSkills((level, pos) -> false);
        h.assertTrue(!outside.begin(guard, attacker, "shield", 0), "the guard honors the region policy");
        h.assertTrue(NativeHuskGuard.handles(guard, "shield"), "only the husk guard role owns this skill");
        skills.clear();
        outside.clear();
        h.succeed();
        LOGGER.info("TLN_GAMETEST_PASS nativeHuskGuardRulesAndAlly");
    }

    @GameTest(template = "smoke", timeoutTicks = 80)
    public static void nativeHuskGuardDirectionalBlock(GameTestHelper h) {
        var guard = guard(h);
        var threat = h.spawnWithNoFreeWill(EntityType.IRON_GOLEM, FRONT);
        var rear = h.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(2, 1, 0));
        guard.setTarget(threat);
        guard.setYRot(0);
        var skills = new NativeSkills((level, pos) -> true);
        Consumer<LivingShieldBlockEvent> shieldListener = event -> {
            if (event.getEntity() == guard) skills.shieldBlock(event);
        };
        Consumer<LivingDamageEvent.Post> damageListener = event -> {
            if (event.getEntity() == guard && event.getNewDamage() > 0) skills.interrupt(guard);
        };
        NeoForge.EVENT_BUS.addListener(LivingShieldBlockEvent.class, shieldListener);
        NeoForge.EVENT_BUS.addListener(LivingDamageEvent.Post.class, damageListener);
        h.assertTrue(skills.begin(guard, threat, "shield", 0), "a legal frontal threat starts the shield stance");
        guard.goalSelector.tick();
        var goal = installed(guard);
        h.startSequence().thenExecuteAfter(NativeHuskGuard.RAISE_TICKS + 1, () -> {
            float health = guard.getHealth();
            h.assertTrue(guard.hurt(h.getLevel().damageSources().mobAttack(rear), 6),
                    "a hit from behind bypasses the directional shield");
            h.assertTrue(guard.getHealth() < health && !guard.isUsingItem(),
                    "rear damage interrupts and lowers the shield");
            h.assertTrue(goal.isRunning(), "interruption retains a short recovery window");
            guard.setTarget(null);
            h.runAfterDelay(NativeHuskGuard.COUNTER_DELAY + 2, () -> {
                h.assertTrue(goal.isRunning() && !guard.isUsingItem(),
                        "a rear hit remains interrupted throughout recovery and never raises the shield again");
                h.assertTrue(!skills.begin(guard, threat, "shield", 0),
                        "rear damage and the cast cooldown prevent a counter or duplicate parry");
                NeoForge.EVENT_BUS.unregister(shieldListener);
                NeoForge.EVENT_BUS.unregister(damageListener);
                skills.leave(guard);
                skills.clear();
                h.succeed();
                LOGGER.info("TLN_GAMETEST_PASS nativeHuskGuardDirectionalBlock");
            });
        });
    }

    @GameTest(template = "smoke", timeoutTicks = 60)
    public static void nativeHuskGuardTargetLoss(GameTestHelper h) {
        var guard = guard(h);
        var attacker = h.spawnWithNoFreeWill(EntityType.IRON_GOLEM, FRONT);
        guard.setTarget(attacker);
        var skills = new NativeSkills((level, pos) -> true);
        float[] healthAfterLoss = {attacker.getHealth()};
        h.assertTrue(skills.begin(guard, attacker, "shield", 0), "a valid enemy starts a shield parry");
        guard.goalSelector.tick();
        var goal = installed(guard);
        h.startSequence().thenExecuteAfter(2, () -> {
                    guard.setTarget(null);
                    healthAfterLoss[0] = attacker.getHealth();
                })
                .thenWaitUntil(() -> h.assertTrue(goal.isRunning() && !guard.isUsingItem(),
                        "losing the threat lowers the shield into recovery"))
                .thenExecute(() -> {
                    h.assertTrue(attacker.getHealth() == healthAfterLoss[0], "no riposte follows an invalid target");
                    h.assertTrue(!skills.begin(guard, attacker, "shield", 0),
                            "target-loss recovery and cooldown cannot be bypassed");
                    skills.leave(guard);
                    skills.clear();
                    LOGGER.info("TLN_GAMETEST_PASS nativeHuskGuardTargetLoss");
                }).thenSucceed();
    }

    private static Mob guard(GameTestHelper h) {
        for (int x = 0; x < 7; x++) for (int z = 0; z < 9; z++) {
            h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            h.setBlock(new BlockPos(x, 1, z), Blocks.AIR);
            h.setBlock(new BlockPos(x, 2, z), Blocks.AIR);
        }
        var mob = h.spawn(EntityType.HUSK, START);
        mob.setBaby(false);
        mob.setNoAi(false);
        mob.goalSelector.removeAllGoals(goal -> true);
        mob.targetSelector.removeAllGoals(goal -> true);
        place(h, mob, START);
        mob.setYRot(0);
        var species = CombatBootstrap.ROLES.species("minecraft:husk").orElseThrow();
        var state = new MobState(species.id(), "guard", 0, 1, Optional.empty(), false);
        state.write(mob.getPersistentData());
        h.assertTrue(NativeEquipment.applyOnce(mob, state, species)
                        && mob.getMainHandItem().is(ItemTags.SWORDS) && mob.getOffhandItem().is(Items.SHIELD),
                "the real sword-and-shield kit comes from the profession equipment registry");
        mob.goalSelector.removeAllGoals(goal -> true);
        return mob;
    }

    private static net.minecraft.world.entity.ai.goal.WrappedGoal installed(Mob mob) {
        return mob.goalSelector.getAvailableGoals().stream()
                .filter(wrapped -> wrapped.getGoal() instanceof NativeHuskGuard)
                .findFirst().orElseThrow(() -> new AssertionError("husk guard goal was not installed"));
    }

    private static void place(GameTestHelper h, Mob mob, BlockPos pos) {
        var absolute = h.absolutePos(pos);
        mob.moveTo(absolute.getX() + .5, absolute.getY(), absolute.getZ() + .5, 0, 0);
        mob.setOnGround(true);
    }
}

