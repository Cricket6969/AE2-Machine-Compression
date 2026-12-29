package dev.ae2compression;

import appeng.api.networking.GridFlags;
import appeng.api.networking.IGridNode;
import appeng.blockentity.networking.ControllerBlockEntity;
import appeng.me.GridNode;
import appeng.parts.networking.CablePart;
import appeng.parts.p2p.MEP2PTunnelPart;

/** Only the dense-channel base value is replaced. AE2 still scales it with the grid's
 * channel mode, checks compressed channels, allocates routes and reports utilization. */
public final class ChannelLimits {
    private ChannelLimits() {}

    private static int customBase(Object owner) {
        if (owner instanceof TieredCable cable) return CableSettings.capacity(cable.tier());
        if (owner instanceof ControllerBlockEntity be && be.getBlockState().getBlock() instanceof TieredControllerBlock block)
            return NetworkRegistry.capacity(block.tier);
        return 0;
    }

    private static int endpoint(IGridNode node) {
        var owner = node.getOwner();
        // The outward node of an ME P2P tunnel faces one cable or machine. Match that
        // physical link. Never follow the tunnel's virtual connections to other outputs.
        // Leave the internal node that consumes a channel on the carrier grid alone.
        if (owner instanceof MEP2PTunnelPart tunnel && node == tunnel.getExternalFacingNode()) {
            for (var edge : node.getConnections()) {
                var other = edge.getOtherSide(node).getOwner();
                if (other instanceof MEP2PTunnelPart) continue;
                int capacity = customBase(other);
                if (capacity > 0) return capacity;
            }
            return 0;
        }
        return customBase(owner);
    }

    public static int denseNode(IGridNode node, int original) {
        int base = endpoint(node);
        return base == 0 ? original : base;
    }

    public static int connection(IGridNode a, IGridNode b, int original) {
        int first = endpoint(a);
        int second = endpoint(b);
        if (first == 0 && second == 0) return original;
        return Math.min(first == 0 ? standardLimit(a, original) : first,
                second == 0 ? standardLimit(b, original) : second);
    }

    private static int standardLimit(IGridNode node, int original) {
        return node.getOwner() instanceof CablePart && !node.hasFlag(GridFlags.DENSE_CAPACITY) ? 8 : original;
    }

    public static int allocationLimit(GridNode node, int capacity) {
        // Controllers have CANNOT_CARRY and are deliberately skipped by AE2's ancestor walk.
        // Each first node has its own channel counter, so cap that counter per controller face.
        // Keep the cable's advertised capacity unchanged for smart lights and inspection tools.
        if (capacity == Integer.MAX_VALUE || node.hasNoConnections()) return capacity;
        var edge = node.getControllerRoute();
        if (edge != null && edge.getControllerRoute() instanceof GridNode parent
                && parent.getOwner() instanceof ControllerBlockEntity controller
                && (controller.getBlockState().getBlock() instanceof TieredControllerBlock
                        || node.getOwner() instanceof TieredCable))
            return Math.min(capacity, edge.getMaxChannels());
        return capacity;
    }
}
