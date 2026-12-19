package dev.tln.ci.client;

import dev.tln.ci.CombatBootstrap;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Client-only entry point for the GeckoLib undead rig, kept free of any GeckoLib import so it loads
 * on every client (and is skipped on a dedicated server). GeckoLib is a soft dependency: the rig is
 * only wired up once {@link ModList#get()} confirms GeckoLib is present, and a pack that conflicts
 * with the takeover can opt out entirely with {@code -Dtln.ci.undeadRig=false}. When either check
 * fails the vanilla zombie/skeleton renderers stay in place, so the mod never hard-fails a load.
 */
@EventBusSubscriber(modid=CombatBootstrap.MOD_ID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class UndeadRigEvents {
    private UndeadRigEvents(){}

    @SubscribeEvent
    public static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event){
        if(!Boolean.parseBoolean(System.getProperty("tln.ci.undeadRig","true")))return;
        if(!ModList.get().isLoaded("geckolib"))return;
        UndeadRenderers.register(event);
    }
}
