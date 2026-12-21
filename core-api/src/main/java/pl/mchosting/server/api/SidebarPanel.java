package pl.mchosting.server.api;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * One look for the board on the right (the sidebar) in the hub and in every game: a banner on top, a
 * gold frame, icons, an XP bar and a shared footer with the account level, mcoins, players online and
 * the daily reward. Lines are MiniMessage text; only numbers and our own words go in, never text typed
 * by players.
 *
 * <p>The pictures are the font {@value #FONT} (resourcepack/sidebar_art.py, the characters must match).
 * Without the resource pack every method gives plain text with the old symbols instead.
 *
 * <p>A framed row is: move right to the right edge, draw it, move back to the start, draw the left edge,
 * then the text. The frame never moves, whatever the text is, as long as the text fits in {@link
 * #CONTENT_WIDTH} pixels; {@link #width(String)} counts the pixels the way the game does.
 */
public final class SidebarPanel {

    public static final String FONT = "mchosting:panel";

    /** GUI pixels of every row; the same number is WIDTH in sidebar_art.py. */
    public static final int WIDTH = 140;

    /** Pen advance of the left and right edge pictures (4 pixels and the gap the game adds). */
    private static final int EDGE_ADVANCE = 5;

    private static final int TEXT_GAP = 3;

    /** Pixels left for the text of a framed row. */
    public static final int CONTENT_WIDTH = WIDTH - 2 * EDGE_ADVANCE - TEXT_GAP - 2;

    /** Most lines a sidebar shows (the game hides the rest). */
    public static final int MAX_LINES = 15;

    private static final int EDGE = 0xE100;
    private static final int RIGHT = 0xE101;

    /*
     * Minecraft shows a box instead of a font picture wider than its 256 pixel glyph page, so the
     * full-width pictures (139 pixels, drawn 4 times bigger) are cut into 4 slices of 35, 35, 35 and
     * 34 pixels, and the bar (100 pixels) into 2 halves; see slices().
     */
    private static final int WIDE_SLICES = 4;
    private static final int DIVIDER = 0xE170;
    private static final int BOTTOM = 0xE174;
    private static final int BANNER_FIRST = 0xE180;
    private static final int ICON_FIRST = 0xE120;
    private static final int BAR_FIRST = 0xE1A0;
    private static final int BAR_STEPS = 20;
    private static final int SLOT = 0xE160;
    private static final int SLOT_EMPTY = 0xE161;
    private static final int PORTRAIT_FIRST = 0xF000;
    private static final int SPACE_PLUS = 0xE000;
    private static final int SPACE_MINUS = 0xE010;
    private static final int PORTRAIT_ADVANCE = 19;

    /** Legends heroes with a portrait (Roster.NAMES), three forms each. */
    public static final int HEROES = 165;

    /** The title pictures, in the order of BANNERS in sidebar_art.py. */
    public enum Banner {
        HUB("<gradient:#3fb950:#58a6ff><bold>mchosting.pl</bold></gradient>"),
        LOWY("<gold><b>ŁOWCY OKAZÓW</b>"),
        LEGENDY("<gold><bold>✦ LEGENDY"),
        SMECZ("<aqua><bold>SMECZ!"),
        LAS("<green><bold>PRZEKLĘTY LAS");

        private final String plain;

        Banner(String plain) {
            this.plain = plain;
        }
    }

    /** Small pictures in front of a line, in the order of ICONS in sidebar_art.py. */
    public enum Icon {
        MCOIN("<aqua>✦"),
        STAR("<yellow>★"),
        ONLINE("<green>☻"),
        GIFT("<red>✉"),
        GIFT_READY("<yellow>✉"),
        STREAK("<gold>✹"),
        CRYSTAL("<aqua>◆"),
        GUILD("<green>⚑"),
        COINS("<gold>⛁"),
        RANGE("<aqua>➶"),
        ZONE("<green>▲"),
        PAW("<white>✿"),
        CLOVER("<green>☘"),
        SWORD("<gold>⚔"),
        TEAM("<green>☻"),
        TROPHY("<yellow>✪");

        private final String plain;

        Icon(String plain) {
            this.plain = plain;
        }
    }

    private SidebarPanel() {}

    /** The board's title: the banner picture, or bold text without the pack. */
    public static String title(Banner banner, boolean pack) {
        return pack ? glyphs(slices(BANNER_FIRST + WIDE_SLICES * banner.ordinal(), WIDE_SLICES)) : banner.plain;
    }

    /** A line of text inside the frame. */
    public static String row(String content, boolean pack) {
        if (!pack) {
            return content;
        }
        String frame = space(WIDTH - EDGE_ADVANCE)
                + Character.toString(RIGHT)
                + space(-WIDTH)
                + Character.toString(EDGE)
                + space(TEXT_GAP);
        return glyphs(frame) + "<reset>" + content;
    }

    /** An empty line inside the frame. */
    public static String blank(boolean pack) {
        return row("", pack);
    }

    /** A thin gold line with a gem between sections; an empty line without the pack. */
    public static String divider(boolean pack) {
        return pack ? glyphs(slices(DIVIDER, WIDE_SLICES)) : "";
    }

    /** The bottom of the frame; the last line of every board. Without the pack: the address. */
    public static String bottom(boolean pack) {
        return pack ? glyphs(slices(BOTTOM, WIDE_SLICES)) : "<yellow>mchosting.pl";
    }

    /** An icon with a small gap after it, or its old symbol and a space without the pack. */
    public static String icon(Icon icon, boolean pack) {
        if (!pack) {
            return icon.plain + " <reset>";
        }
        return glyphs(Character.toString(ICON_FIRST + icon.ordinal()) + space(1)) + "<reset>";
    }

    /** The XP bar for a progress from 0 to 1 (100 pixels), or the old text bar without the pack. */
    public static String bar(double fraction, boolean pack) {
        double clamped = Math.clamp(fraction, 0.0, 1.0);
        if (!pack) {
            int filled = (int) Math.round(clamped * 10);
            return "<green>" + "■".repeat(filled) + "<dark_gray>" + "■".repeat(10 - filled);
        }
        int step = (int) Math.round(clamped * BAR_STEPS);
        return glyphs(slices(BAR_FIRST + 2 * step, 2)) + "<reset>";
    }

    /**
     * Pictures of a Legends team, in gold slots; a slot without a hero shows a plus. A portrait covers
     * its line and the next one, so the next line must be {@link #blank(boolean)}.
     *
     * @param heroes hero ids (Roster)
     * @param stars evolution stars of each hero, 0..5 (form I: 0-1, II: 2-3, III: 4-5)
     * @param slots slots to show, the free ones get a plus
     */
    public static String team(List<Integer> heroes, List<Integer> stars, int slots) {
        StringBuilder glyphs = new StringBuilder();
        for (int i = 0; i < slots; i++) {
            if (i < heroes.size() && heroes.get(i) >= 0 && heroes.get(i) < HEROES) {
                int form = Math.clamp(stars.get(i) / 2, 0, 2);
                glyphs.append(Character.toString(SLOT))
                        .append(space(-PORTRAIT_ADVANCE))
                        .append(Character.toString(PORTRAIT_FIRST + heroes.get(i) * 3 + form));
            } else {
                glyphs.append(Character.toString(SLOT_EMPTY));
            }
            glyphs.append(space(2));
        }
        return glyphs(glyphs.toString()) + "<reset>";
    }

    /**
     * The shared part at the bottom of every board: account level, mcoins, players online and, while
     * today's reward waits, a reminder of /nagroda. Framed rows, without the closing {@link
     * #bottom(boolean)}.
     */
    public static List<String> footer(PlayerProfile profile, int online, LocalDate today, boolean pack) {
        List<String> lines = new ArrayList<>();
        lines.add(row(levelLine(profile.levelProgress(), pack), pack));
        lines.add(row(icon(Icon.MCOIN, pack) + "<gray>Mcoiny <aqua>" + number(profile.mcoins()), pack));
        lines.add(row(icon(Icon.ONLINE, pack) + "<gray>Online <green>" + online, pack));
        if (DailyReward.canClaim(profile.daily(), today)) {
            lines.add(row(dailyReady(pack), pack));
        }
        return lines;
    }

    /** "★ Poziom 3 • 63%": the account level in one line, for games. */
    public static String levelLine(LevelProgress progress, boolean pack) {
        String percent = progress.isMaxLevel() ? "<gold>MAX" : "<gray>" + (int) (progress.fraction() * 100) + "%";
        return icon(Icon.STAR, pack) + "<gray>Poziom <white>" + progress.level() + " <dark_gray>• " + percent;
    }

    /** The reminder that today's reward waits. */
    public static String dailyReady(boolean pack) {
        return icon(Icon.GIFT_READY, pack) + "<yellow>/nagroda <gray>czeka!";
    }

    /** "65 278": a whole number with spaces between thousands, as Polish people write it. */
    public static String number(long value) {
        String digits = Long.toString(Math.abs(value));
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < digits.length(); i++) {
            if (i > 0 && (digits.length() - i) % 3 == 0) {
                out.append(' ');
            }
            out.append(digits.charAt(i));
        }
        return (value < 0 ? "-" : "") + out;
    }

    /** Characters of the panel font, drawn in their own colours. */
    static String glyphs(String characters) {
        return "<font:" + FONT + "><white>" + characters + "</white></font>";
    }

    /**
     * The slices of one wide picture, side by side: every picture moves the pen 1 pixel past its
     * width, so a -1 move closes the gap between slices.
     */
    static String slices(int first, int count) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (i > 0) {
                out.append(space(-1));
            }
            out.append(Character.toString(first + i));
        }
        return out.toString();
    }

    /** Moves the pen by {@code pixels} (negative goes left) with the space characters of the font. */
    static String space(int pixels) {
        StringBuilder out = new StringBuilder();
        int first = pixels < 0 ? SPACE_MINUS : SPACE_PLUS;
        int left = Math.abs(pixels);
        for (int bit = 8; bit >= 0; bit--) {
            while (left >= (1 << bit)) {
                out.append(Character.toString(first + bit));
                left -= 1 << bit;
            }
        }
        return out.toString();
    }

    /**
     * Pixels the text of a line takes in the game's default font (bold adds one per letter). Panel
     * characters count with their own widths. Used by tests to check that every line fits the frame.
     */
    public static int width(String miniMessage) {
        int width = 0;
        boolean bold = false;
        int i = 0;
        while (i < miniMessage.length()) {
            char c = miniMessage.charAt(i);
            if (c == '<') {
                int end = miniMessage.indexOf('>', i);
                String tag = miniMessage.substring(i + 1, end);
                if (tag.equals("bold") || tag.equals("b")) {
                    bold = true;
                } else if (tag.equals("/bold") || tag.equals("/b") || tag.equals("reset")) {
                    bold = false;
                }
                i = end + 1;
                continue;
            }
            int cp = miniMessage.codePointAt(i);
            width += advance(cp) + (bold && advance(cp) > 0 ? 1 : 0);
            i += Character.charCount(cp);
        }
        return width;
    }

    private static int advance(int cp) {
        if (cp >= SPACE_PLUS && cp < SPACE_PLUS + 9) {
            return 1 << (cp - SPACE_PLUS);
        }
        if (cp >= SPACE_MINUS && cp < SPACE_MINUS + 9) {
            return -(1 << (cp - SPACE_MINUS));
        }
        if (cp == EDGE || cp == RIGHT) {
            return EDGE_ADVANCE;
        }
        if (cp >= ICON_FIRST && cp < ICON_FIRST + 32) {
            return 9;
        }
        if (cp >= BAR_FIRST && cp < BAR_FIRST + 2 * (BAR_STEPS + 1)) {
            return 51;
        }
        if (cp >= DIVIDER && cp < BANNER_FIRST + WIDE_SLICES * Banner.values().length) {
            return (cp - DIVIDER) % WIDE_SLICES == WIDE_SLICES - 1 ? 35 : 36;
        }
        if (cp == SLOT || cp == SLOT_EMPTY || cp >= PORTRAIT_FIRST) {
            return PORTRAIT_ADVANCE;
        }
        return switch (cp) {
            case 'i', '.', ',', ':', ';', '!', '\'', '|' -> 2;
            case 'l', '`' -> 3;
            case 't', 'I', ' ', '(', ')', '[', ']', '{', '}', '"', '*' -> 4;
            case 'f', 'k', '<', '>' -> 5;
            case '@', '~' -> 7;
            case 'ł' -> 4;
            case '•', '×', '%', '/' -> 6;
            default -> 6;
        };
    }
}
