package dev.ae2compression;

import java.util.EnumMap;
import java.util.Arrays;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.Codec;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

final class MachineConfig {
    private static ModConfigSpec spec;
    static boolean loaded() { return spec != null && spec.isLoaded(); }

    // ContainerHelper serializes the four machine slots and upgrades with unsigned byte indices.
    static final int MAX_CARDS = 256 - 4;
    private static final EnumMap<Tier, MachineConfig> SETTINGS = new EnumMap<>(Tier.class);
    final ModConfigSpec.BooleanValue enabled, recipe;
    final ModConfigSpec.IntValue batch, time, energy, buffer, exportInterval, cards;
    final ModConfigSpec.ConfigValue<Integer> pressTicks;

    private MachineConfig(ModConfigSpec.Builder b, Tier tier) {
        b.comment("Restart after editing. Use the same settings on server and clients.").push(tier.id());
        enabled = b.comment("Enable placement, processing, Creative entries, JEI catalyst and built-in recipe.",
                "False keeps existing blocks and items recoverable. Default true. Values true or false.")
                .gameRestart().define("enabled", true);
        recipe = b.comment("Load the supplied crafting recipe. Disable for custom progression without disabling the machine.",
                "Default true. Values true or false. Supply a replacement if a previous tier is unavailable.")
                .gameRestart().define("craftingRecipe", true);
        batch = integer(b, "batchSize", tier.capacity(), 1, 64,
                "Maximum crafts per cycle, limited by inputs, output space and power. Name presses always run singly.");
        cards = integer(b, "accelerationCards", tier.defaultCards(), 0, MAX_CARDS,
                "Physical Acceleration Card slots, eight per column. Zero hides the panel. Excess saved cards are removable.");
        time = integer(b, "processingTimePercent", 100, 1, 10000,
                "Percent of normal powered ticks after cards. 50 halves the time, 200 doubles it. Rounded up, minimum one tick. Energy per craft stays fixed.");
        pressTicks = b.comment("Unpowered closing and return time combined. 0 follows cards (16, 8, 4 or 2 ticks).",
                "Default 0. Allowed values 0, 2, 4, 8, 16. A nonzero value overrides card timing.")
                .gameRestart().defineInList("pressTicks", 0, Arrays.asList(0, 2, 4, 8, 16));
        energy = integer(b, "energyPercent", 100, 0, 10000,
                "Percent of normal AE per craft before AE2's multiplier. 0 allows unpowered work. Faster cycles need more power per tick.");
        buffer = integer(b, "bufferAE", 1000000, 250000, 100000000,
                "Local FE input storage in AE. Size for peak draw. Lowering this clips stored power on load.");
        exportInterval = integer(b, "exportRetryTicks", 5, 1, 1200,
                "Ticks between auto-export retries. The first attempt still happens when the output is produced.");
        b.pop();
    }

    private static ModConfigSpec.IntValue integer(ModConfigSpec.Builder b, String name, int value, int min, int max, String help) {
        return b.comment(help)
                .gameRestart().defineInRange(name, value, min, max);
    }

    static MachineConfig of(Tier tier) { return SETTINGS.get(tier); }

    static void register(IEventBus bus, ModContainer container) {
        var builder = new ModConfigSpec.Builder();
        for (Tier tier : Tier.values()) SETTINGS.put(tier, new MachineConfig(builder, tier));
        ProviderConfig.define(builder);
        InterfaceConfig.define(builder);
        Machine.define(builder);
        NetworkRegistry.define(builder);
        CableSettings.define(builder);
        InterfaceLayout.register(container);
        spec = builder.build();
        container.registerConfig(ModConfig.Type.COMMON, spec);
        var conditions = DeferredRegister.create(NeoForgeRegistries.CONDITION_SERIALIZERS, Compression.ID);
        conditions.register("crafting_enabled", () -> CraftingEnabled.CODEC);
        conditions.register(bus);
    }

    private record CraftingEnabled(String tier) implements ICondition {
        static final MapCodec<CraftingEnabled> CODEC = Codec.STRING
                .fieldOf("tier").xmap(CraftingEnabled::new, CraftingEnabled::tier);

        @Override public MapCodec<CraftingEnabled> codec() { return CODEC; }
        @Override public boolean test(IContext context) {
            for (Tier t : Tier.enabled()) {
                if (tier.equals(NetworkRegistry.controllerId(t))) return NetworkRegistry.controllerCraftable(t);
                if (tier.equals(CableSettings.id(t))) return CableSettings.craftable(t);
                for (var machine : Machine.values()) if (tier.equals(machine.id(t))) return machine.craftable(t);
                if (tier.equals(t.id())) return t.active() && of(t).recipe.get();
                if (tier.equals(t.interfaceId())) {
                    var iface = InterfaceConfig.of(t);
                    return iface.enabled.get() && iface.recipe.get();
                }
                if (tier.equals(t.providerId())) {
                    var provider = ProviderConfig.of(t);
                    return provider.enabled.get() && provider.recipe.get();
                }
            }
            return false;
        }
    }
}
