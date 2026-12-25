package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.RUINS;
import static pl.mchosting.server.legendy.Wilds.noise;
import static pl.mchosting.server.legendy.Wilds.random;

/**
 * Builds the lair of Nox: what is left of a temple that floats among the stars. Its floor is a star with eight points,
 * pale enough for every shadow to be seen on it. In the north a crescent of white stone as tall as a house lies on its
 * back and holds what hangs in the sky above it, and all round there is nothing but rocks, rubble and a nebula.
 */
final class RuinsLair {
    /** Height of the invisible wall round the floor. */
    private static final int WALL = 9;
    /** How far beyond the edge of the open ground there is still a rim of stone. */
    private static final double RIM = 1.3;
    /** Where the broken columns stand: in the corners between the points of the star. */
    private static final double COLUMNS = 19.7;
    /** The crescent: how far in the north it is, the middles of the circles it is cut from, and how large they are. */
    static final int CRESCENT = -31;

    private static final double OUTER = 13.5, INNER = 12.2, OUTER_AT = 14, INNER_AT = 19;
    private static final String WHITE = "smooth_quartz", BRICKS = "quartz_bricks", LILAC = "purpur_block";
    private static final String SHAFT = "purpur_pillar[axis=y]", PALE = "end_stone_bricks", CRYSTAL = "amethyst_block";
    private static final String DARK = "polished_blackstone_bricks", NIGHT = "black_concrete";

    private final WildCanvas c = new WildCanvas();
    private final int seed;

    private RuinsLair(int level) {
        seed = level * 100 + 83;
    }

    static WildCanvas build(int level) {
        RuinsLair b = new RuinsLair(level);
        b.nebula();
        b.stars();
        b.floor();
        b.way();
        b.columns();
        b.crescent();
        b.islets();
        for (double[] at : Lair.HEARTHS) b.brazier((int) Math.round(at[0]), (int) Math.round(at[1]));
        b.edge();
        b.light();
        return b.c;
    }

    // ---------------------------------------------------------------- the sky

    /** 1 along the border of the room, less inside it: a square with very round corners. */
    private static double border(double x, double z) {
        return Math.pow(
                Math.pow(Math.abs(x) / WildCanvas.HALF_X, 5) + Math.pow(Math.abs(z) / WildCanvas.HALF_Z, 5), .2);
    }

    /** How high the nebula climbs: in the north over whatever hangs there, elsewhere lower, and ragged everywhere. */
    private double climbs(double angle) {
        double north = Math.max(0, -Math.cos(angle));
        return 15 + 21 * Math.pow(north, 1.5) + 9 * (noise(angle * 9, 3, 2, seed + 1) - .5);
    }

    /** Clouds of light on black: the next rooms are behind them, and where they end the real sky begins. */
    private void nebula() {
        for (int x = -WildCanvas.HALF_X; x < WildCanvas.HALF_X; x++)
            for (int z = -WildCanvas.HALF_Z; z < WildCanvas.HALF_Z; z++) {
                double far = border(x + .5, z + .5);
                if (far < .945 || far > 1.02) continue;
                double angle = Math.atan2(x, z), along = angle * 40, top = climbs(angle);
                for (int h = WildCanvas.LOW; h < top; h++)
                    if (h < top - 7 || random(x * 3 + h, z * 7 - h, seed + 2) * 7 < top - h)
                        c.set(x, h, z, cloud(along, h, x + z));
            }
    }

    private String cloud(double along, int h, int salt) {
        // The band of light rises from the east to the west like the milky way.
        double band = 1 - Math.abs(h - 9 - 11 * Math.sin(along / 40 + .4)) / 17;
        double wisps = .5 * noise(along, h * 1.5, 13, seed + 3)
                + .32 * noise(along + h, h * 1.7, 6, seed + 4)
                + .18 * noise(along, h, 2.4, seed + 5);
        double glow = wisps + .34 * band + .07 * (random(salt, h, seed + 6) - .5);
        // Behind what hangs in the north it is darker.
        glow -= .16 * Math.pow(Math.max(0, -Math.cos(along / 40)), 6);
        boolean blue = noise(along, h, 19, seed + 7) > .5;
        if (glow > .92) return blue ? "light_blue_concrete" : "pink_concrete";
        if (glow > .81) return blue ? "blue_concrete" : "magenta_concrete";
        if (glow > .69) return blue && glow < .74 ? "blue_concrete" : "purple_concrete";
        return glow > .61 ? "blue_terracotta" : NIGHT;
    }

