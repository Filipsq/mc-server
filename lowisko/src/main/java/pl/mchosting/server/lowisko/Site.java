package pl.mchosting.server.lowisko;

/**
 * The place where something is built: strokes for the {@link Plan} counted from the middle of an island, and the rough
 * shapes that several islands share (palms, lumps, beams, plank walks, faces of cliffs). Heights are those of the world.
 */
record Site(Plan plan, int x, int z) {

    private static final int SEA = Harbour.SEA;
    private static final int DECK = Harbour.DECK;

    /** What a rough shape is made of, place by place in the world; null leaves a place as it is. */
    @FunctionalInterface
    interface Paint {
        String at(int x, int y, int z);
    }

    static Paint of(String block) {
        return (x, y, z) -> block;
    }

    void set(int dx, int y, int dz, String block) {
        plan.set(x + dx, y, z + dz, block);
    }

    void soft(int dx, int y, int dz, String block) {
        plan.soft(x + dx, y, z + dz, block);
    }

    void box(int x1, int y1, int z1, int x2, int y2, int z2, String block) {
        plan.box(x + x1, y1, z + z1, x + x2, y2, z + z2, block);
    }

    void pile(int dx, int dz, int top, String block) {
        plan.pile(x + dx, z + dz, top, block);
    }

    void round(int dx, int y, int dz, double inner, double outer, String block) {
        plan.round(x + dx, y, z + dz, inner, outer, block);
    }

    int floor(int dx, int dz) {
        return Sea.floor(x + dx, z + dz);
    }

    /** What is drawn at a place or stands there by nature. */
    String at(int dx, int y, int dz) {
        return plan.at(x + dx, y, z + dz);
    }

    /** The same place seen from another middle. */
    Site moved(int dx, int dz) {
        return new Site(plan, x + dx, z + dz);
    }

    /** A solid round lump, its middle and half sizes in blocks. */
    void lump(double cx, double cy, double cz, double rx, double ry, double rz, Paint paint) {
        shell(cx, cy, cz, rx, ry, rz, 0, paint);
    }

    /** Like {@link #lump}, but hollow: only what is farther out than {@code inner}, from 0 to 1, is drawn. */
    void shell(double cx, double cy, double cz, double rx, double ry, double rz, double inner, Paint paint) {
        for (int dx = (int) Math.floor(cx - rx); dx <= Math.ceil(cx + rx); dx++) {
            for (int y = (int) Math.floor(cy - ry); y <= Math.ceil(cy + ry); y++) {
                for (int dz = (int) Math.floor(cz - rz); dz <= Math.ceil(cz + rz); dz++) {
                    double away = Math.hypot(Math.hypot((dx - cx) / rx, (y - cy) / ry), (dz - cz) / rz);
                    if (away <= 1 && away >= inner) {
                        paint(dx, y, dz, paint);
                    }
                }
            }
        }
    }

    void paint(int dx, int y, int dz, Paint paint) {
        String block = paint.at(x + dx, y, z + dz);
        if (block != null) {
            set(dx, y, dz, block);
        }
    }

    /** A straight beam from one place to another, {@code thick} blocks from its middle to its side. */
    void beam(double x1, double y1, double z1, double x2, double y2, double z2, double thick, Paint paint) {
        double length = Math.hypot(Math.hypot(x2 - x1, y2 - y1), z2 - z1);
        int steps = Math.max(1, (int) Math.ceil(length * 2));
        for (int step = 0; step <= steps; step++) {
            double part = step / (double) steps;
            double cx = x1 + (x2 - x1) * part;
            double cy = y1 + (y2 - y1) * part;
            double cz = z1 + (z2 - z1) * part;
            if (thick < 0.7) {
                paint((int) Math.round(cx), (int) Math.round(cy), (int) Math.round(cz), paint);
            } else {
                lump(cx, cy, cz, thick, thick, thick, paint);
            }
        }
    }

