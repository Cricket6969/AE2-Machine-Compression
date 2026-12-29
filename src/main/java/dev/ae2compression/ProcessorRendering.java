package dev.ae2compression;

import java.util.Set;

import appeng.block.crafting.AbstractCraftingUnitBlock;
import appeng.block.crafting.CraftingUnitType;
import appeng.client.render.crafting.CraftingUnitModelProvider;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.Material;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;

@EventBusSubscriber(modid = Compression.ID, value = Dist.CLIENT)
public final class ProcessorRendering {
    static final Set<String> PARTS = Set.of("light_base", "ring_corner", "ring_side_hor", "ring_side_ver");

    // Preserve AE2's connected edges and powered lights on a formed crafting CPU.
    @SubscribeEvent public static void models(ModelEvent.ModifyBakingResult event) {
        var provider = new CraftingUnitModelProvider(CraftingUnitType.ACCELERATOR);
        for (var tier : Tier.enabled()) {
            var formed = provider.getBakedModel(material -> {
                var path = material.texture().getPath();
                var part = path.substring(path.lastIndexOf('/') + 1);
                if (PARTS.contains(part))
                    material = new Material(material.atlasLocation(), ResourceLocation.fromNamespaceAndPath(
                            Compression.ID, "block/" + Machine.PROCESSOR.id(tier) + "_" + part));
                return event.getTextureGetter().apply(material);
            });
            for (var state : tier.processor().getStateDefinition().getPossibleStates())
                if (state.getValue(AbstractCraftingUnitBlock.FORMED))
                    event.getModels().put(BlockModelShaper.stateToModelLocation(state), formed);
        }
    }
}
