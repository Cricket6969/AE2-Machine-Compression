package dev.ae2compression;

import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;

/** Retain AE2's native Interface interactions and placement rules. */
public final class InterfaceBlock extends appeng.block.misc.InterfaceBlock {
    final Tier tier;

    InterfaceBlock(Tier tier) {
        this.tier = tier;
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return InterfaceConfig.of(tier).enabled.get() ? super.getStateForPlacement(context) : null;
    }
}
