package dev.ae2compression;

import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;

public final class DriveBlock extends appeng.block.storage.DriveBlock {
    final Tier tier;

    DriveBlock(Tier tier) { this.tier = tier; }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return Machine.DRIVE.enabled(tier) ? super.getStateForPlacement(context) : null;
    }
}
