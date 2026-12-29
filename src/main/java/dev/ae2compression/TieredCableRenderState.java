package dev.ae2compression;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;

import appeng.api.implementations.parts.ICablePart;
import appeng.blockentity.networking.CableBusBlockEntity;
import appeng.client.render.cablebus.CableBusRenderState;
import appeng.client.render.cablebus.CubeBuilder;
import appeng.parts.CableBusContainer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.IQuadTransformer;

/** Immutable geometry inputs supplement AE2's render cache key. The cache is rebuilt on resource reload. */
public final class TieredCableRenderState extends CableBusRenderState {
    private static final ResourceLocation COLLAR = ResourceLocation.withDefaultNamespace("block/iron_block");
    private static final Direction[] NEGATIVE = {Direction.WEST, Direction.DOWN, Direction.NORTH};
    private static final Direction[] POSITIVE = {Direction.EAST, Direction.UP, Direction.SOUTH};
    private final Tier tier;
    private final EnumMap<Direction, Float> reducers = new EnumMap<>(Direction.class);

    public TieredCableRenderState(CableBusContainer bus, TieredCable cable) {
        this.tier = cable.tier();
        var be = bus.getBlockEntity();
        var level = be.getLevel();
        if (level == null) return;
        // Capture adjacent diameters with the rest of the model data, never during quad generation.
        for (Direction side : Direction.values()) {
            if (!((ICablePart) cable).isConnected(side)) continue;
            var adjacent = be.getBlockPos().relative(side);
            if (!level.hasChunkAt(adjacent) || !(level.getBlockEntity(adjacent) instanceof CableBusBlockEntity host)
                    || !(host.getPart(null) instanceof ICablePart other) || !other.getCableConnectionType().isDense()) continue;
            float size = other instanceof TieredCable peer ? CableSettings.width(peer.tier()) : 10;
            if (size < CableSettings.width(tier)) reducers.put(side, size);
        }
    }

    @Override public int hashCode() {
        int key = 31 * super.hashCode() + tier.hashCode();
        return 31 * (31 * key + reducers.hashCode()) + getFacades().keySet().hashCode();
    }

    @Override public boolean equals(Object other) {
        return other instanceof TieredCableRenderState state && tier == state.tier && super.equals(state)
                && reducers.equals(state.reducers) && getFacades().keySet().equals(state.getFacades().keySet());
    }

    private float radius(float requested, Direction side) {
        // A thin AE2 facade occupies 0.968 model pixels. Match the inset used for collision and selection.
        return getFacades().containsKey(side) ? Math.min(requested, 8 - 1.05f) : requested;
    }

    public void finish(List<BakedQuad> quads) {
        if (quads.isEmpty()) return;
        float half = CableSettings.width(tier) / 2;
        var atlas = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS);
        var connections = getConnectionTypes();
        boolean straight = connections.size() == 2 && connections.entrySet().stream().allMatch(entry ->
                entry.getValue() == getCableType() && connections.containsKey(entry.getKey().getOpposite()))
                && getAttachments().values().stream().noneMatch(part -> part.requireCableConnection());
        float arm = straight ? half : half - 1;
        float shoulder = straight ? 1.5f : Math.min(1, (8 - half) * .75f);
        // Keep the installed pack's face UVs, per-side channel overlays, emissivity and rotations.
        // AE2 supplies fresh quads on a cache miss, so the resulting mesh is reused for identical runs.
        var it = quads.listIterator();
        while (it.hasNext()) {
            var quad = it.next();
            if (straight && connections.containsKey(quad.getDirection())) {
                it.remove(); // Replace AE2's overlapping end caps below.
                continue;
            }
            var sprite = quad.getSprite();
            var id = sprite.contents().name();
            var variant = TieredCableSprites.variant(tier, id);
            var target = variant.equals(id) ? sprite : atlas.apply(variant);
            int[] vertices = quad.getVertices();
            for (int i = 0; i < vertices.length; i += IQuadTransformer.STRIDE) {
                for (int axis = 0; axis < 3; axis++) {
                    int slot = i + IQuadTransformer.POSITION + axis;
                    float p = Float.intBitsToFloat(vertices[slot]) * 16;
                    var side = p < 8 ? NEGATIVE[axis] : POSITIVE[axis];
                    float distance = Math.abs(p - 8);
                    // Dense cores and straight jackets span 3..13, with narrower 4..12 arms at junctions.
                    // Ordinary 8-channel spurs keep their original profile.
                    if (distance == 5) distance = radius(half, side);
                    else if (distance == 4) distance = radius(arm, side);
                    else if (distance >= 8) distance = 8 - (reducers.containsKey(side) ? shoulder : 0);
                    vertices[slot] = Float.floatToRawIntBits((8 + Math.copySign(distance, p - 8)) / 16);
                }
                if (target != sprite) remap(vertices, i + IQuadTransformer.UV0, sprite, target);
            }
            if (target != sprite)
                it.set(new BakedQuad(vertices, quad.getTintIndex(), quad.getDirection(), target,
                        quad.isShade(), quad.hasAmbientOcclusion()));
        }
        var metal = new CubeBuilder(quads);
        metal.setTexture(atlas.apply(COLLAR));
        metal.setColorRGB(InscriberSprites.color(tier));
        for (var entry : connections.entrySet()) {
            if (!entry.getValue().isDense()) continue;
            var side = entry.getKey();
            var peer = reducers.get(side);
            if (peer != null) {
                // A short stepped ferrule on the larger cable meets the smaller jacket at the block edge.
                sleeve(metal, side, arm, shoulder, shoulder / 2, true);
                sleeve(metal, side, Math.min(arm, peer / 2), shoulder / 2, 0, true);
            } else {
                // A straight run can meet a narrower junction arm. Seal the exposed annulus.
                sleeve(metal, side, arm, .01f, .01f, false);
            }
        }
    }

    private static void remap(int[] vertices, int uv, TextureAtlasSprite from, TextureAtlasSprite to) {
        float u = from.getUOffset(Float.intBitsToFloat(vertices[uv]));
        float v = from.getVOffset(Float.intBitsToFloat(vertices[uv + 1]));
        vertices[uv] = Float.floatToRawIntBits(to.getU(u));
        vertices[uv + 1] = Float.floatToRawIntBits(to.getV(v));
    }

    private void sleeve(CubeBuilder builder, Direction side, float radius, float inner, float outer, boolean wall) {
        float[] low = new float[3], high = new float[3];
        for (int i = 0; i < 3; i++) {
            low[i] = 8 - radius(radius, NEGATIVE[i]);
            high[i] = 8 + radius(radius, POSITIVE[i]);
        }
        int axis = side.getAxis().ordinal();
        boolean positive = side.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        low[axis] = positive ? 16 - inner : outer;
        high[axis] = positive ? 16 - outer : inner;
        builder.setDrawFaces(wall ? EnumSet.complementOf(EnumSet.of(side.getOpposite())) : EnumSet.of(side));
        builder.addCube(low[0], low[1], low[2], high[0], high[1], high[2]);
    }
}
