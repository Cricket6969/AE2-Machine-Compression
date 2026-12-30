package dev.ae2compression;

import java.math.BigDecimal;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Supplier;

import appeng.api.networking.pathing.ChannelMode;
import appeng.api.util.AEColor;
import appeng.core.AEConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Keep AE2's item classes and native tooltips. Resolve ratings only when an item is inspected. */
final class MachineTooltips {
    private MachineTooltips() {}

    static void setup() {
        Map<Item, Supplier<Component>> stats = new IdentityHashMap<>();
        for (Tier t : Tier.enabled()) {
            stats.put(t.block().asItem(), () -> line("inscriber", MachineConfig.of(t).batch.getAsInt()));
            stats.put(t.provider().asItem(), () -> line("provider", ProviderConfig.of(t).slots.getAsInt()));
            stats.put(t.iface().asItem(), () -> line("interface", InterfaceConfig.of(t).slots.getAsInt()));
            stats.put(t.drive().asItem(), () -> line("drive", Machine.DRIVE.capacity(t)));
            stats.put(t.charger().asItem(), () -> line("charger", Machine.CHARGER.batch(t)));
            stats.put(t.growth().asItem(), () -> line("growth", Machine.GROWTH.speed(t)));
            stats.put(t.processor().asItem(), () -> line("processor", t.processor().type.getAcceleratorThreads()));
            stats.put(t.chamber().asItem(), () -> line("chamber",
                    (long) AEConfig.instance().getVibrationChamberMaxEnergyPerGameTick() * Machine.CHAMBER.speed(t)));
            stats.put(t.resonance().asItem(), () -> line("resonance",
                    BigDecimal.valueOf(AEConfig.instance().getCrystalResonanceGeneratorRate())
                            .multiply(BigDecimal.valueOf(Machine.RESONANCE.speed(t))).stripTrailingZeros().toPlainString()));
            stats.put(NetworkRegistry.controller(t).asItem(), () -> channels("controller", NetworkRegistry.capacity(t)));
            Supplier<Component> cable = () -> channels("cable", CableSettings.capacity(t));
            for (AEColor color : AEColor.values()) {
                stats.put(CableRegistry.item(t, true, color), cable);
                stats.put(CableRegistry.item(t, false, color), cable);
            }
        }
        NeoForge.EVENT_BUS.addListener((ItemTooltipEvent event) -> {
            var stat = stats.get(event.getItemStack().getItem());
            if (stat == null || !MachineConfig.loaded()) return;
            var lines = event.getToolTip();
            // Just below the name, ahead of advanced details and mod names.
            lines.add(Math.min(1, lines.size()), stat.get());
        });
    }

    private static Component channels(String key, int base) {
        var mode = AEConfig.instance().getChannelMode();
        return line(key, mode == ChannelMode.INFINITE
                ? Component.translatable("tooltip.ae2compression.unlimited")
                : Component.literal(Integer.toString(base * mode.getCableCapacityFactor())));
    }

    private static Component line(String key, Object value) {
        var number = value instanceof Component text ? text.copy() : Component.literal(value.toString());
        return Component.translatable("tooltip.ae2compression." + key, number.withStyle(ChatFormatting.AQUA))
                .withStyle(ChatFormatting.GRAY);
    }
}
