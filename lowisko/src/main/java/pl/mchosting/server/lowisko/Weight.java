package pl.mchosting.server.lowisko;

import java.util.Locale;
import java.util.Optional;

/**
 * The eight classes of weight. Most fish are small or middling; every class above is rarer and pays more, and a monster is one
 * fish in a thousand that is worth twenty others of its kind.
 *
 * <p>Where a fish stands is its share: 0 for the lightest of its kind and 1 for {@link Species#heaviest}, the heaviest that
 * anybody expects. The three highest classes are heavier than that.
 */
enum Weight {
    KRUSZYNA("Kruszyna", 0x9AA9B5, 2_000, 0, 50, 0.7),
    MALA("Mała", 0xD5DEE6, 2_800, 60, 75, 0.78),
    SREDNIA("Średnia", 0x8FE388, 2_600, 200, 100, 0.88),
    DUZA("Duża", 0x4FC4F5, 1_500, 420, 150, 0.97),
    WIELKA("Wielka", 0x8F8BFF, 750, 700, 225, 1.07),
    OLBRZYMIA("Olbrzymia", 0xFFB02E, 270, 1_000, 400, 1.2),
    KOLOS("Kolos", 0xFF7A3C, 70, 1_500, 800, 1.45),
    POTWOR("Potwór", 0xFF4F6B, 10, 2_300, 2_000, 1.75);

    /** The chances of all classes together. */
    static final int ALL = 10_000;

    /** A whole share: the parts in which it is counted and saved. */
    static final int WHOLE = 1_000;

    /** The heaviest fish there is, in the same parts: four times the usual heaviest one. */
    static final int MOST = 4 * WHOLE;

    /** How large the heaviest one is, compared with its model. */
    private static final double LARGEST = 2.1;

    /** The lightest of a class brings so much less than one in its middle, and the heaviest so much more, in percent. */
    private static final int WITHIN = 10;

    final String label;
    final int colour;

    /** So many fish of {@link #ALL} are in this class. */
    final int chance;

    /** The share with which it begins. */
    final int from;

    /** What a fish in its middle brings, in percent of the price of a {@link #SREDNIA} one. */
    final int pays;

    /** How many times larger than its model the lightest fish of the class is. */
    private final double size;

    Weight(String label, int colour, int chance, int from, int pays, double size) {
        this.label = label;
        this.colour = colour;
        this.chance = chance;
        this.from = from;
        this.pays = pays;
        this.size = size;
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The share with which the next class begins. */
    int to() {
        return this == POTWOR ? MOST : values()[ordinal() + 1].from;
    }

    /** The class of a share in parts of {@link #WHOLE}. */
    static Weight of(int share) {
        Weight found = KRUSZYNA;
        for (Weight one : values()) {
            if (share >= one.from) {
                found = one;
            }
        }
        return found;
    }

    /** The class of a fish of this kind with a weight. */
    static Weight of(Species species, double kilograms) {
        return new Fish(species, kilograms, Optional.empty()).weight();
    }

    /** What a fish of this share brings, in percent of the price of one in the middle of {@link #SREDNIA}. */
    static double worth(int share) {
        Weight one = of(share);
        double place = Math.clamp((share - one.from) / (double) (one.to() - one.from), 0, 1);
        return one.pays * (100 - WITHIN + 2 * WITHIN * place) / 100;
    }

    /** How many times larger than its model a fish is seen; it grows without a jump from class to class. */
    static double size(double share) {
        Weight one = of((int) (share * WHOLE));
        double next = one == POTWOR ? LARGEST : values()[one.ordinal() + 1].size;
        double place = Math.clamp((share * WHOLE - one.from) / (one.to() - one.from), 0, 1);
        return one.size + (next - one.size) * place;
    }

    /**
     * The share of a fish.
     *
     * @param lot a number from 0 to 1; as many fish are below it as it says
     */
    static double share(double lot) {
        double left = lot * ALL;
        for (Weight one : values()) {
            if (left < one.chance || one == POTWOR) {
                return (one.from + (one.to() - one.from) * Math.min(1, left / one.chance)) / WHOLE;
            }
            left -= one.chance;
        }
        throw new IllegalStateException("no class for " + lot);
    }

    /** One of the classes that are heavier than anybody expects: people come to look at such a fish. */
    boolean huge() {
        return compareTo(OLBRZYMIA) >= 0;
    }
}
