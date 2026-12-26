package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.random.RandomGenerator;

/** One fish at the end of the line. */
record Fish(Species species, double kilograms, Optional<Mutation> mutation) {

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
        double share = Math.pow(random.nextDouble(), 2.2);
        return new Fish(species, species.lightest + (species.heaviest - species.lightest) * share, mutation);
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
