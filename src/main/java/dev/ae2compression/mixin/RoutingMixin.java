package dev.ae2compression.mixin;

import appeng.me.GridNode;
import appeng.me.pathfinding.PathingCalculation;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ae2compression.ChannelLimits;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = PathingCalculation.class, remap = false)
abstract class RoutingMixin {
    @WrapOperation(method = "tryUseChannel", at = @At(value = "INVOKE",
            target = "Lappeng/me/GridNode;getMaxChannels()I"))
    private int ae2compression$channelLimit(GridNode node, Operation<Integer> original) {
        return ChannelLimits.allocationLimit(node, original.call(node));
    }
}
