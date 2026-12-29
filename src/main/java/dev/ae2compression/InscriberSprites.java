package dev.ae2compression;

import com.mojang.serialization.MapCodec;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.server.packs.resources.ResourceMetadata;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSourceType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterSpriteSourceTypesEvent;

/** Rebuild the enabled trim variants from the active pack at atlas-stitch time. */
@EventBusSubscriber(modid = Compression.ID, value = Dist.CLIENT)
public final class InscriberSprites implements SpriteSource {
    private static final SpriteSourceType TYPE = new SpriteSourceType(MapCodec.unit(new InscriberSprites()));

    @SubscribeEvent public static void register(RegisterSpriteSourceTypesEvent event) {
        event.register(ResourceLocation.fromNamespaceAndPath(Compression.ID, "frames"),
                TYPE);
    }

    // The Creative tab caches a dedicated stack. Ordinary machine stacks, including
    // pack-defined custom model data, continue to use the block model.
    @SubscribeEvent public static void registerIcon(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(Tier.NETHERITE.block().asItem(),
                ResourceLocation.fromNamespaceAndPath(Compression.ID, "tab_icon"),
                (stack, level, player, seed) -> stack == Compression.TAB.get().getIconItem() ? 1f : 0f));
    }

    @Override public SpriteSourceType type() { return TYPE; }

    // The three optional accents use the ingot palettes from Allthemodium 3.2.1.
    static int color(Tier tier) {
        return switch (tier) {
            case COPPER -> 0xcd7951;
            case IRON -> 0xb4bdc9;
            case GOLD -> 0xe9b331;
            case DIAMOND -> 0x44cdd9;
            case EMERALD -> 0x32b976;
            case NETHERITE -> 0x675773;
            case ALLTHEMODIUM -> 0xff8b04;
            case VIBRANIUM -> 0x1bb38a;
            case UNOBTAINIUM -> 0xa82ce3;
        };
    }

    @Override public void run(ResourceManager resources, Output output) {
        // Use the mod-list artwork once, at item resolution in the block atlas.
        var icon = ResourceLocation.fromNamespaceAndPath(Compression.ID, "item/tier_stack");
        output.add(icon, loader -> {
            try (var stream = resources.open(ResourceLocation.fromNamespaceAndPath(Compression.ID, "tier_stack.png"));
                 var logo = NativeImage.read(stream)) {
                var image = new NativeImage(32, 32, false);
                logo.resizeSubRectTo(0, 0, logo.getWidth(), logo.getHeight(), image);
                return new SpriteContents(icon, new FrameSize(32, 32), image, ResourceMetadata.EMPTY);
            } catch (java.io.IOException e) {
                com.mojang.logging.LogUtils.getLogger().warn("Could not load Creative tab icon", e);
                return null;
            }
        });
        registerFrames(resources, output, "inscriber", 64, Tier::id);
        registerFrames(resources, output, "interface", 16, Tier::interfaceId);
        for (String face : new String[]{"", "_alternate", "_alternate_front", "_alternate_arrow"}) {
            registerFrames(resources, output, "pattern_provider" + face, 16, tier -> tier.providerId() + face);
        }
    }

    private static void registerFrames(ResourceManager resources, Output output, String texture, int size,
                                       java.util.function.Function<Tier, String> variant) {
        var base = resources.getResource(ResourceLocation.parse("ae2:textures/block/" + texture + ".png")).orElseThrow();
        for (Tier tier : Tier.enabled()) {
            var id = ResourceLocation.fromNamespaceAndPath(Compression.ID, "block/" + variant.apply(tier));
            output.add(id, loader -> {
                // loadSprite decodes a private image. The original sprite is never written to.
                var sprite = loader.loadSprite(id, base);
                if (sprite == null) return null;
                var image = sprite.getOriginalImage();
                int frame = color(tier);
                int innerRim = switch (tier) {
                    case ALLTHEMODIUM -> 0xffff3e;
                    case VIBRANIUM -> 0x73ffb9;
                    case UNOBTAINIUM -> 0xea84f5;
                    default -> frame;
                };
                for (int y = 0; y < image.getHeight(); y++) {
                    for (int x = 0; x < image.getWidth(); x++) {
                        int u = x * size / sprite.width() % size;
                        int v = y * size / sprite.height() % size;
                        if (trim(u, v)) {
                            boolean inner = v == 19 && u < 16 || u > 0 && u < 15 && v > 0 && v < 15;
                            image.setPixelRGBA(x, y, shade(image.getPixelRGBA(x, y), inner ? innerRim : frame));
                        }
                    }
                }
                return sprite;
            });
        }
    }

    // These AE2 machines use the same pair of rims in the first 16x16 tile.
    // Only the larger Inscriber sheet has additional frame strips below that tile.
    private static boolean trim(int x, int y) {
        if (y < 16 && x < 16) {
            int edge = Math.min(Math.min(x, 15 - x), Math.min(y, 15 - y));
            return edge == 0 || edge == 2;
        }
        if (y < 16 || y >= 24) return false;
        if (x < 16) return y == 16 || y == 19 || y == 22 || x == 0 || x == 15;
        return x == 16 || x == 27;
    }

    private static int shade(int abgr, int rgb) {
        int light = ((abgr & 255) + (abgr >> 8 & 255) + (abgr >> 16 & 255)) / 3;
        int result = abgr & 0xff000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int channel = rgb >> (16 - shift) & 255;
            int shaded = channel * light / 220 + Math.max(0, light - 225) / 2;
            result |= Math.min(255, shaded) << shift;
        }
        return result;
    }
}
