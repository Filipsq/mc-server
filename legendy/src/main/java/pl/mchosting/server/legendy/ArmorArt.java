package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.format.TextColor;
import pl.mchosting.server.legendy.Letters.Size;
import pl.mchosting.server.legendy.combat.ArmorBonus;
import pl.mchosting.server.legendy.combat.ArmorPart;
import pl.mchosting.server.legendy.combat.ArmorSet;
import pl.mchosting.server.legendy.combat.ArmorStat;
import pl.mchosting.server.legendy.combat.Wardrobe;

/**
 * The windows of the armour and the pictures laid over them, all characters of the font {@code
 * mchosting:legendy_zbroja}. Every number here mirrors {@code resourcepack/legendy_gui_armor.py}. What changes is
 * written in live letters ({@link Letters}).
 */
final class ArmorArt {
    /** The windows (area "team" of legendy_gui.py): all sets, and from {@code CARD} on one for every set. */
    static final int ALL = 11, CARD = 12;

    /** The right end of the crystals in the title bar, and of a price; a crystal is painted behind both. */
    static final int CRYSTALS_END = 156;
    /** How many sets stand side by side, and the pixels from one to the next. */
    static final int COLUMNS = 3, STEP = 36;

    static final TextColor TEXT = TextColor.color(0xF1F5FF), WORN = TextColor.color(0x8FF0B4);

    private static final int PARTS = ArmorPart.values().length;
    private static final Pictures.Font FONT = new Pictures.Font("legendy_zbroja");

    private ArmorArt() {}

    /** The sheets of the font in their order. */
    enum Sheet implements Pictures.Sheet {
        // The sets; the heights are their two rows.
        /** The dark over a set the player has nothing of. */
        VEIL(61, 36, 1, 2),
        /** Around a set of which something is worn, and one that has a part to forge. */
        FRAME(61, 36, 2, 2),
        /** How far the player is with a set ({@link #badge}). */
        BADGE(61, 36, 2 * PARTS + 2 + ArmorSet.values().length, 2),
        /** Over the dummy: the armour is taken off, there is none. */
        NOTE(7, 54, 2),
        // What the armour gives together, or how to get some and how to put it on.
        SIGN(0, 10, ArmorStat.values().length),
        WORDS(7, 163, 2),
        /** The two buttons while the things are taken off, and while there is nothing to take off. */
        ARMOR(25, 54, 2),
        SHOP(97, 54, 2),
        // One set; the heights are its parts.
        /** Around a part that is worn, and over the picture of one that the player does not have. */
        ROW(61, 109, 1, PARTS),
        ICON_VEIL(61, 19, 1, PARTS),
        STATE(133, 36, ArmorBook.State.values().length, PARTS),
        /** The places for fragments, one to four white fragments, and a tick for a whole set. */
        SHARDS(15, 39, Wardrobe.FRAGMENTS + 2),
        /** The large button ({@link #wide}). */
        WIDE(25, 126, 7 + 2 * FOUND);

        private final Pictures pictures;

        Sheet(int left, int width, int rows) {
            this(left, width, rows, 1);
        }

        Sheet(int left, int width, int rows, int heights) {
            pictures = FONT.sheet(left, width, rows, heights);
        }

        @Override
        public Pictures pictures() {
            return pictures;
        }
    }

    /** Sets made of fragments: all but the first. */
    private static final int FOUND = ArmorSet.values().length - 1;

    /**
     * The row of a set's badge: that a part can be forged, else the dungeon where it begins, else how many of its parts
     * the player wears (green) or, when none is worn, has.
     */
    static int badge(ArmorBook book, ArmorSet set) {
        int owned = book.owned(set);
        if (book.forge(set)) return 2 * PARTS + 1;
        if (owned == 0 && (set == ArmorSet.GOBLIN || !book.open(set))) return 2 * PARTS + 2 + set.ordinal();
        int worn = book.worn(set);
        return worn > 0 ? PARTS + worn : owned;
    }

    /** The row of the large button of a set. */
    static int wide(ArmorBook book, ArmorSet set) {
        return switch (book.step(set)) {
            case WEAR -> book.wardrobe().complete(set) ? 0 : book.spare(set);
            case COMPLETE -> PARTS;
            case FORGE -> PARTS + 1;
            // The first set comes whole, the others in fragments.
            case SEARCH -> PARTS + 2 + set.ordinal();
            case LOCKED -> PARTS + 2 + FOUND + set.ordinal();
        };
    }

    /** "3 z 4 fragmentów", or all of them (at most 16) once they are enough for a part: "9 fragmentów". */
    static String fragments(int count) {
        if (count < Wardrobe.FRAGMENTS) return count + " z " + Wardrobe.FRAGMENTS + " fragmentów";
        return count + (count == 4 ? " fragmenty" : " fragmentów");
    }

    /** Pixels of a sign in the strip, the widest gap behind a bonus, and the narrowest one between words. */
    static final int SIGN = 10;

    private static final int GAP = 16, WORD_GAP = 4;
    /** Where the strip begins and ends. */
    static final int STRIP_LEFT = 10, STRIP_RIGHT = 166;

    /** A bonus in the strip: its sign, behind it the number and, under that, what it is about. */
    record Sum(ArmorStat stat, String number, int width) {}

    /**
     * The bonuses side by side in the middle of the strip.
     *
     * @param words whether there is room for the words
     * @param gap pixels between one bonus and the next
     */
    record Strip(List<Sum> sums, boolean words, int gap) {
        /** Where the first bonus begins. */
        int left() {
            int all = sums.stream().mapToInt(Sum::width).sum() + gap * Math.max(0, sums.size() - 1);
            return (STRIP_LEFT + STRIP_RIGHT - all) / 2;
        }
    }

    static Strip strip(ArmorBonus bonus) {
        Strip strip = strip(bonus, true);
        return strip.gap >= WORD_GAP ? strip : strip(bonus, false);
    }

    private static Strip strip(ArmorBonus bonus, boolean words) {
        List<Sum> sums = new ArrayList<>();
        int room = STRIP_RIGHT - STRIP_LEFT;
        for (ArmorStat stat : ArmorStat.values()) {
            if (bonus.get(stat) <= 0) continue;
            String number = stat.number(bonus.get(stat));
            int width = Letters.width(Size.M, number);
            if (words) width = Math.max(width, Letters.width(Size.S, stat.word()));
            sums.add(new Sum(stat, number, SIGN + width));
            room -= SIGN + width;
        }
        return new Strip(sums, words, Math.min(GAP, Math.floorDiv(room, Math.max(1, sums.size() - 1))));
    }
}
