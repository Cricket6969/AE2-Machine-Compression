package dev.ae2compression.mixin;

import appeng.api.upgrades.IUpgradeInventory;
import appeng.blockentity.storage.IOPortBlockEntity;
import dev.ae2compression.AssemblerCards;
import dev.ae2compression.PortEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(value = IOPortBlockEntity.class, remap = false)
abstract class PortMixin implements AssemblerCards.Host {
    @Shadow @Final @Mutable private IUpgradeInventory upgrades;

    @Override public void ae2compression$setCards(IUpgradeInventory inventory) {
        this.upgrades = inventory;
    }

    @ModifyConstant(method = "tickingRequest", constant = @Constant(longValue = 256L))
    private long ae2compression$transferBudget(long base) {
        return (Object) this instanceof PortEntity port ? port.transferBase(base) : base;
    }
}
