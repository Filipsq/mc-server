package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.SHELF;
import static pl.mchosting.server.legendy.Wilds.noise;
import static pl.mchosting.server.legendy.Wilds.random;

/**
 * Builds the lair of Skeld: a shelf of old ice between two cliffs, scarred by claws, and beyond its edge an abyss with
 * a frozen waterfall in the dark wall behind it. The dragon is pale and the wall is dark, so he stands out against it.
 */
final class FrostLair {
    /** The lowest layer of the abyss. */
    private static final int BOTTOM = WildCanvas.LOW;
    /** Height of the invisible wall along the edge: nobody falls, but the dragon reaches over. */
    private static final int WALL = 8;

    private final WildCanvas c = new WildCanvas();
    private final int seed;

    private FrostLair(int level) {
        seed = level * 100 + 97;
    }

    static WildCanvas build(int level) {
        FrostLair b = new FrostLair(level);
        b.land();
        b.waterfall();
        b.bones();
        b.spires();
        b.edge();
        b.light();
        return b.c;
    }

    /** How far a spot is inside the hollow of the abyss: 1 at its middle, 0 at its walls, negative in the rock. */
    private static double hollow(double x, double z) {
        return 1 - Math.pow(Math.pow(Math.abs(x) / 35, 3) + Math.pow(Math.abs(z + 25) / 17.5, 3), 1 / 3.0);
    }

    private boolean shelf(int x, int z) {
        double lip = 1.6 * noise(x, z, 3, seed + 1);
        return z > SHELF.north - lip && SHELF.edge(x, z) <= 0 || SHELF.inside(x, z);
    }

    private boolean abyss(int x, int z) {
        return z < SHELF.north && hollow(x, z) + .05 * (noise(x, z, 5, seed + 2) - .5) > 0;
    }

    private void land() {
        for (int x = -WildCanvas.HALF_X; x < WildCanvas.HALF_X; x++)
            for (int z = -WildCanvas.HALF_Z; z < WildCanvas.HALF_Z; z++) {
                boolean shelf = shelf(x, z);
                if (!shelf && abyss(x, z)) {
                    boolean glow = noise(x, z, 6, seed + 3) > .62;
                    c.set(x, BOTTOM, z, glow ? "sea_lantern" : "blue_ice");
                    c.set(x, BOTTOM + 1, z, glow ? "light_blue_stained_glass" : "packed_ice");
                    continue;
                }
                int low = near(x, z) ? BOTTOM : WildBuilder.FLOOR;
                if (shelf) {
                    for (int h = low; h < 0; h++) c.set(x, h, z, wall(x, h, z));
                    c.set(x, 0, z, ground(x, z));
                    continue;
                }
                int top = height(x, z);
                for (int h = low; h <= top; h++) c.set(x, h, z, wall(x, h, z));
                if (z > -38 || top < 24) c.set(x, top, z, "snow_block");
            }
    }

