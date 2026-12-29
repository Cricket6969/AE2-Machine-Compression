package dev.ae2compression;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class ChargerBlock extends appeng.block.misc.ChargerBlock {
    final Tier tier;

    ChargerBlock(Tier tier) { this.tier = tier; }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return Machine.CHARGER.enabled(tier) ? super.getStateForPlacement(context) : null;
    }

    @Override protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos,
                                                        Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof ChargerEntity charger && charger.getInternalInventory().isEmpty()) {
            if (!charger.enabled()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            int count = charger.inputLimit(held);
            if (count > 0) {
                if (!level.isClientSide) charger.getInternalInventory().setItemDirect(0, held.split(count));
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        // AE2 handles removing items and all other interactions.
        return super.useItemOn(held, state, level, pos, player, hand, hit);
    }
}
