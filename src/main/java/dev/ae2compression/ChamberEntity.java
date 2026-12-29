package dev.ae2compression;

import appeng.api.config.Actionable;
import appeng.api.networking.IGridNode;
import appeng.api.networking.ticking.TickRateModulation;
import appeng.api.networking.ticking.TickingRequest;
import appeng.blockentity.misc.VibrationChamberBlockEntity;
import appeng.core.AEConfig;
import dev.ae2compression.mixin.ChamberAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;

/** Keep AE2's fuel filter, container returns, upgrade inventory, menu, and saved burn time. */
public final class ChamberEntity extends VibrationChamberBlockEntity {
    private static final double EPSILON = 1e-7;
    private double target = AEConfig.instance().getVibrationChamberBaseEnergyPerFuelTick();
    private double generated;

    ChamberEntity(BlockPos pos, BlockState state) {
        super(PowerRegistry.CHAMBER.get(), pos, state);
    }

    private Tier tier() { return ((ChamberBlock) getBlockState().getBlock()).tier; }
    boolean enabled() { return Machine.CHAMBER.enabled(tier()); }
    public double efficiency() { return Machine.CHAMBER.energy(tier()) / 100.0; }
    @Override protected Item getItemFromBlockEntity() { return getBlockState().getBlock().asItem(); }
    @Override public double getMaxEnergyRate() { return super.getMaxEnergyRate() * Machine.CHAMBER.speed(tier()); }
    @Override public double getEnergyPerFuelTick() { return super.getEnergyPerFuelTick() * efficiency(); }
    @Override public double getCurrentFuelTicksPerTick() { return generated / getEnergyPerFuelTick(); }

    @Override public void saveAdditional(CompoundTag data, HolderLookup.Provider registries) {
        super.saveAdditional(data, registries);
        data.putDouble("targetAE", target);
    }

    @Override public void loadTag(CompoundTag data, HolderLookup.Provider registries) {
        super.loadTag(data, registries);
        double saved = data.getDouble("targetAE");
        if (Double.isFinite(saved) && saved > 0) target = saved;
    }

    private boolean hasFuel() {
        return getRemainingFuelTicks() > 0 || hasBurnTime(getInternalInventory().getStackInSlot(0));
    }

    @Override public TickingRequest getTickingRequest(IGridNode node) {
        return new TickingRequest(1, 1, !enabled() || !hasFuel());
    }

    @Override public TickRateModulation tickingRequest(IGridNode node, int elapsed) {
        generated = 0;
        if (!enabled()) return TickRateModulation.SLEEP;
        var energy = node.getGrid().getEnergyService();
        var fuel = (ChamberAccess) (Object) this;
        double max = getMaxEnergyRate();
        double min = Math.min(max, AEConfig.instance().getVibrationChamberMinEnergyPerGameTick());
        double aePerFuelTick = getEnergyPerFuelTick();
        if (max <= 0 || aePerFuelTick <= 0) return TickRateModulation.IDLE;
        target = Math.clamp(target, min, max);
        double budget = target;
        if (budget <= EPSILON && energy.injectPower(1, Actionable.SIMULATE) < 1) budget = Math.min(1, max);
        // A high tier can finish several items per tick. Bound work to the contents of the single fuel slot.
        int items = getInternalInventory().getStackInSlot(0).getCount();
        while (budget > EPSILON) {
            if (getRemainingFuelTicks() <= 0) {
                if (items-- <= 0 || energy.injectPower(budget, Actionable.SIMULATE) >= budget) break;
                fuel.ae2compression$eatFuel();
                if (getRemainingFuelTicks() <= 0) break;
            }
            double available = getRemainingFuelTicks() * aePerFuelTick;
            double offer = Math.min(available, budget);
            double accepted = offer - energy.injectPower(offer, Actionable.MODULATE);
            if (accepted <= 0) break;
            generated += accepted;
            budget -= accepted;
            fuel.ae2compression$remaining(accepted >= available ? 0 : (available - accepted) / aePerFuelTick);
            if (accepted < offer) break;
        }
        // Match AE2's 100-tick ramp. Never bank the time spent asleep or charge for rejected power.
        target = Math.clamp(target + (budget > EPSILON ? -1 : 1) * (max - min) / 100, min, max);
        if (generated > 0) saveChanges();
        if (isOn != (getRemainingFuelTicks() > 0)) {
            isOn = getRemainingFuelTicks() > 0;
            markForUpdate();
        }
        if (!hasFuel()) {
            target = AEConfig.instance().getVibrationChamberBaseEnergyPerFuelTick();
            return TickRateModulation.SLEEP;
        }
        return TickRateModulation.FASTER;
    }
}
