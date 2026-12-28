package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;

/**
 * How a boat looks for the player who sails it: what the shipwright and the painter have done, what hangs on it and who sails
 * along.
 *
 * @param fitted how far every {@link Upgrade} is, in the order of its constants
 */
record Dress(List<Float> fitted, List<Integer> colours, List<Trophies.Hung> trophies, List<Animal> animals) {

    static Dress of(Journal journal, Boat boat) {
        List<Float> levels = new ArrayList<>();
        for (Upgrade upgrade : Upgrade.values()) {
            levels.add((float) journal.level(upgrade));
        }
        return new Dress(
                List.copyOf(levels),
                journal.paintwork.colours(boat),
                journal.trophies.hung(boat),
                journal.companions.seen(boat));
    }
}
