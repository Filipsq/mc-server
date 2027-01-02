package pl.mchosting.server.hub;

import java.util.ArrayList;
import java.util.List;

/**
 * The title of the game menu when players have the server resource pack: characters of the font
 * {@code mchosting:menu} that draw the window, the posters of the games, the tabs and the numbers.
 * Must match {@code resourcepack/game_menu.py}.
 *
 * <p>Two rows of posters are on the screen. The upper one is in the chest (its rows 1–4), the lower
 * one covers the player's own inventory, which the menu borrows while open. With more games the
 * arrows move the posters by one row.
 */
final class MenuGlyphs {

    /** Games with a poster, in the order of their pictures in the font. */
    static final List<String> TILE_KEYS = List.of("LOWISKO", "LOWY", "LEGENDY", "SMECZ", "PARKOUR", "UNKNOWN");

    /** Poster of a game that is not on the server yet. */
    static final String UNKNOWN = "UNKNOWN";

    static final int PER_ROW = 3;
    /** More friends than this leave no room for the words about how many of them play. */
    static final int FRIENDS_WITH_WORDS = 4;

    private static final int ROWS_ON_SCREEN = 2;
    private static final int COLUMNS = 9;
    private static final int SLOT = 18;
    private static final int LEFT_EDGE = 7;
    private static final int RIGHT_EDGE = LEFT_EDGE + COLUMNS * SLOT;
    private static final int TITLE_X = 8;
    private static final int MAX_NUMBER = 999;
    private static final int DIGIT = 4;

    private static final int FRAME = 0xE000;
    private static final int FRAME_PARTS = 4;
    private static final int FRAME_X = -6;
    private static final int FRAME_PART = 47;
    private static final int WIDE_TABS = 0xE010;
    private static final int SMALL_TABS = 0xE016;
    private static final int ARROW_UP = 0xE01C;
    private static final int ARROW_DOWN = 0xE01E;
    private static final int FRIEND_ONLINE = 0xE020;
    private static final int FRIEND_OFFLINE = 0xE021;
    private static final int MORE_FRIENDS = 0xE022;
    private static final int NO_FRIENDS = 0xE023;
    private static final int FRIENDS_PLAY = 0xE024;
    private static final int FRIEND_PLAYS = 0xE025;
    private static final int COUNTERS = 0xE026;
    private static final int BUILDING = 0xE02C;
    private static final int SLASH = 0xE02E;
    private static final int ONLINE = 0xE02F;
    private static final int COUNTER_DIGITS = 0xE030;
    private static final int ONLINE_DIGITS = 0xE050;
    private static final int PAGE_DIGITS = 0xE060;
    private static final int FRIEND_DIGITS = 0xE070;
    private static final int TILES = 0xE100;
    private static final int TILE_STEP = 0x10;
    private static final char LEFT = (char) 0xF801;
    private static final char RIGHT = (char) 0xF811;

    /** A slot of the chest ({@code top}) or of the player's own inventory (index as in {@code PlayerInventory}). */
    record Slot(boolean top, int index) {}

    /**
     * Where one poster lies.
     *
     * @param game index in the list of games, -1 for "a new game soon"
     * @param lower whether it is in the lower row
     * @param column its first column of slots
     * @param columns how many columns it covers
     */
    record Place(int game, boolean lower, int column, int columns) {

        /** The slots under the poster, row by row; a click on any of them picks the game. */
        List<Slot> slots() {
            List<Slot> slots = new ArrayList<>();
            for (int row = 0; row < 4; row++) {
                for (int i = column; i < column + columns; i++) {
                    if (!lower) {
                        slots.add(new Slot(true, COLUMNS * (row + 1) + i));
                    } else {
                        // Three rows of the backpack, then the hotbar (player inventory slots 0–8).
                        slots.add(new Slot(false, row == 3 ? i : COLUMNS * (row + 1) + i));
                    }
                }
            }
            return slots;
        }
    }

