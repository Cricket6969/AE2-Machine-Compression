package dev.ae2compression;

import appeng.client.render.tesr.ChargerBlockEntityRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = Compression.ID, value = Dist.CLIENT)
public final class ChargerClient {
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ChargerRegistry.CHARGER.get(), ChargerBlockEntityRenderer.FACTORY);
    }
}
