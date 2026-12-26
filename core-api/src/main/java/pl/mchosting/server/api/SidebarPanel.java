package pl.mchosting.server.api;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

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

    private static final int PICTURE_FIRST = 0xE200;
    private static final int LAND_FIRST = 0xE210;
    private static final int LOWY_LANDS = 16;
    private static final int LEGENDY_LANDS = 10;

    /**
     * The landscapes of the fishing game: the five islands in the order of their enum, then the open sea. The bay, the
     * fjord and the volcano look like the reef, the ice and the magma of Legendy.
     */
    private static final int[] LOWISKO_LANDS = {26, 19, 18, 21, 27, 28};

    private static final int BIG_GAP = 2;

    /** The letters of the board's own font, in the order of LETTERS in sidebar_art.py. */
    static final String LETTERS =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZĄĆĘŁŃÓŚŹŻabcdefghijklmnopqrstuvwxyząćęłńóśźż" + "0123456789.,:;!?/+-–%•×()'\"&";

    /** Width of every letter in half pixels, 'A' = 0; running sidebar_art.py prints this line. */
    static final String STEPS =
            "MMMMMMMMIMMMMMMMMMMMMMMMMMMMMMMMMMMMMKMMKMMEIKGMMMMMKMIMMMMMMMKMIMMMMMMMMMMMMMMMEGEGEMMMKMMIMIIEIM";

    /** What the game moves after a letter picture (11 + 1 pixels), in half pixels. */
    private static final int LETTER_ADVANCE = 24;

    /** STEP_BACK + n moves n half pixels to the left. */
    private static final int STEP_BACK = 0xE020;

    /** Colours of the board, softer than the game's own. */
    public static final String LABEL = "<#d9ccb4>";

    public static final String DIM = "<#9d93a8>";
    public static final String GOLD = "<#ffd257>";
    public static final String BLUE = "<#86e3ff>";
    public static final String GREEN = "<#93ee8b>";
    public static final String PINK = "<#f2a6ff>";
    public static final String WHITE = "<#ffffff>";

    /** Legends heroes with a portrait (Roster.NAMES), three forms each. */
    public static final int HEROES = 180;

    /** The title pictures, in the order of BANNERS in sidebar_art.py. */
    public enum Banner {
        HUB("<gradient:#3fb950:#58a6ff><bold>mchosting.pl</bold></gradient>"),
        LOWY("<gold><b>ŁOWCY OKAZÓW</b>"),
        LEGENDY("<gold><bold>✦ LEGENDY"),
        SMECZ("<aqua><bold>SMECZ!"),
        LAS("<green><bold>PRZEKLĘTY LAS"),
        LOWISKO("<aqua><bold>" + FishingGame.NAME.toUpperCase(Locale.ROOT));

        private final String plain;

        Banner(String plain) {
            this.plain = plain;
        }
    }

    /** Small pictures in front of a line, in the order of SMALL in sidebar_icons.py. */
    public enum Icon {
        MCOIN("<aqua>✦"),
        STAR("<yellow>★"),
        ONLINE("<green>☻"),
        GIFT("<yellow>✉"),
        STREAK("<gold>✹"),
        CRYSTAL("<aqua>◆"),
        GUILD("<green>⚑"),
        RANGE("<aqua>➶"),
        PAW("<white>✿"),
        CLOVER("<green>☘"),
        REBIRTH("<light_purple>✦"),
        ROD("<gold>⚓"),
        BOAT("<aqua>⛵"),
        MAP("<yellow>✎"),
        NET("<green>◆");

        private final String plain;

        Icon(String plain) {
            this.plain = plain;
        }
    }

    /** Big pictures beside two lines, in the order of BIG in sidebar_icons.py. */
    public enum Picture {
        COINS("<gold>⛁"),
        CREST("<yellow>★"),
        SHELL("<gold>◎");

        private final String plain;

        Picture(String plain) {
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
        return glyphs(frame) + "<font:" + FONT + ">" + spaced(content) + "</font>";
    }

    /**
     * Puts a small step back after every letter of the board's own font. The game always adds a whole
     * pixel after a font picture, so without it the outlined letters would stand too far apart. Other
     * characters come from the game's font and stay as they are.
     */
    static String spaced(String content) {
        StringBuilder out = new StringBuilder(content.length() * 2);
        boolean tag = false;
        for (int i = 0; i < content.length(); i++) {
            char c = content.charAt(i);
            out.append(c);
            if (c == '<') {
                tag = true;
            } else if (c == '>') {
                tag = false;
            } else if (!tag && LETTERS.indexOf(c) >= 0) {
                int step = STEPS.charAt(LETTERS.indexOf(c)) - 'A';
                out.append((char) (STEP_BACK + LETTER_ADVANCE - step));
            }
        }
        return out.toString();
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
        return pack ? glyphs(Character.toString(ICON_FIRST + icon.ordinal()) + space(1)) : icon.plain + " <reset>";
    }

    /**
     * A big picture at the start of a line. It covers this line and the next one, so the next line must
     * start with {@link #indent(boolean)}.
     */
    public static String picture(Picture picture, boolean pack) {
        return pack ? big(PICTURE_FIRST + picture.ordinal()) : picture.plain + " <reset>";
    }

    /** The landscape of a zone of Łowcy (its place in Zone), big like {@link #picture}. */
    public static String lowyLand(int zone, boolean pack) {
        return land(zone, 0, LOWY_LANDS, pack);
    }

    /** The landscape of a region of Legendy (its place in Atlas.REGIONS), big like {@link #picture}. */
    public static String legendyLand(int region, boolean pack) {
        return land(region, LOWY_LANDS, LEGENDY_LANDS, pack);
    }

    /** The landscape of an island of the fishing game (its place in Island), or of the open sea after the last one. */
    public static String lowiskoLand(int place, boolean pack) {
        return pack
                ? big(LAND_FIRST + LOWISKO_LANDS[Math.clamp(place, 0, LOWISKO_LANDS.length - 1)])
                : "<green>▲ <reset>";
    }

    private static String land(int index, int first, int count, boolean pack) {
        return pack ? big(LAND_FIRST + first + Math.clamp(index, 0, count - 1)) : "<green>▲ <reset>";
    }

    private static String big(int glyph) {
        return glyphs(Character.toString(glyph) + space(BIG_GAP));
    }

    /** The start of the second line beside a big picture. */
    public static String indent(boolean pack) {
        return pack ? glyphs(space(PORTRAIT_ADVANCE + BIG_GAP)) : "  ";
    }

    /** The XP bar for a progress from 0 to 1 (100 pixels), or the old text bar without the pack. */
    public static String bar(double fraction, boolean pack) {
        double clamped = Math.clamp(fraction, 0.0, 1.0);
        if (!pack) {
            int filled = (int) Math.round(clamped * 10);
            return "<green>" + "■".repeat(filled) + "<dark_gray>" + "■".repeat(10 - filled);
        }
        int step = (int) Math.round(clamped * BAR_STEPS);
        return glyphs(slices(BAR_FIRST + 2 * step, 2));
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
        return glyphs(glyphs.toString());
    }

    /**
     * The shared part at the bottom of every board: account level, mcoins, players online and, while
     * today's reward waits, a reminder of /nagroda. Framed rows, without the closing {@link
     * #bottom(boolean)}.
     */
    public static List<String> footer(PlayerProfile profile, int online, LocalDate today, boolean pack) {
        List<String> lines = new ArrayList<>();
        lines.add(row(levelLine(profile.levelProgress(), pack), pack));
        lines.add(row(icon(Icon.MCOIN, pack) + LABEL + "Mcoiny " + BLUE + number(profile.mcoins()), pack));
        lines.add(row(icon(Icon.ONLINE, pack) + LABEL + "Online " + GREEN + online, pack));
        if (DailyReward.canClaim(profile.daily(), today)) {
            lines.add(row(dailyReady(pack), pack));
        }
        return lines;
    }

    /** "★ Poziom 3 • 63%": the account level in one line, for games. */
    public static String levelLine(LevelProgress progress, boolean pack) {
        String percent = progress.isMaxLevel() ? GOLD + "MAX" : LABEL + (int) (progress.fraction() * 100) + "%";
        return icon(Icon.STAR, pack) + LABEL + "Poziom " + WHITE + progress.level() + DIM + " • " + percent;
    }

    /** The reminder that today's reward waits. */
    public static String dailyReady(boolean pack) {
        return icon(Icon.GIFT, pack) + GOLD + "/nagroda " + LABEL + "czeka!";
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
     * Pixels a line takes in the game: letters of the board's font with their steps back, panel pictures
     * with their own widths, everything else as in the game's default font (bold adds one per letter).
     *
     */
    public static int width(String miniMessage) {
        int halves = 0;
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
            if (isStepBack(c)) {
                halves += LETTER_ADVANCE - (c - STEP_BACK);
            } else if (i + 1 == miniMessage.length() || !isStepBack(miniMessage.charAt(i + 1))) {
                int pixels = advance(c);
                halves += 2 * (pixels + (bold && pixels > 0 ? 1 : 0));
            }
            i++;
        }
        return Math.ceilDiv(halves, 2);
    }

    /**
     * A row with an icon, a label and a value. Labels go from the longest: the first one that fits the
     * frame is used, and when none fits the value stands beside the icon alone.
     */
    public static String labelled(Icon icon, String value, boolean pack, String... labels) {
        for (String label : labels) {
            String row = row(icon(icon, pack) + LABEL + label + " " + value, pack);
            if (fits(row)) {
                return row;
            }
        }
        return row(icon(icon, pack) + value, pack);
    }

    /** Whether a framed row ends before the right edge of the frame. */
    public static boolean fits(String row) {
        return width(row) <= EDGE_ADVANCE + TEXT_GAP + CONTENT_WIDTH - 1;
    }

    /** A tag with {@code #rrggbb} made lighter, so dark colours stay easy to read on the board. */
    public static String bright(String color) {
        int rgb = Integer.parseInt(color.substring(1), 16);
        int out = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int part = rgb >> shift & 0xff;
            out = out << 8 | part + (255 - part) * 3 / 10;
        }
        return String.format("<#%06x>", out);
    }

    private static boolean isStepBack(char c) {
        return c >= STEP_BACK && c <= STEP_BACK + LETTER_ADVANCE;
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
            return 11;
        }
        if (cp >= BAR_FIRST && cp < BAR_FIRST + 2 * (BAR_STEPS + 1)) {
            return 51;
        }
        if (cp >= DIVIDER && cp < BANNER_FIRST + WIDE_SLICES * Banner.values().length) {
            return (cp - DIVIDER) % WIDE_SLICES == WIDE_SLICES - 1 ? 35 : 36;
        }
        if (cp == SLOT || cp == SLOT_EMPTY || cp >= PICTURE_FIRST && cp <= PORTRAIT_FIRST + 3 * HEROES) {
            return PORTRAIT_ADVANCE;
        }
        return switch (cp) {
            case ' ' -> 4; // as in the space provider of panel.json
            case 'i', '.', ',', ':', ';', '!', '\'', '|' -> 2;
            case 'l', '`' -> 3;
            case 't', 'I', '(', ')', '[', ']', '{', '}', '"', '*' -> 4;
            case 'f', 'k', '<', '>' -> 5;
            case '@', '~' -> 7;
            case 'ł' -> 4;
            case '•', '×', '%', '/' -> 6;
            default -> 6;
        };
    }
}
