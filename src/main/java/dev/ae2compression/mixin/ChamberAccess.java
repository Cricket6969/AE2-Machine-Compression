package dev.ae2compression.mixin;

import appeng.blockentity.misc.VibrationChamberBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = VibrationChamberBlockEntity.class, remap = false)
public interface ChamberAccess {
    @Invoker("eatFuel") void ae2compression$eatFuel();
    @Accessor("remainingFuelTicks") void ae2compression$remaining(double ticks);
}
