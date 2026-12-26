package pl.mchosting.server.lowisko;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A house block by block, in the directions of its {@link Plot}, and the places in it the game needs. Every house is the same for
 * every owner; it is drawn once and turned to where it stands.
 *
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

    private static final House[] ALL = new House[Stage.MOST + 1];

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
            default -> Palace.of(stage).build(draft);
        }
        return draft.finish(stage);
    }

    /** All that were drawn already, for tests and pictures. */
    static List<House> all() {
        for (int stage = 0; stage <= Stage.MOST; stage++) {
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
