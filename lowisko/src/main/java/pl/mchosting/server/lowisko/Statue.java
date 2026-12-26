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
        for (int y = SEA + 5; y <= SEA + 11; y += 3) {
            site.set(6, y, 0, "sea_lantern");
        }
        // Cold fires at his feet light him up in the night of the fjord.
        for (int side : new int[] {-5, 5}) {
            site.set(5, SEA + 3, side, "soul_campfire[facing=east,lit=true,signal_fire=false,waterlogged=false]");
        }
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

    private static String copper(int x, int y, int z) {
        return Site.mix(
                x,
                y,
                z,
                511,
                "oxidized_copper",
                "oxidized_copper",
                "prismarine",
                "oxidized_cut_copper",
                "weathered_copper");
    }

    /**
     * The king of the drowned city, who stands on the bottom of the sea up to his waist in water. He looks to the east,
     * from where the ships come, one hand with the trident high in the storm; the other arm has broken off.
     */
    static void king(Site site) {
        int foot = site.floor(0, 0);
        site.box(-8, foot + 1, -8, 8, foot + 3, 8, "stone_bricks");
        for (int side : new int[] {-1, 1}) {
            site.beam(0, foot + 3, side * 3.4, 0, SEA - 1, side * 2.8, 2.9, Statue::copper);
        }
        // The cloth around his hips, the chest and the shoulders.
        site.lump(0, SEA + 1, 0, 5.2, 4.4, 6.6, Statue::copper);
        for (int y = SEA + 3; y <= SEA + 17; y++) {
            double part = (y - SEA - 3) / 14.0;
            double wide = 5.4 + 2.6 * Math.sin(part * Math.PI * 0.62);
            double deep = 3.6 + 1.3 * Math.sin(part * Math.PI * 0.8);
            for (int dx = -6; dx <= 6; dx++) {
                for (int dz = -9; dz <= 9; dz++) {
                    if (Math.pow(Math.abs(dx) / deep, 2.4) + Math.pow(Math.abs(dz) / wide, 2.4) <= 1) {
                        boolean belt = y <= SEA + 4;
                        boolean gem = y == SEA + 4 && Math.floorMod(dz, 4) == 2;
                        site.set(dx, y, dz, gem ? "sea_lantern" : belt ? "gold_block" : copper(dx, y, dz));
                    }
                }
            }
        }
        for (int side : new int[] {-1, 1}) {
            site.lump(2.6, SEA + 14.4, side * 3.4, 2.6, 2.2, 3, Statue::copper);
            site.lump(0, SEA + 17, side * 7.4, 3.2, 3, 3.2, Statue::copper);
            // Jewels that shine: without them nobody would see him in the night of the storm.
            for (int front : new int[] {-3, 3}) {
                site.set(front, SEA + 17, side * 7, "sea_lantern");
                site.set(front, SEA - 5, side * 3, "sea_lantern");
                site.set(front, SEA - 13, side * 3, "sea_lantern");
            }
        }
        for (int dz = -2; dz <= 2; dz++) {
            for (int dy = -2; dy <= 2; dy++) {
                if (Math.abs(dz) + Math.abs(dy) < 4) {
                    boolean stone = Math.abs(dz) < 2 && Math.abs(dy) < 2;
                    site.box(4, SEA + 10 + dy, dz, 5, SEA + 10 + dy, dz, stone ? "sea_lantern" : "gold_block");
                }
            }
        }
        // The arm with the trident.
        site.beam(0, SEA + 17, 8, 2, SEA + 19, 14, 2.2, Statue::copper);
        site.beam(2, SEA + 19, 14, 5, SEA + 27, 14, 1.9, Statue::copper);
        site.lump(5, SEA + 28, 14, 2.4, 2.4, 2.4, Statue::copper);
        site.set(7, SEA + 28, 14, "sea_lantern");
        site.beam(5, SEA - 2, 14, 5, SEA + 42, 14, 0.8, Site.of("oxidized_cut_copper"));
        site.box(5, SEA + 40, 9, 5, SEA + 41, 19, "gold_block");
        for (int dz : new int[] {9, 14, 19}) {
            int tall = dz == 14 ? 51 : 48;
            site.box(5, SEA + 41, dz, 5, SEA + tall, dz, "gold_block");
            site.set(5, SEA + tall + 1, dz, "lightning_rod[facing=up,powered=false,waterlogged=false]");
            site.box(4, SEA + tall - 2, dz, 6, SEA + tall - 2, dz, "gold_block");
            site.set(5, SEA + 41, dz, "sea_lantern");
        }
        // The stump of the other arm; the hand lies on the bottom.
        site.beam(
                0,
                SEA + 17,
                -8,
                0,
                SEA + 13,
                -11,
                2,
                (x, y, z) -> Harbour.chance(x + y, z, 512) < 0.85 ? copper(x, y, z) : null);
        site.beam(6, foot + 2, -14, 14, foot + 2, -18, 1.9, Statue::copper);
        site.lump(16, foot + 2, -19, 3, 2, 3, Statue::copper);
        // The head with hair, beard and crown.
        site.beam(0, SEA + 18, 0, 0.6, SEA + 21, 0, 2.2, Statue::copper);
        site.lump(0.6, SEA + 24, 0, 4, 4.6, 3.8, Statue::copper);
        site.lump(-1.6, SEA + 23, 0, 4, 5, 4.6, Site.of("dark_prismarine"));
        for (int y = SEA + 14; y <= SEA + 22; y++) {
            int half = Math.min(3, (y - SEA - 12) / 2);
            for (int dz = -half; dz <= half; dz++) {
                int out = y > SEA + 19 ? 4 : 5;
                site.box(3, y, dz, out, y, dz, Math.floorMod(dz * 2 + y, 3) == 0 ? "prismarine" : "dark_prismarine");
            }
        }
        site.box(5, SEA + 22, 0, 5, SEA + 25, 0, "oxidized_copper");
        for (int side : new int[] {-1, 1}) {
            site.box(4, SEA + 24, side * 2, 4, SEA + 25, side * 2, "sea_lantern");
            site.box(4, SEA + 26, side, 5, SEA + 26, side * 3, "dark_prismarine");
        }
        for (int step = 0; step < 40; step++) {
            double angle = step * Math.PI / 20;
            int dx = (int) Math.round(0.2 + Math.cos(angle) * 4.6);
            int dz = (int) Math.round(Math.sin(angle) * 4.6);
            boolean lost = step >= 24 && step < 29;
            site.set(dx, SEA + 28, dz, "gold_block");
            if (!lost) {
                site.set(dx, SEA + 29, dz, "gold_block");
                if (step % 5 == 0) {
                    site.set(dx, SEA + 29, dz, "sea_lantern");
                    site.box(dx, SEA + 30, dz, dx, SEA + 32, dz, "gold_block");
                }
            }
        }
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
