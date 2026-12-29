package dev.ae2compression;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

@EventBusSubscriber(modid = Compression.ID, value = Dist.CLIENT)
public final class InscriberRenderer implements BlockEntityRenderer<CombinedInscriberEntity> {
    private static final ModelResourceLocation PLATEN = ModelResourceLocation.standalone(
            ResourceLocation.fromNamespaceAndPath(Compression.ID, "block/moving_platen"));

    @SubscribeEvent
    public static void registerModel(ModelEvent.RegisterAdditional event) {
        event.register(PLATEN);
    }

    @SubscribeEvent
    public static void registerRenderer(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(Compression.ENTITY.get(), InscriberRenderer::new);
    }

    private final ModelBlockRenderer models;
    private final ItemRenderer items;

    private InscriberRenderer(BlockEntityRendererProvider.Context context) {
        models = context.getBlockRenderDispatcher().getModelRenderer();
        items = context.getItemRenderer();
    }

    @Override
    public void render(CombinedInscriberEntity machine, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        var orientation = appeng.api.orientation.BlockOrientation.get(machine.getBlockState());
        int step = machine.pressStep();
        // One downstroke and return per batch. The steel bed is at y=4, the idle platen at y=10.
        double phase = step == 0 ? 0 : (step - 1 + partialTick * machine.pressStride()) / 16.0;
        float travel = (float) (0.5 - 0.5 * Math.cos(phase * 2 * Math.PI)) * 5.65f;
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(orientation.getQuaternion());
        pose.translate(-0.5, 0, -0.5);

        pose.pushPose();
        pose.translate(0, -travel / 16, 0);
        var model = Minecraft.getInstance().getModelManager().getModel(PLATEN);
        var sheet = Sheets.solidBlockSheet();
        models.renderModel(pose.last(), buffers.getBuffer(sheet), null, model, 1, 1, 1, light, overlay,
                ModelData.EMPTY, RenderType.solid());
        pose.popPose();

        // The server owns the swap. Show the middle input going in and the actual output coming out.
        var workpiece = machine.stack(step >= 9 || machine.stack(1).isEmpty() ? 3 : 1);
        if (!workpiece.isEmpty()) {
            float height = 6f - travel;
            pose.translate(0.5, (4f + height / 2) / 16, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.scale(5.5f / 16, height / 16, 5.5f / 16);
            items.renderStatic(workpiece, ItemDisplayContext.NONE, light, overlay, pose, buffers, machine.getLevel(), 0);
        }
        pose.popPose();
    }
}
