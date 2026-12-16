package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.item.Items;

import java.util.function.Predicate;

final class NativeSkeletonSniper extends NativeProfessionGoal {
    static final int WINDUP = 24;
    private static final int RECOVERY = 12;
    private final Skeleton skeleton;
    private final Predicate<BlockPos> region;
    private LivingEntity target;
    private long releaseAt;
    private long endAt;
    private boolean drawing;
    private boolean previousAggression;

    NativeSkeletonSniper(Skeleton skeleton, Predicate<BlockPos> region) {
        this.skeleton = skeleton;
        this.region = region;
    }

    static boolean handles(Skeleton skeleton, String profile) {
        return profile.equals("retreat") && skeleton.getType() == EntityType.SKELETON
                && MobState.read(skeleton.getPersistentData()).filter(role ->
                role.species().equals("minecraft:skeleton") && role.role().equals("sniper")).isPresent();
    }

    @Override int cooldown() { return 200; }

    private boolean canAim(LivingEntity enemy) {
        if (enemy == null || enemy != skeleton.getTarget() || !NativeSkills.enemy(skeleton, enemy)
                || NativeIllusions.illusion(enemy) || !skeleton.getMainHandItem().is(Items.BOW)
                || skeleton.isPassenger() || skeleton.isInWater() || skeleton.isInLava()
                || !region.test(skeleton.blockPosition()) || !region.test(enemy.blockPosition())) return false;
        double distance = skeleton.distanceToSqr(enemy);
        return distance >= 16 && distance <= 324 && Math.abs(skeleton.getY() - enemy.getY()) <= 4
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
        if (active() || skeleton.isNoAi() || !canAim(enemy) || !clearLane(enemy)) return false;
        target = enemy;
        releaseAt = skeleton.level().getGameTime() + WINDUP;
        endAt = releaseAt + RECOVERY;
        return true;
    }

    @Override boolean active() {
        if (endAt == 0) return false;
        if (!skeleton.isAlive() || skeleton.isRemoved() || skeleton.isNoAi() || !handles(skeleton, "retreat")
                || skeleton.level().getGameTime() >= endAt) {
            stop();
            return false;
        }
        return true;
    }

    @Override public void start() {
        if (target == null) return;
        skeleton.getNavigation().stop();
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
        skeleton.getLookControl().setLookAt(target, 30, 30);
        if (skeleton.level().getGameTime() < releaseAt) return;
        var enemy = target;
        boolean canFire = clearLane(enemy);
        interrupt();
        if (canFire) skeleton.performRangedAttack(enemy, 1);
    }

    @Override void interrupt() {
        if (target == null) return;
        target = null;
        clearBow();
        endAt = skeleton.level().getGameTime() + RECOVERY;
    }

    private void clearBow() {
        if (drawing && skeleton.isUsingItem() && skeleton.getUsedItemHand() == InteractionHand.MAIN_HAND)
            skeleton.stopUsingItem();
        if (drawing) skeleton.setAggressive(previousAggression);
        drawing = false;
    }

    @Override public void stop() {
        clearBow();
        target = null;
        endAt = 0;
    }
}
