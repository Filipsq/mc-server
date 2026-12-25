package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.SUMMIT;
import static pl.mchosting.server.legendy.Wilds.noise;
import static pl.mchosting.server.legendy.Wilds.random;

/**
 * Builds the lair of Veyra: the round summit of a flying island in the eye of a storm. It was a temple once, so its floor
 * is a rune of copper in old stone, and broken columns with rods for the lightning stand along the rim. All round it the
 * clouds tower, and far below there is a sea of them.
 */
final class SummitLair {
    /** Height of the invisible wall along the rim: nobody falls, but she reaches over. */
    private static final int WALL = 8;
    /** The mean height of the sea of clouds. */
    private static final int SEA = -17;
    /** The columns stand between the places where she alights: one to the right of each. */
    static final int PLACES = 8;

    private final WildCanvas c = new WildCanvas();
    private final int seed;

    private SummitLair(int level) {
        seed = level * 100 + 31;
    }

    static WildCanvas build(int level) {
        SummitLair b = new SummitLair(level);
        b.sea();
        b.clouds();
        b.island();
        b.columns();
        b.islets();
        b.edge();
        b.light();
        return b.c;
    }

    // ---------------------------------------------------------------- the clouds

    /** White as a rule; a little grey only far below, where the light does not get. */
    private String cloud(int x, int h, int z, double light) {
        double tone = light + .5 * (noise(x + h, z - h, 7, seed + 3) - .5);
        return tone > .05
                ? "snow_block"
                : tone > -.7 ? "white_wool" : tone > -1.1 ? "white_concrete" : "light_gray_wool";
    }

    /** 1 along the border of the room, less inside it: a square with very round corners. */
    private static double border(double x, double z) {
        return Math.pow(
                Math.pow(Math.abs(x) / WildCanvas.HALF_X, 5) + Math.pow(Math.abs(z) / WildCanvas.HALF_Z, 5), .2);
    }

    /** How high the sea of clouds climbs at its shore: over the rooms in the north and south, and to the horizon. */
    private double shore(double x, double z) {
        double angle = Math.atan2(x, z), north = Math.max(0, -Math.cos(angle)), south = Math.max(0, Math.cos(angle));
        return 17 + 4 * north * north + 2 * south * south;
    }

    private void sea() {
        for (int x = -WildCanvas.HALF_X; x < WildCanvas.HALF_X; x++)
            for (int z = -WildCanvas.HALF_Z; z < WildCanvas.HALF_Z; z++) {
                double hills = .6 * noise(x, z, 12, seed + 1) + .4 * noise(x, z, 6, seed + 2);
                double out = Math.clamp((Math.hypot(x, z) - 30) / 13, 0, 1);
                double high = SEA + 8 * (hills - .5) + shore(x, z) * out * (2 - out) * (.8 + .4 * hills);
                int top = (int) Math.round(high);
                for (int h = Math.max(WildCanvas.LOW, top - 4); h <= top; h++)
                    c.set(x, h, z, cloud(x, h, z, h == top ? .6 : -.2));
            }
    }

    /** Single clouds, flat below and round above, some of them over others. */
    private void clouds() {
        // Where on the border, how high their flat side is and how wide they are. The north is nearly shut.
        double[][] at = {
            {2.62, 5, 17},
            {3.05, 6, 19},
            {3.5, 4, 18},
            {3.9, 7, 15},
            {2.2, 10, 11},
            {4.35, 4, 13},
            {4.95, 8, 12},
            {5.55, 5, 15},
            {.05, 4, 17},
            {.62, 7, 14},
            {1.15, 4, 12},
            {1.7, 9, 13},
            {3.25, 14, 11}
        };
        for (int i = 0; i < at.length; i++) {
            double angle = at[i][0], size = at[i][2], sin = Math.sin(angle), cos = Math.cos(angle);
            double far = .93 / border(sin, cos);
            for (int k = -2; k <= 2; k++) {
                double r = size * (.36 - .075 * Math.abs(k) + .06 * random(i, k, seed + 5)), along = k * size * .27;
                double in = 1.6 * (random(k, i, seed + 6) - .5);
                puff((far + in) * sin + along * cos, at[i][1], (far + in) * cos - along * sin, r);
            }
        }
    }

    /** The upper half of a ball. */
    private void puff(double mx, double base, double mz, double size) {
        for (int x = (int) (mx - size - 1); x <= mx + size + 1; x++)
            for (int z = (int) (mz - size - 1); z <= mz + size + 1; z++)
                for (int h = (int) base; h <= base + size * 1.25; h++)
                    if (Math.hypot(Math.hypot(x - mx, z - mz), (h - base) / 1.2) <= size)
                        c.set(x, h, z, cloud(x, h, z, (h - base) / size - .15));
    }

    // ---------------------------------------------------------------- the island

    /** Where the ground ends: a little beyond the wall nobody sees, ragged. */
    private double rim(double x, double z) {
        return SUMMIT.side + 1.5 + 2.4 * noise(x, z, 4, seed + 10);
    }

