package pl.mchosting.server.lowisko;

import java.util.List;

/**
 * Zamarznięty Fiord: an inlet between walls of rock and ice that opens to the east and ends in a basin with a frozen
 * waterfall. The {@link FjordVillage} stands on a terrace in the north, a cave of ice lies behind the waterfall.
 */
final class Fjord implements Isle {

    static final int X = Island.FIORD.x;
    static final int Z = Island.FIORD.z;

    private static final int SEA = Harbour.SEA;
    private static final int DECK = Harbour.DECK;
    private static final int WEST = -112;
    private static final int EAST = 86;
    private static final int NORTH = -98;
    private static final int SOUTH = 72;

    /** Where the basin ends in a half circle, and how wide it is. */
    private static final int END = -38;

    private static final int BASIN = 24;

    /** The terrace of the village; its northern half lies higher. */
    static final int TERRACE_WEST = -47;

    static final int TERRACE_EAST = -6;
    static final int TERRACE_NORTH = -51;
    static final int STEP = -40;

    /** The height of the upper half. */
    static final int UPPER = DECK + 4;

    /** Peaks on top of the cliffs: where, how wide and how high. */
    private static final double[][] PEAKS = {
        {-28, -74, 26, 15}, {34, -40, 20, 9}, {-88, -20, 24, 12}, {-52, 38, 24, 13}, {12, 42, 20, 8}, {58, 34, 14, 6}
    };

    /** The middle of the waterway, which bends a little on its way in. */
    private static double middle(double dx) {
        return 8 * Math.sin((Math.max(dx, END) + 10) / 24);
    }

    /** How far a place is from the water of the inlet; below zero it is in the water. */
    private static double shore(int dx, int dz) {
        double across = dz - middle(dx);
        if (dx < END) {
            return Math.hypot(dx - END, across) - BASIN;
        }
        double half = dx > 40
                ? 15 + (dx - 40) * 0.22
                : dx > 6 ? 15 + 1.5 * Math.sin(dx / 5.0) : 15 + (BASIN - 15) * Site.smooth((6 - dx) / 18.0);
        return Math.abs(across) - half + (Harbour.noise(X + dx, Z + dz, 5, 401) - 0.5) * 2;
    }

    private static boolean terrace(int dx, int dz) {
        return dx >= TERRACE_WEST && dx <= TERRACE_EAST && dz >= TERRACE_NORTH && dz <= -18;
    }

    /** How far a place is from the foot of the cliffs. */
    private static double cliff(int dx, int dz, double shore) {
        double alongX = Math.max(Math.max(TERRACE_WEST - dx, dx - TERRACE_EAST), 0);
        double alongZ = Math.max(Math.max(TERRACE_NORTH - dz, dz + 18), 0);
        double ledge = dx < -4 ? 4 : 0;
        return Math.min(shore - ledge, Math.hypot(alongX, alongZ));
    }

    @Override
    public int height(int x, int z) {
        int dx = x - X;
        int dz = z - Z;
        if (dx < WEST || dx > EAST || dz < NORTH || dz > SOUTH) {
            return NONE;
        }
        double shore = shore(dx, dz);
        if (shore < 0) {
            return dx > 74 && shore > -3 ? NONE : SEA - (int) Math.clamp(3.4 - shore * 1.2, 3, 12);
        }
        double foot = cliff(dx, dz, shore);
        if (foot <= 0 || terrace(dx, dz)) {
            return terrace(dx, dz) && dz <= STEP ? UPPER : DECK;
        }
        double thick = dx < END ? 46 : 33 + 5 * Harbour.noise(x, z, 17, 402);
        double tall = (dz < middle(dx) ? 37 : 31) + 9 * Harbour.noise(x, z, 13, 403);
        for (double[] peak : PEAKS) {
            double near = 1 - Math.hypot(dx - peak[0], dz - peak[1]) / peak[2];
            if (near > 0) {
                tall += peak[3] * Math.pow(near, 1.2);
            }
        }
        double wall = Site.smooth((foot + 1.5) / 9);
        double outside = Site.smooth((thick - foot) / (thick * 0.46));
        double cape = Site.smooth((84 - dx) / 26.0);
        double rise = tall * wall * outside * cape;
        // Ledges, on which snow and trees can lie.
        double step = rise / 7 + Harbour.noise(x, z, 9, 404) * 0.6;
        double whole = Math.floor(step);
        rise = 7 * (whole + Site.smooth((step - whole - 0.5) * 2 + 0.5));
        if (rise < 1.5) {
            double out = foot - thick;
            return dx > 82 || out > 14 ? NONE : SEA - 3 - (int) Math.max(0, out * 0.9);
        }
        return SEA + (int) Math.floor(rise);
    }

