package pl.mchosting.server.lowisko;

/** What stands below the sign in a {@link Tussle}. */
final class TussleWords {

    static final TussleBar.Line PERFECT = TussleBar.Line.big(gold("IDEALNIE!"));
    static final TussleBar.Line GOOD = TussleBar.Line.big(new TussleBar.Word("Dobrze!", TussleBar.GREEN));
    static final TussleBar.Line MISSED = TussleBar.Line.big(new TussleBar.Word("Pudło!", TussleBar.RED));
    static final TussleBar.Line GONE = TussleBar.Line.big(new TussleBar.Word("Zerwała się!", TussleBar.RED));

    /** The hard pull. */
    static final int PULL = 0xFF8A76;

    static final TussleBar.Line PULLED = TussleBar.Line.big(new TussleBar.Word("Szarpnięcie!", PULL));

    /** For somebody who tries to follow an arrow with the keys. */
    static final TussleBar.Line KEYS = TussleBar.Line.big(white("Nie klawisze! "), yellow("MYSZKA!"));

    private TussleWords() {}

    /** An order that waits until the angler has found out what it means. */
    static TussleBar.Line learn(Order order) {
        return switch (order) {
            case LEFT, RIGHT, UP, DOWN -> TussleBar.Line.big(white("Rusz "), yellow("MYSZKĄ "), white(way(order)));
            case HOLD -> TussleBar.Line.small(white("Trzymaj "), yellow("SPACJĘ"), white(", puść na "), gold("złotym"));
            case STRIKE -> TussleBar.Line.small(white("Kółko się zamknie? Kliknij "), yellow("LEWYM"));
            case REEL -> TussleBar.Line.small(white("Zmęczona! Szybko klikaj "), yellow("PRAWYM"));
        };
    }

    static TussleBar.Line chest(long shells) {
        return TussleBar.Line.big(gold("Skrzynia! "), white("+" + Texts.shells(shells)));
    }

    /**
     * What an order means, in a few words; in fewer for somebody who knows it.
     *
     * @param chest a chest hangs on the other side
     * @param last this one pulls the fish out
     */
    static TussleBar.Line order(Order order, boolean chest, boolean last, boolean fresh) {
        if (chest) {
            return TussleBar.Line.small(gold("Skrzynia! "), white("Myszą "), yellow(way(order.opposite())));
        }
        if (last) {
            return TussleBar.Line.small(gold("Ostatni raz! "), white("Trzymaj "), yellow("SPACJĘ"));
        }
        if (!fresh) {
            return TussleBar.Line.small(white(order.label));
        }
        return switch (order) {
            case LEFT, RIGHT -> TussleBar.Line.small(white("Ucieka! Myszą "), yellow(way(order)));
            case UP -> TussleBar.Line.small(white("Nurkuje! Myszą "), yellow(way(order)));
            case DOWN -> TussleBar.Line.small(white("Chce wyskoczyć! Myszą "), yellow(way(order)));
            case HOLD -> TussleBar.Line.small(white("Trzymaj "), yellow("SPACJĘ"), white(", puść na "), gold("złotym"));
            case STRIKE -> TussleBar.Line.small(yellow("Lewym"), white(", gdy kółko się zamknie"));
            case REEL -> TussleBar.Line.small(white("Zmęczona! Klikaj "), yellow("prawym"));
        };
    }

    private static String way(Order order) {
        return order.label.toLowerCase(Texts.POLISH);
    }

    private static TussleBar.Word white(String text) {
        return new TussleBar.Word(text, TussleBar.WHITE);
    }

    private static TussleBar.Word yellow(String text) {
        return new TussleBar.Word(text, TussleBar.YELLOW);
    }

    private static TussleBar.Word gold(String text) {
        return new TussleBar.Word(text, TussleBar.GOLD);
    }
}
