package pl.mchosting.server.legendy;

import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.util.BoundingBox;

/** The ground under a companion that walks: it goes up steps and slabs by itself and does not hang in the air. */
final class CompanionGround {
    /** The highest step it takes, and how deep the ground below may be. */
    private static final double STEP = 1.2, DROP = 4;

    /** How far apart it looks at the ground on its way. */
    private static final double PART = .5;

    /**
     * The height of the ground at (x, z) for one that stands at {@code y}: NaN in a wall, {@code y} itself where there
     * is no ground close below.
     */
    static double at(World world, double x, double y, double z) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        for (int by = (int) Math.floor(y + STEP); by >= Math.floor(y - DROP); by--) {
            double top = top(world.getBlockAt(bx, by, bz), x - bx, z - bz);
            if (Double.isNaN(top)) continue;
            return top > y + STEP ? Double.NaN : top;
        }
        return y;
    }

    /**
     * The height of the ground at (x, z) for one that walks there from (fromX, fromZ) at {@code y}, step by step: who
     * runs takes more than one stair in a frame. NaN when there is a wall on the way.
     */
    static double along(World world, double fromX, double fromZ, double y, double x, double z) {
        int parts = Math.clamp((int) Math.ceil(Math.hypot(x - fromX, z - fromZ) / PART), 1, 12);
        for (int i = 1; i <= parts; i++) {
            y = at(world, fromX + (x - fromX) * i / parts, y, fromZ + (z - fromZ) * i / parts);
            if (Double.isNaN(y)) return y;
        }
        return y;
    }

    /** The top of what one stands on in a block at a spot of it, or NaN when there is nothing. */
    private static double top(Block block, double x, double z) {
        if (block.isPassable()) return Double.NaN;
        double top = Double.NaN;
        for (BoundingBox box : block.getCollisionShape().getBoundingBoxes())
            if (x >= box.getMinX() && x <= box.getMaxX() && z >= box.getMinZ() && z <= box.getMaxZ())
                top = Double.isNaN(top) ? box.getMaxY() : Math.max(top, box.getMaxY());
        return block.getY() + top;
    }

    private CompanionGround() {}
}
