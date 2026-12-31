package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * What a thing in the {@link Locker} of a player looks like and says. Two equal ones look the same, so nothing has to be sent again.
 *
 * @param model below {@code lowisko/} in the pack; empty for something that looks as in every other game
 * @param tints what the parts of the model with a colour of their own are painted in
 * @param count the number on it; 1 shows none
 * @param shines whether something new waits behind it
 */
record Tag(String model, List<Integer> tints, String name, List<String> lore, int count, boolean shines) {

    /** What helps a player most, in the words over the statistics; all of it is in the {@link StatWindow}. */
    static final List<Stat> MAIN = List.of(Stat.SZCZESCIE, Stat.BRANIE, Stat.WAGA, Stat.SILA, Stat.PREDKOSC, Stat.CENA);

    private static final String GOLD = "<#ffd36b><b>";

    /** Things of the same kind that are told one by one. */
    private static final int TOLD = 2;

    private Tag(String model, String name, List<String> lore) {
        this(model, List.of(), name, List.copyOf(lore), 1, false);
    }

    private Tag tinted(List<Integer> colours) {
        return new Tag(model, List.copyOf(colours), name, lore, count, shines);
    }

    private Tag counted(int number, boolean glows) {
        return new Tag(model, tints, name, lore, number, glows);
    }

    /** What lies there for a player now; empty if there is nothing for them. */
    static Optional<Tag> of(Journal journal, Locker place) {
        return switch (place) {
            case BAG -> Optional.of(bag(journal));
            case ROD -> Optional.of(rod(journal));
            case BOAT -> Optional.of(boat(journal));
            case ALBUM -> Optional.of(album(journal));
            case TREE -> Optional.of(tree(journal));
            case TRAVEL -> Travel.tag(journal);
            case CLOTHES -> Optional.of(clothes());
            case SHOP -> Optional.of(shop());
            case LURE -> Optional.of(lure(journal));
            case GROUNDBAIT -> Optional.of(groundbait(journal));
            case TROPHY -> Optional.of(trophy(journal));
            case ANIMAL -> Optional.of(animal(journal));
            case NEXT_ROD -> nextRod(journal);
            case NEXT_BOAT -> nextBoat(journal);
            case STATS -> Optional.of(stats(journal));
        };
    }

    static Tag plain(String model, String name, List<String> lore) {
        return new Tag(model, name, lore);
    }

    /** The last line of everything that leads somewhere. */
    static String click(String words) {
        return "<yellow>Kliknij<white>: " + words;
    }

    private static Tag bag(Journal journal) {
        long worth =
                journal.net.stream().mapToLong(fish -> Shop.pays(journal, fish)).sum();
        List<String> lore = new ArrayList<>();
        lore.add("<gray>Ryby: <white>" + journal.net.size() + " z " + journal.room());
        lore.add("<gray>W plecaku <white>" + journal.bag.fish + "<gray>, w łódce <white>" + journal.hold(journal.boat));
        if (worth > 0) {
            lore.add("<gray>Razem warte <#ffc93c>" + Words.shells(worth));
        }
        lore.add(
                journal.full()
                        ? "<#ff8f7a>Pełno! Popłyń na wyspę do rybaka."
                        : "<gray>Ryby sprzedasz rybakowi na wyspie.");
        lore.add(click("wszystkie Twoje ryby"));
        return new Tag("plecak_" + journal.bag.id(), GOLD + journal.bag.label, lore);
    }

    /** Stands for the fish that have no place of their own. */
    static Tag rest(int count) {
        return new Tag(
                        "plecak_" + Bag.WIADRO.id(),
                        "<white>I jeszcze " + Words.fish(count),
                        List.of(click("wszystkie Twoje ryby")))
                .counted(count, false);
    }

    // ---------------------------------------------------------------- in use

