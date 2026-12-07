package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** An aimed chain throw and a short, grounded pull for ordinary zombie controllers. */
final class NativeZombieControl extends NativeProfessionGoal {
    static final int WINDUP = 14, RECOVERY = 10, COOLDOWN = 200, SLOWDOWN = 30;
    private static final double MIN_RANGE = 2.5, MAX_RANGE = 5, MAX_HEIGHT = 1;
    private static final double PULL = .42, CHECK_DISTANCE = 1.2;
    private static final double HORIZONTAL_DRAG = .91;

    private record Throw(LivingEntity target, Vec3 origin, Vec3 direction, long releaseAt) {}

    private final Mob mob;
    private Throw pending;
    private long recoverUntil;
    private boolean raisedArms;

    NativeZombieControl(Mob mob) {
        this.mob = mob;
    }

    static boolean handles(Mob mob, String profile) {
        return profile.equals("pull") && isController(mob);
    }

    private static boolean isController(Mob mob) {
        return mob.getType() == EntityType.ZOMBIE && MobState.read(mob.getPersistentData())
                .filter(state -> state.species().equals("minecraft:zombie") && state.role().equals("control")).isPresent();
    }

    @Override int cooldown() { return COOLDOWN; }

    @Override boolean offer(LivingEntity target) {
        if (active() || mob.isNoAi() || !isController(mob) || !combatReady(target) || NativeSkills.controlled(target)) return false;
        var origin = launchPoint();
        var direction = target.getBoundingBox().getCenter().subtract(origin).normalize();
        pending = new Throw(target, origin, direction, mob.level().getGameTime() + WINDUP);
        return true;
    }

    private boolean combatReady(LivingEntity target) {
        return mob.level() instanceof ServerLevel level && target != null && mob.getTarget() == target && !mob.isBaby()
                && mob.getMainHandItem().is(Items.CHAIN) && Math.abs(mob.getY() - target.getY()) <= MAX_HEIGHT
                && inRange(target) && !NativeIllusions.illusion(target) && NativeSkills.enemy(mob, target)
                && onLand(level, mob) && onLand(level, target);
    }

    private static boolean onLand(ServerLevel level, LivingEntity entity) {
        if (entity.isInWater() || entity.isInLava() || entity.isPassenger() || entity.isVehicle()) return false;
        // A motionless entity can clear onGround between movement updates.
        var below = entity.getBoundingBox().move(0, -.04, 0);
        return loaded(level, below) && level.getBlockCollisions(entity, below).iterator().hasNext();
    }

    private boolean inRange(LivingEntity target) {
        double distance = mob.distanceToSqr(target);
        return distance >= MIN_RANGE * MIN_RANGE && distance <= MAX_RANGE * MAX_RANGE;
    }

    private Vec3 launchPoint() {
        return mob.position().add(0, mob.getBbHeight() * .66, 0);
    }

    @Override boolean active() {
        if (pending == null && recoverUntil == 0) return false;
        long now = mob.level().getGameTime();
        if (!mob.isAlive() || mob.isRemoved() || mob.isNoAi() || !isController(mob)
                || (pending == null ? now >= recoverUntil : now > pending.releaseAt() + 4)) {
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
        var shot = pending;
        if (!combatReady(shot.target()) || launchPoint().distanceToSqr(shot.origin()) > .49) {
            interrupt();
            return;
        }
        var from = launchPoint();
        var end = from.add(shot.direction().scale(MAX_RANGE + .25));
        mob.getLookControl().setLookAt(end.x, end.y, end.z);
        if (mob.level().getGameTime() < shot.releaseAt()) return;

        var target = shot.target();
        interrupt();
        mob.swing(InteractionHand.MAIN_HAND, true);
        if (hits((ServerLevel) mob.level(), from, end, target)
                && NativeSkills.effect(mob, target, MobEffects.MOVEMENT_SLOWDOWN, SLOWDOWN) && combatReady(target)) {
            pull((ServerLevel) mob.level(), target);
        }
    }

    private boolean hits(ServerLevel level, Vec3 from, Vec3 end, LivingEntity target) {
        var search = new AABB(from, end).inflate(.4);
        if (!loaded(level, search)) return false;
        var block = level.clip(new ClipContext(from, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob));
        var hit = ProjectileUtil.getEntityHitResult(level, mob, from, block.getLocation(), search,
                entity -> entity instanceof LivingEntity living && living.isAlive() && entity.isPickable(), 0);
        return hit != null && hit.getEntity() == target;
    }

    private void pull(ServerLevel level, LivingEntity target) {
        var toward = mob.position().subtract(target.position()).multiply(1, 0, 1).normalize();
        var swept = target.getBoundingBox().expandTowards(toward.scale(CHECK_DISTANCE));
        if (!loaded(level, swept) || !level.noCollision(target, swept)) return;
        // Check the floor across the short pull, so the impulse does not drag a target into a gap.
        double friction = 0;
        for (int i = 0; i <= 3; i++) {
            var foot = BlockPos.containing(target.position().add(toward.scale(i * CHECK_DISTANCE / 3)));
            if (!NativeSquads.safeGround(level, foot)) return;
            var floor = foot.below();
            friction = Math.max(friction, level.getBlockState(floor).getFriction(level, floor, target));
        }
        double drag = friction * HORIZONTAL_DRAG;
        if (!Double.isFinite(drag) || drag >= 1) return;
        // Account for one tick of air drag followed by the slowest decay along the checked floor.
        double speedLimit = CHECK_DISTANCE / (1 + HORIZONTAL_DRAG / (1 - drag));
        double current = Math.max(0, target.getDeltaMovement().dot(toward));
        double strength = Math.min(PULL * (1 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)), speedLimit - current);
        if (strength <= 0) return;
        target.push(toward.scale(strength));
        target.hurtMarked = true;
    }

    private static boolean loaded(ServerLevel level, AABB box) {
        return level.hasChunksAt(BlockPos.containing(box.minX, box.minY, box.minZ),
                BlockPos.containing(box.maxX, box.maxY, box.maxZ));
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
        pending = null;
        recoverUntil = 0;
        lowerArms();
    }
}
