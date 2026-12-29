package dev.ae2compression;

import java.util.List;
import java.util.Set;

import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.implementations.blockentities.PatternContainerGroup;
import appeng.api.networking.IGridNode;
import appeng.api.networking.ticking.TickRateModulation;
import appeng.api.orientation.BlockOrientation;
import appeng.api.stacks.AEItemKey;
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

public final class AssemblerEntity extends appeng.blockentity.crafting.MolecularAssemblerBlockEntity {
    private final AssemblerCards cards = new AssemblerCards();
    private double prepaid;

    AssemblerEntity(BlockPos pos, BlockState state) {
        super(AssemblerRegistry.ASSEMBLER.get(), pos, state);
        setCardCapacity(Machine.ASSEMBLER.cards(tier()));
    }

    public Tier tier() { return ((AssemblerBlock) getBlockState().getBlock()).tier; }
    public boolean enabled() { return Machine.ASSEMBLER.enabled(tier()); }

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

    @Override public PatternContainerGroup getCraftingMachineInfo() {
        return new PatternContainerGroup(AEItemKey.of(getItemFromBlockEntity()), getName(),
                super.getCraftingMachineInfo().tooltip());
    }

    // Carry paid fractions across operations. A completed craft consumes 100 work, and
    // AE2 still handles all inputs, outputs, crafting events, animation and grid scheduling.
    public int advance(int elapsed, int base, double tax) {
        var grid = getMainNode().getGrid();
        if (grid == null) return 0;
        int extra = Math.max(0, getUpgrades().getInstalledUpgrades(AEItems.SPEED_CARD) - 5);
        double work = Math.min(100.0, elapsed * (base + 2.0 * extra) * Machine.ASSEMBLER.speed(tier()) / 100.0);
        double cost = tax * Machine.ASSEMBLER.energy(tier()) / 100.0;
        prepaid += grid.getEnergyService().extractAEPower(work * cost, Actionable.MODULATE, PowerMultiplier.CONFIG) / cost;
        int applied = Math.min(100 - getCraftingProgress(), (int) (prepaid + 1e-8));
        prepaid = Math.max(0.0, prepaid - applied);
        return applied;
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
