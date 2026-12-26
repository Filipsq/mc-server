package pl.mchosting.server.lowisko;

/** What still stands above the waves: the temple whose roof is the market, the towers with their bridges, the dome. */
final class CityHeights {

    private static final int SEA = Harbour.SEA;
    private static final int DECK = Harbour.DECK;
    private static final int STREET = Ruins.STREET;

    /** The planks of the bridges: a mast passes under them. */
    private static final int BRIDGE = SEA + 13;

    private static final String BARREL = "barrel[facing=up,open=false]";
    private static final String GLOW = "ochre_froglight[axis=y]";

    private CityHeights() {}

    static void build(Site site) {
        temple(site);
        market(site);
        pier(site);
        stairTower(site);
        bridges(site);
        tower(site, 26, -17, 6, SEA + 33, false);
        tower(site, -9, -47, 6.6, SEA + 41, false);
        tower(site, -46, -20, 6, SEA + 27, false);
        tower(site, -40, 42, 5, SEA + 15, true);
        tower(site, 34, 50, 5.6, SEA + 22, false);
        tower(site, 62, 30, 4.6, SEA + 11, true);
        tower(site, -64, 8, 4.4, SEA + 17, true);
        tower(site, 22, -58, 4.6, SEA + 13, true);
        aqueduct(site);
        dome(site);
        top(site, 26, -17);
        top(site, -9, -47);
    }

    private static String brick(int x, int y, int z) {
        double band = Math.floorMod(y, 9);
        if (band == 0) {
            return "dark_prismarine";
        }
        return Site.mix(
                x,
                y,
                z,
                741,
                "prismarine_bricks",
                "stone_bricks",
                "stone_bricks",
                "mossy_stone_bricks",
                "prismarine",
                "cracked_stone_bricks");
    }

    /** A temple on the bottom of the sea; its roof has become the square of those who live here. */
    private static void temple(Site site) {
        site.box(-17, STREET + 1, -15, 17, STREET + 1, 15, "prismarine_bricks");
        site.box(-16, STREET + 2, -14, 16, STREET + 2, 14, "stone_bricks");
        for (int dx = -14; dx <= 14; dx += 7) {
            for (int dz : new int[] {-12, 12}) {
                column(site, dx, dz);
            }
        }
        for (int dz : new int[] {-6, 0, 6}) {
            column(site, -14, dz);
            column(site, 14, dz);
        }
        site.box(-8, STREET + 3, -6, 8, STREET + 14, 6, "dark_prismarine");
        site.box(-7, STREET + 3, -5, 7, STREET + 13, 5, "water");
        site.box(-8, STREET + 3, -2, 8, STREET + 9, 2, "water");
        site.lump(0, STREET + 6, 0, 2.6, 2.6, 2.6, Site.of("sea_lantern"));
        for (int dx = -15; dx <= 15; dx++) {
            for (int dz = -13; dz <= 13; dz++) {
                boolean rim = Math.abs(dx) == 15 || Math.abs(dz) == 13;
                site.set(dx, SEA - 3, dz, rim ? "dark_prismarine" : "stone_bricks");
                site.set(dx, SEA - 2, dz, "prismarine_bricks");
                site.set(dx, SEA - 1, dz, rim ? "gold_block" : "prismarine_bricks");
                site.set(dx, SEA, dz, "prismarine_bricks");
                double ring = Math.hypot(dx, dz);
                double angle = Math.atan2(dz, dx) * 4 / Math.PI;
                boolean ray = ring < 8 && Math.abs(angle - Math.round(angle)) * ring < 0.7 * (1 - ring / 9) + 0.25;
                double worn = Harbour.chance(Ruins.X + dx, Ruins.Z + dz, 742);
                site.set(
                        dx,
                        DECK,
                        dz,
                        rim
                                ? "dark_prismarine"
                                : ray
                                        ? "gold_block"
                                        : Math.abs(ring - 9) < 0.6
                                                ? "dark_prismarine"
                                                : worn < 0.16
                                                        ? "mossy_stone_bricks"
                                                        : worn < 0.6 ? "stone_bricks" : "prismarine_bricks");
            }
        }
        // Columns that once stood on the roof, each broken at another height.
        int[][] columns = {
            {-14, -12, 7},
            {-14, 12, 9},
            {14, -12, 5},
            {14, 12, 8},
            {-14, -5, 3},
            {-14, 6, 6},
            {14, 6, 2},
            {6, 12, 3},
            {4, -12, 6},
            {11, -12, 6}
        };
        for (int[] column : columns) {
            site.box(column[0], DECK + 1, column[1], column[0], DECK + column[2], column[1], "quartz_pillar[axis=y]");
            site.set(
                    column[0],
                    DECK + column[2] + 1,
                    column[1],
                    column[2] > 5 ? "chiseled_stone_bricks" : "stone_brick_slab[type=bottom,waterlogged=false]");
        }
        site.box(4, DECK + 7, -12, 11, DECK + 7, -12, "chiseled_stone_bricks");
        site.box(4, DECK + 8, -12, 11, DECK + 8, -12, "oxidized_cut_copper_slab[type=bottom,waterlogged=false]");
    }