    @Override
    public String ground(int x, int y, int z, int top) {
        return top < SEA ? y == top ? "gravel" : "stone" : y >= top - 1 ? "snow_block" : "stone";
    }

    @Override
    public void build(Plan plan) {
        Site site = new Site(plan, X, Z);
        site.faces(WEST, NORTH, EAST, SOUTH, SEA - 9, Fjord::rock);
        forest(site);
        waterfall(site);
        cave(site);
        ice(site);
        FjordVillage.build(site);
        Statue.guard(site.moved(95, -34));
        Statue.guard(site.moved(95, 27));
        lamps(site);
    }

    /** Lanterns on both banks show the way in at night. */
    private static void lamps(Site site) {
        for (int dx = 14; dx <= 82; dx += 17) {
            for (int side : new int[] {-1, 1}) {
                int out = 3;
                while (out < 40 && !Joins.solid(site.at(dx, SEA, bank(dx, side, out)))) {
                    out++;
                }
                int dz = bank(dx, side, out);
                int top = SEA;
                while (top < SEA + 5 && !site.at(dx, top + 1, dz).equals("air")) {
                    top++;
                }
                if (out < 40 && site.at(dx, top + 1, dz).equals("air")) {
                    site.set(dx, top + 1, dz, "spruce_fence");
                    site.set(dx, top + 2, dz, Plan.lantern(false));
                }
            }
        }
    }

    private static int bank(int dx, int side, int out) {
        return (int) Math.round(middle(dx)) + side * out;
    }

    /** Grey rock in bands, ledges of snow, and ice that runs down the walls. */
    private static String rock(int x, int y, int z) {
        int top = Sea.floor(x, z);
        double run = Harbour.noise(x, z, 3, 411);
        double roll = Harbour.chance(x + y, z - y, 412);
        if (y < SEA - 1) {
            return roll < 0.5 ? "stone" : roll < 0.8 ? "andesite" : "packed_ice";
        }
        if (y == top && y <= SEA) {
            return "packed_ice";
        }
        // Snow only lies where there is a ledge; in the middle of a wall the rock stays bare.
        int above = Math.max(
                Math.max(Sea.floor(x + 1, z), Sea.floor(x - 1, z)), Math.max(Sea.floor(x, z + 1), Sea.floor(x, z - 1)));
        if (above - top <= 2 && y >= top - (roll < 0.5 ? 1 : 0)) {
            return "snow_block";
        }
        if (run > 0.74) {
            return Harbour.noise(x, z + y / 6, 3, 414) < 0.4 ? "blue_ice" : "packed_ice";
        }
        if (y <= SEA + 1) {
            return roll < 0.6 ? "packed_ice" : "blue_ice";
        }
        int band = Math.floorMod(y + (int) (Harbour.noise(x, z, 8, 413) * 5), 9);
        return band < 2
                ? roll < 0.6 ? "andesite" : "tuff"
                : band == 5 && roll < 0.5 ? "tuff" : roll < 0.06 ? "cobblestone" : "stone";
    }

