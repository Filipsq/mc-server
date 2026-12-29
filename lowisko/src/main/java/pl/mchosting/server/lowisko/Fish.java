package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.random.RandomGenerator;

/** One fish at the end of the line. The oldest and rarest kinds never have a mutation, whoever asks for one. */
record Fish(Species species, double kilograms, Optional<Mutation> mutation) {

    /** How heavy the heaviest fish near an island gets, as a part of what its kind can weigh. */
    static final double SMALL = 0.35;

    Fish {
        mutation = species.alone() ? Optional.empty() : mutation;
    }

    /** A fish of the given rarity from the waters of an island. */
    static Fish roll(Island island, Rarity rarity, RandomGenerator random) {
        return roll(island, rarity, Power.BRAK, 0, random);
    }

    /**
     * The same for a rod with this power.
     *
     * @param more by how many percent mutations are likelier
     */
    static Fish roll(Island island, Rarity rarity, Power power, int more, RandomGenerator random) {
        // An island whose fish are not made yet has those of the port.
        List<Species> swimming = Species.of(Species.of(island).isEmpty() ? Island.PORT : island, rarity);
        return of(swimming.get(random.nextInt(swimming.size())), Mutation.roll(power, more, random), random);
    }

    /** A fish of the given kind; light ones are common, very heavy ones are rare, see {@link Weight}. */
    static Fish of(Species species, Optional<Mutation> mutation, RandomGenerator random) {
        return of(species, mutation, 0, random);
    }

    /**
     * The same with a push towards the heavy end.
     *
     * @param heft 0 for none; with 100 the very heavy ones come twice as often
     */
    static Fish of(Species species, Optional<Mutation> mutation, int heft, RandomGenerator random) {
        return of(species, mutation, Weight.share(Math.pow(random.nextDouble(), 100.0 / (100 + heft))));
    }

    /** The one with this {@link #share}. */
    static Fish of(Species species, Optional<Mutation> mutation, double share) {
        return new Fish(species, species.lightest + (species.heaviest - species.lightest) * share, mutation);
    }

    /** One of the small fish near an island: without a mutation, and never heavier than a part of its kind. */
    static Fish small(Island island, Rarity rarity, RandomGenerator random) {
        List<Species> swimming = Species.of(island, rarity);
        Species species = swimming.get(random.nextInt(swimming.size()));
        double share = Math.min(1, of(species, Optional.empty(), random).share()) * SMALL;
        return of(species, Optional.empty(), share);
    }

    /** Where its weight lies between the lightest (0) and the usual heaviest (1) of its kind; more for the huge ones. */
    double share() {
        return (kilograms - species.lightest) / (species.heaviest - species.lightest);
    }

    /** The class of its weight. */
    Weight weight() {
        return Weight.of(Prices.share(this));
    }

    /** How many times larger than its model it is seen. */
    double size() {
        return Weight.size(share());
    }

    /** "0,42 kg", "14,2 kg", "231 kg". */
    static String weight(double kilograms) {
        String format = kilograms < 1 ? "%.2f kg" : kilograms < 100 ? "%.1f kg" : "%.0f kg";
        return String.format(Locale.ROOT, format, kilograms).replace('.', ',');
    }

    String model(String part) {
        return "lowisko/" + part(part);
    }

    /** The name of a part of its model in the folder of the game. */
    String part(String part) {
        return species.id() + "_" + part + mutation.map(kind -> "_" + kind.id()).orElse("");
    }
}
