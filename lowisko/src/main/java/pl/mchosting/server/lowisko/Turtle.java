package pl.mchosting.server.lowisko;

/** A turtle of stone as big as a house, asleep in the reef with its face to the boats; a cave with a pearl is inside. */
final class Turtle {

    private static final int SEA = Harbour.SEA;
    private static final int DECK = Harbour.DECK;

    /** Half sizes of the shell: along, up and across. */
    private static final double LONG = 14;

    private static final double TALL = 11;
    private static final double WIDE = 11;

    private Turtle() {}

    static void build(Site island) {
        Site site = island.moved(-36, -36);
        for (int side : new int[] {-1, 1}) {
            site.lump(13, SEA, side * 12, 6.2, 1.9, 3.6, Turtle::skin);
            site.lump(16, SEA - 0.5, side * 14.5, 4, 1.4, 3, Turtle::skin);
            site.lump(-10, SEA - 0.3, side * 10.5, 4.6, 1.7, 3.4, Turtle::skin);
        }
        site.beam(-13, SEA + 1, 0, -18, SEA - 1, 0, 1.6, Turtle::skin);
        site.beam(10, SEA + 1, 0, 17, SEA + 4, 0, 3, Turtle::skin);
        site.lump(19, SEA + 5, 0, 5, 3.9, 4.1, Turtle::skin);
        for (int side : new int[] {-1, 1}) {
            site.set(21, SEA + 6, side * 4, "white_concrete");
            site.set(20, SEA + 6, side * 4, "white_concrete");
            site.set(21, SEA + 5, side * 4, "black_concrete");
            site.set(20, SEA + 5, side * 4, "white_concrete");
            site.box(20, SEA + 7, side * 4, 21, SEA + 7, side * 4, "mossy_cobblestone");
        }
        for (int across = -3; across <= 3; across++) {
            site.set(Math.abs(across) < 2 ? 23 : 22, SEA + 3, across, "deepslate_tiles");
        }
        roots(site);
        site.lump(0, SEA - 0.5, 0, LONG, TALL, WIDE, (x, y, z) -> y < SEA - 1 ? null : shell(site, x, y, z));
        rim(site);
        growth(site);
        cave(site);
    }

    private static String skin(int x, int y, int z) {
        return Site.mix(x, y, z, 241, "andesite", "andesite", "stone", "mossy_cobblestone", "cobblestone");
    }

    /** What carries the shell under the water, down to the floor. */
    private static void roots(Site site) {
        for (int dx = -14; dx <= 14; dx++) {
            for (int dz = -11; dz <= 11; dz++) {
                if (Math.hypot(dx / LONG, dz / WIDE) <= 0.93) {
                    for (int y = site.floor(dx, dz) + 1; y < SEA; y++) {
                        site.set(dx, y, dz, Plan.rock(site.x() + dx, site.z() + dz, y));
                    }
                }
            }
        }
    }

    /** Plates with dark seams between them, like on the back of a real turtle. */
    private static String shell(Site site, int x, int y, int z) {
        double nearest = 99;
        double next = 99;
        int plate = 0;
        for (int row = -2; row <= 2; row++) {
            for (int at = -3; at <= 3; at++) {
                double plateX = at * 7 + (Math.floorMod(row, 2) == 0 ? 0 : 3.5);
                double plateZ = row * 5.6;
                double away = Math.hypot(x - site.x() - plateX, z - site.z() - plateZ);
                if (away < nearest) {
                    next = nearest;
                    nearest = away;
                    plate = row * 10 + at;
                } else if (away < next) {
                    next = away;
                }
            }
        }
        if (next - nearest < 1.15) {
            return Site.mix(x, y, z, 242, "mossy_cobblestone", "mossy_stone_bricks", "cobblestone");
        }
        double tone = Harbour.chance(plate, plate, 243);
        if (nearest < 1.6) {
            return tone < 0.5 ? "lime_terracotta" : "moss_block";
        }
        return tone < 0.4 ? "moss_block" : tone < 0.75 ? "green_terracotta" : "green_concrete";
    }

    private static void rim(Site site) {
        for (int step = 0; step < 360; step++) {
            double angle = Math.toRadians(step);
            int dx = (int) Math.round(Math.cos(angle) * (LONG + 0.8));
            int dz = (int) Math.round(Math.sin(angle) * (WIDE + 0.8));
            site.set(
                    dx,
                    SEA + 1,
                    dz,
                    Site.mix(dx, 1, dz, 244, "mossy_stone_bricks", "stone_bricks", "mossy_cobblestone"));
            site.set(dx, SEA, dz, "mossy_stone_bricks");
        }
    }

    private static int top(Site site, int dx, int dz) {
        for (int y = SEA + 14; y > SEA; y--) {
            if (!site.at(dx, y, dz).equals("air")) {
                return y;
            }
        }
        return SEA;
    }

