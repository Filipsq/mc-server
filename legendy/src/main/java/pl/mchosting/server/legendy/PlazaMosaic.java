package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LobbyPalette.*;

/** Flat inlays. All coordinates are on the lobby's walkable paving layer. */
final class PlazaMosaic {
    static final String INK = "blue_terracotta";
    static final String[] PETALS = {
        "cyan_concrete", "lime_concrete", "emerald_block", "pink_concrete",
        "magenta_concrete", "purple_concrete", "orange_concrete", "light_blue_concrete"
    };

    // North at the top. One character per block, seen from the southern gate.
    private static final String[] DRAGON = {
        "..G.......G..",
        "..GG..G..GG..",
        "..GCGGGGGCG..",
        "G.CCCPCPCCC.G",
        "GG.CCCCCCC.GG",
        ".CCKCCPCCKCC.",
        "..CKWKCKWKC..",
        "...CKCCCKC...",
        "..G.CPPPC.G..",
        "...GCKCKCG...",
        "....GCCCG....",
        ".....GPG.....",
        "......G......"
    };
    private static final String[] THUNDER = {
        "......G......",
        "...G.GWG.G...",
        ".G.GGGCGGG.G.",
        ".GGCCCGCCCGG.",
        "..GGGGGGGGG..",
        "..WWCCCCPWW..",
        ".WWKKCCCKKWW.",
        "..WCLLCLLCW..",
        ".WWCCCPCPCWW.",
        "..WPPWWWPPW..",
        "...WWWPWWW...",
        "....WWWWW....",
        "......W......"
    };
    private static final String[] BOLT = {
        "........GGGG...",
        ".......GWWG....",
        "......GWWG.....",
        "G....GWWG.....G",
        "GG..GWWWG....GG",
        ".GGGWWWWGGGGGG.",
        "..GGGGGWWWGGG..",
        "......GWWG.....",
        ".....GWWG......",
        ".....GWG.......",
        "....GGG........",
        "....G.........."
    };

    static final int RING_X = 15, RING_Z = 46;

    static String emblem(int x, int z) {
        int u = Math.abs(x);
        if (u <= 8 && z >= 18 && z <= 34) {
            double r = Math.hypot(x, z - 26);
            if (r <= 8.4) {
                if (r > 7.5) return x == 0 || z == 26 ? SEA_LANTERN : GOLD;
                return pixel(BOLT, x, z - 26, "cyan_concrete", "light_blue_concrete");
            }
        }
        if (Math.abs(u - 31) <= 9 && Math.abs(z - 13) <= 9) {
            int dx = x < 0 ? x + 31 : x - 31, dz = z - 13;
            double r = Math.hypot(dx, dz);
            if (r <= 8.65) {
                if (r > 7.65) return dx == 0 || dz == 0 ? SEA_LANTERN : GOLD;
                return x < 0
                        ? pixel(DRAGON, dx, dz, "red_concrete", "orange_concrete")
                        : pixel(THUNDER, dx, dz, "purple_concrete", "light_blue_concrete");
            }
        }
        if (Math.abs(u - RING_X) <= 9 && Math.abs(z - RING_Z) <= 9) {
            int dx = u - RING_X, dz = z - RING_Z;
            double r = Math.hypot(dx, dz);
            if (r <= 8.7) {
                String team = x < 0 ? "cyan_concrete" : "magenta_concrete";
                if (r > 7.65) return dx * dz == 0 ? GOLD : INK;
                if (r > 6.6) return dx == dz || dx == -dz ? SEA_LANTERN : team;
                if (Math.hypot(dx, Math.abs(dz) - 4) < 1.55) return dx == 0 && Math.abs(dz) == 4 ? SEA_LANTERN : team;
                if (r <= 1) return GOLD;
                if (r <= 2.1 || dz == 0) return INK;
                return r < 5.6 ? QUARTZ : QUARTZ_BRICKS;
            }
        }
        return null;
    }

    private static String pixel(String[] art, int dx, int dz, String main, String detail) {
        int row = dz + art.length / 2, col = dx + art[0].length() / 2;
        if (row < 0 || row >= art.length || col < 0 || col >= art[row].length()) return INK;
        return switch (art[row].charAt(col)) {
            case 'G' -> GOLD;
            case 'W' -> QUARTZ;
            case 'L' -> SEA_LANTERN;
            case 'K' -> "black_concrete";
            case 'C' -> main;
            case 'P' -> detail;
            default -> INK;
        };
    }

    private PlazaMosaic() {}
}
