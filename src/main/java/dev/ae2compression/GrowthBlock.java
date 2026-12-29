package dev.ae2compression;

import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;

public final class GrowthBlock extends appeng.block.misc.GrowthAcceleratorBlock {
    final Tier tier;

    GrowthBlock(Tier tier) { this.tier = tier; }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return Machine.GROWTH.enabled(tier) ? super.getStateForPlacement(context) : null;
    }
}
