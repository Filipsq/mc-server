package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.random.RandomGenerator;

/** One fish at the end of the line. */
record Fish(Species species, double kilograms, Optional<Mutation> mutation) {

    /** How heavy the heaviest fish near an island gets, as a part of what its kind can weigh. */
    static final double SMALL = 0.35;

    /** A fish of the given rarity from the waters of an island. */
    static Fish roll(Island island, Rarity rarity, RandomGenerator random) {
        return roll(island, rarity, Power.BRAK, random);
    }

    /** The same for a rod with this power. */
    static Fish roll(Island island, Rarity rarity, Power power, RandomGenerator random) {
        // An island whose fish are not made yet has those of the port.
        List<Species> swimming = Species.of(Species.of(island).isEmpty() ? Island.PORT : island, rarity);
        return of(swimming.get(random.nextInt(swimming.size())), Mutation.roll(power, random), random);
    }

    /** A fish of the given kind; light ones are common, very heavy ones are rare. */
    static Fish of(Species species, Optional<Mutation> mutation, RandomGenerator random) {
        return of(species, mutation, 0, random);
    }

    /**
     * The same with a push towards the heavy end.
     *
     * @param heft 0 for none; with 100 the middle one of many fish is about twice as far from the lightest
     */
    static Fish of(Species species, Optional<Mutation> mutation, int heft, RandomGenerator random) {
        double share = Math.pow(random.nextDouble(), 2.2 * 100 / (100 + heft));
        return new Fish(species, species.lightest + (species.heaviest - species.lightest) * share, mutation);
    }

    /** One of the small fish near an island: without a mutation, and never heavier than a part of its kind. */
    static Fish small(Island island, Rarity rarity, RandomGenerator random) {
        List<Species> swimming = Species.of(island, rarity);
        Species species = swimming.get(random.nextInt(swimming.size()));
        double share = of(species, Optional.empty(), random).share() * SMALL;
        return new Fish(species, species.lightest + (species.heaviest - species.lightest) * share, Optional.empty());
    }

    /** Where its weight lies between the lightest and the heaviest of its kind, 0 to 1. */
    double share() {
        return (kilograms - species.lightest) / (species.heaviest - species.lightest);
    }

    /** "0,42 kg", "14,2 kg", "231 kg". */
    static String weight(double kilograms) {
        String format = kilograms < 1 ? "%.2f kg" : kilograms < 100 ? "%.1f kg" : "%.0f kg";
        return String.format(Locale.ROOT, format, kilograms).replace('.', ',');
    }

    String model(String part) {
        return "lowisko/" + species.id() + "_" + part
                + mutation.map(kind -> "_" + kind.id()).orElse("");
    }
}
