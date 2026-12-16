package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.sounds.SoundEvents;

import java.util.function.Predicate;

final class NativeSkeletonBowSkill extends NativeProfessionGoal {
    static final String SUPPRESSION_TARGET = "tln_ci_suppression_target";
    private static final int SNIPER_WINDUP = 24, SUPPRESSION_WINDUP = 16;
    static final String SKIRMISH_ARROW = "tln_ci_skirmish_arrow";
    private static final int SKIRMISH_WINDUP = 12, SKIRMISH_LIMIT = 40;
    private static final int RECOVERY = 12;
    private final Skeleton skeleton;
    private final Predicate<BlockPos> region;
    private LivingEntity target;
    private long releaseAt;
    private long endAt;
    private boolean drawing;
    private boolean previousAggression;
    private boolean suppressing;
    private boolean skirmishing;
    private Path flankPath;
    private Vec3 flankStart;

    NativeSkeletonBowSkill(Skeleton skeleton, Predicate<BlockPos> region) {
        this.skeleton = skeleton;
        this.region = region;
    }

    static boolean handles(Skeleton skeleton, String profile) {
        return switch (profile) {
            case "retreat" -> hasRole(skeleton, "sniper");
            case "flank" -> hasRole(skeleton, "skirmish");
            case "cover" -> hasRole(skeleton, "suppress");
            default -> false;
        };
    }

    static boolean hasRole(Skeleton skeleton, String name) {
        return skeleton.getType() == EntityType.SKELETON
                && MobState.read(skeleton.getPersistentData()).filter(role ->
                role.species().equals("minecraft:skeleton") && role.role().equals(name)).isPresent();
    }

    @Override int cooldown() { return 200; }

    private boolean canAim(LivingEntity enemy) {
        if (enemy == null || enemy != skeleton.getTarget() || !NativeSkills.enemy(skeleton, enemy)
                || NativeIllusions.illusion(enemy) || !skeleton.getMainHandItem().is(Items.BOW)
                || skeleton.isPassenger() || skeleton.isInWater() || skeleton.isInLava()
                || !region.test(skeleton.blockPosition()) || !region.test(enemy.blockPosition())) return false;
        double distance = skeleton.distanceToSqr(enemy);
        return distance >= (skirmishing ? 6.25 : 16) && distance <= (suppressing || skirmishing ? 144 : 324) && Math.abs(skeleton.getY() - enemy.getY()) <= 4
                && skeleton.hasLineOfSight(enemy);
    }

    private boolean clearLane(LivingEntity enemy) {
        var start = skeleton.getEyePosition();
        var end = enemy.getBoundingBox().getCenter();
        var area = skeleton.getBoundingBox().expandTowards(end.subtract(start)).inflate(.35);
        return skeleton.level().getEntitiesOfClass(LivingEntity.class, area, entity ->
                entity != skeleton && entity != enemy && entity.isAlive() && !entity.isSpectator()
                        && entity.getBoundingBox().inflate(.2).clip(start, end).isPresent()).isEmpty();
    }

    @Override boolean offer(LivingEntity enemy) {
        if (active() || skeleton.isNoAi()) return false;
        suppressing = hasRole(skeleton, "suppress");
        skirmishing = hasRole(skeleton, "skirmish");
        if (!canAim(enemy) || (!skirmishing && !clearLane(enemy))) return false;
        if (skirmishing) {
            flankPath = findFlank(enemy);
            if (flankPath == null) return false;
        }
        target = enemy;
        long now = skeleton.level().getGameTime();
        releaseAt = now + (skirmishing ? SKIRMISH_WINDUP : suppressing ? SUPPRESSION_WINDUP : SNIPER_WINDUP);
        endAt = skirmishing ? now + SKIRMISH_LIMIT : releaseAt + RECOVERY;
        return true;
    }

    private Path findFlank(LivingEntity enemy) {
        if (!(skeleton.level() instanceof ServerLevel level) || !NativeTactics.canMove(skeleton)) return null;
        var start = skeleton.position();
        var facing = enemy.position().subtract(start);
        for (int side : new int[]{1, -1}) {
            var offset = NativeTactics.vector("flank", facing, side);
            if (offset == null) return null;
            // Keep the maneuver lateral so it does not cross the target or close into melee.
            var forward = new Vec3(facing.x, 0, facing.z).normalize().scale(2);
            var destination = BlockPos.containing(start.add(offset.subtract(forward)));
            if (!safeNode(level, destination)) continue;
            var path = skeleton.getNavigation().createPath(destination, 0);
            if (path == null || !path.canReach() || path.getNodeCount() > 12) continue;
            boolean safe = true;
            for (int i = 0; i < path.getNodeCount(); i++) {
                if (!safeNode(level, path.getNode(i).asBlockPos())) { safe = false; break; }
            }
            if (safe) return path;
        }
        return null;
    }

