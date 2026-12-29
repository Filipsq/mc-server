package pl.mchosting.server.lowisko;

import java.util.Locale;
import java.util.Optional;

/**
 * The medals of a {@link Track}. All numbers that decide how hard they are stand here: a gold one is within reach of everybody
 * who looks from gate to gate and does not touch anything, without the turbo of the boat.
 */
enum RaceMedal {
    BRAZ("Brązowy medal", "brązu", 0xE08A4C, 155, 5),
    SREBRO("Srebrny medal", "srebra", 0xD6E4EE, 128, 15),
    ZLOTO("Złoty medal", "złota", 0xFFC93C, 110, 40);

    final String label;

    /** The word after "do". */
    final String to;

    final int colour;

    /** The slowest time that is enough, in percent of {@link Track#par}. */
    private final int percent;

    /** What it brings, in percent of {@link Track#prize}: all three together about as much as five minutes of fishing there. */
    private final int share;

    RaceMedal(String label, String to, int colour, int percent, int share) {
        this.label = label;
        this.to = to;
        this.colour = colour;
        this.percent = percent;
        this.share = share;
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The slowest time that is enough on a track, in milliseconds. */
    int limit(Track track) {
        return track.par * percent / 100;
    }

    long shells(Track track) {
        return track.prize * share / 100;
    }

    /** The best medal for a time in milliseconds. */
    static Optional<RaceMedal> of(Track track, int time) {
        for (int i = values().length - 1; i >= 0; i--) {
            if (time <= values()[i].limit(track)) {
                return Optional.of(values()[i]);
            }
        }
        return Optional.empty();
    }

    /** The next better one, empty after gold. */
    static Optional<RaceMedal> after(Optional<RaceMedal> medal) {
        int next = medal.map(one -> one.ordinal() + 1).orElse(0);
        return next < values().length ? Optional.of(values()[next]) : Optional.empty();
    }
}
