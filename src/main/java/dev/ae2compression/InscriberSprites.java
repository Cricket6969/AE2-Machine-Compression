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
        event.enqueueWork(() -> {
            for (var tier : Tier.enabled()) {
                var cell = (appeng.block.networking.EnergyCellBlockItem) tier.cell().asItem();
                ItemProperties.register(cell, ResourceLocation.parse("ae2:fill_level"),
                        (stack, level, player, seed) -> (float) (cell.getAECurrentPower(stack) / cell.getAEMaxPower(stack)));
            }
        });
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
        TieredCableSprites.register(resources, output);
        registerFrames(resources, output, "inscriber", 64, Tier::id);
        registerFrames(resources, output, "interface", 16, Tier::interfaceId);
        for (String face : new String[]{"", "_alternate", "_alternate_front", "_alternate_arrow"}) {
            registerFrames(resources, output, "pattern_provider" + face, 16, tier -> tier.providerId() + face);
        }
        registerFrames(resources, output, "drive/drive_front", 16, Machine.DRIVE::id);
        registerFrames(resources, output, "generics/top", 16, tier -> Machine.DRIVE.id(tier) + "_top");
        for (var machine : new Machine[]{Machine.DRIVE, Machine.PORT})
            registerFrames(resources, output, "generics/side", 16, tier -> machine.id(tier) + "_side");
        registerFrames(resources, output, "molecular_assembler", 16, Machine.ASSEMBLER::id);
        registerFrames(resources, output, "vibration_chamber_side", 16, t -> Machine.CHAMBER.id(t) + "_side");
        registerFrames(resources, output, "crg", 32, Machine.RESONANCE::id);
        registerFrames(resources, output, "crafting/accelerator", 16, Machine.PROCESSOR::id);
        for (String part : ProcessorRendering.PARTS)
            registerFrames(resources, output, "crafting/" + part, 16, t -> Machine.PROCESSOR.id(t) + "_" + part);
        for (int fill = 0; fill <= 4; fill++) {
            String suffix = fill == 0 ? "" : "_" + fill;
            registerFrames(resources, output, "dense_energy_cell_" + fill, 16, t -> Machine.CELL.id(t) + suffix);
        }
        for (String suffix : new String[]{"", "_powered", "_column", "_column_powered", "_inside_a", "_inside_b",
                "_inside_a_powered", "_inside_b_powered"})
            registerFrames(resources, output, "controller" + suffix, 16, t -> NetworkRegistry.controllerId(t) + suffix);
        registerFrames(resources, output, "charger", 64, Machine.CHARGER::id);
        registerFrames(resources, output, "wireless_access_point", 32, Machine.WIRELESS::id);
        for (String suffix : new String[]{"", "_on"}) {
            registerFrames(resources, output, "vibration_chamber_front" + suffix, 16, t -> Machine.CHAMBER.id(t) + suffix);
            for (String face : new String[]{"_back", "_top"})
                registerFrames(resources, output, "vibration_chamber" + face + suffix, 16, t -> Machine.CHAMBER.id(t) + face + suffix);
            String port = suffix.isEmpty() ? "_off" : "";
            registerFrames(resources, output, "io_port_front" + port, 16, tier -> Machine.PORT.id(tier) + suffix);
            registerFrames(resources, output, "io_port_top" + port, 16, tier -> Machine.PORT.id(tier) + suffix + "_top");
            registerFrames(resources, output, "growth_accelerator_side" + suffix, 16, tier -> Machine.GROWTH.id(tier) + suffix);
            registerFrames(resources, output, "growth_accelerator_top" + suffix, 16, tier -> Machine.GROWTH.id(tier) + suffix + "_top");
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
                        int band = trim(texture, u, v);
                        if (band != 0)
                            image.setPixelRGBA(x, y, shade(image.getPixelRGBA(x, y), band == 2 ? innerRim : frame));
                    }
                }
                return sprite;
            });
        }
    }

    // UVs in AE2 19.2.20. Preserve lights, glass and displays. Coordinates repeat per animation frame.
    // 0 leaves the original pixel, 1 colors the frame, 2 colors the secondary rim.
    private static int trim(String texture, int x, int y) {
        int edge = Math.min(Math.min(x, 15 - x), Math.min(y, 15 - y));
        return switch (texture) {
            case "crg" -> {
                if (x < 12 && y >= 12 && y <= 15) yield y == 12 ? 2 : 1;
                if (x >= 20 && y < 15) yield y == 0 || y == 12 ? 2 : 1;
                yield 0;
            }
            case "crafting/ring_corner", "crafting/ring_side_hor", "crafting/ring_side_ver" -> 1;
            case "controller_column", "controller_column_powered" -> x == 0 || x == 15 ? 1 : x == 2 || x == 13 ? 2 : 0;
            case "charger" -> chargerTrim(x, y);
            case "wireless_access_point" -> {
                if (y >= 18 || x >= 14) yield 0;
                if (x < 6) yield x == 0 || x == 5 || y == 6 || y == 11 ? 1 : 0;
                if (x == 6 || x == 13 || y == 0 || y == 17) yield 1;
                yield y == 8 || y == 9 ? 2 : 0;
            }
            case "drive/drive_front" -> x == 7 || x == 8 ? 2 : y % 3 == 0 ? 1 : 0;
            case "generics/side", "io_port_front", "io_port_front_off" -> edge == 0 ? 1 : y == 8 ? 2 : 0;
            case "molecular_assembler" -> edge == 0 ? 1 : edge == 1 ? 2 : 0;
            default -> {
                if (edge >= 0) yield edge == 0 ? 1 : edge == 2 ? 2 : 0;
                // The Inscriber sheet has additional strips below the first 16x16 tile.
                if (y < 16 || y >= 24) yield 0;
                if (x < 16) yield y == 19 ? 2 : y == 16 || y == 22 || x == 0 || x == 15 ? 1 : 0;
                yield x == 16 || x == 27 ? 1 : 0;
            }
        };
    }

    private static int chargerTrim(int x, int y) {
        // Upper and lower 12-pixel plates, edge bands and the paired rear supports.
        if (x >= 32 && x < 44 && y < 16) x -= 32;
        if (x < 12 && y < 28) {
            int row = y % 16;
            if (row >= 12) return row == 12 ? 1 : row == 14 ? 2 : 0;
            int edge = Math.min(Math.min(x, 11 - x), Math.min(row, 11 - row));
            return edge == 0 ? 1 : edge == 2 ? 2 : 0;
        }
        return (x == 12 || x == 17) && y < 16 ? 1 : 0;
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
