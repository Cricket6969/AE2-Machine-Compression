package dev.ae2compression.mixin;

import appeng.menu.implementations.VibrationChamberMenu;
import dev.ae2compression.ChamberEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = VibrationChamberMenu.class, remap = false)
abstract class ChamberMenuMixin {
    @Inject(method = "getFuelEfficiency", at = @At("RETURN"), cancellable = true)
    private void ae2compression$efficiency(CallbackInfoReturnable<Double> result) {
        if (((VibrationChamberMenu) (Object) this).getHost() instanceof ChamberEntity chamber)
            result.setReturnValue(result.getReturnValue() * chamber.efficiency());
    }
}
