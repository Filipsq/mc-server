package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * How a boat looks for the player who sails it: what the shipwright and the painter have done, what hangs on it and who sails
 * along.
 *
 * @param fitted how far every {@link Upgrade} is, in the order of its constants
 * @param trophies what has a place on it
 * @param coming the one of them that is still on its way there
 * @param flag the one of the crew of its owner
 */
record Dress(
        List<Float> fitted,
        List<Integer> colours,
        List<Trophies.Hung> trophies,
        Optional<Trophy> coming,
        List<Animal> animals,
        Optional<Flag> flag) {

    /** @param golden whether it has the golden edge of the last step of {@link Perk#BANDERA} */
    record Flag(Banner banner, boolean golden) {}

    static Dress of(Journal journal, Boat boat) {
        List<Float> levels = new ArrayList<>();
        for (Upgrade upgrade : Upgrade.values()) {
            levels.add((float) journal.level(upgrade));
        }
        return new Dress(
                List.copyOf(levels),
                journal.paintwork.colours(boat),
                journal.trophies.hung(boat),
                journal.trophies.coming(),
                journal.companions.seen(boat),
                journal.banner.map(banner -> new Flag(banner, journal.perks.golden())));
    }
}
