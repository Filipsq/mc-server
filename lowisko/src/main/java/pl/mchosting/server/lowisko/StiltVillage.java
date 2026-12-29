package pl.mchosting.server.lowisko;

import java.util.List;

/** The village in the lagoon: a round market deck under a roof of thatch, and huts on stilts joined by plank walks. */
final class StiltVillage {

    private static final int SEA = Harbour.SEA;
    private static final int DECK = Harbour.DECK;
    private static final String PILE = "jungle_log[axis=y]";
    private static final String BARREL = "barrel[facing=up,open=false]";
    private static final String THATCH = "hay_block[axis=y]";

    private StiltVillage() {}

    static List<Isle.Stand> stands() {
        int x = Reef.X;
        int z = Reef.Z;
        return List.of(
                new Isle.Stand(Isle.Role.RYBAK, Island.ZATOKA, x - 4.5, DECK + 1, z - 3.5, -90),
                new Isle.Stand(Isle.Role.WEDKARZ, Island.ZATOKA, x - 4.5, DECK + 1, z + 4.5, -90),
                new Isle.Stand(Isle.Role.SZKUTNIK, Island.ZATOKA, x + 34.5, DECK + 1, z + 3.5, 180));
    }

    static void build(Site site) {
        alongX(site, -31, -9, 0);
        alongX(site, 9, 33, 0);
        alongZ(site, -31, -9, 0);
        alongZ(site, 9, 31, 0);
        alongZ(site, -24, -1, -30);
        market(site);
        pierHead(site);
        hut(site, -7, -19, 3, 3, "east", "pink");
        hut(site, 7, -26, 3, 3, "west", "yellow");
        hut(site, -18, 7, 4, 3, "north", "light_blue");
        hut(site, -19, -7, 3, 3, "south", "orange");
        tower(site, 13, 43);
        ladders(site);
    }

    private static String plank(int x, int y, int z) {
        return Site.mix(
                x,
                y,
                z,
                251,
                "jungle_planks",
                "jungle_planks",
                "jungle_planks",
                "jungle_planks",
                "stripped_jungle_log[axis=x]");
    }

    /** A walk of planks three blocks wide along x, on piles, with lights on posts beside it. */
    private static void alongX(Site site, int x1, int x2, int z) {
        for (int x = x1; x <= x2; x++) {
            for (int side = -1; side <= 1; side++) {
                board(site, x, z + side, Math.floorMod(x, 5) == 0, "z");
            }
            if (Math.floorMod(x, 5) == 0) {
                post(site, x, z - 2, Math.floorMod(x, 10) == 0);
                post(site, x, z + 2, Math.floorMod(x, 10) == 5);
            }
        }
    }

    private static void alongZ(Site site, int z1, int z2, int x) {
        for (int z = z1; z <= z2; z++) {
            for (int side = -1; side <= 1; side++) {
                board(site, x + side, z, Math.floorMod(z, 5) == 0, "x");
            }
            if (Math.floorMod(z, 5) == 0) {
                post(site, x - 2, z, Math.floorMod(z, 10) == 0);
                post(site, x + 2, z, Math.floorMod(z, 10) == 5);
            }
        }
    }

    private static void board(Site site, int x, int z, boolean beam, String across) {
        if (site.floor(x, z) < DECK) {
            site.set(
                    x,
                    DECK,
                    z,
                    beam ? "stripped_jungle_log[axis=" + across + "]" : plank(site.x() + x, DECK, site.z() + z));
        }
    }

    private static void post(Site site, int x, int z, boolean light) {
        if (site.floor(x, z) >= DECK) {
            return;
        }
        site.pile(x, z, DECK, PILE);
        if (light) {
            site.box(x, DECK + 1, z, x, DECK + 2, z, "jungle_fence");
            site.set(x, DECK + 3, z, Plan.lantern(false));
        }
    }

