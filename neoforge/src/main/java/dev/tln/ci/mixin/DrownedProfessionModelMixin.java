package dev.tln.ci.mixin;

import dev.tln.ci.client.DrownedProfessionClient;
import net.minecraft.client.model.DrownedModel;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.Zombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DrownedModel.class)
abstract class DrownedProfessionModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/monster/Zombie;FFFFF)V", at = @At("TAIL"))
    private void tln$poseShield(Zombie entity, float limbSwing, float limbAmount, float age,
                               float yaw, float pitch, CallbackInfo ci) {
        if (entity instanceof Drowned drowned) DrownedProfessionClient.pose(drowned, (DrownedModel<?>) (Object) this, age);
    }
}
