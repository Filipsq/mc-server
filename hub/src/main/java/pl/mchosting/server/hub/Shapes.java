package pl.mchosting.server.hub;

/** Round and grown things of the hub map: tubes, balls, trees, roofs and mushrooms. */
final class Shapes {

    private Shapes() {}

    static double square(double value) {
        return value * value;
    }

    static void ellipsoid(BlockMap map, Vec middle, double rx, double rh, double rz, String block) {
        for (int x = (int) Math.floor(middle.x() - rx); x <= middle.x() + rx + 1; x++) {
            for (int z = (int) Math.floor(middle.z() - rz); z <= middle.z() + rz + 1; z++) {
                for (int h = (int) Math.floor(middle.h() - rh); h <= middle.h() + rh + 1; h++) {
                    double inside = square((x - middle.x()) / rx)
                            + square((h - middle.h()) / rh)
                            + square((z - middle.z()) / rz);
                    if (inside <= 1) {
                        map.set(x, h, z, block);
                    }
                }
            }
        }
    }

    /** An ellipsoid of a building: {@code ru} to its sides, {@code rd} into it. */
    static void ellipsoid(Frame frame, Vec local, double ru, double rh, double rd, String block) {
        boolean turned = frame.into().dx != 0;
        Vec middle = frame.at(local.x(), local.h(), local.z());
        ellipsoid(frame.map(), middle, turned ? rd : ru, rh, turned ? ru : rd, block);
    }

