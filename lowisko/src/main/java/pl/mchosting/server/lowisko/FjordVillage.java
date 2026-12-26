package pl.mchosting.server.lowisko;

import java.util.List;

/** The village in the snow: log houses with steep roofs and warm windows, a pier, and a longship caught in the ice. */
final class FjordVillage {

    private static final int SEA = Harbour.SEA;
    private static final int DECK = Harbour.DECK;
    private static final int UPPER = Fjord.UPPER;
    private static final String PILE = "spruce_log[axis=y]";
    private static final String BARREL = "barrel[facing=up,open=false]";
    private static final String GLOW = "ochre_froglight[axis=y]";
    private static final String SMOKE = "campfire[facing=north,lit=true,signal_fire=true,waterlogged=false]";

    private FjordVillage() {}

    static List<Isle.Stand> stands() {
        int x = Fjord.X;
        int z = Fjord.Z;
        return List.of(
                new Isle.Stand(Isle.Role.RYBAK, Island.FIORD, x - 34.5, DECK + 1, z - 35.5, 0),
                new Isle.Stand(Isle.Role.WEDKARZ, Island.FIORD, x - 13.5, DECK + 1, z - 29.5, 30),
                new Isle.Stand(Isle.Role.SZKUTNIK, Island.FIORD, x - 25.5, DECK + 1, z - 21.5, -90));
    }

    static void build(Site site) {
        paving(site);
        stairs(site);
        house(site, -45, -49, -33, -43, UPPER, true, "south");
        house(site, -28, -49, -22, -43, UPPER, false, "south");
        house(site, -16, -49, -8, -44, UPPER, true, "south");
        house(site, -17, -38, -10, -32, DECK, true, "south");
        market(site);
        pier(site);
        square(site);
        longship(site.moved(-30, 13));
    }

    private static void paving(Site site) {
        for (int dx = Fjord.TERRACE_WEST; dx <= Fjord.TERRACE_EAST; dx++) {
            for (int dz = Fjord.TERRACE_NORTH; dz <= -18; dz++) {
                int top = site.floor(dx, dz);
                if (top < DECK) {
                    continue;
                }
                double roll = Harbour.chance(Fjord.X + dx, Fjord.Z + dz, 461);
                boolean way = dz > -32 && dz < -26 || Math.abs(dx + 24) < 2 || dz == -41 || dz == -42;
                if (way && roll < 0.75) {
                    site.set(dx, top, dz, roll < 0.3 ? "cobblestone" : roll < 0.55 ? "andesite" : "stone_bricks");
                } else if (!way && roll > 0.9) {
                    site.set(dx, top + 1, dz, "snow[layers=" + (1 + (int) (roll * 97) % 3) + "]");
                }
                if (dz == Fjord.STEP && top == UPPER) {
                    site.box(dx, DECK + 1, dz, dx, UPPER, dz, roll < 0.5 ? "stone_bricks" : "cobblestone");
                    if (Math.floorMod(dx, 6) == 0 && Math.abs(dx + 24) > 3) {
                        site.set(dx, UPPER + 1, dz, "cobblestone_wall");
                        site.set(dx, UPPER + 2, dz, Plan.lantern(false));
                    }
                }
            }
        }
    }

    /** The stairs from the quay up to the houses. */
    private static void stairs(Site site) {
        for (int dx = -25; dx <= -23; dx++) {
            for (int step = 0; step < 4; step++) {
                int dz = Fjord.STEP + 3 - step;
                site.box(dx, DECK + 1, dz, dx, DECK + step, dz, "cobblestone");
                site.set(dx, DECK + 1 + step, dz, Plan.stairs("stone_brick", "north", false, false));
            }
        }
        for (int side : new int[] {-26, -22}) {
            site.box(side, DECK + 1, Fjord.STEP + 3, side, DECK + 1, Fjord.STEP + 1, "cobblestone_wall");
            site.set(side, DECK + 2, Fjord.STEP + 3, Plan.lantern(false));
        }
    }

