package dev.ae2compression;

import java.util.EnumMap;
import java.util.Locale;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Covered and Smart cables use the same conductor and differ only in the load display. */
public final class CableSettings {
    private static final float[] WIDTHS = {10.5f, 11, 11.5f, 12, 12.5f, 13, 14, 14.5f, 15};
    private static final EnumMap<Tier, Settings> SETTINGS = new EnumMap<>(Tier.class);

    private record Settings(ModConfigSpec.BooleanValue enabled, ModConfigSpec.BooleanValue recipe,
                            ModConfigSpec.IntValue capacity) {}

    static String id(Tier tier) { return tier.name().toLowerCase(Locale.ROOT) + "_dense_cables"; }
    public static float width(Tier tier) { return WIDTHS[tier.ordinal()]; }
    public static boolean enabled(Tier tier) { return !MachineConfig.loaded() || SETTINGS.get(tier).enabled.get(); }
    static boolean craftable(Tier tier) { return enabled(tier) && SETTINGS.get(tier).recipe.get(); }

    private static int defaultCapacity(Tier tier) { return 36 + 4 * tier.ordinal(); }

    public static int capacity(Tier tier) {
        if (!MachineConfig.loaded()) return defaultCapacity(tier);
        return enabled(tier) ? SETTINGS.get(tier).capacity.getAsInt() : 32;
    }

    static void define(ModConfigSpec.Builder b) {
        for (Tier tier : Tier.values()) {
            int channels = defaultCapacity(tier);
            b.comment("Dense Smart and Covered cables, all colors. Restart with matching client and server settings.")
                    .push(id(tier));
            var enabled = b.comment("Enable this tier. Default true. Existing disabled cables use AE2 dense capacity.")
                    .gameRestart().define("enabled", true);
            var recipe = b.comment("Load supplied upgrades and color recipes. Default true. Set false for custom recipes.")
                    .gameRestart().define("craftingRecipe", true);
            var capacity = b.comment("Channels before the AE2 channel mode multiplier. Default " + channels + ".")
                    .gameRestart().defineInRange("channels", channels, 1, 4096);
            SETTINGS.put(tier, new Settings(enabled, recipe, capacity));
            b.pop();
        }
    }

    private CableSettings() {}
}