    /** Rods that point at the middle: from there only their ends are to be seen. */
    private void stars() {
        for (int i = 0; i < 620; i++) {
            double angle = 2 * Math.PI * random(i, 1, seed + 8), sin = Math.sin(angle), cos = Math.cos(angle);
            double far = .935 / border(sin, cos);
            int x = (int) Math.round(far * sin), z = (int) Math.round(far * cos);
            int h = WildCanvas.LOW + (int) ((climbs(angle) - 6 - WildCanvas.LOW) * random(i, 2, seed + 8));
            boolean side = Math.abs(sin) > Math.abs(cos);
            String facing = side ? sin > 0 ? "west" : "east" : cos > 0 ? "north" : "south";
            c.add(x, h, z, "end_rod[facing=" + facing + "]");
        }
    }

    // ---------------------------------------------------------------- the floor

    private void floor() {
        for (int x = -27; x <= 27; x++)
            for (int z = -27; z <= 27; z++) {
                double out = RUINS.wall(x, z);
                double rim = RIM + 1.7 * noise(x, z, 3, seed + 10);
                if (out > rim) continue;
                double r = Math.hypot(x, z) / 24;
                double deep = 2 + 11 * Math.pow(Math.max(0, 1 - r), .7) + 5 * noise(x, z, 4, seed + 11);
                for (int h = -(int) deep; h < 0; h++) c.set(x, h, z, rock(x, h, z));
                c.set(x, 0, z, out > 0 ? out > .9 && random(x, z, seed + 12) < .4 ? "end_stone" : DARK : tile(x, z));
            }
    }

    private String rock(int x, int h, int z) {
        double vein = noise(x + .7 * h, z - .5 * h, 5, seed + 13);
        return h == -1 ? DARK : vein > .74 ? CRYSTAL : vein > .5 ? "blackstone" : vein > .32 ? "obsidian" : "end_stone";
    }

    /** The sun that the moon has covered, in the middle of a compass with eight points; the tips of the star are paler. */
    private String tile(int x, int z) {
        double far = Math.hypot(x, z), in = -RUINS.wall(x, z), worn = random(x, z, seed + 14);
        if (far < 3.7) return NIGHT;
        if (far < 5.1) return far > 4.3 && worn < .3 ? "gold_block" : WHITE;
        if (in < 1) return LILAC;
        String ray = ray(x, z);
        if (ray != null) return worn < .03 ? "calcite" : ray;
        if (far > 12.6 && far < 13.7) return CRYSTAL;
        // Beyond the eight sides of the middle the points begin.
        if (Math.max(Math.max(Math.abs(x), Math.abs(z)), (Math.abs(x) + Math.abs(z)) / Math.sqrt(2)) > 16.2)
            return worn < .08 ? "end_stone" : PALE;
        if (worn < .025) return "cobbled_deepslate";
        double tone = noise(x, z, 5, seed + 15) + .16 * Math.floorMod(Math.floorDiv(x, 2) + Math.floorDiv(z, 2), 2);
        return tone > .66 ? "polished_diorite" : tone > .4 ? "smooth_stone" : "polished_andesite";
    }

    /** The long points of the compass look at the braziers and at the way in, the short ones between them. */
    private static String ray(int x, int z) {
        for (int i = 0; i < 8; i++) {
            // First the four long ones: they lie on top.
            double way = i < 4 ? i * Math.PI / 2 : (i - 4 + .5) * Math.PI / 2, tip = i < 4 ? 16.4 : 11.6;
            double along = x * Math.sin(way) + z * Math.cos(way), aside = x * Math.cos(way) - z * Math.sin(way);
            if (along < 0 || Math.abs(aside) > 3.1 * (1 - along / tip) + .3) continue;
            return aside > 0 ? LILAC : WHITE;
        }
        return null;
    }

