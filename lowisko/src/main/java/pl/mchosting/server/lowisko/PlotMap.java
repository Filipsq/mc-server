package pl.mchosting.server.lowisko;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

/**
 * The little map of a settlement in the windows about plots, drawn by {@code resourcepack/lowisko_plots.py}: where every house stands
 * and which places are free. Pure.
 */
final class PlotMap {

    /** What a plot is for whoever looks at the map. */
    enum Look {
        FREE("osada_wolna", 0x7CF06B),
        TAKEN("osada_dom", 0xF4E3CC),
        FRIEND("osada_dom", 0x8FD0FF),
        OWN("osada_dom", 0xFFC93C);

        private final String picture;
        private final int colour;

        Look(String picture, int colour) {
            this.picture = picture;
            this.colour = colour;
        }

        /** The mark of this kind beside the words that explain it. */
        void explain(WindowArt art, double x) {
            art.picture(picture, WORDS, x, colour);
        }
    }

    private static final int TOP = 35;

    /** Over the five columns at the right. */
    private static final double LEFT = 79;

    private static final double SIDE = 90;

    /** Pixels for a block. */
    private static final double SCALE = SIDE / 332;

    private static final double MARK = 7.5;
    private static final double RING = 10.5;

    /** Where the marks stand that explain the map. */
    private static final int WORDS = 175;

    private PlotMap() {}

    static Look look(Optional<UUID> owner, UUID player, Set<UUID> friends) {
        return owner.map(id -> id.equals(player) ? Look.OWN : friends.contains(id) ? Look.FRIEND : Look.TAKEN)
                .orElse(Look.FREE);
    }

    /** @param chosen the number of the plot it is about, or -1 */
    static void paint(WindowArt art, int settlement, int chosen, Function<Plot, Look> looks) {
        art.picture("osada_plan", TOP, LEFT);
        for (int place = 0; place < Plot.PLACES; place++) {
            Plot plot = new Plot(settlement * Plot.PLACES + place);
            Look look = looks.apply(plot);
            art.picture(look.picture, top(plot, MARK), left(plot, MARK), look.colour);
        }
        if (chosen >= 0) {
            Plot plot = new Plot(chosen);
            art.picture("osada_ta", top(plot, RING), left(plot, RING));
        }
    }

    /** The middle of the house; the picture lies around it. */
    private static double left(Plot plot, double size) {
        double x = plot.worldX(0.5, (Plot.BACK + Plot.FRONT) / 2.0) - 0.5 - Lagoon.middle(plot.settlement());
        return WindowArt.rounded(LEFT + SIDE / 2 + x * SCALE - size / 2);
    }

    /** Whole pixels: a picture of the font has its height once and for all. */
    private static int top(Plot plot, double size) {
        double z = plot.worldZ(0.5, (Plot.BACK + Plot.FRONT) / 2.0) - 0.5;
        return TOP + (int) Math.floor(SIDE / 2 + z * SCALE - size / 2 + 0.5);
    }
}
