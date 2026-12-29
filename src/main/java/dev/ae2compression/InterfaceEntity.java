package dev.ae2compression;

import java.util.List;
import java.util.Set;

import appeng.api.AECapabilities;
import appeng.api.orientation.BlockOrientation;
import appeng.api.stacks.GenericStack;
import appeng.block.AEBaseEntityBlock;
import appeng.blockentity.misc.InterfaceBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.helpers.InterfaceLogic;
import appeng.menu.ISubMenu;
import appeng.menu.MenuOpener;
import appeng.menu.locator.MenuHostLocator;
import appeng.util.ConfigInventory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

public final class InterfaceEntity extends InterfaceBlockEntity {
    private final ListTag surplusConfig = new ListTag();
    private final ListTag surplusStorage = new ListTag();
    private ConfigInventory clientConfig;
    private ConfigInventory clientStorage;

    InterfaceEntity(BlockPos pos, BlockState state) {
        super(InterfaceRegistry.ENTITY.get(), pos, state);
    }

    @SuppressWarnings("unchecked")
    static void setup() {
        for (var tier : Tier.enabled()) {
            AEBaseEntityBlock<?> block = tier.iface();
            ((AEBaseEntityBlock<InterfaceEntity>) block).setBlockEntity(
                    InterfaceEntity.class, InterfaceRegistry.ENTITY.get(), null, null);
        }
    }

    static void registerCapabilities(RegisterCapabilitiesEvent event) {
        var type = InterfaceRegistry.ENTITY.get();
        event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST, type, (be, side) -> be);
        event.registerBlockEntity(AECapabilities.GENERIC_INTERNAL_INV, type,
                (be, side) -> be.enabled() ? be.getInterfaceLogic().getStorage() : null);
        event.registerBlockEntity(AECapabilities.ME_STORAGE, type,
                (be, side) -> be.enabled() ? be.getInterfaceLogic().getInventory() : null);
    }

    public Tier tier() {
        return ((InterfaceBlock) getBlockState().getBlock()).tier;
    }

    public boolean enabled() {
        return InterfaceConfig.of(tier()).enabled.get();
    }

    @Override public Set<Direction> getGridConnectableSides(BlockOrientation orientation) {
        return enabled() ? super.getGridConnectableSides(orientation) : Set.of();
    }

    @Override protected Item getItemFromBlockEntity() {
        return getBlockState().getBlock().asItem();
    }

    @Override public ItemStack getMainMenuIcon() {
        return new ItemStack(getItemFromBlockEntity());
    }

    @Override protected InterfaceLogic createLogic() {
        // AE2 uses the item to look up valid upgrades. Keep its Interface rules on every tier.
        int size = InterfaceConfig.of(tier()).slots.getAsInt();
        return new InterfaceLogic(getMainNode(), this, AEBlocks.INTERFACE.asItem(), size) {
            @Override public ConfigInventory getConfig() {
                return clientConfig != null ? clientConfig : super.getConfig();
            }

            @Override public ConfigInventory getStorage() {
                return clientStorage != null ? clientStorage : super.getStorage();
            }
        };
    }

    @Override protected void writeToStream(RegistryFriendlyByteBuf data) {
        super.writeToStream(data);
        data.writeVarInt(getInterfaceLogic().getConfig().size());
    }

    @Override protected boolean readFromStream(RegistryFriendlyByteBuf data) {
        boolean changed = super.readFromStream(data);
        int size = data.readVarInt();
        if (size < 1 || size > 36) throw new IllegalArgumentException("Invalid Interface capacity " + size);
        // AE2 constructs its menu slots directly from the two inventories on each side.
        if (size != getInterfaceLogic().getConfig().size()) {
            clientConfig = ConfigInventory.configStacks(size).build();
            clientStorage = ConfigInventory.storage(size).build();
        }
        return changed;
    }

    @Override public void openMenu(Player player, MenuHostLocator locator) {
        MenuOpener.open(InterfaceRegistry.MENU.get(), player, locator);
    }

    @Override public void returnToMainMenu(Player player, ISubMenu subMenu) {
        MenuOpener.returnTo(InterfaceRegistry.MENU.get(), player, subMenu.getLocator());
    }

    // AE2 saves positional lists and ignores entries beyond capacity. Preserve those entries
    // in place so increasing capacity again restores both requests and their stored resources.
    @Override public void loadTag(CompoundTag data, HolderLookup.Provider registries) {
        super.loadTag(data, registries);
        readSurplus(data, "config", surplusConfig);
        readSurplus(data, "storage", surplusStorage);
    }

    private void readSurplus(CompoundTag data, String key, ListTag surplus) {
        surplus.clear();
        var entries = data.getList(key, Tag.TAG_COMPOUND);
        for (int i = getInterfaceLogic().getConfig().size(); i < entries.size(); i++) {
            surplus.add(entries.getCompound(i).copy());
        }
    }

    @Override public void saveAdditional(CompoundTag data, HolderLookup.Provider registries) {
        super.saveAdditional(data, registries);
        writeSurplus(data, "config", surplusConfig);
        writeSurplus(data, "storage", surplusStorage);
    }

    private void writeSurplus(CompoundTag data, String key, ListTag surplus) {
        if (surplus.isEmpty()) return;
        var entries = data.getList(key, Tag.TAG_COMPOUND);
        while (entries.size() < getInterfaceLogic().getConfig().size()) entries.add(new CompoundTag());
        entries.addAll(surplus.copy());
        data.put(key, entries);
    }

    @Override public void addAdditionalDrops(Level level, BlockPos pos, List<ItemStack> drops) {
        super.addAdditionalDrops(level, pos, drops);
        for (var entry : surplusStorage) {
            var stack = GenericStack.readTag(level.registryAccess(), (CompoundTag) entry);
            if (stack != null) stack.what().addDrops(stack.amount(), drops, level, pos);
        }
    }

    @Override public void clearContent() {
        super.clearContent();
        surplusConfig.clear();
        surplusStorage.clear();
    }
}
