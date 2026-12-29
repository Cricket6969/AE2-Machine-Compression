package dev.ae2compression;

import java.util.function.Consumer;

import appeng.core.network.clientbound.PatternAccessTerminalPacket;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.world.item.ItemStack;

public final class TerminalUpdates {
    // AE2 19.2.20 caps each terminal packet at 128 changed slots, even for full snapshots.
    public static final int LIMIT = 128;

    public static void split(PatternAccessTerminalPacket update, Consumer<PatternAccessTerminalPacket> send) {
        var entries = update.slots().int2ObjectEntrySet().iterator();
        boolean full = update.fullUpdate();
        while (entries.hasNext()) {
            var slots = new Int2ObjectOpenHashMap<ItemStack>(LIMIT);
            while (entries.hasNext() && slots.size() < LIMIT) {
                var entry = entries.next();
                slots.put(entry.getIntKey(), entry.getValue());
            }
            // Only the first packet initializes the terminal record. Preserve absolute slot indices.
            send.accept(full ? PatternAccessTerminalPacket.fullUpdate(update.inventoryId(), update.inventorySize(),
                    update.sortBy(), update.group(), slots)
                    : PatternAccessTerminalPacket.incrementalUpdate(update.inventoryId(), slots));
            full = false;
        }
    }
}
