package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Colosseum.*;
import static pl.mchosting.server.legendy.LobbyPalette.*;

import pl.mchosting.server.legendy.LobbyHall.Local;

/**
 * The companions' hall in the east: the druid's garden under the arch. Moss and flowers, two small azalea trees, a
 * planter of flowering bushes, shelves of potted herbs and books, a cyan carpet from the door to the counter. North of
 * it a round herb garden with the duo trade and the Eclipse gallery.
 */
final class LobbyGarden {
    private static final String[] FLOWERS = {"allium", "azure_bluet", "oxeye_daisy", "cornflower", "lily_of_the_valley"
    };
    private static final String[] POTS = {
        "potted_fern",
        "potted_allium",
        "potted_azalea_bush",
        "potted_blue_orchid",
        "potted_flowering_azalea_bush",
        "potted_lily_of_the_valley",
        "potted_red_tulip"
    };

    static void build(Local l) {
        LobbyHalls.floor(l, (u, v) -> path(u, v) ? "mud_bricks" : MOSS);
        for (int u = -7; u <= 7; u++)
            for (int v = 0; v <= LobbyHall.ROOM; v++) {
                if (path(u, v)) {
                    if (Math.abs(u) <= 1 && v >= 1 || v == 5 && u >= 0) l.set(u, v, 1, CYAN_CARPET);
                    continue;
                }
                double n = LobbyGround.noise(l.f().x(u, v), l.f().z(u, v), 21);
                if (n < .34 && v >= 2) l.set(u, v, 1, FLOWERS[(int) (n * 100) % FLOWERS.length]);
                else if (n < .5 && v >= 2) l.set(u, v, 1, "short_grass");
            }
        tree(l, -5, 2, 4);
        tree(l, -4, 9, 5);
        LobbyCraft.tree(l.c(), l.f().x(-9, 8), 0, l.f().z(-9, 8), 5, 2.4, "cherry_log[axis=y]", CHERRY);
        LobbyCraft.tree(l.c(), l.f().x(9, 8), 0, l.f().z(9, 8), 5, 2.4, "oak_log[axis=y]", LEAVES);
        // A planter of flowering bushes along the left wall.
        for (int v = 7; v <= 8; v++) {
            l.set(-7, v, 1, "dark_oak_planks");
            l.set(-7, v, 2, v == 7 ? "flowering_azalea" : "azalea");
            l.set(-7, v, 1, MOSS);
        }
        // Herb shelves and books on the back wall.
        for (int u = -1; u <= 1; u++) {
            l.fill(u, 10, 1, 3, u == 0 ? "bookshelf" : OAK);
            l.set(u, 10, 4, slab("dark_oak_slab", false));
        }
        for (int u = 5; u <= 7; u++) l.fill(u, 10, 1, 4, "bookshelf");
        int i = 0;
        for (int u = -1; u <= 1; u += 2) l.set(u, 10, 5, POTS[i++ % POTS.length]);
        // A small shelf of pots on the right wall.
        for (int v = 7; v <= 9; v++) {
            l.set(7, v, 2, slab("dark_oak_slab", true));
            l.set(7, v, 3, POTS[(v + 2) % POTS.length]);
            l.set(7, v, 1, v == 8 ? "lectern[facing=" + l.dir("left") + ",has_book=true]" : "potted_fern");
        }
        LobbyHalls.counter(l, "potted_flowering_azalea_bush");
        l.set(KEEPER_U + 2, 10, 1, "lectern[facing=" + l.dir("front") + ",has_book=true]");
        l.set(-1, 6, 1, "lectern[facing=" + l.dir("front") + ",has_book=true]");
    }

    /** The carpeted walk from the door to the counter. */
    private static boolean path(int u, int v) {
        return Math.abs(u) <= 1 && v <= 6 || v >= 4 && v <= 5 || v <= 1;
    }

    /** A small azalea tree: oak trunk, a round crown of azalea and flowering azalea leaves. */
    static void tree(Local l, int u0, int v0, int height) {
        l.set(u0, v0, 0, MOSS);
        for (int h = 1; h <= height; h++) l.set(u0, v0, h, "oak_log[axis=y]");
        for (int du = -2; du <= 2; du++)
            for (int dv = -2; dv <= 2; dv++)
                for (int h = height - 1; h <= height + 2; h++) {
                    double d = Math.sqrt(du * du + dv * dv + (h - height - .3) * (h - height - .3) * 1.6);
                    if (d > 2.3 || du == 0 && dv == 0 && h <= height) continue;
                    int u = u0 + du, v = v0 + dv;
                    if (Math.abs(u) > 7 || v < 1 || v > 10) continue;
                    double n = LobbyGround.noise(l.f().x(u, v), l.f().z(u, v), h + 40);
                    if (d > 1.9 && n < .3) continue;
                    l.set(u, v, h, n < .28 ? BLOOM : AZALEA);
                }
    }

    /** The herb garden north of the hall: moss, flowers and a low hedge of azalea, open towards the square. */
    static void garden(LobbyCanvas c) {
        Point g = GARDEN;
        for (int x = g.x() - 8; x <= g.x() + 8; x++)
            for (int z = g.z() - 8; z <= g.z() + 8; z++) {
                double r = Math.hypot(x - g.x(), z - g.z());
                if (r >= YARD) continue;
                boolean open = LobbyArmory.opening(x - g.x(), z - g.z(), g);
                if (r < YARD - 1) {
                    boolean walk = r < 1.6 || open && r > 3.2 || r > 3.4 && r < 4.6;
                    c.set(x, 0, z, walk ? "packed_mud" : MOSS);
                    double n = LobbyGround.noise(x, z, 31);
                    if (!walk && n < .55) c.set(x, 1, z, FLOWERS[(int) (n * 97) % FLOWERS.length]);
                    continue;
                }
                c.set(x, 0, z, open ? "packed_mud" : MOSS);
                if (!open) c.set(x, 1, z, LobbyGround.noise(x, z, 33) < .3 ? BLOOM : AZALEA);
            }
        // A flowering tree in the middle, a stone basin at its foot.
        c.set(g.x(), 0, g.z(), MOSS);
        c.fill(1, 4, g.x(), g.z(), "oak_log[axis=y]");
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++)
                for (int h = 4; h <= 6; h++) {
                    double d = Math.sqrt(dx * dx + dz * dz + (h - 4.6) * (h - 4.6) * 2);
                    if (d < 2.5 && !(dx == 0 && dz == 0 && h == 4))
                        c.set(
                                g.x() + dx,
                                h,
                                g.z() + dz,
                                LobbyGround.noise(g.x() + dx, g.z() + dz, h) < .35 ? BLOOM : AZALEA);
                }
    }

    private LobbyGarden() {}
}