    /** Grass, flowers and one crooked palm on its back. */
    private static void growth(Site site) {
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -7; dz <= 7; dz++) {
                int top = top(site, dx, dz);
                String under = site.at(dx, top, dz);
                double roll = Harbour.chance(site.x() + dx, site.z() + dz, 245);
                if (under.equals("moss_block") && roll < 0.5) {
                    site.set(dx, top + 1, dz, roll < 0.24 ? "short_grass" : roll < 0.4 ? "moss_carpet" : "pink_tulip");
                } else if (roll > 0.93) {
                    site.set(dx, top + 1, dz, "flowering_azalea_leaves[persistent=true]");
                }
            }
        }
        int top = top(site, -4, 1);
        String wood = "jungle_log[axis=y]";
        for (int h = 0; h <= 6; h++) {
            site.set(-4 - h / 3, top + h, 1, wood);
            site.set(-4 - (h + 1) / 3, top + h, 1, wood);
        }
        for (int frond = 0; frond < 8; frond++) {
            double angle = frond * Math.PI / 4 + 0.2;
            for (double out = 0; out <= 4.5; out += 0.5) {
                double part = out / 4.5;
                site.soft(
                        -6 + (int) Math.round(Math.cos(angle) * out),
                        top + 7 + (int) Math.round(1.4 * part - 3.6 * part * part * part),
                        1 + (int) Math.round(Math.sin(angle) * out),
                        "jungle_leaves[persistent=true]");
            }
        }
    }

    /** The hall under the shell: a pool that glows, corals on the walls and a clam with a pearl as big as a head. */
    private static void cave(Site site) {
        for (int dx = -10; dx <= 10; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                double out = Math.hypot(dx / 10.0, dz / 7.6);
                if (out > 1) {
                    continue;
                }
                int roof = DECK + 1 + (int) (5.6 * Math.sqrt(1 - out * out));
                site.box(dx, DECK + 1, dz, dx, roof, dz, "air");
                boolean pool = Math.hypot((dx - 3) / 4.0, dz / 3.2) <= 1;
                double roll = Harbour.chance(site.x() + dx, site.z() + dz, 246);
                site.set(dx, DECK, dz, pool ? "water" : roll < 0.3 ? "smooth_sandstone" : "sand");
                site.set(dx, DECK - 1, dz, pool ? roll < 0.35 ? "sea_lantern" : "prismarine" : "sandstone");
                if (pool && roll > 0.6) {
                    site.set(dx, DECK, dz, "sea_pickle[pickles=4,waterlogged=true]");
                }
                if (!site.at(dx, roof + 1, dz).equals("air") && roll < 0.16) {
                    site.set(dx, roof + 1, dz, roll < 0.08 ? "verdant_froglight[axis=y]" : "sea_lantern");
                }
            }
        }
        // The way in from the walk of the village.
        for (int dz = 4; dz <= 14; dz++) {
            for (int dx = 4; dx <= 8; dx++) {
                boolean side = dx == 4 || dx == 8;
                int high = side ? DECK + 2 : dx == 6 ? DECK + 4 : DECK + 3;
                if (dz >= 9 && side) {
                    site.box(dx, DECK, dz, dx, DECK + 3, dz, "mossy_stone_bricks");
                    continue;
                }
                if (dz >= 9) {
                    site.set(dx, high + 1, dz, dx == 6 ? "chiseled_stone_bricks" : "mossy_stone_bricks");
                }
                site.box(dx, DECK + 1, dz, dx, high, dz, "air");
                site.set(dx, DECK, dz, "mossy_cobblestone");
            }
        }
        site.set(6, DECK + 4, 10, Plan.lantern(true));
        // The clam.
        site.lump(-6, DECK + 1, 0, 2.6, 1.2, 3.2, (x, y, z) -> y <= DECK ? null : "smooth_quartz");
        for (int across = -3; across <= 3; across++) {
            int high = 4 - Math.abs(across) / 2 - (Math.abs(across) == 3 ? 1 : 0);
            site.box(
                    -8,
                    DECK + 1,
                    across,
                    -8,
                    DECK + high,
                    across,
                    across % 2 == 0 ? "pink_terracotta" : "smooth_quartz");
            if (Math.abs(across) < 3) {
                site.set(-7, DECK + high, across, across % 2 == 0 ? "pink_terracotta" : "smooth_quartz");
            }
        }
        site.set(-6, DECK + 2, 0, "pearlescent_froglight[axis=y]");
        site.set(-6, DECK + 3, 0, "air");
        for (int[] coral : new int[][] {{-2, 6, 0}, {-3, -6, 1}, {8, -3, 2}, {8, 2, 3}, {2, -7, 4}}) {
            String kind = new String[] {"fire", "tube", "bubble", "horn", "brain"}[coral[2]];
            site.box(coral[0], DECK + 1, coral[1], coral[0], DECK + 2, coral[1], kind + "_coral_block");
            site.set(coral[0] + 1, DECK + 1, coral[1], kind + "_coral_block");
        }
    }
}