    private static void forest(Site site) {
        for (int dx = WEST; dx <= EAST; dx++) {
            for (int dz = NORTH; dz <= SOUTH; dz++) {
                int top = site.floor(dx, dz);
                if (top < SEA + 6 || terrace(dx, dz) || Harbour.chance(X + dx, Z + dz, 421) > 0.022) {
                    continue;
                }
                int low = Math.min(
                        Math.min(site.floor(dx + 1, dz), site.floor(dx - 1, dz)),
                        Math.min(site.floor(dx, dz + 1), site.floor(dx, dz - 1)));
                if (top - low <= 2 && Harbour.noise(X + dx, Z + dz, 11, 422) > 0.36) {
                    snowySpruce(site, dx, top, dz, 6 + (int) (Harbour.chance(X + dx, Z + dz, 423) * 6));
                }
            }
        }
    }

    /** A spruce whose branches carry snow. */
    static void snowySpruce(Site site, int dx, int ground, int dz, int tall) {
        Shore.spruce(site.plan(), site.x() + dx, ground, site.z() + dz, tall);
        for (int x = dx - 4; x <= dx + 4; x++) {
            for (int z = dz - 4; z <= dz + 4; z++) {
                for (int y = ground + tall + 3; y > ground + 1; y--) {
                    String block = site.at(x, y, z);
                    if (block.startsWith("spruce_leaves")) {
                        site.soft(x, y + 1, z, "snow[layers=" + (1 + (x + z & 1)) + "]");
                        break;
                    }
                    if (!block.equals("air")) {
                        break;
                    }
                }
            }
        }
    }

    /** The water that once fell into the end of the basin has frozen in the middle of its fall. */
    private static void waterfall(Site site) {
        int middle = (int) Math.round(middle(END));
        int face = END - BASIN - 5;
        for (int across = -9; across <= 9; across++) {
            for (int y = DECK + 1; y <= SEA + 60; y++) {
                double half = 6.4
                        + 2.4 * Math.max(0, 1 - (y - DECK) / 9.0)
                        + (Harbour.noise(X + across * 2, y, 4, 431) - 0.5) * 2.4;
                if (Math.abs(across) > half) {
                    continue;
                }
                double fold = 1.6 * Math.cos(across * 1.1) + (y < DECK + 7 ? (DECK + 7 - y) * 0.45 : 0);
                int front = face + (int) Math.round(fold);
                boolean any = false;
                for (int dx = front; dx > front - 26; dx--) {
                    if (site.floor(dx, middle + across) >= y) {
                        any = true;
                        break;
                    }
                }
                for (int dx = front; any && dx > front - 26 && site.floor(dx, middle + across) < y; dx--) {
                    double tone = Harbour.noise(across * 3 + 500, y / 3, 3, 432);
                    site.set(
                            dx,
                            y,
                            middle + across,
                            dx > front - 2
                                    ? tone < 0.35 ? "blue_ice" : tone < 0.7 ? "packed_ice" : "light_blue_stained_glass"
                                    : "packed_ice");
                }
                if (any && Math.abs(across) % 4 == 2 && y % 6 == 1 && y < SEA + 34) {
                    site.set(front - 1, y, middle + across, "sea_lantern");
                }
            }
        }
        for (int across = -11; across <= 11; across++) {
            for (int dx = face + 1; dx <= face + 5; dx++) {
                if (Math.abs(across) > 2 && site.floor(dx, middle + across) == DECK) {
                    int high = 2 - Math.abs(dx - face - 1) / 2 - Math.abs(Math.abs(across) - 6) / 4;
                    for (int y = 1; y <= high; y++) {
                        site.soft(dx, DECK + y, middle + across, "snow_block");
                    }
                }
            }
        }
    }

