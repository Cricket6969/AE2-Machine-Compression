package dev.ae2compression;

import java.util.Set;

import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.config.PowerUnit;
import appeng.api.inventories.InternalInventory;
import appeng.api.networking.IGridNode;
import appeng.api.networking.ticking.TickRateModulation;
import appeng.api.networking.ticking.TickingRequest;
import appeng.api.orientation.BlockOrientation;
import appeng.blockentity.misc.ChargerBlockEntity;
import appeng.blockentity.misc.ChargerRecipes;
import appeng.core.settings.TickRates;
import appeng.util.Platform;
import appeng.util.inv.AppEngInternalInventory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** AE2 retains its one slot, filters, power interfaces, crank, rendering and tool charging. */
public final class ChargerEntity extends ChargerBlockEntity {
    private final InternalInventory slot = super.getInternalInventory();
    private final InternalInventory inventory = new BatchSlot();
    private boolean runningRecipe;
    private int cycleTicks;

    ChargerEntity(BlockPos pos, BlockState state) {
        super(ChargerRegistry.CHARGER.get(), pos, state);
        ((AppEngInternalInventory) slot).setMaxStackSize(0, batch());
        setInternalMaxPower(batch() * itemCost());
    }

    private Tier tier() { return ((ChargerBlock) getBlockState().getBlock()).tier; }
    boolean enabled() { return Machine.CHARGER.enabled(tier()); }
    private int batch() { return Machine.CHARGER.batch(tier()); }
    private double itemCost() { return PowerMultiplier.CONFIG.multiply(Machine.CHARGER.energy(tier())); }

    @Override protected Item getItemFromBlockEntity() { return getBlockState().getBlock().asItem(); }

    @Override public Set<Direction> getGridConnectableSides(BlockOrientation orientation) {
        return enabled() ? super.getGridConnectableSides(orientation) : Set.of();
    }

    @Override public InternalInventory getInternalInventory() { return inventory; }

    int inputLimit(ItemStack input) {
        if (input.isEmpty()) return 0;
        if (Platform.isChargeable(input)) return 1;
        var recipe = ChargerRecipes.findRecipe(level, input);
        if (recipe == null || recipe.result.isEmpty()) return 0;
        int fits = recipe.result.getMaxStackSize() / recipe.result.getCount();
        return Math.min(Math.min(batch(), input.getMaxStackSize()), fits);
    }

    // One result stack must fit even when a datapack recipe yields several items per input.
    private final class BatchSlot implements InternalInventory {
        @Override public int size() { return 1; }
        @Override public int getSlotLimit(int i) { return slot.getSlotLimit(i); }
        @Override public ItemStack getStackInSlot(int i) { return slot.getStackInSlot(i); }
        @Override public void setItemDirect(int i, ItemStack stack) { slot.setItemDirect(i, stack); }
        @Override public boolean isItemValid(int i, ItemStack stack) { return !isRemoved() && enabled() && slot.isItemValid(i, stack); }
        @Override public ItemStack extractItem(int i, int count, boolean simulate) {
            return isRemoved() ? ItemStack.EMPTY : slot.extractItem(i, count, simulate);
        }

        @Override public ItemStack insertItem(int i, ItemStack stack, boolean simulate) {
            if (isRemoved() || !enabled()) return stack;
            int space = inputLimit(stack) - slot.getStackInSlot(i).getCount();
            if (space <= 0) return stack;
            if (stack.getCount() <= space) return slot.insertItem(i, stack, simulate);
            var unaccepted = slot.insertItem(i, stack.copyWithCount(space), simulate);
            return stack.copyWithCount(stack.getCount() - space + unaccepted.getCount());
        }
    }

    private static int period() { return Math.max(1, TickRates.Charger.getMin()); }

    @Override public TickingRequest getTickingRequest(IGridNode node) {
        int interval = Math.max(1, period() / Machine.CHARGER.speed(tier()));
        return new TickingRequest(interval, interval, !enabled());
    }

    @Override public TickRateModulation tickingRequest(IGridNode node, int elapsed) {
        if (!enabled()) return TickRateModulation.SLEEP;
        int speed = Machine.CHARGER.speed(tier());
        ItemStack input = slot.getStackInSlot(0);
        if (!input.isEmpty() && Platform.isChargeable(input)) {
            runningRecipe = false;
            cycleTicks = 0;
            return super.tickingRequest(node, (int) Math.min(Integer.MAX_VALUE, (long) elapsed * speed));
        }

        // Carry fractional work between grid ticks, without banking idle time or chunk downtime.
        int period = period();
        int scaled = Math.min(period, Math.max(1, elapsed)) * speed;
        boolean previous = runningRecipe;
        runningRecipe = false;
        int count = input.getCount();
        if (count > 0 && count <= batch() && getInternalCurrentPower() >= count * itemCost()) {
            var recipe = ChargerRecipes.findRecipe(level, input);
            if (recipe != null && !recipe.result.isEmpty()
                    && count <= recipe.result.getMaxStackSize() / recipe.result.getCount()) {
                runningRecipe = true;
                // Retain AE2's 20% chance per work cycle.
                cycleTicks += scaled;
                while (cycleTicks >= period) {
                    cycleTicks -= period;
                    if (level.getRandom().nextFloat() > 0.8f) {
                        cycleTicks = 0;
                        extractAEPower(count * itemCost(), Actionable.MODULATE, PowerMultiplier.ONE);
                        slot.setItemDirect(0, recipe.result.copyWithCount(count * recipe.result.getCount()));
                        break;
                    }
                }
            }
        }
        if (!runningRecipe) cycleTicks = 0;
        if (previous != runningRecipe) markForUpdate();
        double needed = getInternalMaxPower() - getInternalCurrentPower();
        if (needed > 0) {
            double request = Math.min(needed, getInternalMaxPower() * scaled / (2.0 * period));
            getMainNode().ifPresent(grid -> {
                var ae = grid.getEnergyService().extractAEPower(request, Actionable.MODULATE, PowerMultiplier.ONE);
                if (ae > 0) {
                    injectExternalPower(PowerUnit.AE, ae, Actionable.MODULATE);
                    saveChanges();
                }
            });
        }
        return TickRateModulation.FASTER;
    }

    @Override public boolean isWorking() {
        var input = slot.getStackInSlot(0);
        return runningRecipe || (!input.isEmpty() && Platform.isChargeable(input) && super.isWorking());
    }

    @Override protected void writeToStream(RegistryFriendlyByteBuf data) {
        super.writeToStream(data);
        data.writeBoolean(runningRecipe);
        data.writeVarInt(slot.getStackInSlot(0).getCount());
    }

    @Override protected boolean readFromStream(RegistryFriendlyByteBuf data) {
        boolean changed = super.readFromStream(data);
        runningRecipe = data.readBoolean();
        int count = data.readVarInt();
        var stack = slot.getStackInSlot(0);
        if (!stack.isEmpty()) stack.setCount(count);
        return changed;
    }
}
