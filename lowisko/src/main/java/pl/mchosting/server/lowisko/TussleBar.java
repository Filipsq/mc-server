package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * What a {@link Tussle} shows on the screen, as pictures of the font {@code mchosting:lowisko_hol} (resourcepack/lowisko_hol.py, the
 * numbers must match): the round sign of an order and the bar with the strength of the fish, the hooks and what it is worth.
 * The pictures lie on top of each other: after each one the pen moves back, and in the end it has always gone the same way.
 */
final class TussleBar {

    /** Pixels of the font: the box around the sign with its rings, the sign and the bar. */
    static final int BOX = 28;

    static final int SIGN = 16;
    static final int BAR = 190;

    static final int SEGMENTS = 40;
    static final int RINGS = 16;

    private static final int INSET = (BOX - SIGN) / 2;
    /** The bar is put together from pieces this wide. */
    private static final int PIECE = 64;

    private static final int TROUGH = 120;
    private static final int TROUGH_LEFT = 24;
    private static final int HOOK = 9;
    private static final int BADGE = 38;
    private static final int BADGE_LEFT = 147;

    /** How far beside the sign the chest is. */
    private static final int BESIDE = 21;

    static final int WHITE = 0xFFFFFF;
    static final int YELLOW = 0xFFE94D;
    static final int GOLD = 0xFFC93C;
    static final int GREEN = 0x6BEB6B;
    static final int RED = 0xFF5C5C;
    private static final int PALE = 0x9FB6E8;
    private static final int DIM_GOLD = 0x8F6D1E;
    private static final int DIM = 0x33436E;
    private static final int ICE = 0x7DE8FF;
    private static final int ORANGE = 0xFFB03A;

    private static final char PLATE = '\uE100';
    private static final char GOLDEN_PLATE = '\uE101';
    private static final char CHEST = '\uE109';
    private static final char GOLDEN_KEY = '\uE10A';
    private static final char SEGMENT = '\uE120';
    private static final char RING = '\uE150';
    private static final char FRAME = '\uE004';
    private static final char HOOK_THERE = '\uE002';
    private static final char HOOK_GONE = '\uE003';
    private static final char WORTH = '\uE008';
    private static final char SLICE = '\uE010';
    private static final char RIGHT_STEP = '\uE030';
    private static final char LEFT_STEP = '\uE040';

    /** Some words in one colour. */
    record Word(String text, int colour) {}

    /** What stands below the sign, in small letters or in big ones. */
    record Line(boolean big, List<Word> words) {

        static final Line EMPTY = new Line(false, List.of());

        static Line small(Word... words) {
            return new Line(false, List.of(words));
        }

        static Line big(Word... words) {
            return new Line(true, List.of(words));
        }

        /** The font of the words, in the font folder lowisko_slowa. */
        String font() {
            return size().name().toLowerCase(Locale.ROOT);
        }

        private WindowArt.Size size() {
            return big ? WindowArt.Size.L : WindowArt.Size.M;
        }

        List<ReelBar.Piece> pieces() {
            return words.stream()
                    .map(word -> new ReelBar.Piece(WindowArt.line(size(), word.text), word.colour))
                    .toList();
        }

        /** How wide it is, in pixels of the font; the screen shows them twice as big. */
        double width() {
            return words.stream()
                    .mapToDouble(word -> WindowArt.width(size(), word.text))
                    .sum();
        }

        /** The words alone, for somebody without our letters. */
        String plain() {
            return words.stream().map(Word::text).collect(Collectors.joining());
        }
    }

    private TussleBar() {}

    private static char icon(Order order) {
        return switch (order) {
            case LEFT -> '\uE102';
            case RIGHT -> '\uE103';
            case UP -> '\uE104';
            case DOWN -> '\uE105';
            case HOLD -> '\uE106';
            case STRIKE -> '\uE107';
            case REEL -> '\uE108';
        };
    }

