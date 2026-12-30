package pl.mchosting.server.lowisko;

import java.util.List;

/**
 * The market of a {@link Lagoon}, where the whole settlement meets: the fountain with the {@link Serpent}, the stalls of the sellers, a
 * tavern, a campfire with seats around it, two boards and a lot of places to sit.
 */
final class Square {

    private static final int DECK = Harbour.DECK;

    /** The middle of the fountain. */
    static final int FOUNTAIN = -47;

    /** The middle of the camp and of the tavern to both sides, and the row they share. */
    private static final int WING = 55;

    private static final int WING_ROW = -53;

    /** The stalls stand in this row; the sellers behind their counters look south. */
    private static final int STALLS = -30;

    /** Who stands at which place of the market, counted from the middle of the settlement. */
    record Seller(Isle.Role role, double x, double z) {}

    static final List<Seller> SELLERS = List.of(
            new Seller(Isle.Role.GOSPODARZ, -8.5, -23.5),
            new Seller(Isle.Role.RYBAK, -34.5, STALLS + 0.5),
            new Seller(Isle.Role.WEDKARZ, -44.5, STALLS + 0.5),
            new Seller(Isle.Role.SZKUTNIK, 35.5, STALLS + 0.5),
            new Seller(Isle.Role.KRONIKARZ, 45.5, STALLS + 0.5),
            // On the other side of the way that leads from the harbour to the fountain, right across from the host.
            new Seller(Isle.Role.BOSMAN, 9.5, -23.5),
            Innkeeper.PLACE);

    /** The two boards: their middle, their row and what is written on them faces south. */
    static final int BOARD = 17;

    static final int BOARD_ROW = -25;

    private static final String LOG = "stripped_dark_oak_log[axis=y]";
    private static final String POST = "spruce_fence";

    private Square() {}

    static void build(Site site) {
        rose(site);
        basin(site);
        Serpent.build(site.moved(0, FOUNTAIN));
        host(site);
        stall(site, -35, "orange_wool", new String[] {"barrel[facing=up,open=false]", "dried_kelp_block", "blue_ice"});
        stall(site, -45, "light_blue_wool", new String[] {
            "bamboo_block[axis=x]", "bookshelf", "barrel[facing=up,open=false]"
        });
        stall(site, 35, "cyan_wool", new String[] {
            "stripped_oak_log[axis=x]", "white_wool", "barrel[facing=up,open=false]"
        });
        stall(site, 45, "purple_wool", new String[] {"chiseled_bookshelf", "bookshelf", "amethyst_block"});
        for (int side : new int[] {-1, 1}) {
            board(site, side * BOARD);
            lawns(site, side);
        }
        lights(site);
        camp(site, -WING, WING_ROW);
        tavern(site, WING, WING_ROW);
        avenue(site);
    }

    // ---------------------------------------------------------------- the fountain

    /** The compass rose in the pavement around the fountain; its long points look north, east, south and west. */
    private static void rose(Site site) {
        for (int dx = -28; dx <= 28; dx++) {
            for (int dz = -28; dz <= 28; dz++) {
                double away = Math.hypot(dx, dz);
                if (away <= 14 || away > 27.6) {
                    continue;
                }
                double angle = Math.toDegrees(Math.atan2(dx, -dz));
                String block = away > 26.4
                        ? "prismarine_bricks"
                        : away > 25.4
                                ? "cut_sandstone"
                                : away > 18.4 && away <= 19.4
                                        ? "cut_sandstone"
                                        : Harbour.chance(dx, dz, 1321) < 0.15 ? "sandstone" : "smooth_sandstone";
                String point = point(angle, away, 0, 24.6, 4.6, "dark_prismarine", "prismarine_bricks");
                if (point == null) {
                    point = point(angle, away, 45, 19.6, 3.8, "packed_mud", "mud_bricks");
                }
                site.set(dx, DECK, FOUNTAIN + dz, point == null ? block : point);
            }
        }
    }

    /** One of four points of the rose, dark on its left and light on its right half. */
    private static String point(
            double angle, double away, double first, double length, double wide, String left, String right) {
        double beside = Math.IEEEremainder(angle - first, 90);
        double across = Math.sin(Math.toRadians(beside)) * away;
        double along = Math.cos(Math.toRadians(beside)) * away;
        double half = wide * (1 - (along - 9) / (length - 9));
        return along < length && Math.abs(across) <= half ? across < 0 ? left : right : null;
    }

