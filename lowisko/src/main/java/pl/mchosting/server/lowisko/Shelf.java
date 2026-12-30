package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;

/** What all shops paint the same way: the cards of things to choose from, bars that compare two of them, and prices. */
final class Shelf {

    /** What the card of a thing says at first sight. */
    enum Mark {
        /** In the hand, on the hook. */
        USED("karta_legendarna", "w_rece"),
        OWNED("karta_niezwykla", "mam"),
        /** The one to fish for. */
        NEXT("karta_rzadka", ""),
        OFFERED("nizej_karta", ""),
        LOCKED("nizej_karta", "zamek");

        private final String card;
        private final String sign;

        Mark(String card, String sign) {
            this.card = card;
            this.sign = sign;
        }
    }

    /**
     * A line of small letters.
     *
     * @param golden so many letters at its beginning are golden, however the rest looks
     */
    record Line(String words, int golden, int colour) {

        Line(String words, int colour) {
            this(words, 0, colour);
        }
    }

    /** The upper edges of the three rows below a window. */
    static final int[] ROWS = {138, 156, 174};

    private Shelf() {}

    /** A card in the upper row: bright for the chosen one, green for what the player has, golden for what they use. */
    static void card(WindowArt art, double x, boolean chosen, boolean used, boolean owned) {
        art.picture(chosen ? "wybrana" : used ? "karta_legendarna" : owned ? "karta_niezwykla" : "karta", 35, x);
        if (used || owned) {
            art.picture(used ? "w_rece" : "mam", 45, x + 9.5);
        }
    }

    /** A card in the rows below; the first one of the 27 places is 0. */
    static void low(WindowArt art, int place, boolean chosen, Mark mark) {
        counted(art, place, chosen, mark);
        if (!mark.sign.isEmpty()) {
            art.picture(mark.sign, ROWS[place / 9] + 9, x(place) + 9.5);
        }
    }

    /** The same card for a thing with a number on it: that stands where the sign would be. */
    static void counted(WindowArt art, int place, boolean chosen, Mark mark) {
        art.picture(chosen ? "nizej_wybrana" : mark.card, ROWS[place / 9], x(place));
    }

    private static double x(int place) {
        return 7.25 + place % 9 * 18;
    }

    /** A bar with what a thing can do, in percent; green is what it does better than the one in use, red what is missing. */
    static void trait(WindowArt art, int top, String label, int value, int now, int most) {
        trait(art, top, label, value + "%", value, now, most);
    }

    /** The same for the strength it gives, see {@link Might}. */
    static void might(WindowArt art, int top, int value, int now, int most) {
        trait(art, top, "Siła", String.valueOf(value), value, now, most);
    }

    private static void trait(WindowArt art, int top, String label, String shown, int value, int now, int most) {
        art.text(WindowArt.Size.S, top, 68, label, WindowArt.SOFT);
        art.picture("tor", top, 107);
        int both = Math.min(value, now) * 40 / most;
        int more = Math.max(value, now) * 40 / most;
        art.bar("pasek", top + 1, 108, both, 0x4FC4F5);
        art.bar("pasek", top + 1, 108 + both, more - both, value > now ? 0x5FE06B : 0x8A3A34);
        art.right(WindowArt.Size.S, top, 165, shown, than(value, now));
    }

    /** Green for more than now, red for less. */
    static int than(double value, double now) {
        return value > now ? WindowArt.GREEN : value < now ? WindowArt.RED : WindowArt.WHITE;
    }

    /** Words in as many lines as they need; what they are about stands golden in front of them. */
    static List<Line> lines(String golden, String words, int colour, double wide) {
        List<Line> lines = new ArrayList<>();
        for (String line : WindowArt.lines(WindowArt.Size.S, golden.isEmpty() ? words : golden + " " + words, wide)) {
            lines.add(new Line(line, lines.isEmpty() ? Math.min(golden.length(), line.length()) : 0, colour));
        }
        return lines;
    }

    /** Writes lines below each other. All of them should fit; the tests say if they do not. */
    static void write(WindowArt art, int[] tops, double x, List<Line> lines) {
        assert lines.size() <= tops.length : "no room for: " + lines.getLast().words;
        for (int i = 0; i < Math.min(tops.length, lines.size()); i++) {
            Line line = lines.get(i);
            String golden = line.words.substring(0, line.golden);
            String rest = line.words.substring(line.golden);
            if (!golden.isEmpty()) {
                art.text(WindowArt.Size.S, tops[i], x, golden, WindowArt.GOLD);
            }
            if (!rest.isBlank()) {
                art.text(WindowArt.Size.S, tops[i], x + WindowArt.width(WindowArt.Size.S, golden), rest, line.colour);
            }
        }
    }

    /** "Kup", a shell and the price; red if it is too much. */
    static void price(WindowArt art, double middle, String word, long price, boolean rich) {
        String number = Market.number(price);
        double width = WindowArt.width(WindowArt.Size.M, word) + 16 + WindowArt.width(WindowArt.Size.M, number);
        double x = middle - width / 2;
        art.text(WindowArt.Size.M, 113, x, word, WindowArt.WHITE);
        x += WindowArt.width(WindowArt.Size.M, word) + 3;
        art.picture("muszelka", 110, x);
        art.text(WindowArt.Size.M, 113, x + 13, number, rich ? 0xFFF3B0 : WindowArt.RED);
    }
}
