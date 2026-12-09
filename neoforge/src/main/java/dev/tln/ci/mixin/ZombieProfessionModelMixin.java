package dev.tln.ci.mixin;

import dev.tln.ci.NativeProfessionVisuals;
import net.minecraft.client.model.AbstractZombieModel;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Zombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractZombieModel.class)
abstract class ZombieProfessionModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/monster/Monster;FFFFF)V", at = @At("TAIL"))
    private void tln$poseRally(Monster entity, float limbSwing, float limbAmount, float age,
                              float yaw, float pitch, CallbackInfo ci) {
        if (!(entity instanceof Zombie zombie) || zombie.getType() != EntityType.ZOMBIE || zombie.isBaby()
                || !zombie.getMainHandItem().is(ItemTags.SWORDS)) return;
        var visual = NativeProfessionVisuals.state(zombie);
        if (visual.phase() != NativeProfessionVisuals.Phase.ZOMBIE_RALLY) return;
        var model = (AbstractZombieModel<?>) (Object) this;
        boolean left = zombie.getMainArm() == HumanoidArm.LEFT;
        var sword = left ? model.leftArm : model.rightArm;
        float elapsed = zombie.level().getGameTime() - visual.since() + age - zombie.tickCount;
        float lift = Mth.clamp(elapsed / 5, 0, 1);
        sword.xRot = Mth.lerp(lift, sword.xRot, -2.42f);
        sword.zRot = Mth.lerp(lift, sword.zRot, left ? -.28f : .28f);
    }
}
