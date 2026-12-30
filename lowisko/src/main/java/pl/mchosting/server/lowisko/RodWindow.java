package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** All twenty rods. One of them is shown big, with what it can do or with its trials, see {@link Mastery}. */
final class RodWindow extends TackleWindow {

    private final Rod chosen;

    /** The trials of the rod stand where its picture and its numbers are. */
    private final boolean trials;

    /** @param wanted the rod to look at, or null for the one the player most likely came for */
    RodWindow(LowiskoPlugin game, Player player, Journal journal, Counter counter, Rod wanted, boolean trials) {
        super(game, player, journal, counter, Tab.WEDKI);
        this.chosen =
                wanted != null ? wanted : counter.sells() ? Goals.rod(journal).orElse(journal.rod) : journal.rod;
        this.trials = trials && tried();
    }

    private RodWindow with(Rod rod, boolean board) {
        return new RodWindow(game, player, journal, counter, rod, board);
    }

    private boolean mine() {
        return journal.rods.contains(chosen);
    }

    /** Whether there is a board with trials for it. */
    private boolean tried() {
        return mine() && Mastery.counts(chosen);
    }

    @Override
    void page(WindowArt art) {
        if (trials) {
            board(art);
        } else {
            numbers(art);
        }
        header(art, count(journal), "W ręce: " + RodShelf.brief(journal.rod));
        for (Rod rod : Rod.values()) {
            Shelf.low(art, RodShelf.place(rod), rod == chosen, RodShelf.mark(journal, rod));
        }
        RodShelf.Note note = RodShelf.note(journal, chosen);
        art.text(WindowArt.Size.S, 176, 65, note.first(), WindowArt.WHITE);
        art.text(WindowArt.Size.S, 184, 65, note.second(), note.colour());
    }

    static String count(Journal journal) {
        return "Wędki: " + journal.rods.size() + " z " + Rod.values().length;
    }

    private void numbers(WindowArt art) {
        plate(art, RodShelf.brief(chosen), chosen.island.colour);
        Rod now = journal.rod;
        Shelf.trait(art, 50, "Szybkość", chosen.speed, now.speed, 65);
        Shelf.trait(art, 59, "Szczęście", chosen.luck, now.luck, 60);
        Shelf.trait(art, 69, "Kontrola", chosen.control, now.control, 45);
        row(art, 78, "Udźwig", RodShelf.carries(chosen), Shelf.than(chosen.carries, now.carries));
        if (chosen.power == Power.BRAK) {
            words(art, "", "Zwykła wędka. Bez mocy, ale ryby i tak biorą.");
        } else {
            words(art, chosen.power.label + ".", chosen.power.words);
        }
    }

    /** The three trials of a rod, where they count and what they bring. */
    private void board(WindowArt art) {
        Mastery mastery = journal.mastery;
        art.picture("tablica", 35, 7);
        art.text(
                WindowArt.Size.M,
                39,
                13,
                (mastery.mastered(chosen) ? "Mistrzowska: " : "Zadania: ") + RodShelf.brief(chosen),
                WindowArt.GOLD);
        int[] tops = {54, 64, 74};
        List<Mastery.Line> lines = mastery.lines(chosen);
        for (int i = 0; i < tops.length; i++) {
            Mastery.Line line = lines.get(i);
            int colour = line.full() ? WindowArt.GREEN : WindowArt.WHITE;
            art.text(WindowArt.Size.S, tops[i], 13, line.words(), colour);
            art.right(WindowArt.Size.S, tops[i], 163, line.done() + " z " + line.need(), colour);
        }
        art.text(WindowArt.Size.S, 87, 13, hint(), WindowArt.SOFT);
        art.text(
                WindowArt.Size.S,
                96,
                13,
                mastery.mastered(chosen)
                        ? "Mistrzowskie wędki: " + mastery.mastered() + " z "
                                + Mastery.rods().size()
                        : "Nagroda: " + Words.shells(Mastery.pays(chosen)),
                WindowArt.GOLD);
    }

    private String hint() {
        if (!journal.mastery.mastered(chosen)) {
            return Mastery.where(chosen);
        }
        if (journal.mastery.gilded(chosen)) {
            return "Złoto widzą wszyscy. Możesz je zdjąć.";
        }
        return chosen == journal.rod
                ? "Złoto niczego nie ułatwia, tylko błyszczy."
                : "Weź ją do ręki, żeby ją pozłocić.";
    }

    @Override
    List<Button> buttons() {
        List<Button> buttons = new ArrayList<>();
        if (tried()) {
            buttons.add(new Button(
                    Button.Place.LEFT,
                    Button.Look.NIEBIESKI,
                    trials ? "Wędka" : "Zadania",
                    List.of(trials ? "Zobacz, co daje ta wędka." : "Zrób je i dostań nagrodę."),
                    () -> {
                        sound(Sound.UI_BUTTON_CLICK, 1.2f);
                        with(chosen, !trials).open();
                    }));
        }
        buttons.add(main(tried() ? Button.Place.RIGHT : Button.Place.ALL));
        return buttons;
    }

