package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.CAVERN;
import static pl.mchosting.server.legendy.Wilds.noise;
import static pl.mchosting.server.legendy.Wilds.random;

/**
 * Builds the lair of the guardian of the geode: the inside of a geode as large as a hill. A slice of agate lies in its
 * middle like a table on one leg, with a chasm all around it. Out of the chasm grow crystals as thick as towers. The
 * vault is so clear that daylight falls through it, and in the north the shell is cracked and shows its layers.
 */
final class CavernLair {
    /** Height of the invisible wall round the table. */
    private static final int WALL = 9;
    /** The middle of the geode over the floor, and how far it reaches to the sides, up and down. */
    private static final double MIDDLE = 3, WIDE = 29.5, UP = 26, DOWN = 20;
    /** How thick its layers are, as shares of that: the crystals, the white one and the dark one. */
    private static final double CRYSTAL = 1.06, WHITE = 1.11, DARK = 1.2;
    /** From here on up it is as clear as glass, and into how many fields the vault is divided. */
    private static final int CLEAR = 17, FIELDS = 34;
    /** So far the table reaches; at its edge stand the crystals that throw his beams on. */
    private static final double TABLE = 23.4;
    /** The way out of the geode in the south leads over a bridge. */
    private static final int BRIDGE = 2;

    /** What a crystal is made of from its root to its point, and what glows inside. */
    private record Kind(String root, String body, String point, String core) {}

    private static final String ROSY = "pearlescent_froglight[axis=y]";

    private static final Kind AMETHYST = new Kind("amethyst_block", "amethyst_block", "purple_stained_glass", ROSY);
    private static final Kind VIOLET =
            new Kind("amethyst_block", "purple_stained_glass", "magenta_stained_glass", ROSY);
    private static final Kind MILKY = new Kind("calcite", "white_stained_glass", "white_stained_glass", "sea_lantern");
    private static final Kind BLUE =
            new Kind("amethyst_block", "light_blue_stained_glass", "white_stained_glass", "sea_lantern");
    private static final Kind PINK = new Kind("amethyst_block", "magenta_stained_glass", "pink_stained_glass", ROSY);

    private final WildCanvas c = new WildCanvas();
    private final int seed;

    private CavernLair(int level) {
        seed = level * 100 + 71;
    }

    /** How high the ceiling is over a spot of the floor. */
    static double ceiling(double x, double z) {
        return MIDDLE + UP * Math.sqrt(Math.max(0, 1 - (x * x + z * z) / (WIDE * WIDE)));
    }

    static WildCanvas build(int level) {
        CavernLair b = new CavernLair(level);
        b.shell();
        b.crack();
        b.table();
        b.pillars();
        b.crystals();
        b.druse();
        b.passage();
        b.clear();
        b.edge();
        b.light();
        return b.c;
    }

    // ---------------------------------------------------------------- the shell

    /** How far out a spot is: 1 where the crystals of the shell begin. */
    private double out(double x, double h, double z) {
        double up = (h - MIDDLE) / (h > MIDDLE ? UP : DOWN);
        double wave = noise(x + .7 * h, z - .6 * h, 9, seed + 1) - .5;
        return Math.sqrt((x * x + z * z) / (WIDE * WIDE) + up * up) + .06 * wave;
    }

    /** The middles of the fields of the vault, as directions from the middle of the geode. */
    private final double[][] fields = new double[FIELDS][];

    private void shell() {
        for (int i = 0; i < FIELDS; i++) {
            // As evenly as the seeds of a sunflower, and a little out of line.
            double up = 1 - .72 * (i + .5) / FIELDS, way = i * 2.39996 + .5 * random(i, 0, seed + 40);
            double flat = Math.sqrt(1 - up * up);
            fields[i] = new double[] {flat * Math.sin(way), up, flat * Math.cos(way)};
        }
        for (int x = -WildCanvas.HALF_X; x < WildCanvas.HALF_X; x++)
            for (int z = -WildCanvas.HALF_Z; z < WildCanvas.HALF_Z; z++)
                for (int h = WildCanvas.LOW; h <= WildCanvas.HIGH; h++) {
                    double out = out(x, h, z);
                    boolean clear = h > CLEAR + 5 * (noise(x, z, 7, seed + 41) - .5);
                    // Its inner side is as rough as a file.
                    if (out < 1 - (clear ? 0 : .045 * lump(x, h, z)) || out > (clear ? CRYSTAL : DARK)) continue;
                    c.set(x, h, z, clear ? pane(x, h, z) : rock(x, h, z, out));
                }
    }

