package dev.tln.ci.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.tln.ci.CombatBootstrap;
import dev.tln.ci.NativeProfessionVisuals;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = CombatBootstrap.MOD_ID, value = Dist.CLIENT)
public final class DrownedProfessionClient {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            CombatBootstrap.MOD_ID, "textures/entity/role/drowned_guard.png");
    private static final ModelLayerLocation GUARD = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(CombatBootstrap.MOD_ID, "drowned_guard"), "uniform");

    private DrownedProfessionClient() {}

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(GUARD, DrownedProfessionClient::guardModel);
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        if (event.getRenderer(EntityType.DROWNED) instanceof LivingEntityRenderer<?, ?> renderer
                && renderer.getModel() instanceof HumanoidModel<?>) {
            addGuardLayer(renderer, event.getEntityModels().bakeLayer(GUARD));
        }
    }

    // The Drowned renderer type and model shape were both checked, including replacements from other mods.
    @SuppressWarnings("unchecked")
    private static void addGuardLayer(LivingEntityRenderer<?, ?> renderer, ModelPart garment) {
        var humanoid = (LivingEntityRenderer<Drowned, HumanoidModel<Drowned>>) renderer;
        humanoid.addLayer(new GuardUniform(humanoid, garment));
    }

    private static LayerDefinition guardModel() {
        var root = new MeshDefinition();
        root.getRoot().addOrReplaceChild("right_shoulder", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5f, -3.35f, -2.65f, 5, 2, 5)
                .texOffs(0, 8).addBox(-4.0f, -1.35f, -2.5f, 4, 3, 5), PartPose.ZERO);
        root.getRoot().addOrReplaceChild("left_shoulder", CubeListBuilder.create()
                .texOffs(0, 0).mirror().addBox(-.5f, -3.35f, -2.65f, 5, 2, 5)
                .texOffs(0, 8).addBox(0, -1.35f, -2.5f, 4, 3, 5), PartPose.ZERO);
        root.getRoot().addOrReplaceChild("clasp", CubeListBuilder.create()
                .texOffs(0, 18).addBox(-2.0f, 2.5f, -3.4f, 4, 2, 1)
                .texOffs(11, 18).addBox(-.5f, 2.5f, -3.7f, 1, 2, 1), PartPose.ZERO);
        return LayerDefinition.create(root, 32, 32);
    }

    public static void pose(Drowned drowned, HumanoidModel<?> model, float ageInTicks) {
        var state = NativeProfessionVisuals.state(drowned);
        if (!state.guard() || drowned.isBaby() || !drowned.getOffhandItem().is(Items.SHIELD)) return;
        float elapsed = Math.max(0, drowned.level().getGameTime() - state.since() + ageInTicks - drowned.tickCount);
        float reach = switch (state.phase()) {
            case RAISE -> Mth.clamp(elapsed / 5, 0, 1);
            case BLOCK, BASH_WINDUP, BASH -> 1;
            case RECOVER -> 1 - Mth.clamp(elapsed / 10, 0, 1);
            case IDLE -> 0;
        };
        if (reach == 0) return;

        boolean left = drowned.getMainArm() == HumanoidArm.RIGHT;
        ModelPart shield = left ? model.leftArm : model.rightArm;
        float side = left ? 1 : -1;
        float pull = state.phase() == NativeProfessionVisuals.Phase.BASH_WINDUP ? Mth.clamp(elapsed / 4, 0, 1) : 0;
        float push = state.phase() == NativeProfessionVisuals.Phase.BASH ? 1 - Mth.clamp(elapsed / 4, 0, 1) : 0;
        shield.xRot = Mth.lerp(reach, shield.xRot, -.95f + .23f * pull - .52f * push);
        shield.yRot = Mth.lerp(reach, shield.yRot, side * (.33f + .18f * pull));
        shield.zRot = Mth.lerp(reach, shield.zRot, side * .11f);
        shield.z += (.65f * pull - 1.8f * push) * reach;
    }

    private static final class GuardUniform extends RenderLayer<Drowned, HumanoidModel<Drowned>> {
        private final ModelPart right, left, clasp;

        GuardUniform(LivingEntityRenderer<Drowned, HumanoidModel<Drowned>> renderer, ModelPart garment) {
            super(renderer);
            right = garment.getChild("right_shoulder");
            left = garment.getChild("left_shoulder");
            clasp = garment.getChild("clasp");
        }

        @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, Drowned drowned,
                                      float limbSwing, float limbAmount, float partialTick, float age,
                                      float yaw, float pitch) {
            if (drowned.isInvisible() || drowned.isBaby() || !NativeProfessionVisuals.state(drowned).guard()) return;
            var model = getParentModel();
            var buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
            int overlay = LivingEntityRenderer.getOverlayCoords(drowned, 0);
            right.copyFrom(model.rightArm);
            left.copyFrom(model.leftArm);
            clasp.copyFrom(model.body);
            right.render(pose, buffer, light, overlay);
            left.render(pose, buffer, light, overlay);
            clasp.render(pose, buffer, light, overlay);
        }
    }
}
