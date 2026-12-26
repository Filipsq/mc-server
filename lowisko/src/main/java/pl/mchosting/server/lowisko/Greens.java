package pl.mchosting.server.lowisko;

/** Trees and beds of flowers for the streets and the market of a settlement. */
final class Greens {

    private static final int DECK = Harbour.DECK;

    private Greens() {}

    /** A cherry tree in full bloom on the deck, about twice as high as its trunk without leaves. */
    static void cherry(Side side, int x, int z, int trunk) {
        side.set(x, DECK, z, "grass_block");
        cherry(side, x, z, trunk, 0);
    }

    /** The same on ground that is {@code up} blocks higher than the deck. */
    static void cherry(Side side, int x, int z, int trunk, int up) {
        String wood = "cherry_log[axis=y]";
        int foot = DECK + up;
        side.box(x, foot + 1, z, x, foot + trunk + 1, z, wood);
        int seed = side.x(x, z) * 31 + side.z(x, z);
        // Two boughs that lean out, each with its own cloud of flowers.
        crown(side, x, foot + trunk + 2, z, 3.1, 2.3, seed);
        crown(side, x + 2, foot + trunk + 1, z + 1, 2.2, 1.7, seed + 1);
        crown(side, x - 2, foot + trunk + 1, z - 1, 2.2, 1.7, seed + 2);
    }

    private static void crown(Side side, int x, int y, int z, double wide, double tall, int seed) {
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = -3; dy <= 3; dy++) {
                for (int dz = -4; dz <= 4; dz++) {
                    double away = Math.hypot(Math.hypot(dx, dz) / wide, dy / tall);
                    if (away + Harbour.chance(dx * 7 + dy, dz * 5 + seed, 1281) * 0.35 <= 1.08) {
                        soft(side, x + dx, y + dy, z + dz, "cherry_leaves[persistent=true]");
                    }
                }
            }
        }
    }

    private static void soft(Side side, int x, int y, int z, String block) {
        side.site().soft(side.x(x, z), y, side.z(x, z), block);
    }

    /** A square bed with a low rim and flowers. */
    static void bed(Side side, int x, int z, int half) {
        for (int dx = -half; dx <= half; dx++) {
            for (int dz = -half; dz <= half; dz++) {
                boolean rim = Math.max(Math.abs(dx), Math.abs(dz)) == half;
                side.set(x + dx, DECK, z + dz, rim ? "cut_sandstone" : "grass_block");
                if (rim) {
                    side.set(x + dx, DECK + 1, z + dz, Plan.slab("smooth_sandstone", false));
                    continue;
                }
                double kind = Harbour.chance(side.x(x + dx, z + dz), side.z(x + dx, z + dz), 1283);
                if (kind < 0.8) {
                    side.set(
                            x + dx,
                            DECK + 1,
                            z + dz,
                            kind < 0.2
                                    ? "flowering_azalea_leaves[persistent=true]"
                                    : kind < 0.35
                                            ? "azalea_leaves[persistent=true]"
                                            : kind < 0.5 ? "allium" : kind < 0.65 ? "oxeye_daisy" : "cornflower");
                }
            }
        }
    }

    /** A palm that grows out of a bed. */
    static void palm(Side side, int x, int z, int tall, double leanX, double leanZ) {
        bed(side, x, z, 2);
        int atX = side.x(x, z);
        int atZ = side.z(x, z);
        double lookX = side.x(1, 0);
        double lookZ = side.z(1, 0);
        double outX = side.x(0, 1);
        double outZ = side.z(0, 1);
        side.site().palm(atX, atZ, tall, leanX * lookX + leanZ * outX, leanX * lookZ + leanZ * outZ);
    }
}
