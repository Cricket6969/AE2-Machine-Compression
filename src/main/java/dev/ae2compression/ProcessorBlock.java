package dev.ae2compression;

import appeng.block.crafting.CraftingUnitBlock;
import appeng.block.crafting.ICraftingUnitType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;

public final class ProcessorBlock extends CraftingUnitBlock {
    private final Tier tier;

    ProcessorBlock(Tier tier) {
        super(new Unit(tier));
        this.tier = tier;
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return Machine.PROCESSOR.enabled(tier) ? super.getStateForPlacement(context) : null;
    }

    private record Unit(Tier tier) implements ICraftingUnitType {
        @Override public long getStorageBytes() { return 0; }
        @Override public int getAcceleratorThreads() {
            return Machine.PROCESSOR.enabled(tier) ? Machine.PROCESSOR.capacity(tier) : 0;
        }
        @Override public Item getItemFromType() { return tier.processor().asItem(); }
    }
}