    /** A leaning palm; {@code leanX} and {@code leanZ} say how many blocks its crown stands beside its foot. */
    void palm(int dx, int dz, int tall, double leanX, double leanZ) {
        int ground = floor(dx, dz);
        String wood = "jungle_log[axis=y]";
        String leaf = "jungle_leaves[persistent=true]";
        int atX = dx;
        int atZ = dz;
        for (int h = 0; h <= tall; h++) {
            double bend = Math.pow(h / (double) tall, 1.7);
            int nextX = dx + (int) Math.round(leanX * bend);
            int nextZ = dz + (int) Math.round(leanZ * bend);
            if (nextX != atX || nextZ != atZ) {
                set(nextX, ground + h - 1, nextZ, wood);
            }
            atX = nextX;
            atZ = nextZ;
            set(atX, ground + h, atZ, wood);
        }
        int top = ground + tall + 1;
        set(atX, top, atZ, leaf);
        double turn = Harbour.chance(x + dx, z + dz, 91);
        for (int frond = 0; frond < 8; frond++) {
            double angle = (frond + turn) * Math.PI / 4;
            double reach = 4.6 + Harbour.chance(x + dx + frond, z + dz, 92) * 1.6;
            for (double out = 0.8; out <= reach; out += 0.5) {
                double part = out / reach;
                double rise = 1.5 * part - 4.2 * part * part * part;
                int leafX = atX + (int) Math.round(Math.cos(angle) * out);
                int leafZ = atZ + (int) Math.round(Math.sin(angle) * out);
                soft(leafX, top + (int) Math.round(rise), leafZ, leaf);
                if (part < 0.45 && frond % 2 == 0) {
                    soft(leafX, top + 1, leafZ, leaf);
                }
            }
        }
        set(atX + 1, top - 1, atZ, "stripped_jungle_log[axis=y]");
        set(atX, top - 1, atZ - 1, "stripped_jungle_log[axis=y]");
    }

    /**
     * Paints the steep sides of the ground, of which the generator only knows the highest blocks: every block that can
     * be seen from beside gets the material of {@code paint}.
     */
    void faces(int x1, int z1, int x2, int z2, int low, Paint paint) {
        for (int dx = x1; dx <= x2; dx++) {
            for (int dz = z1; dz <= z2; dz++) {
                int top = floor(dx, dz);
                int beside = Math.min(
                        Math.min(floor(dx - 1, dz), floor(dx + 1, dz)), Math.min(floor(dx, dz - 1), floor(dx, dz + 1)));
                for (int y = Math.max(low, beside + 1); y <= top; y++) {
                    paint(dx, y, dz, paint);
                }
            }
        }
    }

    /** A ladder on whatever stands behind it, from {@code low} up to {@code top}. */
    void ladder(int dx, int dz, String facing, int low, int top) {
        for (int y = low; y <= top; y++) {
            set(dx, y, dz, Plan.ladder(facing, y <= SEA));
        }
    }

    /** A ladder out of the water beside a deck, with a pile behind it so that it has something to hang on. */
    void way(int dx, int dz, String facing, String pile) {
        int backX = dx + (facing.equals("west") ? 1 : facing.equals("east") ? -1 : 0);
        int backZ = dz + (facing.equals("north") ? 1 : facing.equals("south") ? -1 : 0);
        pile(backX, backZ, DECK, pile);
        ladder(dx, dz, facing, SEA - 2, DECK);
    }

    /** One of several blocks for a patch of about {@code size} blocks with ragged edges. */
    static String patch(int x, int z, int size, int seed, String... kinds) {
        int shiftX = (int) (Harbour.noise(x, z, 3, seed + 1) * size);
        int shiftZ = (int) (Harbour.noise(x, z, 3, seed + 2) * size);
        double chance = Harbour.chance(Math.floorDiv(x + shiftX, size), Math.floorDiv(z + shiftZ, size), seed);
        return kinds[(int) (chance * kinds.length)];
    }

    /** One of several blocks at random; a kind may be named more than once. */
    static String mix(int x, int y, int z, int seed, String... kinds) {
        return kinds[(int) (Harbour.chance(x + y * 57, z - y * 31, seed) * kinds.length)];
    }

    /** From 0 to 1 without a corner at either end. */
    static double smooth(double part) {
        double at = Math.clamp(part, 0, 1);
        return at * at * (3 - 2 * at);
    }
}
