package dev.ae2compression;

import java.util.EnumMap;
import java.util.Locale;

import appeng.block.AEBaseBlockItem;
import appeng.blockentity.networking.ControllerBlockEntity;
import appeng.core.definitions.AEBlockEntities;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class NetworkRegistry {
    private static final EnumMap<Tier, DeferredBlock<TieredControllerBlock>> CONTROLLERS = new EnumMap<>(Tier.class);
    private static final EnumMap<Tier, Settings> SETTINGS = new EnumMap<>(Tier.class);

    private NetworkRegistry() {}

    public static String controllerId(Tier t) { return t.name().toLowerCase(Locale.ROOT) + "_controller"; }
    public static TieredControllerBlock controller(Tier t) { return CONTROLLERS.get(t).get(); }
    public static boolean controllerEnabled(Tier t) { return !MachineConfig.loaded() || SETTINGS.get(t).enabled.get(); }
    public static boolean controllerCraftable(Tier t) { return controllerEnabled(t) && SETTINGS.get(t).recipe.get(); }
    private static int defaultCapacity(Tier t) { return 36 + 4 * t.ordinal(); }

    public static int capacity(Tier t) {
        if (!MachineConfig.loaded()) return defaultCapacity(t);
        return controllerEnabled(t) ? SETTINGS.get(t).channels.getAsInt() : 32;
    }

    public static double idleAE(Tier t) {
        return MachineConfig.loaded() && controllerEnabled(t) ? SETTINGS.get(t).idle.getAsDouble() : 3.0;
    }

    public static void register(IEventBus bus) {
        var blocks = DeferredRegister.createBlocks(Compression.ID);
        var items = DeferredRegister.createItems(Compression.ID);
        for (var t : Tier.enabled()) {
            var block = blocks.register(controllerId(t), () -> new TieredControllerBlock(t));
            CONTROLLERS.put(t, block);
            items.register(controllerId(t), () -> new AEBaseBlockItem(block.get(), new Item.Properties()));
        }
        blocks.register(bus);
        items.register(bus);
        bus.addListener((BlockEntityTypeAddBlocksEvent event) -> {
            for (var t : Tier.enabled()) event.modify(AEBlockEntities.CONTROLLER.get(), controller(t));
        });
    }

    // AE2 starts routing by querying the exact ControllerBlockEntity owner class.
    // Use that entity for validation, channel boot, power handling, GUI and mixed multiblocks.
    public static void setup() {
        for (var t : Tier.enabled()) controller(t).setBlockEntity(ControllerBlockEntity.class,
                AEBlockEntities.CONTROLLER.get(), null, null);
    }

    public static void define(ModConfigSpec.Builder builder) {
        for (var t : Tier.values()) SETTINGS.put(t, new Settings(builder, t));
    }

    private static final class Settings {
        final ModConfigSpec.BooleanValue enabled, recipe;
        final ModConfigSpec.IntValue channels;
        final ModConfigSpec.DoubleValue idle;

        Settings(ModConfigSpec.Builder b, Tier tier) {
            b.comment("ME Controller. Restart after editing. Use matching server and client settings.").push(controllerId(tier));
            enabled = b.comment("Allow placement, Creative entry and supplied recipe. Default true.",
                    "Existing disabled controllers revert to standard AE2 capacity and power draw.")
                    .gameRestart().define("enabled", true);
            recipe = b.comment("Load the standard upgrade recipe. Set false for custom crafting. Default true.")
                    .gameRestart().define("craftingRecipe", true);
            int base = defaultCapacity(tier);
            channels = b.comment("Base channels per exposed face before the network channel multiplier. Default " + base + ".",
                    "Every cable along the route must also have sufficient capacity. Infinite mode remains unlimited.")
                    .gameRestart().defineInRange("channelsPerFace", base, 1, 4096);
            idle = b.comment("Idle energy use in AE/t for each controller block. Default 3.0, matching AE2.")
                    .gameRestart().defineInRange("idleAE", 3.0, 0.0, 1_000_000.0);
            b.pop();
        }
    }
}