    /** The market: an open hall with a pointed roof, a window in its floor and the counters of the sellers. */
    private static void market(Site site) {
        for (int dx = -11; dx <= 11; dx++) {
            for (int dz = -11; dz <= 11; dz++) {
                double away = Math.hypot(dx, dz);
                if (away > 10.6) {
                    continue;
                }
                boolean rim = away > 9.6;
                String floor = away < 2.3
                        ? "glass"
                        : away < 3.2 || rim ? "stripped_jungle_log[axis=x]" : plank(site.x() + dx, DECK, site.z() + dz);
                site.set(dx, DECK, dz, floor);
            }
        }
        for (int at = 0; at < 16; at++) {
            double angle = (at + 0.5) * Math.PI / 8;
            int dx = (int) Math.round(Math.cos(angle) * 10.4);
            int dz = (int) Math.round(Math.sin(angle) * 10.4);
            site.pile(dx, dz, DECK, PILE);
            if (at % 2 == 1) {
                site.box(dx, DECK + 1, dz, dx, DECK + 1, dz, "jungle_fence");
                site.set(dx, DECK + 2, dz, Plan.lantern(false));
            }
        }
        for (int at = 0; at < 8; at++) {
            double angle = (at + 0.5) * Math.PI / 4;
            int dx = (int) Math.round(Math.cos(angle) * 7);
            int dz = (int) Math.round(Math.sin(angle) * 7);
            site.box(dx, DECK + 1, dz, dx, DECK + 5, dz, "stripped_jungle_log[axis=y]");
        }
        double[] rings = {9.4, 8.5, 7.5, 6.5, 5.4, 4.4, 3.5, 2.7, 2, 1.4, 0.8};
        for (int step = 0; step < rings.length; step++) {
            double inner = step + 1 < rings.length ? rings[step + 1] - 0.7 : 0;
            site.round(0, DECK + 5 + step, 0, Math.max(0, inner), rings[step], THATCH);
        }
        site.round(0, DECK + 5, 0, 8.6, 9.6, "bamboo_mosaic");
        site.box(0, DECK + 16, 0, 0, DECK + 18, 0, "bamboo_fence");
        site.box(-6, DECK + 6, 0, 6, DECK + 6, 0, "stripped_jungle_log[axis=x]");
        site.box(0, DECK + 6, -6, 0, DECK + 6, 6, "stripped_jungle_log[axis=z]");
        for (int[] light : new int[][] {{4, 0}, {-4, 0}, {0, 4}, {0, -4}}) {
            site.set(light[0], DECK + 5, light[1], "jungle_fence");
            site.set(light[0], DECK + 4, light[1], Plan.lantern(true));
        }
        String[] fish = {BARREL, "powder_snow_cauldron[level=3]", "composter[level=0]", BARREL};
        String[] rods = {"fletching_table", BARREL, "bamboo_block[axis=y]", BARREL};
        for (int at = 0; at < 4; at++) {
            site.set(-3, DECK + 1, -5 + at, fish[at]);
            site.set(-3, DECK + 1, 3 + at, rods[at]);
        }
        site.set(-3, DECK + 2, -5, Plan.lantern(false));
        site.set(-3, DECK + 2, 6, Plan.lantern(false));
        site.set(-6, DECK + 1, -5, BARREL);
        site.set(-6, DECK + 2, -5, "composter[level=0]");
        site.box(-6, DECK + 1, 5, -6, DECK + 3, 5, "bamboo_block[axis=y]");
        site.set(-5, DECK + 1, 6, BARREL);
    }

    /** The end of the pier with the shed of the boat builder. */
    private static void pierHead(Site site) {
        for (int dx = 32; dx <= 39; dx++) {
            for (int dz = -4; dz <= 5; dz++) {
                boolean rim = dx == 32 || dx == 39 || dz == -4 || dz == 5;
                site.set(
                        dx,
                        DECK,
                        dz,
                        rim
                                ? "stripped_jungle_log[axis=" + (dz == -4 || dz == 5 ? "x" : "z") + "]"
                                : plank(site.x() + dx, DECK, site.z() + dz));
            }
        }
        for (int[] pile : new int[][] {{32, -5}, {36, -5}, {39, -5}, {32, 6}, {36, 6}, {39, 6}, {40, -2}, {40, 3}}) {
            site.pile(pile[0], pile[1], DECK, PILE);
        }
        site.set(39, DECK + 1, -4, "jungle_fence");
        site.set(39, DECK + 2, -4, Plan.lantern(false));
        for (int dx : new int[] {32, 37}) {
            site.box(dx, DECK + 1, 5, dx, DECK + 3, 5, "stripped_jungle_log[axis=y]");
            site.box(dx, DECK + 1, 2, dx, DECK + 3, 2, "jungle_fence");
        }
        // An awning in the stripes of a beach tent.
        for (int dx = 31; dx <= 38; dx++) {
            String cloth = Math.floorMod(dx, 2) == 0 ? "pink_wool" : "white_wool";
            site.set(dx, DECK + 4, 2, cloth);
            site.set(dx, DECK + 4, 3, cloth);
            site.set(dx, DECK + 5, 4, cloth);
            site.set(dx, DECK + 5, 5, cloth);
            site.set(dx, DECK + 4, 6, cloth);
        }
        site.box(33, DECK + 1, 5, 36, DECK + 1, 5, "jungle_planks");
        site.set(33, DECK + 2, 5, BARREL);
        site.set(36, DECK + 2, 5, "composter[level=0]");
        site.set(35, DECK + 4, 4, "jungle_fence");
        site.set(35, DECK + 3, 4, Plan.lantern(true));
    }

