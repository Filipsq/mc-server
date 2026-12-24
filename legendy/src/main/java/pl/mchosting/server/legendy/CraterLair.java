package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.CRATER;
import static pl.mchosting.server.legendy.Wilds.noise;
import static pl.mchosting.server.legendy.Wilds.random;

/**
 * Builds the lair of Kragor: a horseshoe of basalt inside a crater, round a bay of the lake of lava he stands in. All of
 * it grew in columns, like organ pipes. Falls of lava light the wall behind him, so the dark giant stands out against
 * them.
 */
final class CraterLair {
    /** The surface of the lava lies in this layer, two blocks under the ground. */
    static final int LAVA = -2;

    private static final int BOTTOM = -8;
    /** Height of the invisible wall along the edge: nobody falls in, but his arms reach over. */
    private static final int WALL = 8;
    /** Blocks from one column of basalt to the next, on the ground and in the walls. */
    private static final double TILE = 4.4, PIPE = 3.3;

    /** The falls: where across, how wide to either side, and from how high. The giant stands before the middle ones. */
    private static final int[][] FALLS = {
        {0, 5, 41}, {-10, 2, 35}, {9, 2, 37}, {-16, 2, 39}, {15, 3, 33}, {-25, 2, 27}, {25, 2, 30}
    };

    private final WildCanvas c = new WildCanvas();
    private final int seed;

    private CraterLair(int level) {
        seed = level * 100 + 53;
    }

    static WildCanvas build(int level) {
        CraterLair b = new CraterLair(level);
        b.land();
        b.falls();
        b.islets();
        b.clear();
        b.gate();
        b.edge();
        b.light();
        return b.c;
    }

    /** The column a spot belongs to: its middle, a number of its own, and how far the border to the next one is. */
    private record Pipe(double x, double z, int id, double border) {}

    private static Pipe pipe(double x, double z, double size, int seed) {
        int i = (int) Math.floor(x / size), j = (int) Math.floor(z / size);
        double first = Double.MAX_VALUE, second = Double.MAX_VALUE, px = 0, pz = 0;
        int id = 0;
        for (int a = i - 1; a <= i + 1; a++)
            for (int b = j - 1; b <= j + 1; b++) {
                // Every other row is shifted by half a column: they are as good as hexagons.
                double shift = Math.floorMod(b, 2) * .5;
                double mx = (a + shift + .5 + .36 * (random(a, b, seed) - .5)) * size;
                double mz = (b + .5 + .36 * (random(b, a, seed + 1) - .5)) * size;
                double far = Math.hypot(x - mx, z - mz);
                if (far < first) {
                    second = first;
                    first = far;
                    px = mx;
                    pz = mz;
                    id = a * 4099 + b;
                } else if (far < second) second = far;
            }
        return new Pipe(px, pz, id, second - first);
    }

    /** How far a spot is inside the hollow of the crater behind him: 1 in its middle, 0 at its walls. */
    private static double hollow(double x, double z) {
        return 1 - Math.pow(Math.pow(Math.abs(x) / 32, 2.6) + Math.pow(Math.abs(z + 24) / 18, 2.6), 1 / 2.6);
    }

    private boolean lake(int x, int z) {
        if (CRATER.inside(x, z)) return false;
        return Math.hypot(x, z - CRATER.north) < Lair.BAY + .5
                || z < CRATER.north && hollow(x, z) + .10 * (noise(x, z, 5, seed + 2) - .5) > 0;
    }

    private void land() {
        for (int x = -WildCanvas.HALF_X; x < WildCanvas.HALF_X; x++)
            for (int z = -WildCanvas.HALF_Z; z < WildCanvas.HALF_Z; z++) {
                if (lake(x, z)) {
                    c.fill(BOTTOM, BOTTOM + 1, x, z, "magma_block");
                    c.fill(BOTTOM + 2, LAVA, x, z, "lava");
                } else if (CRATER.inside(x, z)) {
                    for (int h = BOTTOM; h < 0; h++) c.set(x, h, z, rock(x, h, z));
                    c.set(x, 0, z, ground(x, z));
                } else {
                    Pipe pipe = pipe(x, z, PIPE, seed);
                    int top = height(pipe);
                    for (int h = BOTTOM; h <= top; h++) c.set(x, h, z, wall(pipe, x, h, z, top));
                }
            }
    }

    /** One height for the whole column: that is what makes it one. */
    private int height(Pipe pipe) {
        double x = pipe.x, z = pipe.z, hills = .6 * noise(x, z, 12, seed + 3) + .4 * noise(x, z, 6, seed + 4);
        double h;
        if (z < CRATER.north - 1) {
            double back = Math.clamp((-z - 20) / 20.0, 0, 1), deep = Math.clamp(-hollow(x, z) * 5, 0, 1);
            h = 9 + 9 * deep + 17 * back + 9 * hills;
        } else {
            double d = Math.max(0, CRATER.edge(x, z)), climb = Math.min(1, d / 13);
            h = 3 + climb * (24 - 8 * Math.clamp(z / 20, 0, 1)) * (.45 + hills);
        }
        return Math.clamp((int) (h + 5 * random(pipe.id, 7, seed + 5) - 1), 3, 45);
    }

    private String wall(Pipe pipe, int x, int h, int z, int top) {
        double kind = random(pipe.id, 11, seed + 6);
        // Some are still hot at the top, and here and there fire shows between two of them.
        if (h == top && kind > .95) return "magma_block";
        if (pipe.border < .45 && noise(x + z, h * .5, 5, seed + 7) > .84) return "magma_block";
        if (h == top) return kind < .5 ? "smooth_basalt" : "blackstone";
        return pillar(kind);
    }

