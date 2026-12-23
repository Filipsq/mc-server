package pl.mchosting.server.lowy;

/** Szczyty: a pass between jagged mountains with snow on them, under a ruined castle, a waterfall and clouds. */
final class LandPeaks implements Land {

    private static final Noise NOISE = new Noise(909);
    /** The summits: x, z, height and how wide the mountain is. */
    private static final double[][] SUMMITS = {
        {-25, 12, 27, 15},
        {25, 10, 24, 14},
        {-27, 31, 32, 15},
        {26, 26, 31, 14},
        {-26, 50, 25, 13},
        {27, 60, 33, 15},
        {-28, 84, 30, 14},
        {25, 80, 26, 13}
    };

    private static final int FALL_Z = 44;
    private static final int CASTLE_X = -20;
    private static final int CASTLE_Z = 66;

    private static double path(double z) {
        return 7 * Math.sin(z / 12.0 + 1.4);
    }

    private static double pool(int x, int z) {
        return Math.hypot(x + 17, z - FALL_Z) + 1.1 * NOISE.at(x, z, 4);
    }

    @Override
    public int height(int x, int z) {
        double land = 1.6 + 1.7 * NOISE.at(x, z, 8);
        double mountain = 0;
        for (double[] summit : SUMMITS) {
            double far = Math.hypot(x - summit[0], (z - summit[1]) * .85) / summit[3];
            // Steep near the top and broken into ridges.
            double ridge = 1 + .34 * NOISE.at(x * 1.3, z * 1.3, 5) + .16 * NOISE.at(x, z, 2.2);
            mountain = Math.max(mountain, summit[2] * Math.pow(Math.max(0, 1 - far), 1.15) * ridge);
        }
        double side = Math.abs(x) - 14 - 2 * NOISE.at(x < 0 ? 0 : 60, z, 6);
        land += mountain * Noise.rise(side, -1, 5);
        if (Math.abs(x) > 24) land = Math.max(land, 13 + 3 * NOISE.at(x, z, 5));
        land = Math.min(land, Math.max(1, (Math.abs(x - path(z)) - 1.6)));
        if (x < -11 && x > -24) land = Math.min(land, Math.max(0, (pool(x, z) - 6) * 2));
        if (x <= -24) land = Noise.mix(land, 20, 1 - Noise.rise(Math.abs(z - FALL_Z), 3, 7));
        land = LandMeadow.pad(land, x, z, CASTLE_X, CASTLE_Z, 9, 8);
        if (z < 5) land = Math.min(land, Math.max(1, (Math.abs(x) - 15) * 1.6));
        return (int) Math.round(Math.clamp(land, 0, Math.abs(x) <= LandCanvas.OPEN_SIDE ? 3 : 33));
    }

    @Override
    public String biome() {
        return "stony_peaks";
    }

    @Override
    public void draw(LandCanvas c) {
        c.ground(this, (x, y, z, depth, top) -> {
            double spot = NOISE.at(x, y * 1.6, z, 6);
            double snow = 15 + 4 * NOISE.at(x, z, 5);
            if (y > snow && (depth == 0 || depth == 1 && c.slope(x, z) < 5)) return "snow_block";
            if (top > 5 || c.slope(x, z) > 1)
                return spot > .34 ? "calcite" : spot > .02 ? "stone" : spot > -.3 ? "andesite" : "tuff";
            if (depth > 1) return "stone";
            return depth > 0 ? "dirt" : spot > .25 ? "gravel" : spot > -.02 ? "stone" : "grass_block";
        });
        c.walls((side, y, z) -> y <= c.top(side * LandCanvas.SIDE, z) ? "stone" : LandCanvas.SKY);
        c.ceiling((x, y, z) -> LandCanvas.SKY);
        c.gate(
                LandCanvas.Arch.pointed(20, 6, 26),
                28,
                "polished_andesite",
                "lantern",
                "stone",
                "andesite",
                "tuff",
                "calcite");
        c.trail(LandPeaks::path, 1.5, "gravel", "dirt_path", "coarse_dirt");
        LandHouses.cave(c, "stone", "andesite", "tuff", "calcite");
        water(c);
        castle(c);
        LandHouses.ropeBridge(c, -20, 19, 19, 18, 26, 3, 2.4, "spruce");
        c.box(-22, 14, 26, -20, 19, 28, "spruce_log");
        c.box(19, 13, 26, 21, 18, 28, "spruce_log");
        for (double[] cloud :
                new double[][] {{-14, 27, 20, 7}, {16, 30, 38, 8}, {-6, 32, 60, 8}, {19, 25, 72, 6}, {4, 30, 6, 6}})
            cloud(c, cloud);
        for (int i = 0; i < 130; i++) {
            int x = (i % 2 == 0 ? -1 : 1) * (13 + c.random.nextInt(14));
            int z = 5 + c.random.nextInt(76);
            int y = c.top(x, z);
            if (c.nearMachine(x, z)
                    || x < 0 && x > -17 && Math.abs(z - CASTLE_Z) < 14
                    || y > 13
                    || y < 2
                    || c.slope(x, z) > 3
                    || pool(x, z) < 9
                    || c.get(x, y + 1, z) != null
                    || c.get(x, y + 6, z) != null) continue;
            LandTrees.spruce(c, x, z, 5 + c.random.nextInt(6), y > 9 ? "snow[layers=1]" : null);
        }
        LandTrees.boulder(c, 9, 15, 2, "stone", "andesite", "mossy_cobblestone");
        LandTrees.boulder(c, -10, 33, 2.4, "andesite", "stone");
        LandTrees.boulder(c, 10, 55, 1.9, "calcite", "stone");
        LandTrees.boulder(c, -8, 78, 2.2, "stone", "tuff");
        c.meadow(6, (x, z) -> c.top(x, z) < 6, "short_grass", "fern", "short_grass", "tall_grass", "short_grass");
        c.meadow(13, (x, z) -> c.top(x, z) < 7, "azure_bluet", "oxeye_daisy", "allium", "lily_of_the_valley");
        c.meadow(
                3,
                (x, z) -> c.top(x, z) > 10 && c.slope(x, z) < 3,
                "snow[layers=1]",
                "snow[layers=2]",
                "snow[layers=3]");
    }

