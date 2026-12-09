package dev.tln.ci.mixin;

import dev.tln.ci.NativeProfessionVisuals;
import net.minecraft.client.model.AbstractZombieModel;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractZombieModel.class)
abstract class ZombieProfessionModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/monster/Monster;FFFFF)V", at = @At("TAIL"))
    private void tln$poseProfession(Monster entity, float limbSwing, float limbAmount, float age,
                              float yaw, float pitch, CallbackInfo ci) {
        if (!(entity instanceof Zombie zombie) || zombie.isBaby()
                || (zombie.getType() != EntityType.ZOMBIE && zombie.getType() != EntityType.HUSK)) return;
        var visual = NativeProfessionVisuals.state(zombie);
        var model = (AbstractZombieModel<?>) (Object) this;
        boolean left = zombie.getMainArm() == HumanoidArm.LEFT;
        var weaponArm = left ? model.leftArm : model.rightArm;
        if ((visual.outfit() == NativeProfessionVisuals.Outfit.ZOMBIE_GUARD
                || visual.outfit() == NativeProfessionVisuals.Outfit.HUSK_GUARD) && zombie.isUsingItem()
                && zombie.getUsedItemHand() == InteractionHand.OFF_HAND && zombie.getUseItem().is(Items.SHIELD)) {
            var shieldArm = left ? model.rightArm : model.leftArm;
            shieldArm.xRot = -.94f + Math.clamp(model.head.xRot, -.45f, .45f);
            shieldArm.yRot = left ? -.48f : .48f;
            return;
        }
        float elapsed = zombie.level().getGameTime() - visual.since() + age - zombie.tickCount;
        if (visual.phase() == NativeProfessionVisuals.Phase.ZOMBIE_RALLY
                && zombie.getMainHandItem().is(ItemTags.SWORDS)) {
            float lift = Mth.clamp(elapsed / 5, 0, 1);
            weaponArm.xRot = Mth.lerp(lift, weaponArm.xRot, -2.42f);
            weaponArm.zRot = Mth.lerp(lift, weaponArm.zRot, left ? -.28f : .28f);
        } else if (zombie.getMainHandItem().is(ItemTags.AXES) && !zombie.swinging) {
            switch (visual.phase()) {
                case ZOMBIE_AXE_READY -> {
                    float lift = Mth.clamp(elapsed / 8, 0, 1);
                    weaponArm.xRot = Mth.lerp(lift, weaponArm.xRot, -2.65f);
                    weaponArm.zRot = Mth.lerp(lift, weaponArm.zRot, left ? -.34f : .34f);
                }
                case ZOMBIE_AXE_RUN -> {
                    weaponArm.xRot = -2.35f + .10f * Mth.cos(limbSwing);
                    weaponArm.zRot = left ? -.34f : .34f;
                }
                case ZOMBIE_AXE_RECOVER -> {
                    float settle = Mth.clamp(elapsed / 10, 0, 1);
                    weaponArm.xRot = Mth.lerp(settle, -.8f, weaponArm.xRot);
                }
                default -> {}
            }
        }
    }
}