    /** What is left of the road on which the party has come: slabs that hang one behind the other. */
    private void way() {
        for (int z = 21; z <= 41; z++)
            for (int x = -4; x <= 4; x++) {
                if (RUINS.wall(x, z) <= RIM) continue;
                double hole = noise(x, z, 3.4, seed + 16) + .05 * Math.abs(x);
                if (hole > .62) continue;
                int sag = (int) Math.round(1.6 * noise(x, z, 5, seed + 17));
                c.set(x, -sag, z, Math.abs(x) == 4 ? LILAC : random(x, z, seed + 18) < .2 ? "end_stone" : PALE);
                if (hole < .5) c.set(x, -sag - 1, z, "end_stone");
            }
        for (int side = -1; side <= 1; side += 2) column(side * 6, 25, side > 0 ? 9 : 6, 40 + side);
    }

    // ---------------------------------------------------------------- what still stands

    /** A column three blocks thick, broken off somewhere. */
    private void column(int mx, int mz, int high, int salt) {
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                boolean corner = dx != 0 && dz != 0;
                c.fill(-3, 0, mx + dx, mz + dz, DARK);
                c.set(mx + dx, 1, mz + dz, WHITE);
                if (corner) continue;
                int top = high + (int) Math.round(2.2 * random(mx + dx, mz + dz, seed + salt)) - 1;
                c.fill(2, top, mx + dx, mz + dz, SHAFT);
            }
        c.set(mx, high + 2, mz, CRYSTAL);
        c.set(mx, high + 3, mz, "amethyst_cluster[facing=up]");
    }

    private void columns() {
        for (int i = 0; i < 8; i++) {
            double way = (i + .5) * Math.PI / 4;
            int x = (int) Math.round(COLUMNS * Math.sin(way)), z = (int) Math.round(COLUMNS * Math.cos(way));
            // The nearer to the crescent the more is left of them.
            column(x, z, 4 + (int) (6 * random(i, 9, seed + 19)) + (z < 0 ? 4 : 0), 20 + i);
        }
    }

    /** It lies on its back on a rock behind the northern point. */
    private void crescent() {
        islet(0, CRESCENT, 0, 9, 21);
        for (int x = -14; x <= 14; x++)
            for (int h = 0; h <= 24; h++) {
                double outer = Math.hypot(x, h - OUTER_AT), inner = Math.hypot(x, h - INNER_AT);
                if (outer > OUTER || inner < INNER) continue;
                double thick = Math.min(OUTER - outer, inner - INNER);
                for (int dz = -2; dz <= 2; dz++) {
                    // Its edges are sharper than its middle.
                    if (Math.abs(dz) > .7 + thick * .9) continue;
                    double worn = noise(x * 1.3, h * 1.3 + dz, 3, seed + 22);
                    boolean rune = dz == 2 && thick > 1.2 && Math.floorMod(x, 4) == 0 && thick < 2.6;
                    c.set(x, h, CRESCENT + dz, rune ? CRYSTAL : worn > .7 ? "calcite" : worn > .3 ? WHITE : BRICKS);
                }
            }
    }

    /** Rocks that drift in the gap, with something of the temple on each. */
    private void islets() {
        int[][] at = {
            {32, -9, -1, 6, 8},
            {30, 15, -7, 5, 0},
            {-32, 3, 1, 6, 6},
            {-27, -23, -4, 5, 9},
            {25, -27, -5, 5, 5},
            {-29, 24, -8, 5, 4},
            {21, 32, -5, 4, 0},
            {-15, 34, -10, 4, 3}
        };
        for (int i = 0; i < at.length; i++) {
            int x = at[i][0], z = at[i][1], top = at[i][2], high = at[i][4];
            islet(x, z, top, at[i][3], 30 + i);
            if (high > 0) ruin(x, z, top, high, 50 + i);
            for (int k = 0; k < 4; k++) {
                int px = x + (int) Math.round(6 * random(k, i, seed + 23)) - 3;
                int pz = z + (int) Math.round(6 * random(i, k, seed + 24)) - 3;
                if (c.get(px, top, pz).equals("end_stone")) chorus(px, top, pz, 2 + k % 3);
            }
        }
        // Small ones higher up, where nothing can stand.
        int[][] crumbs = {
            {17, 13, -29}, {-19, 16, -28}, {28, 11, 4}, {-30, 14, -7}, {29, 17, -20}, {-26, 9, 17}, {26, 8, 25}
        };
        for (int i = 0; i < crumbs.length; i++) islet(crumbs[i][0], crumbs[i][2], crumbs[i][1], 2, 60 + i);
    }

    private void islet(int mx, int mz, int top, int size, int salt) {
        for (int x = mx - size - 1; x <= mx + size + 1; x++)
            for (int z = mz - size - 1; z <= mz + size + 1; z++) {
                double r = Math.hypot(x - mx, z - mz) / (size + 1 - 1.8 * noise(x, z, 2.5, seed + salt));
                if (r > 1) continue;
                int deep = (int) (1 + 1.6 * size * Math.pow(1 - r, .8));
                for (int h = top - deep; h < top; h++) c.set(x, h, z, rock(x, h, z));
                c.set(x, top, z, random(x, z, seed + salt) < .2 ? "obsidian" : "end_stone");
            }
    }

    /** Two columns, and what is left of the arch between them. */
    private void ruin(int x, int z, int top, int high, int salt) {
        for (int side = -1; side <= 1; side += 2) {
            int left = side < 0 ? high : (int) (high * (.4 + .6 * random(x, z, seed + salt)));
            c.set(x + side * 2, top + 1, z, WHITE);
            c.fill(top + 2, top + left, x + side * 2, z, SHAFT);
            if (left == high || side < 0) c.set(x + side * 2, top + high + 1, z, WHITE);
        }
        c.fill(top + high + 1, top + high + 1, x - 1, z, BRICKS);
        c.set(x, top + high + 1, z, BRICKS);
    }

    private void chorus(int x, int top, int z, int high) {
        for (int h = top + 1; h <= top + high; h++) {
            boolean last = h == top + high;
            c.add(
                    x,
                    h,
                    z,
                    last
                            ? "chorus_flower[age=5]"
                            : "chorus_plant[down=true,east=false,north=false,south=false,up=true,west=false]");
        }
    }

    /** A bowl on a foot; nothing burns in it until somebody brings the flame. */
    private void brazier(int mx, int mz) {
        String[] sides = {"east", "west", "south", "north"};
        int[][] steps = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        c.fill(1, 2, mx, mz, "chiseled_polished_blackstone");
        c.set(mx, 3, mz, "gilded_blackstone");
        for (int i = 0; i < 4; i++) {
            int x = mx + steps[i][0], z = mz + steps[i][1];
            c.set(x, 1, z, "polished_blackstone_brick_stairs[facing=" + sides[i] + "]");
            c.set(x, 3, z, "polished_blackstone_brick_stairs[facing=" + sides[i] + ",half=top]");
        }
    }

    // ---------------------------------------------------------------- what nobody sees

    private void edge() {
        for (int x = -24; x <= 24; x++)
            for (int z = -24; z <= 24; z++) {
                if (RUINS.wall(x, z) <= 0) continue;
                boolean next = false;
                for (int dx = -1; dx <= 1; dx++)
                    for (int dz = -1; dz <= 1; dz++) next |= RUINS.wall(x + dx, z + dz) <= 0;
                if (next) for (int h = 1; h <= WALL; h++) c.add(x, h, z, "barrier");
            }
    }

    private void light() {
        for (int x = -20; x <= 20; x += 4)
            for (int z = -20; z <= 20; z += 4) if (RUINS.edge(x, z) < -.6) c.add(x, 3, z, "light[level=14]");
        for (int x = -36; x <= 36; x += 6)
            for (int z = -42; z <= 42; z += 6) {
                if (RUINS.wall(x, z) < 1) continue;
                for (int h = -14; h <= 28; h += 7) c.add(x, h, z, "light[level=9]");
            }
        for (int x = -12; x <= 12; x += 4) c.add(x, 4 + Math.abs(x), CRESCENT + 5, "light[level=13]");
    }
}
