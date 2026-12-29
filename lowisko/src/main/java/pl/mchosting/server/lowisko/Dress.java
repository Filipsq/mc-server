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
 * @param flag the one of the crew of its owner, or the black one
 */
record Dress(
        List<Float> fitted,
        List<Integer> colours,
        List<Trophies.Hung> trophies,
        Optional<Trophy> coming,
        List<Animal> animals,
        Optional<Flag> flag) {

    /**
     * What the model of a flag is told.
     *
     * @param colours the cloth, its band and the sign
     * @param sign which one, counted from 1 as in {@link Emblem}
     * @param golden whether it has the golden edge of the last step of {@link Perk#BANDERA}
     */
    record Flag(List<Integer> colours, int sign, boolean golden) {

        /** The one of whoever has taken a fish from somebody, see {@link Theft}. No crew can choose this sign. */
        static final Flag BLACK = new Flag(List.of(0x17171F, 0x2B2B38, 0xFFF6E0), Emblem.values().length + 1, false);

        static Flag of(Banner banner, boolean golden) {
            return new Flag(banner.colours(), banner.emblem().ordinal() + 1, golden);
        }

        static Flag of(Crew crew) {
            return of(crew.banner(), crew.perks().golden());
        }
    }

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
                journal.black
                        ? Optional.of(Flag.BLACK)
                        : journal.banner.map(banner -> Flag.of(banner, journal.perks.golden())));
    }
}