    private static Tag rod(Journal journal) {
        Rod rod = journal.rod;
        List<String> lore = new ArrayList<>(RodShelf.traits(rod));
        if (rod.power != Power.BRAK) {
            lore.add("<#ffc93c>" + rod.power.label);
            lore.addAll(Window.wrapped("<gray>", rod.power.words));
        }
        lore.add("<gray>Twoje wędki: <white>" + journal.rods.size() + " z " + Rod.values().length);
        lore.add(click("zmień wędkę"));
        return new Tag(
                (journal.mastery.shines(rod) ? "zlota_" : "") + "mala_wedka_" + rod.id(),
                (journal.mastery.mastered(rod) ? Tackle.STAR : "") + Tackle.coloured(rod),
                lore);
    }

    private static Tag boat(Journal journal) {
        Boat boat = journal.boat;
        List<String> lore = new ArrayList<>(specs(journal, boat));
        lore.add("<gray>Twoje łódki: <white>" + journal.boats.size() + " z " + Boat.values().length);
        lore.add(click("zmień łódkę"));
        return new Tag("mala_lodz_" + boat.id(), GOLD + boat.label, lore).tinted(journal.paintwork.colours(boat));
    }

    /** What a boat can do, and how much more or less that is than now. */
    private static List<String> specs(Journal journal, Boat boat) {
        return Specs.rows(journal, boat).stream()
                .map(row -> "<gray>" + row.label() + " <white>" + row.value()
                        + (row.more().isEmpty() ? "" : String.format(" <#%06x>%s", row.colour(), row.more())))
                .toList();
    }

    private static Tag lure(Journal journal) {
        Lure lure = journal.lure;
        List<String> lore = new ArrayList<>(LureWindow.gives(lure));
        lore.add("<gray>Wisi na haczyku i się nie kończy.");
        lure.next()
                .ifPresentOrElse(
                        next -> {
                            lore.add("<gray>Następna: " + next.coloured());
                            lore.add("<gray>Cena: <#ffc93c>" + Words.shells(next.price) + "<gray>, u wędkarza");
                        },
                        () -> lore.add("<#ffc93c>Lepszej nie ma w całym morzu!"));
        lore.add(click("wszystkie przynęty"));
        return new Tag("mala_przyneta_" + lure.id(), lure.coloured(), lore);
    }

    private static Tag groundbait(Journal journal) {
        Pantry pantry = journal.pantry;
        Groundbait kind = pantry.chosen;
        int left = pantry.left(kind);
        List<String> lore = new ArrayList<>();
        lore.add(Groundbaits.works(kind));
        lore.add(
                kind.calms()
                        ? "<gray>Rzucasz na wodę i łowisz w kółku."
                        : "<gray>Rzucasz na wodę, a ryby biorą lepiej.");
        lore.add(
                left > 0
                        ? "<gray>Masz <white>" + GroundbaitWindow.portions(left) + "<gray>, czeka na pasku."
                        : "<gray>Teraz nie masz żadnej. Kupisz u wędkarza.");
        lore.add(click("wszystkie zanęty"));
        return new Tag("mala_zaneta_" + kind.id(), kind.coloured(), lore).counted(Math.max(1, left), false);
    }

    // ---------------------------------------------------------------- on the boat

    private static Tag trophy(Journal journal) {
        List<Trophies.Hung> hung = journal.trophies.hung(journal.boat);
        List<String> lore = new ArrayList<>();
        if (hung.isEmpty()) {
            lore.add(
                    journal.trophies.kinds() == 0
                            ? "<gray>Jeszcze żadnego nie masz."
                            : "<gray>Na tej łódce żadne nie wisi.");
            lore.add("<gray>Dają je wielkie ryby i czaszki z dna.");
            lore.add(click("wszystkie trofea"));
            return new Tag("cien_trofeum_" + Trophy.SUM_OLBRZYM.id(), GOLD + "Trofeum", lore);
        }
        Trophies.Hung first = hung.getFirst();
        Grade grade = first.grade();
        first.trophy().boons.forEach(boon -> lore.add(gives(boon.stat(), boon.value(grade))));
        lore.add("<gray>Wisi na Twojej łódce.");
        others(
                "Obok wisi: ",
                "Obok wiszą: ",
                hung.stream().map(one -> one.trophy().label).toList(),
                lore);
        lore.add(click("wszystkie trofea"));
        return new Tag(
                        "mala_trofeum_" + first.trophy().id(),
                        String.format("<#%06x><b>%s", grade.colour, first.trophy().label),
                        lore)
                .tinted(List.of(grade.rim, grade.board));
    }

