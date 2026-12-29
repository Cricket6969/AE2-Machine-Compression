package dev.ae2compression;

import appeng.block.networking.ControllerBlock;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;

public final class TieredControllerBlock extends ControllerBlock {
    public final Tier tier;

    TieredControllerBlock(Tier tier) { this.tier = tier; }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return NetworkRegistry.controllerEnabled(tier) ? super.getStateForPlacement(context) : null;
    }
}