    /** The sign of the order that waits or was just answered; empty in between. */
    static List<ReelBar.Piece> sign(Tussle fight) {
        List<ReelBar.Piece> pieces = new ArrayList<>();
        boolean asks = fight.phase() == Tussle.Phase.ASKS;
        if (!asks && fight.phase() != Tussle.Phase.ANSWERS) {
            return pieces;
        }
        pieces.add(new ReelBar.Piece(move(INSET), WHITE));
        add(pieces, fight.last() ? GOLDEN_PLATE : PLATE, WHITE);
        add(pieces, fight.last() ? GOLDEN_KEY : icon(fight.order()), WHITE);
        if (asks) {
            ring(pieces, fight);
        } else {
            int colour = switch (fight.grade()) {
                case PERFECT -> GOLD;
                case GOOD -> GREEN;
                case MISSED -> RED;
            };
            arc(pieces, 0, SEGMENTS, colour);
        }
        pieces.add(new ReelBar.Piece(move(-INSET), WHITE));
        if (asks && fight.order() == Order.STRIKE) {
            int step = (int) Math.round((1 - fight.ring()) * (RINGS - 1));
            pieces.add(new ReelBar.Piece((char) (RING + step) + move(-BOX - 1), step >= RINGS - 3 ? GOLD : WHITE));
        }
        if (fight.chest()) {
            int beside = INSET - fight.order().x * BESIDE;
            pieces.add(new ReelBar.Piece(move(beside), WHITE));
            add(pieces, GOLDEN_PLATE, WHITE);
            add(pieces, CHEST, WHITE);
            pieces.add(new ReelBar.Piece(move(-beside), WHITE));
        }
        pieces.add(new ReelBar.Piece(move(BOX), WHITE));
        return pieces;
    }

    /** One picture of the size of the sign, with the pen back at its beginning. */
    private static void add(List<ReelBar.Piece> pieces, char glyph, int colour) {
        pieces.add(new ReelBar.Piece(glyph + move(-SIGN - 1), colour));
    }

    private static void ring(List<ReelBar.Piece> pieces, Tussle fight) {
        switch (fight.order()) {
            case LEFT, RIGHT, UP, DOWN -> {
                // Golden as long as it would still be perfect.
                int left = (int) Math.ceil(fight.left() * SEGMENTS);
                arc(pieces, left, SEGMENTS, DIM);
                arc(pieces, 0, left, fight.quick() ? GOLD : fight.left() < 0.35 ? RED : WHITE);
            }
            case HOLD -> {
                int now = (int) Math.round(fight.gauge() * SEGMENTS);
                int gold = (int) Math.round(Tussle.GOLD * SEGMENTS);
                int end = (int) Math.round(fight.golden() * SEGMENTS);
                int colour = now > end ? RED : now >= gold ? GOLD : fight.gauge() >= Tussle.STRONG ? GREEN : PALE;
                arc(pieces, 0, now, colour);
                arc(pieces, now, gold, DIM);
                arc(pieces, Math.max(now, gold), end, DIM_GOLD);
                arc(pieces, Math.max(now, end), SEGMENTS, DIM);
            }
            case STRIKE -> {
                int done = SEGMENTS * fight.beat() / fight.beats();
                arc(pieces, 0, done, GREEN);
                arc(pieces, done, SEGMENTS, DIM);
            }
            case REEL -> {
                int done = SEGMENTS * Math.min(fight.turns(), Tussle.TURNS) / Tussle.TURNS;
                arc(pieces, 0, done, fight.left() < 0.35 ? ORANGE : GREEN);
                arc(pieces, done, SEGMENTS, DIM);
            }
        }
    }

    /** Pieces of the ring from one to another, clockwise from the top. */
    private static void arc(List<ReelBar.Piece> pieces, int from, int to, int colour) {
        if (from >= to) {
            return;
        }
        StringBuilder out = new StringBuilder();
        for (int i = from; i < to; i++) {
            out.append((char) (SEGMENT + i)).append(move(-SIGN - 1));
        }
        pieces.add(new ReelBar.Piece(out.toString(), colour));
    }