    /** Blue halls behind the waterfall and, in the last wall of ice, a beast from long ago. */
    private static void cave(Site site) {
        int middle = (int) Math.round(middle(END));
        for (int dx = -100; dx <= -61; dx++) {
            for (int dz = -11; dz <= 11; dz++) {
                double hall = 1 - Math.hypot((dx + 86) / 12.5, dz / 10.0);
                boolean tunnel = dx > -78 && Math.abs(dz) <= 1;
                double rough = Harbour.noise(X + dx, Z + dz, 4, 441);
                int roof = hall > 0 ? DECK + 2 + (int) (9 * Math.sqrt(hall) + rough * 2) : tunnel ? DECK + 4 : 0;
                if (roof == 0) {
                    continue;
                }
                site.box(dx, DECK + 1, middle + dz, dx, roof, middle + dz, "air");
                site.set(dx, DECK, middle + dz, rough > 0.6 ? "blue_ice" : rough < 0.3 ? "snow_block" : "packed_ice");
            }
        }
        // The walls and the roof of the hall, wherever it touches the rock.
        for (int dx = -101; dx <= -66; dx++) {
            for (int dz = -12; dz <= 12; dz++) {
                for (int y = DECK + 1; y <= DECK + 15; y++) {
                    if (site.at(dx, y, middle + dz).equals("air")) {
                        continue;
                    }
                    boolean seen = false;
                    for (int[] way : new int[][] {{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, -1, 0}}) {
                        seen |= "air".equals(site.plan().drawn(X + dx + way[0], y + way[1], Z + middle + dz + way[2]));
                    }
                    if (seen) {
                        double glow = Harbour.chance(dx * 7 + y, dz * 5 - y, 442);
                        double tone = Harbour.noise(X + dx + y, Z + dz + y, 4, 443);
                        site.set(
                                dx,
                                y,
                                middle + dz,
                                glow < 0.06 ? "sea_lantern" : tone < 0.52 ? "blue_ice" : "packed_ice");
                    }
                }
            }
        }
        for (int[] icicle :
                new int[][] {{-82, -4, 4}, {-85, 5, 5}, {-90, -6, 3}, {-79, 3, 3}, {-88, 2, 3}, {-92, 6, 4}}) {
            int roof = DECK + 1;
            while (roof < DECK + 15
                    && site.at(icicle[0], roof, middle + icicle[1]).equals("air")) {
                roof++;
            }
            for (int down = 1; down <= icicle[2] && roof - down > DECK + 3; down++) {
                site.set(icicle[0], roof - down, middle + icicle[1], down == icicle[2] ? "ice" : "packed_ice");
            }
        }
        for (int[] light : new int[][] {{-76, 2}, {-84, -7}, {-90, 7}}) {
            site.set(light[0], DECK + 1, middle + light[1], "blue_ice");
            site.set(light[0], DECK + 2, middle + light[1], "soul_lantern[hanging=false,waterlogged=false]");
        }
        mammoth(site.moved(-93, middle));
    }

    /** A mammoth in a block of clear ice; it looks at whoever comes in. */
    private static void mammoth(Site site) {
        site.box(-4, DECK + 1, -4, 4, DECK + 8, 4, "light_blue_stained_glass");
        site.lump(-1, DECK + 5, 0, 3.4, 2.4, 2.6, Site.of("brown_wool"));
        site.lump(2, DECK + 6.4, 0, 1.9, 1.9, 1.9, Site.of("brown_wool"));
        for (int dx : new int[] {-3, 1}) {
            for (int dz : new int[] {-1, 1}) {
                site.box(dx, DECK + 1, dz, dx, DECK + 3, dz, "brown_terracotta");
            }
        }
        site.box(4, DECK + 3, 0, 4, DECK + 6, 0, "brown_terracotta");
        for (int side : new int[] {-1, 1}) {
            site.set(4, DECK + 5, side, BONE_X);
            site.set(4, DECK + 4, side * 2, BONE_X);
            site.set(3, DECK + 7, side * 2, "black_concrete");
        }
    }

    private static final String BONE_X = "bone_block[axis=x]";