    /** Whether the abyss is so close that this column shows its side down there. */
    private boolean near(int x, int z) {
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) if (abyss(x + dx, z + dz)) return true;
        return false;
    }

    private int height(int x, int z) {
        double hills = .65 * noise(x, z, 11, seed + 4) + .35 * noise(x, z, 5, seed + 5);
        double h;
        if (z < SHELF.north) {
            // The wall behind the dragon goes up and up; the two shoulders of the abyss are lower.
            double back = Math.clamp((-z - 14) / 24.0, 0, 1);
            h = 13 + 24 * back + 9 * hills;
        } else {
            double d = Math.max(0, SHELF.edge(x, z) - 1.6 * noise(x, z, 6, seed + 6));
            double climb = Math.min(1, d / 11), south = Math.clamp(z / 20.0, 0, 1);
            h = 4 + climb * (17 - 6 * south) * (.5 + hills);
        }
        // Ledges: ice and rock break in steps.
        return Math.clamp((int) (3 * Math.floor(h / 3) + Math.min(3, 1.6 * (h - 3 * Math.floor(h / 3)))), 3, 45);
    }

    private String wall(int x, int h, int z) {
        double dark = Math.clamp((-z - 8) / 14.0, 0, 1);
        double streak = noise(x * 1.7 + z * .6, h * .55, 4, seed + 7);
        if (streak > .80) return h % 5 == 0 ? "blue_ice" : "packed_ice";
        if (random(x * 3 + h, z * 5 - h, seed + 8) < .04) return "andesite";
        int layer = (int) Math.floor((h + 3.5 * noise(x, z, 12, seed + 9)) / 2.6);
        if (random(x, z, seed + 10) < dark) return layer % 3 == 0 ? "blackstone" : "deepslate[axis=y]";
        return layer % 3 == 0 ? "packed_ice" : layer % 3 == 1 ? "stone" : "snow_block";
    }

    /** Trodden snow over ice. The dragon has dragged his claws over it, away from the edge. */
    private String ground(int x, int z) {
        double from = z - SHELF.north;
        for (int paw = -1; paw <= 1; paw += 2)
            for (int claw = -1; claw <= 1; claw++) {
                double line = paw * 9 + claw * 2.6 + paw * from * .22 + 1.2 * (noise(z, paw * 9, 5, seed + 11) - .5);
                if (Math.abs(x - line) < .55 && from < 15 - 3 * Math.abs(claw)) return "blue_ice";
            }
        double d = SHELF.edge(x, z);
        if (from < 1.6) return random(x, z, seed + 12) < .5 ? "blue_ice" : "packed_ice";
        double patch = .7 * noise(x, z, 8, seed + 13) + .3 * noise(x, z, 4, seed + 14);
        if (patch > .72) return "packed_ice";
        if (d > -2.4 && random(x, z, seed + 15) < .3) return "stone";
        return patch < .24 ? "calcite" : "snow_block";
    }

    /** A river that froze as it fell, lit from within. */
    private void waterfall() {
        for (int x = -9; x <= 9; x++)
            for (int z = -WildCanvas.HALF_Z; z <= -30; z++) {
                if (abyss(x, z) || !abyss(x, z + 1) && !abyss(x, z + 2)) continue;
                double wide = 6.4 + 1.8 * noise(x, z, 3, seed + 16);
                if (Math.abs(x) > wide) continue;
                for (int h = BOTTOM + 2; h <= 40; h++) {
                    if (c.air(x, h, z)) continue;
                    double run = noise(x * 1.8, h * .22, 3, seed + 17);
                    boolean front = abyss(x, z + 1);
                    c.set(
                            x,
                            h,
                            z,
                            !front
                                    ? run > .52 ? "sea_lantern" : "blue_ice"
                                    : run > .45 ? "light_blue_stained_glass" : run > .25 ? "packed_ice" : "blue_ice");
                }
            }
    }

    /** What is left of those who came before: ribs as big as houses, half sunk into the snow at both cliffs. */
    private void bones() {
        for (int side = -1; side <= 1; side += 2)
            for (int i = 0; i < 4; i++) {
                int z = -3 + i * 4 + (side > 0 ? 1 : 0);
                double tall = 8 - Math.abs(i - 1.3) * 1.4;
                for (double a = 0; a <= 1; a += .04) {
                    int x = (int) Math.round(side * (26.5 - 4.4 * Math.sin(a * 2.2)));
                    int h = (int) Math.round(1 + tall * a);
                    if (SHELF.edge(x, z) < .6) continue;
                    c.set(x, h + 2, z, a > .9 ? "bone_block[axis=x]" : "bone_block[axis=y]");
                }
            }
    }

    private void spires() {
        int[][] at = {{-25, -9, 15}, {25, -8, 17}, {-29, -15, 21}, {30, -14, 19}, {-20, 21, 9}, {21, 20, 10}, {0, 24, 8}
        };
        for (int i = 0; i < at.length; i++) {
            int x = at[i][0], z = at[i][1];
            int top = Math.max(1, c.top(x, z));
            WildFlora.spike(c, x, top, z, at[i][2], 2.4 + at[i][2] / 10.0, "packed_ice", "blue_ice", seed + 20 + i);
        }
        // Nothing may hang over the ground people fight on.
        for (int x = -22; x <= 22; x++)
            for (int z = -10; z <= 16; z++) if (SHELF.inside(x, z)) c.fill(1, 14, x, z, WildCanvas.AIR);
    }

    private void edge() {
        for (int x = -23; x <= 23; x++)
            for (int h = 1; h <= WALL; h++) c.add(x, h, (int) Math.floor(SHELF.north), "barrier");
    }

    private void light() {
        for (int x = -20; x <= 20; x += 4)
            for (int z = -9; z <= 15; z += 4) if (SHELF.inside(x, z)) c.add(x, 3, z, "light[level=15]");
        for (int x = -36; x <= 36; x += 6)
            for (int z = -40; z <= 40; z += 6) {
                if (SHELF.edge(x, z) < 2) continue;
                if (abyss(x, z)) for (int h = BOTTOM + 6; h <= 26; h += 8) c.add(x, h, z, "light[level=8]");
                else c.add(x, c.top(x, z) + 2, z, "light[level=10]");
            }
    }
}
