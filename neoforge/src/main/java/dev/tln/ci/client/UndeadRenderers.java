package dev.tln.ci.client;

import dev.tln.ci.CombatBootstrap;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoReplacedEntityRenderer;

/**
 * Client-only takeover of the vanilla undead renderers. Registering a
 * {@link GeoReplacedEntityRenderer} for {@code minecraft:zombie} / {@code minecraft:skeleton} is all
 * GeckoLib needs, because the replaced animatable is looked up from the live render dispatcher. The
 * whole class is skipped on a dedicated server, so the GameTest server never touches client code.
 */
@EventBusSubscriber(modid=CombatBootstrap.MOD_ID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class UndeadRenderers {
    private UndeadRenderers(){}

    @SubscribeEvent
    public static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event){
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
