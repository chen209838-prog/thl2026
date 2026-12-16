package dev.tln.ci.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.tln.ci.CombatBootstrap;
import dev.tln.ci.NativeProfessionVisuals;
import dev.tln.ci.NativeProfessionVisuals.Outfit;
import dev.tln.ci.NativeProfessionVisuals.Phase;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.IllagerModel;
import net.minecraft.client.renderer.entity.IllagerRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.Mob;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ArmorItem;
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
    private static final ModelLayerLocation CAPTAIN = modelLayer("drowned_captain");
    private static final ModelLayerLocation ZOMBIE_CAPTAIN = modelLayer("zombie_captain");
    private static final ModelLayerLocation ZOMBIE_ASSAULT = modelLayer("zombie_assault");
    private static final ModelLayerLocation ZOMBIE_VILLAGER = modelLayer("zombie_villager_uniform");
    private static final ModelLayerLocation ILLAGER_SKIN = modelLayer("illager_uniform");
    private static final ModelLayerLocation ILLAGER_INNER = modelLayer("illager_inner");
    private static final ModelLayerLocation ILLAGER_OUTER = modelLayer("illager_outer");
    private static final ModelLayerLocation SKELETON = modelLayer("skeleton_uniform");
    private static final ModelLayerLocation INSIGNIA = modelLayer("drowned_armor_insignia");
    private static final ResourceLocation GUARD_TEXTURE = texture("drowned_guard");
    private static final ResourceLocation ASSAULT_TEXTURE = texture("drowned_assault");
    private static final ResourceLocation INSIGNIA_TEXTURE = texture("drowned_armor_insignia");

    private DrownedProfessionClient() {}

    private static ModelLayerLocation modelLayer(String id) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(CombatBootstrap.MOD_ID, id), "uniform");
    }

    private static ResourceLocation texture(String id) {
        return ResourceLocation.fromNamespaceAndPath(CombatBootstrap.MOD_ID, "textures/entity/role/" + id + ".png");
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(GUARD, DrownedProfessionClient::skinModel);
        event.registerLayerDefinition(ASSAULT, DrownedProfessionClient::skinModel);
        event.registerLayerDefinition(CONTROL, DrownedProfessionClient::skinModel);
        event.registerLayerDefinition(BREACH, DrownedProfessionClient::skinModel);
        event.registerLayerDefinition(CAPTAIN, DrownedProfessionClient::skinModel);
        event.registerLayerDefinition(ZOMBIE_CAPTAIN, DrownedProfessionClient::skinModel);
        event.registerLayerDefinition(ZOMBIE_ASSAULT, DrownedProfessionClient::skinModel);
        event.registerLayerDefinition(ZOMBIE_VILLAGER, DrownedProfessionClient::villagerSkinModel);
        event.registerLayerDefinition(ILLAGER_SKIN, DrownedProfessionClient::illagerSkinModel);
        event.registerLayerDefinition(ILLAGER_INNER, () -> illagerArmorModel(.5f));
        event.registerLayerDefinition(ILLAGER_OUTER, () -> illagerArmorModel(1f));
        event.registerLayerDefinition(SKELETON, DrownedProfessionClient::skeletonSkinModel);
        event.registerLayerDefinition(INSIGNIA, DrownedProfessionClient::insigniaModel);
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        if (!NativeProfessionVisuals.ENABLED) return;
        if (event.getRenderer(EntityType.DROWNED) instanceof LivingEntityRenderer<?, ?> renderer
                && renderer.getModel() instanceof HumanoidModel<?>) {
            addUniform(renderer, event.getEntityModels().bakeLayer(GUARD), Outfit.GUARD, GUARD_TEXTURE);
            addUniform(renderer, event.getEntityModels().bakeLayer(ASSAULT), Outfit.ASSAULT, ASSAULT_TEXTURE);
            addUniform(renderer, event.getEntityModels().bakeLayer(CONTROL), Outfit.CONTROL, texture("drowned_control"));
            addUniform(renderer, event.getEntityModels().bakeLayer(BREACH), Outfit.BREACH, texture("drowned_breach"));
            addUniform(renderer, event.getEntityModels().bakeLayer(CAPTAIN), Outfit.CAPTAIN, texture("drowned_captain"));
            addInsignia(renderer, event.getEntityModels().bakeLayer(INSIGNIA));
        }
    }

    @SubscribeEvent
    public static void addZombieLayers(EntityRenderersEvent.AddLayers event) {
        if (!NativeProfessionVisuals.ENABLED) return;
        if (event.getRenderer(EntityType.ZOMBIE) instanceof LivingEntityRenderer<?, ?> renderer
                && renderer.getModel() instanceof HumanoidModel<?>) {
            addUniform(renderer, event.getEntityModels().bakeLayer(ZOMBIE_CAPTAIN),
                    Outfit.ZOMBIE_CAPTAIN, texture("zombie_captain"));
            addUniform(renderer, event.getEntityModels().bakeLayer(ZOMBIE_ASSAULT),
                    Outfit.ZOMBIE_ASSAULT, texture("zombie_assault"));
            for (Outfit outfit : new Outfit[]{Outfit.ZOMBIE_GUARD, Outfit.ZOMBIE_CONTROL, Outfit.ZOMBIE_BREACH}) {
                addUniform(renderer, event.getEntityModels().bakeLayer(ZOMBIE_ASSAULT), outfit,
                        texture(outfit.name().toLowerCase(java.util.Locale.ROOT)));
            }
            addInsignia(renderer, event.getEntityModels().bakeLayer(INSIGNIA));
        }
    }

    @SubscribeEvent
    public static void addHuskLayers(EntityRenderersEvent.AddLayers event) {
        if (!NativeProfessionVisuals.ENABLED) return;
        if (event.getRenderer(EntityType.HUSK) instanceof LivingEntityRenderer<?, ?> renderer
                && renderer.getModel() instanceof HumanoidModel<?>) {
            for (Outfit outfit : new Outfit[]{Outfit.HUSK_CAPTAIN, Outfit.HUSK_ASSAULT, Outfit.HUSK_GUARD,
                    Outfit.HUSK_CONTROL, Outfit.HUSK_BREACH}) {
                addUniform(renderer, event.getEntityModels().bakeLayer(ZOMBIE_ASSAULT), outfit,
                        texture(outfit.name().toLowerCase(java.util.Locale.ROOT)));
            }
            addInsignia(renderer, event.getEntityModels().bakeLayer(INSIGNIA));
        }
    }

    @SubscribeEvent
    public static void addSkeletonLayers(EntityRenderersEvent.AddLayers event) {
        if (!NativeProfessionVisuals.ENABLED) return;
        addSkeletonUniform(event, EntityType.SKELETON);
        addSkeletonUniform(event, EntityType.STRAY);
        addSkeletonUniform(event, EntityType.BOGGED);
        addSkeletonUniform(event, EntityType.WITHER_SKELETON);
    }

    private static void addSkeletonUniform(EntityRenderersEvent.AddLayers event, EntityType<? extends AbstractSkeleton> species) {
        if (event.getRenderer(species) instanceof LivingEntityRenderer<?, ?> renderer
                && renderer.getModel() instanceof HumanoidModel<?>) {
            var textures = new EnumMap<Outfit, ResourceLocation>(Outfit.class);
            for (Outfit outfit : Outfit.values()) {
                if (outfit != Outfit.NONE && outfit.supports(species))
                    textures.put(outfit, texture(outfit.name().toLowerCase(Locale.ROOT)));
            }
            addUniform(renderer, event.getEntityModels().bakeLayer(SKELETON), textures, true);
            addInsignia(renderer, event.getEntityModels().bakeLayer(INSIGNIA));
        }
    }

    @SubscribeEvent
    public static void addAdditionalHumanoidLayers(EntityRenderersEvent.AddLayers event) {
        if (!NativeProfessionVisuals.ENABLED) return;
        addHumanoidUniforms(event, EntityType.ZOMBIE_VILLAGER, ZOMBIE_VILLAGER, false);
        addHumanoidUniforms(event, EntityType.ZOMBIFIED_PIGLIN, ZOMBIE_ASSAULT, true);
        addHumanoidUniforms(event, EntityType.PIGLIN, ZOMBIE_ASSAULT, true);
        addHumanoidUniforms(event, EntityType.PIGLIN_BRUTE, ZOMBIE_ASSAULT, true);
    }

    private static void addHumanoidUniforms(EntityRenderersEvent.AddLayers event, EntityType<? extends Mob> species,
                                             ModelLayerLocation model, boolean renderLegs) {
        if (event.getRenderer(species) instanceof LivingEntityRenderer<?, ?> renderer
                && renderer.getModel() instanceof HumanoidModel<?>) {
            var textures = new EnumMap<Outfit, ResourceLocation>(Outfit.class);
            for (Outfit outfit : Outfit.values()) {
                if (outfit != Outfit.NONE && outfit.supports(species))
                    textures.put(outfit, texture(outfit.name().toLowerCase(Locale.ROOT)));
            }
            addUniform(renderer, event.getEntityModels().bakeLayer(model), textures, renderLegs);
            addInsignia(renderer, event.getEntityModels().bakeLayer(INSIGNIA));
        }
    }

    @SubscribeEvent
    public static void addIllagerLayers(EntityRenderersEvent.AddLayers event) {
        if (!NativeProfessionVisuals.ENABLED) return;
        addIllagerUniform(event, EntityType.PILLAGER);
        addIllagerUniform(event, EntityType.VINDICATOR);
        addIllagerUniform(event, EntityType.EVOKER);
    }

    private static void addIllagerUniform(EntityRenderersEvent.AddLayers event, EntityType<? extends AbstractIllager> species) {
        if (event.getRenderer(species) instanceof IllagerRenderer<?> renderer)
            addIllagerLayer(renderer, event, species);
    }

    private static <T extends AbstractIllager> void addIllagerLayer(IllagerRenderer<T> renderer,
            EntityRenderersEvent.AddLayers event, EntityType<? extends AbstractIllager> species) {
        renderer.addLayer(new IllagerUniform<>(renderer, event, species));
    }

    private static LayerDefinition illagerSkinModel() {
        var mesh = HumanoidModel.createMesh(new CubeDeformation(.28f), 0);
        mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 32)
                .addBox(-4, 0, -3, 8, 12, 6, new CubeDeformation(.525f)), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static LayerDefinition illagerArmorModel(float dilation) {
        var armor = new CubeDeformation(dilation);
        var mesh = HumanoidModel.createMesh(armor, 0);
        var root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4, -10, -4, 8, 8, 8, armor), PartPose.ZERO);
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16)
                .addBox(-4, 0, -2, 8, 12, 4, new CubeDeformation(Math.max(.55f, dilation), dilation, 1.6f)), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    private static LayerDefinition villagerSkinModel() {
        var mesh = HumanoidModel.createMesh(new CubeDeformation(.28f), 0);
        mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 32)
                .addBox(-4, 0, -3, 8, 12, 6, new CubeDeformation(.09f)), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static LayerDefinition skeletonSkinModel() {
        var mesh = HumanoidModel.createMesh(new CubeDeformation(.12f), 0);
        var root = mesh.getRoot();
        var sleeve = new CubeDeformation(.14f);
        root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(40, 16)
                .addBox(-1, -2, -1, 2, 12, 2, sleeve), PartPose.ZERO);
        root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(32, 48)
                .addBox(-1, -2, -1, 2, 12, 2, sleeve), PartPose.ZERO);
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 16)
                .addBox(-1, 0, -1, 2, 12, 2, sleeve), PartPose.ZERO);
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(16, 48)
                .addBox(-1, 0, -1, 2, 12, 2, sleeve), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    // The humanoid renderer type and model shape were both checked, including replacements from other mods.
    private static void addUniform(LivingEntityRenderer<?, ?> renderer, ModelPart garment, Outfit outfit,
                                   ResourceLocation texture) {
        addUniform(renderer, garment, Map.of(outfit, texture), outfit.supports(EntityType.HUSK));
    }

    @SuppressWarnings("unchecked")
    private static void addUniform(LivingEntityRenderer<?, ?> renderer, ModelPart garment,
                                   Map<Outfit, ResourceLocation> textures, boolean renderLegs) {
        var humanoid = (LivingEntityRenderer<Mob, HumanoidModel<Mob>>) renderer;
        humanoid.addLayer(new Uniform<>(humanoid, garment, textures, renderLegs));
    }

    private static LayerDefinition skinModel() {
        // Just above the drowned's skin overlay and below the standard armor geometry.
        return LayerDefinition.create(HumanoidModel.createMesh(new CubeDeformation(.28f), 0), 64, 64);
    }

    private static LayerDefinition insigniaModel() {
        var mesh = new MeshDefinition();
        int height = 0;
        for (var outfit : Outfit.values()) {
            if (outfit == Outfit.NONE || outfit.supports(EntityType.SPIDER)) continue;
            int y = height;
            height += 64;
            var role = mesh.getRoot().addOrReplaceChild(outfit.name(), CubeListBuilder.create(), PartPose.ZERO);
            var outer = new CubeDeformation(1.025f);
            var inner = new CubeDeformation(.525f);
            boolean villager = outfit.supports(EntityType.ZOMBIE_VILLAGER);
            boolean illager = outfit.supports(EntityType.PILLAGER) || outfit.supports(EntityType.VINDICATOR)
                    || outfit.supports(EntityType.EVOKER);
            var bodyOuter = villager ? outer.extend(.1f) : outer;
            var chestOuter = illager ? new CubeDeformation(1.025f, 1.025f, 1.625f) : bodyOuter;
            var legInner = villager ? inner.extend(.1f) : inner;
            role.addOrReplaceChild("body", CubeListBuilder.create()
                    .texOffs(0, y).addBox(-4, 0, -2, 8, 12, 4, chestOuter), PartPose.ZERO);
            role.addOrReplaceChild("head", CubeListBuilder.create()
                    .texOffs(0, y + 16).addBox(-4, villager || illager ? -10 : -8, -4, 8, 8, 8, outer), PartPose.ZERO);
            role.addOrReplaceChild("right_arm", CubeListBuilder.create()
                    .texOffs(0, y + 32).addBox(-3, -2, -2, 4, 12, 4, outer), PartPose.ZERO);
            role.addOrReplaceChild("left_arm", CubeListBuilder.create()
                    .texOffs(0, y + 32).addBox(-1, -2, -2, 4, 12, 4, outer), PartPose.ZERO);
            role.addOrReplaceChild("leg", CubeListBuilder.create()
                    .texOffs(16, y + 32).addBox(-2, 0, -2, 4, 12, 4, legInner), PartPose.ZERO);
            role.addOrReplaceChild("boot", CubeListBuilder.create()
                    .texOffs(0, y + 48).addBox(-2, 0, -2, 4, 12, 4, bodyOuter), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 32, height);
    }

    @SuppressWarnings("unchecked")
    private static void addInsignia(LivingEntityRenderer<?, ?> renderer, ModelPart root) {
        var humanoid = (LivingEntityRenderer<Mob, HumanoidModel<Mob>>) renderer;
        humanoid.addLayer(new ArmorInsignia<>(humanoid, root));
    }

    private static final class ArmorInsignia<T extends Mob> extends RenderLayer<T, HumanoidModel<T>> {
        private final ModelPart root;

        ArmorInsignia(RenderLayerParent<T, HumanoidModel<T>> renderer, ModelPart root) {
            super(renderer);
            this.root = root;
        }

        @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, T drowned,
                                     float limbSwing, float limbAmount, float partialTick, float age,
                                     float yaw, float pitch) {
            var outfit = NativeProfessionVisuals.state(drowned).outfit();
            if (outfit == Outfit.NONE || drowned.isBaby() || drowned.isInvisible()) return;
            var role = root.getChild(outfit.name());
            var model = getParentModel();
            var buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(INSIGNIA_TEXTURE));
            int overlay = LivingEntityRenderer.getOverlayCoords(drowned, 0);
            if (wearsArmor(drowned, EquipmentSlot.HEAD))
                draw(role.getChild("head"), model.head, pose, buffer, light, overlay);
            if (wearsArmor(drowned, EquipmentSlot.CHEST)) {
                draw(role.getChild("body"), model.body, pose, buffer, light, overlay);
                draw(role.getChild("right_arm"), model.rightArm, pose, buffer, light, overlay);
                draw(role.getChild("left_arm"), model.leftArm, pose, buffer, light, overlay);
            }
            if (wearsArmor(drowned, EquipmentSlot.LEGS)) {
                draw(role.getChild("leg"), model.rightLeg, pose, buffer, light, overlay);
                draw(role.getChild("leg"), model.leftLeg, pose, buffer, light, overlay);
            }
            if (wearsArmor(drowned, EquipmentSlot.FEET)) {
                draw(role.getChild("boot"), model.rightLeg, pose, buffer, light, overlay);
                draw(role.getChild("boot"), model.leftLeg, pose, buffer, light, overlay);
            }
        }

        private static boolean wearsArmor(Mob drowned, EquipmentSlot slot) {
            return drowned.getItemBySlot(slot).getItem() instanceof ArmorItem armor && armor.getEquipmentSlot() == slot;
        }

        private static void draw(ModelPart trim, ModelPart part, PoseStack pose,
                                 com.mojang.blaze3d.vertex.VertexConsumer buffer, int light, int overlay) {
            if (!part.visible) return;
            trim.copyFrom(part);
            trim.render(pose, buffer, light, overlay);
        }
    }

    public static void pose(Drowned drowned, HumanoidModel<?> model, float ageInTicks) {
        var state = NativeProfessionVisuals.state(drowned);
        if (state.outfit() == Outfit.NONE || drowned.isBaby() || state.phase() == Phase.IDLE) return;
        float elapsed = Math.max(0, drowned.level().getGameTime() - state.since() + ageInTicks - drowned.tickCount);
        if (state.outfit() == Outfit.GUARD && drowned.getOffhandItem().is(Items.SHIELD))
            poseGuard(drowned, model, state.phase(), elapsed);
        else if (state.phase() == Phase.CAPTAIN_SIGNAL && drowned.getMainHandItem().is(Items.TRIDENT)) {
            boolean left = drowned.getMainArm() == HumanoidArm.LEFT;
            var arm = left ? model.leftArm : model.rightArm;
            float lift = Mth.clamp(elapsed / 5, 0, 1);
            arm.xRot = Mth.lerp(lift, arm.xRot, -2.45f);
            arm.zRot = Mth.lerp(lift, arm.zRot, left ? -.26f : .26f);
        }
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

    private static final class IllagerUniform<T extends AbstractIllager> extends RenderLayer<T, IllagerModel<T>> {
        private final HumanoidModel<T> poseModel;
        private final Uniform<T> uniform;
        private final HumanoidArmorLayer<T, HumanoidModel<T>, HumanoidModel<T>> armor;
        private final ArmorInsignia<T> insignia;

        IllagerUniform(IllagerRenderer<T> renderer, EntityRenderersEvent.AddLayers event, EntityType<? extends AbstractIllager> species) {
            super(renderer);
            var models = event.getEntityModels();
            poseModel = new HumanoidModel<>(models.bakeLayer(ILLAGER_OUTER));
            var parent = new RenderLayerParent<T, HumanoidModel<T>>() {
                @Override public HumanoidModel<T> getModel() { return poseModel; }
                @Override public ResourceLocation getTextureLocation(T entity) {
                    return renderer.getTextureLocation(entity);
                }
            };
            var textures = new EnumMap<Outfit, ResourceLocation>(Outfit.class);
            for (Outfit outfit : Outfit.values()) {
                if (outfit != Outfit.NONE && outfit.supports(species))
                    textures.put(outfit, texture(outfit.name().toLowerCase(Locale.ROOT)));
            }
            uniform = new Uniform<>(parent, models.bakeLayer(ILLAGER_SKIN), textures, true);
            armor = new HumanoidArmorLayer<>(parent, new HumanoidModel<>(models.bakeLayer(ILLAGER_INNER)),
                    new HumanoidModel<>(models.bakeLayer(ILLAGER_OUTER)),
                    net.minecraft.client.Minecraft.getInstance().getModelManager()) {
                @Override protected void setPartVisibility(HumanoidModel<T> model, EquipmentSlot slot) {
                    super.setPartVisibility(model, slot);
                    model.rightArm.visible &= poseModel.rightArm.visible;
                    model.leftArm.visible &= poseModel.leftArm.visible;
                }
            };
            insignia = new ArmorInsignia<>(parent, models.bakeLayer(INSIGNIA));
        }

        @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, T illager,
                                     float limbSwing, float limbAmount, float partialTick, float age, float yaw, float pitch) {
            if (illager.isInvisible() || NativeProfessionVisuals.state(illager).outfit() == Outfit.NONE) return;
            var model = getParentModel();
            poseModel.young = model.young;
            poseModel.riding = model.riding;
            poseModel.attackTime = model.attackTime;
            var root = model.root();
            poseModel.head.copyFrom(root.getChild("head"));
            poseModel.hat.copyFrom(poseModel.head);
            poseModel.body.copyFrom(root.getChild("body"));
            poseModel.rightArm.copyFrom(root.getChild("right_arm"));
            poseModel.leftArm.copyFrom(root.getChild("left_arm"));
            poseModel.rightArm.visible = root.getChild("right_arm").visible;
            poseModel.leftArm.visible = root.getChild("left_arm").visible;
            poseModel.rightLeg.copyFrom(root.getChild("right_leg"));
            poseModel.leftLeg.copyFrom(root.getChild("left_leg"));
            uniform.render(pose, buffers, light, illager, limbSwing, limbAmount, partialTick, age, yaw, pitch);
            armor.render(pose, buffers, light, illager, limbSwing, limbAmount, partialTick, age, yaw, pitch);
            insignia.render(pose, buffers, light, illager, limbSwing, limbAmount, partialTick, age, yaw, pitch);
        }
    }

    private static final class Uniform<T extends Mob> extends RenderLayer<T, HumanoidModel<T>> {
        private final ModelPart right, left, body, head, rightLeg, leftLeg;
        private final Map<Outfit, ResourceLocation> textures;

        Uniform(RenderLayerParent<T, HumanoidModel<T>> renderer, ModelPart garment,
                Map<Outfit, ResourceLocation> textures, boolean renderLegs) {
            super(renderer);
            right = garment.getChild("right_arm");
            left = garment.getChild("left_arm");
            body = garment.getChild("body");
            head = garment.hasChild("head") ? garment.getChild("head") : null;
            rightLeg = renderLegs ? garment.getChild("right_leg") : null;
            leftLeg = rightLeg == null ? null : garment.getChild("left_leg");
            this.textures = Map.copyOf(textures);
        }

        @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, T drowned,
                                      float limbSwing, float limbAmount, float partialTick, float age,
                                      float yaw, float pitch) {
            if (drowned.isInvisible() || drowned.isBaby()) return;
            var texture = textures.get(NativeProfessionVisuals.state(drowned).outfit());
            if (texture == null) return;
            var model = getParentModel();
            var buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
            int overlay = LivingEntityRenderer.getOverlayCoords(drowned, 0);
            right.copyFrom(model.rightArm);
            left.copyFrom(model.leftArm);
            body.copyFrom(model.body);
            if (model.rightArm.visible) right.render(pose, buffer, light, overlay);
            if (model.leftArm.visible) left.render(pose, buffer, light, overlay);
            body.render(pose, buffer, light, overlay);
            if (rightLeg != null) {
                rightLeg.copyFrom(model.rightLeg);
                leftLeg.copyFrom(model.leftLeg);
                rightLeg.render(pose, buffer, light, overlay);
                leftLeg.render(pose, buffer, light, overlay);
            }
            if (head != null) {
                head.copyFrom(model.head);
                head.render(pose, buffer, light, overlay);
            }
        }
    }
}
