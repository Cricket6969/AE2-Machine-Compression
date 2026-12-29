package dev.ae2compression;

import java.util.List;
import java.util.Set;

import appeng.api.networking.IGridNode;
import appeng.api.networking.ticking.TickRateModulation;
import appeng.api.orientation.BlockOrientation;
import appeng.api.upgrades.UpgradeInventories;
import appeng.core.definitions.AEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public final class PortEntity extends appeng.blockentity.storage.IOPortBlockEntity {
    private final AssemblerCards cards = new AssemblerCards();

    PortEntity(BlockPos pos, BlockState state) {
        super(AssemblerRegistry.PORT.get(), pos, state);
        setCardCapacity(Machine.PORT.cards(tier()));
    }

    public Tier tier() { return ((PortBlock) getBlockState().getBlock()).tier; }
    public boolean enabled() { return Machine.PORT.enabled(tier()); }

    private void setCardCapacity(int size) {
        ((AssemblerCards.Host) (Object) this).ae2compression$setCards(
                UpgradeInventories.forMachine(getBlockState().getBlock(), size, this::saveChanges));
    }

    @Override public Set<Direction> getGridConnectableSides(BlockOrientation orientation) {
        return enabled() ? super.getGridConnectableSides(orientation) : Set.of();
    }

    @Override protected Item getItemFromBlockEntity() {
        return getBlockState().getBlock().asItem();
    }

    @Override public TickRateModulation tickingRequest(IGridNode node, int ticksSinceLastCall) {
        return enabled() ? super.tickingRequest(node, ticksSinceLastCall) : TickRateModulation.SLEEP;
    }

    // AE2 applies its normal factors for the first three cards after this base is supplied.
    public long transferBase(long base) {
        int count = getUpgrades().getInstalledUpgrades(AEItems.SPEED_CARD);
        long scaled = base * Machine.PORT.speed(tier());
        return count <= 3 ? scaled : scaled * (8L + 4L * (count - 3));
    }

    @Override protected void writeToStream(RegistryFriendlyByteBuf data) {
        super.writeToStream(data);
        data.writeVarInt(getUpgrades().size());
    }

    @Override protected boolean readFromStream(RegistryFriendlyByteBuf data) {
        boolean changed = super.readFromStream(data);
        int size = data.readVarInt();
        if (size < 0 || size > 32) throw new IllegalArgumentException("Invalid upgrade panel size " + size);
        if (size != getUpgrades().size()) setCardCapacity(size);
        return changed;
    }

    @Override public void loadTag(CompoundTag data, HolderLookup.Provider registries) {
        super.loadTag(data, registries);
        cards.read(data, getUpgrades().size());
    }

    @Override public void saveAdditional(CompoundTag data, HolderLookup.Provider registries) {
        super.saveAdditional(data, registries);
        cards.write(data);
    }

    @Override public void addAdditionalDrops(Level level, BlockPos pos, List<ItemStack> drops) {
        super.addAdditionalDrops(level, pos, drops);
        cards.drop(level.registryAccess(), drops);
    }

    @Override public void clearContent() {
        super.clearContent();
        cards.clear();
    }
}
