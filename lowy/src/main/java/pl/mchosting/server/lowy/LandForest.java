package pl.mchosting.server.lowy;

/** Las: a dark forest of trees as thick as towers, with huts in their crowns and rope bridges over the path. */
final class LandForest implements Land {

    private static final Noise NOISE = new Noise(202);
    /** The big trees: x, z, height and thickness. */
    private static final double[][] TREES = {
        {-17, 15, 25, 2.5},
        {17.5, 23, 26, 2.7},
        {-18, 27.5, 26, 2.6},
        {18, 57, 25, 2.8},
        {-19, 66, 26, 2.7},
        {17, 76, 24, 2.3}
    };

    private static double path(double z) {
        return 6.5 * Math.sin(z / 11.5) - 1;
    }

    @Override
    public int height(int x, int z) {
        double hills = 1.5 + 1.9 * NOISE.at(x, z, 9);
        double side = Math.abs(x) - 15 - 4 * NOISE.at(x < 0 ? 0 : 60, z, 11);
        hills += Noise.rise(side, 0, 12) * (9 + 4 * NOISE.at(x < 0 ? 300 : 400, z, 9) + 1.8 * NOISE.at(x, z, 4));
        hills = Math.min(hills, Math.max(1, (Math.abs(x - path(z)) - 1.5) * .8));
        if (z < 5) hills = Math.min(hills, Math.max(1, Math.abs(x) - 16));
        return (int) Math.round(Math.abs(x) <= LandCanvas.OPEN_SIDE ? Math.min(hills, 3) : hills);
    }

    @Override
    public String biome() {
        return "dark_forest";
    }

    @Override
    public void draw(LandCanvas c) {
        c.ground(this, (x, y, z, depth, top) -> {
            if (depth > 2) return "stone";
            double spot = NOISE.at(x, y, z, 6);
            if (c.slope(x, z) > 0) return spot > .3 ? "podzol" : spot > -.5 ? "moss_block" : "mossy_cobblestone";
            if (depth > 0) return "rooted_dirt";
            return spot > .2 ? "podzol" : spot > -.25 ? "grass_block" : "moss_block";
        });
        walls(c);
        c.gate(
                LandCanvas.Arch.pointed(19, 9, 30),
                LandCanvas.CEILING,
                "stripped_dark_oak_wood",
                "shroomlight",
                "dark_oak_wood",
                "dark_oak_leaves",
                "moss_block");
        c.trail(LandForest::path, 1.8, "dirt_path", "coarse_dirt", "rooted_dirt");
        for (double[] tree : TREES) {
            LandTrees.giant(
                    c,
                    tree[0],
                    tree[1],
                    (int) tree[2],
                    tree[3],
                    7,
                    .68,
                    11,
                    "dark_oak_log",
                    "dark_oak_wood",
                    "dark_oak_leaves");
        }
        LandHouses.cave(c, "mossy_cobblestone", "stone", "andesite", "moss_block");
        LandHouses.treeHouse(c, -18, 17, 27.5, "spruce", "stripped_spruce_wood", "dark_oak_planks");
        LandHouses.treeHouse(c, 17.5, 17, 23, "spruce", "stripped_spruce_wood", "dark_oak_planks");
        LandHouses.treeHouse(c, 18, 17, 57, "spruce", "stripped_spruce_wood", "dark_oak_planks");
        LandHouses.ropeBridge(c, -13, 17, 12, 17, 24, 3, 1.4, "spruce");
        LandHouses.ropeBridge(c, -15, 18, 13, 17, 58, 3, 1.6, "spruce");
        LandTrees.fallen(c, -10, 44, -19, 55, 2.4, "dark_oak_wood", "moss_carpet");
        LandTrees.fallen(c, 11, 33, 23, 36, 1.7, "dark_oak_wood", "moss_carpet");
        LandTrees.mushroom(c, 14, 14, 7, 3.4, true);
        LandTrees.mushroom(c, 20, 41, 8, 4, true);
        LandTrees.mushroom(c, -13, 74, 7, 3.6, false);
        LandTrees.mushroom(c, 13, 68, 5, 2.6, true);
        LandTrees.mushroom(c, -22, 53, 6, 3, false);
        ruin(c);
        ring(c, 7, 48);
        undergrowth(c);
    }