    private static void water(LandCanvas c) {
        for (int x = -LandCanvas.SIDE; x <= -9; x++) {
            for (int z = FALL_Z - 9; z <= FALL_Z + 9; z++) {
                if (pool(x, z) > 5.4 || c.top(x, z) > 1) continue;
                for (int y = 1; y <= c.top(x, z); y++) c.set(x, y, z, LandCanvas.AIR);
                c.set(x, 0, z, "water");
                c.set(x, -1, z, "gravel");
            }
        }
        for (int z = FALL_Z - 3; z <= FALL_Z + 3; z++) {
            int top = c.top(-25, z);
            int edge = -23 + (z == FALL_Z - 1 ? 1 : 0);
            for (int y = 0; y <= top; y++) c.set(edge, y, z, y == top ? "water" : "water[level=8]");
            for (int x = edge - 1; x >= -LandCanvas.SIDE; x--) c.set(x, top, z, "water");
        }
    }

    /** Two towers, a broken wall between them and a banner nobody took down. */
    private static void castle(LandCanvas c) {
        String[] stone = {"stone_bricks", "cracked_stone_bricks", "mossy_stone_bricks", "cobblestone"};
        LandHouses.keep(c, CASTLE_X - 1, CASTLE_Z - 7, 4, 17, false, "iron_bars", stone);
        LandHouses.keep(c, CASTLE_X, CASTLE_Z + 8, 4.6, 14, true, "iron_bars", stone);
        int y = 8;
        for (int z = CASTLE_Z - 4; z <= CASTLE_Z + 5; z++) {
            double broken = 9 + 2.2 * c.noise.at(z, 3, 2.4);
            for (int h = 0; h <= broken; h++) {
                boolean door = Math.abs(z - CASTLE_Z) < 2 && h > 0 && h < 5 || z == CASTLE_Z && h == 5;
                for (int x = CASTLE_X + 1; x <= CASTLE_X + 2; x++)
                    c.set(x, y + h, z, door ? LandCanvas.AIR : c.pickAt(x, h, z, stone));
            }
        }
        for (int z = CASTLE_Z - 1; z <= CASTLE_Z + 1; z++) c.set(CASTLE_X + 2, y + 4, z, "iron_bars");
        for (int h = 0; h < 4; h++)
            c.set(CASTLE_X - 1 + 5, y + 8 + h, CASTLE_Z - 7, h == 3 ? "gold_block" : "red_wool");
        c.box(CASTLE_X - 1, y + 19, CASTLE_Z - 7, CASTLE_X - 1, y + 23, CASTLE_Z - 7, "dark_oak_fence");
        c.box(CASTLE_X, y + 21, CASTLE_Z - 7, CASTLE_X + 2, y + 23, CASTLE_Z - 7, "red_wool");
        c.set(CASTLE_X + 3, y + 22, CASTLE_Z - 7, "red_wool");
    }

    private static void cloud(LandCanvas c, double[] at) {
        for (int i = 0; i < 4; i++) {
            double out = (i - 1.5) * at[3] * .42;
            c.blob(
                    at[0] + out,
                    at[1] + .7 * Math.sin(i * 2.1),
                    at[2] + 1.3 * Math.cos(i * 1.7),
                    at[3] * .42,
                    1.6 - Math.abs(i - 1.5) * .3,
                    at[3] * .34,
                    .35,
                    "white_wool",
                    "white_wool",
                    "snow_block");
        }
    }
}
