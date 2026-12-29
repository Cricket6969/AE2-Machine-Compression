package dev.ae2compression.mixin;

import appeng.api.upgrades.IUpgradeInventory;
import appeng.blockentity.crafting.MolecularAssemblerBlockEntity;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.ae2compression.AssemblerCards;
import dev.ae2compression.AssemblerEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = MolecularAssemblerBlockEntity.class, remap = false)
abstract class AssemblerMixin implements AssemblerCards.Host {
    @Shadow @Final @Mutable private IUpgradeInventory upgrades;

    @Override public void ae2compression$setCards(IUpgradeInventory inventory) {
        this.upgrades = inventory;
    }

    // The pinned AE2 switch has no default arm. Reuse its highest arm and
    // account for additional cards when purchasing work from the ME grid.
    @ModifyExpressionValue(method = "tickingRequest", at = @At(value = "INVOKE",
            target = "Lappeng/api/upgrades/IUpgradeInventory;getInstalledUpgrades(Lnet/minecraft/world/level/ItemLike;)I"))
    private int ae2compression$speedArm(int installed) {
        return (Object) this instanceof AssemblerEntity ? Math.min(5, installed) : installed;
    }

    @Inject(method = "userPower", at = @At("HEAD"), cancellable = true)
    private void ae2compression$work(int elapsed, int base, double tax, CallbackInfoReturnable<Integer> cir) {
        if ((Object) this instanceof AssemblerEntity machine)
            cir.setReturnValue(machine.advance(elapsed, base, tax));
    }
}