    /**
     * The sign of an order in a story that is no real fight, see {@link StormDream}.
     *
     * @param full how much of its ring has the colour, 0 to 1
     */
    static List<ReelBar.Piece> sign(Order order, boolean last, double full, int colour) {
        List<ReelBar.Piece> pieces = new ArrayList<>();
        pieces.add(new ReelBar.Piece(move(INSET), WHITE));
        add(pieces, last ? GOLDEN_PLATE : PLATE, WHITE);
        add(pieces, last ? GOLDEN_KEY : icon(order), WHITE);
        int left = (int) Math.ceil(full * SEGMENTS);
        arc(pieces, left, SEGMENTS, DIM);
        arc(pieces, 0, left, colour);
        pieces.add(new ReelBar.Piece(move(BOX - INSET), WHITE));
        return pieces;
    }

    /** The bar below in such a story: only how strong the fish still is. */
    static List<ReelBar.Piece> bar(double strength) {
        List<ReelBar.Piece> pieces = new ArrayList<>();
        StringBuilder frame = new StringBuilder();
        for (int i = 0; i * PIECE < BAR; i++) {
            frame.append((char) (FRAME + i)).append(LEFT_STEP);
        }
        pieces.add(new ReelBar.Piece(frame + move(TROUGH_LEFT - BAR), WHITE));
        int width = (int) Math.round(strength * TROUGH);
        int colour = strength > 0.66 ? RED : strength > 0.33 ? ORANGE : GREEN;
        pieces.add(new ReelBar.Piece(slices(width) + move(-width), colour));
        pieces.add(new ReelBar.Piece(
                move(BADGE_LEFT - TROUGH_LEFT) + (char) (WORTH + 6) + move(BAR - BADGE_LEFT - BADGE - 1), WHITE));
        return pieces;
    }

    /** The bar below. */
    static List<ReelBar.Piece> bar(Tussle fight) {
        List<ReelBar.Piece> pieces = new ArrayList<>();
        StringBuilder frame = new StringBuilder();
        for (int i = 0; i * PIECE < BAR; i++) {
            frame.append((char) (FRAME + i)).append(LEFT_STEP);
        }
        pieces.add(new ReelBar.Piece(frame + move(TROUGH_LEFT - BAR), WHITE));
        int width = (int) Math.round(fight.strength() * TROUGH);
        int colour = fight.frozen() ? ICE : fight.strength() > 0.66 ? RED : fight.strength() > 0.33 ? ORANGE : GREEN;
        pieces.add(new ReelBar.Piece(slices(width) + move(-width), colour));
        StringBuilder hooks = new StringBuilder();
        for (int i = 0; i < fight.most(); i++) {
            hooks.append(i < fight.lives() ? HOOK_THERE : HOOK_GONE);
        }
        pieces.add(new ReelBar.Piece(hooks + move(-(HOOK + 1) * fight.most()), WHITE));
        pieces.add(new ReelBar.Piece(
                move(BADGE_LEFT - TROUGH_LEFT) + (char) (WORTH + fight.rung()) + move(BAR - BADGE_LEFT - BADGE - 1),
                WHITE));
        return pieces;
    }

    /** A strip of any width, put together from slices without gaps. */
    private static String slices(int width) {
        StringBuilder out = new StringBuilder();
        for (int bit = 6; bit >= 0; bit--) {
            if ((width >> bit & 1) == 1) {
                out.append((char) (SLICE + bit)).append(LEFT_STEP);
            }
        }
        return out.toString();
    }

    /** Moves the pen, to the left when negative. */
    private static String move(int pixels) {
        StringBuilder out = new StringBuilder();
        char first = pixels < 0 ? LEFT_STEP : RIGHT_STEP;
        for (int bit = 8; bit >= 0; bit--) {
            if ((Math.abs(pixels) >> bit & 1) == 1) {
                out.append((char) (first + bit));
            }
        }
        return out.toString();
    }

    /** What the pen moves after a character, in pixels. */
    static int advance(char glyph) {
        if (glyph >= RING) return BOX + 1;
        if (glyph >= PLATE) return SIGN + 1;
        if (glyph >= LEFT_STEP) return -(1 << (glyph - LEFT_STEP));
        if (glyph >= RIGHT_STEP) return 1 << (glyph - RIGHT_STEP);
        if (glyph >= SLICE) return (1 << (glyph - SLICE)) + 1;
        if (glyph >= WORTH) return BADGE + 1;
        if (glyph >= FRAME) return Math.min(PIECE, BAR - (glyph - FRAME) * PIECE) + 1;
        return HOOK + 1;
    }
}
