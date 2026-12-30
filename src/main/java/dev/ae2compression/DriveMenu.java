package dev.ae2compression;

import java.util.List;

import appeng.helpers.InventoryAction;
import appeng.menu.AEBaseMenu;
import appeng.menu.SlotSemantic;
import appeng.menu.SlotSemantics;
import appeng.menu.implementations.MenuTypeBuilder;
import appeng.menu.slot.AppEngSlot;
import appeng.menu.slot.RestrictedInputSlot;
import appeng.menu.slot.RestrictedInputSlot.PlacableItemType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Page selection is per viewer and never affects cell mounting. */
public final class DriveMenu extends AEBaseMenu {
    private static final String PAGE = "selectPage";
    static final int COLUMNS = 10;
    static final int PAGE_SIZE = COLUMNS * 5;
    private int page;

    public static MenuType<DriveMenu> createType() {
        return MenuTypeBuilder.create(DriveMenu::new, DriveEntity.class)
                .withMenuTitle(host -> host.hasCustomName() ? host.getCustomName() : host.getBlockState().getBlock().getName())
                .buildUnregistered(ResourceLocation.fromNamespaceAndPath(Compression.ID, "drive"));
    }

    public DriveMenu(MenuType<DriveMenu> type, int id, Inventory inventory, DriveEntity host) {
        super(type, id, inventory, host);
        var cells = host.getInternalInventory();
        for (int i = 0; i < cells.size(); i++)
            addSlot(new RestrictedInputSlot(PlacableItemType.STORAGE_CELLS, cells, i), SlotSemantics.STORAGE_CELL);
        createPlayerInventorySlots(inventory);
        registerClientAction(PAGE, Integer.class, target -> {
            if (target != null) selectPage(target);
        });
        updateActiveSlots();
    }

    public List<Slot> cellSlots() { return super.getSlots(SlotSemantics.STORAGE_CELL); }
    public int page() { return page; }
    public int pages() { return Math.ceilDiv(cellSlots().size(), PAGE_SIZE); }

    public void selectPage(int target) {
        if (target < 0 || target >= pages() || target == page) return;
        if (isClientSide()) sendClientAction(PAGE, target);
        page = target;
        updateActiveSlots();
    }

    private void updateActiveSlots() {
        var cells = cellSlots();
        for (int i = 0; i < cells.size(); i++)
            ((AppEngSlot) cells.get(i)).setActive(i / PAGE_SIZE == page);
    }

    @Override public List<Slot> getSlots(SlotSemantic semantic) {
        var all = super.getSlots(semantic);
        if (semantic != SlotSemantics.STORAGE_CELL) return all;
        int first = page * PAGE_SIZE;
        return all.subList(first, Math.min(first + PAGE_SIZE, all.size()));
    }

    @Override public void doAction(ServerPlayer player, InventoryAction action, int id, long value) {
        if (id < 0 || id >= slots.size() || !getSlot(id).isActive()) return;
        super.doAction(player, action, id, value);
    }

    @Override public void clicked(int id, int button, ClickType type, Player player) {
        if (id >= slots.size() || id >= 0 && !getSlot(id).isActive()) return;
        super.clicked(id, button, type, player);
    }

    @Override public ItemStack quickMoveStack(Player player, int id) {
        if (id < 0 || id >= slots.size() || !getSlot(id).isActive()) return ItemStack.EMPTY;
        return super.quickMoveStack(player, id);
    }

    @Override protected boolean isValidQuickMoveDestination(Slot slot, ItemStack stack, boolean fromPlayer) {
        return slot.isActive() && super.isValidQuickMoveDestination(slot, stack, fromPlayer);
    }

    @Override public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.isActive() && super.canTakeItemForPickAll(stack, slot);
    }
}
