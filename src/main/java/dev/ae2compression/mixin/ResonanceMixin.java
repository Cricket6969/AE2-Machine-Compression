package dev.ae2compression.mixin;

import appeng.api.networking.IGridNodeService;
import appeng.api.networking.energy.IPassiveEnergyGenerator;
import appeng.blockentity.networking.CrystalResonanceGeneratorBlockEntity;
import dev.ae2compression.ResonanceBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = CrystalResonanceGeneratorBlockEntity.class, remap = false)
abstract class ResonanceMixin {
    @ModifyArg(method = "<init>", index = 1, at = @At(value = "INVOKE",
            target = "Lappeng/api/networking/IManagedGridNode;addService(Ljava/lang/Class;Lappeng/api/networking/IGridNodeService;)Lappeng/api/networking/IManagedGridNode;"))
    private IGridNodeService ae2compression$rate(IGridNodeService service) {
        var host = (CrystalResonanceGeneratorBlockEntity) (Object) this;
        return host.getBlockState().getBlock() instanceof ResonanceBlock block
                && service instanceof IPassiveEnergyGenerator generator ? block.scale(generator) : service;
    }
}
