package dev.tln.ci.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.tln.ci.client.SpiderProfessionColors;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.layers.SpiderEyesLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Spider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EyesLayer.class)
abstract class ProfessionEyesTintMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void tln$tintSpiderEyes(PoseStack pose, MultiBufferSource buffers, int light, Entity entity,
                                    float limbSwing, float limbAmount, float partialTick, float age,
                                    float yaw, float pitch, CallbackInfo ci) {
        if (!(entity instanceof Spider spider) || !((Object) this instanceof SpiderEyesLayer<?, ?> layer)) return;
        var palette = SpiderProfessionColors.palette(spider);
        var renderType = SpiderProfessionColors.eyesLayer();
        if (palette == null || renderType == null) return;
        layer.getParentModel().renderToBuffer(pose, buffers.getBuffer(renderType),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, palette.eyes());
        ci.cancel();
    }
}
