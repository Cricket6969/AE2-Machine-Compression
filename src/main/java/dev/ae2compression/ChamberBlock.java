package dev.ae2compression;

import appeng.api.orientation.IOrientationStrategy;
import appeng.api.orientation.OrientationStrategies;
import appeng.block.AEBaseEntityBlock;
import appeng.block.misc.VibrationChamberBlock;
import appeng.blockentity.misc.VibrationChamberBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.menu.MenuOpener;
import appeng.menu.implementations.VibrationChamberMenu;
import appeng.menu.locator.MenuLocators;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

public final class ChamberBlock extends AEBaseEntityBlock<VibrationChamberBlockEntity> {
    final Tier tier;

    ChamberBlock(Tier tier) {
        super(metalProps().strength(4.2f));
        this.tier = tier;
        registerDefaultState(defaultBlockState().setValue(VibrationChamberBlock.ACTIVE, false));
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return Machine.CHAMBER.enabled(tier) ? super.getStateForPlacement(context) : null;
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(VibrationChamberBlock.ACTIVE);
    }

    @Override protected BlockState updateBlockStateFromBlockEntity(BlockState state, VibrationChamberBlockEntity be) {
        return state.setValue(VibrationChamberBlock.ACTIVE, be.isOn);
    }

    @Override public IOrientationStrategy getOrientationStrategy() { return OrientationStrategies.full(); }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                         Player player, BlockHitResult hit) {
        var be = getBlockEntity(level, pos);
        if (be == null) return InteractionResult.PASS;
        if (!level.isClientSide()) MenuOpener.open(VibrationChamberMenu.TYPE, player, MenuLocators.forBlockEntity(be));
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        AEBlocks.VIBRATION_CHAMBER.block().animateTick(state, level, pos, random);
    }
}