    private static void basin(Site site) {
        for (int dx = -15; dx <= 15; dx++) {
            for (int dz = -15; dz <= 15; dz++) {
                double away = Math.hypot(dx, dz);
                int z = FOUNTAIN + dz;
                if (away <= 11.4) {
                    boolean lamp = Math.abs(away - 9.5) < 0.6 && Math.floorMod(dx * 3 + dz, 7) == 0;
                    site.set(
                            dx,
                            DECK - 1,
                            z,
                            lamp ? "sea_lantern" : Site.mix(dx, 0, dz, 1323, "prismarine", "prismarine_bricks"));
                    site.box(dx, DECK, z, dx, DECK + 1, z, "water");
                } else if (away <= 12.9) {
                    site.set(dx, DECK, z, "prismarine_bricks");
                    site.set(dx, DECK + 1, z, "cut_sandstone");
                } else if (away <= 14.1) {
                    // A step to sit on.
                    site.set(dx, DECK + 1, z, Plan.slab("cut_sandstone", false));
                }
            }
        }
        for (int i = 0; i < 8; i++) {
            int dx = (int) Math.round(Math.sin(Math.toRadians(22.5 + i * 45)) * 12.2);
            int dz = (int) Math.round(Math.cos(Math.toRadians(22.5 + i * 45)) * 12.2);
            site.set(dx, DECK + 1, FOUNTAIN + dz, "prismarine_bricks");
            site.set(dx, DECK + 2, FOUNTAIN + dz, "prismarine_wall");
            site.set(dx, DECK + 3, FOUNTAIN + dz, Plan.lantern(false));
        }
    }

    // ---------------------------------------------------------------- stalls and boards

