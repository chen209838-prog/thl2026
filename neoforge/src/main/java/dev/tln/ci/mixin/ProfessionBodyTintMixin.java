package dev.tln.ci.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.tln.ci.client.SpiderProfessionColors;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Spider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LivingEntityRenderer.class)
abstract class ProfessionBodyTintMixin {
    @Redirect(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"))
    private void tln$tintSpider(EntityModel<?> model, PoseStack pose, VertexConsumer vertices, int light, int overlay, int color,
                                LivingEntity entity, float yaw, float partialTick, PoseStack renderPose,
                                MultiBufferSource buffers, int renderLight) {
        if (entity instanceof Spider spider) {
            var palette = SpiderProfessionColors.palette(spider);
            if (palette != null) color = FastColor.ARGB32.multiply(color, palette.body());
        }
        model.renderToBuffer(pose, vertices, light, overlay, color);
    }
}
