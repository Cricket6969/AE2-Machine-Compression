package dev.ae2compression;

import java.util.EnumMap;

import net.neoforged.neoforge.common.ModConfigSpec;

final class ProviderConfig {
    private static final EnumMap<Tier, ProviderConfig> SETTINGS = new EnumMap<>(Tier.class);
    final ModConfigSpec.BooleanValue enabled, recipe;
    final ModConfigSpec.IntValue slots;

    private ProviderConfig(ModConfigSpec.Builder b, Tier tier) {
        b.comment("Full-block Pattern Provider. Restart after editing. Keep client and server settings identical.")
                .push(tier.providerId());
        enabled = b.comment("Enable placement, crafting service, external returns, Creative entry and supplied recipe. Default true. Values true or false.")
                .gameRestart().define("enabled", true);
        recipe = b.comment("Load the two-provider upgrade recipe. Disable for custom crafting. Default true. Values true or false.")
                .gameRestart().define("craftingRecipe", true);
        slots = b.comment("Encoded patterns available to the ME network across all pages. Nine return slots stay fixed.",
                "Default " + tier.defaultPatterns + ". Range 1 to 252 (up to 4 pages within the memory card limit).")
                .gameRestart().defineInRange("patternSlots", tier.defaultPatterns, 1, 252);
        b.pop();
    }

    static ProviderConfig of(Tier tier) { return SETTINGS.get(tier); }

    static void define(ModConfigSpec.Builder b) {
        for (Tier tier : Tier.values()) SETTINGS.put(tier, new ProviderConfig(b, tier));
    }
}
