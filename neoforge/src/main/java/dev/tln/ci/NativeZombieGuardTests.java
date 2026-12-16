package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import org.slf4j.Logger;

import java.util.Optional;
import java.util.function.Consumer;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeZombieGuardTests {
    private static final Logger LOGGER = LogUtils.getLogger();

    @GameTest(template = "smoke", timeoutTicks = 100)
    public static void nativeZombieGuardShieldBlock(GameTestHelper h) {
        var guard = guard(h, new BlockPos(2, 1, 2), true);
        var front = h.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(2, 1, 4));
        guard.setTarget(front);
        guard.setYRot(0);
        var engine = new NativeSkills((level, pos) -> true);
        h.assertTrue(engine.begin(guard, front, "shield", 0), "equipped zombie guard starts its independent shield skill");
        guard.goalSelector.tick();
        var skill = guard.goalSelector.getAvailableGoals().stream()
                .filter(goal -> goal.getGoal() instanceof NativeZombieGuard).findFirst().orElseThrow().getGoal();
        skill.tick();
        h.assertTrue(guard.isUsingItem() && guard.getUsedItemHand() == InteractionHand.OFF_HAND,
                "guard raises the real off-hand shield");

        h.runAfterDelay(NativeZombieGuard.RAISE_TICKS + 1, () -> {
            h.assertTrue(guard.isBlocking(), "shield becomes active after the vanilla five-tick raise time");
            float health = guard.getHealth();
            h.assertTrue(!guard.hurt(guard.level().damageSources().mobAttack(front), 6),
                    "a frontal melee hit is blocked by vanilla shield handling");
            h.assertTrue(guard.getHealth() == health, "blocked hit causes no health loss");
            var rear = h.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(2, 1, 0));
            guard.setYRot(0);
            guard.setYHeadRot(0);
            Consumer<LivingDamageEvent.Post> interrupt = event -> {
                if (event.getEntity() == guard && event.getNewDamage() > 0) engine.interrupt(guard);
            };
            NeoForge.EVENT_BUS.addListener(LivingDamageEvent.Post.class, interrupt);
            boolean damaged;
            try {
                damaged = guard.hurt(guard.level().damageSources().mobAttack(rear), 6);
            } finally {
                NeoForge.EVENT_BUS.unregister(interrupt);
            }
            h.assertTrue(damaged,
                    "the same shield does not block a melee hit from behind");
            h.assertTrue(guard.getHealth() < health, "rear hit applies real damage");
            h.assertTrue(!guard.isUsingItem(), "a landed hit interrupts and lowers the shield");
            engine.leave(guard);
            engine.clear();
            h.succeed();
            LOGGER.info("TLN_GAMETEST_PASS nativeZombieGuardShieldBlock");
        });
    }

    @GameTest(template = "smoke", timeoutTicks = 100)
    public static void nativeZombieGuardRulesAndRecovery(GameTestHelper h) {
        var guard = guard(h, new BlockPos(2, 1, 2), false);
        var front = h.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(2, 1, 4));
        guard.setTarget(front);
        var engine = new NativeSkills((level, pos) -> true);
        h.assertTrue(!engine.begin(guard, front, "shield", 0), "a guard without the generated shield cannot cast");
        guard.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));

        var ally = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 1, 2));
        new MobState("minecraft:zombie", "assault", 0, 1, Optional.empty(), false).write(ally.getPersistentData());
        guard.setTarget(ally);
        h.assertTrue(!engine.begin(guard, ally, "shield", 1), "same-faction target cannot start a shield cast");

        guard.setTarget(front);
        h.assertTrue(engine.begin(guard, front, "shield", 2), "valid enemy starts shield cast");
        guard.goalSelector.tick();
        h.assertTrue(guard.isUsingItem(), "goal enters shield stance");
        long cooldown = guard.getPersistentData().getLong(NativeSkills.NEXT);
        h.assertTrue(cooldown >= guard.level().getGameTime() + NativeZombieGuard.COOLDOWN,
                "the skill persists its cooldown at cast start");
        engine.interrupt(guard);
        h.assertTrue(!guard.isUsingItem(), "interruption immediately lowers the shield");
        h.assertTrue(!engine.begin(guard, front, "shield", 3), "interrupted cast cannot bypass the shared cooldown");
        engine.leave(guard);
        engine.clear();
        h.succeed();
        LOGGER.info("TLN_GAMETEST_PASS nativeZombieGuardRulesAndRecovery");
    }

    private static Mob guard(GameTestHelper h, BlockPos pos, boolean shield) {
        var mob = h.spawnWithNoFreeWill(EntityType.ZOMBIE, pos);
        mob.setBaby(false);
        mob.moveTo(mob.getX(), mob.getY(), mob.getZ(), 0, 0);
        if (shield) mob.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        new MobState("minecraft:zombie", "guard", 0, 1, Optional.empty(), false).write(mob.getPersistentData());
        return mob;
    }
}