    private boolean safeNode(ServerLevel level, BlockPos pos) {
        return level.hasChunkAt(pos) && Math.abs(skeleton.getY() - pos.getY()) <= 1
                && region.test(pos) && NativeSquads.safeGround(level, pos);
    }

    @Override boolean active() {
        if (endAt == 0) return false;
        if (!skeleton.isAlive() || skeleton.isRemoved() || skeleton.isNoAi() || !hasRole(skeleton, skirmishing ? "skirmish" : suppressing ? "suppress" : "sniper")
                || skeleton.level().getGameTime() >= endAt) {
            stop();
            return false;
        }
        return true;
    }

    @Override public void start() {
        if (target == null) return;
        skeleton.getNavigation().stop();
        if (skirmishing) {
            flankStart = skeleton.position();
            if (!skeleton.getNavigation().moveTo(flankPath, 1.1)) { interrupt(); return; }
            flankPath = skeleton.getNavigation().getPath();
        }
        previousAggression = skeleton.isAggressive();
        skeleton.setAggressive(true);
        skeleton.startUsingItem(InteractionHand.MAIN_HAND);
        drawing = true;
    }

    @Override public void tick() {
        if (target == null) return;
        if (!drawing || !skeleton.isUsingItem() || !canAim(target)) {
            interrupt();
            return;
        }
        if (skirmishing && (!(skeleton.level() instanceof ServerLevel level) || flankPath == null
                || skeleton.getNavigation().getPath() != flankPath
                || !safeNode(level, flankPath.getTarget())
                || (!flankPath.isDone() && !safeNode(level, flankPath.getNextNode().asBlockPos())))) {
            interrupt();
            return;
        }
        skeleton.getLookControl().setLookAt(target, 30, 30);
        if (skeleton.level().getGameTime() < releaseAt) return;
        if (skirmishing && (skeleton.getNavigation().getPath() != flankPath
                || skeleton.position().distanceToSqr(flankStart) < .75 * .75)) return;
        var enemy = target;
        boolean canFire = clearLane(enemy);
        interrupt();
        if (!canFire) return;
        if (suppressing || skirmishing) fireSkillArrow(enemy);
        else skeleton.performRangedAttack(enemy, 1);
    }

    private void fireSkillArrow(LivingEntity enemy) {
        var bow = skeleton.getMainHandItem();
        var ammo = skeleton.getProjectile(bow);
        if (!(bow.getItem() instanceof BowItem item) || ammo.isEmpty()) return;
        var arrow = item.customArrow(ProjectileUtil.getMobArrow(skeleton, ammo, 1, bow), ammo, bow);
        if (suppressing) arrow.getPersistentData().putUUID(SUPPRESSION_TARGET, enemy.getUUID());
        else arrow.getPersistentData().putBoolean(SKIRMISH_ARROW, true);
        double dx = enemy.getX() - arrow.getX();
        double dz = enemy.getZ() - arrow.getZ();
        double dy = enemy.getY(1.0 / 3) - arrow.getY();
        arrow.shoot(dx, dy + Math.hypot(dx, dz) * .18, dz, 1.6f, 1f);
        if (skeleton.level().addFreshEntity(arrow)) skeleton.playSound(SoundEvents.SKELETON_SHOOT, 1, 1);
    }

    @Override void interrupt() {
        if (target == null) return;
        target = null;
        clearBow();
        clearFlank();
        endAt = skeleton.level().getGameTime() + RECOVERY;
    }

    private void clearBow() {
        if (drawing && skeleton.isUsingItem() && skeleton.getUsedItemHand() == InteractionHand.MAIN_HAND)
            skeleton.stopUsingItem();
        if (drawing) skeleton.setAggressive(previousAggression);
        drawing = false;
    }

    private void clearFlank() {
        if (flankPath != null && skeleton.getNavigation().getPath() == flankPath) skeleton.getNavigation().stop();
        flankPath = null;
        flankStart = null;
    }

    @Override public void stop() {
        clearBow();
        clearFlank();
        target = null;
        endAt = 0;
    }
}