    /** The sheet of ice in the south of the basin, floes along the walls and icebergs before the mouth. */
    private static void ice(Site site) {
        for (int dx = -58; dx <= -8; dx++) {
            for (int dz = 0; dz <= 24; dz++) {
                double shore = shore(dx, dz);
                double edge = -9 + (Harbour.noise(X + dx, Z + dz, 5, 451) - 0.5) * 4 + Math.max(0, dx + 18) * 0.8;
                if (shore < 0 && shore > edge && site.floor(dx, dz) < SEA) {
                    site.set(dx, SEA, dz, Harbour.noise(X + dx, Z + dz, 3, 452) > 0.6 ? "snow_block" : "packed_ice");
                    site.set(dx, SEA - 1, dz, "blue_ice");
                }
            }
        }
        for (int at = 0; at < 26; at++) {
            int dx = -2 + at * 3;
            int side = at % 2 == 0 ? -1 : 1;
            double half = 15 + Math.max(0, dx - 40) * 0.22;
            int dz = (int) Math.round(middle(dx) + side * (half - 0.5 - Harbour.chance(at, 1, 453) * 2.5));
            floe(site, dx, dz, 1.2 + Harbour.chance(at, 2, 453) * 1.6);
        }
        double[][] bergs = {{104, -58, 6, 10}, {112, 48, 5, 7}, {88, 66, 7, 13}, {76, -70, 5, 8}, {122, -30, 3, 4}};
        for (double[] berg : bergs) {
            int cx = (int) berg[0];
            int cz = (int) berg[1];
            site.beam(cx, SEA - 5, cz, cx + 1.5, SEA + berg[3], cz + 1, berg[2] * 0.62, Fjord::berg);
            site.beam(
                    cx + berg[2] * 0.7,
                    SEA - 4,
                    cz + 2,
                    cx + berg[2] * 0.6,
                    SEA + berg[3] * 0.4,
                    cz + 2,
                    berg[2] * 0.5,
                    Fjord::berg);
            site.lump(cx, SEA - 2, cz, berg[2] * 1.4, 3.4, berg[2] * 1.2, Fjord::berg);
            floe(site, cx - 9, cz + 5, 2.6);
        }
    }

    private static String berg(int x, int y, int z) {
        double kind = Harbour.noise(x + y, z - y, 4, 454);
        return y > SEA + 5 || kind > 0.62 ? "snow_block" : kind < 0.38 ? "blue_ice" : "packed_ice";
    }

    private static void floe(Site site, int cx, int cz, double wide) {
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                if (Math.hypot(dx, dz) <= wide + Harbour.chance(X + cx + dx, Z + cz + dz, 455) * 0.7
                        && site.floor(cx + dx, cz + dz) < SEA) {
                    site.set(cx + dx, SEA, cz + dz, "packed_ice");
                    site.soft(cx + dx, SEA - 1, cz + dz, "blue_ice");
                }
            }
        }
    }

    @Override
    public List<Dock> docks() {
        return List.of(new Dock(Island.FIORD, X - 22.5, DECK + 1, Z - 15.5, -90, X - 16.5, Z - 15.5, 0));
    }

    @Override
    public List<Stand> stands() {
        return FjordVillage.stands();
    }

    @Override
    public List<Harbour.Place> fishing() {
        return List.of(
                new Harbour.Place("end of the pier in the fjord", X - 23.5, DECK + 1, Z - 7.5, 0),
                new Harbour.Place("quay of the village", X - 40.5, DECK + 1, Z - 31.5, -20),
                new Harbour.Place("edge of the ice", X - 34.5, SEA + 1, Z + 9.5, 180));
    }

    @Override
    public List<Sight> sights() {
        return List.of(
                new Sight(Island.FIORD.id(), Island.FIORD.label, Mark.WYSPA, X, Z, 105, 600),
                new Sight("lodowa_grota", "Lodowa Grota", Mark.SKARB, X - 86, Z + middle(END), 10, 300),
                new Sight("dlugi_statek", "Uwięziony Drakkar", Mark.WRAK, X - 30, Z + 13, 9, 200));
    }
}
