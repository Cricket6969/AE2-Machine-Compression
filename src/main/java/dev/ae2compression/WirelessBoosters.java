package dev.ae2compression;

import appeng.blockentity.networking.WirelessAccessPointBlockEntity;
import appeng.core.AEConfig;
import appeng.core.definitions.AEItems;
import appeng.util.inv.AppEngInternalInventory;
import appeng.util.inv.filter.AEItemDefinitionFilter;
import net.minecraft.world.item.ItemStack;

/** Fixed backing inventory keeps excess boosters removable when reducing capacity. */
public final class WirelessBoosters extends AppEngInternalInventory {
    private final Tier tier;

    public WirelessBoosters(WirelessAccessPointBlockEntity host, Tier tier) {
        super(host, 10, 64, new AEItemDefinitionFilter(AEItems.WIRELESS_BOOSTER));
        this.tier = tier;
    }

    public int activeSlots() {
        return Machine.WIRELESS.enabled(tier) ? Machine.WIRELESS.capacity(tier) : 0;
    }

    @Override public boolean isItemValid(int slot, ItemStack stack) {
        return slot < activeSlots() && super.isItemValid(slot, stack);
    }

    private int boosters() {
        int count = 0;
        for (int i = 0, n = activeSlots(); i < n; i++) count += getStackInSlot(i).getCount();
        return count;
    }

    // Apply the native curves in groups of at most 64, independent of how the stacks were split.
    // AE2's exponent for idle cost is only balanced over the original single-stack range.
    public double range() {
        if (activeSlots() == 0) return 0;
        var config = AEConfig.instance();
        int n = boosters();
        return Machine.WIRELESS.range(tier) + config.wireless_getMaxRange(n % 64)
                + (n / 64) * (config.wireless_getMaxRange(64) - config.wireless_getMaxRange(0));
    }

    public double drain() {
        if (activeSlots() == 0) return 0;
        var config = AEConfig.instance();
        int n = boosters();
        double cost = config.wireless_getPowerDrain(n % 64)
                + (n / 64) * (config.wireless_getPowerDrain(64) - config.wireless_getPowerDrain(0));
        return cost * Machine.WIRELESS.energy(tier) / 100.0;
    }
}
