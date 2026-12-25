package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.COURT;
import static pl.mchosting.server.legendy.Wilds.noise;
import static pl.mchosting.server.legendy.Wilds.random;

/**
 * Builds the lair of Avar: the court of a temple of the sun in the desert. Its floor is a great sundial with an obelisk in
 * every quarter. In the north stairs lead to a dark gate between two pylons, and before it is the plinth of his statue; on
 * both sides are halls of columns, stone falcons keep watch in the corners, and behind the walls pyramids rise from the
 * dunes.
 */
final class CourtLair {
    /** Height of the invisible wall round the court: nobody climbs out, but light and sand get in. */
    private static final int WALL = 9;
    /** The top layer of the ground round the court, of the terrace before the gate, and of the plinth. */
    private static final int ROUND = 1, TERRACE = 3;

    static final int PLINTH = 6;

    /** How high an obelisk is with its tip, and how much of it stays when it has come down. */
    static final int TALL = 16, STUMP = 2;

    /** The plane of the front of the pylons, and how high they are. */
    private static final int FRONT = -29, PYLON = 21;
    /** Half the width of the gate, and how high it is. */
    private static final int GATE = 3, ARCH = 12;

    private final WildCanvas c = new WildCanvas();
    private final int seed;

    private CourtLair(int level) {
        seed = level * 100 + 13;
    }

    static WildCanvas build(int level) {
        CourtLair b = new CourtLair(level);
        b.land();
        b.pyramid(34, -38, 29);
        b.pyramid(-34, -38, 29);
        b.pyramid(35, 38, 17);
        b.pyramid(-36, 36, 20);
        b.floor();
        b.terraces();
        b.halls();
        b.temple();
        b.doors();
        for (int side = -1; side <= 1; side += 2) {
            b.falcon(side * 22, -22);
            b.sphinx(side * 14, 24);
        }
        b.gardens();
        b.clear();
        for (double[] at : Lair.OBELISKS) b.obelisk((int) at[0], (int) at[1]);
        b.edge();
        b.light();
        return b.c;
    }

    // ---------------------------------------------------------------- the desert

    /** The top of the dunes: low behind the walls, and high enough along the border of the room to hide what is beyond. */
    private int dune(double x, double z) {
        double out = Math.max(Math.abs(x) - 31, Math.abs(z) - 33), climb = Math.clamp(out / 9, 0, 1);
        double ridge = Math.abs(2 * noise(x + .5 * z, z * .6, 13, seed + 1) - 1);
        return ROUND + (int) Math.round(climb * (4 + 9 * (1 - ridge)) + 2 * noise(x, z, 9, seed + 2) * climb);
    }

    private void land() {
        for (int x = -WildCanvas.HALF_X; x < WildCanvas.HALF_X; x++)
            for (int z = -WildCanvas.HALF_Z; z < WildCanvas.HALF_Z; z++) {
                int top = COURT.wall(x, z) <= 0 ? 0 : dune(x, z);
                c.fill(WildBuilder.FLOOR, top - 1, x, z, "sandstone");
                c.set(x, top, z, "sand");
            }
    }

    /** Steep as the ones in the south of Egypt, with a tip of gold. */
    private void pyramid(int mx, int mz, int high) {
        for (int h = ROUND; h <= high; h++) {
            int half = (high - h + 1) / 2;
            for (int x = mx - half; x <= mx + half; x++)
                for (int z = mz - half; z <= mz + half; z++) {
                    boolean rim = Math.abs(x - mx) == half || Math.abs(z - mz) == half;
                    if (!rim && h < high - 1) c.set(x, h, z, "sandstone");
                    else if (h > high - 4) c.set(x, h, z, "gold_block");
                    else if (random(x + 3 * h, z, seed + 3) < .985)
                        c.set(x, h, z, h % 5 == 0 ? "cut_sandstone" : "smooth_sandstone");
                }
        }
    }

    // ---------------------------------------------------------------- the sundial

    private void floor() {
        for (int x = -21; x <= 21; x++)
            for (int z = -21; z <= 21; z++) if (COURT.wall(x, z) <= 0) c.set(x, 0, z, slab(x, z));
    }

