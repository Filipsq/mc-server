package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * What a {@link Tussle} shows on the screen, as pictures of the font {@code mchosting:lowisko_hol} (resourcepack/lowisko_hol.py, the
 * numbers must match): beside the fight a tube of water with the fish, the green field and the way that is done, and above it what the
 * hand has to do, see {@link Gestures}: the keys of a jerk, the mouse or the space bar. The pictures lie on top of each other: after
 * each one the pen goes back to the middle of the screen, so nothing jumps.
 *
 * <p>All places here are pixels of the screen to the right of its middle. The words are drawn twice as big as others, so they are even.
 */
final class TussleBar {

    /** Pixels that the fish and the field swim along, from the top of the water to its ground. */
    static final int TRACK = 112;

    /** Where the tube begins if it stands on the right, and how wide it is. */
    private static final int TUBE_LEFT = 78;

    private static final int TUBE = 50;

    /** How far long words stay away from the tube, and where they end at the other side of a small screen. */
    private static final int WORDS_AWAY = 8;

    private static final int SCREEN = 204;

    /** What is in it, on it and around it, counted from its left edge. */
    private static final int WATER_AT = 6;

    private static final int FISH_AT = 8;
    private static final int DONE_AT = 38;
    private static final int BADGE_AT = 2;
    private static final int YANK_AT = 16;

    private static final int WATER = 28;
    private static final int DONE = 6;
    private static final int BADGE = 46;
    private static final int YANK = 18;

    /** The fish, with the empty paper above it that may leave the water. */
    private static final int FISH = 24;

    private static final int FISH_HIGH = 20;
    private static final int SPARE = 3;

    /** The field is put together from blocks at places that never change; its ends reach to them and are at least so high. */
    private static final int BLOCK = 8;

    private static final int LEAST = 3;

    /** A field that is any lower has no room for both of its ends. */
    private static final int LOWEST = 13;

    /** The keys and the room between two of them, and the bar with the time that is left. */
    private static final int KEY = 28;

    private static final int PITCH = 32;
    private static final int CLOCK = 68;
    private static final int CLOCK_AT = -34;
    private static final int TIME = 64;
    private static final int TIME_AT = -32;

    /** The other key of a jerk with a chest above it. */
    private static final int CHEST_AT = 36;

    /** Ticks after which the button on the mouse below the tube goes down or up. */
    private static final int CLICKS = 5;

    static final int WHITE = 0xFFFFFF;
    static final int YELLOW = 0xFFE94D;
    static final int GOLD = 0xFFC93C;
    static final int GREEN = 0x6BEB6B;
    static final int RED = 0xFF5C5C;

    /** A key whose turn comes later, or that has to be let go. */
    private static final int LATER = 0x8E8E9E;

    /** The field while the fish jerks and nothing else moves. */
    private static final int ASLEEP = 0x9AA6B8;

    private static final int NERVOUS = 0xFFF3A8;
    private static final int ICE = 0x7DE8FF;

    private static final char TUBE_GLYPH = '\uE000';
    private static final char GLASS = '\uE001';
    private static final char CHEST = '\uE002';
    private static final char CLOCK_GLYPH = '\uE003';
    /** With its right button up and down. */
    private static final char MOUSE = '\uE004';

    private static final char WORTH = '\uE008';
    /** Slices of 2, 4, 8 ... 64 pixels. */
    private static final char SLICE = '\uE010';
    /** A, D, W and S, each of them up and pressed, and then the light around one. */
    private static final char KEYS = '\uE020';

    private static final char KEY_LIGHT = '\uE028';
    private static final char RIGHT_STEP = '\uE030';
    private static final char LEFT_STEP = '\uE040';
    private static final char MIDDLE = '\uE060';
    private static final char UPPER = '\uE100';
    private static final char LOWER = '\uE180';
    /** The column of the way, from a full one to one of a single pixel. */
    private static final char WAY = '\uE200';
    /** The fish at every height: level, on its way up and on its way down. */
    private static final char SWIMS = '\uE280';

    private static final char RISES = '\uE300';
    private static final char SINKS = '\uE380';
    /** From here on all pictures belong to {@link Gestures}. */
    private static final char GESTURES = '\uE400';

    static final String FONT = "lowisko_hol";

    /** Pictures or words of one font. */
    record Layer(String font, List<ReelBar.Piece> pieces) {}

    /** Some words in one colour. */
    record Word(String text, int colour) {}

    /** A line of words: big ones right below the keys, or smaller ones at the bottom of the screen. */
    record Line(boolean big, List<Word> words) {

        static final Line EMPTY = new Line(false, List.of());

        static Line small(Word... words) {
            return new Line(false, List.of(words));
        }

        static Line big(Word... words) {
            return new Line(true, List.of(words));
        }

        String font() {
            return "lowisko_slowa/" + (big ? "gora" : "dol");
        }

        private WindowArt.Size size() {
            return big ? WindowArt.Size.L : WindowArt.Size.M;
        }

        /** The words around the middle of the screen, with the pen back there in the end. */
        Layer layer() {
            return layer(0);
        }

