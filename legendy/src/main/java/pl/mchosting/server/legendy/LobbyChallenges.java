package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Colosseum.*;
import static pl.mchosting.server.legendy.LobbyPalette.*;

import pl.mchosting.server.legendy.LobbyHall.Local;

/**
 * The challenges hall in the south-east: a stepped quartz podium for the gold, silver and bronze cups (item displays
 * on top, see {@link Colosseum#PROPS}), racks of spears, banners, the guard of the trials behind the counter and the
 * keeper of the records at his table on the left.
 */
final class LobbyChallenges {
    static void build(Local l) {
        LobbyHalls.floor(l, (u, v) -> {
            int d = Math.abs(u), stripe = Math.floorMod(v + d, 5);
            if (d >= 5) return stripe == 0 ? GOLD : QUARTZ_BRICKS;
            return switch (stripe) {
                case 0 -> GOLD;
                case 1 -> "magenta_concrete";
                case 2 -> "purple_concrete";
                default -> SMOOTH;
            };
        });
        // Podium against the back: gold in the middle (two blocks), silver on the left (one and a half), bronze on
        // the right (one), quartz steps in front.
        for (int u = -3; u <= 3; u++)
            for (int v = 7; v <= 9; v++) {
                boolean gold = Math.abs(u) <= 1;
                l.set(u, v, 1, gold ? QUARTZ_BRICKS : QUARTZ);
                if (gold) l.set(u, v, 2, u == 0 && v == 8 ? CHISELED_QUARTZ : QUARTZ);
                else if (u < 0) l.set(u, v, 2, slab(QUARTZ_SLAB, false));
            }
        for (int u = -3; u <= 3; u++) l.set(u, 6, 1, l.stairs("smooth_quartz", "back", false));
        // Keep the side approaches clear of the barrel.
        l.set(-6, 10, 1, "barrel[facing=up,open=false]");
        // The keeper of the records beside the podium: a small table with a lantern and the chronicle of times.
        l.set(-6, 8, 1, OAK);
        l.set(-6, 8, 2, slab("dark_oak_slab", false));
        l.set(-7, 8, 1, OAK);
        l.set(-7, 8, 2, LANTERN);
        // The guard of the trials on the right, a rack of weapons and barrels behind him.
        for (int v = 8; v <= 10; v++) l.fill(7, v, 1, 3, v == 9 ? OAK : "stripped_dark_oak_log[axis=y]");
        l.set(6, 10, 1, "barrel[facing=up,open=false]");
        l.set(6, 9, 1, "barrel[facing=up,open=false]");
        // Banners on the back wall.
        for (int u : new int[] {-5, 0, 5}) {
            l.set(u, 10, 6, banner(l.dir("front")));
            l.set(u, 10, 8, banner(l.dir("front")));
        }
    }

    private LobbyChallenges() {}
}
