package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/**
 * A free plot, opened by a click at the sign in front of it: the first house is bought for this place, or the one the player has comes
 * along. The map shows where in the settlement it is.
 */
final class PlotWindow extends Window {

    private final Plot plot;
    private final Set<UUID> friends;

    PlotWindow(LowiskoPlugin game, Player player, Journal journal, Plot plot) {
        super(game, player, journal);
        this.plot = plot;
        this.friends = game.homes().friends(player);
    }

    @Override
    String name() {
        return "Działka nr " + plot.label();
    }

    @Override
    String under() {
        return "Wolna, może być Twoja";
    }

    /** Whether the player has a house that would come along. */
    private boolean moves() {
        return journal.home.stage > 0;
    }

    private long price() {
        return moves() ? 0 : Course.price(journal, Stage.of(1));
    }

    /** Whether the big button does something. */
    private boolean free() {
        return moves() ? game.homes().rests(player) == 0 : enough(price());
    }

    @Override
    void paint(WindowArt art) {
        boolean open = free();
        art.picture(open ? "blok_zielony" : "blok_szary", 35, 7.25);
        art.middle(WindowArt.Size.L, 40, 43, moves() ? "Przenieś" : "Kup dom", WindowArt.WHITE);
        if (moves()) {
            int rest = game.homes().rests(player);
            art.middle(WindowArt.Size.L, 56, 43, rest == 0 ? "dom tutaj" : "za " + time(rest), 0xFFF3B0);
        } else if (price() == 0) {
            art.middle(WindowArt.Size.L, 56, 43, "za darmo", 0xFFF3B0);
        } else {
            String price = Market.number(price());
            double width = WindowArt.width(WindowArt.Size.L, price) + 13;
            art.picture("muszelka", 55, 43 - width / 2);
            art.text(WindowArt.Size.L, 56, 43 - width / 2 + 13, price, open ? 0xFFF3B0 : 0xBFCBD6);
        }
        PlotMap.paint(
                art,
                plot.settlement(),
                plot.number(),
                other -> PlotMap.look(game.homes().on(other).map(host -> host.id), player.getUniqueId(), friends));
        beside(art);
        art.picture("pol_niebieski", 107, 25);
        art.middle(WindowArt.Size.S, 113, 51.5, "Inne wolne", WindowArt.WHITE);
        art.picture("notatka", 128, 7);
        art.text(
                WindowArt.Size.M,
                133,
                13,
                moves() ? "Przeprowadzka jest za darmo" : "Zamieszkaj właśnie tutaj",
                WindowArt.GOLD);
        art.text(WindowArt.Size.S, 146, 13, boat(plot), WindowArt.WHITE);
        art.text(WindowArt.Size.S, 156, 13, market(plot), WindowArt.WHITE);
        art.text(
                WindowArt.Size.S,
                166,
                13,
                moves() ? "Ryby i skarby pojadą razem z domem" : "Dom stoi tu na stałe, nawet bez Ciebie",
                WindowArt.WHITE);
        long missing = price() - journal.purse.shells();
        art.text(
                WindowArt.Size.S,
                176,
                13,
                missing > 0
                        ? "Brakuje " + Words.lacking(missing) + "."
                        : open ? "Kliknij zielony przycisk." : "Budowniczowie jeszcze odpoczywają.",
                missing > 0 || !open ? WindowArt.SOFT : WindowArt.GREEN);
    }

    /** Who would live next door. */
    private void beside(WindowArt art) {
        art.picture("blok_opis", 71, 7.25);
        List<String> names = neighbours(plot).stream()
                .flatMap(other -> game.homes().on(other).stream())
                .filter(host -> !host.id.equals(player.getUniqueId()))
                .map(host -> WindowArt.cut(WindowArt.Size.S, host.name, 60))
                .toList();
        art.text(WindowArt.Size.S, 78, 13, names.isEmpty() ? "Obok jeszcze" : "Obok mieszka:", WindowArt.SOFT);
        if (names.isEmpty()) {
            art.text(WindowArt.Size.S, 87, 13, "nikogo nie ma", WindowArt.SOFT);
        }
        for (int i = 0; i < names.size(); i++) {
            art.text(WindowArt.Size.S, 87 + i * 9, 13, names.get(i), WindowArt.WHITE);
        }
    }

    /** The plots right beside this one, two at most. */
    static List<Plot> neighbours(Plot plot) {
        return IntStream.range(0, Plot.PLACES)
                .mapToObj(place -> new Plot(plot.settlement() * Plot.PLACES + place))
                .filter(plot::beside)
                .toList();
    }

    /** Where the boat lies for whoever lives there. */
    static String boat(Plot plot) {
        return plot.firstRow()
                ? "Łódka: w przystani, " + steps(plot.shore()) + " stąd"
                : "Łódka: tuż za domem, na własnym torze";
    }

    static String market(Plot plot) {
        return "Na rynek: " + steps(plot.market());
    }

    private static String steps(int blocks) {
        return blocks + " " + Words.form(blocks, "kratka", "kratki", "kratek");
    }

    private static String time(int seconds) {
        return seconds > 60 ? (seconds + 59) / 60 + " min" : seconds + " s";
    }

    @Override
    void fill() {
        boolean open = free();
        String words = moves() ? "Przenieś dom tutaj" : "Kup dom tutaj";
        for (int row = 0; row < 2; row++) {
            button(
                    9 + row * 9,
                    12 + row * 9,
                    Material.EMERALD,
                    (open ? "<#6beb6b><b>" : "<gray><b>") + words,
                    List.of(moves() ? "<gray>Rybki i skarby pojadą razem z nim." : "<gray>Urośnie na Twoich oczach."),
                    this::choose);
        }
        button(46, 48, Material.OAK_SIGN, "<#8fe9ff><b>Inne wolne działki", List.of("<gray>Lista całej osady."), () -> {
            sound(Sound.UI_BUTTON_CLICK, 1.2f);
            new PlotsWindow(game, player, journal, plot.settlement(), 0).open();
        });
    }

    private void choose() {
        long price = price();
        if (journal.purse.shells() < price) {
            bought(Shop.Answer.POOR, price);
            return;
        }
        if (!free()) {
            sound(Sound.ENTITY_VILLAGER_NO, 1);
            return;
        }
        sound(Sound.ENTITY_PLAYER_LEVELUP, 1.2f);
        // It grows now, and nobody should miss that behind a window.
        player.closeInventory();
        game.homes().choose(player, journal, plot);
    }
}
