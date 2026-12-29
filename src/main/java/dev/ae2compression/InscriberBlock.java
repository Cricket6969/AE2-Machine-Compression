package dev.ae2compression;

import appeng.api.orientation.*;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

public final class InscriberBlock extends BaseEntityBlock implements IOrientableBlock {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    final Tier tier;

    InscriberBlock(Properties properties, Tier tier) {
        super(properties);
        this.tier = tier;
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override protected MapCodec<InscriberBlock> codec() {
        return simpleCodec(p -> new InscriberBlock(p, tier));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, IOrientationStrategy.SPIN);
    }
    @Override public IOrientationStrategy getOrientationStrategy() { return OrientationStrategies.full(); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        if (!tier.active()) return null;
        return getOrientationStrategy().getStateForPlacement(defaultBlockState(), ctx);
    }
    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return getOrientationStrategy().setOrientation(state, rotation.rotate(state.getValue(FACING)),
                rotation.rotate(getOrientation(state).getSide(RelativeSide.TOP)));
    }
    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        return getOrientationStrategy().setOrientation(state, mirror.mirror(state.getValue(FACING)),
                mirror.mirror(getOrientation(state).getSide(RelativeSide.TOP)));
    }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CombinedInscriberEntity(pos, state);
    }
    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide && placer instanceof Player p && level.getBlockEntity(pos) instanceof CombinedInscriberEntity be)
            be.node.setOwningPlayer(p);
    }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, Compression.ENTITY.get(), (world, pos, s, be) -> be.tick());
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof CombinedInscriberEntity be)
            player.openMenu(be, be::writeMenuData);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        if (!state.is(replacement.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof CombinedInscriberEntity be)
            Containers.dropContents(level, pos, be);
        super.onRemove(state, level, pos, replacement, moving);
    }
}
