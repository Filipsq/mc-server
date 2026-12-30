package pl.mchosting.server.lowisko;

/** The words of a {@link Tussle}: how something went, right below the keys, and what to do now, at the bottom of the screen. */
final class TussleWords {

    static final TussleBar.Line PERFECT = TussleBar.Line.big(gold("IDEALNIE!"));
    static final TussleBar.Line GOOD = TussleBar.Line.big(new TussleBar.Word("Dobrze!", TussleBar.GREEN));
    static final TussleBar.Line LATE = TussleBar.Line.big(new TussleBar.Word("Za późno!", TussleBar.RED));
    static final TussleBar.Line WRONG = TussleBar.Line.big(new TussleBar.Word("Zły klawisz!", TussleBar.RED));
    static final TussleBar.Line WRONG_WAY = TussleBar.Line.big(new TussleBar.Word("Nie w tę stronę!", TussleBar.RED));

    /** The same while the fight still waits for the right way: nothing is lost. */
    static final TussleBar.Line OTHER_WAY = TussleBar.Line.big(yellow("Teraz w drugą stronę!"));

    /** Keys do not help now. */
    static final TussleBar.Line MOUSE = TussleBar.Line.big(white("Rusz "), yellow("MYSZKĄ!"));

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
            TussleBar.Line.small(white("Wciśnij "), yellow("SPACJĘ"), white(", pole popłynie w górę"));

    static final TussleBar.Line HOLD = TussleBar.Line.small(white("Ryba jest wyżej niż pole"));
    static final TussleBar.Line RELEASE = TussleBar.Line.small(white("Ryba jest niżej niż pole"));
    static final TussleBar.Line INSIDE = TussleBar.Line.small(white("Dobrze! Ryba jest "), green("w zielonym"));

    static final TussleBar.Line LAND = TussleBar.Line.small(gold("Zmęczona! "), white("Wciśnij "), yellow("SPACJĘ"));

    /** Nothing is in the water yet. */
    static final TussleBar.Line CAST = TussleBar.Line.big(yellow("Zarzuć wędkę!"));

    /** A fish bites, and what somebody has to do then who still learns it. */
    static final TussleBar.Line BITES = TussleBar.Line.big(white("Bierze! "), yellow("Kliknij prawym!"));

    static final TussleBar.Line CLICK = TussleBar.Line.big(yellow("Kliknij prawym!"));

    /** Somebody has clicked at once. */
    static final TussleBar.Line QUICK = TussleBar.Line.big(green("Szybkie zacięcie!"));

    static final TussleBar.Line HUGE = TussleBar.Line.big(gold("WIELKA RYBA!"));

    /** What the hard pull is for, see {@link Skill#SZARPNIECIE}. */
    static final TussleBar.Line YANK = TussleBar.Line.big(white("W polu: "), new TussleBar.Word("szarpnięcie!", PULL));

    /** What the second fight teaches. */
    static final TussleBar.Line BLINKS = TussleBar.Line.big(white("Ryba "), yellow("mruga"), white(", zanim skoczy"));

    private static final TussleBar.Line FIRST = TussleBar.Line.big(yellow("Wciśnij SPACJĘ!"));
    private static final TussleBar.Line DOWN = TussleBar.Line.big(yellow("Trzymaj SPACJĘ!"));
    private static final TussleBar.Line KEEP = TussleBar.Line.big(green("Dobrze, trzymaj!"));
    private static final TussleBar.Line UP = TussleBar.Line.big(yellow("Puść SPACJĘ!"));
    private static final TussleBar.Line WAIT = TussleBar.Line.big(green("Dobrze, poczekaj!"));

    private TussleWords() {}

    /** A fish bites that the eye of the angler knows through the water. */
    static TussleBar.Line bites(String what, int colour) {
        return TussleBar.Line.big(new TussleBar.Word(what, colour));
    }

    /** What the space bar has to do, right below the picture that shows it. */
    static TussleBar.Line thumb(Gestures.Kind kind) {
        return switch (kind) {
            case TAP -> FIRST;
            case HOLD -> DOWN;
            case HELD -> KEEP;
            case RELEASE -> UP;
            case RELEASED -> WAIT;
            default -> throw new IllegalArgumentException(kind + " is nothing for the thumb");
        };
    }

    static TussleBar.Line chest(long shells) {
        return TussleBar.Line.big(gold("Skrzynia! "), white("+" + Texts.shells(shells)));
    }

    /** What somebody who learns to hold a fish reads while they do it. */
    static TussleBar.Line holds(Gestures.Kind thumb, Reel reel) {
        boolean lifts = thumb == Gestures.Kind.HOLD || thumb == Gestures.Kind.HELD;
        return reel.inside() ? INSIDE : lifts ? HOLD : RELEASE;
    }

    /** The other key of a jerk pulls up a chest. */
    static TussleBar.Line chest(Order other) {
        return TussleBar.Line.small(gold("Skrzynia! "), white("Albo wciśnij "), yellow(other.label));
    }

    /**
     * What the fish does and what helps, for somebody to whom this order is new.
     *
     * @param alone no other key comes after it
     */
    static TussleBar.Line jerk(Order order, boolean alone) {
        String what = switch (order.way()) {
            case LEFT, RIGHT -> "Szarpie! ";
            case UP -> "Nurkuje! ";
            case DOWN -> "Chce wyskoczyć! ";
            default -> throw new IllegalArgumentException(order + " answers no jerk");
        };
        if (order.swings()) {
            return TussleBar.Line.small(white(what + "Rusz szybko "), yellow("MYSZKĄ"));
        }
        return alone
                ? TussleBar.Line.small(white(what + "Wciśnij "), yellow(order.label))
                : TussleBar.Line.small(white(what + "Wciskaj "), yellow("po kolei"));
    }

    /** Where the mouse has to go, right below the picture that shows it. */
    static TussleBar.Line way(Order swing) {
        return TussleBar.Line.big(yellow(
                switch (swing.way()) {
                    case LEFT -> "W lewo!";
                    case RIGHT -> "W prawo!";
                    case UP -> "W górę!";
                    default -> "W dół!";
                }));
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
