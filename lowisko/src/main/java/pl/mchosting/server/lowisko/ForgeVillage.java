package pl.mchosting.server.lowisko;

import java.util.List;

/** The people under the volcano: a forge in front of a giant face of stone that spits fire, and houses with copper roofs. */
final class ForgeVillage {

    private static final int SEA = Harbour.SEA;
    private static final int DECK = Harbour.DECK;
    private static final String GLOW = "ochre_froglight[axis=y]";
    private static final String BRICKS = "polished_blackstone_bricks";
    private static final String BARREL = "barrel[facing=up,open=false]";
    private static final String LAVA = "lava[level=0]";

    /** Where the wall with the face stands. */
    private static final int WALL = -25;

    private ForgeVillage() {}

    static List<Isle.Stand> stands() {
        int x = Volcano.X;
        int z = Volcano.Z;
        return List.of(
                new Isle.Stand(Isle.Role.RYBAK, Island.WULKAN, x - 15.5, DECK + 1, z - 10.5, -60),
                new Isle.Stand(Isle.Role.WEDKARZ, Island.WULKAN, x - 15.5, DECK + 1, z + 2.5, -90));
    }

    static void build(Site site, Hollow hollow) {
        floor(site, hollow);
        heart(site);
        face(site);
        forge(site);
        house(site, -20, -21, -14, -16, "south");
        house(site, -20, 15, -14, 20, "north");
        market(site);
        pier(site);
        windows(site, hollow);
        falls(site, hollow);
        lamps(site, hollow);
    }

    private static void floor(Site site, Hollow hollow) {
        for (int dx = -31; dx <= 66; dx++) {
            for (int dz = -31; dz <= 31; dz++) {
                if (!hollow.dug(dx, DECK + 1, dz) || hollow.dug(dx, SEA, dz) || site.floor(dx, dz) < DECK) {
                    continue;
                }
                double roll = Harbour.chance(Volcano.X + dx, Volcano.Z + dz, 661);
                site.set(
                        dx,
                        DECK,
                        dz,
                        roll < 0.45
                                ? BRICKS
                                : roll < 0.7
                                        ? "blackstone"
                                        : roll < 0.86
                                                ? "cracked_polished_blackstone_bricks"
                                                : roll < 0.97 ? "polished_blackstone" : "gilded_blackstone");
            }
        }
        // The edge of the terrace towards the lagoon.
        for (int dz = -20; dz <= 20; dz++) {
            for (int dx = -14; dx <= -9; dx++) {
                if (!hollow.dug(dx, SEA, dz)
                        && hollow.dug(dx + 1, SEA, dz)
                        && Math.abs(dz) % 5 == 0
                        && Math.abs(dz) > 2
                        && dz != -10) {
                    site.set(dx, DECK + 1, dz, "polished_blackstone_brick_wall");
                    site.set(dx, DECK + 2, dz, Plan.lantern(false));
                }
            }
        }
    }

