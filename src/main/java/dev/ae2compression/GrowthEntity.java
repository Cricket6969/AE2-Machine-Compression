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
    GrowthEntity(BlockPos pos, BlockState state) {
        super(ChargerRegistry.GROWTH.get(), pos, state);
        // Replace the single growth service before the grid node is created.
        getMainNode().addService(IGridTickable.class, this)
                .setIdlePowerUsage(enabled() ? (double) speed() * energy() : 0);
        setInternalMaxPower(Math.max(MAX_STORED_POWER, (double) interval() * energy() * speed()));
    }

    private Tier tier() { return ((GrowthBlock) getBlockState().getBlock()).tier; }
    private boolean enabled() { return Machine.GROWTH.enabled(tier()); }
    private int speed() { return Machine.GROWTH.speed(tier()); }
    private int energy() { return Machine.GROWTH.energy(tier()); }
    private int interval() { return Math.max(1, AEConfig.instance().getGrowthAcceleratorSpeed()); }

    @Override protected Item getItemFromBlockEntity() { return getBlockState().getBlock().asItem(); }

    @Override public Set<Direction> getGridConnectableSides(BlockOrientation orientation) {
        return enabled() ? super.getGridConnectableSides(orientation) : Set.of();
    }

    @Override public boolean isPowered() {
        if (isClientSide()) return super.isPowered();
        return enabled() && (getMainNode().isPowered() || getInternalCurrentPower() >= (double) energy() * interval());
    }

    @Override public TickingRequest getTickingRequest(IGridNode node) {
        int delay = interval();
        return new TickingRequest(delay, delay, !enabled());
    }

    @Override public TickRateModulation tickingRequest(IGridNode node, int elapsed) {
        if (!enabled()) return TickRateModulation.SLEEP;
        int attempts = speed();
        // An online grid already pays the idle draw. FE and cranks use the local buffer instead.
        if (!getMainNode().isPowered()) {
            double cost = (double) energy() * interval();
            attempts = Math.min(attempts, (int) (getInternalCurrentPower() / cost));
            if (attempts > 0) {
                extractAEPower(cost * attempts, Actionable.MODULATE);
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
