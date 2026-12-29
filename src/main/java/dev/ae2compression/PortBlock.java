package dev.ae2compression;

import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;

public final class PortBlock extends appeng.block.storage.IOPortBlock {
    final Tier tier;

    PortBlock(Tier tier) {
        super();
        this.tier = tier;
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return Machine.PORT.enabled(tier) ? super.getStateForPlacement(context) : null;
    }
}
