package dev.ae2compression;

import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;

public final class AssemblerBlock extends appeng.block.crafting.MolecularAssemblerBlock {
    final Tier tier;

    AssemblerBlock(Tier tier) {
        super(metalProps().noOcclusion());
        this.tier = tier;
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return Machine.ASSEMBLER.enabled(tier) ? super.getStateForPlacement(context) : null;
    }
}