    /** The face of the first smith: brows, a long nose, burning eyes, and fire that runs out of its mouth. */
    private static void face(Site site) {
        for (int dz = -11; dz <= 11; dz++) {
            for (int y = DECK + 1; y <= SEA + 20; y++) {
                double oval = Math.hypot(dz / 11.0, (y - SEA - 9) / 12.5);
                boolean niche = Math.abs(dz) <= 10 && y <= SEA + 19;
                for (int dx = WALL + 1; dx <= WALL + 6 && niche; dx++) {
                    site.set(dx, y, dz, "air");
                }
                site.box(WALL - 1, y, dz, WALL, y, dz, oval < 1 ? "smooth_basalt" : Volcano.rock(dz, y, 5));
                if (oval < 0.92 && y > SEA + 4) {
                    site.set(WALL + 1, y, dz, "smooth_basalt");
                }
                if (oval >= 0.92 && oval < 1.02) {
                    site.set(WALL + 1, y, dz, BRICKS);
                }
            }
        }
        for (int side : new int[] {-1, 1}) {
            // Eyes, brows and cheeks.
            for (int dz = 3; dz <= 6; dz++) {
                for (int y = SEA + 11; y <= SEA + 12; y++) {
                    site.set(WALL + 1, y, side * dz, dz == 4 || dz == 5 ? "shroomlight" : "black_concrete");
                    site.set(WALL + 2, y, side * dz, "air");
                }
                site.set(WALL + 2, SEA + 10, side * dz, BRICKS);
                int brow = SEA + 13 + (dz >= 5 ? 1 : 0);
                site.box(WALL + 2, brow, side * dz, WALL + 3, brow, side * dz, "deepslate_tiles");
            }
            site.box(WALL + 2, SEA + 13, side * 2, WALL + 3, SEA + 13, side * 2, "deepslate_tiles");
            site.box(WALL + 2, SEA + 14, side * 7, WALL + 3, SEA + 14, side * 7, "deepslate_tiles");
            site.lump(WALL + 1.4, SEA + 8, side * 5.4, 1.6, 1.7, 2, Site.of("smooth_basalt"));
            // The beard: pipes of basalt on both sides of the stream.
            for (int dz = 3; dz <= 9; dz++) {
                int low = DECK + 1 + Math.max(0, dz - 6) * 2 + dz % 2;
                int high = SEA + 6 - Math.max(0, dz - 7);
                site.box(WALL + 2, low, side * dz, WALL + 2, high, side * dz, "basalt[axis=y]");
                if (dz <= 5) {
                    site.box(WALL + 3, low + 1, side * dz, WALL + 3, high, side * dz, "polished_basalt[axis=y]");
                }
            }
        }
        site.box(WALL + 2, SEA + 8, -1, WALL + 2, SEA + 14, 1, "smooth_basalt");
        site.box(WALL + 3, SEA + 8, -1, WALL + 3, SEA + 9, 1, "smooth_basalt");
        site.box(WALL + 3, SEA + 10, 0, WALL + 3, SEA + 13, 0, "smooth_basalt");
        site.set(WALL + 4, SEA + 8, 0, "smooth_basalt");
        site.box(WALL + 2, SEA + 15, -4, WALL + 2, SEA + 15, 4, "gilded_blackstone");
        for (int dz = -4; dz <= 4; dz += 2) {
            site.set(WALL + 2, SEA + 16, dz, "gilded_blackstone");
            site.set(WALL + 2, SEA + 17, dz, dz % 4 == 0 ? "gold_block" : "gilded_blackstone");
        }
        // The mouth and the fire.
        site.box(WALL + 2, SEA + 7, -2, WALL + 3, SEA + 7, 2, "smooth_basalt");
        site.box(WALL + 1, SEA + 5, -2, WALL + 1, SEA + 6, 2, "shroomlight");
        site.box(WALL + 2, DECK + 1, -2, WALL + 2, SEA + 6, 2, LAVA);
        for (int dx = WALL + 2; dx <= WALL + 5; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                boolean rim = dx == WALL + 5 || Math.abs(dz) == 4;
                if (rim) {
                    site.set(dx, DECK + 1, dz, BRICKS);
                    site.set(dx, DECK + 2, dz, "iron_bars");
                } else if (dx > WALL + 2 || Math.abs(dz) == 3) {
                    if (Math.abs(dz) < 3) {
                        site.set(dx, DECK, dz, "blackstone");
                        site.set(dx, DECK + 1, dz, LAVA);
                    }
                }
            }
        }
        for (int dx = WALL + 3; dx <= WALL + 4; dx++) {
            site.set(dx, DECK + 1, 3, BRICKS);
            site.set(dx, DECK + 1, -3, BRICKS);
        }
    }

    /** Anvils, a grindstone and a furnace: here the best rods are forged. */
    private static void forge(Site site) {
        site.set(-17, DECK + 1, -2, "anvil[facing=north]");
        site.set(-13, DECK + 1, 1, "smithing_table");
        site.set(-13, DECK + 1, 2, "polished_blackstone");
        site.set(-13, DECK + 1, 3, "polished_blackstone");
        site.set(-13, DECK + 1, 4, "fletching_table");
        site.set(-13, DECK + 2, 4, Plan.lantern(false));
        site.set(-17, DECK + 1, 5, "grindstone[face=floor,facing=north]");
        site.set(-17, DECK + 1, 6, BARREL);
        site.box(-18, DECK + 1, 7, -18, DECK + 4, 7, "polished_basalt[axis=y]");
        site.box(-18, DECK + 1, -5, -18, DECK + 4, -5, "polished_basalt[axis=y]");
        site.box(-13, DECK + 1, 7, -13, DECK + 4, 7, "polished_basalt[axis=y]");
        site.box(-13, DECK + 1, -5, -13, DECK + 4, -5, "polished_basalt[axis=y]");
        // A roof on four pillars, open to the face behind it.
        for (int dz = -6; dz <= 8; dz++) {
            for (int dx = -19; dx <= -12; dx++) {
                boolean edge = dx == -19 || dx == -12;
                boolean second = dx == -18 || dx == -13;
                if (edge) {
                    site.set(dx, DECK + 5, dz, Plan.stairs("cut_copper", dx == -19 ? "east" : "west", false, false));
                } else if (second) {
                    site.set(dx, DECK + 5, dz, "cut_copper");
                    site.set(dx, DECK + 6, dz, Plan.stairs("cut_copper", dx == -18 ? "east" : "west", false, false));
                }
            }
        }
        site.set(-13, DECK + 4, 1, Plan.lantern(true));
        site.set(-18, DECK + 4, 1, Plan.lantern(true));
    }

    /** A small house of black brick with a copper roof and orange windows. */
    private static void house(Site site, int x1, int z1, int x2, int z2, String door) {
        int eaves = DECK + 4;
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z <= z2; z++) {
                boolean edgeX = x == x1 || x == x2;
                boolean edgeZ = z == z1 || z == z2;
                for (int y = DECK + 1; y <= eaves + 1; y++) {
                    if (!edgeX && !edgeZ) {
                        site.set(x, y, z, "air");
                        continue;
                    }
                    boolean corner = edgeX && edgeZ;
                    boolean window = !corner
                            && (y == DECK + 2 || y == DECK + 3)
                            && (edgeZ ? (x - x1) % 2 == 1 && Math.abs(x * 2 - x1 - x2) > 2 : (z - z1) % 3 == 1);
                    site.set(
                            x,
                            y,
                            z,
                            corner
                                    ? "polished_basalt[axis=y]"
                                    : window
                                            ? "orange_stained_glass"
                                            : Site.mix(
                                                    x,
                                                    y,
                                                    z,
                                                    671,
                                                    BRICKS,
                                                    BRICKS,
                                                    "cracked_polished_blackstone_bricks"));
                }
            }
        }
        int middleX = (x1 + x2) / 2;
        int doorZ = door.equals("south") ? z2 : z1;
        int out = door.equals("south") ? 1 : -1;
        site.box(middleX, DECK + 1, doorZ, middleX, DECK + 2, doorZ, "air");
        site.set(middleX - 1, DECK + 3, doorZ + out, Plan.lantern(true));
        site.set(middleX - 1, DECK + 4, doorZ + out, "polished_blackstone_brick_wall");
        site.set(middleX, DECK + 2, (z1 + z2) / 2, "air");
        site.set(middleX - 2, DECK + 1, (z1 + z2) / 2, GLOW);
        site.set(middleX + 2, DECK + 1, (z1 + z2) / 2, GLOW);
        site.set(middleX - 2, DECK + 2, (z1 + z2) / 2, BARREL);
        for (int step = 0; z1 - 1 + step <= z2 + 1 - step; step++) {
            for (int x = x1 - 1; x <= x2 + 1; x++) {
                int low = z1 - 1 + step;
                int high = z2 + 1 - step;
                if (low == high) {
                    site.set(x, eaves + 1 + step, low, "cut_copper_slab[type=bottom,waterlogged=false]");
                    continue;
                }
                site.set(x, eaves + 1 + step, low, Plan.stairs("cut_copper", "south", false, false));
                site.set(x, eaves + 1 + step, high, Plan.stairs("cut_copper", "north", false, false));
                if (step > 0 && (x == x1 || x == x2)) {
                    site.box(x, eaves + 1 + step, low + 1, x, eaves + 1 + step, high - 1, BRICKS);
                }
            }
        }
    }

    private static void market(Site site) {
        String[] counter = {BARREL, "smoker[facing=east,lit=true]", "powder_snow_cauldron[level=3]", BARREL};
        for (int at = 0; at < counter.length; at++) {
            site.set(-13, DECK + 1, -13 + at, counter[at]);
        }
        site.set(-13, DECK + 2, -13, Plan.lantern(false));
        for (int dz : new int[] {-14, -9}) {
            site.box(-13, DECK + 1, dz, -13, DECK + 3, dz, "polished_blackstone_brick_wall");
            site.box(-17, DECK + 1, dz, -17, DECK + 3, dz, "polished_blackstone_brick_wall");
        }
        for (int dz = -14; dz <= -9; dz++) {
            String cloth = Math.floorMod(dz, 2) == 0 ? "orange_wool" : "black_wool";
            for (int dx = -17; dx <= -12; dx++) {
                site.set(dx, DECK + 4 + (dx < -14 ? 1 : 0), dz, cloth);
            }
        }
    }

    /** A pier of iron and black stone. */
    private static void pier(Site site) {
        for (int dx = -12; dx <= 5; dx++) {
            for (int dz = -9; dz <= -7; dz++) {
                boolean beam = Math.floorMod(dx, 4) == 0;
                site.set(dx, DECK, dz, beam ? "polished_basalt[axis=z]" : dz == -8 ? "polished_deepslate" : BRICKS);
            }
            if (Math.floorMod(dx, 4) == 0 && dx > -11) {
                for (int dz : new int[] {-10, -6}) {
                    if (dz == -10 || dx < -8 || dx > 4) {
                        pillar(site, dx, dz, DECK);
                    } else {
                        pillar(site, dx, dz, DECK);
                    }
                }
                site.set(dx, DECK + 1, -10, "polished_blackstone_brick_wall");
                site.set(dx, DECK + 2, -10, Plan.lantern(false));
            }
        }
        for (int[] ladder : new int[][] {{6, -8}, {-9, 14}}) {
            site.ladder(ladder[0], ladder[1], "east", SEA - 2, DECK);
            for (int y = SEA - 2; y <= DECK; y++) {
                if (site.at(ladder[0] - 1, y, ladder[1]).equals("water")) {
                    site.set(ladder[0] - 1, y, ladder[1], "polished_basalt[axis=y]");
                }
            }
        }
        site.set(3, DECK + 1, -9, BARREL);
        site.set(-6, DECK + 1, -9, BARREL);
        site.set(-5, DECK + 1, -9, BARREL);
        site.set(-6, DECK + 2, -9, BARREL);
    }

    private static void pillar(Site site, int dx, int dz, int top) {
        for (int y = top; y > SEA - 12 && (y >= DECK || site.at(dx, y, dz).equals("water")); y--) {
            site.set(dx, y, dz, "polished_basalt[axis=y]");
        }
    }

    /** Homes cut into the rock: lit windows and small balconies high above the lagoon. */
    private static void windows(Site site, Hollow hollow) {
        for (int at = 0; at < 26; at++) {
            double angle = 1.9 + at * 0.23 + (at >= 13 ? 0.11 - 13 * 0.23 : 0);
            int y = SEA + (at >= 13 ? 12 : 6) + at % 3;
            double wayX = Math.cos(angle);
            double wayZ = Math.sin(angle);
            int out = 5;
            while (out < 34 && hollow.dug((int) Math.round(wayX * out), y, (int) Math.round(wayZ * out))) {
                out++;
            }
            int dx = (int) Math.round(wayX * out);
            int dz = (int) Math.round(wayZ * out);
            boolean behindFace = dx < -19 && Math.abs(dz) < 13;
            boolean behindHouse = dx < -10 && Math.abs(dz) > 11 && y < SEA + 11;
            if (out >= 34 || behindFace || behindHouse) {
                continue;
            }
            for (int up = 0; up <= 1; up++) {
                site.set(dx, y + up, dz, "orange_stained_glass");
                site.set((int) Math.round(wayX * (out + 1)), y + up, (int) Math.round(wayZ * (out + 1)), GLOW);
            }
            site.set(dx, y + 2, dz, BRICKS);
            site.set(
                    (int) Math.round(wayX * (out - 1)),
                    y - 1,
                    (int) Math.round(wayZ * (out - 1)),
                    "polished_blackstone_brick_slab[type=top,waterlogged=false]");
        }
    }

    /** Fire that runs down the walls into bowls of rock. */
    private static void falls(Site site, Hollow hollow) {
        for (double angle : new double[] {-1.05, 1.0, -1.75, 1.62}) {
            double wayX = Math.cos(angle);
            double wayZ = Math.sin(angle);
            boolean alongX = Math.abs(wayZ) > 0.7;
            int out = 27;
            int dx = (int) Math.round(wayX * out);
            int dz = (int) Math.round(wayZ * out);
            int stepX = alongX ? 0 : (int) Math.signum(wayX);
            int stepZ = alongX ? (int) Math.signum(wayZ) : 0;
            for (int side = -2; side <= 2; side++) {
                int px = dx + (alongX ? side : 0);
                int pz = dz + (alongX ? 0 : side);
                boolean frame = Math.abs(side) == 2;
                int top = SEA + 13 - Math.abs(side);
                for (int y = DECK + 1; y <= top + 1; y++) {
                    site.set(px, y, pz, frame || y > top ? "basalt[axis=y]" : LAVA);
                    site.set(px + stepX, y, pz + stepZ, "blackstone");
                    if (y > top) {
                        site.set(px, y + 1, pz, "blackstone");
                    }
                }
                // The bowl before it keeps everybody at a distance.
                site.set(px - stepX, DECK + 1, pz - stepZ, frame ? BRICKS : "magma_block");
                site.set(px - 2 * stepX, DECK + 1, pz - 2 * stepZ, "polished_blackstone_brick_wall");
            }
        }
        if (hollow.dug(0, SEA + 20, 0)) {
            int roof = hollow.roof(0, SEA + 20, 0);
            site.lump(
                    0,
                    roof + 1,
                    0,
                    6,
                    2.4,
                    6,
                    (x, y, z) -> Harbour.chance(x + y, z, 681) < 0.5 ? "magma_block" : "shroomlight");
        }
    }

    /** Lamps on long chains, higher than any mast. */
    private static void lamps(Site site, Hollow hollow) {
        for (int[] lamp : new int[][] {{-7, -11}, {-7, 12}, {9, -13}, {10, 13}, {18, 0}, {-15, 9}}) {
            int roof = hollow.roof(lamp[0], SEA + 10, lamp[1]);
            int low = Math.max(SEA + 13, roof - 5);
            for (int y = low + 1; y < roof; y++) {
                site.set(lamp[0], y, lamp[1], "iron_chain[axis=y,waterlogged=false]");
            }
            if (low + 1 < roof) {
                site.set(lamp[0], low, lamp[1], Plan.lantern(true));
            }
        }
    }

    /** The heart of the mountain: a chamber in the south where something red beats on its chains. */
    private static void heart(Site site) {
        Hollow chamber = new Hollow(site, -9, DECK - 3, 22, 9, SEA + 12, 48);
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = 24; dz <= 46; dz++) {
                double away = Math.hypot(dx, dz - 38) + (Harbour.noise(dx, dz, 4, 691) - 0.5);
                if (away < 7.6) {
                    chamber.dig(dx, DECK + 1, DECK + 2 + (int) (7 * Math.sqrt(1 - Math.pow(away / 7.6, 2))), dz);
                } else if (Math.abs(dx) <= 1 && dz < 38) {
                    chamber.dig(dx, DECK + 1, DECK + (dx == 0 ? 4 : 3), dz);
                }
            }
        }
        chamber.write(
                (x, y, z) -> Site.mix(x, y, z, 692, "blackstone", "obsidian", "crying_obsidian", "smooth_basalt"));
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = 24; dz <= 46; dz++) {
                if (chamber.dug(dx, DECK + 1, dz)) {
                    double away = Math.hypot(dx, dz - 38);
                    site.set(dx, DECK, dz, away < 3.2 ? "magma_block" : away < 4.4 ? BRICKS : "polished_blackstone");
                    if (away >= 3.4 && away < 4.4 && (dx + dz & 1) == 0) {
                        site.set(dx, DECK + 1, dz, "polished_blackstone_brick_wall");
                    }
                }
            }
        }
        Site.Paint flesh = (x, y, z) -> Harbour.chance(x * 3 + y, z, 693) < 0.4 ? "shroomlight" : "magma_block";
        site.lump(-1, DECK + 5.4, 38, 1.7, 1.6, 1.8, flesh);
        site.lump(1, DECK + 5.4, 38, 1.7, 1.6, 1.8, flesh);
        site.lump(0, DECK + 4.2, 38, 1.9, 2.1, 1.7, flesh);
        for (int[] chain : new int[][] {{-2, 38}, {2, 38}}) {
            int y = DECK + 6;
            while (!site.at(chain[0], y, chain[1]).equals("air") && y < SEA + 12) {
                y++;
            }
            for (; y < SEA + 12 && site.at(chain[0], y, chain[1]).equals("air"); y++) {
                site.set(chain[0], y, chain[1], "iron_chain[axis=y,waterlogged=false]");
            }
        }
        site.set(-6, DECK + 1, 38, "soul_campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]");
        site.set(6, DECK + 1, 38, "soul_campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]");
    }
}
