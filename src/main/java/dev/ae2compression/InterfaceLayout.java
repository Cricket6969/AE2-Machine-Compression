package dev.ae2compression;

import java.util.List;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

/** One local display preference shared across worlds, servers and upgraded Interfaces. */
final class InterfaceLayout {
    private static final List<Integer> SIZES = List.of(12, 18, 36);
    private static ModConfigSpec.ConfigValue<Integer> size;

    static void register(ModContainer container) {
        var builder = new ModConfigSpec.Builder();
        size = builder.comment("Requests per page across all upgraded ME Interfaces. Set with the layout button.",
                        "Allowed values 12, 18 or 36. Default 18. Small windows temporarily show fewer requests.")
                .define("interfacePageSize", 18, value -> value instanceof Integer && SIZES.contains(value));
        container.registerConfig(ModConfig.Type.CLIENT, builder.build());
    }

    // Config file notifications may arrive between two clicks. Keep the active session stable.
    private static int selected;

    static int get() {
        if (selected == 0) selected = size.get();
        return selected;
    }

    static void set(int value) {
        if (SIZES.contains(value) && value != get()) {
            selected = value;
            size.set(value);
            size.save();
        }
    }
}
