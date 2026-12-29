package dev.ae2compression;

import appeng.api.parts.IFacadeContainer;
import appeng.api.parts.IPartCollisionHelper;
import appeng.parts.networking.DenseCablePart;
import net.minecraft.core.Direction;

/**
 * AE2 chooses which faces connect and which arms need a normal-width connector.
 * Scale only the dense cross sections, leaving room for each installed facade.
 */
final class CableBoxes implements IPartCollisionHelper {
    private final DenseCablePart part;
    private final IPartCollisionHelper target;
    private final IFacadeContainer facades;
    private final double inset;
    private double armInset = -1;

    CableBoxes(DenseCablePart part, IPartCollisionHelper target, Tier tier) {
        this.part = part;
        this.target = target;
        this.inset = (16 - CableSettings.width(tier)) / 2;
        this.facades = part.getHost() == null ? null : part.getHost().getFacadeContainer();
    }

    // Request the native selection geometry (dense cross section 3..13) for both picking and collision.
    @Override public boolean isBBCollision() { return false; }
    @Override public Direction getWorldX() { return target.getWorldX(); }
    @Override public Direction getWorldY() { return target.getWorldY(); }
    @Override public Direction getWorldZ() { return target.getWorldZ(); }

    private double armInset() {
        // DenseCablePart updates its connection cache just before emitting boxes.
        if (armInset < 0) {
            boolean x = part.isConnected(Direction.WEST) || part.isConnected(Direction.EAST);
            boolean y = part.isConnected(Direction.DOWN) || part.isConnected(Direction.UP);
            boolean z = part.isConnected(Direction.NORTH) || part.isConnected(Direction.SOUTH);
            armInset = ((x && y) || (x && z) || (y && z)) ? inset + 1 : inset;
        }
        return armInset;
    }

    private double clearance(double distance, Direction side) {
        if (distance < 1.05 && facades != null && facades.getFacade(side) != null) return 1.05;
        return distance;
    }

    @Override public void addBox(double x0, double y0, double z0, double x1, double y1, double z1) {
        // AE2's narrower 5..11 branches must meet ordinary cables without expanding.
        if (x0 == 5 || y0 == 5 || z0 == 5) {
            target.addBox(x0, y0, z0, x1, y1, z1);
            return;
        }
        boolean armX = x0 == 0 || x1 == 16;
        boolean armY = y0 == 0 || y1 == 16;
        boolean armZ = z0 == 0 || z1 == 16;
        double w = (armX || armY || armZ) ? armInset() : inset;
        target.addBox(
                armX ? x0 : clearance(w, Direction.WEST),
                armY ? y0 : clearance(w, Direction.DOWN),
                armZ ? z0 : clearance(w, Direction.NORTH),
                armX ? x1 : 16 - clearance(w, Direction.EAST),
                armY ? y1 : 16 - clearance(w, Direction.UP),
                armZ ? z1 : 16 - clearance(w, Direction.SOUTH));
    }
}
