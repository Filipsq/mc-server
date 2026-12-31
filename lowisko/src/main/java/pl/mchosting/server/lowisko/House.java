package pl.mchosting.server.lowisko;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A house block by block, in the directions of its {@link Plot}, and the places in it the game needs. Every house is the same for
 * every owner; it is drawn once and turned to where it stands. What stands on a plot without an owner is drawn here as well, see
 * {@link #free}.
 *
 * @param stage the {@link Stage}, or the number that {@link #free} gives
 * @param blocks what differs from the water, by the block of the plot; piles go on down into the sea floor
 * @param pedestals the places for treasures: the middle of the top of every pedestal
 * @param statue the foot of the golden fish on the roof
 */
record House(
        int stage,
        Map<Harbour.Spot, String> blocks,
        Optional<Tank> tank,
        List<Harbour.Spot> pedestals,
        Optional<Harbour.Spot> statue) {

    /** One more whenever anything here or in {@link Vacant} is drawn differently: then the houses in a saved world are built anew. */
    static final int LOOK = 2;

    /** Where one stands on the deck. */
    static final int FEET = Harbour.DECK + 1;

    private static final House[] ALL = new House[Stage.MOST + 1 + Vacant.KINDS];

    /** What stands on a plot nobody has; the number is asked for like that of a stage. */
    static int free(Plot plot) {
        return Stage.MOST + 1 + plot.number() % Plot.PLACES % Vacant.KINDS;
    }

    /** Draws a house the first time it is asked for; that takes a moment, so better not on the main thread. */
    static synchronized House of(int stage) {
        if (ALL[stage] == null) {
            ALL[stage] = draw(stage);
        }
        return ALL[stage];
    }

    private static House draw(int stage) {
        Draft draft = new Draft();
        switch (stage) {
            case 0 -> Hut.lot(draft);
            case 1 -> Hut.shed(draft);
            case 2 -> Hut.cottage(draft);
            case 3, 4, 5, 6, 7 -> Manor.of(stage).build(draft);
            case 8, 9, 10 -> Palace.of(stage).build(draft);
            default -> Vacant.draw(stage - Stage.MOST - 1, draft);
        }
        return draft.finish(stage);
    }

    /** All that were drawn already, for tests and pictures. */
    static List<House> all() {
        for (int stage = 0; stage < ALL.length; stage++) {
            of(stage);
        }
        return Arrays.asList(ALL);
    }

    /** What stands on a block of the plot; "water" and "air" where the house has nothing. */
    String at(int x, int y, int z) {
        String block = blocks.get(new Harbour.Spot(x, y, z));
        return block != null ? block : y <= Harbour.SEA ? "water" : "air";
    }
}
