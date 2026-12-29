package dev.ae2compression;

import appeng.block.crafting.PatternProviderBlock;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;

/** Keep AE2's push directions, wrench interactions, memory cards and dismantling behavior. */
public final class ProviderBlock extends PatternProviderBlock {
    final Tier tier;

    ProviderBlock(Tier tier) {
        this.tier = tier;
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return ProviderConfig.of(tier).enabled.get() ? super.getStateForPlacement(context) : null;
    }
}