    private static void column(Site site, int dx, int dz) {
        for (int y = STREET + 3; y <= SEA - 4; y++) {
            boolean head = y <= STREET + 3 || y >= SEA - 5;
            site.round(dx, y, dz, 0, head ? 2 : 1.45, head ? "dark_prismarine" : "quartz_pillar[axis=y]");
        }
    }

    /** The stalls of the sellers under sails of blue cloth, fires in bowls and a crown that has fallen from a giant. */
    private static void market(Site site) {
        for (int[] stall : new int[][] {{5, 0}, {-5, 1}}) {
            int z = stall[0];
            for (int dx : new int[] {-12, -6}) {
                for (int dz : new int[] {z - 2, z + 2}) {
                    site.box(dx, DECK + 1, dz, dx, DECK + (dx == -12 ? 4 : 3), dz, "prismarine_wall");
                }
            }
            for (int dx = -13; dx <= -5; dx++) {
                for (int dz = z - 3; dz <= z + 3; dz++) {
                    String cloth =
                            Math.floorMod(dz, 3) == 0 ? "white_wool" : stall[1] == 0 ? "cyan_wool" : "light_blue_wool";
                    site.set(dx, DECK + (dx < -9 ? 5 : 4), dz, cloth);
                }
            }
            String[] goods = stall[1] == 0
                    ? new String[] {BARREL, "powder_snow_cauldron[level=3]", "composter[level=0]", BARREL}
                    : new String[] {"fletching_table", BARREL, "smithing_table", BARREL};
            for (int at = 0; at < goods.length; at++) {
                site.set(-7, DECK + 1, z - 2 + at, goods[at]);
            }
            site.set(-7, DECK + 2, z - 1, "soul_lantern[hanging=false,waterlogged=false]");
            site.set(-10, DECK + 4, z, "prismarine_wall");
            site.set(-10, DECK + 3, z, Plan.lantern(true));
            site.set(-12, DECK + 1, z, BARREL);
            site.set(-12, DECK + 2, z, "composter[level=0]");
        }
        for (int[] bowl : new int[][] {{10, -8}, {10, 9}, {-2, 10}, {0, -9}}) {
            site.set(bowl[0], DECK + 1, bowl[1], "prismarine_wall");
            site.set(bowl[0], DECK + 2, bowl[1], "chiseled_stone_bricks");
            site.set(
                    bowl[0],
                    DECK + 3,
                    bowl[1],
                    "soul_campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]");
        }
        // The crown.
        for (int step = 0; step < 24; step++) {
            double angle = step * Math.PI / 12;
            int dx = 5 + (int) Math.round(Math.cos(angle) * 2.6);
            int dz = 7 + (int) Math.round(Math.sin(angle) * 2.6);
            site.set(dx, DECK + 1, dz, "gold_block");
            if (step % 4 == 0) {
                site.set(dx, DECK + 2, dz, "gold_block");
                site.set(dx, DECK + 3, dz, step % 8 == 0 ? "sea_lantern" : "gold_block");
            }
        }
    }

