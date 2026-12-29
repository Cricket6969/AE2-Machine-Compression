package dev.ae2compression.mixin;

import appeng.blockentity.networking.ControllerBlockEntity;
import dev.ae2compression.NetworkRegistry;
import dev.ae2compression.TieredControllerBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = ControllerBlockEntity.class, remap = false)
abstract class ControllerPowerMixin {
    @ModifyArg(method = "<init>", index = 0, at = @At(value = "INVOKE",
            target = "Lappeng/api/networking/IManagedGridNode;setIdlePowerUsage(D)Lappeng/api/networking/IManagedGridNode;"))
    private double ae2compression$idlePower(double original) {
        var owner = (ControllerBlockEntity) (Object) this;
        return owner.getBlockState().getBlock() instanceof TieredControllerBlock controller
                ? NetworkRegistry.idleAE(controller.tier) : original;
    }
}
