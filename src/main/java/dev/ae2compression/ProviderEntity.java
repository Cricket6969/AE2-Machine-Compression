package dev.ae2compression;

import java.util.ArrayList;
import java.util.List;

import appeng.api.AECapabilities;
import appeng.api.inventories.InternalInventory;
import appeng.api.stacks.AEItemKey;
import appeng.block.AEBaseEntityBlock;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.helpers.patternprovider.PatternProviderLogic;
import appeng.menu.ISubMenu;
import appeng.menu.MenuOpener;
import appeng.menu.locator.MenuHostLocator;
import appeng.util.inv.AppEngInternalInventory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

public final class ProviderEntity extends PatternProviderBlockEntity {
    private final List<ItemStack> surplus = new ArrayList<>();
    private InternalInventory clientPatterns;

    ProviderEntity(BlockPos pos, BlockState state) {
        super(ProviderRegistry.ENTITY.get(), pos, state);
    }

    // AE2 binds blocks to an exact entity type, although its provider block uses the parent type.
    @SuppressWarnings("unchecked")
    static void setup() {
        for (var tier : Tier.enabled()) {
            AEBaseEntityBlock<?> block = tier.provider();
            ((AEBaseEntityBlock<ProviderEntity>) block).setBlockEntity(
                    ProviderEntity.class, ProviderRegistry.ENTITY.get(), null, null);
        }
    }

    static void registerCapabilities(RegisterCapabilitiesEvent event) {
        var type = ProviderRegistry.ENTITY.get();
        event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST, type, (be, side) -> be);
        // AE2 also exposes this inventory through NeoForge's item and fluid adapters.
        event.registerBlockEntity(AECapabilities.GENERIC_INTERNAL_INV, type,
                (be, side) -> be.enabled() ? be.getLogic().getReturnInv() : null);
    }

    public Tier tier() {
        return ((ProviderBlock) getBlockState().getBlock()).tier;
    }

    public boolean enabled() {
        return ProviderConfig.of(tier()).enabled.get();
    }

    @Override protected Item getItemFromBlockEntity() {
        return getBlockState().getBlock().asItem();
    }

    @Override public ItemStack getMainMenuIcon() {
        return new ItemStack(getItemFromBlockEntity());
    }

    @Override public AEItemKey getTerminalIcon() {
        return AEItemKey.of(getItemFromBlockEntity());
    }

    @Override public boolean isVisibleInTerminal() {
        return enabled() && super.isVisibleInTerminal();
    }

    @Override protected PatternProviderLogic createLogic() {
        // Called by AE2's constructor. Use the already-installed block state to resolve the tier.
        return new PatternProviderLogic(getMainNode(), this, ProviderConfig.of(tier()).slots.getAsInt()) {
            @Override public InternalInventory getPatternInv() {
                return clientPatterns != null ? clientPatterns : super.getPatternInv();
            }

            @Override public void updatePatterns() {
                if (enabled()) super.updatePatterns();
            }
        };
    }

    @Override protected void writeToStream(RegistryFriendlyByteBuf data) {
        super.writeToStream(data);
        data.writeVarInt(logic.getPatternInv().size());
    }

    @Override protected boolean readFromStream(RegistryFriendlyByteBuf data) {
        boolean changed = super.readFromStream(data);
        int size = data.readVarInt();
        if (size < 1 || size > 256) throw new IllegalArgumentException("Invalid pattern capacity " + size);
        // Only the menu needs a client-side mirror if the server config differs.
        if (size != logic.getPatternInv().size()) clientPatterns = new AppEngInternalInventory(size);
        return changed;
    }

    @Override public void openMenu(Player player, MenuHostLocator locator) {
        if (MenuOpener.open(ProviderRegistry.MENU.get(), player, locator) && !surplus.isEmpty()) {
            surplus.forEach(player.getInventory()::placeItemBackInInventory);
            surplus.clear();
            saveChanges();
        }
    }

    @Override public void returnToMainMenu(Player player, ISubMenu subMenu) {
        MenuOpener.returnTo(ProviderRegistry.MENU.get(), player, subMenu.getLocator());
    }

    @Override public void loadTag(CompoundTag data, HolderLookup.Provider registries) {
        super.loadTag(data, registries);
        // AE2 ignores saved slots beyond the new capacity. Recover them into holes first.
        surplus.clear();
        var patterns = logic.getPatternInv();
        int free = 0;
        for (var tag : data.getList(PatternProviderLogic.NBT_MEMORY_CARD_PATTERNS, Tag.TAG_COMPOUND)) {
            var entry = (CompoundTag) tag;
            if (entry.getInt("Slot") < patterns.size()) continue;
            var pattern = ItemStack.parseOptional(registries, entry);
            if (pattern.isEmpty()) continue;
            while (free < patterns.size() && !patterns.getStackInSlot(free).isEmpty()) free++;
            if (free < patterns.size()) patterns.setItemDirect(free++, pattern);
            else surplus.add(pattern);
        }
    }

    @Override public void saveAdditional(CompoundTag data, HolderLookup.Provider registries) {
        super.saveAdditional(data, registries);
        if (surplus.isEmpty()) return;
        // Keep the native format so a later capacity increase restores these slots directly.
        var entries = data.getList(PatternProviderLogic.NBT_MEMORY_CARD_PATTERNS, Tag.TAG_COMPOUND);
        int slot = logic.getPatternInv().size();
        for (var stack : surplus) {
            var entry = new CompoundTag();
            entry.putInt("Slot", slot++);
            entries.add(stack.save(registries, entry));
        }
        data.put(PatternProviderLogic.NBT_MEMORY_CARD_PATTERNS, entries);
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
