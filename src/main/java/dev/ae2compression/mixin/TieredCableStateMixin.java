package dev.ae2compression.mixin;

import appeng.client.render.cablebus.CableBusRenderState;
import appeng.parts.CableBusContainer;
import dev.ae2compression.TieredCable;
import dev.ae2compression.TieredCableRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = CableBusContainer.class, remap = false)
abstract class TieredCableStateMixin {
    @Redirect(method = "getRenderState", at = @At(value = "NEW",
            target = "Lappeng/client/render/cablebus/CableBusRenderState;"))
    private CableBusRenderState ae2compression$cableState() {
        var bus = (CableBusContainer) (Object) this;
        return bus.getPart(null) instanceof TieredCable cable
                ? new TieredCableRenderState(bus, cable) : new CableBusRenderState();
    }
}
