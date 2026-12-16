package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;

import java.util.function.Predicate;

/** A shield parry that ripostes with the husk guard's registry sword. */
final class NativeHuskGuard extends NativeProfessionGoal {
    static final int RAISE_TICKS = 5, BLOCK_TICKS = 18, COUNTER_DELAY = 3;
    static final int RECOVERY_TICKS = 12, COOLDOWN = 200;
    private static final double MAX_RANGE = 6, MAX_HEIGHT = 2, COUNTER_RANGE = 3.25;
    private static final double HALF_ARC_COS = Math.cos(Math.toRadians(65));

    private final Mob mob;
    private final Predicate<BlockPos> region;
    private LivingEntity threat;
    private Vec3 facing;
    private long blockFrom, expiresAt, counterAt, recoverUntil;
    private boolean raised;

    NativeHuskGuard(Mob mob, Predicate<BlockPos> region) {
        this.mob = mob;
        this.region = region;
    }

    static boolean handles(Mob mob, String profile) {
        return profile.equals("shield") && mob.getType() == EntityType.HUSK
                && MobState.read(mob.getPersistentData()).filter(state ->
                        state.species().equals("minecraft:husk") && state.role().equals("guard")
                                && !state.extra()).isPresent();
    }

    @Override int cooldown() { return COOLDOWN; }

    @Override boolean offer(LivingEntity target) {
        if (active() || mob.isNoAi() || !mob.onGround() || !handles(mob, "shield") || !ready(target)) return false;
        var direction = target.getBoundingBox().getCenter().subtract(mob.position()).multiply(1, 0, 1).normalize();
        if (direction.lengthSqr() < .99) return false;
        threat = target;
        facing = direction;
        return true;
    }

    private boolean ready(LivingEntity target) {
        if (!(mob.level() instanceof ServerLevel) || target == null || mob.getTarget() != target
                || !mob.isAlive() || mob.isRemoved() || mob.isBaby() || mob.isPassenger() || mob.isVehicle()
                || mob.isInWater() || mob.isInLava() || !mob.getMainHandItem().is(ItemTags.SWORDS)
                || !mob.getOffhandItem().is(Items.SHIELD) || mob.isUsingItem()
                || !region.test(mob.blockPosition()) || !region.test(target.blockPosition())
                || Math.abs(target.getY() - mob.getY()) > MAX_HEIGHT
                || NativeIllusions.illusion(target) || NativeSkills.controlled(target)
                || !NativeSkills.enemy(mob, target)) return false;
        return mob.distanceToSqr(target) <= MAX_RANGE * MAX_RANGE;
    }

    @Override boolean active() {
        if (threat == null && recoverUntil == 0) return false;
        long now = mob.level().getGameTime();
        if (!mob.isAlive() || mob.isRemoved() || mob.isNoAi() || !handles(mob, "shield")
                || !mob.getOffhandItem().is(Items.SHIELD)
                || threat == null && now >= recoverUntil
                || threat != null && counterAt == 0 && expiresAt != 0 && now >= expiresAt
                || threat != null && counterAt != 0 && now > counterAt + RECOVERY_TICKS) {
            stop();
            return false;
        }
        if (threat != null && counterAt == 0 && !readyWhileRaised(threat)) {
            interrupt();
            return true;
        }
        return true;
    }

    private boolean readyWhileRaised(LivingEntity target) {
        return target.isAlive() && !target.isRemoved() && target.level() == mob.level()
                && mob.getTarget() == target && mob.getOffhandItem().is(Items.SHIELD)
                && mob.distanceToSqr(target) <= MAX_RANGE * MAX_RANGE
                && Math.abs(mob.getY() - target.getY()) <= MAX_HEIGHT
                && region.test(mob.blockPosition()) && region.test(target.blockPosition())
                && NativeSkills.hostile(mob, target) && mob.getSensing().hasLineOfSight(target);
    }

    @Override public void start() {
        if (threat == null) return;
        mob.getNavigation().stop();
        mob.getLookControl().setLookAt(threat, 30, 30);
        mob.startUsingItem(net.minecraft.world.InteractionHand.OFF_HAND);
        long now = mob.level().getGameTime();
        blockFrom = now + RAISE_TICKS;
        expiresAt = blockFrom + BLOCK_TICKS;
        mob.setAggressive(true);
        raised = true;
    }

    @Override public void tick() {
        if (!active()) return;
        if (threat == null) return;
        if (counterAt != 0) {
            if (mob.level().getGameTime() >= counterAt) riposte();
            return;
        }
        mob.getLookControl().setLookAt(threat, 30, 30);
        if (mob.getNavigation().isDone() && !mob.isUsingItem() && mob.getOffhandItem().is(Items.SHIELD))
            mob.startUsingItem(net.minecraft.world.InteractionHand.OFF_HAND);
    }

    void onShieldBlock(LivingShieldBlockEvent event) {
        if (!active() || threat == null || counterAt != 0 || event.getEntity() != mob
                || !event.getBlocked()
                || mob.level().getGameTime() < blockFrom || mob.level().getGameTime() >= expiresAt
                || event.getDamageSource().getEntity() != threat || !readyWhileRaised(threat)) return;
        var impact = event.getDamageSource().getDirectEntity();
        if (impact == null) impact = threat;
        var incoming = impact.position().subtract(mob.position()).multiply(1, 0, 1).normalize();
        if (facing.dot(incoming) < HALF_ARC_COS) return;
        counterAt = mob.level().getGameTime() + COUNTER_DELAY;
        mob.stopUsingItem();
    }

    private void riposte() {
        var target = threat;
        if (target != null && target.isAlive() && target.level() == mob.level()
                && mob.getTarget() == target && mob.getMainHandItem().is(net.minecraft.tags.ItemTags.SWORDS)
                && mob.distanceToSqr(target) <= COUNTER_RANGE * COUNTER_RANGE
                && Math.abs(mob.getY() - target.getY()) <= MAX_HEIGHT
                && region.test(mob.blockPosition()) && region.test(target.blockPosition())
                && NativeSkills.enemy(mob, target)) {
            mob.getLookControl().setLookAt(target, 30, 30);
            mob.swing(InteractionHand.MAIN_HAND);
            mob.doHurtTarget(target);
        }
        releaseShield();
        threat = null;
        counterAt = 0;
        recoverUntil = mob.level().getGameTime() + RECOVERY_TICKS;
    }

    @Override void interrupt() {
        if (threat == null) return;
        releaseShield();
        threat = null;
        counterAt = 0;
        recoverUntil = mob.level().getGameTime() + RECOVERY_TICKS;
    }

    private void releaseShield() {
        if (mob.isUsingItem() && mob.getUsedItemHand() == InteractionHand.OFF_HAND
                && mob.getOffhandItem().is(Items.SHIELD)) mob.stopUsingItem();
        if (raised) mob.setAggressive(false);
        raised = false;
    }

    @Override public void stop() {
        releaseShield();
        threat = null;
        facing = null;
        blockFrom = expiresAt = counterAt = recoverUntil = 0;
    }
}