    /**
     * What a poster shows.
     *
     * @param key one of {@link #TILE_KEYS}
     * @param players how many play now, drawn in its corner; negative draws nothing
     * @param building whether players cannot enter it yet
     */
    record Tile(String key, int players, boolean building) {

        static final Tile SOON = new Tile(UNKNOWN, -1, false);
    }

    /**
     * Friends in the top row.
     *
     * @param online for every friend shown, whether they are online
     * @param more whether there are others
     * @param playing how many of all the friends are in a game
     */
    record Friends(List<Boolean> online, boolean more, int playing) {}

    private MenuGlyphs() {}

    /** How many times the posters can be moved by a row. */
    static int lastScroll(int games) {
        return Math.max(0, (games + PER_ROW - 1) / PER_ROW - ROWS_ON_SCREEN);
    }

    /** {@code scroll} moved into what {@code games} games allow. */
    static int clampScroll(int scroll, int games) {
        return Math.clamp(scroll, 0, lastScroll(games));
    }

    /** The posters on the screen; the last row has wider ones when it is not full. */
    static List<Place> places(int games, int scroll) {
        int first = clampScroll(scroll, games) * PER_ROW;
        List<Place> places = new ArrayList<>();
        for (int i = 0; i < PER_ROW; i++) {
            places.add(new Place(first + i < games ? first + i : -1, false, i * PER_ROW, PER_ROW));
        }
        int next = first + PER_ROW;
        if (games - next >= PER_ROW) {
            for (int i = 0; i < PER_ROW; i++) {
                places.add(new Place(next + i, true, i * PER_ROW, PER_ROW));
            }
        } else {
            places.add(new Place(next < games ? next : -1, true, 0, 5));
            places.add(new Place(next + 1 < games ? next + 1 : -1, true, 5, 4));
        }
        return places;
    }

    /** How many columns of the chest's bottom row each tab covers; the arrows need some of them. */
    static int tabColumns(boolean scrolls) {
        return scrolls ? 2 : 3;
    }

    /**
     * @param tab the open one: 0 Popularne, 1 Polecane, 2 Wszystkie
     * @param games the games in the order they are shown
     */
    static String title(int tab, List<Tile> games, int scroll, int online, Friends friends) {
        if (tab < 0 || tab > 2) {
            throw new IllegalArgumentException("tab " + tab);
        }
        Pen pen = new Pen();
        for (int row = 0; row < FRAME_PARTS; row++) {
            for (int column = 0; column < FRAME_PARTS; column++) {
                pen.draw(FRAME_X + column * FRAME_PART, FRAME + row * FRAME_PARTS + column, FRAME_PART);
            }
        }
        // "online" ends the header; its number stands right before it.
        int count = Math.clamp(online, 0, MAX_NUMBER);
        int numberX = 145 - DIGIT * digits(count);
        pen.number(numberX, ONLINE_DIGITS, count);
        pen.draw(numberX - 7, ONLINE, 5);
        friends(pen, friends);
        tabs(pen, tab, games.size(), clampScroll(scroll, games.size()));
        for (Place place : places(games.size(), scroll)) {
            tile(pen, place, place.game() < 0 ? Tile.SOON : games.get(place.game()));
        }
        return pen.toString();
    }

    private static void friends(Pen pen, Friends friends) {
        int shown = friends.online().size();
        if (shown == 0) {
            pen.draw(LEFT_EDGE + SLOT + 3, NO_FRIENDS, 60);
            return;
        }
        for (int i = 0; i < shown; i++) {
            pen.draw(LEFT_EDGE + SLOT * (i + 1), friends.online().get(i) ? FRIEND_ONLINE : FRIEND_OFFLINE, SLOT);
        }
        int end = LEFT_EDGE + SLOT * (shown + 1);
        if (friends.more()) {
            pen.draw(end, MORE_FRIENDS, SLOT);
        } else if (shown <= FRIENDS_WITH_WORDS && friends.playing() > 0) {
            pen.number(end + 3, FRIEND_DIGITS, friends.playing());
            pen.draw(end + 9, friends.playing() == 1 ? FRIEND_PLAYS : FRIENDS_PLAY, 36);
        }
    }

