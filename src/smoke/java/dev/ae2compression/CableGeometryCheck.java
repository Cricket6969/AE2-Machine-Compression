package dev.ae2compression;

import java.util.Locale;

import appeng.blockentity.networking.CableBusBlockEntity;
import appeng.client.render.cablebus.CableBusRenderState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.client.model.IQuadTransformer;

/** Sample the real baked Fluix jacket in the vertical runs of the disposable cable gallery. */
final class CableGeometryCheck {
    static void verify(Minecraft client, BlockPos pos, Tier tier) {
        measure(client, pos, tier, false);
    }

    static void verifyFacade(Minecraft client, BlockPos pos) {
        measure(client, pos, Tier.UNOBTAINIUM, true);
    }

    private static void measure(Minecraft client, BlockPos pos, Tier tier, boolean facade) {
        if (!(client.level.getBlockEntity(pos) instanceof CableBusBlockEntity bus))
            throw new AssertionError("Missing cable bus " + tier + " at " + pos);
        var data = bus.getModelData();
        if (!(data.get(CableBusRenderState.PROPERTY) instanceof TieredCableRenderState state)
                || state.getFacades().containsKey(Direction.NORTH) != facade)
            throw new AssertionError("Missing tier or wrong facade state at " + pos);
        var block = bus.getBlockState();
        var model = client.getBlockRenderer().getBlockModel(block);
        // BE data contains facade clearance, but excludes separately baked mimic-block quads.
        var quads = model.getQuads(block, null, RandomSource.create(1234), data, RenderType.cutout());
        String jacket = tier.name().toLowerCase(Locale.ROOT) + "/part/cable/dense_smart/transparent";
        int surfaces = 0;
        float inset = (16 - CableSettings.width(tier)) / 2;
        for (var quad : quads) {
            var id = quad.getSprite().contents().name();
            if (id.getPath().equals("missingno")) throw new AssertionError("Missing smart cable layer at " + pos);
            if (!id.getNamespace().equals(Compression.ID) || !id.getPath().equals(jacket)) continue;
            surfaces++;
            int[] vertices = quad.getVertices();
            for (int i = IQuadTransformer.POSITION; i < vertices.length; i += IQuadTransformer.STRIDE) {
                float x = 16 * Float.intBitsToFloat(vertices[i]);
                float z = 16 * Float.intBitsToFloat(vertices[i + 2]);
                float north = facade ? 1.05f : inset;
                if (Math.abs(x - (x < 8 ? inset : 16 - inset)) > .001f ||
                        Math.abs(z - (z < 8 ? north : 16 - inset)) > .001f)
                    throw new AssertionError("Wrong cable profile " + tier + " at " + pos + " x=" + x + " z=" + z);
            }
        }
        if (surfaces != 4)
            throw new AssertionError("Expected 4 straight jacket faces for " + jacket + " at " + pos
                    + ", got " + surfaces + ", sides=" + state.getConnectionTypes());
    }
}
