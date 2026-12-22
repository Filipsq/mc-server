package pl.mchosting.server.lowy;

/** Tajga: snowy spruces on steep slopes, log cabins, a watchtower and a frozen lake with a fishing hut. */
final class LandTaiga implements Land {

    private static final Noise NOISE = new Noise(808);
    private static final int LAKE_X = 2;
    private static final int LAKE_Z = 50;

    private static double lake(int x, int z) {
        return Math.hypot(x - LAKE_X, (z - LAKE_Z) / 1.5) + 1.3 * NOISE.at(x, z, 5);
    }

    private static double path(double z) {
        return -8 * Math.cos(z / 17) - 1;
    }

    @Override
    public int height(int x, int z) {
        double land = 1.7 + 1.6 * NOISE.at(x, z, 10);
        double side = Math.abs(x) - 13 - 3 * NOISE.at(x < 0 ? 0 : 60, z, 12);
        land += Math.max(0, side) * (1.05 + .35 * NOISE.at(x < 0 ? 300 : 400, z, 14))
                + (side > 0 ? 1.6 * NOISE.at(x, z, 5) : 0);
        land = Math.min(land, Math.max(0, (lake(x, z) - 8) * .6));
        land = LandMeadow.pad(land, x, z, 18, 24, 5, 5);
        land = LandMeadow.pad(land, x, z, -19, 66, 5, 5);
        land = LandMeadow.pad(land, x, z, -19, 24, 3, 6);
        if (z < 5) land = Math.min(land, Math.max(1, Math.abs(x) - 15));
        return (int) Math.round(Math.clamp(land, 0, Math.abs(x) <= LandCanvas.OPEN_SIDE ? 3 : 19));
    }

    @Override
    public String biome() {
        return "taiga";
    }

    @Override
    public void draw(LandCanvas c) {
        c.ground(this, (x, y, z, depth, top) -> {
            double spot = NOISE.at(x, y, z, 6);
            if (c.slope(x, z) > 2) return spot > 0 ? "stone" : "andesite";
            if (c.slope(x, z) > 0 && depth < 3) return spot > -.12 ? "snow_block" : spot > -.42 ? "stone" : "podzol";
            if (depth > 2) return "stone";
            if (depth > 0) return "dirt";
            return spot > .12 || top > 9 ? "snow_block" : spot > -.25 ? "podzol" : "grass_block[snowy=false]";
        });
        c.walls((side, y, z) -> y <= c.top(side * LandCanvas.SIDE, z) ? "stone" : LandCanvas.SKY);
        c.ceiling((x, y, z) -> LandCanvas.SKY);
        c.gate(
                LandCanvas.Arch.pointed(20, 7, 27),
                27,
                "stripped_spruce_wood",
                "lantern",
                "spruce_wood",
                "spruce_leaves",
                "snow_block",
                "spruce_wood");
        c.trail(LandTaiga::path, 1.6, "coarse_dirt", "dirt_path", "gravel");
        ice(c);
        cabin(c, 14, 20, 22, 28);
        cabin(c, -23, 62, -15, 70);
        tower(c, -19, 24);
        camp(c);
        forest(c);
        c.meadow(6, (x, z) -> NOISE.at(x, z, 5) > .1 && lake(x, z) > 10, "fern", "fern", "large_fern", "short_grass");
        c.meadow(
                3,
                (x, z) -> NOISE.at(x + 40, z, 7) > .05 || c.top(x, z) > 7,
                "snow[layers=1]",
                "snow[layers=2]",
                "snow[layers=1]",
                "snow[layers=3]");
        c.meadow(30, (x, z) -> lake(x, z) > 10, "sweet_berry_bush[age=3]", "red_mushroom", "brown_mushroom");
    }

    private static void ice(LandCanvas c) {
        for (int x = -LandCanvas.SIDE; x <= LandCanvas.SIDE; x++) {
            for (int z = 3; z < LandCanvas.DEPTH; z++) {
                double far = lake(x, z);
                if (far > 9.2 || c.top(x, z) > 0) continue;
                double spot = NOISE.at(x, z, 3.4);
                c.set(x, 0, z, spot > .35 ? "blue_ice" : spot > -.4 ? "packed_ice" : "snow_block");
            }
        }
        // A hole to fish in, and the hut of the one who does.
        c.box(5, 0, 45, 6, 0, 46, "water");
        c.box(5, -1, 45, 6, -1, 46, "stone");
        c.set(4, 1, 46, "barrel[facing=up]");
        c.set(7, 1, 45, "spruce_stairs[facing=east]");
        for (int y = 1; y <= 3; y++) {
            c.box(-6, y, 54, -3, y, 57, "spruce_planks");
            c.box(-5, y, 54, -4, y, 56, y < 3 ? LandCanvas.AIR : "spruce_planks");
        }
        c.box(-7, 4, 53, -2, 4, 58, "spruce_slab[type=bottom]");
        c.set(-3, 3, 53, "lantern[hanging=true]");
    }

