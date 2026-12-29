package dev.ae2compression;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import appeng.api.inventories.InternalInventory;
import appeng.api.orientation.BlockOrientation;
import appeng.api.storage.IStorageMounts;
import appeng.api.storage.cells.CellState;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.menu.ISubMenu;
import appeng.menu.MenuOpener;
import appeng.menu.locator.MenuLocators;
import appeng.util.inv.AppEngInternalInventory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** AE2 owns the cell handlers, mounting, persistence, priority, power draw and inventory filter. */
public final class DriveEntity extends DriveBlockEntity {
    static final int FRONT = 10;
    private static final int MAX_CELLS = 100;
    private final List<ItemStack> surplus = new ArrayList<>();
    private InternalInventory cells;
    private boolean frontOnly;
    private Item[] extraItems;
    private CellState[] extraStates;

    DriveEntity(BlockPos pos, BlockState state) {
        super(DriveRegistry.ENTITY.get(), pos, state);
        int size = Machine.DRIVE.capacity(tier());
        cells = super.getInternalInventory();
        if (size < FRONT) cells = cells.getSubInventory(0, size);
    }

    public Tier tier() { return ((DriveBlock) getBlockState().getBlock()).tier; }
    public boolean enabled() { return Machine.DRIVE.enabled(tier()); }

    @Override public Set<Direction> getGridConnectableSides(BlockOrientation orientation) {
        return enabled() ? super.getGridConnectableSides(orientation) : Set.of();
    }

    @Override public void mountInventories(IStorageMounts mounts) {
        if (enabled()) super.mountInventories(mounts);
    }

    @Override protected Item getItemFromBlockEntity() { return getBlockState().getBlock().asItem(); }
    @Override public ItemStack getMainMenuIcon() { return new ItemStack(getItemFromBlockEntity()); }

    @Override public int getCellCount() {
        // AE2 calls this while constructing its native inventory and client state arrays.
        if (cells == null) return Math.max(FRONT, Machine.DRIVE.capacity(tier()));
        return frontOnly ? FRONT : cells.size();
    }

    @Override public InternalInventory getInternalInventory() {
        return cells == null ? super.getInternalInventory() : cells;
    }

    // AE2 packs ten 3-bit states plus the online flag into one int. Only the ten
    // physical bays use that packet format. Extra cells are synchronized separately.
    @Override protected void writeToStream(RegistryFriendlyByteBuf data) {
        frontOnly = true;
        try {
            super.writeToStream(data);
        } finally {
            frontOnly = false;
        }
        data.writeVarInt(cells.size());
        for (int i = FRONT; i < cells.size(); i++) {
            var item = getCellItem(i);
            data.writeVarInt(item == null ? 0 : BuiltInRegistries.ITEM.getId(item));
            if (item != null) data.writeEnum(getCellStatus(i));
        }
    }

    @Override protected boolean readFromStream(RegistryFriendlyByteBuf data) {
        boolean changed;
        frontOnly = true;
        try {
            changed = super.readFromStream(data);
        } finally {
            frontOnly = false;
        }
        int size = data.readVarInt();
        if (size < 1 || size > MAX_CELLS) throw new IllegalArgumentException("Invalid drive capacity " + size);
        if (size != cells.size()) {
            cells = new AppEngInternalInventory(null, size, 1);
            changed = true;
        }
        if (size > FRONT) {
            if (extraItems == null || extraItems.length != size - FRONT) {
                extraItems = new Item[size - FRONT];
                extraStates = new CellState[size - FRONT];
            }
            for (int i = 0; i < size - FRONT; i++) {
                int id = data.readVarInt();
                extraItems[i] = id == 0 ? null : BuiltInRegistries.ITEM.byId(id);
                extraStates[i] = id == 0 ? CellState.ABSENT : data.readEnum(CellState.class);
            }
        }
        return changed;
    }

    @Override public Item getCellItem(int slot) {
        if (slot >= FRONT && extraItems != null) return extraItems[slot - FRONT];
        return super.getCellItem(slot);
    }

    @Override public CellState getCellStatus(int slot) {
        if (slot >= FRONT && extraStates != null) return extraStates[slot - FRONT];
        return super.getCellStatus(slot);
    }

    @Override public void openMenu(Player player) {
        if (MenuOpener.open(DriveRegistry.MENU.get(), player, MenuLocators.forBlockEntity(this)) && !surplus.isEmpty()) {
            surplus.forEach(player.getInventory()::placeItemBackInInventory);
            surplus.clear();
            saveChanges();
        }
    }

    @Override public void returnToMainMenu(Player player, ISubMenu subMenu) {
        MenuOpener.returnTo(DriveRegistry.MENU.get(), player, subMenu.getLocator());
    }

    @Override public void loadTag(CompoundTag data, HolderLookup.Provider registries) {
        super.loadTag(data, registries);
        // Keep cells from removed slots recoverable after a pack reduces capacity.
        surplus.clear();
        var saved = data.getCompound("inv");
        int free = 0;
        for (int i = cells.size(); i < MAX_CELLS; i++) {
            if (!saved.contains("item" + i)) continue;
            var stack = ItemStack.parseOptional(registries, saved.getCompound("item" + i));
            if (stack.isEmpty()) continue;
            while (free < cells.size() && !cells.getStackInSlot(free).isEmpty()) free++;
            if (free < cells.size()) cells.setItemDirect(free++, stack);
            else surplus.add(stack);
        }
    }

    @Override public void saveAdditional(CompoundTag data, HolderLookup.Provider registries) {
        super.saveAdditional(data, registries);
        var saved = data.getCompound("inv");
        int index = cells.size();
        for (var stack : surplus) saved.put("item" + index++, stack.save(registries));
    }

    @Override public void addAdditionalDrops(Level level, BlockPos pos, List<ItemStack> drops) {
        super.addAdditionalDrops(level, pos, drops);
        drops.addAll(surplus);
    }

    @Override public void clearContent() {
        super.clearContent();
        surplus.clear();
    }
}
