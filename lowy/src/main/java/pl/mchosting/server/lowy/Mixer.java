package pl.mchosting.server.lowy;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.random.RandomGenerator;

/**
 * The mixer, a machine in the wall of the tunnel: a few animals go in with a small fee and one new
 * animal comes out. The income of the animals put in is added up and the draw decides whether the
 * new one earns less, about the same, more or much more than that.
 */
final class Mixer {

    /** Fewest and most animals for one go. */
    static final int MIN_ANIMALS = 3;

    static final int MAX_ANIMALS = 10;
    /** The fee is this many seconds of the income put in... */
    static final long FEE_SECONDS = 20;
    /** ...but at least this much. */
    static final long MIN_FEE = 100;

    /** What the draw can end with: its chance in percent and how the new income compares to the old. */
    enum Outcome {
        GORZEJ("Gorzej", "#ff6b6b", 45, 0.4, 0.8),
        PODOBNIE("Podobnie", "#ffe066", 35, 0.8, 1.2),
        LEPIEJ("Lepiej", "#6bff8f", 17, 1.5, 3.0),
        JACKPOT("JACKPOT", Colors.RAINBOW, 3, 5.0, 10.0);

        private final String displayName;
        private final String color;
        private final int percent;
        private final double minFactor;
        private final double maxFactor;

        Outcome(String displayName, String color, int percent, double minFactor, double maxFactor) {
            this.displayName = displayName;
            this.color = color;
            this.percent = percent;
            this.minFactor = minFactor;
            this.maxFactor = maxFactor;
        }

        String displayName() {
            return displayName;
        }

        String color() {
            return color;
        }

        int percent() {
            return percent;
        }

        double minFactor() {
            return minFactor;
        }

        double maxFactor() {
            return maxFactor;
        }
    }

    /**
     * The scale the result is shown on: how many times the new animal's income is what went in.
     * Must match the picture of the window ({@code mieszalnik_wynik} in the resource pack).
     */
    static final double[] SCALE = {0.4, 0.6, 0.8, 1.0, 1.2, 1.5, 2.0, 3.0, 5.0};

    /** New income divided by the income put in. */
    static double ratio(List<Specimen> inputs, Specimen result) {
        return result.income().doubleValue() / total(inputs).doubleValue();
    }

    /** The step of {@link #SCALE} closest to {@code ratio}; never on "the same" for a real loss or gain. */
    static int scaleStep(double ratio) {
        int best = 0;
        for (int i = 1; i < SCALE.length; i++) {
            if (Math.abs(Math.log(ratio / SCALE[i])) < Math.abs(Math.log(ratio / SCALE[best]))) {
                best = i;
            }
        }
        return best;
    }

    /** What came out of the machine. */
    record Result(Outcome outcome, Specimen specimen) {}

    private Mixer() {}

    static boolean accepts(int count) {
        return count >= MIN_ANIMALS && count <= MAX_ANIMALS;
    }

    /** Coins per second of everything put in. */
    static BigInteger total(List<Specimen> inputs) {
        return inputs.stream().map(Specimen::income).reduce(BigInteger.ZERO, BigInteger::add);
    }

    static BigInteger fee(List<Specimen> inputs) {
        return total(inputs).multiply(BigInteger.valueOf(FEE_SECONDS)).max(BigInteger.valueOf(MIN_FEE));
    }

    static Outcome rollOutcome(RandomGenerator random) {
        int roll = random.nextInt(100);
        for (Outcome outcome : Outcome.values()) {
            roll -= outcome.percent;
            if (roll < 0) {
                return outcome;
            }
        }
        return Outcome.PODOBNIE;
    }

    static Result mix(List<Specimen> inputs, RandomGenerator random) {
        Outcome outcome = rollOutcome(random);
        return new Result(outcome, make(inputs, outcome, random));
    }

    /**
     * The animal for an outcome: one of the species put in, with the size and coat whose income is
     * closest to the drawn part of the income put in. A worse outcome always earns less than what
     * went in and a better one always more, when the species put in allow it.
     */
    static Specimen make(List<Specimen> inputs, Outcome outcome, RandomGenerator random) {
        if (inputs.isEmpty()) {
            throw new IllegalArgumentException("nothing to mix");
        }
        double total = total(inputs).doubleValue();
        double factor = outcome.minFactor + random.nextDouble() * (outcome.maxFactor - outcome.minFactor);
        double target = Math.log(total * factor);
        Set<Species> kinds = new LinkedHashSet<>();
        inputs.forEach(input -> kinds.add(input.species()));
        List<Specimen> candidates = new ArrayList<>();
        for (Species species : kinds) {
            for (Size size : Size.values()) {
                for (Finish finish : Finish.values()) {
                    candidates.add(new Specimen(species, size, finish));
                }
            }
        }
        // So equally good candidates of different species all get their turn.
        Collections.shuffle(candidates, random);
        List<Specimen> fitting = candidates.stream()
                .filter(candidate -> fits(outcome, candidate.income().doubleValue(), total))
                .toList();
        Specimen best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Specimen candidate : fitting.isEmpty() ? candidates : fitting) {
            double distance = Math.abs(Math.log(candidate.income().doubleValue()) - target);
            if (distance < bestDistance) {
                best = candidate;
                bestDistance = distance;
            }
        }
        return best;
    }

    private static boolean fits(Outcome outcome, double income, double total) {
        return switch (outcome) {
            case GORZEJ -> income < total;
            case PODOBNIE -> true;
            case LEPIEJ, JACKPOT -> income > total;
        };
    }
}
