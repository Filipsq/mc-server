package pl.mchosting.server.lowy;

import java.math.BigInteger;
import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * The forge of shine, a machine in the wall of the tunnel: it lifts the coat of one animal by one
 * step (a gold cow becomes a ruby cow). For mcoins it always works; for hunter coins it works every
 * second time, so everything it gives can also be had by playing.
 */
final class Forge {

    /** Chance in percent that an upgrade paid with hunter coins works. */
    static final int COIN_CHANCE_PERCENT = 50;
    /** A try with hunter coins costs this many seconds of the upgraded animal's income. */
    static final long COIN_SECONDS = 300;

    /**
     * Mcoin prices by the coat the animal gets.
     *
     * @param toGold up to the gold coat
     * @param toEmerald the ruby and emerald coats
     * @param above every coat over emerald
     */
    record Prices(long toGold, long toEmerald, long above) {

        static final Prices DEFAULT = new Prices(25, 75, 200);

        long of(Finish target) {
            if (target.compareTo(Finish.ZLOTY) <= 0) {
                return toGold;
            }
            return target.compareTo(Finish.SZMARAGDOWY) <= 0 ? toEmerald : above;
        }
    }

    private Forge() {}

    /** The same animal one coat better, empty when its coat is the best already. */
    static Optional<Specimen> upgraded(Specimen specimen) {
        Finish[] finishes = Finish.values();
        int next = specimen.finish().ordinal() + 1;
        return next < finishes.length
                ? Optional.of(new Specimen(specimen.species(), specimen.size(), finishes[next]))
                : Optional.empty();
    }

    /** Hunter coins for one try at getting {@code upgraded}. */
    static BigInteger coinPrice(Specimen upgraded) {
        return upgraded.income().multiply(BigInteger.valueOf(COIN_SECONDS));
    }

    static boolean coinTryWorks(RandomGenerator random) {
        return random.nextInt(100) < COIN_CHANCE_PERCENT;
    }
}
