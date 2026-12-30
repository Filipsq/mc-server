package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/**
 * Where the bell can bring a player: a postcard of their house and one of every island, dark where they have not been yet. The way to
 * other islands than the port is bought here once, see {@link Travel}.
 */
final class TravelWindow extends Window {

    /** Postcards in a row, each over three slots by two. */
    private static final int ROW = 3;

    private static final int WIDE = 3;
    private static final int[] TOPS = {35, 71};

    /** The colours of a place that cannot be chosen: dark if nobody knows how it looks. */
    private static final int DARK = 0x39444F;

    private static final int DIM = 0x9AA8B5;

    private static final int[] LINES = {146, 156, 166, 176};

    /** The width of the plate for words. */
    private static final double WORDS = 149;

    private final Optional<Travel.Stop> here;
    private final long mcoins;

    /** Whoever pays with mcoins is asked once more. */
    private final boolean asking;

    static TravelWindow of(LowiskoPlugin game, Player player, Journal journal) {
        return new TravelWindow(game, player, journal, game.keepsakes().here(player), Mint.has(game, player), false);
    }

    /**
     * @param here where the player stands, if it is one of the places
     * @param mcoins how many of them the player has
     */
    TravelWindow(
            LowiskoPlugin game,
            Player player,
            Journal journal,
            Optional<Travel.Stop> here,
            long mcoins,
            boolean asking) {
        super(game, player, journal);
        this.here = here;
        this.mcoins = mcoins;
        this.asking = asking && Travel.offered(journal);
    }

    @Override
    String name() {
        return "Podróże";
    }

    @Override
    String under() {
        return Travel.owned(journal) ? "Wybierz, dokąd płyniesz" : "Dzwon wraca do Portu";
    }

    @Override
    String numbers() {
        return super.numbers() + Mint.has(game, player);
    }

    @Override
    void paint(WindowArt art) {
        for (Travel.Stop stop : Travel.Stop.values()) {
            postcard(art, stop, Travel.way(journal, stop, here));
        }
        buttons().forEach(button -> button.paint(art));
        art.picture("notatka", 128, 7);
        art.text(WindowArt.Size.M, 133, 13, headline(), WindowArt.GOLD);
        Shelf.write(art, LINES, 13, words());
    }

    private static void postcard(WindowArt art, Travel.Stop stop, Travel.Way way) {
        int row = stop.ordinal() / ROW;
        double x = 7.25 + stop.ordinal() % ROW * WIDE * 18;
        double middle = x + WIDE * 9 - 0.25;
        art.picture(
                "podroz_" + stop.name().toLowerCase(Locale.ROOT),
                TOPS[row],
                x,
                switch (way) {
                    case HERE, OPEN -> WindowArt.WHITE;
                    case LOCKED -> DIM;
                    case UNKNOWN -> DARK;
                });
        switch (way) {
            case HERE -> {
                art.picture("podroz_tutaj", TOPS[row], x);
                art.text(WindowArt.Size.S, TOPS[row] + 2, x + 4, "Jesteś tu", WindowArt.GREEN);
            }
            case LOCKED -> art.picture("zamek", TOPS[row] + 10, middle - 4);
            case UNKNOWN ->
                art.middle(
                        WindowArt.Size.S,
                        TOPS[row] + 10,
                        middle,
                        stop.island == null ? "Brak domu" : "Nieodkryta",
                        WindowArt.SOFT);
            case OPEN -> {}
        }
        art.middle(
                WindowArt.Size.M,
                TOPS[row] + 27,
                middle,
                stop.label,
                way == Travel.Way.OPEN || way == Travel.Way.HERE ? WindowArt.WHITE : WindowArt.SOFT);
    }

    // ---------------------------------------------------------------- the words below

    private String headline() {
        return asking
                ? "Zapłacić " + Mint.words(Travel.MCOINS) + "?"
                : Travel.owned(journal) ? "Kliknij obrazek" : "Naucz dzwon drogi na wyspy";
    }

    private List<Shelf.Line> words() {
        String all = asking
                ? "Masz " + Market.number(mcoins) + ", zostanie Ci " + Market.number(mcoins - Travel.MCOINS)
                        + ". Podróże kupujesz raz i na zawsze."
                : Travel.owned(journal)
                        ? "Potem przytrzymaj prawy przycisk z dzwonem w ręce. Po 7 sekundach jesteś na miejscu."
                        : "Wrócisz wtedy od razu na każdą wyspę, na której już jesteś znany. Kupujesz raz i na zawsze.";
        List<Shelf.Line> lines = new ArrayList<>(Shelf.lines("", all, WindowArt.WHITE, WORDS));
        if (Travel.owned(journal)) {
            lines.addAll(Shelf.lines("", "Na morzu holownik weźmie część ryb.", WindowArt.SOFT, WORDS));
        } else if (!Travel.offered(journal)) {
            lines.addAll(Shelf.lines(
                    "", "Odkryte wyspy: " + Travel.known(journal) + " z " + Travel.ISLANDS, WindowArt.SOFT, WORDS));
        } else if (!asking) {
            lines.addAll(Shelf.lines("", "Twoje mcoiny: " + Market.number(mcoins), WindowArt.SOFT, WORDS));
        }
        return lines;
    }

