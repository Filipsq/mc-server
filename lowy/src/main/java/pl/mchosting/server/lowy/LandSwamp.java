package pl.mchosting.server.lowy;

/** Bagno: a slow green river takes up the middle; mangroves stand on their roots, and a witch lives over the water. */
final class LandSwamp implements Land {

    private static final Noise NOISE = new Noise(606);
    private static final int HUT_X = 20;
    private static final int HUT_Z = 60;

    private static double bend(double z) {
        return 6.5 * Math.sin(z / 12.5 + .4);
    }

    private static double shore(int x, int z) {
        return Math.abs(x - bend(z)) - 8 - 2.6 * NOISE.at(x, z, 8);
    }

    @Override
    public int height(int x, int z) {
        double shore = shore(x, z);
        double land = shore < 0 ? 0 : Math.min(2.4, .7 + shore * .3) + 1.1 * NOISE.at(x, z, 6);
        // Small islands in the river.
        if (NOISE.at(x + 500, z, 6) > .52) land = Math.max(land, 1);
        land += Noise.rise(Math.abs(x), 21, 28) * (3 + 2.5 * NOISE.at(x < 0 ? 300 : 400, z, 8));
        if (Math.hypot(x - HUT_X, z - HUT_Z) < 8) land = 0;
        if (z < 4) land = Math.max(1, land);
        return (int) Math.round(Math.clamp(land, 0, Math.abs(x) <= LandCanvas.OPEN_SIDE ? 2 : 9));
    }

    @Override
    public String biome() {
        return "mangrove_swamp";
    }

    @Override
    public void draw(LandCanvas c) {
        c.ground(this, (x, y, z, depth, top) -> {
            double spot = NOISE.at(x, y, z, 5);
            if (depth > 1) return "mud";
            if (depth > 0) return spot > 0 ? "mud" : "muddy_mangrove_roots";
            return top < 1 ? "mud" : spot > .3 ? "muddy_mangrove_roots" : spot > -.35 ? "grass_block" : "moss_block";
        });
        for (int x = -LandCanvas.SIDE; x <= LandCanvas.SIDE; x++) {
            for (int z = 3; z < LandCanvas.DEPTH; z++) {
                if (c.top(x, z) > 0) continue;
                c.set(x, 0, z, "water");
                c.set(x, -1, z, "mud");
            }
        }
        c.walls((side, y, z) -> {
            if (y <= c.top(side * LandCanvas.SIDE, z)) return "mud";
            double gap = c.noise.at(side * 40, y, z, 4.5) + (y - 18) * .05;
            if (Math.floorMod(z * 5 + side, 23) < 3 && y < 22) return y < 5 ? "muddy_mangrove_roots" : "mangrove_log";
            return gap > .2 ? LandCanvas.SKY : y < 5 ? "mangrove_roots" : "mangrove_leaves";
        });
        c.ceiling((x, y, z) -> LandCanvas.SKY);
        c.gate(
                LandCanvas.Arch.round(19, 8, 23),
                25,
                "mangrove_wood",
                "verdant_froglight",
                "muddy_mangrove_roots",
                "mangrove_roots",
                "mangrove_leaves",
                "mud_bricks");
        LandHouses.cave(c, "mud_bricks", "packed_mud", "moss_block", "mossy_cobblestone");
        boardwalk(c);
        for (int[] tree : new int[][] {
            {-17, 13, 15},
            {17, 21, 17},
            {-20, 23, 13},
            {18, 38, 16},
            {-19, 57, 17},
            {-16, 71, 14},
            {20, 77, 16},
            {13, 30, 9},
            {-13, 80, 10},
            {24, 48, 12},
            {-25, 66, 13},
            {25, 10, 12}
        }) mangrove(c, tree[0], tree[1], tree[2]);
        hut(c);
        boat(c, -8, 30);
        boat(c, 6, 71);
        dead(c, 15, 15, 8);
        dead(c, -15, 50, 9);
        for (int i = 0; i < 150; i++) {
            int x = c.random.nextInt(2 * LandCanvas.SIDE) - LandCanvas.SIDE;
            int z = 4 + c.random.nextInt(78);
            if (!"water".equals(c.get(x, 0, z)) || c.get(x, 1, z) != null) continue;
            if (Math.abs(shore(x, z)) < 2.4 && i % 2 == 0)
                for (int h = 1; h <= 2 + i % 3; h++) c.set(x, h, z, "sugar_cane");
            else c.set(x, 1, z, "lily_pad");
        }
        c.hang(8, 6, block -> block.equals("mangrove_leaves"), "vine[south=true]", "vine[south=true]");
        c.hang(14, 1, block -> block.equals("mangrove_leaves"), "", "mangrove_propagule[age=4,hanging=true]");
        c.meadow(4, (x, z) -> true, "short_grass", "tall_grass", "fern", "short_grass");
        c.meadow(12, (x, z) -> true, "blue_orchid", "firefly_bush", "brown_mushroom", "red_mushroom", "blue_orchid");
    }