    /** A bent round beam, {@code thick} at the start and {@code thin} at the end. */
    static void tube(BlockMap map, Vec a, Vec b, Vec c, Vec d, double thick, double thin, String block) {
        int steps = 90;
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            double radius = Math.max(thick + (thin - thick) * t, .55);
            ellipsoid(map, Vec.onCurve(a, b, c, d, t), radius, radius, radius, block);
        }
    }

    /** A ragged ball that fills only empty places; {@code flat} above 1 makes it lower. */
    static void ball(BlockMap map, Vec middle, double radius, double flat, String block) {
        int reach = (int) Math.ceil(radius) + 1;
        for (int x = (int) Math.floor(middle.x()) - reach; x <= middle.x() + reach; x++) {
            for (int z = (int) Math.floor(middle.z()) - reach; z <= middle.z() + reach; z++) {
                for (int h = (int) Math.floor(middle.h()) - reach; h <= middle.h() + reach; h++) {
                    double distance = Math.sqrt(
                            square(x - middle.x()) + square((h - middle.h()) * flat) + square(z - middle.z()));
                    if (distance <= radius + Noise.at(x + h * 31, z - h * 17, 71) * .8 - .45) {
                        map.setIfAir(x, h, z, block);
                    }
                }
            }
        }
    }

    /** A round tree; {@code ground} is the height of the block it grows on. */
    static void tree(BlockMap map, int x, int ground, int z, int height, double crown, String log, String leaves) {
        map.column(x, z, ground + 1, ground + height, Paint.log(log, "y"));
        double[][] balls = {
            {0, .3, 0, 1}, {.6, -.1, .3, .7}, {-.6, 0, -.3, .72}, {.1, -.05, -.7, .65}, {-.3, -.1, .65, .65}
        };
        for (double[] b : balls) {
            Vec middle = new Vec(x + b[0] * crown, ground + height + b[1] * crown, z + b[2] * crown);
            ball(map, middle, b[3] * crown, 1.25, leaves);
        }
    }

    /** A bare, twisted tree with roots. */
    static void deadTree(BlockMap map, Vec foot, double height, double lean, int seed) {
        double angle = Noise.at(seed, 3, 8) * 6.28;
        double dx = Math.cos(angle);
        double dz = Math.sin(angle);
        Vec b = foot.plus(-dx * 2, height * .35, -dz * 2);
        Vec c = foot.plus(dx * lean, height * .6, dz * lean);
        Vec tip = foot.plus(dx * lean, height, dz * lean);
        tube(map, foot, b, c, tip, 1.5, .6, Paint.DEAD_BARK);
        for (int i = 0; i < 6; i++) {
            double way = angle + i * 2.2 + Noise.at(seed, i, 9);
            double length = height * (.42 - i * .035);
            Vec from = Vec.onCurve(foot, b, c, tip, .4 + .1 * i);
            double sx = Math.cos(way) * length;
            double sz = Math.sin(way) * length;
            tube(
                    map,
                    from,
                    from.plus(sx * .5, length * .1, sz * .5),
                    from.plus(sx * .8, length * .3, sz * .8),
                    from.plus(Math.cos(way + .4) * length, length * .75, Math.sin(way + .4) * length),
                    .7,
                    .4,
                    Paint.DEAD_BARK);
        }
        for (int i = 0; i < 5; i++) {
            double way = angle + i * 1.257;
            double rx = Math.cos(way);
            double rz = Math.sin(way);
            tube(
                    map,
                    foot.plus(0, 1, 0),
                    foot.plus(rx, .8, rz),
                    foot.plus(rx * 2, 0, rz * 2),
                    foot.plus(rx * 3, -1, rz * 3),
                    .9,
                    .5,
                    Paint.DEAD_BARK);
        }
    }

    /** What a roof is made of: two kinds of stairs that mix in patches, and the full blocks behind them. */
    record Roof(String stairs, String otherStairs, String full, String otherFull) {
        static final Roof BRICK = new Roof("brick", "granite", "bricks", "granite");
        static final Roof TEAL = new Roof("dark_prismarine", "warped", "dark_prismarine", "warped_planks");
        static final Roof MOSSY = new Roof("spruce", "mossy_cobblestone", "spruce_planks", "mossy_cobblestone");
        static final Roof THATCH = new Roof("bamboo_mosaic", "oak", "bamboo_mosaic", "oak_planks");

        private static boolean other(int x, int h, int z) {
            return Noise.soft(x, h, z, 61, 3) + Noise.at(x + h * 7, z - h * 3, 62) * .3 > .76;
        }

        String stairs(int x, int h, int z, Side facing) {
            return Paint.stairs(other(x, h, z) ? otherStairs : stairs, facing, false);
        }

        String full(int x, int h, int z) {
            return other(x, h, z) ? otherFull : full;
        }
    }

    /** A pointed round roof with a golden knob and {@code top} on it. */
    static void cone(BlockMap map, int cx, int cz, double radius, int from, int height, Roof roof, String top) {
        int reach = (int) Math.ceil(radius) + 1;
        for (int i = 0; i < height; i++) {
            double now = radius * Math.pow(1 - (double) i / height, .92) + (i == 0 ? .5 : 0);
            double next = radius * Math.pow(Math.max(0, 1 - (double) (i + 1) / height), .92);
            int h = from + i;
            for (int x = cx - reach; x <= cx + reach; x++) {
                for (int z = cz - reach; z <= cz + reach; z++) {
                    double r = Math.hypot(x - cx, z - cz);
                    if (r >= Math.max(now, .6)) {
                        continue;
                    }
                    boolean step = r >= next && now > 1.6;
                    map.set(x, h, z, step ? roof.stairs(x, h, z, Side.towards(cx - x, cz - z)) : roof.full(x, h, z));
                }
            }
        }
        map.set(cx, from + height, cz, "gold_block");
        map.set(cx, from + height + 1, cz, top);
    }

    /** A round slab of blocks. */
    static void disc(BlockMap map, int cx, int h, int cz, double radius, String block) {
        int reach = (int) Math.ceil(radius);
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                if (Math.hypot(x, z) < radius) {
                    map.set(cx + x, h, cz + z, block);
                }
            }
        }
    }

    /** A mushroom as big as a tree; {@code ground} is the height of the block it grows on. */
    static void mushroom(BlockMap map, int cx, int ground, int cz, int height, int radius, String cap) {
        map.column(cx, cz, ground + 1, ground + height, "mushroom_stem");
        for (int k = 0; k <= radius; k++) {
            double edge = k == 0 ? radius + .35 : Math.sqrt(Math.max(0, square(radius + .4) - k * k * 1.6));
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    double r = Math.hypot(x, z);
                    if (r <= edge && (k > 0 || r > edge - 1.05)) {
                        map.set(cx + x, ground + height + k, cz + z, cap);
                    }
                }
            }
        }
    }

    /** A small house of one floor with a wide roof, its door at d = 0. */
    static void cabin(Frame l, Roof roof, int chimneySide) {
        int w = 4;
        int depth = 7;
        l.box(-w, -3, 0, w, 0, depth, Paint.COBBLE);
        l.box(-w, 5, 0, w, 5, depth, "spruce_planks");
        for (int u = -w; u <= w; u++) {
            for (int d = 0; d <= depth; d++) {
                boolean side = Math.abs(u) == w;
                boolean end = d == 0 || d == depth;
                if (!side && !end) {
                    continue;
                }
                int along = end ? u + w : d;
                for (int h = 1; h <= 4; h++) {
                    boolean window = along % 4 == 2 && (h == 2 || h == 3) && !(side && end);
                    l.set(u, h, d, window ? Paint.WINDOW : h == 1 && !(side && end) ? Paint.COBBLE : Paint.STONE);
                    if (window) {
                        int inU = side ? -Integer.signum(u) : 0;
                        int inD = side ? 0 : d == 0 ? 1 : -1;
                        l.set(u + inU, h, d + inD, Paint.GLOW);
                    }
                }
                l.set(u, 5, d, Paint.log("stripped_dark_oak_log", end ? l.axisU() : l.axisD()));
            }
        }
        cabinRoof(l, w, depth, roof);
        for (int h = 1; h <= 2; h++) {
            String half = h == 1 ? "lower" : "upper";
            l.set(0, h, 0, "spruce_door[facing=" + l.back().id() + ",half=" + half + ",hinge=left,open=false]");
            l.set(-1, h, 0, Paint.log("stripped_dark_oak_log", "y"));
            l.set(1, h, 0, Paint.log("stripped_dark_oak_log", "y"));
        }
        l.box(-1, 3, 0, 1, 3, 0, Paint.log("stripped_dark_oak_log", l.axisU()));
        l.set(-2, 1, -1, Paint.barrel("up"));
        l.set(3, 1, -1, "flowering_azalea");
        l.set(-3, 1, -1, "potted_fern");
        int cu = chimneySide * (w - 1);
        for (int h = 6; h <= 13; h++) {
            l.set(cu, h, depth - 2, h == 13 ? "stone_brick_wall" : Paint.STONE);
        }
        l.set(cu, 14, depth - 2, "campfire[facing=north,lit=true,signal_fire=false]");
    }

    /** The gable roof of a cabin: its ridge runs along the front, the eaves are at h = 6. */
    private static void cabinRoof(Frame l, int w, int depth, Roof roof) {
        for (int d = -1; d <= depth + 1; d++) {
            int rise = Math.min(d + 1, depth + 1 - d);
            int h = 6 + rise;
            boolean front = d + 1 <= depth + 1 - d;
            Side up = front ? l.back() : l.front();
            for (int u = -w - 1; u <= w + 1; u++) {
                int x = l.x(u, d);
                int z = l.z(u, d);
                boolean rim = Math.abs(u) == w + 1;
                if (rise > 0) {
                    l.set(u, h - 1, d, rim ? "dark_oak_planks" : roof.full(x, h - 1, z));
                }
                l.set(u, h, d, rim ? Paint.stairs("dark_oak", up, false) : roof.stairs(x, l.h0() + h, z, up));
                if (Math.abs(u) == w && d >= 0 && d <= depth) {
                    for (int y = 6; y < h - 1; y++) {
                        l.set(u, y, d, Paint.PLASTER);
                    }
                }
            }
        }
    }

    /** A flag that flies to {@code way} on a pole. */
    static void flag(BlockMap map, int x, int h, int z, int pole, String colour, Side way) {
        map.column(x, z, h, h + pole, "spruce_fence");
        int[] cloth = {3, 3, 2, 1};
        for (int i = 0; i < cloth.length; i++) {
            for (int k = 0; k < cloth[i]; k++) {
                int droop = i == 3 ? 1 : 0;
                map.set(x + way.dx * (i + 1), h + pole - k - droop, z + way.dz * (i + 1), colour + "_wool");
            }
        }
        map.set(x, h + pole + 1, z, "gold_block");
    }
}
