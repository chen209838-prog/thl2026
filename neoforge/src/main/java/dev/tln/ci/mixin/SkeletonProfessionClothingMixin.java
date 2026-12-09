package dev.tln.ci.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.tln.ci.NativeProfessionVisuals;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.SkeletonClothingLayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkeletonClothingLayer.class)
abstract class SkeletonProfessionClothingMixin {
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/Mob;FFFFFF)V",
            at = @At("HEAD"), cancellable = true)
    private void tln$replaceSpeciesClothing(PoseStack pose, MultiBufferSource buffers, int light, Mob mob,
                                          float limbSwing, float limbAmount, float partialTick, float age,
                                          float yaw, float pitch, CallbackInfo ci) {
        if ((mob.getType() == EntityType.STRAY || mob.getType() == EntityType.BOGGED) &&
                NativeProfessionVisuals.state(mob).outfit() != NativeProfessionVisuals.Outfit.NONE) ci.cancel();
    }
}
