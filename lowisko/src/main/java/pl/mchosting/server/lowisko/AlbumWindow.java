package pl.mchosting.server.lowisko;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/**
 * The album. Nine tabs lead to its pages: a {@link PageWindow} for the fish of every {@link Page} of the klaser, one for the big
 * and the oldest fish, one for the places that were found and the collection of treasures, which {@link Treasures} shows itself.
 * Every page has the way to the {@link KlaserWindow} in its lower right corner.
 */
abstract class AlbumWindow extends Window {

    static final int GIANTS = Page.KLASER.size();
    static final int PLACES = GIANTS + 1;
    static final int TREASURES = PLACES + 1;

    /** The first slot under the bar. */
    static final int FIRST = 9;

    private static final int TABS = 36;

    /** The signs of the tabs in the font of the windows; the first ones are those of {@link Page}. */
    private static final String[] SIGNS = {
        "latarnia", "koral", "snieg", "ogien", "burza", "goscie", "wielka", "miejsca", "skarby"
    };

    private final int tab;

    AlbumWindow(LowiskoPlugin game, Player player, Journal journal, int tab) {
        super(game, player, journal);
        this.tab = tab;
    }

    /** The page of the waters the player is in. */
    static AlbumWindow here(LowiskoPlugin game, Player player, Journal journal) {
        return new PageWindow(game, player, journal, Page.of(Sea.zone(player.getX(), player.getZ())));
    }

    static String sign(Page page) {
        return SIGNS[page.ordinal()];
    }

    private static String label(int tab) {
        return tab < GIANTS
                ? Page.values()[tab].label
                : tab == GIANTS ? "Wielkie i pradawne ryby" : tab == PLACES ? "Odkryte miejsca" : "Skarby";
    }

    @Override
    String name() {
        return "Album";
    }

    @Override
    String under() {
        return label(tab);
    }

    @Override
    void paint(WindowArt art) {
        page(art);
        for (int i = 0; i < SIGNS.length; i++) {
            boolean known = i >= Island.values().length || Voyage.knows(journal, Island.values()[i]);
            double x = 7.25 + i * 18;
            art.picture(i == tab ? "wybrana" : "karta", 89, x);
            art.picture((known ? "znak_" : "szary_") + SIGNS[i], 91, x + 1.75);
            if (i < GIANTS) {
                complete(art, Page.values()[i], x);
            }
        }
        art.picture("maly", 107, 97);
        art.picture("pol_zloty", 107, 115);
        art.middle(WindowArt.Size.M, 113, 141.5, "Klaser", WindowArt.WHITE);
    }

    /** What is above and below the tabs. */
    abstract void page(WindowArt art);

    /** The gems of the versions in which every fish of a page was caught, on its tab. */
    private void complete(WindowArt art, Page page, double x) {
        List<Version> all = Arrays.stream(Version.values())
                .filter(version -> journal.album.count(page, version) == page.species)
                .toList();
        for (int i = 0; i < all.size(); i++) {
            art.picture("gem", 102, x + 8.75 - all.size() * 1.55 + i * 3.1, all.get(i).colour);
        }
    }

    /** Five small gems in a row, dark where a version is missing. */
    static void gems(WindowArt art, Set<Version> found, int top, double x) {
        for (Version version : Version.values()) {
            boolean has = found.contains(version);
            art.picture(
                    has ? "gem" : "gem_brak", top, x + version.ordinal() * 3.1, has ? version.colour : WindowArt.WHITE);
        }
    }

    static void progress(WindowArt art, String words, int done, int all, int colour) {
        art.picture("notatka", 128, 7);
        art.text(WindowArt.Size.M, 133, 13, words, WindowArt.WHITE);
        art.picture("tor_strony", 146, 13);
        art.bar("strona", 147, 14, Math.min(148, 148 * done / Math.max(1, all)), colour);
    }

    /** Three rows of nine cards: golden for what was found, dark where there is nothing to find, which is null in between. */
    static void cards(WindowArt art, List<Boolean> found) {
        for (int i = 0; i < 27; i++) {
            Boolean has = i < found.size() ? found.get(i) : null;
            String card = has == null ? "pusta" : has ? "karta_legendarna" : "karta";
            art.picture(card, 35 + i / 9 * 18, 7.25 + i % 9 * 18);
        }
    }

    @Override
    void fill() {
        things();
        for (int i = 0; i < SIGNS.length; i++) {
            int to = i;
            put(TABS + i, icon("gui/blank", Material.PAPER, "<white><b>" + label(i)), () -> turn(to));
        }
        put(
                50,
                icon(
                        "lowisko/" + (journal.mastery.shines(journal.rod) ? "zlota_" : "") + "mala_wedka_"
                                + journal.rod.id(),
                        Material.FISHING_ROD,
                        "<#8fe9ff><b>Moje wędki",
                        "<gray>Wybierz wędkę do ręki."),
                () -> {
                    sound(Sound.UI_BUTTON_CLICK, 1);
                    new RodWindow(game, player, journal, null, null, this).open();
                });
        button(
                51,
                53,
                Material.AMETHYST_SHARD,
                "<#ffc93c><b>Klaser",
                List.of("<gray>Wszystkie wersje wszystkich ryb", "<gray>i nagrody za ich zbieranie."),
                () -> {
                    sound(Sound.ITEM_BOOK_PAGE_TURN, 1.1f);
                    new KlaserWindow(game, player, journal, this).open();
                });
    }

    /** The things on the page. */
    abstract void things();

    private void turn(int to) {
        sound(Sound.ITEM_BOOK_PAGE_TURN, 1.1f);
        if (to == TREASURES) {
            game.treasures().collection(player, journal);
            return;
        }
        Window window = to == GIANTS
                ? new GiantsWindow(game, player, journal)
                : to == PLACES
                        ? new PlacesWindow(game, player, journal)
                        : new PageWindow(game, player, journal, Page.values()[to]);
        window.open();
    }
}