    /** A stone of the floor: the sun in the middle, the hours round it, and sand that the wind has left in the corners. */
    private String slab(int x, int z) {
        double far = Math.hypot(x, z), rim = -COURT.wall(x, z), angle = Math.atan2(x, z);
        if (far < 1.5) return "gold_block";
        if (far < 3.4) return "smooth_sandstone";
        if (far < 4.4) return "blue_terracotta";
        // Round it the ring of the hours, with a piece of gold at every quarter of the day.
        double hour = angle * 6 / Math.PI, off = Math.abs(hour - Math.rint(hour)) * Math.PI / 6 * far;
        boolean quarter = Math.floorMod((int) Math.rint(hour), 3) == 0;
        if (Math.abs(far - 16.9) < .55) return off < 1.1 ? quarter ? "gold_block" : "blue_terracotta" : "mud_bricks";
        if (far < 16.9 && x * z == 0) return "mud_bricks";
        double drift = noise(x, z, 5, seed + 5) + .5 * noise(x, z, 2, seed + 6);
        if (rim < 1) return "mud_bricks";
        if (rim < 2) return Math.floorMod(x + z, 4) == 0 ? "blue_terracotta" : "smooth_sandstone";
        if (drift - .11 * rim > .52) return "sand";
        // The rays of the sun are of a paler stone.
        double ray = Math.abs(Math.sin(angle * 4));
        if (far < 14 && ray > .3 + .05 * far) return "calcite";
        return random(x, z, seed + 7) < .06 ? "sandstone" : "smooth_sandstone";
    }

    // ---------------------------------------------------------------- round the court

    private void terraces() {
        for (int x = -31; x <= 31; x++)
            for (int z = -33; z <= 33; z++) {
                double out = COURT.wall(x, z);
                if (out <= 0) continue;
                boolean kerb = out < 1.1, sand = noise(x, z, 6, seed + 8) > .66;
                c.set(x, ROUND, z, kerb ? "cut_sandstone" : sand ? "sand" : "smooth_sandstone");
                // Low posts all along the edge.
                if (kerb && Math.floorMod(x - z, 6) == 0 && Math.abs(x) > 6)
                    c.set(x, ROUND + 1, z, "chiseled_sandstone");
            }
    }

    /** Where the columns of the two halls stand. */
    private static final int[] ROW = {-15, -9, -3, 3, 9, 15};

    private void halls() {
        for (int side = -1; side <= 1; side += 2) {
            for (int z : ROW) column(side * 24, z);
            for (int z = -17; z <= 17; z++) {
                for (int d = 22; d <= 31; d++) {
                    int x = side * d;
                    boolean front = d <= 26;
                    if (front) c.set(x, 12, z, "smooth_sandstone");
                    c.set(x, 13, z, d == 22 ? band(z) : "cut_sandstone");
                    if (d >= 22) c.set(x, 14, z, "smooth_sandstone");
                }
                c.set(side * 21, 14, z, "cut_sandstone");
                // The wall behind them, painted between the columns.
                for (int d = 30; d <= 31; d++) c.fill(ROUND + 1, 13, side * d, z, "sandstone");
                c.set(side * 30, ROUND + 1, z, "blue_terracotta");
                c.set(side * 30, 11, z, "yellow_terracotta");
            }
            for (int d = 23; d <= 31; d++)
                for (int end = -17; end <= 17; end += 34) c.fill(ROUND + 1, 13, side * d, end, "cut_sandstone");
            for (int z : new int[] {-12, -6, 6, 12}) paints(side * 30, 9, z, true, -side, ANKH);
            paints(side * 30, 9, 0, true, -side, SUN);
        }
    }

    private static String band(int at) {
        return switch (Math.floorMod(at, 4)) {
            case 0 -> "yellow_terracotta";
            case 2 -> "red_terracotta";
            default -> "blue_terracotta";
        };
    }

