package pl.mchosting.server.hub;

/**
 * The great tree behind the entrances: a trunk one can walk around, boughs that carry the crown, and
 * three round houses. The way up is {@link Climb}.
 */
final class WorldTree {

    static final int X = 0;
    static final int Z = 40;

    /** Where a house stands: the middle of its floor. */
    record House(int x, int h, int z, Shapes.Roof roof) {}

    static final House LOW_HOUSE = new House(-11, 17, 33, Shapes.Roof.TEAL);
    static final House MIDDLE_HOUSE = new House(11, 23, 34, Shapes.Roof.BRICK);
    static final House HIGH_HOUSE = new House(1, 30, 31, Shapes.Roof.THATCH);

    /** Ends of the boughs: how far from the trunk to the east, height, how far to the south, size of the leaves. */
    private static final double[][] BOUGHS = {
        {25, 47, -6, 11},
        {-25, 45, -5, 11},
        {14, 54, -14, 10},
        {-14, 56, -13, 10},
        {22, 50, 10, 10},
        {-22, 52, 10, 10},
        {0, 60, 2, 13},
        {2, 53, 16, 10},
        {0, 49, -17, 8},
        {33, 40, 1, 7},
        {-33, 39, 2, 7}
    };

    private WorldTree() {}

    static void build(BlockMap map) {
        trunk(map);
        crown(map);
        curtains(map);
        for (House house : new House[] {LOW_HOUSE, MIDDLE_HOUSE, HIGH_HOUSE}) {
            house(map, house);
        }
        door(map);
    }

    private static void trunk(BlockMap map) {
        Shapes.tube(
                map,
                new Vec(X, 0, Z),
                new Vec(X + 2, 15, Z),
                new Vec(X - 3, 30, Z),
                new Vec(X, 46, Z),
                8.4,
                4.6,
                Paint.BARK);
        for (int k = 0; k < 9; k++) {
            double angle = Math.PI * 2 * k / 9 + .35;
            boolean behindGates = Math.sin(angle) < -.75;
            double length = behindGates ? 9 : 16 + (k * 7 % 5) * 1.6;
            double dx = Math.cos(angle);
            double dz = Math.sin(angle) * .8;
            Shapes.tube(
                    map,
                    new Vec(X + dx * 5, 10, Z + dz * 5),
                    new Vec(X + dx * 10, 9, Z + dz * 10),
                    new Vec(X + dx * length * .8, 8, Z + dz * length * .8),
                    new Vec(X + dx * length, -1, Z + dz * length),
                    3.2,
                    1.4,
                    Paint.BARK);
        }
    }

    private static void crown(BlockMap map) {
        for (double[] b : BOUGHS) {
            Vec from = new Vec(X, 30 + (b[1] - 39) * .5, Z);
            Shapes.tube(
                    map,
                    from,
                    new Vec(X + b[0] * .35, from.h() + 4, Z + b[2] * .35),
                    new Vec(X + b[0] * .7, b[1] - 3, Z + b[2] * .7),
                    new Vec(X + b[0], b[1], Z + b[2]),
                    2.8,
                    1,
                    Paint.BARK);
        }
        for (double[] b : BOUGHS) {
            Shapes.ball(map, new Vec(X + b[0], b[1] + 3, Z + b[2]), b[3], 1.5, Paint.ELF_LEAVES);
            Vec beside = new Vec(X + b[0] * .8 + 4, b[1] + 7, Z + b[2] - 3);
            Shapes.ball(map, beside, b[3] * .7, 1.4, Paint.ELF_LEAVES);
        }
    }

    /** Lanterns on chains and curtains of leaves under the crown. */
    private static void curtains(BlockMap map) {
        for (int i = 0; i < 70; i++) {
            double angle = Noise.at(i, 1, 81) * 6.283;
            double r = 9 + Noise.at(i, 2, 82) * 24;
            int x = (int) (X + Math.cos(angle) * r);
            int z = (int) (Z + Math.sin(angle) * r * .7);
            int h = 60;
            while (h > 20 && map.isAir(x, h, z)) {
                h--;
            }
            while (h > 20 && !map.isAir(x, h, z)) {
                h--;
            }
            if (h <= 24) {
                continue;
            }
            int length = 2 + (int) (Noise.at(i, 3, 83) * 6);
            boolean lamp = i % 3 != 0;
            map.column(x, z, h - length + 1, h, lamp ? Paint.CHAIN : Paint.ELF_LEAVES);
            if (lamp) {
                map.set(x, h - length, z, Paint.HANGING_LANTERN);
            }
        }
    }

    private static void house(BlockMap map, House house) {
        int cx = house.x();
        int cz = house.z();
        Shapes.disc(map, cx, house.h(), cz, 3.6, "spruce_planks");
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                double r = Math.hypot(x, z);
                if (r >= 3.4) {
                    continue;
                }
                for (int k = 1; k <= 5; k++) {
                    String block;
                    if (r < 2.4) {
                        block = k == 3 ? Paint.GLOW : "spruce_planks";
                    } else if (k == 5) {
                        block = "stripped_dark_oak_wood";
                    } else if ((k == 2 || k == 3) && (x == 0 || z == 0)) {
                        block = Paint.WINDOW;
                    } else {
                        boolean post = Math.abs(x) == Math.abs(z);
                        block = post ? Paint.log("stripped_dark_oak_log", "y") : Paint.PLASTER;
                    }
                    map.set(cx + x, house.h() + k, cz + z, block);
                }
            }
        }
        Shapes.cone(map, cx, cz, 4.8, house.h() + 6, 7, house.roof(), Paint.LANTERN);
        for (int k = 1; k <= 3; k++) {
            Shapes.disc(map, cx, house.h() - k, cz, 3.4 - k, "spruce_wood");
        }
        map.set(cx + 3, house.h() - 1, cz, Paint.HANGING_LANTERN);
        map.set(cx - 3, house.h() - 1, cz, Paint.HANGING_LANTERN);
    }

    /** A lit hollow between the roots, open to the north. */
    private static void door(BlockMap map) {
        Frame l = new Frame(map, X, 9, Z - 8, Side.SOUTH);
        for (int u = -2; u <= 2; u++) {
            for (int h = 1; h <= 5; h++) {
                if (GateParts.arch(u, h, 2, 3)) {
                    l.box(u, h, -3, u, h, 1, BlockMap.AIR);
                    l.set(u, h, 2, Paint.GLOW);
                }
            }
        }
    }
}
