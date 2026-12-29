package dev.ae2compression;

import appeng.block.networking.EnergyCellBlock;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;

public final class TieredCellBlock extends EnergyCellBlock {
    private final Tier tier;

    TieredCellBlock(Tier tier) {
        super(3_200_000 << tier.ordinal(), 3200 << tier.ordinal(), 3200 << tier.ordinal());
        this.tier = tier;
    }

    @Override public double getMaxPower() {
        return MachineConfig.loaded() ? Machine.CELL.capacity(tier) : super.getMaxPower();
    }

    @Override public double getChargeRate() {
        return MachineConfig.loaded() ? Machine.CELL.speed(tier) : super.getChargeRate();
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return Machine.CELL.enabled(tier) ? super.getStateForPlacement(context) : null;
    }
}