        /**
         * The same beside the tube: long words right below the keys move away from it.
         *
         * @param side 1 if the tube stands on the right, -1 for the left, and 0 without one
         */
        Layer layer(int side) {
            double wide = words.stream()
                    .mapToDouble(word -> WindowArt.rounded(WindowArt.width(size(), word.text)))
                    .sum();
            // The font counts pixels twice as big as those of the screen.
            double away = big ? Math.clamp(wide + WORDS_AWAY - TUBE_LEFT, 0, Math.max(0, SCREEN - wide)) / 2 : 0;
            double left = WindowArt.rounded(wide / 2 + side * away);
            List<ReelBar.Piece> pieces = new ArrayList<>();
            pieces.add(new ReelBar.Piece(WindowArt.step(-left), WHITE));
            for (Word word : words) {
                pieces.add(new ReelBar.Piece(WindowArt.line(size(), word.text), word.colour));
            }
            pieces.add(new ReelBar.Piece(WindowArt.step(left - wide), WHITE));
            return new Layer(font(), pieces);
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

    /** Collects pictures, and puts those of one colour that follow each other into one piece. */
    static final class Pen {

        private final List<ReelBar.Piece> pieces = new ArrayList<>();
        private final StringBuilder glyphs = new StringBuilder();
        private int colour = WHITE;

        /** One picture at its place, with the pen back in the middle. */
        void put(int left, char glyph, int colour) {
            if (colour != this.colour) {
                ends();
                this.colour = colour;
            }
            glyphs.append(move(left / 2)).append(glyph).append(move(-left / 2 - advance(glyph)));
        }

        private void ends() {
            if (!glyphs.isEmpty()) {
                pieces.add(new ReelBar.Piece(glyphs.toString(), colour));
                glyphs.setLength(0);
            }
        }

        List<ReelBar.Piece> all() {
            ends();
            return pieces;
        }
    }

    private TussleBar() {}

    /**
     * All pictures of this moment.
     *
     * @param side 1 if the tube stands on the right, and -1 for the left
     * @param colour of the fish
     * @param thumb what somebody who learns to hold the fish has to do with the space bar; nothing for whoever knows it
     * @param since for how many ticks they have had to do that
     * @param now any clock that counts ticks
     */
    static Layer pictures(Tussle fight, int side, int colour, Optional<Gestures.Kind> thumb, int since, int now) {
        Pen pen = new Pen();
        tube(pen, fight, side > 0 ? TUBE_LEFT : -TUBE_LEFT - TUBE, colour, now);
        switch (fight.phase()) {
            case OPENS -> {}
            case HOLDS -> thumb.ifPresent(kind -> Gestures.put(pen, kind, since));
            case JERKS -> jerks(pen, fight);
            case ANSWERS -> answered(pen, fight);
            case LANDS -> Gestures.put(pen, Gestures.Kind.TAP, fight.since());
        }
        return new Layer(FONT, pen.all());
    }

    private static void tube(Pen pen, Tussle fight, int left, int colour, int now) {
        Reel reel = fight.reel();
        pen.put(left, TUBE_GLYPH, WHITE);
        boolean swims = fight.phase() == Tussle.Phase.HOLDS || fight.phase() == Tussle.Phase.OPENS;
        int state = reel.inside() ? ReelBar.INSIDE : ReelBar.OUTSIDE;
        field(pen, left + WATER_AT, reel, swims ? state : ASLEEP);
        boolean blinks = reel.nervous() && now / 2 % 2 == 0;
        int body = (int) Math.round((1 - reel.fish()) * TRACK - FISH_HIGH / 2.0);
        char pose = reel.heads() > 0 ? RISES : reel.heads() < 0 ? SINKS : SWIMS;
        pen.put(
                left + FISH_AT,
                (char) (pose + SPARE + Math.clamp(body, -SPARE, TRACK - FISH_HIGH + SPARE)),
                reel.frozen() ? ICE : blinks ? NERVOUS : colour);
        int done = (int) Math.round(reel.progress() * TRACK);
        if (done > 0) {
            pen.put(
                    left + DONE_AT,
                    (char) (WAY + TRACK - done),
                    reel.progress() < ReelBar.DANGER ? ReelBar.LOSING : state);
        }
        pen.put(left + WATER_AT, GLASS, WHITE);
        pen.put(left + BADGE_AT, (char) (WORTH + fight.rung()), WHITE);
        if (fight.yankable()) {
            boolean clicks = fight.phase() == Tussle.Phase.HOLDS && reel.begun() && reel.inside();
            pen.put(left + YANK_AT, (char) (MOUSE + (clicks ? now / CLICKS % 2 : 0)), clicks ? WHITE : LATER);
        }
    }

    /** The field, put together so that no two pictures lie on top of each other: one sees the water through it. */
    private static void field(Pen pen, int left, Reel reel, int colour) {
        int low = (int) Math.round((1 - reel.field()) * TRACK);
        int top = (int) Math.round((1 - reel.field() - reel.width()) * TRACK);
        if (low - top < LOWEST) {
            top = Math.clamp((low + top - LOWEST) / 2, 0, TRACK - LOWEST);
            low = top + LOWEST;
        }
        top = Math.max(0, top);
        low = Math.min(TRACK, low);
        pen.put(left, (char) (UPPER + top), colour);
        int from = Math.ceilDiv(top + LEAST, BLOCK);
        int to = (low - LEAST) / BLOCK;
        for (int block = from; block < to; block++) {
            pen.put(left, (char) (MIDDLE + block), colour);
        }
        pen.put(left, (char) (LOWER + low - LEAST), colour);
    }

    /** What a jerk asks for, and how much time is left for it. */
    private static void jerks(Pen pen, Tussle fight) {
        if (fight.order().swings()) {
            Gestures.put(pen, Gestures.Kind.of(fight.order()), fight.rests());
        } else {
            keys(pen, fight);
        }
        if (!fight.stands()) {
            pen.put(CLOCK_AT, CLOCK_GLYPH, WHITE);
            int width = (int) Math.ceil(fight.left() * TIME / 2);
            int colour = fight.quick() ? GOLD : fight.left() > 0.35 ? WHITE : RED;
            int at = TIME_AT;
            for (int bit = 5; bit >= 0; bit--) {
                if ((width >> bit & 1) == 1) {
                    pen.put(at, (char) (SLICE + bit), colour);
                    at += 2 << bit;
                }
            }
        }
    }

    /** The keys of a jerk: those that are done and those that come later, and then the one that waits, with the finger over them. */
    private static void keys(Pen pen, Tussle fight) {
        List<Order> keys = fight.keys();
        for (int i = 0; i < keys.size(); i++) {
            if (i != fight.key()) {
                pen.put(left(i, keys.size()), key(keys.get(i), i < fight.key()), i < fight.key() ? GREEN : LATER);
            }
        }
        if (fight.chest()) {
            int left = beside(keys.getFirst());
            pen.put(left, KEY_LIGHT, GOLD);
            pen.put(left, key(keys.getFirst().opposite(), false), GOLD);
            pen.put(left, CHEST, WHITE);
        }
        Gestures.tap(pen, fight.order(), left(fight.key(), keys.size()) + KEY / 2, fight.rests());
    }

    /** How the last jerk was answered. */
    private static void answered(Pen pen, Tussle fight) {
        List<Order> keys = fight.keys();
        if (fight.order().swings()) {
            Gestures.swung(
                    pen,
                    fight.order(),
                    switch (fight.grade()) {
                        case PERFECT -> GOLD;
                        case GOOD -> GREEN;
                        case MISSED -> RED;
                    });
            return;
        }
        if (fight.took()) {
            int left = beside(keys.getFirst());
            pen.put(left, key(keys.getFirst().opposite(), true), GOLD);
            pen.put(left, CHEST, WHITE);
            return;
        }
        for (int i = 0; i < keys.size(); i++) {
            boolean down = i < fight.key();
            int colour = switch (fight.grade()) {
                case PERFECT -> GOLD;
                case GOOD -> GREEN;
                case MISSED -> down ? GREEN : i == fight.key() ? RED : LATER;
            };
            pen.put(left(i, keys.size()), key(keys.get(i), down), colour);
        }
    }

    /** Where the key with the chest begins: on the other side. */
    private static int beside(Order order) {
        return order == Order.LEFT ? CHEST_AT : -CHEST_AT - KEY;
    }

    /** Where one of so many keys begins. */
    private static int left(int key, int keys) {
        return key * PITCH - keys * PITCH / 2 + (PITCH - KEY) / 2;
    }

    private static char key(Order order, boolean down) {
        int which = switch (order) {
            case LEFT -> 0;
            case RIGHT -> 1;
            case UP -> 2;
            case DOWN -> 3;
            default -> throw new IllegalArgumentException(order + " is no key of a jerk");
        };
        return (char) (KEYS + 2 * which + (down ? 1 : 0));
    }

    /** Moves the pen by pixels of the font, to the left when negative. */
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

    /** What the pen moves after a character, in pixels of the font. */
    static int advance(char glyph) {
        if (glyph >= LEFT_STEP && glyph < MIDDLE) return -(1 << (glyph - LEFT_STEP));
        if (glyph >= RIGHT_STEP && glyph < LEFT_STEP) return 1 << (glyph - RIGHT_STEP);
        return wide(glyph) / 2 + 1;
    }

    /** Pixels of the screen from the left to the right edge of a picture. */
    private static int wide(char glyph) {
        if (glyph >= GESTURES) return Gestures.wide(glyph);
        if (glyph >= SWIMS) return FISH;
        if (glyph >= WAY) return DONE;
        if (glyph >= MIDDLE) return WATER;
        if (glyph >= KEYS) return KEY;
        if (glyph >= SLICE) return 2 << (glyph - SLICE);
        if (glyph >= WORTH) return BADGE;
        return switch (glyph) {
            case TUBE_GLYPH -> TUBE;
            case GLASS, CHEST -> WATER;
            case CLOCK_GLYPH -> CLOCK;
            default -> YANK;
        };
    }
}
