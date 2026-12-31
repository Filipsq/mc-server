package pl.mchosting.server.lowisko;

/** The words of a {@link Tussle}: how something went, right below the keys, and what to do now, at the bottom of the screen. */
final class TussleWords {

    static final TussleBar.Line PERFECT = TussleBar.Line.big(gold("IDEALNIE!"));
    static final TussleBar.Line GOOD = TussleBar.Line.big(new TussleBar.Word("Dobrze!", TussleBar.GREEN));
    static final TussleBar.Line LATE = TussleBar.Line.big(new TussleBar.Word("Za późno!", TussleBar.RED));
    static final TussleBar.Line WRONG = TussleBar.Line.big(new TussleBar.Word("Zły klawisz!", TussleBar.RED));
    static final TussleBar.Line GONE = TussleBar.Line.big(new TussleBar.Word("Zerwała się!", TussleBar.RED));

    /** The angler has less strength than the fish needs, see {@link Might}: at the beginning of the fight, and when it is lost. */
    static final TussleBar.Line STRONGER =
            TussleBar.Line.big(new TussleBar.Word("Silniejsza od Ciebie!", TussleBar.RED));

    static final TussleBar.Line TOO_STRONG = TussleBar.Line.big(new TussleBar.Word("Była za silna!", TussleBar.RED));

    /** The hard pull. */
    static final int PULL = 0xFF8A76;

    static final TussleBar.Line PULLED = TussleBar.Line.big(new TussleBar.Word("Szarpnięcie!", PULL));

    /** {@link Power#OBSYDIAN}: the line would have torn. */
    static final TussleBar.Line SAVED = TussleBar.Line.big(new TussleBar.Word("Żyłka trzyma!", 0xB48CFF));

    /** The space bar of somebody who learns to hold a fish: nothing happens before they press it, and then up, down and well done. */
    static final TussleBar.Line PRESS =
            TussleBar.Line.small(white("Trzymaj "), yellow("SPACJĘ"), white(", pole popłynie w górę"));

    static final TussleBar.Line HOLD = TussleBar.Line.small(white("Ryba wyżej! Trzymaj "), yellow("SPACJĘ"));
    static final TussleBar.Line RELEASE = TussleBar.Line.small(white("Ryba niżej! Puść "), yellow("SPACJĘ"));
    static final TussleBar.Line INSIDE = TussleBar.Line.small(white("Dobrze! Trzymaj ją "), green("w zielonym"));

    static final TussleBar.Line LAND = TussleBar.Line.small(gold("Zmęczona! "), white("Wciśnij "), yellow("SPACJĘ"));

    private TussleWords() {}

    static TussleBar.Line chest(long shells) {
        return TussleBar.Line.big(gold("Skrzynia! "), white("+" + Texts.shells(shells)));
    }

    /** The other key of a jerk pulls up a chest. */
    static TussleBar.Line chest(Order other) {
        return TussleBar.Line.small(gold("Skrzynia! "), white("Wciśnij "), yellow(other.label));
    }

    /**
     * What the fish does and what helps, for somebody to whom this key is new.
     *
     * @param alone no other key comes after it
     */
    static TussleBar.Line jerk(Order order, boolean alone) {
        String what = switch (order) {
            case LEFT, RIGHT -> "Szarpie! ";
            case UP -> "Nurkuje! ";
            case DOWN -> "Chce wyskoczyć! ";
            default -> throw new IllegalArgumentException(order + " is no key of a jerk");
        };
        return alone
                ? TussleBar.Line.small(white(what + "Wciśnij "), yellow(order.label))
                : TussleBar.Line.small(white(what + "Wciskaj "), yellow("po kolei"));
    }

    private static TussleBar.Word white(String text) {
        return new TussleBar.Word(text, TussleBar.WHITE);
    }

    private static TussleBar.Word yellow(String text) {
        return new TussleBar.Word(text, TussleBar.YELLOW);
    }

    private static TussleBar.Word green(String text) {
        return new TussleBar.Word(text, TussleBar.GREEN);
    }

    private static TussleBar.Word gold(String text) {
        return new TussleBar.Word(text, TussleBar.GOLD);
    }
}