    /** A house of logs from wall to wall; snow lies on its steep roof, the edges of the roof stay dark. */
    private static void house(Site site, int x1, int z1, int x2, int z2, int ground, boolean alongX, String door) {
        int low = ground + 1;
        int eaves = ground + 4;
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z <= z2; z++) {
                boolean edgeX = x == x1 || x == x2;
                boolean edgeZ = z == z1 || z == z2;
                if (!edgeX && !edgeZ) {
                    site.set(x, ground, z, "spruce_planks");
                    continue;
                }
                boolean corner = edgeX && edgeZ;
                for (int y = low; y <= eaves; y++) {
                    site.set(
                            x,
                            y,
                            z,
                            corner
                                    ? "stripped_dark_oak_log[axis=y]"
                                    : y == low ? "cobblestone" : "spruce_log[axis=" + (edgeZ ? "x" : "z") + "]");
                }
                int run = edgeZ ? x - x1 : z - z1;
                int span = edgeZ ? x2 - x1 : z2 - z1;
                if (!corner && run % 3 == 2 && run < span - 1) {
                    int outX = edgeZ ? 0 : x == x1 ? -1 : 1;
                    int outZ = edgeZ ? z == z1 ? -1 : 1 : 0;
                    for (int y = low + 1; y <= low + 2; y++) {
                        site.set(x, y, z, "glass_pane");
                        site.set(x - outX, y, z - outZ, GLOW);
                    }
                    site.set(x, low + 3, z, "stripped_spruce_log[axis=" + (edgeZ ? "x" : "z") + "]");
                }
            }
        }
        if (alongX) {
            roof(site, x1, z1, x2, z2, eaves, false);
        } else {
            roof(site, z1, x1, z2, x2, eaves, true);
        }
        int doorX = (x1 + x2) / 2;
        int doorZ = door.equals("south") ? z2 : z1;
        int step = door.equals("south") ? 1 : -1;
        String inward = door.equals("south") ? "north" : "south";
        for (int half = 0; half <= 1; half++) {
            site.set(
                    doorX,
                    low + half,
                    doorZ,
                    "spruce_door[facing=" + inward + ",half=" + (half == 0 ? "lower" : "upper")
                            + ",hinge=left,open=false,powered=false]");
            site.set(doorX, low + half, doorZ - step, "air");
        }
        site.set(doorX, low + 2, doorZ, "stripped_spruce_log[axis=x]");
        for (int side : new int[] {-1, 1}) {
            site.set(doorX + side, low, doorZ + step, side < 0 ? BARREL : "spruce_fence");
            site.set(doorX + side, low + 1, doorZ + step, Plan.lantern(false));
        }
        int chimneyX = x2 - 2;
        int chimneyZ = z1 + 2;
        int top = eaves + Math.min(x2 - x1, z2 - z1) + 3;
        site.box(chimneyX, low, chimneyZ, chimneyX, top, chimneyZ, "bricks");
        site.set(chimneyX, top + 1, chimneyZ, SMOKE);
    }

    /** Two blocks up for every block in; {@code a} runs along the ridge, {@code b} across, {@code turned} swaps them. */
    private static void roof(Site site, int a1, int b1, int a2, int b2, int eaves, boolean turned) {
        double middle = (b1 + b2) / 2.0;
        for (int step = 0; b1 - 1 + step <= middle; step++) {
            int low = b1 - 1 + step;
            int high = b2 + 1 - step;
            int y = eaves + step * 2 - 1;
            for (int a = a1 - 1; a <= a2 + 1; a++) {
                boolean rim = a == a1 - 1 || a == a2 + 1;
                String cover = rim || step == 0 ? "dark_oak_planks" : "snow_block";
                for (int up = step == 0 ? 1 : 0; up <= 1; up++) {
                    put(site, a, y + up, low, cover, turned);
                    put(site, a, y + up, high, cover, turned);
                }
                if (!rim && step == 0) {
                    put(site, a, y + 2, low, "snow[layers=3]", turned);
                    put(site, a, y + 2, high, "snow[layers=3]", turned);
                }
            }
            for (int b = low + 1; b < high && step > 0; b++) {
                for (int a : new int[] {a1, a2}) {
                    boolean light = b * 2 == b1 + b2 && step == 1;
                    put(site, a, y, b, light ? GLOW : "spruce_planks", turned);
                    put(site, a, y + 1, b, "spruce_planks", turned);
                }
            }
            if (high - low <= 1) {
                // The crossed boards at both ends of the ridge.
                for (int a : new int[] {a1 - 1, a2 + 1}) {
                    put(site, a, y + 2, low - 1, "dark_oak_planks", turned);
                    put(site, a, y + 2, high + 1, "dark_oak_planks", turned);
                    put(site, a, y + 3, low - 1, "spruce_fence", turned);
                    put(site, a, y + 3, high + 1, "spruce_fence", turned);
                }
            }
        }
    }

    private static void put(Site site, int a, int y, int b, String block, boolean turned) {
        site.set(turned ? b : a, y, turned ? a : b, block);
    }

    /** The fish market: an open shed with a counter, dried fish under the beam. */
    private static void market(Site site) {
        for (int dx : new int[] {-38, -31}) {
            for (int dz : new int[] {-37, -33}) {
                site.box(dx, DECK + 1, dz, dx, DECK + 4, dz, "dark_oak_log[axis=y]");
            }
        }
        site.box(-37, DECK + 1, -37, -32, DECK + 3, -37, "spruce_planks");
        site.box(-37, DECK + 4, -33, -32, DECK + 4, -33, "stripped_spruce_log[axis=x]");
        roof(site, -38, -37, -31, -33, DECK + 4, false);
        String[] counter = {
            BARREL, "powder_snow_cauldron[level=3]", "composter[level=0]", "smoker[facing=south,lit=true]", BARREL
        };
        for (int at = 0; at < counter.length; at++) {
            site.set(-37 + at, DECK + 1, -34, counter[at]);
        }
        site.box(-37, DECK + 3, -33, -36, DECK + 3, -33, "hanging_roots[waterlogged=false]");
        site.set(-34, DECK + 3, -33, Plan.lantern(true));
        site.set(-32, DECK + 3, -33, "hanging_roots[waterlogged=false]");
        site.set(-37, DECK + 1, -36, BARREL);
        site.set(-37, DECK + 2, -36, BARREL);
    }

    private static void pier(Site site) {
        for (int dz = -30; dz <= -8; dz++) {
            for (int dx = -26; dx <= -23; dx++) {
                if (site.floor(dx, dz) < DECK) {
                    site.set(
                            dx,
                            DECK,
                            dz,
                            Math.floorMod(dz, 5) == 0
                                    ? "stripped_spruce_log[axis=x]"
                                    : Site.mix(dx, 0, dz, 471, "spruce_planks", "spruce_planks", "dark_oak_planks"));
                }
            }
            if (Math.floorMod(dz, 5) == 0 && site.floor(-27, dz) < DECK) {
                site.pile(-27, dz, DECK + 1, PILE);
                site.pile(-22, dz, DECK, PILE);
                site.set(-27, DECK + 2, dz, dz % 2 == 0 ? Plan.lantern(false) : "snow[layers=2]");
            }
        }
        site.set(-22, DECK + 1, -10, Plan.lantern(false));
        site.set(-22, DECK + 1, -25, Plan.lantern(false));
        site.set(-26, DECK + 1, -12, BARREL);
        site.set(-26, DECK + 1, -13, "hay_block[axis=x]");
        site.set(-26, DECK + 1, -24, BARREL);
        site.set(-26, DECK + 2, -24, "composter[level=0]");
        site.set(-26, DECK + 1, -19, "fletching_table");
        site.way(-22, -18, "east", PILE);
        site.way(-27, -14, "west", PILE);
        site.way(-39, -29, "south", PILE);
        site.way(-14, -23, "south", PILE);
    }

    /** The place between the houses: a fire in a ring of stone, benches, wood for the winter and trees. */
    private static void square(Site site) {
        int fireX = -29;
        int fireZ = -31;
        for (int[] stone : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            site.set(fireX + stone[0], DECK + 1, fireZ + stone[1], Plan.slab("cobblestone", false));
        }
        site.set(fireX, DECK + 1, fireZ, "campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]");
        site.set(fireX - 3, DECK + 1, fireZ, Plan.stairs("spruce", "west", false, false));
        site.set(fireX - 3, DECK + 1, fireZ - 1, Plan.stairs("spruce", "west", false, false));
        site.box(-20, DECK + 1, -38, -19, DECK + 2, -36, "spruce_log[axis=x]");
        site.box(-20, DECK + 3, -37, -20, DECK + 3, -37, "spruce_log[axis=x]");
        // A table for the rods beside the door of the lower house.
        site.set(-12, DECK + 1, -30, "fletching_table");
        site.set(-11, DECK + 1, -30, BARREL);
        site.set(-11, DECK + 2, -30, Plan.lantern(false));
        site.set(-10, DECK + 1, -30, "grindstone[face=floor,facing=north]");
        Fjord.snowySpruce(site, -30, UPPER, -45, 9);
        Fjord.snowySpruce(site, -19, UPPER, -47, 8);
        Fjord.snowySpruce(site, -44, DECK, -35, 7);
        Fjord.snowySpruce(site, -7, DECK, -27, 6);
        for (int[] lamp : new int[][] {{-43, -30}, {-19, -28}}) {
            site.set(lamp[0], DECK + 1, lamp[1], "cobblestone_wall");
            site.box(lamp[0], DECK + 2, lamp[1], lamp[0], DECK + 3, lamp[1], "spruce_fence");
            site.set(lamp[0], DECK + 4, lamp[1], Plan.lantern(false));
        }
    }

    /** A ship of the old sailors with a dragon's head, frozen into the ice with its sail still up. */
    private static void longship(Site site) {
        for (int along = -9; along <= 9; along++) {
            double part = Math.abs(along) / 9.0;
            int half = (int) Math.round(2.6 * Math.sqrt(1 - part * part * 0.96));
            int lift = (int) Math.round(part * part * part * 4);
            for (int across = -half; across <= half; across++) {
                boolean edge = Math.abs(across) == half;
                site.set(along, SEA + lift, across, "dark_oak_planks");
                site.set(along, SEA + 1 + lift, across, edge ? "dark_oak_planks" : "spruce_planks");
                if (edge) {
                    site.set(along, SEA + 2 + lift, across, "spruce_planks");
                    if (half >= 2 && along % 2 == 0) {
                        String shield =
                                along % 4 == 0 ? "red_wool" : along % 8 == 2 ? "yellow_wool" : "light_blue_wool";
                        site.set(along, SEA + 2 + lift, across + Integer.signum(across), shield);
                    }
                }
            }
        }
        for (int end : new int[] {-1, 1}) {
            site.box(end * 10, SEA + 5, 0, end * 10, SEA + 8, 0, "stripped_dark_oak_log[axis=y]");
            site.set(end * 9, SEA + 6, 0, "stripped_dark_oak_log[axis=y]");
        }
        site.set(11, SEA + 8, 0, "stripped_dark_oak_log[axis=x]");
        site.set(12, SEA + 8, 0, "dark_oak_planks");
        site.set(11, SEA + 9, 0, "dark_oak_planks");
        site.set(10, SEA + 9, 0, "stripped_dark_oak_log[axis=x]");
        site.set(9, SEA + 9, 0, "dark_oak_planks");
        site.set(-11, SEA + 9, 0, "dark_oak_planks");
        site.set(-10, SEA + 9, 0, "dark_oak_planks");
        site.box(0, SEA + 2, 0, 0, SEA + 13, 0, "stripped_spruce_log[axis=y]");
        site.box(0, SEA + 12, -4, 0, SEA + 12, 4, "stripped_spruce_log[axis=z]");
        for (int across = -4; across <= 4; across++) {
            for (int y = SEA + 6; y <= SEA + 11; y++) {
                boolean belly = y > SEA + 6 && y < SEA + 11 && Math.abs(across) < 4;
                boolean torn = Harbour.chance(across, y, 481) < (y < SEA + 8 ? 0.3 : 0.04);
                if (!torn) {
                    site.set(belly ? 2 : 1, y, across, Math.floorMod(across, 3) == 0 ? "red_wool" : "white_wool");
                }
            }
        }
        site.set(0, SEA + 14, 0, Plan.lantern(false));
        site.set(-6, SEA + 3, 0, BARREL);
        site.set(5, SEA + 2, 1, BARREL);
        site.set(5, SEA + 2, 0, Plan.lantern(false));
        for (int[] drift : new int[][] {{-5, -3}, {3, 3}, {-2, 3}, {7, -3}}) {
            site.soft(drift[0], SEA + 1, drift[1], "snow_block");
            site.soft(drift[0] + 1, SEA + 1, drift[1], "snow_block");
        }
    }
}
