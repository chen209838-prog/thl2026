package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import dev.tln.ci.NativeProfessionVisuals.Phase;

import java.util.function.Predicate;

/** Braces a real shield underwater, then pushes back one close attacker after a melee block. */
final class NativeDrownedShield extends NativeProfessionGoal {
    static final int RAISE = 5, BLOCK = 22, BASH_DELAY = 4, RECOVERY = 14, COOLDOWN = 220;
    private static final double FRONT = Math.cos(Math.toRadians(55));
    private static final double BASH_RANGE = 3.25;

    private final Drowned mob;
    private final Predicate<BlockPos> region;
    private LivingEntity threat;
    private Vec3 direction;
    private long expires, blockFrom, bashAt, recoverUntil;
    private long followThroughUntil;
    private boolean braced;

    NativeDrownedShield(Drowned mob, Predicate<BlockPos> region) {
        this.mob = mob;
        this.region = region;
    }

    static boolean handles(Mob mob, String profile) {
        return profile.equals("shield") && mob.getType() == EntityType.DROWNED
                && MobState.read(mob.getPersistentData()).filter(state ->
                        state.species().equals("minecraft:drowned") && state.role().equals("guard")
                                && !state.extra()).isPresent();
    }

    private boolean ready(LivingEntity target) {
        return mob.level() instanceof ServerLevel level && target != null && mob.getTarget() == target
                && mob.isAlive() && !mob.isRemoved() && !mob.isNoAi() && !mob.isBaby()
                && !mob.isPassenger() && !mob.isVehicle() && mob.getMainHandItem().is(ItemTags.SWORDS)
                && mob.getOffhandItem().is(Items.SHIELD) && mob.distanceToSqr(target) <= 25
                && Math.abs(target.getY() - mob.getY()) <= 1.25
                && level.hasChunkAt(mob.blockPosition()) && region.test(mob.blockPosition())
                && region.test(target.blockPosition()) && NativeSkills.hostile(mob, target)
                && !NativeIllusions.illusion(target) && !NativeSkills.controlled(target)
                && NativeDrownedGuard.submerged(mob) && NativeDrownedGuard.wetThreat(target)
                && mob.getSensing().hasLineOfSight(target);
    }

    @Override int cooldown() { return COOLDOWN; }

    @Override boolean offer(LivingEntity target) {
        if (active() || mob.isUsingItem() || !ready(target)) return false;
        Vec3 facing = toward(target);
        if (facing.lengthSqr() < .99) return false;
        threat = target;
        direction = facing;
        expires = mob.level().getGameTime() + RAISE + BLOCK;
        return true;
    }

    @Override boolean active() {
        if (threat == null && recoverUntil == 0) return false;
        long now = mob.level().getGameTime();
        if (!mob.isAlive() || mob.isRemoved() || mob.isNoAi() || !handles(mob, "shield")
                || (threat == null && now >= recoverUntil)) {
            stop();
            return false;
        }
        if (threat != null && (!ready(threat) || now >= expires)) interrupt();
        if (followThroughUntil != 0 && now >= followThroughUntil) {
            followThroughUntil = 0;
            NativeProfessionVisuals.phase(mob, Phase.RECOVER);
        }
        return true;
    }

    @Override public void start() {
        if (threat == null) return;
        if (mob.isUsingItem()) {
            interrupt();
            return;
        }
        mob.getNavigation().stop();
        var swim = (DrownedGuardSwim) mob;
        swim.tln$guardWaterNavigation().stop();
        swim.tln$setShieldSwimming(true);
        mob.updateSwimming();
        faceLockedDirection();
        mob.startUsingItem(InteractionHand.OFF_HAND);
        mob.setAggressive(true);
        braced = true;
        blockFrom = mob.level().getGameTime() + RAISE;
        expires = blockFrom + BLOCK;
        NativeProfessionVisuals.phase(mob, Phase.RAISE);
    }

    @Override public void tick() {
        if (!active() || threat == null) return;
        faceLockedDirection();
        if (bashAt == 0 && !usingShield()) {
            interrupt();
        } else if (bashAt != 0 && mob.level().getGameTime() >= bashAt) {
            recover(bash());
        } else if (bashAt == 0 && mob.level().getGameTime() >= blockFrom
                && NativeProfessionVisuals.state(mob).phase() != Phase.BLOCK) {
            NativeProfessionVisuals.phase(mob, Phase.BLOCK);
        }
    }

    void onShieldBlock(LivingShieldBlockEvent event) {
        if (event.getEntity() != mob || !event.getBlocked() || !braced || bashAt != 0
                || !active() || threat == null || !usingShield()
                || event.getDamageSource().getEntity() != threat
                || event.getDamageSource().getDirectEntity() != threat
                || !mob.isWithinMeleeAttackRange(threat)
                || mob.level().getGameTime() < blockFrom || direction.dot(toward(threat)) < FRONT) return;
        bashAt = mob.level().getGameTime() + BASH_DELAY;
        expires = bashAt + 2;
        NativeProfessionVisuals.phase(mob, Phase.BASH_WINDUP);
    }

    private boolean bash() {
        // Vanilla already shoves the attacker slightly when a melee hit meets a shield.
        if (direction.dot(toward(threat)) < FRONT || mob.distanceToSqr(threat) > BASH_RANGE * BASH_RANGE
                || !usingShield()) return false;
        var attacker = threat;
        mob.stopUsingItem();
        mob.swing(InteractionHand.OFF_HAND, true);
        // Vanilla knockback applies resistance and leaves movement and collision to the entity.
        attacker.knockback(.7, mob.getX() - attacker.getX(), mob.getZ() - attacker.getZ());
        attacker.getPersistentData().putLong(NativeSkills.CONTROL, mob.level().getGameTime() + 45);
        return true;
    }

    private Vec3 toward(LivingEntity target) {
        return target.position().subtract(mob.position()).multiply(1, 0, 1).normalize();
    }

    private void faceLockedDirection() {
        float yaw = (float) (Mth.atan2(-direction.x, direction.z) * 180 / Math.PI);
        mob.setYRot(yaw);
        mob.setYHeadRot(yaw);
        mob.setXRot(0);
    }

    private boolean usingShield() {
        return mob.isUsingItem() && mob.getUsedItemHand() == InteractionHand.OFF_HAND
                && mob.getOffhandItem().is(Items.SHIELD);
    }

    @Override void interrupt() {
        if (threat == null && followThroughUntil == 0) return;
        recover(false);
    }

    private void recover(boolean struck) {
        if (threat == null && struck) return;
        release();
        threat = null;
        bashAt = 0;
        long now = mob.level().getGameTime();
        recoverUntil = now + RECOVERY;
        followThroughUntil = struck ? now + 4 : 0;
        NativeProfessionVisuals.phase(mob, struck ? Phase.BASH : Phase.IDLE);
    }

    private void release() {
        if (!braced) return;
        if (usingShield()) mob.stopUsingItem();
        mob.setAggressive(false);
        ((DrownedGuardSwim) mob).tln$setShieldSwimming(false);
        mob.updateSwimming();
        braced = false;
    }

    @Override public void stop() {
        release();
        threat = null;
        direction = null;
        expires = blockFrom = bashAt = recoverUntil = followThroughUntil = 0;
        if (NativeProfessionVisuals.state(mob).phase() != Phase.IDLE) NativeProfessionVisuals.phase(mob, Phase.IDLE);
    }
}
