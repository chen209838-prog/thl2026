package dev.tln.ci;

import net.minecraft.core.BlockPos;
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
    private static final int RECOVERY = 12;
    private final Skeleton skeleton;
    private final Predicate<BlockPos> region;
    private LivingEntity target;
    private long releaseAt;
    private long endAt;
    private boolean drawing;
    private boolean previousAggression;
    private boolean suppressing;

    NativeSkeletonBowSkill(Skeleton skeleton, Predicate<BlockPos> region) {
        this.skeleton = skeleton;
        this.region = region;
    }

    static boolean handles(Skeleton skeleton, String profile) {
        return switch (profile) {
            case "retreat" -> hasRole(skeleton, "sniper");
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
        return distance >= 16 && distance <= (suppressing ? 144 : 324) && Math.abs(skeleton.getY() - enemy.getY()) <= 4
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
        if (!canAim(enemy) || !clearLane(enemy)) return false;
        target = enemy;
        releaseAt = skeleton.level().getGameTime() + (suppressing ? SUPPRESSION_WINDUP : SNIPER_WINDUP);
        endAt = releaseAt + RECOVERY;
        return true;
    }

    @Override boolean active() {
        if (endAt == 0) return false;
        if (!skeleton.isAlive() || skeleton.isRemoved() || skeleton.isNoAi() || !hasRole(skeleton, suppressing ? "suppress" : "sniper")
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
        if (!canFire) return;
        if (suppressing) fireSuppressionArrow(enemy);
        else skeleton.performRangedAttack(enemy, 1);
    }

    private void fireSuppressionArrow(LivingEntity enemy) {
        var bow = skeleton.getMainHandItem();
        var ammo = skeleton.getProjectile(bow);
        if (!(bow.getItem() instanceof BowItem item) || ammo.isEmpty()) return;
        var arrow = item.customArrow(ProjectileUtil.getMobArrow(skeleton, ammo, 1, bow), ammo, bow);
        arrow.getPersistentData().putUUID(SUPPRESSION_TARGET, enemy.getUUID());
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