    /** Between the trees at the edges it gets dark: trunks, and leaves in the gaps. */
    private static void walls(LandCanvas c) {
        c.walls((side, y, z) -> {
            if (y <= c.top(side * LandCanvas.SIDE, z)) return "rooted_dirt";
            if (Math.floorMod(z + (side < 0 ? 2 : 0), 7) < 2 + (z / 7) % 2) return "dark_oak_log";
            double gap = c.noise.at(side * 40, y, z, 4) + (y - 22) * .025;
            return gap > .4 ? LandCanvas.SKY : y < 13 && gap < -.2 ? "spruce_leaves" : "dark_oak_leaves";
        });
        c.ceiling((x, y, z) -> c.noise.at(x, z + 40, 5) > .22 ? LandCanvas.SKY : "dark_oak_leaves");
    }

    /** What is left of an old chapel. */
    private static void ruin(LandCanvas c) {
        for (int i = 0; i < 4; i++) {
            int z = 63 + i * 4;
            LandHouses.column(c, -12, z, 3 + i % 3 * 2, true, "mossy_stone_bricks", "stone_bricks");
            LandHouses.column(c, -23, z, 6 - i % 2 * 2, true, "mossy_stone_bricks", "cracked_stone_bricks");
        }
        int y = c.top(-18, 77);
        for (int dx = -5; dx <= 5; dx++) {
            for (int dy = -2; dy <= 11; dy++) {
                double arch = dy <= 4 ? 2.6 : 2.6 - (dy - 4) * .7;
                boolean broken = dy > 9 - Math.abs(dx - 1) * .9 + 1.6 * c.noise.at(dx, dy, 2);
                if (!broken && Math.abs(dx) > arch)
                    c.set(
                            -18 + dx,
                            y + dy,
                            78,
                            c.pickAt(
                                    dx,
                                    dy,
                                    3,
                                    "mossy_stone_bricks",
                                    "stone_bricks",
                                    "cracked_stone_bricks",
                                    "mossy_cobblestone"));
            }
        }
    }

    /** A ring of mushrooms around a stone that glows. */
    private static void ring(LandCanvas c, int x, int z) {
        for (int i = 0; i < 14; i++) {
            double angle = i * Math.TAU / 14;
            c.plant(
                    (int) Math.round(x + 4 * Math.cos(angle)),
                    (int) Math.round(z + 4 * Math.sin(angle)),
                    i % 3 == 0 ? "brown_mushroom" : "red_mushroom");
        }
        int y = c.top(x, z);
        c.set(x, y + 1, z, "mossy_cobblestone");
        c.set(x, y + 2, z, "verdant_froglight");
        c.set(x + 1, y + 1, z, "mossy_cobblestone_slab[type=bottom]");
        c.set(x, y + 1, z + 1, "mossy_cobblestone_slab[type=bottom]");
    }

    private static void undergrowth(LandCanvas c) {
        for (int i = 0; i < 26; i++) {
            LandTrees.bush(
                    c,
                    (i % 2 == 0 ? -1 : 1) * (12 + c.random.nextInt(15)),
                    5 + c.random.nextInt(76),
                    c.random(1.1, 2.3),
                    i % 3 == 0 ? "azalea_leaves" : "dark_oak_leaves");
        }
        LandTrees.boulder(c, 13, 8, 1.8, "mossy_cobblestone", "stone");
        LandTrees.boulder(c, -12, 35, 2.2, "mossy_cobblestone", "andesite");
        c.meadow(3, (x, z) -> NOISE.at(x, z, 6) > .15, "fern", "fern", "large_fern", "short_grass");
        c.meadow(
                5,
                (x, z) -> NOISE.at(x + 70, z, 7) > .3,
                "lily_of_the_valley",
                "azure_bluet",
                "leaf_litter[segment_amount=4]");
        c.meadow(12, (x, z) -> true, "leaf_litter[segment_amount=3]", "brown_mushroom", "firefly_bush", "fern", "bush");
    }
}
