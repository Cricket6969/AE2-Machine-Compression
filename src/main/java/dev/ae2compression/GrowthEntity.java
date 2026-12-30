package dev.ae2compression;

import java.util.Set;

import appeng.api.config.Actionable;
import appeng.api.ids.AETags;
import appeng.api.networking.IGridNode;
import appeng.api.networking.ticking.IGridTickable;
import appeng.api.networking.ticking.TickRateModulation;
import appeng.api.networking.ticking.TickingRequest;
import appeng.api.orientation.BlockOrientation;
import appeng.block.misc.GrowthAcceleratorBlock;
import appeng.blockentity.misc.GrowthAcceleratorBlockEntity;
import appeng.core.AEConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;

/** Retain AE2's power connections, visual state, crank and configured growth interval. */
public final class GrowthEntity extends GrowthAcceleratorBlockEntity implements IGridTickable {
    private final int interval;
    private final int speed;
    private final double attemptCost;
    private int phase;

    GrowthEntity(BlockPos pos, BlockState state) {
        super(ChargerRegistry.GROWTH.get(), pos, state);
        interval = Math.max(1, AEConfig.instance().getGrowthAcceleratorSpeed());
        speed = Machine.GROWTH.speed(tier());
        int base = Machine.GROWTH.energy(tier());
        double draw = (double) base * speed;
        attemptCost = (double) base * interval;
        // Offset neighboring machines so they do not all do their extra work together.
        phase = Math.floorMod(net.minecraft.util.Mth.getSeed(pos), interval);
        getMainNode().addService(IGridTickable.class, this).setIdlePowerUsage(enabled() ? draw : 0);
        int buffer = Machine.GROWTH.capacity(tier());
        setInternalMaxPower(Math.max(draw * interval, buffer == 0 ? draw * 200 : buffer));
    }

    private Tier tier() { return ((GrowthBlock) getBlockState().getBlock()).tier; }
    private boolean enabled() { return Machine.GROWTH.enabled(tier()); }

    @Override protected Item getItemFromBlockEntity() { return getBlockState().getBlock().asItem(); }

    @Override public Set<Direction> getGridConnectableSides(BlockOrientation orientation) {
        return enabled() ? super.getGridConnectableSides(orientation) : Set.of();
    }

    @Override public boolean isPowered() {
        if (isClientSide()) return super.isPowered();
        return enabled() && (getMainNode().isPowered() || getInternalCurrentPower() >= attemptCost);
    }

    @Override public TickingRequest getTickingRequest(IGridNode node) {
        return new TickingRequest(1, 1, !enabled());
    }

    @Override public TickRateModulation tickingRequest(IGridNode node, int elapsed) {
        if (!enabled()) return TickRateModulation.SLEEP;
        // Carry only fractions. Power outages and chunk loads cannot bank missed work.
        phase += speed;
        int attempts = phase / interval;
        phase %= interval;
        // An online grid already pays the idle draw. FE and cranks use the local buffer instead.
        if (attempts > 0 && !getMainNode().isPowered()) {
            attempts = Math.min(attempts, (int) (getInternalCurrentPower() / attemptCost));
            if (attempts > 0) {
                extractAEPower(attemptCost * attempts, Actionable.MODULATE);
                saveChanges();
            }
        }
        if (isPowered() != getBlockState().getValue(GrowthAcceleratorBlock.POWERED)) markForUpdate();
        if (attempts > 0 && level instanceof ServerLevel server) {
            for (var direction : Direction.values()) {
                var pos = getBlockPos().relative(direction);
                for (int i = 0; i < attempts; i++) {
                    var neighbor = server.getBlockState(pos);
                    if (!neighbor.is(AETags.GROWTH_ACCELERATABLE)) break;
                    neighbor.randomTick(server, pos, server.getRandom());
                }
            }
        }
        return TickRateModulation.SAME;
    }
}
