package dev.ae2compression.mixin;

import appeng.me.GridNode;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.ae2compression.ChannelLimits;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = GridNode.class, remap = false)
abstract class GridChannelMixin {
    @ModifyExpressionValue(method = "getMaxChannels", at = @At(value = "CONSTANT", args = "intValue=32"))
    private int ae2compression$denseCapacity(int original) {
        return ChannelLimits.denseNode((GridNode) (Object) this, original);
    }
}
