package dev.ae2compression;

import java.util.List;

import appeng.helpers.InventoryAction;
import appeng.menu.SlotSemantic;
import appeng.menu.SlotSemantics;
import appeng.menu.implementations.MenuTypeBuilder;
import appeng.menu.implementations.PatternProviderMenu;
import appeng.menu.slot.AppEngSlot;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Page selection belongs to each viewer. The grid always sees the full native inventory. */
public final class ProviderMenu extends PatternProviderMenu {
    private static final String PAGE = "selectPage";
    static final int COLUMNS = 12;
    static final int ROWS = 6;
    static final int PAGE_SIZE = COLUMNS * ROWS;
    private int page;

    public static MenuType<ProviderMenu> createType() {
        return MenuTypeBuilder.create(ProviderMenu::new, ProviderEntity.class)
                .withMenuTitle(host -> host.hasCustomName() ? host.getCustomName() : host.getBlockState().getBlock().getName())
                .buildUnregistered(ResourceLocation.fromNamespaceAndPath(Compression.ID, "pattern_provider"));
    }

    public ProviderMenu(MenuType<ProviderMenu> type, int id, Inventory inventory, ProviderEntity host) {
        super(type, id, inventory, host);
        registerClientAction(PAGE, Integer.class, target -> {
            if (target != null) selectPage(target);
        });
        updateActiveSlots();
    }

    public List<Slot> patternSlots() {
        return super.getSlots(SlotSemantics.ENCODED_PATTERN);
    }

    public int page() { return page; }
    public int pages() { return Math.ceilDiv(patternSlots().size(), PAGE_SIZE); }

    public void selectPage(int target) {
        if (target < 0 || target >= pages() || target == page) return;
        if (isClientSide()) sendClientAction(PAGE, target);
        page = target;
        updateActiveSlots();
    }

    private void updateActiveSlots() {
        var patterns = patternSlots();
        for (int i = 0; i < patterns.size(); i++)
            ((AppEngSlot) patterns.get(i)).setActive(i / PAGE_SIZE == page);
    }

    // AE2 uses the semantic view for slot positioning and its "move region" action.
    // The full menu slot list keeps stable network indices across page switches.
    @Override public List<Slot> getSlots(SlotSemantic semantic) {
        var all = super.getSlots(semantic);
        if (semantic != SlotSemantics.ENCODED_PATTERN) return all;
        int first = page * PAGE_SIZE;
        return all.subList(first, Math.min(first + PAGE_SIZE, all.size()));
    }

    // MOVE_REGION starts from an individual slot but transfers its entire visible
    // semantic group. Ignore a delayed action if its original page has closed.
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
