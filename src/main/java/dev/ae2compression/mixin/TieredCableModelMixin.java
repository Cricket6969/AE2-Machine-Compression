package dev.ae2compression.mixin;

import java.util.List;

import appeng.client.render.cablebus.CableBusBakedModel;
import appeng.client.render.cablebus.CableBusRenderState;
import dev.ae2compression.TieredCableRenderState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CableBusBakedModel.class, remap = false)
abstract class TieredCableModelMixin {
    // At this point AE2 has baked the cable but has not yet appended any attachment or facade geometry.
    @Inject(method = "addCableQuads", at = @At("RETURN"))
    private void ae2compression$trim(CableBusRenderState state, List<BakedQuad> quads, CallbackInfo ci) {
        if (state instanceof TieredCableRenderState tiered) tiered.finish(quads);
    }
}
