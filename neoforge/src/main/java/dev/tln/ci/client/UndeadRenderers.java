package dev.tln.ci.client;

import dev.tln.ci.CombatBootstrap;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoReplacedEntityRenderer;

/**
 * GeckoLib registration for the vanilla undead replacement rig. This class names GeckoLib types, so
 * it must only ever be touched once GeckoLib is known to be present: {@link UndeadRigEvents} keeps
 * its {@code ModList} check in a class that stays free of GeckoLib imports and calls in from there,
 * so a dedicated server or a GeckoLib-less client never resolves this class and never hits a
 * {@code NoClassDefFoundError}.
 */
final class UndeadRenderers {
    private UndeadRenderers(){}

    static void register(EntityRenderersEvent.RegisterRenderers event){
        event.registerEntityRenderer(EntityType.ZOMBIE,ZombieGeoRenderer::new);
        event.registerEntityRenderer(EntityType.SKELETON,SkeletonGeoRenderer::new);
    }

    private static ResourceLocation model(String name){
        return ResourceLocation.fromNamespaceAndPath(CombatBootstrap.MOD_ID,name);
    }

    /** Reuses the vanilla zombie skin so the rig is byte-for-byte vanilla textured. */
    static final class ZombieGeoRenderer extends GeoReplacedEntityRenderer<Zombie,UndeadReplacement> {
        ZombieGeoRenderer(EntityRendererProvider.Context context){
            super(context,
                    new DefaultedEntityGeoModel<UndeadReplacement>(model("zombie"),true)
                            .withAltTexture(ResourceLocation.withDefaultNamespace("textures/entity/zombie/zombie.png")),
                    new UndeadReplacement.Zombie());
        }
    }

    /** Reuses the vanilla skeleton skin so the rig is byte-for-byte vanilla textured. */
    static final class SkeletonGeoRenderer extends GeoReplacedEntityRenderer<Skeleton,UndeadReplacement> {
        SkeletonGeoRenderer(EntityRendererProvider.Context context){
            super(context,
                    new DefaultedEntityGeoModel<UndeadReplacement>(model("skeleton"),true)
                            .withAltTexture(ResourceLocation.withDefaultNamespace("textures/entity/skeleton/skeleton.png")),
                    new UndeadReplacement.Skeleton());
        }
    }
}
