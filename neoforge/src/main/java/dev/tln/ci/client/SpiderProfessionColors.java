package dev.tln.ci.client;

import com.mojang.blaze3d.platform.NativeImage;
import dev.tln.ci.CombatBootstrap;
import dev.tln.ci.NativeProfessionVisuals;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Spider;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

import java.io.IOException;

@EventBusSubscriber(modid = CombatBootstrap.MOD_ID, value = Dist.CLIENT)
public final class SpiderProfessionColors {
    public record Palette(int body, int eyes) {}

    private static final ResourceLocation VANILLA_EYES = ResourceLocation.withDefaultNamespace("textures/entity/spider_eyes.png");
    private static final ResourceLocation EYE_MASK = ResourceLocation.fromNamespaceAndPath(CombatBootstrap.MOD_ID, "spider_eye_mask");
    private static final Palette CHIEF = new Palette(0xffca9ecf, 0xffe681ff);
    private static final Palette HUNTER = new Palette(0xffb4c7e1, 0xff69c8ff);
    private static final Palette WEB = new Palette(0xffeee0bb, 0xffffe496);
    private static final Palette VENOM = new Palette(0xffa3cd91, 0xff9dff52);
    private static final Palette MOUNT = new Palette(0xffd9a38b, 0xffff956c);
    private static RenderType eyesLayer;

    private SpiderProfessionColors() {}

    public static Palette palette(Spider spider) {
        if (spider.getType() != EntityType.SPIDER && spider.getType() != EntityType.CAVE_SPIDER) return null;
        return switch (NativeProfessionVisuals.state(spider).outfit()) {
            case SPIDER_CHIEF -> CHIEF;
            case SPIDER_HUNTER -> HUNTER;
            case SPIDER_WEB -> WEB;
            case SPIDER_VENOM -> VENOM;
            case SPIDER_MOUNT -> MOUNT;
            default -> null;
        };
    }

    public static RenderType eyesLayer() {
        return eyesLayer;
    }

    @SubscribeEvent
    public static void registerReload(RegisterClientReloadListenersEvent event) {
        if (!NativeProfessionVisuals.ENABLED) return;
        event.registerReloadListener((ResourceManagerReloadListener) resources -> {
            var textures = Minecraft.getInstance().getTextureManager();
            if (eyesLayer != null) textures.release(EYE_MASK);
            eyesLayer = null;
            try (var stream = resources.open(VANILLA_EYES); var source = NativeImage.read(stream)) {
                var mask = new NativeImage(source.getWidth(), source.getHeight(), false);
                for (int y = 0; y < source.getHeight(); y++) {
                    for (int x = 0; x < source.getWidth(); x++) {
                        int color = source.getPixelRGBA(x, y);
                        int level = Math.max(color & 255, Math.max(color >>> 8 & 255, color >>> 16 & 255));
                        mask.setPixelRGBA(x, y, (color & 0xff000000) | level * 0x010101);
                    }
                }
                textures.register(EYE_MASK, new DynamicTexture(mask));
                eyesLayer = RenderType.eyes(EYE_MASK);
            } catch (IOException ignored) {
                // Keep the original layer usable if a resource pack supplies a broken eye mask.
            }
        });
    }
}
