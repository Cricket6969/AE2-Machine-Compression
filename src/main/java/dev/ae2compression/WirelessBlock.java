package dev.ae2compression;

import appeng.block.networking.WirelessAccessPointBlock;
import appeng.menu.MenuOpener;
import appeng.menu.locator.MenuLocators;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class WirelessBlock extends WirelessAccessPointBlock {
    public final Tier tier;

    WirelessBlock(Tier tier) { this.tier = tier; }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return Machine.WIRELESS.enabled(tier) ? super.getStateForPlacement(context) : null;
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                         Player player, BlockHitResult hit) {
        var host = getBlockEntity(level, pos);
        if (host == null) return InteractionResult.PASS;
        if (!level.isClientSide()) MenuOpener.open(WirelessRegistry.MENU.get(), player, MenuLocators.forBlockEntity(host));
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