    private static Tag animal(Journal journal) {
        List<Animal> aboard = journal.companions.aboard(journal.boat);
        List<String> lore = new ArrayList<>();
        if (aboard.isEmpty()) {
            lore.add(
                    journal.companions.kinds() == 0
                            ? "<gray>Jeszcze żadnego nie masz."
                            : "<gray>Na tej łódce żaden nie płynie.");
            lore.add("<gray>Wołają na wyspach i chcą jednej ryby.");
            lore.add(click("wszystkie zwierzaki"));
            return new Tag("cien_zwierz_" + Animal.KOTEK.id(), GOLD + "Zwierzak", lore);
        }
        Animal first = aboard.getFirst();
        first.boons.forEach(boon -> lore.add(gives(boon.stat(), boon.value())));
        lore.add("<gray>Pływa z Tobą na łódce.");
        others(
                "Obok płynie: ",
                "Obok płyną: ",
                aboard.stream().map(one -> one.label).toList(),
                lore);
        lore.add(click("wszystkie zwierzaki"));
        return new Tag("mala_zwierz_" + first.id(), String.format("<#%06x><b>%s", first.colour(), first.label), lore);
    }

    private static String gives(Stat stat, int value) {
        return "<#8df07e>" + stat.line(value);
    }

    /** Names all but the first one, or says how many there are. */
    private static void others(String one, String more, List<String> all, List<String> lore) {
        List<String> rest = all.subList(1, all.size());
        if (rest.isEmpty()) {
            return;
        }
        int left = rest.size() - TOLD;
        String names = String.join(", ", rest.subList(0, Math.min(TOLD, rest.size())));
        lore.addAll(Window.wrapped(
                "<gray>", (rest.size() == 1 ? one : more) + names + (left > 0 ? " i jeszcze " + left : "")));
    }

    // ---------------------------------------------------------------- to look things up

    private static Tag album(Journal journal) {
        int found = 0;
        int all = 0;
        for (Page page : Page.values()) {
            found += journal.album.species(page);
            all += page.species;
        }
        return new Tag(
                "",
                "<#d9b8ff><b>Album",
                List.of(
                        "<gray>Odkryte ryby: <white>" + found + " z " + all,
                        "<gray>Są tu też skarby i odkryte miejsca.",
                        click("otwórz album")));
    }

    private static Tag tree(Journal journal) {
        int points = Skills.points(journal);
        String now = points > 0
                ? "<#7beb80>Do wydania: " + points + " " + Words.form(points, "punkt", "punkty", "punktów")
                : Skills.spent(journal) == Skills.ALL
                        ? "<#ffc93c>Umiesz już wszystko! Za poziomy są muszelki."
                        : "<gray>Każdy poziom to punkt na nową umiejętność.";
        // It shines and counts while there is something to learn.
        return new Tag(
                        "drzewko",
                        "<#8ff0dc><b>Drzewko postaci",
                        List.of(
                                "<gray>Twój poziom: <white>" + Practice.level(journal.practice),
                                now,
                                click(points > 0 ? "wybierz umiejętność" : "zobacz umiejętności")))
                .counted(Math.max(1, points), points > 0);
    }

    private static Tag stats(Journal journal) {
        List<String> lore = new ArrayList<>();
        for (Stat stat : MAIN) {
            lore.add("<gray>" + stat.label + " <#8df07e>"
                    + stat.total(Gains.of(journal, stat).total()));
        }
        lore.add(click("wszystkie i skąd je masz"));
        return new Tag("statystyki", GOLD + "Statystyki", lore);
    }

    private static Tag clothes() {
        return new Tag(
                "",
                "<#ff9ecb><b>Mój strój",
                List.of(
                        "<gray>Czapki, stroje, skrzydła i pety,",
                        "<gray>które masz na całym serwerze.",
                        click("przebierz się")));
    }

