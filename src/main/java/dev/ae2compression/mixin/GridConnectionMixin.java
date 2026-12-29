package dev.ae2compression.mixin;

import appeng.me.GridConnection;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.ae2compression.ChannelLimits;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = GridConnection.class, remap = false)
abstract class GridConnectionMixin {
    @ModifyExpressionValue(method = "getMaxChannels", at = @At(value = "CONSTANT", args = "intValue=32"))
    private int ae2compression$linkCapacity(int original) {
        var link = (GridConnection) (Object) this;
        return ChannelLimits.connection(link.a(), link.b(), original);
    }
}
