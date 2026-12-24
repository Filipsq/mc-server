package pl.mchosting.server.legendy;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.ShadowColor;

/**
 * What a tale writes on the screen: dark strips at the top and at the bottom like in a film, the name of the land, the
 * sentence that is told and the name of the boss. All of it are pictures of {@code resourcepack/legendy_opowiesc.py}; the
 * numbers are the same there. Every piece of text here ends where it began, so everything stands around the middle of the
 * screen.
 */
final class TaleFace {
    private static final Key FONT = Key.key("mchosting", "legendy_opowiesc");

    private static final char LOW = 0xE000, TOP = 0xE001, LOW_LINE = 0xE002, TOP_LINE = 0xE003;
    private static final char ORNAMENT = 0xE004, SPEAKER = 0xE005, HINT = 0xE006;
    /** Pieces in the colour of the strip, 1, 2, 4... 64 pixels wide, and one with a soft left edge. */
    private static final char PIECE = 0xE010, EDGE = 0xE01F;
    /** First characters of the names of the lands, the sentences and the names of the bosses. */
    private static final char LANDS = 0xE020, WORDS = 0xE100, BOSSES = 0xE800;

    private static final int STRIP = 512, STRIPS = 5, LINE = 256, LINES = 10;
    private static final int ORNAMENT_WIDTH = 48, SPEAKER_WIDTH = 64, HINT_WIDTH = 64, EDGE_WIDTH = 24;
    /** A sentence is a picture of five parts, a name of a land one of two, a boss's of four. */
    static final int WORDS_WIDTH = 5 * LegendStyle.PART;

    private static final int LAND_PARTS = 2, BOSS_PARTS = 4, BOSS_PART = 15;
    /** How many characters stand between the first sentences of two regions, and of two sentences. */
    private static final int REGION = 0x40, SENTENCE = 8;
    /** Pixels of a sentence that are written in one tick, and how wide one letter is at most. */
    private static final int QUICK = 13;

    static final int LETTER = 6;

    private TaleFace() {}

    /** The strip at the bottom, with what is being said. {@code hint}: how to skip. */
    static Component low(Tale tale, int t, boolean hint) {
        return picture(lowChars(tale, t, hint));
    }

    static String lowChars(Tale tale, int t, boolean hint) {
        StringBuilder face = new StringBuilder(row(LOW, STRIP, STRIPS))
                .append(row(LOW_LINE, LINE, LINES))
                .append(middle(ORNAMENT, ORNAMENT_WIDTH, 1));
        for (int i = 0; i < tale.lines().size(); i++) {
            Tale.Line line = tale.lines().get(i);
            if (t < line.from() || t >= line.to()) continue;
            face.append(middle(SPEAKER, SPEAKER_WIDTH, 1))
                    .append(middle((char) (WORDS + tale.region() * REGION + i * SENTENCE), LegendStyle.PART, 5))
                    .append(cover(width(line.words()), QUICK * (t - line.from())));
        }
        if (hint) face.append(middle(HINT, HINT_WIDTH, 1));
        return face.toString();
    }

    /** The strip at the top, with the name of the land. */
    static Component top(Tale tale) {
        return picture(topChars(tale));
    }

    static String topChars(Tale tale) {
        return row(TOP, STRIP, STRIPS)
                + row(TOP_LINE, LINE, LINES)
                + middle((char) (LANDS + tale.region() * LAND_PARTS), LegendStyle.PART, LAND_PARTS);
    }

    /** The name of the boss, for a title: titles are drawn four times larger. */
    static Component boss(Tale tale) {
        return picture(bossChars(tale));
    }

    static String bossChars(Tale tale) {
        return middle((char) (BOSSES + tale.region() * SENTENCE), BOSS_PART, BOSS_PARTS);
    }

    /** At most how wide a sentence is. */
    static int width(String words) {
        return Math.min(WORDS_WIDTH, LETTER * words.replaceAll("[*~]", "").length());
    }

    /** Hides what is not written yet of a sentence {@code width} pixels wide, of which {@code written} are there. */
    static String cover(int width, int written) {
        int left = written - width / 2 - EDGE_WIDTH, rest = width / 2 - left - EDGE_WIDTH;
        if (rest <= -EDGE_WIDTH) return "";
        StringBuilder cover = new StringBuilder(LegendStyle.move(left)).append(EDGE);
        int pen = left + EDGE_WIDTH + 1;
        for (int bit = 6; bit >= 0; bit--)
            for (; rest >= 1 << bit; rest -= 1 << bit) {
                cover.append(LegendStyle.move(-1)).append((char) (PIECE + bit));
                pen += 1 << bit;
            }
        return cover.append(LegendStyle.move(-pen)).toString();
    }

    /** The same picture many times, side by side. */
    private static String row(char picture, int width, int times) {
        StringBuilder row = new StringBuilder(LegendStyle.move(-width * times / 2));
        for (int i = 0; i < times; i++) row.append(picture).append(LegendStyle.move(-1));
        return row.append(LegendStyle.move(width * times / 2 - width * times)).toString();
    }

    /** A picture of some parts, side by side, in the middle. */
    private static String middle(char first, int width, int parts) {
        StringBuilder picture = new StringBuilder(LegendStyle.move(-width * parts / 2));
        for (int i = 0; i < parts; i++) picture.append((char) (first + i)).append(LegendStyle.move(-1));
        return picture.append(LegendStyle.move(width * parts / 2 - width * parts))
                .toString();
    }

    private static Component picture(String chars) {
        return Component.text(chars, NamedTextColor.WHITE).font(FONT).shadowColor(ShadowColor.none());
    }
}
