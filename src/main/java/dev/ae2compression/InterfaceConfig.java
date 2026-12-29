package dev.ae2compression;

import java.util.EnumMap;
import net.neoforged.neoforge.common.ModConfigSpec;

final class InterfaceConfig {
    private static final EnumMap<Tier, InterfaceConfig> SETTINGS = new EnumMap<>(Tier.class);
    final ModConfigSpec.BooleanValue enabled, recipe;
    final ModConfigSpec.IntValue slots;

    private InterfaceConfig(ModConfigSpec.Builder b, Tier tier) {
        b.comment("Full-block ME Interface. Restart after editing. Keep server and clients in sync.").push(tier.interfaceId());
        enabled = b.comment("Allow placement, Creative entry and supplied recipe. Default true. Values true or false.")
                .gameRestart().define("enabled", true);
        recipe = b.comment("Enable the supplied upgrade recipe. Default true. Set false for custom crafting.")
                .gameRestart().define("craftingRecipe", true);
        slots = b.comment("Number of stocking requests and matching storage slots. All pages work simultaneously.",
                        "Default " + tier.defaultRequests() + ". Display layout is a separate client preference.")
                .gameRestart().defineInRange("requestSlots", tier.defaultRequests(), 1, 36);
        b.pop();
    }

    static InterfaceConfig of(Tier tier) { return SETTINGS.get(tier); }

    static void define(ModConfigSpec.Builder b) {
        for (Tier tier : Tier.values()) SETTINGS.put(tier, new InterfaceConfig(b, tier));
    }
}
