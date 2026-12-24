package pl.mchosting.server.legendy;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.Style;
import org.bukkit.NamespacedKey;

/**
 * The pictures of the tutorial, drawn by {@code resourcepack/legendy_tutorial.py}: the plate at the top of the screen,
 * the arrows on the ground and over the hotbar, and what is laid over the windows. The numbers are the same there.
 */
final class TutorialArt {
    static final Key FONT = Key.key("mchosting", "legendy_samouczek");
    /** The arrow over the button to click, an item that moves up and down. */
    static final NamespacedKey POINTER = new NamespacedKey("mchosting", "legendy/samouczek/strzalka");

    static final String CHEVRON = "\uE000";

    /** The plate: its two ends and pieces of 1, 2, 4... 64 pixels between them. */
    private static final int LEFT = 0xE001, RIGHT = 0xE002, PIECE = 0xE003;

    private static final int END = 9, PIECES = 7;
    /** "SAMOUCZEK n/7" and the row of seven lights, one picture for every step; the eighth is for the end. */
    private static final int LABEL = 0xE010, LIGHTS = 0xE020;

    private static final int LABEL_WIDTH = 64, LIGHTS_WIDTH = 64, GAP = 4;
    /** The game's own bar is 182 pixels wide; the plate has to cover it. */
    static final int LEAST = 196;

    /** An arrow over a slot of the hotbar and a frame around it, two pictures that take turns. */
    private static final int SLOT = 0xE030, SLOT_WIDTH = 24;

    /** Parts of windows: glyphs of more than {@link LegendStyle#PART} pixels are cut into parts, one after another. */
    enum Spot {
        // What is still shut: a dark sheet with a padlock.
        SHUT_WIDE_TOP(0xE040, 0, 54),
        SHUT_WIDE_LOW(0xE042, 0, 54),
        SHUT_TOP(0xE044, 0, 36),
        SHUT_LOW(0xE046, 0, 36),
        SHUT_SMALL(0xE048, 0, 36),
        // What to click: a golden frame, a little larger than the button.
        LIT_MAP(0xE050, 4, 62),
        LIT_TILE(0xE054, 4, 44),
        LIT_ENTER(0xE058, 4, 62),
        LIT_EGG(0xE05C, 4, 62),
        LIT_RESULT(0xE060, 4, 44),
        LIT_CARD(0xE064, 4, 134),
        LIT_FORGE(0xE068, 4, 170);

        private final int glyph;
        /** How far left of the slots it begins, and its width. */
        private final int margin, width;

        Spot(int glyph, int margin, int width) {
            this.glyph = glyph;
            this.margin = margin;
            this.width = width;
        }

        int width() {
            return width;
        }

        /** Its characters; the pen ends {@code width + 1} to the right. */
        String chars() {
            StringBuilder chars = new StringBuilder().append((char) glyph);
            for (int part = 1; part * LegendStyle.PART < width; part++)
                chars.append(LegendStyle.move(-1)).append((char) (glyph + part));
            return chars.toString();
        }
    }

    private TutorialArt() {}

    /** Lays a picture over the button whose first slot is {@code slot}. */
    static MenuArt.Title over(MenuArt.Title title, Spot spot, int slot) {
        return title.stamp(FONT, spot.chars(), 7 + slot % 9 * 18 - spot.margin, spot.width + 1);
    }

    /** How wide the plate under a sentence of {@code words} pixels is. */
    static int plate(int words) {
        int width = Math.max(LEAST, words + 2 * END + 8);
        // As much on the left of the words as on the right.
        return (width - words) % 2 == 0 ? width : width + 1;
    }

    /**
     * What stands around the sentence on the plate, as text that ends where it began: the sentence comes after it.
     *
     * @param words width of the sentence in pixels
     * @param step number of the step, or 8 when the tutorial is over
     */
    static String plate(int words, int step) {
        int width = plate(words), left = (words - width) / 2;
        StringBuilder line = new StringBuilder(LegendStyle.move(left)).append((char) LEFT);
        int rest = width - 2 * END;
        for (int bit = PIECES - 1; bit >= 0; bit--)
            for (; rest >= 1 << bit; rest -= 1 << bit)
                line.append(LegendStyle.move(-1)).append((char) (PIECE + bit));
        line.append(LegendStyle.move(-1)).append((char) RIGHT);
        // The pen is one pixel behind the plate; the second line goes in its middle.
        int second = LABEL_WIDTH + GAP + LIGHTS_WIDTH, from = left + (width - second) / 2;
        line.append(LegendStyle.move(from - (left + width + 1)))
                .append((char) (LABEL + step - 1))
                .append(LegendStyle.move(GAP - 1))
                .append((char) (LIGHTS + step - 1))
                .append(LegendStyle.move(-(from + second + 1)));
        return line.toString();
    }

    /** The bar's title: the plate with the sentence on it. */
    static Component bar(String words, int step) {
        return Component.text(plate(Tooltip.width(words), step), NamedTextColor.WHITE)
                .font(FONT)
                .shadowColor(ShadowColor.none())
                .append(Component.text(words, NamedTextColor.WHITE)
                        .font(Style.DEFAULT_FONT)
                        .shadowColor(ShadowColor.shadowColor(0xFF10182C)));
    }

    /** An arrow over a slot of the hotbar (0..8), for the line over it; it ends where it began. */
    static Component hotbar(int slot, int now) {
        return Component.text(hotbarChars(slot, now), NamedTextColor.WHITE)
                .font(FONT)
                .shadowColor(ShadowColor.none());
    }

    static String hotbarChars(int slot, int now) {
        int x = (slot - 4) * 20 - SLOT_WIDTH / 2;
        return LegendStyle.move(x) + (char) (SLOT + now / 6 % 2) + LegendStyle.move(-(x + SLOT_WIDTH + 1));
    }
}