    private static void pier(Site site) {
        for (int dx = 15; dx <= 28; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                site.set(
                        dx,
                        DECK,
                        dz,
                        Math.floorMod(dx, 4) == 0
                                ? "dark_prismarine"
                                : Site.mix(dx, 0, dz, 751, "prismarine_bricks", "stone_bricks", "prismarine"));
            }
            if (Math.floorMod(dx, 6) == 4) {
                for (int dz : new int[] {-2, 2}) {
                    site.box(dx, STREET + 1, dz, dx, DECK, dz, "prismarine_bricks");
                    if (dz < 0) {
                        site.set(dx, DECK + 1, dz, "prismarine_wall");
                        site.set(dx, DECK + 2, dz, "soul_lantern[hanging=false,waterlogged=false]");
                    }
                }
            }
        }
        way(site, 29, 0, "east");
        way(site, 18, -2, "north");
        way(site, -16, -3, "west");
        way(site, -4, 14, "south");
    }

    /** A ladder out of the water against the wall behind it. */
    private static void way(Site site, int dx, int dz, String facing) {
        int backX = dx + (facing.equals("west") ? 1 : facing.equals("east") ? -1 : 0);
        int backZ = dz + (facing.equals("north") ? 1 : facing.equals("south") ? -1 : 0);
        site.box(backX, SEA - 2, backZ, backX, DECK, backZ, "prismarine_bricks");
        site.ladder(dx, dz, facing, SEA - 2, DECK);
    }

    /** The tower beside the square: inside, steps lead up to the bridges. */
    private static void stairTower(Site site) {
        for (int dx = -13; dx <= -5; dx++) {
            for (int dz = -21; dz <= -13; dz++) {
                boolean wall = dx == -13 || dx == -5 || dz == -21 || dz == -13;
                boolean corner = (dx == -13 || dx == -5) && (dz == -21 || dz == -13);
                for (int y = STREET + 1; y <= BRIDGE + 8; y++) {
                    if (wall) {
                        boolean slit = !corner && y > DECK && y % 6 == 0 && (dx + dz) % 3 == 0;
                        site.set(dx, y, dz, corner ? "dark_prismarine" : slit ? "iron_bars" : brick(dx, y, dz));
                    } else if (y > DECK) {
                        site.set(dx, y, dz, "air");
                    } else if (y == DECK) {
                        site.set(dx, y, dz, "stone_bricks");
                    }
                }
            }
        }
        int[][] steps = {
            {-10, -14},
            {-11, -14},
            {-12, -14},
            {-12, -15},
            {-12, -16},
            {-12, -17},
            {-12, -18},
            {-12, -19},
            {-12, -20},
            {-11, -20},
            {-10, -20}
        };
        for (int at = 0; at < steps.length; at++) {
            site.box(steps[at][0], DECK + 1, steps[at][1], steps[at][0], DECK + 1 + at, steps[at][1], "stone_bricks");
        }
        for (int dx = -9; dx <= -6; dx++) {
            site.box(dx, BRIDGE, -20, dx, BRIDGE, -14, "prismarine_bricks");
        }
        site.set(-7, DECK + 1, -19, GLOW);
        site.set(-7, BRIDGE - 1, -17, GLOW);
        site.box(-9, DECK + 1, -13, -9, DECK + 3, -13, "air");
        site.box(-5, BRIDGE + 1, -18, -5, BRIDGE + 3, -16, "air");
        site.box(-10, BRIDGE + 1, -21, -8, BRIDGE + 3, -21, "air");
        site.box(-10, BRIDGE, -21, -8, BRIDGE, -21, "prismarine_bricks");
        site.set(-10, BRIDGE - 1, -21, "prismarine_bricks");
        for (int step = 0; step <= 5; step++) {
            for (int dx = -14 + step; dx <= -4 - step; dx++) {
                for (int dz = -22 + step; dz <= -12 - step; dz++) {
                    boolean edge = dx == -14 + step || dx == -4 - step || dz == -22 + step || dz == -12 - step;
                    if (edge) {
                        site.set(dx, BRIDGE + 9 + step, dz, "oxidized_cut_copper");
                    }
                }
            }
        }
        site.set(-9, BRIDGE + 15, -17, "lightning_rod[facing=up,powered=false,waterlogged=false]");
        site.set(-6, BRIDGE + 1, -20, "soul_lantern[hanging=false,waterlogged=false]");
    }

    /** Two bridges of stone; one of them has lost some of its rail. */
    private static void bridges(Site site) {
        for (int dx = -5; dx <= 21; dx++) {
            plank(site, dx, -17, true);
        }
        for (int dz = -41; dz <= -21; dz++) {
            plank(site, -9, dz, false);
        }
    }

    private static void plank(Site site, int dx, int dz, boolean alongX) {
        for (int side = -2; side <= 2; side++) {
            int px = dx + (alongX ? 0 : side);
            int pz = dz + (alongX ? side : 0);
            boolean rail = Math.abs(side) == 2;
            int along = alongX ? dx : dz;
            if (rail) {
                site.set(px, BRIDGE, pz, "dark_prismarine");
                if (Harbour.chance(along, side, 761) < 0.72 && !(alongX && along >= 4 && along <= 8 && side < 0)) {
                    site.set(px, BRIDGE + 1, pz, "stone_brick_wall");
                    if (Math.floorMod(along, 7) == 0) {
                        site.set(px, BRIDGE + 2, pz, "soul_lantern[hanging=false,waterlogged=false]");
                    }
                }
            } else {
                site.set(
                        px,
                        BRIDGE,
                        pz,
                        Site.mix(px, 1, pz, 762, "stone_bricks", "prismarine_bricks", "mossy_stone_bricks"));
            }
        }
    }

    /** A round tower from the street up into the storm, with a dome of green copper or broken off. */
    private static void tower(Site site, int cx, int cz, double wide, int top, boolean broken) {
        int reach = (int) Math.ceil(wide) + 1;
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                double away = Math.hypot(dx, dz);
                int x = Ruins.X + cx + dx;
                int z = Ruins.Z + cz + dz;
                for (int y = STREET + 1; y <= top; y++) {
                    double here = wide + (y < STREET + 5 ? 1 : 0) - (y - STREET) * 0.012;
                    boolean gone = broken && y > top - 11 && Harbour.noise(x + 7, z + 3, 4, 771) * 12 + top - 11 < y;
                    if (away > here || away < here - 1.35 || gone) {
                        continue;
                    }
                    int turn = (int) Math.round(Math.atan2(dz, dx) * 4 / Math.PI);
                    boolean window = y % 9 >= 4
                            && y % 9 <= 6
                            && Math.abs(Math.atan2(dz, dx) - turn * Math.PI / 4) * away < 0.55
                            && Math.floorMod(turn + y / 9, 2) == 0;
                    boolean lit = Harbour.chance(turn + cx, y / 9 + cz, 772) < 0.75;
                    site.set(cx + dx, y, cz + dz, window ? lit ? GLOW : "iron_bars" : brick(x, y, z));
                }
            }
        }
        if (broken) {
            return;
        }
        int gallery = top - 9;
        site.round(cx, gallery, cz, wide - 1.5, wide + 1.3, "dark_prismarine");
        for (int step = 0; step < 48; step++) {
            double angle = step * Math.PI / 24;
            int dx = (int) Math.round(Math.cos(angle) * wide * 0.96);
            int dz = (int) Math.round(Math.sin(angle) * wide * 0.96);
            if (step % 6 != 0) {
                site.box(cx + dx, gallery + 2, cz + dz, cx + dx, gallery + 5, cz + dz, "air");
            }
        }
        site.round(cx, top, cz, 0, wide + 0.9, "dark_prismarine");
        site.shell(
                cx,
                top + 0.5,
                cz,
                wide + 0.7,
                wide * 1.15,
                wide + 0.7,
                0.8,
                (x, y, z) -> y <= top
                        ? null
                        : Site.mix(
                                x,
                                y,
                                z,
                                773,
                                "oxidized_copper",
                                "oxidized_copper",
                                "weathered_copper",
                                "oxidized_cut_copper"));
        int spire = top + (int) (wide * 1.15) + 1;
        site.box(cx, spire - 1, cz, cx, spire + 2, cz, "gold_block");
        site.set(cx, spire + 3, cz, "lightning_rod[facing=up,powered=false,waterlogged=false]");
        site.round(cx, gallery + 1, cz, 0, 1.4, "chiseled_stone_bricks");
        site.round(cx, gallery + 2, cz, 0, 1.4, GLOW);
        site.round(cx, gallery, cz, 0, wide - 1, "prismarine_bricks");
    }

    /** The room at the end of a bridge: a floor, a door towards the bridge and light. */
    private static void top(Site site, int cx, int cz) {
        site.round(cx, BRIDGE, cz, 0, 5, "stone_bricks");
        site.round(cx, BRIDGE, cz, 2, 3, "gold_block");
        for (int y = BRIDGE + 1; y <= BRIDGE + 4; y++) {
            site.round(cx, y, cz, 0, 4.3, "air");
        }
        if (cx > 0) {
            site.box(cx - 7, BRIDGE + 1, cz - 1, cx - 4, BRIDGE + 3, cz + 1, "air");
            site.box(cx - 7, BRIDGE, cz - 1, cx - 4, BRIDGE, cz + 1, "stone_bricks");
        } else {
            site.box(cx - 1, BRIDGE + 1, cz + 4, cx + 1, BRIDGE + 3, cz + 7, "air");
            site.box(cx - 1, BRIDGE, cz + 4, cx + 1, BRIDGE, cz + 7, "stone_bricks");
        }
        site.round(cx, BRIDGE + 5, cz, 0, 5, "prismarine_bricks");
        site.set(cx, BRIDGE + 4, cz, "soul_lantern[hanging=true,waterlogged=false]");
        for (int[] thing : new int[][] {{-3, 2}, {2, 3}, {3, -2}}) {
            site.set(cx + thing[0], BRIDGE + 1, cz + thing[1], "bookshelf");
            site.set(cx + thing[0], BRIDGE + 2, cz + thing[1], thing[0] > 2 ? GLOW : "bookshelf");
        }
        site.set(cx, BRIDGE + 1, cz, "lectern[facing=south,has_book=false,powered=false]");
    }

    /** What is left of the water bridge in the west: a row of tall arches with a gap. */
    private static void aqueduct(Site site) {
        for (int dz = -62; dz <= 30; dz++) {
            int dx = -62 + (int) Math.round(3 * Math.sin(dz / 20.0)) - Math.max(0, -40 - dz) / 3;
            boolean gap = dz > -34 && dz < -12;
            int along = Math.floorMod(dz, 12);
            double arch = Math.abs(along - 6) / 6.0;
            int low = SEA
                    + 7
                    + (int) (6 * Math.sqrt(1 - Math.pow(Math.min(1, (6 - Math.abs(along - 6)) / 6.0), 2)) * -1 + 6);
            if (gap && Harbour.chance(dx, dz, 781) > 0.1) {
                continue;
            }
            for (int side = -1; side <= 1; side++) {
                if (arch > 0.66) {
                    site.box(dx + side, STREET + 1, dz, dx + side, SEA + 14, dz, "stone_bricks");
                }
                for (int y = low; y <= SEA + 15; y++) {
                    site.set(dx + side, y, dz, brick(dx + side, y, dz));
                }
                if (side != 0 && Harbour.chance(dz, side, 782) < 0.8) {
                    site.set(dx + side, SEA + 16, dz, "dark_prismarine");
                }
            }
        }
    }

    /** A dome of glass half in the water; under it the last garden of the city still blooms. */
    private static void dome(Site site) {
        int cx = -6;
        int cz = 33;
        double wide = 13.5;
        for (int dx = -14; dx <= 14; dx++) {
            for (int dz = -14; dz <= 14; dz++) {
                double flat = Math.hypot(dx, dz);
                for (int y = STREET + 1; y <= SEA + 16; y++) {
                    double shell = y <= SEA ? flat : Math.hypot(flat, (y - SEA) * 0.92);
                    if (shell > wide + 0.5) {
                        continue;
                    }
                    double turn = Math.atan2(dz, dx) / (Math.PI / 6);
                    boolean rib = Math.abs(turn - Math.round(turn)) * (Math.PI / 6) * flat < 0.7 || flat < 1.5;
                    if (shell >= wide - 0.75) {
                        boolean band = y == SEA - 8 || y == DECK || y == SEA + 7;
                        site.set(
                                cx + dx,
                                y,
                                cz + dz,
                                rib || band
                                        ? "oxidized_copper"
                                        : y <= SEA - 4 ? brick(dx, y, dz) : "cyan_stained_glass");
                    } else if (y > DECK) {
                        site.set(cx + dx, y, cz + dz, "air");
                    } else if (y == DECK) {
                        garden(site, cx + dx, cz + dz, flat);
                    } else if (y >= SEA - 1) {
                        site.set(cx + dx, y, cz + dz, "dirt");
                    }
                }
            }
        }
        site.box(cx, SEA + 15, cz, cx, SEA + 18, cz, "gold_block");
        // The way from the square to its door.
        for (int dz = 14; dz <= 21; dz++) {
            for (int dx = cx - 2; dx <= cx + 2; dx++) {
                boolean rail = Math.abs(dx - cx) == 2;
                site.set(dx, DECK, dz, rail ? "dark_prismarine" : "stone_bricks");
                if (rail && dz % 3 == 0 && dz < 20) {
                    site.set(dx, DECK + 1, dz, "prismarine_wall");
                    site.set(dx, DECK + 2, dz, "soul_lantern[hanging=false,waterlogged=false]");
                }
                if (!rail) {
                    site.box(dx, DECK + 1, dz, dx, DECK + 3, dz, "air");
                }
            }
        }
        tree(site, cx, DECK, cz);
        for (int[] light : new int[][] {{-8, -4}, {8, 5}, {-7, 6}, {7, -6}}) {
            site.set(cx + light[0], DECK + 1, cz + light[1], "prismarine_wall");
            site.set(cx + light[0], DECK + 2, cz + light[1], "sea_lantern");
        }
    }

    private static void garden(Site site, int dx, int dz, double flat) {
        double roll = Harbour.chance(Ruins.X + dx, Ruins.Z + dz, 791);
        boolean path = Math.abs(dx + 6) <= 1 || Math.abs(flat - 7) < 0.8;
        site.set(dx, DECK, dz, path ? "prismarine_bricks" : "grass_block[snowy=false]");
        if (path) {
            return;
        }
        if (roll < 0.3) {
            site.set(dx, DECK + 1, dz, "short_grass");
        } else if (roll < 0.62) {
            String[] flowers = {"allium", "pink_tulip", "cornflower", "orange_tulip", "oxeye_daisy"};
            site.set(dx, DECK + 1, dz, Site.patch(Ruins.X + dx, Ruins.Z + dz, 4, 792, flowers));
        } else if (roll > 0.95) {
            site.set(dx, DECK + 1, dz, "flowering_azalea_leaves[persistent=true]");
        }
    }

    /** An old tree in blossom under the glass. */
    private static void tree(Site site, int cx, int ground, int cz) {
        String wood = "cherry_log[axis=y]";
        site.beam(cx, ground + 1, cz, cx + 1, ground + 6, cz, 0.9, Site.of(wood));
        site.beam(cx + 1, ground + 6, cz, cx - 3, ground + 9, cz + 2, 0.5, Site.of(wood));
        site.beam(cx + 1, ground + 6, cz, cx + 4, ground + 9, cz - 2, 0.5, Site.of(wood));
        for (double[] crown : new double[][] {{-3, 9.5, 2, 3.4}, {4, 9.5, -2, 3.2}, {0.5, 10.5, 0, 3}}) {
            site.lump(
                    cx + crown[0],
                    ground + crown[1],
                    cz + crown[2],
                    crown[3],
                    crown[3] * 0.62,
                    crown[3],
                    (x, y, z) -> Harbour.chance(x + y, z - y, 793) < 0.86
                                    && site.plan().at(x, y, z).equals("air")
                            ? "cherry_leaves[persistent=true]"
                            : null);
        }
    }
}