    /** A hut on stilts: a deck around it, walls of cane, open windows with light behind and a tall roof of thatch. */
    private static void hut(Site site, int cx, int cz, int rx, int rz, String door, String colour) {
        for (int dx = -rx - 2; dx <= rx + 2; dx++) {
            for (int dz = -rz - 2; dz <= rz + 2; dz++) {
                boolean rim = Math.abs(dx) == rx + 2 || Math.abs(dz) == rz + 2;
                boolean corner = Math.abs(dx) == rx + 2 && Math.abs(dz) == rz + 2;
                site.set(
                        cx + dx,
                        DECK,
                        cz + dz,
                        rim
                                ? "stripped_jungle_log[axis=" + (Math.abs(dz) == rz + 2 ? "x" : "z") + "]"
                                : plank(site.x() + cx + dx, DECK, site.z() + cz + dz));
                if (corner || rim && (dx == 0 || dz == 0)) {
                    site.pile(cx + dx, cz + dz, DECK - 1, PILE);
                }
            }
        }
        for (int dx = -rx; dx <= rx; dx++) {
            for (int dz = -rz; dz <= rz; dz++) {
                boolean edgeX = Math.abs(dx) == rx;
                boolean edgeZ = Math.abs(dz) == rz;
                if (!edgeX && !edgeZ) {
                    continue;
                }
                boolean corner = edgeX && edgeZ;
                boolean window = !corner && (edgeX ? Math.abs(dz) == 1 : Math.abs(dx) == 1 || Math.abs(dx) == rx - 1);
                for (int y = DECK + 1; y <= DECK + 4; y++) {
                    boolean hole = window && y == DECK + 2;
                    site.set(
                            cx + dx,
                            y,
                            cz + dz,
                            corner
                                    ? PILE
                                    : hole
                                            ? "bamboo_fence"
                                            : y == DECK + 4
                                                    ? "stripped_jungle_log[axis=" + (edgeZ ? "x" : "z") + "]"
                                                    : "bamboo_block[axis=y]");
                }
            }
        }
        int wayX = door.equals("east") ? 1 : door.equals("west") ? -1 : 0;
        int wayZ = door.equals("south") ? 1 : door.equals("north") ? -1 : 0;
        int doorX = cx + wayX * rx;
        int doorZ = cz + wayZ * rz;
        site.box(doorX, DECK + 1, doorZ, doorX, DECK + 3, doorZ, "air");
        site.set(doorX + wayX + wayZ, DECK + 3, doorZ + wayZ + wayX, Plan.lantern(true));
        site.set(doorX + wayX + wayZ, DECK + 4, doorZ + wayZ + wayX, "jungle_fence");
        // Inside: a lamp, a bed of wool, a rug and a table.
        site.box(cx - rx, DECK + 5, cz, cx + rx, DECK + 5, cz, "stripped_jungle_log[axis=x]");
        site.set(cx, DECK + 4, cz, Plan.lantern(true));
        site.set(cx - wayX * (rx - 1) + wayZ, DECK + 1, cz - wayZ * (rz - 1) + wayX, colour + "_wool");
        site.set(cx - wayX * (rx - 1) - wayZ, DECK + 1, cz - wayZ * (rz - 1) - wayX, BARREL);
        site.set(cx, DECK + 1, cz, colour + "_carpet");
        thatch(site, cx, cz, rx, rz, DECK + 4);
        // Cloth hung over the rail beside the door.
        site.set(doorX + wayX * 2 - 2 * wayZ, DECK + 1, doorZ + wayZ * 2 - 2 * wayX, "jungle_fence");
        site.set(doorX + wayX * 2 - 2 * wayZ, DECK + 2, doorZ + wayZ * 2 - 2 * wayX, Plan.lantern(false));
    }