    private void island() {
        for (int x = -26; x <= 26; x++)
            for (int z = -26; z <= 26; z++) {
                double r = Math.hypot(x, z), rim = rim(x, z);
                if (r > rim) continue;
                // It hangs there like a tooth that somebody has pulled.
                double deep = 3 + 15 * Math.pow(1 - r / rim, .62) + 4.5 * noise(x, z, 5, seed + 11);
                for (int h = -Math.min((int) deep, 21); h < 0; h++) c.set(x, h, z, rock(x, h, z));
                c.set(x, 0, z, ground(x, z, r));
            }
    }

    private String rock(int x, int h, int z) {
        int layer = (int) Math.floor((h + 3.2 * noise(x, z, 9, seed + 12)) / 2.4);
        if (random(x * 3 + h, z * 5 - h, seed + 13) < .05) return "waxed_oxidized_copper";
        return switch (Math.floorMod(layer, 5)) {
            case 0 -> "calcite";
            case 1 -> "andesite";
            case 3 -> "tuff";
            default -> "stone";
        };
    }

    /** A rune: two rings of copper, eight rays, and a bolt of gold in its middle. Grass has grown in from the rim. */
    private String ground(int x, int z, double r) {
        double green = noise(x, z, 5, seed + 14) + .10 * random(x, z, seed + 15);
        if (r > SUMMIT.side - .5 || r + 7 * green > 21.5) return green > .5 ? "moss_block" : "grass_block";
        if (bolt(x, z)) return "gold_block";
        double ray = Math.abs(Math.IEEEremainder(Math.atan2(x, z), 2 * Math.PI / PLACES)) * r;
        boolean copper = r > 3.6 && r < 4.7 || r > 10.4 && r < 11.5 || r > 4 && r < 16.5 && ray < .55;
        double worn = random(x, z, seed + 16);
        if (copper) return worn < .14 ? "waxed_weathered_cut_copper" : "waxed_oxidized_cut_copper";
        if (r < 3.7) return "chiseled_quartz_block";
        double tile = noise(x, z, 3, seed + 17);
        if (worn < .05) return "moss_block";
        return tile > .66 ? "calcite" : tile > .40 ? "smooth_quartz" : tile > .2 ? "polished_diorite" : "smooth_stone";
    }

    private static boolean bolt(int x, int z) {
        return x == 1 && z == -2
                || x == 0 && z == -1
                || x >= -1 && x <= 1 && z == 0
                || x == 0 && z == 1
                || x == -1 && z == 2;
    }

    /** What is left of the temple: eight columns, each broken at another height. */
    private void columns() {
        for (int i = 0; i < PLACES; i++) {
            double angle = (i + .5) * 2 * Math.PI / PLACES;
            int x = (int) Math.round(22.6 * Math.sin(angle)), z = (int) Math.round(22.6 * Math.cos(angle));
            int high = 3 + (int) (4 * random(i, 5, seed + 18));
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) {
                    c.fill(-3, 0, x + dx, z + dz, "quartz_bricks");
                    if (SUMMIT.edge(x + dx, z + dz) > 0) c.set(x + dx, 1, z + dz, "smooth_quartz");
                }
            c.fill(2, high, x, z, "quartz_pillar[axis=y]");
            c.set(x, high + 1, z, "waxed_oxidized_chiseled_copper");
            c.set(x, high + 2, z, "waxed_oxidized_lightning_rod[facing=up]");
        }
    }

    /** Smaller pieces of the same mountain hang in the gap, lower than she flies. */
    private void islets() {
        int[][] at = {
            {-30, 8, -7, 4}, {29, -10, -9, 5}, {-17, 31, -10, 4}, {20, 28, -6, 3}, {-26, -22, -11, 5}, {8, -33, -8, 4}
        };
        for (int i = 0; i < at.length; i++) {
            int mx = at[i][0], mz = at[i][1], top = at[i][2], size = at[i][3];
            for (int x = mx - size; x <= mx + size; x++)
                for (int z = mz - size; z <= mz + size; z++) {
                    double r = Math.hypot(x - mx, z - mz) / (size + .6 - 1.4 * noise(x, z, 2, seed + 20 + i));
                    if (r > 1) continue;
                    int deep = (int) (1 + 1.5 * size * Math.pow(1 - r, .8));
                    for (int h = top - deep; h < top; h++) c.set(x, h, z, rock(x, h, z));
                    c.set(x, top, z, random(x, z, seed + 19) < .3 ? "moss_block" : "grass_block");
                }
        }
    }

    // ---------------------------------------------------------------- what nobody sees

    private void edge() {
        for (int x = -23; x <= 23; x++)
            for (int z = -23; z <= 23; z++) {
                if (SUMMIT.inside(x, z)) {
                    c.fill(1, 14, x, z, WildCanvas.AIR);
                    continue;
                }
                boolean next = false;
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) next |= SUMMIT.inside(x + dx, z + dz);
                if (next) for (int h = 0; h <= WALL; h++) c.add(x, h, z, "barrier");
            }
    }

    private void light() {
        for (int x = -20; x <= 20; x += 4)
            for (int z = -20; z <= 20; z += 4) if (SUMMIT.inside(x, z)) c.add(x, 3, z, "light[level=15]");
        // Enough for the clouds to be seen by night, too.
        for (int x = -36; x <= 36; x += 6)
            for (int z = -42; z <= 42; z += 6) {
                if (Math.hypot(x, z) < 25) continue;
                for (int h = SEA + 4; h <= 26; h += 7) c.add(x, h, z, "light[level=9]");
            }
    }
}