    /** The vault: fields of clear crystal between ribs. */
    private String pane(int x, int h, int z) {
        double up = (h - MIDDLE) * WIDE / UP, all = Math.sqrt(x * x + up * up + z * z);
        double first = 0, second = 0;
        int field = 0;
        for (int i = 0; i < FIELDS; i++) {
            double near = (x * fields[i][0] + up * fields[i][1] + z * fields[i][2]) / all;
            if (near > first) {
                second = first;
                first = near;
                field = i;
            } else second = Math.max(second, near);
        }
        if (Math.acos(Math.min(1, second)) - Math.acos(Math.min(1, first)) < .045) return "amethyst_block";
        double kind = random(field, 1, seed + 42);
        return kind < .42
                ? "purple_stained_glass"
                : kind < .66
                        ? "magenta_stained_glass"
                        : kind < .84 ? "white_stained_glass" : "light_blue_stained_glass";
    }

    /** Broad steps, as if large crystals had grown together: 0, 1 or 2. */
    private double lump(int x, int h, int z) {
        double way = Math.atan2(x, z) * 9 + h * .11,
                step =
                        random(
                                Math.floorMod((int) Math.floor(way), 57),
                                Math.floorDiv(h + 3 * (int) Math.floor(way), 9),
                                seed + 2);
        return step < .5 ? 0 : step < .82 ? 1 : 2;
    }

    private String rock(int x, int h, int z, double out) {
        double kind = random(x, z + 57 * h, seed + 3);
        if (out < CRYSTAL) return kind < .06 ? "budding_amethyst" : "amethyst_block";
        if (out < WHITE) return kind < .2 ? "quartz_block" : "calcite";
        return kind < .3 ? "deepslate[axis=y]" : kind < .5 ? "tuff" : "smooth_basalt";
    }

    /** A gap in the shell in the north: one sees how thick it is, and other crystals shine in the dark behind it. */
    private void crack() {
        for (int x = -15; x <= 15; x++)
            for (int h = -21; h <= 23; h++)
                for (int z = -WildCanvas.HALF_Z; z <= -24; z++) {
                    double hollow = Math.sqrt(sq(x / 9.5) + sq((h - 1) / 17.0) + sq((z + 35) / 7.0));
                    if (hollow < 1 && out(x, h, z) > DARK) c.set(x, h, z, WildCanvas.AIR);
                    else if (hollow < 1.4 && c.air(x, h, z) && out(x, h, z) > DARK)
                        c.set(x, h, z, random(x + 31 * h, z, seed + 33) < .08 ? "crying_obsidian" : "obsidian");
                }
        for (int h = -14; h <= 15; h++) {
            double middle = 5 * (noise(h, 0, 9, seed + 4) - .5) + (h % 5 < 2 ? .6 : -.6);
            double wide = 5.4 * Math.sqrt(1 - sq((h - 1) / 15.5)) * (.8 + .4 * noise(h, 7, 3, seed + 5));
            for (int x = -9; x <= 9; x++)
                for (int z = -37; z <= -18; z++)
                    if (Math.abs(x - middle) < wide && out(x, h, z) > .9) c.set(x, h, z, WildCanvas.AIR);
        }
        crystal(-3, -13, -39, .25, 1, .1, 19, 1.8, BLUE);
        crystal(3, -13, -39, -.2, 1, .15, 25, 2, MILKY);
        crystal(-6, 4, -39, .9, .5, .25, 9, 1.1, PINK);
    }

    private static double sq(double way) {
        return way * way;
    }

    // ---------------------------------------------------------------- the table

