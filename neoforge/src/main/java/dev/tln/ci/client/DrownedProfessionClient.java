package dev.tln.ci.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.tln.ci.CombatBootstrap;
import dev.tln.ci.NativeProfessionVisuals;
import dev.tln.ci.NativeProfessionVisuals.Outfit;
import dev.tln.ci.NativeProfessionVisuals.Phase;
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
import net.minecraft.tags.ItemTags;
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
    private static final ModelLayerLocation GUARD = modelLayer("drowned_guard");
    private static final ModelLayerLocation ASSAULT = modelLayer("drowned_assault");
    private static final ModelLayerLocation CONTROL = modelLayer("drowned_control");
    private static final ModelLayerLocation BREACH = modelLayer("drowned_breach");
    private static final ResourceLocation GUARD_TEXTURE = texture("drowned_guard");
    private static final ResourceLocation ASSAULT_TEXTURE = texture("drowned_assault");

    private DrownedProfessionClient() {}

    private static ModelLayerLocation modelLayer(String id) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(CombatBootstrap.MOD_ID, id), "uniform");
    }

    private static ResourceLocation texture(String id) {
        return ResourceLocation.fromNamespaceAndPath(CombatBootstrap.MOD_ID, "textures/entity/role/" + id + ".png");
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(GUARD, DrownedProfessionClient::guardModel);
        event.registerLayerDefinition(ASSAULT, DrownedProfessionClient::assaultModel);
        event.registerLayerDefinition(CONTROL, DrownedProfessionClient::controlModel);
        event.registerLayerDefinition(BREACH, DrownedProfessionClient::breachModel);
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        if (event.getRenderer(EntityType.DROWNED) instanceof LivingEntityRenderer<?, ?> renderer
                && renderer.getModel() instanceof HumanoidModel<?>) {
            addUniform(renderer, event.getEntityModels().bakeLayer(GUARD), Outfit.GUARD, GUARD_TEXTURE);
            addUniform(renderer, event.getEntityModels().bakeLayer(ASSAULT), Outfit.ASSAULT, ASSAULT_TEXTURE);
            addUniform(renderer, event.getEntityModels().bakeLayer(CONTROL), Outfit.CONTROL, GUARD_TEXTURE);
            addUniform(renderer, event.getEntityModels().bakeLayer(BREACH), Outfit.BREACH, GUARD_TEXTURE);
        }
    }

    // The Drowned renderer type and model shape were both checked, including replacements from other mods.
    @SuppressWarnings("unchecked")
    private static void addUniform(LivingEntityRenderer<?, ?> renderer, ModelPart garment, Outfit outfit,
                                   ResourceLocation texture) {
        var humanoid = (LivingEntityRenderer<Drowned, HumanoidModel<Drowned>>) renderer;
        humanoid.addLayer(new Uniform(humanoid, garment, outfit, texture));
    }

    private static LayerDefinition guardModel() {
        var root = new MeshDefinition();
        root.getRoot().addOrReplaceChild("right_shoulder", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5f, -3.35f, -2.65f, 5, 2, 5)
                .texOffs(0, 8).addBox(-4.0f, -1.35f, -2.5f, 4, 3, 5), PartPose.ZERO);
        root.getRoot().addOrReplaceChild("left_shoulder", CubeListBuilder.create()
                .texOffs(0, 0).mirror().addBox(-.5f, -3.35f, -2.65f, 5, 2, 5)
                .texOffs(0, 8).addBox(0, -1.35f, -2.5f, 4, 3, 5), PartPose.ZERO);
        root.getRoot().addOrReplaceChild("body_piece", CubeListBuilder.create()
                .texOffs(0, 18).addBox(-2.0f, 2.5f, -3.4f, 4, 2, 1)
                .texOffs(11, 18).addBox(-.5f, 2.5f, -3.7f, 1, 2, 1), PartPose.ZERO);
        return LayerDefinition.create(root, 32, 32);
    }

    private static LayerDefinition assaultModel() {
        var root = new MeshDefinition();
        root.getRoot().addOrReplaceChild("right_shoulder", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.2f, -3.55f, -1.9f, 3, 2, 4)
                .texOffs(14, 0).addBox(-3.65f, -4.2f, -.9f, 2, 1, 3), PartPose.ZERO);
        root.getRoot().addOrReplaceChild("left_shoulder", CubeListBuilder.create().mirror()
                .texOffs(0, 0).addBox(.2f, -3.55f, -1.9f, 3, 2, 4)
                .texOffs(14, 0).addBox(1.65f, -4.2f, -.9f, 2, 1, 3), PartPose.ZERO);
        root.getRoot().addOrReplaceChild("body_piece", CubeListBuilder.create()
                .texOffs(0, 8).addBox(-4.2f, 8.8f, -2.65f, 8.4f, 1.7f, 5.3f)
                .texOffs(0, 18).addBox(-3.6f, 10.4f, 2.2f, 3.1f, 4.1f, 1.2f)
                .texOffs(10, 18).addBox(.5f, 10.4f, 2.2f, 3.1f, 3.1f, 1.2f), PartPose.ZERO);
        return LayerDefinition.create(root, 32, 32);
    }

    private static LayerDefinition controlModel() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        root.addOrReplaceChild("right_shoulder", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("left_shoulder", CubeListBuilder.create(), PartPose.ZERO);
        var harness = root.addOrReplaceChild("body_piece", CubeListBuilder.create()
                .texOffs(0, 8).addBox(-4.5f, 8, -2.8f, 9, 1.5f, 5.6f)
                .texOffs(0, 0).addBox(-5.3f, 9, -.5f, 4, 4, 3)
                .texOffs(11, 18).addBox(3.6f, 9.1f, -2.5f, 2, 2, 1), PartPose.ZERO);
        for (int side : new int[]{-1, 1}) {
            var links = CubeListBuilder.create();
            for (int i = 0; i < 4; i++)
                links.texOffs(0, 18).addBox(-.65f, -3.5f + i * 1.8f, 0, 1.3f, 1.35f, .5f);
            harness.addOrReplaceChild("chain_" + side, links,
                    PartPose.offsetAndRotation(0, 4.1f, -3.35f - (side + 1) * .2f, 0, 0, side * .62f));
        }
        return LayerDefinition.create(mesh, 32, 32);
    }

    private static LayerDefinition breachModel() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        root.addOrReplaceChild("right_shoulder", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("left_shoulder", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("head_piece", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.35f, -6.8f, -4.35f, 8.7f, 1.5f, 8.7f), PartPose.ZERO);
        root.addOrReplaceChild("body_piece", CubeListBuilder.create()
                .texOffs(0, 8).addBox(-2.9f, 2, -3.4f, 5.8f, 10, 1)
                .texOffs(0, 18).addBox(-2.9f, 8.4f, 3, 2, 3.5f, 1.7f)
                .texOffs(8, 18).addBox(.9f, 8.4f, 3, 2, 3.5f, 1.7f)
                .texOffs(14, 18).addBox(2.6f, 6, -3.7f, 1.3f, 2.5f, 1.4f), PartPose.ZERO);
        return LayerDefinition.create(mesh, 36, 32);
    }

    public static void pose(Drowned drowned, HumanoidModel<?> model, float ageInTicks) {
        var state = NativeProfessionVisuals.state(drowned);
        if (state.outfit() == Outfit.NONE || drowned.isBaby() || state.phase() == Phase.IDLE) return;
        float elapsed = Math.max(0, drowned.level().getGameTime() - state.since() + ageInTicks - drowned.tickCount);
        if (state.outfit() == Outfit.GUARD && drowned.getOffhandItem().is(Items.SHIELD))
            poseGuard(drowned, model, state.phase(), elapsed);
        else if (state.outfit() == Outfit.ASSAULT && drowned.getMainHandItem().is(Items.TRIDENT))
            poseAssault(drowned, model, state.phase(), elapsed);
        else if (state.outfit() == Outfit.CONTROL && drowned.getMainHandItem().is(Items.CHAIN)
                && drowned.getOffhandItem().is(Items.LEAD)) {
            boolean left = drowned.getMainArm() == HumanoidArm.LEFT;
            var chain = left ? model.leftArm : model.rightArm;
            var lead = left ? model.rightArm : model.leftArm;
            boolean drawing = state.phase() == Phase.CHAIN_READY;
            float weight = drawing ? Mth.clamp(elapsed / 16, 0, 1) : 1 - Mth.clamp(elapsed / 10, 0, 1);
            chain.xRot = Mth.lerp(weight, chain.xRot, drawing ? -.75f : -1.8f);
            chain.yRot = Mth.lerp(weight, chain.yRot, drawing ? (left ? .5f : -.5f) : 0);
            lead.xRot = Mth.lerp(weight, lead.xRot, -.92f);
        } else if (state.outfit() == Outfit.BREACH && drowned.getMainHandItem().is(ItemTags.PICKAXES)
                && drowned.getOffhandItem().is(ItemTags.AXES)) {
            boolean recovering = state.phase() == Phase.BREACH_RECOVER;
            boolean left = (drowned.getMainArm() == HumanoidArm.LEFT) != (state.phase() == Phase.BREACH_AXE);
            float weight = recovering ? 1 - Mth.clamp(elapsed / 14, 0, 1) : 1;
            var tool = left ? model.leftArm : model.rightArm;
            tool.xRot -= .42f * weight;
            tool.yRot += (left ? .18f : -.18f) * weight;
        }
    }

    private static void poseGuard(Drowned drowned, HumanoidModel<?> model, Phase phase, float elapsed) {
        float reach = switch (phase) {
            case RAISE -> Mth.clamp(elapsed / 5, 0, 1);
            case BLOCK, BASH_WINDUP, BASH -> 1;
            case RECOVER -> 1 - Mth.clamp(elapsed / 10, 0, 1);
            default -> 0;
        };
        if (reach == 0) return;

        boolean left = drowned.getMainArm() == HumanoidArm.RIGHT;
        ModelPart shield = left ? model.leftArm : model.rightArm;
        float side = left ? 1 : -1;
        float pull = phase == Phase.BASH_WINDUP ? Mth.clamp(elapsed / 4, 0, 1) : 0;
        float push = phase == Phase.BASH ? 1 - Mth.clamp(elapsed / 4, 0, 1) : 0;
        shield.xRot = Mth.lerp(reach, shield.xRot, -.95f + .23f * pull - .52f * push);
        shield.yRot = Mth.lerp(reach, shield.yRot, side * (.33f + .18f * pull));
        shield.zRot = Mth.lerp(reach, shield.zRot, side * .11f);
        shield.z += (.65f * pull - 1.8f * push) * reach;
    }

    private static void poseAssault(Drowned drowned, HumanoidModel<?> model, Phase phase, float elapsed) {
        boolean left = drowned.getMainArm() == HumanoidArm.LEFT;
        ModelPart weapon = left ? model.leftArm : model.rightArm;
        ModelPart free = left ? model.rightArm : model.leftArm;
        float side = left ? 1 : -1;
        float blend = switch (phase) {
            case CHARGE_READY -> Mth.clamp(elapsed / 12, 0, 1);
            case CHARGING, CHARGE_HIT -> 1;
            case CHARGE_RECOVER -> 1 - Mth.clamp(elapsed / 6, 0, 1);
            default -> 0;
        };
        if (blend == 0) return;

        float thrust = phase == Phase.CHARGE_HIT ? 1 - Mth.clamp(elapsed / 4, 0, 1) : 0;
        if (phase == Phase.CHARGE_READY) {
            weapon.xRot = Mth.lerp(blend, weapon.xRot, -2.25f);
            weapon.yRot = Mth.lerp(blend, weapon.yRot, side * -.34f);
            free.xRot = Mth.lerp(blend, free.xRot, -.72f);
            return;
        }
        // In the vanilla swimming transform, the raised arm points along the direction of travel.
        weapon.xRot = Mth.lerp(blend, weapon.xRot, -2.88f - .22f * thrust);
        weapon.yRot = Mth.lerp(blend, weapon.yRot, side * .06f);
        weapon.zRot = Mth.lerp(blend, weapon.zRot, side * .08f);
        weapon.z -= thrust * 1.5f;
        free.xRot = Mth.lerp(blend, free.xRot, .12f);
    }

    private static final class Uniform extends RenderLayer<Drowned, HumanoidModel<Drowned>> {
        private final ModelPart right, left, body, head;
        private final Outfit outfit;
        private final ResourceLocation texture;

        Uniform(LivingEntityRenderer<Drowned, HumanoidModel<Drowned>> renderer, ModelPart garment,
                Outfit outfit, ResourceLocation texture) {
            super(renderer);
            right = garment.getChild("right_shoulder");
            left = garment.getChild("left_shoulder");
            body = garment.getChild("body_piece");
            head = garment.hasChild("head_piece") ? garment.getChild("head_piece") : null;
            this.outfit = outfit;
            this.texture = texture;
        }

        @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, Drowned drowned,
                                      float limbSwing, float limbAmount, float partialTick, float age,
                                      float yaw, float pitch) {
            if (drowned.isInvisible() || drowned.isBaby() || NativeProfessionVisuals.state(drowned).outfit() != outfit) return;
            var model = getParentModel();
            var buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
            int overlay = LivingEntityRenderer.getOverlayCoords(drowned, 0);
            right.copyFrom(model.rightArm);
            left.copyFrom(model.leftArm);
            body.copyFrom(model.body);
            right.render(pose, buffer, light, overlay);
            left.render(pose, buffer, light, overlay);
            body.render(pose, buffer, light, overlay);
            if (head != null) {
                head.copyFrom(model.head);
                head.render(pose, buffer, light, overlay);
            }
        }
    }
}
