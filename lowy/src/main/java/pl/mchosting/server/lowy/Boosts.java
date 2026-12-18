package pl.mchosting.server.lowy;

import java.math.BigInteger;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

/**
 * Timed multipliers won from crates: more coins from the pen or more range from training. Time
 * only runs while the player is in the game. Only the strongest boost of a kind works; weaker ones
 * wait and start when it ends, so nothing won is ever lost. Winning the same multiplier again adds
 * its time. Not thread-safe: main server thread only.
 */
final class Boosts {

    enum Kind {
        /** Coins earned by the pen every second. */
        PIENIADZE("pieniędzy"),
        /** Range earned by training. */
        ZASIEG("zasięgu"),
        /** Luck of every catch. */
        SZCZESCIE("szczęścia");

        private final String genitive;

        Kind(String genitive) {
            this.genitive = genitive;
        }

        /** "pieniędzy", for "Mnożnik pieniędzy ×2". */
        String genitive() {
            return genitive;
        }
    }

    /** No boost: ×1. */
    static final int NONE = 100;

    /** Per kind: multiplier in hundredths (×1.5 = 150) to seconds left. */
    private final Map<Kind, NavigableMap<Integer, Long>> boosts = new EnumMap<>(Kind.class);

    /** Adds a boost of {@code hundredths} (over 100) for {@code seconds}. */
    void add(Kind kind, int hundredths, long seconds) {
        if (hundredths <= NONE || seconds <= 0) {
            return;
        }
        boosts.computeIfAbsent(kind, ignored -> new TreeMap<>()).merge(hundredths, seconds, Money::add);
    }

    /** The working multiplier in hundredths, {@link #NONE} if there is none. */
    int multiplier(Kind kind) {
        NavigableMap<Integer, Long> active = boosts.get(kind);
        return active == null || active.isEmpty() ? NONE : active.lastKey();
    }

    /** Seconds left of the working boost, 0 if there is none. */
    long secondsLeft(Kind kind) {
        NavigableMap<Integer, Long> active = boosts.get(kind);
        return active == null || active.isEmpty() ? 0 : active.lastEntry().getValue();
    }

    /** Seconds of all boosts of this kind, working and waiting. */
    Map<Integer, Long> all(Kind kind) {
        NavigableMap<Integer, Long> active = boosts.get(kind);
        return active == null ? Map.of() : Map.copyOf(active);
    }

    /** One second of play: the working boost of each kind gets a second shorter. */
    void tickSecond() {
        for (NavigableMap<Integer, Long> active : boosts.values()) {
            if (active.isEmpty()) {
                continue;
            }
            Map.Entry<Integer, Long> strongest = active.lastEntry();
            if (strongest.getValue() <= 1) {
                active.remove(strongest.getKey());
            } else {
                active.put(strongest.getKey(), strongest.getValue() - 1);
            }
        }
    }

    /** {@code amount} with the working boost of {@code kind}, rounded down. */
    BigInteger apply(Kind kind, BigInteger amount) {
        return amount.multiply(BigInteger.valueOf(multiplier(kind))).divide(BigInteger.valueOf(100));
    }

    long apply(Kind kind, long amount) {
        int multiplier = multiplier(kind);
        if (multiplier == NONE || amount <= 0) {
            return amount;
        }
        long hundreds = Money.times(amount, multiplier);
        return hundreds == Long.MAX_VALUE ? Long.MAX_VALUE : hundreds / 100;
    }

    /** "×1,1", "×2". */
    static String format(int hundredths) {
        String whole = Integer.toString(hundredths / 100);
        int rest = hundredths % 100;
        if (rest == 0) {
            return "×" + whole;
        }
        String fraction = rest % 10 == 0 ? Integer.toString(rest / 10) : String.format(Locale.ROOT, "%02d", rest);
        return "×" + whole + "," + fraction;
    }

    /** "9:05" for 545 seconds. */
    static String clock(long seconds) {
        return seconds / 60 + ":" + String.format(Locale.ROOT, "%02d", seconds % 60);
    }
}
