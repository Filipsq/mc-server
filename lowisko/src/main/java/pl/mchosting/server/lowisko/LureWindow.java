package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** The six baits of the angler's shop from bread to the best one, bought one after another. */
final class LureWindow extends Window {

    private static final int FIRST = 9;

    /** The columns of the baits: three to the left and three to the right of the middle. */
    private static final int[] COLUMNS = {1, 2, 3, 5, 6, 7};

    /** Slots of the big picture; it hangs in the middle one. */
    private static final int[] BIG = {18, 19, 20, 27, 28, 29, 36, 37, 38};

    private static final int MIDDLE = 28;

    private final Window before;
    private final Lure chosen;

    /** @param wanted the bait to look at, or null for the one that can be bought next */
    LureWindow(LowiskoPlugin game, Player player, Journal journal, Lure wanted, Window before) {
        super(game, player, journal);
        this.before = before;
        this.chosen = wanted != null ? wanted : journal.lure.next().orElse(journal.lure);
    }

    @Override
    Window back() {
        return before;
    }

    @Override
    String name() {
        return "Przynęta";
    }

    @Override
    String under() {
        return "Nigdy się nie kończy";
    }

    @Override
    void paint(WindowArt art) {
        for (int i = 0; i < 9; i++) {
            art.picture("pusta", 35, 7.25 + i * 18);
        }
        for (Lure lure : Lure.values()) {
            double x = 7.25 + COLUMNS[lure.ordinal()] * 18;
            RodWindow.card(art, x, lure == chosen, lure == journal.lure, lure.compareTo(journal.lure) <= 0);
        }
        art.picture("nisza", 54, 7).picture("opis", 54, 63);
        art.text(WindowArt.Size.M, 58, 68, chosen.label, chosen.colour);
        Lure now = journal.lure;
        RodWindow.trait(art, 69, "Szybkość", chosen.speed, now.speed, Lure.PACZEK.speed);
        RodWindow.trait(art, 78, "Szczęście", chosen.luck, now.luck, Lure.PACZEK.luck);
        RodWindow.trait(art, 87, "Duże ryby", chosen.heft, now.heft, Lure.PACZEK.heft);
        art.text(WindowArt.Size.S, 96, 68, "Poziom", WindowArt.SOFT);
        art.right(
                WindowArt.Size.S,
                96,
                165,
                chosen.ordinal() + " z " + Lure.PACZEK.ordinal(),
                chosen == now ? WindowArt.GOLD : WindowArt.WHITE);
        boolean next = now.next().filter(chosen::equals).isPresent();
        boolean rich = journal.purse.minus(chosen.price).isPresent();
        art.picture(next ? rich ? "guzik_zielony" : "guzik_szary" : "guzik_szary", 107, 79);
        if (next) {
            RodWindow.price(art, 124, "Kup", chosen.price, rich);
        } else {
            art.middle(WindowArt.Size.M, 113, 124, word(), WindowArt.WHITE);
        }
        art.picture("pol_niebieski", 107, 25);
        art.middle(WindowArt.Size.M, 113, 51.5, "Zanęta", WindowArt.WHITE);
        art.picture("notatka", 128, 7);
        art.text(WindowArt.Size.M, 133, 13, "Na haczyku: " + now.label, WindowArt.GOLD);
        int[] tops = {146, 156, 166};
        List<String> lines = WindowArt.lines(WindowArt.Size.S, chosen.words, 150);
        for (int i = 0; i < Math.min(tops.length, lines.size()); i++) {
            art.text(WindowArt.Size.S, tops[i], 13, lines.get(i), WindowArt.WHITE);
        }
        if (journal.lure.next().filter(chosen::equals).isPresent()) {
            missing(art, 166, chosen.price);
        }
        art.text(WindowArt.Size.S, 176, 13, note(), WindowArt.SOFT);
    }

    /** On the button of a bait that is not the next one. */
    private String word() {
        return chosen == journal.lure
                ? "Na haczyku"
                : chosen.compareTo(journal.lure) < 0 ? "Masz lepszą" : "Najpierw tańsza";
    }

    private String note() {
        return chosen.compareTo(journal.lure) > 0
                ? "Zielone: lepsza niż ta na haczyku."
                : journal.lure.next().isEmpty() ? "Lepszej nie ma na całym morzu." : "Następna obok jest lepsza.";
    }

    @Override
    void fill() {
        button(
                46,
                48,
                Material.WHEAT,
                "<#ffd36b><b>Zanęta",
                List.of("<gray>Przynęta wisi na haczyku.", "<gray>Zanętę rzuca się na wodę."),
                () -> {
                    sound(Sound.UI_BUTTON_CLICK, 1.2f);
                    new GroundbaitWindow(game, player, journal, null, null, this).open();
                });
        for (Lure lure : Lure.values()) {
            put(
                    FIRST + COLUMNS[lure.ordinal()],
                    icon("lowisko/mala_przyneta_" + lure.id(), Material.BREAD, lure.coloured(), lore(lure)),
                    () -> look(lure));
        }
        for (int slot : BIG) {
            if (slot == MIDDLE || pictures) {
                put(
                        slot,
                        icon(
                                slot == MIDDLE ? "lowisko/duza_przyneta_" + chosen.id() : "gui/blank",
                                Material.BREAD,
                                chosen.coloured(),
                                lore(chosen)),
                        null);
            }
        }
        boolean next = journal.lure.next().filter(chosen::equals).isPresent();
        button(
                49,
                53,
                next ? Material.EMERALD : Material.GRAY_DYE,
                next ? "<#6beb6b><b>Kup za " + Words.shells(chosen.price) : "<gray><b>" + word(),
                List.of(),
                this::press);
    }

    private void look(Lure lure) {
        sound(Sound.UI_BUTTON_CLICK, 1.2f);
        new LureWindow(game, player, journal, lure, before).open();
    }

    private void press() {
        if (chosen.compareTo(journal.lure) > 0
                && journal.lure.next().filter(chosen::equals).isEmpty()) {
            // They come one after another: shows the one that can be bought.
            look(journal.lure.next().orElseThrow());
            return;
        }
        Shop.Answer answer = Shop.buy(journal, chosen);
        if (answer == Shop.Answer.DONE) {
            game.cheers().say(player, chosen.coloured(), "<white>Nowa przynęta na haczyku!", 50, Cheers.Size.BIG);
        }
        bought(answer, chosen.price);
    }

    private List<String> lore(Lure lure) {
        List<String> lore = new ArrayList<>();
        lore.add("<gray>Szybkość <white>+" + lure.speed + "%</white>  Szczęście <white>+" + lure.luck + "%");
        lore.add("<gray>Duże ryby <white>+" + lure.heft + "%");
        lore.add(
                lure == journal.lure
                        ? "<#ffc93c>★ Na haczyku"
                        : lure.compareTo(journal.lure) < 0
                                ? "<#6beb6b>✔ Już była"
                                : "<#ffc93c>" + Words.shells(lure.price));
        return lore;
    }
}
