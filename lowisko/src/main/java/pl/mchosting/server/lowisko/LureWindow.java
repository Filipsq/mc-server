package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** The six baits from bread to the best one, bought one after another. What hangs on the hook never runs out. */
final class LureWindow extends TackleWindow {

    private final Lure chosen;

    /** @param wanted the bait to look at, or null for the one that can be bought next, and away from the shop for the one on the hook */
    LureWindow(LowiskoPlugin game, Player player, Journal journal, Counter counter, Lure wanted) {
        super(game, player, journal, counter, Tab.PRZYNETA);
        this.chosen =
                wanted != null ? wanted : counter.sells() ? journal.lure.next().orElse(journal.lure) : journal.lure;
    }

    /** Whether it is the one that can be bought now. */
    private boolean next() {
        return journal.lure.next().filter(chosen::equals).isPresent();
    }

    @Override
    void page(WindowArt art) {
        Lure now = journal.lure;
        plate(art, chosen.label, chosen.colour);
        Shelf.trait(art, 50, "Szybkość", chosen.speed, now.speed, Lure.PACZEK.speed);
        Shelf.trait(art, 59, "Szczęście", chosen.luck, now.luck, Lure.PACZEK.luck);
        Shelf.trait(art, 69, "Duże ryby", chosen.heft, now.heft, Lure.PACZEK.heft);
        row(
                art,
                78,
                "Poziom",
                chosen.ordinal() + " z " + Lure.PACZEK.ordinal(),
                chosen == now ? WindowArt.GOLD : WindowArt.WHITE);
        words(art, "", chosen.words);
        header(art, "Na haczyku: " + now.label, "");
        for (Lure lure : Lure.values()) {
            Shelf.low(art, lure.ordinal(), lure == chosen, mark(lure));
        }
        List<String> notes = notes(journal);
        int[] tops = {166, 176, 184};
        for (int i = 0; i < notes.size(); i++) {
            art.text(WindowArt.Size.S, tops[i], 13, notes.get(i), i == 0 ? WindowArt.WHITE : WindowArt.SOFT);
        }
    }

    private Shelf.Mark mark(Lure lure) {
        if (lure == journal.lure) {
            return Shelf.Mark.USED;
        }
        return lure.compareTo(journal.lure) < 0
                ? Shelf.Mark.OWNED
                : journal.lure.next().filter(lure::equals).isPresent() ? Shelf.Mark.NEXT : Shelf.Mark.LOCKED;
    }

    /** Below the baits: how it works, and the fresh bait that the fisherman gives away. */
    static List<String> notes(Journal journal) {
        return List.of(
                "Przynęta wisi na haczyku i się nie kończy.",
                journal.bait > 0
                        ? "Prezent od rybaka: jeszcze " + journal.bait + " "
                                + Words.form(journal.bait, "branie", "brania", "brań") + "."
                        : "Prezent od rybaka: codziennie nowy.",
                "Z nim rzadkie ryby biorą częściej.");
    }

    @Override
    List<Button> buttons() {
        return List.of(main());
    }

    private Button main() {
        Button.Place place = Button.Place.ALL;
        if (chosen == journal.lure) {
            return Button.closed(place, "Na haczyku", List.of());
        }
        if (chosen.compareTo(journal.lure) < 0) {
            return Button.closed(place, "Masz lepszą", List.of());
        }
        if (!next()) {
            // They come one after another: a click shows the one that can be bought.
            Lure first = journal.lure.next().orElseThrow();
            return new Button(
                    place,
                    Button.Look.SZARY,
                    "Najpierw: " + first.label,
                    List.of("Cena tej: " + Words.shells(chosen.price)),
                    () -> look(first));
        }
        if (!counter.sells()) {
            return Button.closed(place, ELSEWHERE, List.of("Cena: " + Words.shells(chosen.price)));
        }
        return buys(place, "Kup", chosen.price, List.of(), this::buy);
    }

    @Override
    void things() {
        for (Lure lure : Lure.values()) {
            low(
                    lure.ordinal(),
                    icon("lowisko/mala_przyneta_" + lure.id(), Material.BREAD, lure.coloured(), lore(lure)),
                    () -> look(lure));
        }
        niche(icon("lowisko/duza_przyneta_" + chosen.id(), Material.BREAD, chosen.coloured(), lore(chosen)), null);
    }

    private void look(Lure lure) {
        sound(Sound.UI_BUTTON_CLICK, 1.2f);
        new LureWindow(game, player, journal, counter, lure).open();
    }

    private void buy() {
        Shop.Answer answer = Shop.buy(journal, chosen);
        if (answer == Shop.Answer.DONE) {
            game.cheers().say(player, chosen.coloured(), "<white>Nowa przynęta na haczyku!", 50, Cheers.Size.BIG);
        }
        bought(answer, chosen.price);
    }

    private List<String> lore(Lure lure) {
        List<String> lore = new ArrayList<>(gives(lure));
        lore.add(
                lure == journal.lure
                        ? "<#ffc93c>★ Na haczyku"
                        : lure.compareTo(journal.lure) < 0
                                ? "<#6beb6b>✔ Już była"
                                : "<#ffc93c>" + Words.shells(lure.price));
        return lore;
    }

    /** What a bait does, in two lines at most. */
    static List<String> gives(Lure lure) {
        if (lure == Lure.CHLEB) {
            return List.of("<gray>Zwykła przynęta, nic nie dodaje.");
        }
        return List.of(
                "<gray>Szybkość <white>+" + lure.speed + "%</white>  Szczęście <white>+" + lure.luck + "%",
                "<gray>Duże ryby <white>+" + lure.heft + "%");
    }
}