    private void table() {
        for (int x = -24; x <= 24; x++)
            for (int z = -24; z <= 24; z++) {
                double far = Math.hypot(x, z), rough = noise(x, z, 4, seed + 6);
                if (far > TABLE + .8 * (rough - .5)) continue;
                c.set(x, 0, z, far > CAVERN.side ? rim(x, z) : floor(x, z));
                // It is thin at its edge, and in the middle it stands on a leg.
                double deep = 2 + 1.6 * rough + 26 * Math.pow(Math.max(0, 1 - far / 15), 1.7) + .16 * (TABLE - far);
                for (int h = 1; h <= deep && -h > WildCanvas.LOW; h++) {
                    double layer = (h + 2 * rough) % 5;
                    c.set(x, -h, z, layer < 1 ? "calcite" : layer < 2 ? "amethyst_block" : "smooth_basalt");
                }
            }
    }

    private String rim(int x, int z) {
        return random(x, z, seed + 7) < .3 ? "calcite" : "smooth_basalt";
    }

    /** The bands of a slice of agate, polished: dark ones, for what is red has to be seen on them, with fine light lines. */
    private String floor(int x, int z) {
        double wave = noise(x, z, 9, seed + 8) - .5, small = noise(x, z, 4, seed + 9) - .5;
        double far = Math.hypot(x, z) + 3.4 * wave + 1.1 * small;
        if (far < 2.2) return "amethyst_block";
        if (far < 3) return "calcite";
        if (far < 5.4) return "purple_concrete";
        double band = (far - 5.4) % 5.2;
        if (band < .75) return "calcite";
        if (band < 1.7) return "amethyst_block";
        if (band < 3) return "polished_deepslate";
        return band < 4.1 ? "smooth_basalt" : "deepslate_tiles";
    }

    // ---------------------------------------------------------------- crystals

    /**
     * A crystal with six sides and a point.
     *
     * @param dx which way it grows
     * @param length blocks from its foot to its point
     */
    private void crystal(
            double x, double h, double z, double dx, double dh, double dz, double length, double thick, Kind kind) {
        double all = Math.sqrt(dx * dx + dh * dh + dz * dz);
        dx /= all;
        dh /= all;
        dz /= all;
        // Two directions across it.
        double flat = Math.max(1e-6, Math.hypot(dx, dz)), ux = dz / flat, uz = -dx / flat;
        if (flat < 1e-3) {
            ux = 1;
            uz = 0;
        }
        double vx = dh * uz, vh = dz * ux - dx * uz, vz = -dh * ux;
        int far = (int) Math.ceil(thick + 1);
        int x0 = (int) Math.floor(Math.min(x, x + dx * length)) - far,
                x1 = (int) Math.ceil(Math.max(x, x + dx * length));
        int h0 = (int) Math.floor(Math.min(h, h + dh * length)) - far,
                h1 = (int) Math.ceil(Math.max(h, h + dh * length));
        int z0 = (int) Math.floor(Math.min(z, z + dz * length)) - far,
                z1 = (int) Math.ceil(Math.max(z, z + dz * length));
        for (int px = x0; px <= x1 + far; px++)
            for (int ph = h0; ph <= h1 + far; ph++)
                for (int pz = z0; pz <= z1 + far; pz++) {
                    double qx = px - x, qh = ph - h, qz = pz - z, along = qx * dx + qh * dh + qz * dz;
                    if (along < -1 || along > length) continue;
                    double u = qx * ux + qz * uz, v = qx * vx + qh * vh + qz * vz;
                    double turn = Math.atan2(u, v), side = Math.rint(turn / (Math.PI / 3)) * Math.PI / 3;
                    double off = Math.hypot(u, v) * Math.cos(turn - side);
                    double wide = thick * Math.min(1, (length - along) / (2.2 * thick));
                    if (off > Math.max(.45, wide)) continue;
                    if (off < wide - 1.15) c.set(px, ph, pz, kind.core);
                    else
                        c.set(
                                px,
                                ph,
                                pz,
                                along < .22 * length ? kind.root : along > .72 * length ? kind.point : kind.body);
                }
    }