    /** A tree that stands on its roots as on legs. */
    private static void mangrove(LandCanvas c, int x, int z, int height) {
        int y = c.top(x, z);
        int foot = y + 4 + height / 7;
        double thick = height > 13 ? 1.3 : .5;
        double turn = c.random(0, Math.TAU);
        int legs = height > 13 ? 7 : 5;
        for (int i = 0; i < legs; i++) {
            double angle = turn + i * Math.TAU / legs;
            double far = 2.6 + height * .16 + c.random(-.5, .9);
            double ex = x + Math.cos(angle) * far;
            double ez = z + Math.sin(angle) * far;
            int ground = c.top((int) Math.round(ex), (int) Math.round(ez));
            c.curve(
                    .6,
                    .5,
                    new String[] {"mangrove_roots", "mangrove_roots", "muddy_mangrove_roots"},
                    new double[] {x, foot + 1, z},
                    new double[] {x + Math.cos(angle) * far * .6, foot - .5, z + Math.sin(angle) * far * .6},
                    new double[] {ex, ground, ez});
        }
        c.line(new double[] {x, foot, z}, new double[] {x, y + height, z}, thick, thick * .8, "mangrove_log");
        int branches = 4 + height / 5;
        for (int i = 0; i < branches; i++) {
            double angle = turn + .5 + i * Math.TAU * .382;
            double far = 2.5 + height * .2;
            double ex = x + Math.cos(angle) * far;
            double ez = z + Math.sin(angle) * far;
            double ey = y + height - 1 + (i % 3) * 1.2;
            c.line(new double[] {x, y + height * .72, z}, new double[] {ex, ey, ez}, .6, .5, "mangrove_wood");
            c.crown(ex, ey + 1, ez, 2.6 + height * .1, 1.9, "mangrove_leaves");
        }
        c.crown(x, y + height + 2.2, z, 3 + height * .12, 2.2, "mangrove_leaves");
    }

