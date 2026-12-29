package dev.ae2compression;

import java.util.IdentityHashMap;

import appeng.api.client.StorageCellModels;
import appeng.api.orientation.BlockOrientation;
import appeng.client.render.model.DriveBakedModel;
import appeng.client.render.tesr.CellLedRenderer;
import appeng.core.definitions.AEBlocks;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import org.joml.Vector3f;

@EventBusSubscriber(modid = Compression.ID, value = Dist.CLIENT)
public final class DriveRendering {
    // Use AE2's registered cell models (including addon cells) over each tier's frame.
    @SubscribeEvent public static void models(ModelEvent.ModifyBakingResult event) {
        var models = event.getModels();
        for (var state : AEBlocks.DRIVE.block().getStateDefinition().getPossibleStates()) {
            var key = BlockModelShaper.stateToModelLocation(state);
            if (!(models.get(key) instanceof DriveBakedModel drive)) continue;
            var cells = new IdentityHashMap<Item, BakedModel>();
            for (var item : StorageCellModels.models().keySet()) cells.put(item, drive.getCellChassisModel(item));
            cells.put(Items.AIR, drive.getCellChassisModel(null));
            var rotation = BlockOrientation.get(state).getTransformation();
            var fallback = drive.getCellChassisModel(Items.STONE);
            for (var tier : Tier.enabled()) {
                var target = BlockModelShaper.stateToModelLocation(tier.drive().withPropertiesOf(state));
                models.computeIfPresent(target, (ignored, base) -> new DriveBakedModel(rotation, base, cells, fallback));
            }
        }
    }

    // Only the first ten storage bays are visible on the original drive chassis.
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(DriveRegistry.ENTITY.get(), context ->
                (drive, partialTicks, pose, buffers, light, overlay) -> {
                    pose.pushPose();
                    pose.translate(.5, .5, .5);
                    pose.mulPose(BlockOrientation.get(drive).getQuaternion());
                    pose.translate(-.5, -.5, -.5);
                    var buffer = buffers.getBuffer(CellLedRenderer.RENDER_LAYER);
                    var offset = new Vector3f();
                    for (int slot = 0; slot < Math.min(DriveEntity.FRONT, drive.getCellCount()); slot++) {
                        DriveBakedModel.getSlotOrigin(slot / 2, slot % 2, offset);
                        pose.pushPose();
                        pose.translate(offset.x(), offset.y(), offset.z());
                        CellLedRenderer.renderLed(drive, slot, buffer, pose, partialTicks);
                        pose.popPose();
                    }
                    pose.popPose();
                });
    }
}