    /** One that begins at the shell, so high and that way seen from the middle, 0 for south. */
    private void grows(double way, double h, double lift, double turn, double length, double thick, Kind kind) {
        double sin = Math.sin(Math.toRadians(way)), cos = Math.cos(Math.toRadians(way)), far = 20;
        while (far < 36 && out(far * sin, h, far * cos) < 1.02) far += .25;
        double in = Math.toRadians(way + 180 + turn);
        crystal(
                far * sin,
                h,
                far * cos,
                Math.sin(in) * Math.cos(Math.toRadians(lift)),
                Math.sin(Math.toRadians(lift)),
                Math.cos(in) * Math.cos(Math.toRadians(lift)),
                length,
                thick,
                kind);
    }

    /** Six as thick as towers, up to the vault. */
    private void pillars() {
        double[][] at = {{33, 2.3, 9}, {74, 2.7, -8}, {128, 2.4, 7}, {214, 2.6, -9}, {262, 2.2, 8}, {318, 2.7, -7}};
        Kind[] kinds = {VIOLET, MILKY, AMETHYST, VIOLET, PINK, MILKY};
        for (int i = 0; i < at.length; i++) {
            double way = Math.toRadians(at[i][0]), top = way + Math.toRadians(at[i][2]);
            double x = 28 * Math.sin(way), z = 28 * Math.cos(way);
            crystal(x, -9, z, 19.5 * Math.sin(top) - x, 32, 19.5 * Math.cos(top) - z, 33, at[i][1], kinds[i]);
        }
    }

    private void crystals() {
        Kind[] kinds = {AMETHYST, VIOLET, PINK, AMETHYST, BLUE, VIOLET, MILKY};
        // Out of the chasm, around the table.
        for (int i = 0; i < 46; i++) {
            double way = i * 360 / 46.0 + 6 * (random(i, 1, seed + 10) - .5);
            if (Math.abs(FootFight.between(0, Math.toRadians(way))) < .2) continue;
            double far = 25.6 + 2.2 * random(i, 2, seed + 11), foot = -10 + 3 * random(i, 3, seed + 12);
            double sin = Math.sin(Math.toRadians(way)), cos = Math.cos(Math.toRadians(way));
            double lean = .28 * (random(i, 4, seed + 13) - .4), aside = .3 * (random(i, 5, seed + 14) - .5);
            crystal(
                    far * sin,
                    foot,
                    far * cos,
                    lean * sin + aside * cos,
                    1,
                    lean * cos - aside * sin,
                    9 + 11 * Math.pow(random(i, 6, seed + 15), 1.6),
                    .9 + .9 * random(i, 7, seed + 16),
                    kinds[(int) (kinds.length * random(i, 8, seed + 17))]);
        }
        // Out of the walls, into the cavern.
        for (int i = 0; i < 26; i++) {
            double way = 360 * random(i, 1, seed + 18), h = 8 + 9 * random(i, 2, seed + 19);
            if (Math.abs(FootFight.between(Math.PI, Math.toRadians(way))) < .3) continue;
            double length = h < 13 ? 5 + 2 * random(i, 3, seed + 20) : 6 + 6 * random(i, 3, seed + 20);
            grows(
                    way,
                    h,
                    50 * (random(i, 4, seed + 21) - .55),
                    60 * (random(i, 5, seed + 22) - .5),
                    length,
                    .8 + .9 * random(i, 6, seed + 23),
                    kinds[(int) (kinds.length * random(i, 7, seed + 24))]);
        }
        // Down from the vault, but not over the middle, where he goes up.
        for (int i = 0; i < 18; i++) {
            double way = 2 * Math.PI * random(i, 1, seed + 25), far = 11 + 11 * random(i, 2, seed + 26), h = 32;
            double x = far * Math.sin(way), z = far * Math.cos(way);
            while (h > 12 && out(x, h, z) > 1.03) h--;
            crystal(
                    x,
                    h,
                    z,
                    .3 * (random(i, 3, seed + 27) - .5),
                    -1,
                    .3 * (random(i, 4, seed + 28) - .5),
                    4 + 7 * random(i, 5, seed + 29),
                    .7 + .8 * random(i, 6, seed + 30),
                    kinds[i % 3]);
        }
    }

