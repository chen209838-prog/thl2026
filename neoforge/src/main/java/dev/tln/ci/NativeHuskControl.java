package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/** A chain-and-lead desert sand bind for the husk control profession. */
final class NativeHuskControl extends NativeProfessionGoal {
    static final int WINDUP = 16, RECOVERY = 12, COOLDOWN = 240;
    static final int SLOW_TICKS = 50, BLIND_TICKS = 30, CONTROL_TICKS = 80;
    private static final double MIN_RANGE = 2, MAX_RANGE = 4.5, MAX_HEIGHT = 1.5;
    private static final double EFFECT_RANGE = 4.5, HALF_ARC = Math.toRadians(52);
    private static final int MAX_TARGETS = 3;

    private record Cast(LivingEntity target, Vec3 origin, Vec3 direction, long releaseAt) {}

    private final Mob mob;
    private final Predicate<BlockPos> region;
    private Cast pending;
    private long recoverUntil;
    private boolean raisedArms;

    NativeHuskControl(Mob mob, Predicate<BlockPos> region) {
        this.mob = mob;
        this.region = region;
    }

    static boolean handles(Mob mob, String profile) {
        return profile.equals("sand_zone") && mob.getType() == EntityType.HUSK
                && MobState.read(mob.getPersistentData()).filter(state ->
                        state.species().equals("minecraft:husk") && state.role().equals("control")
                                && !state.extra()).isPresent();
    }

    @Override int cooldown() { return COOLDOWN; }

    @Override boolean offer(LivingEntity target) {
        if (active() || mob.isNoAi() || !mob.onGround() || !handles(mob, "sand_zone")
                || !combatReady(target)) return false;
        var direction = target.getBoundingBox().getCenter().subtract(mob.position()).multiply(1, 0, 1).normalize();
        if (direction.lengthSqr() < .99) return false;
        pending = new Cast(target, mob.position(), direction, mob.level().getGameTime() + WINDUP);
        return true;
    }

    private boolean combatReady(LivingEntity target) {
        if (!(mob.level() instanceof ServerLevel) || target == null || mob.getTarget() != target
                || !mob.isAlive() || mob.isRemoved() || mob.isBaby() || mob.isPassenger() || mob.isVehicle()
                || mob.isInWater() || mob.isInLava() || !mob.getMainHandItem().is(Items.CHAIN)
                || !mob.getOffhandItem().is(Items.LEAD) || !region.test(mob.blockPosition())
                || !region.test(target.blockPosition()) || Math.abs(target.getY() - mob.getY()) > MAX_HEIGHT
                || NativeIllusions.illusion(target) || NativeSkills.controlled(target)
                || !NativeSkills.enemy(mob, target)) return false;
        double distance = mob.distanceToSqr(target);
        return distance >= MIN_RANGE * MIN_RANGE && distance <= MAX_RANGE * MAX_RANGE;
    }

    @Override boolean active() {
        if (pending == null && recoverUntil == 0) return false;
        long now = mob.level().getGameTime();
        if (!mob.isAlive() || mob.isRemoved() || mob.isNoAi() || !handles(mob, "sand_zone")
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
        var cast = pending;
        if (!combatReady(cast.target()) || mob.position().distanceToSqr(cast.origin()) > .25) {
            interrupt();
            return;
        }
        mob.getLookControl().setLookAt(cast.target(), 30, 30);
        if (mob.getNavigation().isDone() && mob.level().getGameTime() >= cast.releaseAt()) {
            mob.swing(InteractionHand.MAIN_HAND);
            strike(cast);
            pending = null;
            recoverUntil = mob.level().getGameTime() + RECOVERY;
            lowerArms();
        }
    }

    private void strike(Cast cast) {
        if (!(mob.level() instanceof ServerLevel level)) return;
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class,
                mob.getBoundingBox().inflate(EFFECT_RANGE, MAX_HEIGHT, EFFECT_RANGE), entity ->
                        entity != mob && entity.isAlive() && !NativeIllusions.illusion(entity)
                                && mob.distanceToSqr(entity) <= EFFECT_RANGE * EFFECT_RANGE
                                && Math.abs(entity.getY() - mob.getY()) <= MAX_HEIGHT
                                && inArc(cast, entity) && region.test(entity.blockPosition())
                                && !NativeSkills.controlled(entity) && NativeSkills.enemy(mob, entity));
        targets.sort(Comparator.comparingDouble(mob::distanceToSqr));
        int hits = 0;
        for (var target : targets) {
            if (!mob.doHurtTarget(target)) continue;
            if (target.isAlive()) bind(target);
            if (++hits >= MAX_TARGETS) break;
        }
    }

    private void bind(LivingEntity target) {
        boolean slowed = target.addEffect(
                new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOW_TICKS, 2, false, true, true), mob);
        boolean blinded = target.addEffect(
                new MobEffectInstance(MobEffects.BLINDNESS, BLIND_TICKS, 0, false, true, true), mob);
        if (slowed || blinded)
            target.getPersistentData().putLong(NativeSkills.CONTROL, mob.level().getGameTime() + CONTROL_TICKS);
    }

    private static boolean inArc(Cast cast, LivingEntity target) {
        var delta = target.getBoundingBox().getCenter().subtract(cast.origin()).multiply(1, 0, 1);
        double distance = delta.length();
        return distance > 1.0e-4 && cast.direction().dot(delta.scale(1 / distance)) >= Math.cos(HALF_ARC);
    }

    @Override void interrupt() {
        if (pending == null) return;
        pending = null;
        recoverUntil = mob.level().getGameTime() + RECOVERY;
        lowerArms();
    }

    private void lowerArms() {
        if (raisedArms) mob.setAggressive(false);
        raisedArms = false;
    }

    @Override public void stop() {
        lowerArms();
        pending = null;
        recoverUntil = 0;
    }
}

