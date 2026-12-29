package dev.ae2compression;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import appeng.api.util.AEColor;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

/** Add rails to the active pack's cable insulation. Smart lights are separate AE2 sprites. */
final class TieredCableSprites {
    private static final Set<String> COLORS = Arrays.stream(AEColor.values())
            .map(color -> color.name().toLowerCase(Locale.ROOT)).collect(Collectors.toUnmodifiableSet());
    private static final String CORE = "part/cable/core/dense_smart/";
    private static final String SMART = "part/cable/dense_smart/";
    private static final String COVERED = "part/cable/dense_covered/";

    static ResourceLocation variant(Tier tier, ResourceLocation source) {
        String path = source.getPath();
        if (!source.getNamespace().equals("ae2") ||
                !(path.startsWith(CORE) || path.startsWith(SMART) || path.startsWith(COVERED))) return source;
        // Smart channels_XX and the zero-load overlay share the jacket directory.
        if (!COLORS.contains(path.substring(path.lastIndexOf('/') + 1))) return source;
        return ResourceLocation.fromNamespaceAndPath(Compression.ID, tier.name().toLowerCase(Locale.ROOT) + "/" + path);
    }

    static void register(ResourceManager resources, SpriteSource.Output output) {
        for (String folder : new String[]{CORE, SMART, COVERED}) for (var color : COLORS) {
            var source = ResourceLocation.fromNamespaceAndPath("ae2", folder + color);
            var original = resources.getResource(source.withPrefix("textures/").withSuffix(".png"));
            if (original.isEmpty()) continue;
            for (var tier : Tier.enabled()) {
                var id = variant(tier, source);
                output.add(id, loader -> {
                    var sprite = loader.loadSprite(id, original.get());
                    if (sprite == null) return null;
                    var image = sprite.getOriginalImage();
                    int tint = InscriberSprites.color(tier);
                    for (int y = 0; y < image.getHeight(); y++) {
                        int v = y * 32 / sprite.height() % 32;
                        for (int x = 0; x < image.getWidth(); x++) {
                            int u = x * 32 / sprite.width() % 32;
                            int light = rail(folder.equals(CORE), u, v);
                            if (light == 0) continue;
                            int pixel = image.getPixelRGBA(x, y);
                            int r = (tint >> 16 & 255) * light / 255;
                            int g = (tint >> 8 & 255) * light / 255;
                            int b = (tint & 255) * light / 255;
                            image.setPixelRGBA(x, y, (pixel & 0xff000000) | b << 16 | g << 8 | r);
                        }
                    }
                    return sprite;
                });
            }
        }
    }

    // AE2 uses the outer 3/16 of the sheet for long straight sections and 5/16 for short branches.
    private static int rail(boolean core, int x, int y) {
        int u = Math.min(x, 31 - x);
        int v = Math.min(y, 31 - y);
        if (core) {
            if (Math.min(u, v) < 8) return Math.max(u, v) < 10 ? 230 : 140;
            return Math.min(u, v) < 10 && Math.max(u, v) < 12 ? 255 : 0;
        }
        int border = Math.max(u, v);
        if (Math.min(u, v) >= 10) return 0;
        return switch (border) {
            case 6 -> 112;
            case 7 -> 212;
            case 8 -> 255;
            default -> 0;
        };
    }

    private TieredCableSprites() {}
}
