package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** The whole {@link Klaser} at a look: how many fish of every page were found in every version, and what comes next. */
final class KlaserWindow extends Window {

    /** The column of the first page; the names of the versions take the three before it. */
    private static final int COLUMN = 3;

    private static final int STEPS = 46;

    private static final int[] LINES = {59, 69, 78, 87, 96};

    private final Window before;

    KlaserWindow(LowiskoPlugin game, Player player, Journal journal, Window before) {
        super(game, player, journal);
        this.before = before;
    }

    /** "Klaser: 137 z 660". */
    static String total(Journal journal) {
        return "Klaser: " + journal.album.count() + " z " + Klaser.ALL;
    }

    @Override
    String name() {
        return "Klaser";
    }

    @Override
    String under() {
        return journal.klaser.title().orElse("Każda ryba ma pięć wersji");
    }

    @Override
    Window back() {
        return before;
    }

    @Override
    void paint(WindowArt art) {
        art.picture("tablica", 35, 7);
        for (Page page : Page.values()) {
            double x = 7.25 + (COLUMN + page.ordinal()) * 18;
            art.picture("strona_znak_" + AlbumWindow.sign(page), 37, x + 1.75);
            for (Version version : Version.values()) {
                int count = journal.album.count(page, version);
                art.middle(
                        WindowArt.Size.S,
                        LINES[version.ordinal()],
                        x + 8.75,
                        String.valueOf(count),
                        count == 0 ? 0x5D7C90 : count == page.species ? WindowArt.GOLD : WindowArt.WHITE);
            }
        }
        for (Version version : Version.values()) {
            int top = LINES[version.ordinal()];
            art.picture("klejnot", top, 11, version.colour);
            art.text(WindowArt.Size.S, top, 19, version.label, version.colour);
        }
        steps(art);
        int count = journal.album.count();
        AlbumWindow.progress(art, total(journal), count, Klaser.ALL, 0xFFC93C);
        List<String> gift = journal.klaser
                .next()
                .map(step -> gift(step, journal))
                .orElse(List.of("Masz wszystkie ryby we wszystkich wersjach."));
        for (int i = 0; i < gift.size(); i++) {
            art.text(WindowArt.Size.S, 156 + i * 10, 13, gift.get(i), i == 0 ? WindowArt.SOFT : WindowArt.GOLD);
        }
    }

    /** The next step in lines that fit the plate. */
    static List<String> gift(Klaser.Step step, Journal journal) {
        List<String> lines = new ArrayList<>();
        lines.add("Za " + step.versions + " wersji:");
        lines.addAll(WindowArt.lines(WindowArt.Size.S, step.gift(journal), 150));
        return lines;
    }

    private void steps(WindowArt art) {
        for (Klaser.Step step : Klaser.Step.values()) {
            double x = 25.25 + step.ordinal() * 18;
            boolean done = step.ordinal() < journal.klaser.steps;
            art.picture(done ? "karta_legendarna" : "karta", 107, x);
            art.middle(
                    WindowArt.Size.S,
                    113,
                    x + 8.75,
                    String.valueOf(step.versions),
                    done ? WindowArt.GOLD : WindowArt.SOFT);
        }
    }

    @Override
    void fill() {
        for (Page page : Page.values()) {
            int column = COLUMN + page.ordinal();
            List<String> lore = List.of(
                    "<gray>Wersje: <white>" + journal.album.count(page) + " z "
                            + page.species * Version.values().length,
                    "<yellow>Kliknij, żeby otworzyć tę stronę.");
            for (int row = 1; row <= 4; row++) {
                put(
                        row * 9 + column,
                        icon("gui/blank", Material.PAPER, String.format("<#%06x><b>%s", page.colour, page.label), lore),
                        () -> {
                            sound(Sound.ITEM_BOOK_PAGE_TURN, 1.1f);
                            new PageWindow(game, player, journal, page).open();
                        });
            }
        }
        for (Klaser.Step step : Klaser.Step.values()) {
            boolean done = step.ordinal() < journal.klaser.steps;
            put(
                    STEPS + step.ordinal(),
                    icon(
                            "gui/blank",
                            Material.SUNFLOWER,
                            "<#ffc93c><b>Nagroda za " + step.versions + " wersji",
                            "<white>" + step.gift(journal),
                            done ? "<#6beb6b>✔ Odebrane" : "<gray>Przychodzi sama, gdy uzbierasz."),
                    null);
        }
    }
}
