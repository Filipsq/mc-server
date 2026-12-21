package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Colosseum.*;
import static pl.mchosting.server.legendy.LobbyPalette.*;

import pl.mchosting.server.legendy.LobbyHall.Local;

/**
 * The guild hall in the south-west: a library with tall bookshelves along the walls, the steward's counter, a desk
 * with the chronicle on a lectern, candles and a chair, a cyan carpet with a gold border, guild banners on the back
 * wall and plants in the corners.
 */
final class LobbyGuild {
    static void build(Local l) {
        LobbyHalls.floor(l, (u, v) -> v <= 1 ? QUARTZ_BRICKS : Math.abs(u) == 5 ? "light_blue_concrete" : OAK);
        // Carpet with a gold border in front of the desk.
        for (int u = -4; u <= 0; u++)
            for (int v = 2; v <= 6; v++) {
                boolean edge = u == -4 || u == 0 || v == 2 || v == 6;
                l.set(u, v, 1, edge ? "yellow_carpet" : u == -2 || v == 4 ? "blue_carpet" : CYAN_CARPET);
            }
        // Bookshelves to the ceiling's height along the left wall and behind the steward.
        for (int v = 7; v <= 10; v++) {
            boolean post = v == 7 || v == 10;
            for (int h = 1; h <= 5; h++)
                l.set(
                        -7,
                        v,
                        h,
                        post
                                ? "stripped_dark_oak_log[axis=y]"
                                : h == 3
                                        ? "chiseled_bookshelf[facing=" + l.dir("right")
                                                + ",slot_0_occupied=true,slot_1_occupied=true,slot_2_occupied=false,slot_3_occupied=true,slot_4_occupied=true,slot_5_occupied=true]"
                                        : "bookshelf");
            l.set(-7, v, 6, slab("dark_oak_slab", false));
            l.set(-6, v, 6, LobbyCanvas.AIR);
        }
        for (int u = 4; u <= 7; u++) {
            l.fill(u, 10, 1, 5, u == 4 ? "stripped_dark_oak_log[axis=y]" : "bookshelf");
            l.set(u, 10, 6, slab("dark_oak_slab", false));
        }
        for (int v = 7; v <= 9; v++) l.fill(7, v, 1, 4, v == 7 ? "stripped_dark_oak_log[axis=y]" : "bookshelf");
        // The desk of the chronicle: dark oak with candles, the chronicle on a lectern, a chair behind.
        for (int u = -4; u <= -1; u++) {
            l.set(u, 8, 1, u == -4 || u == -1 ? OAK : "stripped_dark_oak_log[axis=" + LobbyHalls.axis(l) + "]");
            l.set(u, 8, 2, slab("dark_oak_slab", false));
        }
        l.set(-4, 8, 2, "candle[candles=3,lit=true]");
        l.set(-1, 8, 2, "candle[candles=2,lit=true]");
        l.set(-2, 7, 1, "lectern[facing=" + l.dir("front") + ",has_book=true]");
        l.set(-3, 9, 1, l.stairs("dark_oak", "back", false));
        // Banners of the guild on the back wall, either side of the crest above.
        for (int u : new int[] {-4, 0}) {
            l.set(u, 10, 6, banner(l.dir("front")));
            l.set(u, 10, 8, banner(l.dir("front")));
        }
        l.set(-6, 2, 1, "potted_azalea_bush");
        l.set(6, 6, 1, "potted_flowering_azalea_bush");
        l.set(6, 2, 1, "barrel[facing=up,open=false]");
        l.set(6, 2, 2, "potted_fern");
        LobbyHalls.counter(l, "candle[candles=1,lit=true]");
    }

    private LobbyGuild() {}
}
