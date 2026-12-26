package pl.mchosting.server.lowisko;

import java.util.Optional;

/** The shells (muszelki) of a player. Never below zero and never above {@link #MOST}. */
record Purse(long shells) {

    static final long MOST = 1_000_000_000_000L;

    static final Purse EMPTY = new Purse(0);

    Purse {
        shells = Math.clamp(shells, 0, MOST);
    }

    /** With more shells; a negative amount adds nothing. */
    Purse plus(long amount) {
        return new Purse(shells + Math.clamp(amount, 0, MOST));
    }

    /** Without the price, or empty if the price is not a real price or the player cannot pay it. */
    Optional<Purse> minus(long price) {
        return price < 0 || price > shells ? Optional.empty() : Optional.of(new Purse(shells - price));
    }
}
