package dev.ae2compression;

import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.config.PowerUnit;
import appeng.api.networking.IManagedGridNode;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** Local buffer is in physical AE. All work costs apply AE2's configured power multiplier once. */
final class InscriberPower implements IEnergyStorage {
    private int capacity() { return MachineConfig.of(owner.tier()).buffer.get(); }
    private final CombinedInscriberEntity owner;
    private double stored;

    InscriberPower(CombinedInscriberEntity owner) { this.owner = owner; }
    double storedAE() { return stored; }
    void restore(double ae) { stored = Math.clamp(ae, 0, capacity()); }

    // Only draw the difference from the grid. If modulation delivers less than simulation,
    // retain it in the local buffer and withhold the progress step.
    int pay(int costAE, int requested, boolean starting, IManagedGridNode node) {
        double each = PowerMultiplier.CONFIG.multiply(costAE);
        if (each <= 0) return requested;
        double need = requested * each;
        if (stored < need) {
            var grid = node.getGrid();
            if (grid != null) {
                var service = grid.getEnergyService();
                double available = stored + service.extractAEPower(need - stored, Actionable.SIMULATE, PowerMultiplier.ONE);
                int fundable = Math.min(requested, (int) Math.floor(available / each));
                if (!starting && fundable < requested) return 0;
                double draw = fundable * each - stored;
                if (draw > 0) {
                    stored += service.extractAEPower(draw, Actionable.MODULATE, PowerMultiplier.ONE);
                    owner.markDirty();
                }
            }
        }
        int count = Math.min(requested, (int) Math.floor(stored / each));
        if (!starting && count < requested) return 0;
        stored -= count * each;
        return count;
    }

    private static int toFE(double ae) { return (int) PowerUnit.AE.convertTo(PowerUnit.FE, ae); }
    @Override public int getEnergyStored() { return toFE(stored); }
    @Override public int getMaxEnergyStored() { return toFE(capacity()); }
    @Override public boolean canExtract() { return false; }
    @Override public int extractEnergy(int amount, boolean simulate) { return 0; }
    @Override public boolean canReceive() { return !owner.isRemoved() && owner.tier().active(); }
    @Override public int receiveEnergy(int amount, boolean simulate) {
        if (!canReceive()) return 0;
        int accepted = Math.clamp(amount, 0, toFE(capacity() - stored));
        if (!simulate && accepted > 0) {
            stored += PowerUnit.FE.convertTo(PowerUnit.AE, accepted);
            owner.markDirty();
        }
        return accepted;
    }
}
