package pl.mchosting.server.lowy;

import java.util.Objects;
import java.util.StringJoiner;

/** One caught animal: its species and what was rolled for it. */
record Specimen(Species species, Size size, Finish finish) {

    /** Pen coins for selling: this many seconds of its income. */
    static final long SELL_SECONDS = 30;

    Specimen {
        Objects.requireNonNull(species, "species");
        Objects.requireNonNull(size, "size");
        Objects.requireNonNull(finish, "finish");
    }

    /** Coins per second in the pen. */
    long income() {
        return Money.times(Money.times(species.income(), size.multiplier()), finish.multiplier());
    }

    long sellValue() {
        return Money.times(income(), SELL_SECONDS);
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

    /** Worth telling everyone in the game about. */
    boolean isRare() {
        return size.compareTo(Size.WIELKI) >= 0 || finish.compareTo(Finish.SZMARAGDOWY) >= 0;
    }
}