    // ---------------------------------------------------------------- the buttons

    private List<Button> buttons() {
        if (Travel.owned(journal)) {
            return List.of();
        }
        if (!Travel.offered(journal)) {
            int left = Travel.ISLANDS - Travel.known(journal);
            return List.of(Button.closed(
                    Button.Place.ALL,
                    "Najpierw odkryj " + (left == 1 ? "jeszcze jedną wyspę" : "jeszcze " + left + " wyspy"),
                    List.of("Port też się liczy.", "Potem kupisz tu podróże.")));
        }
        if (asking) {
            return List.of(
                    new Button(
                            Button.Place.HALF_LEFT,
                            Button.Look.ZIELONY,
                            "Tak, płacę",
                            List.of(Mint.words(Travel.MCOINS), "Zapłacisz tylko raz."),
                            this::mcoins),
                    new Button(Button.Place.HALF_RIGHT, Button.Look.SZARY, "Nie", List.of(), () -> ask(false)));
        }
        return List.of(
                buys(
                        Button.Place.HALF_LEFT,
                        "Za",
                        Travel.SHELLS,
                        List.of("Zapłacisz tylko raz."),
                        () -> bought(Travel.buy(journal), Travel.SHELLS)),
                new Button(
                        Button.Place.HALF_RIGHT,
                        mcoins >= Travel.MCOINS ? Button.Look.ZLOTY : Button.Look.SZARY,
                        Mint.words(Travel.MCOINS),
                        List.of("Zapłacisz tylko raz.", "Masz " + Mint.words(mcoins) + "."),
                        () -> {
                            if (mcoins >= Travel.MCOINS) {
                                ask(true);
                            } else {
                                Mint.poor(player, Travel.MCOINS - mcoins);
                                sound(Sound.ENTITY_VILLAGER_NO, 1);
                            }
                        }));
    }

    private void ask(boolean sure) {
        sound(Sound.UI_BUTTON_CLICK, 1.2f);
        new TravelWindow(game, player, journal, here, mcoins, sure).open();
    }

    private void mcoins() {
        if (game.keepsakes().buy(player, journal)) {
            sound(Sound.ENTITY_PLAYER_LEVELUP, 1.4f);
        }
        of(game, player, journal).open();
    }

    // ---------------------------------------------------------------- the slots

    @Override
    void fill() {
        for (Travel.Stop stop : Travel.Stop.values()) {
            Travel.Way way = Travel.way(journal, stop, here);
            int first = 9 + stop.ordinal() / ROW * 18 + stop.ordinal() % ROW * WIDE;
            Runnable action = switch (way) {
                case OPEN -> () -> go(stop);
                case HERE -> null;
                case LOCKED, UNKNOWN -> () -> sound(Sound.ENTITY_VILLAGER_NO, 1);
            };
            for (int row = 0; row < 2; row++) {
                button(
                        first + row * 9,
                        first + row * 9 + WIDE - 1,
                        way == Travel.Way.UNKNOWN ? Material.GRAY_DYE : plain(stop),
                        "<#ffd36b><b>" + stop.name(journal),
                        List.of(tells(stop, way)),
                        action);
            }
        }
        buttons().forEach(button -> button.put(this));
    }

    private static String tells(Travel.Stop stop, Travel.Way way) {
        return switch (way) {
            case HERE -> "<#7beb80>Jesteś tu.";
            case OPEN -> Tag.click("wybierz");
            case LOCKED -> "<gray>Znasz tę wyspę, ale dzwon jeszcze nie.";
            case UNKNOWN ->
                stop.island == null
                        ? "<gray>Dom postawisz w osadzie. Portal jest na pomoście w Porcie."
                        : "<gray>Najpierw dopłyń tam swoją łódką.";
        };
    }

    private static Material plain(Travel.Stop stop) {
        return switch (stop) {
            case DOM -> Material.CAMPFIRE;
            case PORT -> Material.BELL;
            case ZATOKA -> Material.BRAIN_CORAL;
            case FIORD -> Material.PACKED_ICE;
            case WULKAN -> Material.MAGMA_BLOCK;
            case MIASTO -> Material.PRISMARINE;
        };
    }

    private void go(Travel.Stop stop) {
        sound(Sound.UI_BUTTON_CLICK, 1.2f);
        player.closeInventory();
        game.keepsakes().choose(player, journal, stop);
    }
}
