package dev.ae2compression;

import appeng.blockentity.networking.WirelessAccessPointBlockEntity;
import appeng.core.localization.ButtonToolTips;
import appeng.core.localization.Tooltips;
import appeng.menu.SlotSemantics;
import appeng.menu.guisync.GuiSync;
import appeng.menu.implementations.WirelessAccessPointMenu;
import appeng.menu.slot.RestrictedInputSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;

/** The native menu owns the first booster slot and the entire terminal linking workflow. */
public final class WirelessMenu extends WirelessAccessPointMenu {
    private final WirelessBoosters boosters;
    @GuiSync(3) public long effectiveRange;
    @GuiSync(4) public long effectiveDrain;
    @GuiSync(5) public int capacity;

    public WirelessMenu(int id, Inventory player, WirelessAccessPointBlockEntity host) {
        super(id, player, host);
        boosters = (WirelessBoosters) host.getInternalInventory();
        capacity = boosters.activeSlots();
        for (int i = 1; i < boosters.size(); i++) {
            var slot = new RestrictedInputSlot(RestrictedInputSlot.PlacableItemType.RANGE_BOOSTER, boosters, i);
            slot.setEmptyTooltip(() -> Tooltips.slotTooltip(ButtonToolTips.PlaceWirelessBooster.text()));
            addSlot(slot, SlotSemantics.STORAGE);
        }
    }

    @Override public MenuType<?> getType() { return WirelessRegistry.MENU.get(); }
    @Override public long getRange() { return effectiveRange; }
    @Override public long getDrain() { return effectiveDrain; }

    @Override public void broadcastChanges() {
        effectiveRange = (long) (10 * boosters.range());
        effectiveDrain = (long) (100 * boosters.drain());
        super.broadcastChanges();
    }
}
