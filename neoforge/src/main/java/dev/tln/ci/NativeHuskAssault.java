package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/** A measured, short-range axe sweep for the desert husk assault profession. */
final class NativeHuskAssault extends NativeProfessionGoal {
    static final int WINDUP = 14, RECOVERY = 10, COOLDOWN = 220;
    private static final double MIN_RANGE = 2, MAX_RANGE = 5, MAX_HEIGHT = 1.5;
    private static final double SWEEP_RANGE = 3.5, HALF_ARC = Math.toRadians(55);
    private static final int MAX_HITS = 2;

    private record Sweep(LivingEntity target, Vec3 origin, Vec3 direction, long releaseAt) {}

    private final Mob mob;
    private final Predicate<BlockPos> region;
    private Sweep pending;
    private long recoverUntil;
    private boolean raisedArms;

    NativeHuskAssault(Mob mob, Predicate<BlockPos> region) {
        this.mob = mob;
        this.region = region;
    }

    static boolean handles(Mob mob, String profile) {
        return profile.equals("dust_advance") && mob.getType() == EntityType.HUSK
                && MobState.read(mob.getPersistentData()).filter(state ->
                        state.species().equals("minecraft:husk") && state.role().equals("assault")
                                && !state.extra()).isPresent();
    }

    @Override int cooldown() { return COOLDOWN; }

    @Override boolean offer(LivingEntity target) {
        if (active() || mob.isNoAi() || !mob.onGround() || !handles(mob, "dust_advance") || !combatReady(target)) return false;
        var direction = target.getBoundingBox().getCenter().subtract(mob.position()).multiply(1, 0, 1).normalize();
        if (direction.lengthSqr() < .99) return false;
        pending = new Sweep(target, mob.position(), direction, mob.level().getGameTime() + WINDUP);
        return true;
    }

    private boolean combatReady(LivingEntity target) {
        if (!(mob.level() instanceof ServerLevel level) || target == null || mob.getTarget() != target
                || !mob.isAlive() || mob.isRemoved() || mob.isBaby() || mob.isPassenger() || mob.isVehicle()
                || mob.isInWater() || mob.isInLava()
                || !mob.getMainHandItem().is(ItemTags.AXES) || !region.test(mob.blockPosition())
                || !region.test(target.blockPosition()) || Math.abs(target.getY() - mob.getY()) > MAX_HEIGHT
                || NativeIllusions.illusion(target) || !NativeSkills.enemy(mob, target)) return false;
        double distance = mob.distanceToSqr(target);
        return distance >= MIN_RANGE * MIN_RANGE && distance <= MAX_RANGE * MAX_RANGE;
    }

    @Override boolean active() {
        if (pending == null && recoverUntil == 0) return false;
        long now = mob.level().getGameTime();
        if (!mob.isAlive() || mob.isRemoved() || mob.isNoAi() || !handles(mob, "dust_advance")
                || pending == null && now >= recoverUntil
                || pending != null && now > pending.releaseAt() + RECOVERY) {
            stop();
            return false;
        }
        return true;
    }

    @Override public void start() {
        if (pending == null) return;
        mob.getNavigation().stop();
        mob.setAggressive(true);
        raisedArms = true;
    }

    @Override public void tick() {
        if (!active() || pending == null) return;
        var sweep = pending;
        if (!combatReady(sweep.target())) {
            interrupt();
            return;
        }
        if (mob.position().distanceToSqr(sweep.origin()) > .25) {
            interrupt();
            return;
        }
        mob.getLookControl().setLookAt(sweep.target(), 30, 30);
        if (mob.getNavigation().isDone() && mob.level().getGameTime() >= sweep.releaseAt()) {
            mob.swing(InteractionHand.MAIN_HAND);
            execute(sweep);
            pending = null;
            recoverUntil = mob.level().getGameTime() + RECOVERY;
            releaseMovement();
        }
    }

    private void execute(Sweep sweep) {
        if (!(mob.level() instanceof ServerLevel level)) return;
        List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class,
                mob.getBoundingBox().inflate(SWEEP_RANGE, MAX_HEIGHT, SWEEP_RANGE), entity ->
                        entity != mob && entity.isAlive() && !NativeIllusions.illusion(entity)
                                && mob.distanceToSqr(entity) <= SWEEP_RANGE * SWEEP_RANGE
                                && Math.abs(entity.getY() - mob.getY()) <= MAX_HEIGHT
                                && inArc(sweep, entity)
                                && region.test(entity.blockPosition()) && NativeSkills.enemy(mob, entity));
        victims.sort(Comparator.comparingDouble(mob::distanceToSqr));
        int hits = 0;
        for (var victim : victims) {
            if (mob.doHurtTarget(victim) && ++hits >= MAX_HITS) break;
        }
    }

    private static boolean inArc(Sweep sweep, LivingEntity target) {
        var delta = target.getBoundingBox().getCenter().subtract(sweep.origin()).multiply(1, 0, 1);
        double distance = delta.length();
        return distance > 1.0e-4 && sweep.direction().dot(delta.scale(1 / distance)) >= Math.cos(HALF_ARC);
    }

    @Override void interrupt() {
        if (pending == null) return;
        pending = null;
        recoverUntil = mob.level().getGameTime() + RECOVERY;
        releaseMovement();
    }

    private void releaseMovement() {
        if (raisedArms) mob.setAggressive(false);
        raisedArms = false;
    }

    @Override public void stop() {
        releaseMovement();
        pending = null;
        recoverUntil = 0;
    }
}
