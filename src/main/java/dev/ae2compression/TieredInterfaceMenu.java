package dev.ae2compression;

import java.util.List;

import appeng.helpers.InventoryAction;
import appeng.menu.SlotSemantic;
import appeng.menu.SlotSemantics;
import appeng.menu.implementations.InterfaceMenu;
import appeng.menu.implementations.MenuTypeBuilder;
import appeng.menu.slot.AppEngSlot;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Page selection is per viewer. AE2 retains every request and buffer at its original slot index. */
public final class TieredInterfaceMenu extends InterfaceMenu {
    private static final String PAGE = "selectPage";
    private static final String SIZE = "setPageSize";
    private int page;
    private int pageSize = 18;

    public static MenuType<TieredInterfaceMenu> createType() {
        return MenuTypeBuilder.create(TieredInterfaceMenu::new, InterfaceEntity.class)
                .withMenuTitle(host -> host.hasCustomName() ? host.getCustomName() : host.getBlockState().getBlock().getName())
                .buildUnregistered(ResourceLocation.fromNamespaceAndPath(Compression.ID, "interface"));
    }

    public TieredInterfaceMenu(MenuType<TieredInterfaceMenu> type, int id, Inventory inventory, InterfaceEntity host) {
        super(type, id, inventory, host);
        registerClientAction(PAGE, Integer.class, target -> {
            if (target != null) selectPage(target);
        });
        registerClientAction(SIZE, Integer.class, size -> {
            if (size != null) setPageSize(size);
        });
        updateActiveSlots();
    }

    public int capacity() { return super.getSlots(SlotSemantics.CONFIG).size(); }
    public int page() { return page; }
    public int pageSize() { return pageSize; }
    public int pages() { return Math.ceilDiv(capacity(), pageSize); }

    public void selectPage(int target) {
        if (target < 0 || target >= pages() || target == page) return;
        if (isClientSide()) sendClientAction(PAGE, target);
        page = target;
        updateActiveSlots();
    }

    public void setPageSize(int size) {
        if (size == pageSize || (size != 12 && size != 18 && size != 36)) return;
        if (isClientSide()) sendClientAction(SIZE, size);
        page = page * pageSize / size;
        pageSize = size;
        updateActiveSlots();
    }

    private void updateActiveSlots() {
        var requests = super.getSlots(SlotSemantics.CONFIG);
        var buffers = super.getSlots(SlotSemantics.STORAGE);
        for (int i = 0; i < requests.size(); i++) {
            boolean active = i / pageSize == page;
            ((AppEngSlot) requests.get(i)).setActive(active);
            ((AppEngSlot) buffers.get(i)).setActive(active);
        }
    }

    @Override public List<Slot> getSlots(SlotSemantic semantic) {
        var all = super.getSlots(semantic);
        if (pageSize == 0 || (semantic != SlotSemantics.CONFIG && semantic != SlotSemantics.STORAGE)) return all;
        int first = page * pageSize;
        return all.subList(first, Math.min(first + pageSize, all.size()));
    }

    @Override public void openSetAmountMenu(int index) {
        if (index >= 0 && index < capacity() && index / pageSize == page) super.openSetAmountMenu(index);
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
