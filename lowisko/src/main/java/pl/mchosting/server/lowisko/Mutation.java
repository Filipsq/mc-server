package pl.mchosting.server.lowisko;

import java.util.Locale;
import java.util.Optional;
import java.util.random.RandomGenerator;

/** A rare look of a fish that makes it worth more. The name in lower case is also the name of its palette. */
enum Mutation {
    BLYSZCZACA("Błyszcząca", 0xFFF3B0, 15, 2),
    LODOWA("Lodowa", 0x8FE9FF, 60, 5),
    ZLOTA("Złota", 0xFFC93C, 200, 10),
    WIDMOWA("Widmowa", 0x7DFFD9, 1000, 25);

    final String label;
    final int colour;

    /** One fish in this many has it. */
    final int oneIn;

    /** How many times more the fish is worth. */
    final int worth;

    Mutation(String label, int colour, int oneIn, int worth) {
        this.label = label;
        this.colour = colour;
        this.oneIn = oneIn;
        this.worth = worth;
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** For an angler without anything that calls them. */
    static Optional<Mutation> roll(RandomGenerator random) {
        return roll(Power.BRAK, 0, random);
    }

    /**
     * Every fish has at most one; the rarest is tried first.
     *
     * @param more by how many percent all of them are likelier, see {@link Stat#ODMIANY}
     */
    static Optional<Mutation> roll(Power power, int more, RandomGenerator random) {
        for (int i = values().length - 1; i >= 0; i--) {
            if (random.nextInt(100 * values()[i].oneIn(power)) < 100 + more) {
                return Optional.of(values()[i]);
            }
        }
        return Optional.empty();
    }

    /** One fish in this many has it when it is caught with this power. */
    int oneIn(Power power) {
        return switch (power) {
            case KORAL -> Math.max(1, oneIn / 2);
            case DUCHY -> this == WIDMOWA ? oneIn / 33 : oneIn;
            case MROZ -> this == LODOWA ? oneIn / 4 : oneIn;
            default -> oneIn;
        };
    }

    /** One of them for certain, in the same proportion as otherwise. */
    static Mutation any(RandomGenerator random) {
        for (int i = values().length - 1; i > 0; i--) {
            if (random.nextInt(values()[i].oneIn / BLYSZCZACA.oneIn + 1) == 0) {
                return values()[i];
            }
        }
        return BLYSZCZACA;
    }
}
