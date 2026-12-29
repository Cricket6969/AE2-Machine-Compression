package dev.ae2compression;

import java.util.List;

import appeng.api.upgrades.IUpgradeInventory;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/** Keep AE2's inventory and all of its slot filters. Retain surplus cards after a config reduction. */
public final class AssemblerCards {
    public interface Host {
        void ae2compression$setCards(IUpgradeInventory upgrades);
    }

    private final ListTag surplus = new ListTag();

    void clear() { surplus.clear(); }

    void read(CompoundTag data, int size) {
        clear();
        for (var entry : data.getList("upgrades", Tag.TAG_COMPOUND)) {
            var slot = (CompoundTag) entry;
            if (slot.getInt("Slot") >= size) surplus.add(slot.copy());
        }
    }

    void write(CompoundTag data) {
        if (surplus.isEmpty()) return;
        var list = data.getList("upgrades", Tag.TAG_COMPOUND);
        list.addAll(surplus.copy());
        data.put("upgrades", list);
    }

    void drop(HolderLookup.Provider lookup, List<ItemStack> drops) {
        for (var tag : surplus) ItemStack.parse(lookup, tag).ifPresent(drops::add);
    }
}