    /** The big one: buys the rod, takes it into the hand or covers it with gold. */
    private Button main(Button.Place place) {
        if (mine()) {
            if (chosen != journal.rod) {
                return new Button(place, Button.Look.NIEBIESKI, "Weź do ręki", List.of(), this::take);
            }
            return journal.mastery.mastered(chosen) ? gold(place) : Button.closed(place, "W ręce", List.of());
        }
        if (RodShelf.given(chosen)) {
            return Button.closed(place, "Do zdobycia", List.of(RodShelf.way(journal, chosen)));
        }
        if (!RodShelf.sold(journal, chosen)) {
            return Button.closed(
                    place,
                    "Dopłyń: " + chosen.island.label,
                    List.of("Kupisz ją, gdy odkryjesz tę wyspę.", "Cena: " + Words.shells(chosen.price)));
        }
        if (!counter.sells()) {
            return Button.closed(place, ELSEWHERE, List.of("Cena: " + Words.shells(chosen.price)));
        }
        return buys(place, "Kup", chosen.price, List.of(), this::buy);
    }

    private Button gold(Button.Place place) {
        if (journal.mastery.gilded(chosen)) {
            String word = journal.mastery.shines(chosen) ? "Zdejmij złoto" : "Załóż złoto";
            return new Button(place, Button.Look.NIEBIESKI, word, List.of(), this::gild);
        }
        return buys(
                place, "Pozłoć", Mastery.price(chosen), List.of("Złota wędka błyszczy dla wszystkich."), this::gild);
    }

    @Override
    void things() {
        Arrays.stream(Rod.values()).forEach(rod -> {
            low(
                    RodShelf.place(rod),
                    icon(
                            "lowisko/" + gold(rod) + "mala_wedka_" + rod.id(),
                            Material.FISHING_ROD,
                            title(rod),
                            lore(rod)),
                    () -> {
                        sound(Sound.UI_BUTTON_CLICK, 1.2f);
                        with(rod, false).open();
                    });
        });
        if (!trials) {
            niche(
                    icon(
                            "lowisko/" + gold(chosen) + "duza_wedka_" + chosen.id(),
                            Material.FISHING_ROD,
                            title(chosen),
                            lore(chosen)),
                    null);
        }
    }

    private String gold(Rod rod) {
        return journal.mastery.shines(rod) ? "zlota_" : "";
    }

    private void take() {
        journal.rod = chosen;
        game.save(player);
        sound(Sound.ITEM_ARMOR_EQUIP_LEATHER, 1.2f);
        with(chosen, trials).open();
    }

    /** Buys the gold, or takes it off and puts it on again. */
    private void gild() {
        if (journal.mastery.gilded(chosen)) {
            journal.mastery.turn(chosen);
            game.save(player);
            sound(Sound.ITEM_ARMOR_EQUIP_GOLD, 1.2f);
            with(chosen, trials).open();
            return;
        }
        Shop.Answer answer = Mastery.gild(journal, chosen);
        if (answer == Shop.Answer.DONE) {
            game.cheers()
                    .say(
                            player,
                            "<#ffc93c><b>Złota wędka!",
                            Tackle.coloured(chosen) + " <white>błyszczy dla wszystkich",
                            70,
                            Cheers.Size.GOLD);
        }
        bought(answer, Mastery.price(chosen));
    }

    private void buy() {
        Shop.Answer answer = Shop.buy(journal, chosen);
        if (answer == Shop.Answer.DONE) {
            game.cheers()
                    .say(
                            player,
                            String.format("<#%06x><b>%s", chosen.island.colour, chosen.label),
                            "<white>Nowa wędka!",
                            50,
                            Cheers.Size.BIG);
        }
        bought(answer, chosen.price);
    }

    private String title(Rod rod) {
        return (journal.mastery.mastered(rod) ? Tackle.STAR : "")
                + String.format("<#%06x><b>%s", rod.island.colour, rod.label);
    }

    private List<String> lore(Rod rod) {
        List<String> lore = new ArrayList<>(RodShelf.traits(rod));
        if (rod.power != Power.BRAK) {
            lore.add("<#ffc93c>" + rod.power.label);
            lore.addAll(wrapped("<gray>", rod.power.words));
        }
        if (journal.rods.contains(rod)) {
            lore.add(rod == journal.rod ? "<#ffc93c>★ W ręce" : "<#6beb6b>✔ Masz ją");
        } else if (RodShelf.given(rod)) {
            lore.add("<#ffc93c>" + RodShelf.way(journal, rod));
        } else {
            lore.add("<#ffc93c>" + Words.shells(rod.price));
            if (!RodShelf.sold(journal, rod)) {
                lore.add("<#ff9a8a>Najpierw dopłyń: <white>" + rod.island.label);
            }
        }
        return lore;
    }
}
