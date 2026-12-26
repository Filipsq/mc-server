package pl.mchosting.server.lowisko;

/** Giants of stone that can be seen from far out at sea. */
final class Statue {

    private static final int SEA = Harbour.SEA;

    private Statue() {}

    private static String stone(int x, int y, int z) {
        return Site.mix(x, y, z, 501, "polished_diorite", "diorite", "polished_diorite", "calcite", "polished_diorite");
    }

    /** A bearded guard of the fjord, 30 blocks high; it looks to the east and leans on its sword. */
    static void guard(Site site) {
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                double out = Math.max(Math.abs(dx), Math.abs(dz)) + Harbour.chance(site.x() + dx, site.z() + dz, 502);
                for (int y = site.floor(dx, dz) + 1; y <= SEA + 2 && out < 6.6; y++) {
                    boolean ice = y <= SEA + 1 && y >= SEA - 1 && out > 5.2;
                    site.set(
                            dx,
                            y,
                            dz,
                            ice
                                    ? "packed_ice"
                                    : Site.mix(dx, y, dz, 503, "stone_bricks", "cobblestone", "cracked_stone_bricks"));
                }
            }
        }
        for (int y = SEA + 3; y <= SEA + 19; y++) {
            boolean belt = y == SEA + 12 || y == SEA + 13;
            double wide = y < SEA + 12 ? 4.6 - (y - SEA) * 0.08 : belt ? 3.8 : 3.8 + (y - SEA - 13) * 0.2;
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -6; dz <= 6; dz++) {
                    double round = Math.pow(Math.abs(dx) / (wide * 0.78), 2.6) + Math.pow(Math.abs(dz) / wide, 2.6);
                    if (round > 1) {
                        continue;
                    }
                    boolean fold = y < SEA + 12 && Math.floorMod(dz, 3) == 0 && dx > 0;
                    site.set(dx, y, dz, belt ? "deepslate_tiles" : fold ? "andesite" : stone(dx, y, dz));
                }
            }
        }
        for (int side : new int[] {-1, 1}) {
            site.beam(0, SEA + 18, side * 5, 1, SEA + 14, side * 6, 1.6, Statue::stone);
            site.beam(1, SEA + 14, side * 6, 5, SEA + 14, side * 1.2, 1.4, Statue::stone);
            site.lump(0, SEA + 19, side * 4.6, 2.6, 1.7, 2.2, Site.of("cobbled_deepslate"));
            site.beam(0, SEA + 25, side * 3, 0, SEA + 27, side * 6, 1, Site.of("calcite"));
            site.beam(0, SEA + 27, side * 6, 0, SEA + 31, side * 6, 0.8, Site.of("calcite"));
        }
        site.box(6, SEA + 3, -1, 6, SEA + 12, 1, "polished_andesite");
        site.box(6, SEA + 3, 0, 6, SEA + 12, 0, "packed_ice");
        site.box(6, SEA + 13, -3, 6, SEA + 13, 3, "deepslate_tiles");
        site.box(6, SEA + 14, 0, 6, SEA + 16, 0, "deepslate_tiles");
        site.lump(0, SEA + 22.5, 0, 3, 3.4, 3, Statue::stone);
        site.lump(0, SEA + 24.5, 0, 3.5, 2.8, 3.5, (x, y, z) -> y < SEA + 24 ? null : "cobbled_deepslate");
        site.box(3, SEA + 21, 0, 4, SEA + 24, 0, "cobbled_deepslate");
        for (int side : new int[] {-1, 1}) {
            site.set(3, SEA + 23, side, "sea_lantern");
            site.set(3, SEA + 23, side * 2, "diorite");
        }
        for (int y = SEA + 15; y <= SEA + 21; y++) {
            int half = Math.min(2, (y - SEA - 14) / 2);
            for (int dz = -half; dz <= half; dz++) {
                site.set(4, y, dz, Math.floorMod(dz + y / 3, 2) == 0 ? "light_gray_concrete" : "andesite");
                site.set(3, y, dz, "calcite");
            }
        }
        snow(site, 7, SEA + 12, SEA + 33);
    }

    /** Snow on everything that lies open to the sky. */
    private static void snow(Site site, int reach, int low, int high) {
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                for (int y = high; y >= low; y--) {
                    String block = site.at(dx, y, dz);
                    if (block.equals("air")) {
                        continue;
                    }
                    if (Joins.solid(block) && !block.contains("ice") && Harbour.chance(dx, dz, 504) < 0.8) {
                        site.set(dx, y + 1, dz, "snow[layers=2]");
                    }
                    break;
                }
            }
        }
    }
}