    private static String pillar(double kind) {
        return kind < .42
                ? "basalt[axis=y]"
                : kind < .66 ? "polished_basalt[axis=y]" : kind < .84 ? "blackstone" : "deepslate[axis=y]";
    }

    private String rock(int x, int h, int z) {
        return pillar(random(pipe(x, z, TILE, seed + 20).id, 11, seed + 6));
    }

    /** The heads of the columns, worn flat. Close to the bay the seams between them glow. */
    private String ground(int x, int z) {
        Pipe pipe = pipe(x, z, TILE, seed + 20);
        double bay = Math.hypot(x, z - CRATER.north) - Lair.BAY, kind = random(pipe.id, 11, seed + 21);
        if (pipe.border < .8) {
            double heat = noise(x, z, 4, seed + 22) + .5 * Math.clamp(1 - bay / 7, 0, 1);
            return heat > .87 ? "magma_block" : "blackstone";
        }
        return kind < .55 ? "smooth_basalt" : kind < .85 ? "deepslate[axis=y]" : "tuff";
    }

    /** Lava comes down the walls: a broad fall behind him and a thin one on either side. */
    private void falls() {
        for (int i = 0; i < FALLS.length; i++) {
            int middle = FALLS[i][0], half = FALLS[i][1], high = FALLS[i][2];
            for (int x = middle - half; x <= middle + half; x++) {
                // The face of the wall: the last block of the lake going north.
                int z = -WildCanvas.HALF_Z;
                while (z < CRATER.north && !lake(x, z)) z++;
                int ragged = (int) (3 * random(x, i, seed + 30));
                boolean stream = Math.abs(x - middle) < half || random(x, i, seed + 31) < .5;
                if (!stream || z >= CRATER.north) continue;
                for (int h = LAVA + 1; h <= high - ragged; h++) c.set(x, h, z, "lava[level=8]");
                // It has washed a bed into the rock, and falls over a lip of it.
                for (int h = LAVA; h <= high + 3; h++) {
                    c.set(x, h, z - 1, h > high - ragged ? "blackstone" : "magma_block");
                    c.set(x, h, z - 2, "blackstone");
                }
            }
        }
    }

    /** Broken columns look out of the lake on both sides of him. */
    private void islets() {
        int[][] at = {
            {-16, -20, 7},
            {-21, -26, 11},
            {17, -22, 9},
            {23, -28, 14},
            {-13, -34, 12},
            {14, -36, 15},
            {-27, -20, 6},
            {26, -18, 5}
        };
        for (int i = 0; i < at.length; i++) {
            int mx = at[i][0], mz = at[i][1], high = at[i][2];
            for (int x = mx - 4; x <= mx + 4; x++)
                for (int z = mz - 4; z <= mz + 4; z++) {
                    Pipe pipe = pipe(x, z, PIPE, seed);
                    double far = Math.hypot(pipe.x - mx, pipe.z - mz);
                    if (far > 3.2 || !lake(x, z) || Math.hypot(x, z - CRATER.north) < Lair.BAY + 1) continue;
                    int top = (int) (high - 2.2 * far + 3 * random(pipe.id, 7, seed + 40));
                    for (int h = BOTTOM; h <= top; h++) c.set(x, h, z, wall(pipe, x, h, z, top));
                }
        }
    }

    /** The way in: a passage between two pairs of old columns, dark but for the embers at its end. */
    private void gate() {
        int south = (int) CRATER.south;
        for (int z = south; z <= south + 9; z++)
            for (int x = -3; x <= 3; x++) {
                if (CRATER.inside(x, z)) continue;
                c.set(x, 0, z, Math.abs(x) == 3 ? "blackstone" : "smooth_basalt");
                int high = 6 - Math.max(0, Math.abs(x) - 1);
                for (int h = 1; h <= high; h++) c.set(x, h, z, WildCanvas.AIR);
                if (z == south + 9)
                    for (int h = 0; h <= high; h++) c.set(x, h, z, h < 2 ? "magma_block" : "blackstone");
                if (z == south + 1) for (int h = 1; h <= high; h++) c.set(x, h, z, "barrier");
            }
        for (int side = -1; side <= 1; side += 2)
            for (int i = 0; i < 2; i++) {
                int x = side * (5 + 2 * i), z = south + i, high = 10 - 3 * i;
                for (int dx = 0; dx < 2; dx++)
                    for (int dz = 0; dz < 2; dz++) {
                        if (CRATER.edge(x + dx, z + dz) < .5) continue;
                        c.fill(1, high, x + dx, z + dz, "polished_basalt[axis=y]");
                        c.set(x + dx, high + 1, z + dz, "magma_block");
                    }
            }
    }

    /** Nothing may stand on the ground people fight on. */
    private void clear() {
        for (int x = -22; x <= 22; x++)
            for (int z = -15; z <= 20; z++) if (CRATER.inside(x, z)) c.fill(1, 14, x, z, WildCanvas.AIR);
    }

    private void edge() {
        for (int x = -23; x <= 23; x++)
            for (int z = -16; z <= 20; z++) {
                if (CRATER.inside(x, z) || !lake(x, z)) continue;
                boolean next = false;
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) next |= CRATER.inside(x + dx, z + dz);
                if (next) for (int h = 0; h <= WALL; h++) c.add(x, h, z, "barrier");
            }
    }

    private void light() {
        for (int x = -20; x <= 20; x += 4)
            for (int z = -14; z <= 18; z += 4) if (CRATER.inside(x, z)) c.add(x, 3, z, "light[level=15]");
        for (int x = -36; x <= 36; x += 6)
            for (int z = -40; z <= 40; z += 6)
                if (!lake(x, z) && CRATER.edge(x, z) > 2) c.add(x, c.top(x, z) + 2, z, "light[level=12]");
    }
}
