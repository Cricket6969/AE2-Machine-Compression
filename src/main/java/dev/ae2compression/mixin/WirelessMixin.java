package dev.ae2compression.mixin;

import appeng.blockentity.networking.WirelessAccessPointBlockEntity;
import appeng.util.inv.AppEngInternalInventory;
import dev.ae2compression.WirelessBlock;
import dev.ae2compression.WirelessBoosters;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = WirelessAccessPointBlockEntity.class, remap = false)
abstract class WirelessMixin {
    @Shadow @Final @Mutable private AppEngInternalInventory inv;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void ae2compression$inventory(BlockEntityType<?> type, BlockPos pos, BlockState state, CallbackInfo ci) {
        if (state.getBlock() instanceof WirelessBlock block)
            inv = new WirelessBoosters((WirelessAccessPointBlockEntity) (Object) this, block.tier);
    }

    @Inject(method = "getGridConnectableSides", at = @At("HEAD"), cancellable = true)
    private void ae2compression$connections(appeng.api.orientation.BlockOrientation orientation,
            CallbackInfoReturnable<java.util.Set<net.minecraft.core.Direction>> result) {
        if (inv instanceof WirelessBoosters boosters && boosters.activeSlots() == 0)
            result.setReturnValue(java.util.Set.of());
    }

    @Inject(method = "getRange", at = @At("HEAD"), cancellable = true)
    private void ae2compression$range(CallbackInfoReturnable<Double> result) {
        if (inv instanceof WirelessBoosters boosters) result.setReturnValue(boosters.range());
    }

    @Inject(method = "updatePower", at = @At("HEAD"), cancellable = true)
    private void ae2compression$idlePower(CallbackInfo ci) {
        if (inv instanceof WirelessBoosters boosters) {
            ((WirelessAccessPointBlockEntity) (Object) this).getMainNode().setIdlePowerUsage(boosters.drain());
            ci.cancel();
        }
    }
}