    private static void tabs(Pen pen, int open, int games, int scroll) {
        int last = lastScroll(games);
        int width = tabColumns(last > 0) * SLOT;
        for (int i = 0; i < 3; i++) {
            pen.draw(LEFT_EDGE + width * i, (last > 0 ? SMALL_TABS : WIDE_TABS) + 2 * i + (i == open ? 1 : 0), width);
        }
        if (last == 0) {
            return;
        }
        int pageX = LEFT_EDGE + 6 * SLOT + 3;
        pen.number(pageX, PAGE_DIGITS, scroll + 1);
        pen.draw(pageX + DIGIT, SLASH, DIGIT);
        pen.number(pageX + 2 * DIGIT, PAGE_DIGITS, last + 1);
        pen.draw(RIGHT_EDGE - 2 * SLOT, ARROW_UP + (scroll > 0 ? 0 : 1), SLOT);
        pen.draw(RIGHT_EDGE - SLOT, ARROW_DOWN + (scroll < last ? 0 : 1), SLOT);
    }

    private static void tile(Pen pen, Place place, Tile tile) {
        int key = TILE_KEYS.indexOf(tile.key());
        if (key < 0) {
            throw new IllegalArgumentException("no poster for " + tile.key());
        }
        int x = LEFT_EDGE + SLOT * place.column();
        int width = SLOT * place.columns();
        int lower = place.lower() ? 1 : 0;
        int picture = TILES + TILE_STEP * key;
        if (place.columns() == PER_ROW) {
            pen.draw(x, picture + 2 * lower, width);
            pen.draw(x, picture + 2 * lower + 1, width);
        } else {
            int first = picture + (place.columns() == 5 ? 4 : 8);
            for (int part = 0; part < 4; part++) {
                pen.draw(x + part % 2 * (width / 2), first + part, width / 2);
            }
        }
        if (tile.building()) {
            pen.draw(x + (width - 54) / 2, BUILDING + lower, 54);
        }
        if (tile.players() >= 0) {
            int players = Math.min(tile.players(), MAX_NUMBER);
            int digits = digits(players);
            pen.draw(x + 3, COUNTERS + 3 * lower + digits - 1, 12 + DIGIT * digits);
            pen.number(x + 12, COUNTER_DIGITS + TILE_STEP * lower, players);
        }
    }

    private static int digits(int number) {
        return String.valueOf(number).length();
    }

    /** Characters that move the pen by {@code pixels} (negative is left), at most 511 either way. */
    static String move(int pixels) {
        if (Math.abs(pixels) > 511) {
            throw new IllegalArgumentException("too far: " + pixels);
        }
        char base = pixels < 0 ? LEFT : RIGHT;
        int left = Math.abs(pixels);
        StringBuilder out = new StringBuilder();
        for (int bit = 0; left > 0; bit++, left >>= 1) {
            if ((left & 1) != 0) {
                out.append((char) (base + bit));
            }
        }
        return out.toString();
    }

    /** Puts characters at any place of a line of text. */
    private static final class Pen {

        private final StringBuilder out = new StringBuilder();
        private int x = TITLE_X;

        void draw(int at, int glyph, int width) {
            out.append(move(at - x)).append((char) glyph);
            // A picture moves the pen by its width and one pixel more.
            x = at + width + 1;
        }

        void number(int at, int zero, int number) {
            String text = String.valueOf(number);
            for (int i = 0; i < text.length(); i++) {
                draw(at + DIGIT * i, zero + text.charAt(i) - '0', DIGIT);
            }
        }

        @Override
        public String toString() {
            return out.toString();
        }
    }
}