    private void column(int x, int z) {
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) {
                int far = Math.abs(dx) + Math.abs(dz), wide = Math.max(Math.abs(dx), Math.abs(dz));
                if (wide <= 1) {
                    c.set(x + dx, 2, z + dz, "smooth_sandstone");
                    c.set(x + dx, 10, z + dz, "chiseled_sandstone");
                }
                if (far <= 1) {
                    c.fill(3, 9, x + dx, z + dz, "cut_sandstone");
                    c.set(x + dx, 4, z + dz, "blue_terracotta");
                    c.set(x + dx, 8, z + dz, "red_terracotta");
                    c.set(x + dx, 9, z + dz, "yellow_terracotta");
                }
                if (far <= 3) c.set(x + dx, 11, z + dz, "smooth_sandstone");
            }
    }

    // ---------------------------------------------------------------- pictures on the walls

    private static final String[] ANKH = {".ggg.", "g...g", "g...g", ".ggg.", "..g..", "ggggg", "..g..", "..g.."};
    private static final String[] SUN = {
        "g..g..g", ".g.g.g.", "..ggg..", "gggyggg", "..ggg..", ".g.g.g.", "g..g..g",
    };
    /** Somebody with a lance who looks at the gate. */
    private static final String[] GUARD = {
        "...lll..g",
        "..lgggl.g",
        "..lgttl.g",
        "..lltt..g",
        "...lt...g",
        ".cclcc..g",
        "tttttttgg",
        "t.ttt...g",
        "t.ttt...g",
        "t.www...g",
        "..wwww..g",
        "..wwwww.g",
        "..t...t.g",
        ".tt..tt.g"
    };

    /**
     * Paints a picture on a wall.
     *
     * @param x the middle of the picture, or the wall it is on when that runs north and south
     * @param top the layer of its first line
     * @param along whether the wall runs north and south
     * @param way 1 or -1: which way the picture reads
     */
    private void paints(int x, int top, int z, boolean along, int way, String[] picture) {
        int half = picture[0].length() / 2;
        for (int row = 0; row < picture.length; row++)
            for (int i = 0; i < picture[row].length(); i++) {
                String what = switch (picture[row].charAt(i)) {
                    case 'g' -> "gold_block";
                    case 'y' -> "ochre_froglight[axis=y]";
                    case 'l' -> "lapis_block";
                    case 'c' -> "light_blue_terracotta";
                    case 't' -> "terracotta";
                    case 'w' -> "calcite";
                    default -> null;
                };
                int at = way * (i - half);
                if (what != null) c.set(along ? x : x + at, top - row, along ? z + at : z, what);
            }
    }

    // ---------------------------------------------------------------- the temple

    private void temple() {
        // Stairs as wide as the gate with both its posts, then the terrace.
        for (int x = -18; x <= 18; x++)
            for (int z = -31; z <= -21; z++) {
                if (COURT.wall(x, z) <= 0) continue;
                boolean stairs = Math.abs(x) <= 7;
                int top = stairs ? Math.min(TERRACE, -20 - z) : z <= -24 ? TERRACE : ROUND;
                c.fill(ROUND, top, x, z, "smooth_sandstone");
                if (Math.abs(x) == 8 && z <= -21) c.fill(ROUND, TERRACE + 1, x, z, "cut_sandstone");
            }
        // The plinth: three steps of stone with a band of blue.
        for (int x = -2; x <= 2; x++)
            for (int z = -28; z <= -24; z++) {
                boolean wide = Math.abs(x) == 2 || Math.abs(z + 26) == 2;
                c.set(x, TERRACE + 1, z, "smooth_sandstone");
                if (wide) continue;
                c.set(x, TERRACE + 2, z, "lapis_block");
                c.set(x, PLINTH, z, "chiseled_sandstone");
            }
        pylons();
        for (int side = -1; side <= 1; side += 2) {
            // Bowls of fire on both sides of the stairs.
            c.fill(ROUND, TERRACE + 1, side * 8, -21, "cut_sandstone");
            c.set(side * 8, TERRACE + 2, -21, "chiseled_sandstone");
            c.set(side * 8, TERRACE + 3, -21, "campfire[facing=south,lit=true,signal_fire=false,waterlogged=false]");
        }
    }

    /** The two towers lean inwards on all sides, and the gate between them is so dark that nobody sees where it leads. */
    private void pylons() {
        for (int side = -1; side <= 1; side += 2)
            for (int h = TERRACE + 1; h <= PYLON; h++) {
                int in = (h - TERRACE) / 7, far = 17 - in;
                for (int d = GATE + 1; d <= far; d++)
                    for (int z = -38 + in; z <= FRONT - in; z++) {
                        boolean face = d == far || z == FRONT - in || z == -38 + in || d == GATE + 1;
                        if (!face && h < PYLON) continue;
                        boolean edge = d == far && (z == FRONT - in || z == -38 + in);
                        c.set(side * d, h, z, h == PYLON ? band(d) : edge ? "cut_sandstone" : wall(d, h, z));
                    }
            }
        for (int side = -1; side <= 1; side += 2) {
            for (int d = GATE + 1; d <= 16; d++)
                for (int z = -37; z <= FRONT; z++) c.set(side * d, PYLON + 1, z, "smooth_sandstone");
            relief(side);
            mast(side * 6);
            mast(side * 16);
        }
        for (int x = -GATE; x <= GATE; x++) {
            c.fill(TERRACE + 1, ARCH, x, -34, "black_concrete");
            for (int z = -34; z <= FRONT; z++) {
                c.fill(ARCH + 1, ARCH + 5, x, z, "smooth_sandstone");
                c.set(x, ARCH + 5, z, band(x));
                c.set(x, TERRACE, z, "mud_bricks");
            }
        }
        winged();
    }

    private String wall(int d, int h, int z) {
        double old = random(d + 5 * z, h, seed + 11);
        return h % 6 == 3 ? "cut_sandstone" : old < .05 ? "sandstone" : "smooth_sandstone";
    }

    /** The guards that are painted on the towers follow the lean of the wall. */
    private void relief(int side) {
        for (int row = 0; row < GUARD.length; row++) {
            int h = TERRACE + 1 + GUARD.length - row, in = (h - TERRACE) / 7;
            paints(side * 11, h, FRONT - in, false, -side, new String[] {GUARD[row]});
        }
    }

    /** A mast before the pylon with a long pennant. */
    private void mast(int x) {
        c.fill(TERRACE + 1, 27, x, FRONT + 1, "stripped_spruce_log[axis=y]");
        c.set(x, 28, FRONT + 1, "gold_block");
        for (int h = 21; h <= 26; h++)
            for (int d = 1; d <= (h - 18) / 3 + 1; d++)
                c.set(x + (x > 0 ? d : -d), h, FRONT + 1, h % 2 == 0 ? "red_wool" : "white_wool");
    }

    /** The sun with its wings over the gate. */
    private void winged() {
        int z = FRONT + 1, mid = ARCH + 4;
        for (int x = -3; x <= 3; x++)
            for (int h = mid - 3; h <= mid + 3; h++) {
                double far = Math.hypot(x, h - mid);
                if (far < 3.3) c.set(x, h, z, far < 1.5 ? "ochre_froglight[axis=y]" : "gold_block");
            }
        for (int side = -1; side <= 1; side += 2)
            for (int d = 4; d <= 13; d++) {
                int top = mid + 1 + (d > 9 ? 1 : 0), low = mid - 2 + (d - 4) / 3;
                for (int h = low; h <= top; h++)
                    c.set(
                            side * d,
                            h,
                            z,
                            h == top
                                    ? "gold_block"
                                    : Math.floorMod(d, 3) == 0 ? "light_blue_terracotta" : "lapis_block");
            }
    }

    // ---------------------------------------------------------------- the way in

    /** The doors through which the party has come are shut behind it. */
    private void doors() {
        for (int side = -1; side <= 1; side += 2)
            for (int d = 5; d <= 9; d++)
                for (int z = 23; z <= 27; z++) {
                    c.fill(ROUND, 10, side * d, z, d == 5 || d == 9 || z == 23 ? "smooth_sandstone" : "sandstone");
                    c.set(side * d, 11, z, band(d + z));
                    c.set(side * d, 12, z, "cut_sandstone");
                }
        for (int x = -4; x <= 4; x++) {
            for (int h = ROUND + 1; h <= 7; h++) {
                boolean stud = Math.floorMod(x, 2) == 0 && h % 2 == 0;
                c.set(x, h, 25, x == 0 ? "stripped_dark_oak_log[axis=y]" : stud ? "gold_block" : "dark_oak_planks");
            }
            for (int z = 24; z <= 26; z++) {
                c.fill(8, 9, x, z, "smooth_sandstone");
                c.set(x, 10, z, band(x));
            }
        }
        paints(0, 13, 24, false, 1, SUN);
        for (int x = -4; x <= 4; x++) c.set(x, 14, 24, Math.abs(x) < 4 ? c.get(x, 14, 24) : WildCanvas.AIR);
    }

    // ---------------------------------------------------------------- the beasts of stone

    /** A falcon with the sun on its head: it looks south, over the court. */
    private void falcon(int x, int z) {
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) {
                c.fill(ROUND, 3, x + dx, z + dz, "smooth_sandstone");
                c.set(x + dx, 4, z + dz, "cut_sandstone");
            }
        for (int h = 5; h <= 11; h++)
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 1; dz++) {
                    boolean wing = Math.abs(dx) == 2;
                    // The breast bulges, and the wings come to a point behind.
                    if (wing && (dz > 0 || h > 10 || h < 7 + dz)) continue;
                    if (!wing && dz == 1 && (h < 6 || h > 10)) continue;
                    if (dz == -2 && h > 9) continue;
                    c.set(
                            x + dx,
                            h,
                            z + dz,
                            wing
                                    ? h % 3 == 0 ? "gold_block" : "lapis_block"
                                    : dz == 1 && h % 2 == 0 ? "cut_sandstone" : "smooth_sandstone");
                }
        for (int side = -1; side <= 1; side += 2) c.set(x + side, 5, z + 2, "gold_block");
        for (int h = 12; h <= 14; h++)
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++)
                    c.set(x + dx, h, z + dz, h == 12 && dz < 1 ? "lapis_block" : "smooth_sandstone");
        for (int side = -1; side <= 1; side += 2) c.set(x + side, 13, z + 1, "black_concrete");
        c.set(x, 13, z + 2, "gold_block");
        c.set(x, 12, z + 2, "gold_block");
        for (int dx = -2; dx <= 2; dx++)
            for (int h = 15; h <= 19; h++)
                if (Math.hypot(dx, h - 17) < 2.4)
                    c.set(x + dx, h, z, Math.hypot(dx, h - 17) < 1.2 ? "ochre_froglight[axis=y]" : "gold_block");
    }

    /** It lies on both sides of the doors and looks north. */
    private void sphinx(int x, int z) {
        for (int dx = -3; dx <= 3; dx++)
            for (int dz = -2; dz <= 9; dz++)
                c.fill(ROUND, 2, x + dx, z + dz, dz == -2 || Math.abs(dx) == 3 ? "cut_sandstone" : "smooth_sandstone");
        for (int dz = 0; dz <= 8; dz++)
            for (int dx = -1; dx <= 1; dx++) c.fill(3, dz > 5 ? 6 : 5, x + dx, z + dz, "smooth_sandstone");
        for (int side = -1; side <= 1; side += 2) {
            c.fill(3, 5, x + 2 * side, z + 7, "smooth_sandstone");
            c.fill(3, 4, x + 2 * side, z + 6, "smooth_sandstone");
            for (int dz = -2; dz <= 1; dz++) c.set(x + side, 3, z + dz, "smooth_sandstone");
            c.set(x + side, 3, z - 2, "gold_block");
        }
        c.fill(3, 5, x, z - 1, WildCanvas.AIR);
        for (int h = 6; h <= 10; h++)
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = 0; dz <= 2; dz++) {
                    boolean cloth = Math.abs(dx) == 2 || dz == 2 || h == 10;
                    if (h == 10 && Math.abs(dx) == 2) continue;
                    c.set(x + dx, h, z + dz, cloth ? h % 2 == 0 ? "lapis_block" : "gold_block" : "smooth_sandstone");
                }
        for (int side = -1; side <= 1; side += 2) c.set(x + side, 8, z, "black_concrete");
        c.set(x, 6, z - 1, "gold_block");
        c.set(x, 10, z, "gold_block");
    }

    // ---------------------------------------------------------------- what everybody needs

    /** Palms behind the southern wall, and stones the wind has laid bare. */
    private void gardens() {
        int[][] at = {
            {20, 30}, {-21, 29}, {24, 24}, {-25, 23}, {4, 36}, {-5, 38}, {11, 39}, {-13, 40}, {-20, -30}, {21, -31}
        };
        for (int[] spot : at) WildFlora.grow(c, 1, spot[0], c.top(spot[0], spot[1]), spot[1], .45, seed);
    }

    /** Nothing may stand on the ground people fight on. */
    private void clear() {
        for (int x = -21; x <= 21; x++)
            for (int z = -21; z <= 21; z++) if (COURT.wall(x, z) <= 0) c.fill(1, 16, x, z, WildCanvas.AIR);
    }

    // ---------------------------------------------------------------- the obelisks

    /** Whether a column of blocks belongs to an obelisk that stands at the middle. */
    static boolean round(int dx, int dz) {
        return Math.hypot(dx, dz) < Lair.OBELISK;
    }

    /** A block of an obelisk, or null where there is none: a shaft of red granite with signs on it, and a tip of gold. */
    static String stone(int dx, int h, int dz) {
        if (!round(dx, dz) || h < 1 || h > TALL) return null;
        if (h <= STUMP) return h == 1 ? "smooth_sandstone" : "cut_sandstone";
        int far = Math.abs(dx) + Math.abs(dz), wide = Math.max(Math.abs(dx), Math.abs(dz));
        if (wide > 1) return null;
        if (h >= TALL - 1) return h == TALL && far > 0 ? null : "gold_block";
        return far == 1 && h % 3 == 1 ? "chiseled_sandstone" : "polished_granite";
    }

    /** What is at a spot of an obelisk: its stone and round it a wall, so that nobody stands on its foot; no more than that foot once it is down. */
    static String column(int dx, int h, int dz, boolean stands) {
        if (!stands && h > STUMP) return h == STUMP + 1 && dx * dz == 1 ? "polished_granite" : WildCanvas.AIR;
        String stone = stone(dx, h, dz);
        return stone != null ? stone : h <= WALL ? "barrier" : WildCanvas.AIR;
    }

    private void obelisk(int x, int z) {
        for (int dx = -3; dx <= 3; dx++)
            for (int dz = -3; dz <= 3; dz++) {
                c.set(x + dx, 0, z + dz, Math.max(Math.abs(dx), Math.abs(dz)) == 3 ? "mud_bricks" : "smooth_sandstone");
                if (round(dx, dz)) for (int h = 1; h <= TALL; h++) c.set(x + dx, h, z + dz, column(dx, h, dz, true));
            }
    }

    private void edge() {
        for (int x = -22; x <= 22; x++)
            for (int z = -22; z <= 22; z++) {
                if (COURT.wall(x, z) <= 0) continue;
                boolean next = false;
                for (int dx = -1; dx <= 1; dx++)
                    for (int dz = -1; dz <= 1; dz++) next |= COURT.wall(x + dx, z + dz) <= 0;
                if (next) for (int h = 1; h <= WALL; h++) c.add(x, h, z, "barrier");
            }
    }

    private void light() {
        for (int x = -20; x <= 20; x += 4)
            for (int z = -20; z <= 20; z += 4) if (COURT.edge(x, z) < -.6) c.add(x, 3, z, "light[level=15]");
        for (int side = -1; side <= 1; side += 2)
            for (int z = -14; z <= 14; z += 4) c.add(side * 28, 5, z, "light[level=13]");
        for (int x = -36; x <= 36; x += 6)
            for (int z = -40; z <= 40; z += 6)
                if (COURT.wall(x, z) > 1 && c.top(x, z) < 12) c.add(x, c.top(x, z) + 2, z, "light[level=12]");
    }
}