    /** Small ones on everything that is made of amethyst. */
    private void druse() {
        int[][] ways = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        String[] faces = {"east", "west", "up", "down", "south", "north"};
        for (int x = -32; x <= 32; x++)
            for (int z = -32; z <= 32; z++)
                for (int h = -17; h <= 30; h++) {
                    if (!c.air(x, h, z) || out(x, h, z) > 1.01) continue;
                    double kind = random(x + 71 * h, z, seed + 32);
                    if (kind > .07) continue;
                    for (int i = 0; i < 6; i++) {
                        String on = c.get(x - ways[i][0], h - ways[i][1], z - ways[i][2]);
                        if (!on.equals("amethyst_block") && !on.equals("budding_amethyst")) continue;
                        String size = kind < .035
                                ? "amethyst_cluster"
                                : kind < .055 ? "large_amethyst_bud" : "medium_amethyst_bud";
                        c.set(x, h, z, size + "[facing=" + faces[i] + "]");
                        break;
                    }
                }
    }

    // ---------------------------------------------------------------- what everybody needs

    /** The way the party has come: a bridge over the chasm, and a tunnel through the shell. */
    private void passage() {
        for (int z = 21; z <= 40; z++)
            for (int x = -BRIDGE - 1; x <= BRIDGE + 1; x++) {
                boolean side = Math.abs(x) > BRIDGE, tunnel = out(x, 1, z) > .97;
                if (tunnel)
                    for (int h = 1; h <= 5; h++)
                        c.set(x, h, z, side && h > 0 ? rock(x, h, z, out(x, h, z)) : WildCanvas.AIR);
                if (tunnel)
                    for (int h = 5; h <= 6; h++) if (out(x, h, z) < DARK) c.set(x, h, z, rock(x, h, z, out(x, h, z)));
                if (Math.hypot(x, z) <= TABLE) continue;
                if (!tunnel) {
                    c.fill(1, 9, x, z, WildCanvas.AIR);
                    if (side) c.set(x, 0, z, "polished_deepslate");
                }
                if (!side) c.set(x, 0, z, Math.abs(x) == BRIDGE ? "calcite" : "polished_deepslate");
                if (!side || !tunnel) c.set(x, -1, z, "smooth_basalt");
            }
        for (int x = -BRIDGE - 2; x <= BRIDGE + 2; x++) for (int h = 0; h <= 6; h++) c.set(x, h, 37, "black_concrete");
    }

    /** Nothing may stand on the ground people fight on or hang into it. */
    private void clear() {
        for (int x = -22; x <= 22; x++)
            for (int z = -22; z <= 22; z++) {
                double far = Math.hypot(x, z);
                if (far <= CAVERN.side + .5) c.fill(1, far < 9 ? 22 : WALL, x, z, WildCanvas.AIR);
            }
    }

    private void edge() {
        for (int x = -22; x <= 22; x++)
            for (int z = -22; z <= 22; z++) {
                if (Math.hypot(x, z) <= CAVERN.side) continue;
                boolean next = false;
                for (int dx = -1; dx <= 1; dx++)
                    for (int dz = -1; dz <= 1; dz++) next |= Math.hypot(x + dx, z + dz) <= CAVERN.side;
                if (next) for (int h = 1; h <= WALL; h++) c.add(x, h, z, "barrier");
            }
    }

    /** Only the chasm does not get enough daylight, and at night the floor must not be dark. */
    private void light() {
        for (int x = -20; x <= 20; x += 4)
            for (int z = -20; z <= 20; z += 4) if (CAVERN.edge(x, z) < -.6) c.add(x, 3, z, "light[level=13]");
        for (int i = 0; i < 30; i++)
            for (int h = -9; h <= 15; h += 6) {
                double way = i * Math.PI / 15, far = h < -4 ? 23.6 : 25.4;
                c.add((int) (far * Math.sin(way)), h, (int) (far * Math.cos(way)), "light[level=14]");
            }
    }
}
