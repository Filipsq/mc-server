package pl.mchosting.server.lowy;

import java.math.BigInteger;
import java.util.Objects;
import java.util.StringJoiner;

/** One caught animal: its species and what was rolled for it. */
record Specimen(Species species, Size size, Finish finish) {

    /** Coins for selling: this many seconds of its income. */
    static final long SELL_SECONDS = 30;

    Specimen {
        Objects.requireNonNull(species, "species");
        Objects.requireNonNull(size, "size");
        Objects.requireNonNull(finish, "finish");
    }

    /** Coins per second in the pen. */
    BigInteger income() {
        return species.exactIncome()
                .multiply(BigInteger.valueOf(size.multiplier()))
                .multiply(BigInteger.valueOf(finish.multiplier()));
    }

    BigInteger sellValue() {
        return income().multiply(BigInteger.valueOf(SELL_SECONDS));
    }

    /** "1 in N" of rolling this size and coat together, with luck 1. */
    long odds() {
        return Money.times(size.odds(), finish.odds());
    }

    Rarity rarity() {
        return Rarity.of(odds());
    }

    /** "Wielka Złota Krowa", "Lis". */
    String displayName() {
        StringJoiner name = new StringJoiner(" ");
        boolean feminine = species.feminine();
        if (size != Size.ZWYKLY) {
            name.add(size.adjective(feminine));
        }
        if (finish != Finish.ZWYKLY) {
            name.add(finish.adjective(feminine));
        }
        name.add(species.displayName());
        return name.toString();
    }
}
