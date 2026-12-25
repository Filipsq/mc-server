package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;

/**
 * The bar of a fight as pictures of the font {@code mchosting:lowisko} (resourcepack/lowisko.py, the numbers must match).
 * The pictures lie on top of each other: after each one the pen moves back. Whatever the bar shows, the pen ends in
 * the same place, so the bar never jumps on the screen.
 */
final class ReelBar {

    /** Characters in one colour, 0xRRGGBB. */
    record Piece(String glyphs, int colour) {}

    /** GUI pixels of the whole picture. */
    static final int FRAME = 180;

    /** Pixels the fish and the field move along, and where they begin in the picture. */
    static final int TRACK = 164;

    static final int TRACK_LEFT = 8;

    static final int FISH = 13;

    static final int WHITE = 0xFFFFFF;
    static final int INSIDE = 0x6BEB6B;
    static final int OUTSIDE = 0xFF9E4A;
    static final int LOSING = 0xFF5C5C;

    /** Progress below which the player is about to lose the fish. */
    static final double DANGER = 0.18;

    private static final char FRAME_GLYPH = '\uE000';
    private static final char FISH_RIGHT = '\uE001';
    private static final char FISH_LEFT = '\uE002';
    /** Slices of the field and of the progress, 1, 2, 4 ... 128 pixels wide. */
    private static final char FIELD_SLICE = '\uE010';

    private static final char PROGRESS_SLICE = '\uE020';
    private static final char RIGHT_STEP = '\uE030';
    private static final char LEFT_STEP = '\uE040';

    private ReelBar() {}

    static List<Piece> draw(Reel reel, int fishColour) {
        int width = (int) Math.round(reel.width() * TRACK);
        int left = Math.min(TRACK - width, (int) Math.round(reel.field() * TRACK));
        int fish = (int) Math.round(reel.fish() * TRACK - FISH / 2.0);
        int done = (int) Math.round(reel.progress() * TRACK);
        int doneColour = reel.progress() < DANGER ? LOSING : reel.inside() ? INSIDE : OUTSIDE;
        List<Piece> pieces = new ArrayList<>();
        // Every picture moves the pen by its width and one more pixel.
        pieces.add(new Piece(FRAME_GLYPH + move(TRACK_LEFT + left - FRAME - 1), WHITE));
        pieces.add(new Piece(slices(FIELD_SLICE, width), reel.inside() ? INSIDE : OUTSIDE));
        pieces.add(new Piece(
                move(fish - left - width) + (reel.looksRight() ? FISH_RIGHT : FISH_LEFT) + move(-fish - FISH - 1),
                fishColour));
        pieces.add(new Piece(slices(PROGRESS_SLICE, done), doneColour));
        pieces.add(new Piece(move(FRAME - TRACK_LEFT - done), WHITE));
        return pieces;
    }

    /** The same bar in letters, for a player without the resource pack. */
    static List<Piece> letters(Reel reel, int fishColour) {
        int cells = 40;
        int fish = Math.min(cells - 1, (int) (reel.fish() * cells));
        List<Piece> pieces = new ArrayList<>();
        for (int i = 0; i < cells; i++) {
            double place = (i + 0.5) / cells;
            boolean field = place >= reel.field() && place <= reel.field() + reel.width();
            int colour = field ? reel.inside() ? INSIDE : OUTSIDE : 0x555555;
            pieces.add(i == fish ? new Piece("◆", fishColour) : new Piece("|", colour));
        }
        pieces.add(new Piece(" " + (int) (reel.progress() * 100) + "%", WHITE));
        return pieces;
    }

    /** A strip of any width, put together from slices without gaps. */
    private static String slices(char first, int width) {
        StringBuilder out = new StringBuilder();
        for (int bit = 7; bit >= 0; bit--) {
            if ((width >> bit & 1) == 1) {
                out.append((char) (first + bit)).append(LEFT_STEP);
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
        if (glyph == FRAME_GLYPH) return FRAME + 1;
        if (glyph == FISH_RIGHT || glyph == FISH_LEFT) return FISH + 1;
        if (glyph >= LEFT_STEP) return -(1 << (glyph - LEFT_STEP));
        if (glyph >= RIGHT_STEP) return 1 << (glyph - RIGHT_STEP);
        return (1 << (glyph - (glyph >= PROGRESS_SLICE ? PROGRESS_SLICE : FIELD_SLICE))) + 1;
    }
}