    private static void cabin(LandCanvas c, int x1, int z1, int x2, int z2) {
        LandHouses.House house = new LandHouses.House(
                "spruce_log",
                "stripped_spruce_log[axis=x]",
                "spruce",
                "spruce_planks",
                "yellow_stained_glass",
                "cobblestone");
        int y = LandHouses.house(c, x1, z1, x2, z2, 4, true, house);
        int middle = (x1 + x2) / 2;
        // Snow on the roof, a chimney and firewood under the eaves.
        for (int x = x1 - 1; x <= x2 + 1; x++) {
            for (int z = z1 - 1; z <= z2 + 1; z++) {
                for (int top = y + 12; top > y + 3; top--) {
                    String block = c.get(x, top, z);
                    if (block == null) continue;
                    if (x == middle) c.add(x, top + 1, z, "snow[layers=3]");
                    else if (block.contains("stairs") && c.noise.at(x, z, 3) > -.35) c.set(x, top, z, "snow_block");
                    break;
                }
            }
        }
        c.box(x2 - 1, y + 5, z2 - 2, x2 - 1, y + 10, z2 - 2, "cobblestone");
        c.set(x2 - 1, y + 11, z2 - 2, "campfire[lit=true,signal_fire=true]");
        int wall = x1 > 0 ? x1 - 1 : x2 + 1;
        for (int z = z1 + 1; z <= z1 + 4; z++) {
            for (int h = 1; h <= 2; h++) c.set(wall, c.top(wall, z) + h, z, "spruce_log[axis=x]");
        }
        c.set(middle + 1, y + 3, z1 - 1, "lantern[hanging=true]");
    }

    /** A tower of logs with a roofed lookout. */
    private static void tower(LandCanvas c, int x, int z) {
        int y = c.top(x, z);
        for (int dx = -2; dx <= 2; dx += 4) {
            for (int dz = -2; dz <= 2; dz += 4)
                c.box(x + dx, y - 2, z + dz, x + dx, y + 17, z + dz, "stripped_spruce_log");
        }
        for (int h = 3; h <= 9; h += 6) {
            for (int side = -2; side <= 2; side += 4) {
                for (int i = 0; i <= 4; i++) {
                    c.set(x - 2 + i, y + h + i, z + side, "spruce_fence");
                    c.set(x + side, y + h + i, z + 2 - i, "spruce_fence");
                }
            }
        }
        c.box(x - 3, y + 14, z - 3, x + 3, y + 14, z + 3, "spruce_planks");
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++)
                if (Math.abs(dx) == 3 || Math.abs(dz) == 3) c.set(x + dx, y + 15, z + dz, "spruce_fence");
        }
        for (int h = 0; h <= 3; h++)
            c.box(
                    x - 4 + h,
                    y + 18 + h,
                    z - 4 + h,
                    x + 4 - h,
                    y + 18 + h,
                    z + 4 - h,
                    h == 3 ? "snow_block" : "dark_oak_planks");
        c.set(x, y + 17, z, "lantern[hanging=true]");
        for (int h = 1; h <= 14; h++) c.set(x + 3, y + h, z, "ladder[facing=east]");
        c.box(x + 2, y + 1, z, x + 2, y + 13, z, "stripped_spruce_log");
    }

    /** A fire with seats, a sledge and a pile of logs. */
    private static void camp(LandCanvas c) {
        int y = c.top(12, 68);
        c.set(12, y + 1, 68, "campfire[lit=true]");
        for (int[] seat : new int[][] {{10, 67}, {10, 69}, {14, 67}, {14, 69}})
            c.set(seat[0], c.top(seat[0], seat[1]) + 1, seat[1], "spruce_log[axis=z]");
        for (int layer = 0; layer < 3; layer++) {
            for (int i = layer; i < 6 - layer; i++) {
                for (int z = 72; z <= 76; z++) c.set(14 + i, c.top(16, 74) + 1 + layer, z, "spruce_log[axis=z]");
            }
        }
        int sy = c.top(-9, 36);
        c.box(-10, sy + 1, 35, -9, sy + 1, 38, "spruce_slab[type=top]");
        c.set(-10, sy + 2, 37, "barrel");
        c.set(-9, sy + 2, 38, "chest[facing=north]");
    }

    private static void forest(LandCanvas c) {
        for (int i = 0; i < 260; i++) {
            int side = i % 2 == 0 ? -1 : 1;
            int x = side * (14 + c.random.nextInt(14));
            int z = 5 + c.random.nextInt(77);
            int y = c.top(x, z);
            boolean free = c.slope(x, z) < 4 && lake(x, z) > 11 && c.get(x, y + 1, z) == null;
            for (int h = 5; h < 15 && free; h += 2) {
                for (int d = -2; d <= 2; d++) free &= c.get(x + d, y + h, z) == null && c.get(x, y + h, z + d) == null;
            }
            if (!free) continue;
            int high = Math.min(8 + c.random.nextInt(11), LandCanvas.CEILING - 3 - y);
            LandTrees.spruce(c, x, z, high, i % 4 == 0 ? null : "snow[layers=2]");
        }
    }
}