    /** A crooked hut on stilts with a porch, a cauldron and a chimney. */
    private static void hut(LandCanvas c) {
        int floor = 6;
        for (int dx = -5; dx <= 5; dx += 5) {
            for (int dz = -4; dz <= 4; dz += 4)
                c.box(HUT_X + dx, -1, HUT_Z + dz, HUT_X + dx, floor, HUT_Z + dz, "stripped_dark_oak_log");
        }
        c.box(HUT_X - 7, floor, HUT_Z - 5, HUT_X + 6, floor, HUT_Z + 5, "spruce_planks");
        LandHouses.House house = new LandHouses.House(
                "dark_oak_log", "spruce_planks", "dark_oak", "dark_oak_planks", "green_stained_glass", "spruce_planks");
        int x1 = HUT_X - 4;
        int x2 = HUT_X + 5;
        int z1 = HUT_Z - 4;
        int z2 = HUT_Z + 4;
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z <= z2; z++) {
                boolean sideX = x == x1 || x == x2;
                boolean sideZ = z == z1 || z == z2;
                for (int h = 1; h <= 4; h++) {
                    boolean window = h == 2 && (sideZ && (x - x1) % 3 == 1 || sideX && Math.abs(z - HUT_Z) == 2);
                    c.set(
                            x,
                            floor + h,
                            z,
                            sideX && sideZ
                                    ? house.post()
                                    : window ? house.window() : sideX || sideZ ? house.wall() : LandCanvas.AIR);
                }
            }
        }
        LandHouses.roof(c, x1, z1, x2, z2, floor + 5, false, house);
        // The tip of the roof is bent, as it should be for a witch.
        c.box(HUT_X, floor + 10, HUT_Z, HUT_X + 1, floor + 11, HUT_Z, "dark_oak_planks");
        c.box(HUT_X + 1, floor + 12, HUT_Z, HUT_X + 2, floor + 12, HUT_Z, "dark_oak_planks");
        c.box(x2 - 1, floor + 5, z1 + 1, x2 - 1, floor + 11, z1 + 1, "mossy_cobblestone");
        c.set(x2 - 1, floor + 12, z1 + 1, "campfire[lit=true,signal_fire=true]");
        c.box(x1, floor + 1, HUT_Z, x1, floor + 2, HUT_Z, LandCanvas.AIR);
        for (int z = HUT_Z - 5; z <= HUT_Z + 5; z++)
            if (Math.abs(z - HUT_Z) > 1) c.set(HUT_X - 7, floor + 1, z, "dark_oak_fence");
        c.set(HUT_X - 6, floor + 1, HUT_Z - 3, "water_cauldron[level=3]");
        c.set(HUT_X - 6, floor + 1, HUT_Z + 3, "carved_pumpkin[facing=west]");
        c.set(HUT_X - 6, floor + 1, HUT_Z + 4, "jack_o_lantern[facing=west]");
        c.set(HUT_X - 7, floor - 1, HUT_Z - 5, "lantern[hanging=true]");
        c.set(HUT_X - 7, floor - 1, HUT_Z + 5, "lantern[hanging=true]");
        for (int y = 1; y <= floor; y++) c.set(HUT_X - 8, y, HUT_Z, "ladder[facing=west]");
    }

    /** Planks on posts along one shore and across the river. */
    private static void boardwalk(LandCanvas c) {
        for (int z = 3; z < LandCanvas.DEPTH; z++) {
            double middle = bend(z) + 9.5 * Math.cos(z / 13.0);
            for (int x = -LandCanvas.OPEN_SIDE - 5; x <= LandCanvas.OPEN_SIDE + 5; x++) {
                double far = Math.abs(x - middle);
                double steep = Math.abs(middle - bend(z - 1) - 9.5 * Math.cos((z - 1) / 13.0));
                if (far > 1.2 + steep * .5) continue;
                if (c.noise.grain(x, 7, z) < .05) continue;
                int y = Math.max(1, c.top(x, z));
                c.set(x, y, z, c.noise.grain(x, 8, z) < .2 ? "dark_oak_slab[type=top]" : "spruce_slab[type=top]");
            }
            if (z % 9 != 4) continue;
            int post = (int) Math.round(middle) + 2;
            int foot = Math.max(1, c.top(post, z));
            c.box(post, -1, z, post, foot, z, "stripped_spruce_log");
            c.box(post, foot + 1, z, post, foot + 2, z, "spruce_fence");
            c.set(post, foot + 3, z, "lantern");
        }
    }

    private static void boat(LandCanvas c, int x, int z) {
        for (int i = -2; i <= 2; i++) {
            c.set(x, 1, z + i, "spruce_slab[type=bottom]");
            if (Math.abs(i) == 2) continue;
            c.set(x - 1, 1, z + i, "spruce_stairs[facing=west,half=bottom]");
            c.set(x + 1, 1, z + i, "spruce_stairs[facing=east,half=bottom]");
        }
        c.set(x, 1, z - 2, "spruce_stairs[facing=north]");
        c.set(x, 1, z + 2, "spruce_stairs[facing=south]");
    }

    private static void dead(LandCanvas c, int x, int z, int height) {
        int y = c.top(x, z);
        int out = x < 0 ? -1 : 1;
        c.box(x, y, z, x, y + height, z, "dark_oak_wood");
        c.line(
                new double[] {x, y + height * .6, z},
                new double[] {x + out * 2.6, y + height, z + 1},
                .5,
                .5,
                "dark_oak_wood");
        c.line(
                new double[] {x, y + height * .8, z},
                new double[] {x + out, y + height + 2, z - 1},
                .5,
                .5,
                "dark_oak_wood");
    }
}
