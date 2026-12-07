package dev.tln.ci;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;

import java.util.function.BiPredicate;

/** A brief, real off-hand shield stance for the ordinary zombie guard role. */
final class NativeZombieGuard extends NativeProfessionGoal {
    static final int RAISE_TICKS = 5, BLOCK_TICKS = 18, RECOVERY_TICKS = 10, COOLDOWN = 140;
    private static final double MAX_RANGE = 8, MAX_HEIGHT = 2;

    private final Mob mob;
    private final BiPredicate<net.minecraft.server.level.ServerLevel, net.minecraft.core.BlockPos> region;
    private LivingEntity threat;
    private long expiresAt, recoverUntil;

    NativeZombieGuard(Mob mob,
            BiPredicate<net.minecraft.server.level.ServerLevel, net.minecraft.core.BlockPos> region) {
        this.mob = mob;
        this.region = region;
    }

    static boolean handles(Mob mob, String profile) {
        return profile.equals("shield") && mob.getType() == EntityType.ZOMBIE
                && MobState.read(mob.getPersistentData())
                    .filter(state -> state.species().equals("minecraft:zombie") && state.role().equals("guard"))
                    .isPresent();
    }

    @Override int cooldown() { return COOLDOWN; }

    @Override boolean offer(LivingEntity target) {
        if (active() || mob.isNoAi() || !handles(mob, "shield") || !ready(target)) return false;
        threat = target;
        return true;
    }

    private boolean ready(LivingEntity target) {
        return target != null && mob.getTarget() == target && mob.getOffhandItem().is(Items.SHIELD)
                && !mob.isUsingItem() && !mob.isBaby() && !mob.isPassenger() && !mob.isVehicle()
                && !mob.isInWater() && !mob.isInLava()
                && mob.distanceToSqr(target) <= MAX_RANGE * MAX_RANGE
                && Math.abs(mob.getY() - target.getY()) <= MAX_HEIGHT
                && mob.level() instanceof net.minecraft.server.level.ServerLevel level
                && region.test(level, mob.blockPosition()) && region.test(level, target.blockPosition())
                && NativeSkills.enemy(mob, target);
    }

    @Override boolean active() {
        long now = mob.level().getGameTime();
        if (threat == null && recoverUntil == 0) return false;
        if (!mob.isAlive() || mob.isRemoved() || mob.isNoAi() || !handles(mob, "shield")
                || mob.getOffhandItem().isEmpty()
                || (threat == null ? now >= recoverUntil : now >= expiresAt && expiresAt != 0)) {
            stop();
            return false;
        }
        if (threat != null && !readyWhileRaised(threat)) {
            interrupt();
            return false;
        }
        return true;
    }

    private boolean readyWhileRaised(LivingEntity target) {
        return target.isAlive() && !target.isRemoved() && target.level() == mob.level()
                && mob.getTarget() == target && mob.getOffhandItem().is(Items.SHIELD)
                && mob.distanceToSqr(target) <= MAX_RANGE * MAX_RANGE
                && Math.abs(mob.getY() - target.getY()) <= MAX_HEIGHT
                && mob.level() instanceof net.minecraft.server.level.ServerLevel level
                && region.test(level, mob.blockPosition()) && region.test(level, target.blockPosition())
                && NativeSkills.hostile(mob, target);
    }

    @Override public void start() {
        if (threat == null) return;
        mob.getNavigation().stop();
        mob.getLookControl().setLookAt(threat);
        mob.startUsingItem(InteractionHand.OFF_HAND);
        expiresAt = mob.level().getGameTime() + RAISE_TICKS + BLOCK_TICKS;
    }

    @Override public void tick() {
        if (threat == null || !active()) return;
        mob.getLookControl().setLookAt(threat);
        if (!mob.isUsingItem() && mob.getOffhandItem().is(Items.SHIELD))
            mob.startUsingItem(InteractionHand.OFF_HAND);
    }

    @Override void interrupt() {
        if (threat == null) return;
        release();
        threat = null;
        recoverUntil = mob.level().getGameTime() + RECOVERY_TICKS;
    }

    private void release() {
        if (mob.isUsingItem() && mob.getUsedItemHand() == InteractionHand.OFF_HAND
                && mob.getOffhandItem().is(Items.SHIELD)) mob.stopUsingItem();
    }

    @Override public void stop() {
        release();
        threat = null;
        expiresAt = 0;
        recoverUntil = 0;
    }
}
