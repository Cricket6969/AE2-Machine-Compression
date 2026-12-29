package dev.ae2compression;

import appeng.api.networking.energy.IPassiveEnergyGenerator;
import appeng.block.networking.CrystalResonanceGeneratorBlock;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;

public final class ResonanceBlock extends CrystalResonanceGeneratorBlock {
    private final Tier tier;

    ResonanceBlock(Tier tier) { this.tier = tier; }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return Machine.RESONANCE.enabled(tier) ? super.getStateForPlacement(context) : null;
    }

    // AE2 owns arbitration between generators, suppression, tooltips and visual state.
    public IPassiveEnergyGenerator scale(IPassiveEnergyGenerator original) {
        return new IPassiveEnergyGenerator() {
            @Override public double getRate() {
                return Machine.RESONANCE.enabled(tier) ? original.getRate() * Machine.RESONANCE.speed(tier) : 0;
            }
            @Override public boolean isSuppressed() { return original.isSuppressed(); }
            @Override public void setSuppressed(boolean value) { original.setSuppressed(value); }
        };
    }
}