    /** A roof that hangs two blocks over the walls and grows steeper towards its top. */
    private static void thatch(Site site, int cx, int cz, int rx, int rz, int y) {
        int[] inset = {0, 1, 2, 3, 3, 4, 4, 5, 5, 6, 6};
        for (int step = 0; step < inset.length; step++) {
            int halfX = rx + 2 - inset[step];
            int halfZ = rz + 2 - inset[step];
            if (halfX < 0 || halfZ < 0) {
                break;
            }
            for (int dx = -halfX; dx <= halfX; dx++) {
                for (int dz = -halfZ; dz <= halfZ; dz++) {
                    boolean edge = Math.abs(dx) == halfX || Math.abs(dz) == halfZ;
                    boolean corner = Math.abs(dx) == halfX && Math.abs(dz) == halfZ;
                    if (edge && !(corner && step == 0)) {
                        site.set(cx + dx, y + step, cz + dz, step == 0 ? "bamboo_mosaic" : THATCH);
                    }
                }
            }
        }
    }

    /** A lookout of cane on the highest dune, to be seen from far away. */
    private static void tower(Site site, int cx, int cz) {
        int ground = site.floor(cx, cz);
        int top = ground + 13;
        for (int dx : new int[] {-2, 2}) {
            for (int dz : new int[] {-2, 2}) {
                for (int y = site.floor(cx + dx, cz + dz) + 1; y <= top + 4; y++) {
                    site.set(cx + dx, y, cz + dz, y > top ? "jungle_fence" : PILE);
                }
            }
        }
        for (int level = ground + 4; level < top; level += 4) {
            site.box(cx - 1, level, cz - 2, cx + 1, level, cz - 2, "bamboo_block[axis=x]");
            site.box(cx - 1, level, cz + 2, cx + 1, level, cz + 2, "bamboo_block[axis=x]");
            site.box(cx - 2, level, cz - 1, cx - 2, level, cz + 1, "bamboo_block[axis=z]");
            site.box(cx + 2, level, cz - 1, cx + 2, level, cz + 1, "bamboo_block[axis=z]");
        }
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                boolean rim = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                site.set(cx + dx, top, cz + dz, rim ? "stripped_jungle_log[axis=x]" : "bamboo_planks");
                if (rim) {
                    site.set(cx + dx, top + 1, cz + dz, "bamboo_fence");
                }
            }
        }
        for (int y = ground + 1; y <= top; y++) {
            site.set(cx, y, cz + 1, "bamboo_block[axis=y]");
            site.set(cx, y, cz, Plan.ladder("north", false));
        }
        site.set(cx, top + 1, cz + 1, "bamboo_block[axis=y]");
        site.set(cx, top + 2, cz + 1, Plan.lantern(false));
        site.set(cx, ground, cz, "grass_block[snowy=false]");
        double[] rings = {4.3, 3.4, 2.5, 1.6, 0.8};
        for (int step = 0; step < rings.length; step++) {
            site.round(cx, top + 5 + step, cz, step == 4 ? 0 : rings[step] - 1.6, rings[step], THATCH);
        }
        site.box(cx, top + 10, cz, cx, top + 12, cz, "bamboo_fence");
        for (int along = 1; along <= 3; along++) {
            site.set(cx + along, top + 12, cz, along == 2 ? "white_wool" : "pink_wool");
            if (along < 3) {
                site.set(cx + along, top + 11, cz, along == 2 ? "white_wool" : "pink_wool");
            }
        }
    }

    private static void ladders(Site site) {
        site.way(12, -3, "north", PILE);
        site.way(26, 3, "south", PILE);
        site.way(41, 0, "east", PILE);
        site.way(3, -14, "east", PILE);
        site.way(-13, 3, "south", PILE);
        site.way(-28, -8, "east", PILE);
        site.way(-3, 14, "west", PILE);
        site.way(3, 20, "east", PILE);
        site.way(-33, -1, "west", PILE);
        site.pile(-31, 2, SEA + 1, PILE);
    }
}