    private static Tag shop() {
        return new Tag(
                "", "<aqua><b>Sklep mcoin", List.of("<gray>Stroje, skrzydła, aury i pety.", click("otwórz sklep")));
    }

    // ---------------------------------------------------------------- what comes next

    /** The next rod with its price, so that everybody knows on the way whether it is time to go back; see {@link Goals}. */
    private static Optional<Tag> nextRod(Journal journal) {
        Optional<Rod> next = Goals.rod(journal);
        if (next.isEmpty()) {
            return Goals.given(journal)
                    .map(rod -> new Tag(
                            "mala_wedka_" + rod.id(),
                            GOLD + "Wędka do zdobycia",
                            List.of(
                                    Tackle.coloured(rod),
                                    "<gray>Tej nikt nie sprzedaje.",
                                    "<gray>" + RodShelf.way(journal, rod),
                                    click("wszystkie wędki"))));
        }
        Rod rod = next.get();
        List<String> lore = new ArrayList<>();
        lore.add(Tackle.coloured(rod));
        lore.addAll(RodShelf.traits(rod, journal.rod));
        lore.add("<gray>Cena: <#ffc93c>" + Words.shells(rod.price));
        boolean sold = RodShelf.sold(journal, rod);
        if (sold) {
            lore.addAll(enough(journal, rod.price, "u wędkarza"));
        } else {
            lore.add("<#ff9a8a>Najpierw dopłyń: <white>" + rod.island.label);
        }
        lore.add(click("wszystkie wędki"));
        return Optional.of(new Tag("mala_wedka_" + rod.id(), GOLD + "Następna wędka", lore)
                .counted(1, sold && Goals.reach(journal, rod.price) != Goals.Reach.LATER));
    }

    private static Optional<Tag> nextBoat(Journal journal) {
        Optional<Boat> next = Goals.boat(journal);
        if (next.isEmpty()) {
            return Goals.deed(journal)
                    .map(deed -> new Tag(
                            "cien_lodz_" + deed.boat.id(),
                            GOLD + "Łódka do zdobycia",
                            Stream.of(
                                            List.of("<#ffd36b>" + deed.boat.label, "<gray>Tej nikt nie sprzedaje."),
                                            Window.wrapped("<gray>", deed.words),
                                            List.of(click("wszystkie łódki")))
                                    .flatMap(List::stream)
                                    .toList()));
        }
        Boat boat = next.get();
        long price = Keel.price(journal, boat);
        List<String> lore = new ArrayList<>();
        lore.add("<#ffd36b><b>" + boat.label);
        lore.addAll(specs(journal, boat));
        Keel.next(journal, boat)
                .ifPresent(part -> lore.add("<gray>Kupujesz po części. Teraz: <white>" + part + " ("
                        + (Keel.built(journal, boat) + 1) + " z "
                        + Keel.parts(boat).size() + ")"));
        lore.add("<gray>Cena: <#ffc93c>" + Words.shells(price));
        lore.addAll(enough(journal, price, "u szkutnika"));
        lore.add(click("wszystkie łódki"));
        return Optional.of(new Tag("mala_lodz_" + boat.id(), GOLD + "Następna łódka", lore)
                .tinted(journal.paintwork.colours(boat))
                .counted(1, Goals.reach(journal, price) != Goals.Reach.LATER));
    }

    /** Whether to go back now or to catch some more. */
    private static List<String> enough(Journal journal, long price, String where) {
        long shells = journal.purse.shells();
        return switch (Goals.reach(journal, price)) {
            case NOW -> List.of("<#7beb80><b>Stać Cię!</b> Kupisz " + where + ".");
            case WITH_FISH -> List.of("<#ffc93c><b>Wracaj!</b> Sprzedaj ryby i Cię stać.");
            case LATER -> {
                long fish = Shop.worth(journal);
                yield List.of(
                        "<gray>Masz <white>" + Market.number(shells)
                                + (fish == 0 ? "" : "<gray>, w rybach <white>" + Market.number(fish)),
                        "<gray>Brakuje jeszcze <#ff8f7a>" + Words.lacking(Goals.missing(journal, price)));
            }
        };
    }
}