    /** A stall with a sail of cloth; three goods lie on its counter. */
    private static void stall(Site site, int x, String cloth, String[] goods) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                site.set(x + dx, DECK, STALLS + dz, Streets.plank(site.x() + x + dx, STALLS + dz));
            }
            // The back wall and the counter.
            boolean end = Math.abs(dx) == 3;
            site.box(x + dx, DECK + 1, STALLS - 2, x + dx, DECK + 4, STALLS - 2, end ? LOG : "spruce_planks");
            if (!end) {
                site.set(
                        x + dx,
                        DECK + 1,
                        STALLS + 2,
                        dx == 0 ? Plan.slab("spruce", true) : Plan.stairs("spruce", "north", true, false));
            }
        }
        for (int side : new int[] {-1, 1}) {
            site.box(x + side * 3, DECK + 1, STALLS + 2, x + side * 3, DECK + 4, STALLS + 2, "dark_oak_fence");
            site.set(x + side * 3, DECK + 1, STALLS, goods[2]);
            site.set(x + side * 3, DECK + 1, STALLS - 1, goods[0]);
            site.set(x + side * 3, DECK + 2, STALLS - 1, goods[1]);
            site.set(
                    x + side * 2,
                    DECK + 2,
                    STALLS - 1,
                    "spruce_trapdoor[facing=south,half=bottom,open=false,powered=false,waterlogged=false]");
            site.set(x + side * 2, DECK + 4, STALLS + 1, Plan.lantern(true));
        }
        for (int dx = -4; dx <= 4; dx++) {
            String wool = Math.floorMod(dx, 2) == 0 ? cloth : "white_wool";
            // Higher at the back; the flap in front hangs above the heads of the guests.
            site.box(x + dx, DECK + 6, STALLS - 2, x + dx, DECK + 6, STALLS - 1, wool);
            site.box(x + dx, DECK + 5, STALLS, x + dx, DECK + 5, STALLS + 2, wool);
            site.set(x + dx, DECK + 4, STALLS + 3, wool);
            site.set(x + dx, DECK + 5, STALLS - 3, wool);
        }
        for (int side : new int[] {-1, 1}) {
            site.set(x + side * 3, DECK + 5, STALLS - 2, LOG);
        }
    }

    /** Where the host of the settlement gives away plots: a desk below a round roof, high enough for the name over their head. */
    private static void host(Site site) {
        int x = (int) Math.floor(SELLERS.getFirst().x());
        int z = (int) Math.floor(SELLERS.getFirst().z());
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 1; dz++) {
                site.set(x + dx, DECK, z + dz, Streets.plank(site.x() + x + dx, z + dz));
            }
        }
        for (int side : new int[] {-1, 1}) {
            for (int dz : new int[] {-2, 1}) {
                site.box(x + side * 2, DECK + 1, z + dz, x + side * 2, DECK + 4, z + dz, POST);
            }
            site.set(x + side, DECK + 1, z + 1, Plan.stairs("spruce", "north", true, false));
            site.set(x + side * 2, DECK + 1, z - 1, "chest[facing=south,type=single,waterlogged=false]");
        }
        site.set(x, DECK + 1, z + 1, Plan.slab("spruce", true));
        site.set(x + 1, DECK + 2, z + 1, Plan.lantern(false));
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 2; dz++) {
                boolean rim = Math.abs(dx) == 3 || dz == -3 || dz == 2;
                site.set(x + dx, DECK + 5, z + dz, rim ? Plan.slab("dark_prismarine", false) : "dark_prismarine");
            }
        }
        site.box(x - 1, DECK + 6, z - 1, x + 1, DECK + 6, z, "dark_prismarine");
        site.set(x, DECK + 7, z, Plan.slab("dark_prismarine", false));
    }

    /** A board to write on, six blocks wide, with a small roof and lamps. */
    private static void board(Site site, int x) {
        for (int side : new int[] {-1, 1}) {
            site.box(x + side * 4, DECK + 1, BOARD_ROW, x + side * 4, DECK + 5, BOARD_ROW, LOG);
            site.set(x + side * 4, DECK + 1, BOARD_ROW + 1, "potted_azalea_bush");
        }
        site.box(x - 3, DECK + 2, BOARD_ROW, x + 3, DECK + 5, BOARD_ROW, "dark_oak_planks");
        site.box(x - 3, DECK + 1, BOARD_ROW, x + 3, DECK + 1, BOARD_ROW, "stripped_dark_oak_log[axis=x]");
        for (int dx = -5; dx <= 5; dx++) {
            site.set(x + dx, DECK + 6, BOARD_ROW, "dark_prismarine");
            site.set(x + dx, DECK + 6, BOARD_ROW + 1, Plan.stairs("dark_prismarine", "north", false, false));
            site.set(x + dx, DECK + 6, BOARD_ROW - 1, Plan.stairs("dark_prismarine", "south", false, false));
        }
        for (int side : new int[] {-1, 1}) {
            site.set(x + side * 3, DECK + 5, BOARD_ROW + 1, Plan.lantern(true));
        }
    }

    /** Lanterns on chains between tall poles, all along the water. */
    private static void lights(Site site) {
        int row = Marina.NORTH - 3;
        for (int x = -63; x <= 63; x++) {
            if (Math.floorMod(x, 14) == 7) {
                site.box(x, DECK + 1, row, x, DECK + 6, row, "dark_oak_fence");
                site.set(x, DECK + 1, row, LOG);
                site.set(x, DECK + 7, row, Plan.lantern(false));
            } else {
                int hang = Math.abs(Math.floorMod(x, 14) - 7);
                site.set(x, DECK + 6, row, "iron_chain[axis=x,waterlogged=false]");
                if (hang % 2 == 0) {
                    site.set(x, DECK + 5, row, Plan.lantern(true));
                }
            }
        }
    }

    // ---------------------------------------------------------------- places to sit

    /** Grass with trees and flowers between the fountain and the two wings, with benches that look at the fountain. */
    private static void lawns(Site site, int half) {
        int x = half * 35;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -9; dz <= 9; dz++) {
                double corner = Math.pow(Math.abs(dx) / 4.6, 4) + Math.pow(Math.abs(dz) / 9.6, 4);
                if (corner > 1) {
                    continue;
                }
                boolean rim = Math.pow(Math.abs(dx) / 3.7, 4) + Math.pow(Math.abs(dz) / 8.7, 4) > 1;
                int z = FOUNTAIN - 3 + dz;
                site.set(x + dx, DECK, z, rim ? "cut_sandstone" : "grass_block");
                double kind = Harbour.chance(x + dx, z, 1325);
                if (!rim && kind < 0.5) {
                    site.set(
                            x + dx,
                            DECK + 1,
                            z,
                            kind < 0.28
                                    ? "short_grass"
                                    : kind < 0.34
                                            ? "allium"
                                            : kind < 0.4 ? "oxeye_daisy" : kind < 0.45 ? "poppy" : "cornflower");
                }
            }
        }
        Side side = new Side(site, 0);
        Greens.cherry(side, x, FOUNTAIN - 8, 5);
        Greens.cherry(side, x, FOUNTAIN + 2, 6);
        Side turned = new Side(site, half < 0 ? 3 : 1);
        for (int z : new int[] {FOUNTAIN - 7, FOUNTAIN + 1}) {
            // The side looks away from the fountain, so that the back of the bench is away from it, too.
            Quays.bench(turned, half < 0 ? z : -z, 29, "south");
        }
        for (int[] lamp : new int[][] {{27, FOUNTAIN - 19}, {27, FOUNTAIN + 13}, {15, FOUNTAIN - 24}}) {
            Quays.tall(site, half * lamp[0], lamp[1]);
        }
    }

    /** The trees along the way behind the fountain, with the backs of their benches to the road. */
    private static void avenue(Site site) {
        Side north = new Side(site, 2);
        for (int half : new int[] {-1, 1}) {
            for (int x : new int[] {12, 26, 68}) {
                Greens.bed(north, half * x, 71, 2);
                Greens.cherry(north, half * x, 71, 5);
            }
            for (int x : new int[] {19, 33}) {
                Quays.bench(north, half * x, 71, "south");
            }
            Greens.palm(north, half * 70, 26, 8, -half * 2, -1);
        }
    }

    /** A fire in the sand with two rings of logs around it: the place for stories. */
    private static void camp(Site site, int x, int z) {
        for (int dx = -10; dx <= 10; dx++) {
            for (int dz = -10; dz <= 10; dz++) {
                double away = Math.hypot(dx, dz);
                if (away <= 9.6) {
                    site.set(x + dx, DECK, z + dz, away > 8.6 ? "mud_bricks" : away < 2.6 ? "coarse_dirt" : "sand");
                }
            }
        }
        for (int[] at : new int[][] {{0, 0}, {1, 0}, {0, 1}, {-1, 0}, {0, -1}}) {
            site.set(
                    x + at[0],
                    DECK + 1,
                    z + at[1],
                    at[0] == 0 && at[1] == 0
                            ? "campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]"
                            : "campfire[facing=" + (at[0] == 0 ? "north" : "east")
                                    + ",lit=true,signal_fire=false,waterlogged=false]");
        }
        for (int i = 0; i < 24; i++) {
            double angle = Math.toRadians(i * 15);
            if (i % 6 == 0) {
                // The four ways to the fire.
                continue;
            }
            int logX = (int) Math.round(Math.cos(angle) * 5.2);
            int logZ = (int) Math.round(Math.sin(angle) * 5.2);
            site.set(x + logX, DECK + 1, z + logZ, seat(Math.cos(angle), Math.sin(angle)));
        }
        for (int[] at : new int[][] {{-7, -7}, {7, -7}, {-7, 7}, {7, 7}}) {
            site.box(x + at[0], DECK + 1, z + at[1], x + at[0], DECK + 3, z + at[1], POST);
            site.set(x + at[0], DECK + 4, z + at[1], Plan.lantern(false));
        }
        // Wood for the night, and a boat that will never swim again as a bench.
        for (int i = 0; i < 3; i++) {
            site.set(x - 9 + i, DECK + 1, z - 9, "spruce_log[axis=z]");
            if (i < 2) {
                site.set(x - 9 + i, DECK + 2, z - 9, "spruce_log[axis=z]");
            }
        }
    }

    /** Stairs with their back away from the fire. */
    private static String seat(double x, double z) {
        String back = Math.abs(x) > Math.abs(z) ? x > 0 ? "east" : "west" : z > 0 ? "south" : "north";
        return Plan.stairs("spruce", back, false, false);
    }

    /** An open tavern: a long bar below a roof of prismarine, and tables with sunshades before it. */
    private static void tavern(Site site, int x, int z) {
        for (int dx = -10; dx <= 10; dx++) {
            for (int dz = -14; dz <= 9; dz++) {
                boolean rim = Math.abs(dx) == 10 || dz == -14 || dz == 9;
                site.set(
                        x + dx,
                        DECK,
                        z + dz,
                        rim
                                ? "stripped_spruce_log[axis=" + (Math.abs(dx) == 10 ? "z" : "x") + "]"
                                : Streets.plank(site.x() + x + dx, z + dz));
            }
        }
        int back = z - 13;
        for (int dx = -8; dx <= 8; dx++) {
            boolean post = Math.abs(dx) == 8 || dx == 0;
            site.box(x + dx, DECK + 1, back, x + dx, DECK + 5, back, post ? LOG : "spruce_planks");
            if (!post) {
                // Shelves: barrels below, bottles and books above.
                site.set(x + dx, DECK + 1, back + 1, "barrel[facing=south,open=false]");
                site.set(
                        x + dx,
                        DECK + 3,
                        back + 1,
                        Math.floorMod(dx, 3) == 0
                                ? "bookshelf"
                                : "spruce_trapdoor[facing=south,half=bottom,open=false,powered=false,waterlogged=false]");
            }
            if (Math.abs(dx) <= 7) {
                site.set(
                        x + dx,
                        DECK + 1,
                        back + 5,
                        Math.abs(dx) == 7
                                ? "barrel[facing=up,open=false]"
                                : Plan.stairs("dark_oak", "north", true, false));
                if (Math.floorMod(dx, 3) == 0) {
                    // Stools at the bar.
                    site.set(x + dx, DECK + 1, back + 7, Plan.stairs("spruce", "south", false, false));
                }
            }
        }
        for (int side : new int[] {-1, 1}) {
            site.box(x + side * 8, DECK + 1, back + 6, x + side * 8, DECK + 4, back + 6, LOG);
            site.box(x + side * 8, DECK + 1, back + 1, x + side * 8, DECK + 1, back + 4, "spruce_planks");
            for (int i : new int[] {3, 6}) {
                site.set(x + side * i, DECK + 3, back + 5, Plan.lantern(true));
                site.set(x + side * i, DECK + 4, back + 5, "stripped_spruce_log[axis=x]");
            }
        }
        site.box(x - 8, DECK + 5, back + 6, x + 8, DECK + 5, back + 6, "stripped_dark_oak_log[axis=x]");
        // The roof goes down to the guests.
        for (int step = 0; step <= 8; step++) {
            for (int dx = -9; dx <= 9; dx++) {
                site.set(
                        x + dx,
                        DECK + 6 + (8 - step) / 3,
                        back - 1 + step,
                        (8 - step) % 3 == 2
                                ? "dark_prismarine"
                                : Math.abs(dx) == 9 ? "prismarine_bricks" : "dark_prismarine");
            }
        }
        for (int dx = -7; dx <= 7; dx += 7) {
            table(site, x + dx, z + 4, dx == 0 ? "cyan" : "orange");
        }
        table(site, x - 4, z - 1, "white");
        table(site, x + 4, z - 1, "white");
    }

    /** A round table below a sunshade, with a seat on every side. */
    private static void table(Site site, int x, int z, String colour) {
        site.box(x, DECK + 1, z, x, DECK + 3, z, POST);
        site.set(x, DECK + 1, z, "stripped_dark_oak_log[axis=y]");
        site.set(x, DECK + 2, z, POST);
        for (int[] way : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            site.set(x + way[0] * 2, DECK + 1, z + way[1] * 2, seat(way[0], way[1]));
            site.set(x + way[0], DECK + 1, z + way[1], Plan.slab("dark_oak", true));
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) + Math.abs(dz) <= 3) {
                    boolean inner = Math.abs(dx) + Math.abs(dz) <= 1;
                    site.set(
                            x + dx,
                            DECK + 4,
                            z + dz,
                            (Math.abs(dx) + Math.abs(dz)) % 2 == 0 ? colour + "_wool" : "white_wool");
                    if (inner && dx == 0 && dz == 0) {
                        site.set(x, DECK + 5, z, colour + "_carpet");
                    }
                }
            }
        }
    }
}
