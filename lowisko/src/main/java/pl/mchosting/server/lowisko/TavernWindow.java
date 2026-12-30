package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.IntStream;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The cook of the tavern: the card with the stamps and the three dishes of today, one row for each. It opens everywhere with
 * a command, but fish are handed over only at the counter; from anywhere else the big button leads there.
 */
final class TavernWindow extends Window {

    /** The first slot of the card, and of the first dish. */
    private static final int CARD = 9;

    private static final int FIRST = 18;

    private static final int[] LINES = {146, 156, 166, 176};

    /** Where the words of a dish begin, how wide they may be, and where the numbers end. */
    static final int WORDS = 29;

    static final double WIDE = 100;

    static final int RIGHT = 165;

    /** What a new player reads instead of the orders. */
    static final String SOON = "Tu co dzień będą trzy zamówienia.";

    private final List<Tavern.Order> orders;
    private final List<List<Catch>> plan;
    private final boolean here;

    TavernWindow(LowiskoPlugin game, Player player, Journal journal) {
        super(game, player, journal);
        this.orders = journal.tavern.orders();
        this.plan = Tavern.plan(journal);
        this.here = Innkeeper.near(player);
    }

    @Override
    String name() {
        return "Tawerna";
    }

    @Override
    String under() {
        return stamps(journal);
    }

    static String stamps(Journal journal) {
        return "Pieczątki: " + Math.min(journal.tavern.stamps(), Tavern.CARD) + " z " + Tavern.CARD;
    }

    private boolean ready(int place) {
        return !orders.get(place).done()
                && plan.get(place).size() >= orders.get(place).count();
    }

    private List<Integer> ready() {
        return IntStream.range(0, orders.size()).filter(this::ready).boxed().toList();
    }

    private long pays(List<Integer> places) {
        return places.stream()
                .mapToLong(place -> Tavern.pays(journal, orders.get(place), plan.get(place)))
                .sum();
    }

    /** The name of a dish, without its last words where it would be too long. */
    static String title(Tavern.Order order) {
        String whole = order.label();
        return order.species() != null && WindowArt.width(WindowArt.Size.S, whole) > WIDE
                ? order.species().label
                : whole;
    }

    /** What has to be brought, in a few words. */
    static String brief(Tavern.Order order) {
        return switch (order.dish().want) {
            case WYSPA, GATUNEK -> order.island().label;
            case RZADKIE -> "Od rzadkich do epickich";
            case EPICKA -> "Epicka albo prawie";
            case WIELKA -> "Jedna wielka sztuka";
            case MUTACJA -> "Jedna z mutacją";
        };
    }

    /** The same in whole sentences. */
    static List<String> asks(Tavern.Order order) {
        String count = Words.fish(order.count());
        return switch (order.dish().want) {
            case WYSPA -> List.of("Przywieź " + count + " z tych wód:", order.island().label + ". Mogą być różne.");
            case GATUNEK ->
                List.of(
                        "Przywieź: " + order.species().label + (order.count() > 1 ? ", " + count : "") + ".",
                        "Żyje tu: " + order.island().label + ".");
            case RZADKIE ->
                List.of("Przywieź " + count + ", od rzadkich do epickich.", "Z jakich wód, wszystko jedno.");
            case EPICKA -> List.of("Przywieź jedną epicką albo bardzo rzadką rybę.", "Z jakich wód, wszystko jedno.");
            case WIELKA -> List.of("Przywieź rybę o wadze Wielka albo cięższą.", "Jakiego gatunku, wszystko jedno.");
            case MUTACJA -> List.of("Przywieź rybę z mutacją,", "na przykład błyszczącą albo lodową.");
        };
    }

    /** Whether the player has their very first dish before them or just behind them, see {@link Tavern#first}. */
    private static boolean learns(Journal journal) {
        return !journal.schooling.course().over() && !journal.tavern.orders().isEmpty() && journal.tavern.dishes() <= 1;
    }

    /** What the cook says today. */
    static List<String> says(Journal journal) {
        if (learns(journal)) {
            return journal.tavern.open() == 0
                    ? List.of("Taka zupa to skarb. Dziękuję!", "Niedługo ugotuję trzy nowe dania.")
                    : List.of(
                            Tavern.ready(journal)
                                    ? "Masz już wszystko na zupę!"
                                    : "Złów " + Words.fish(Dish.ZUPA.want.count) + " koło Portu i przynieś je tutaj.",
                            "Płacę jak rybak i dokładam napiwek.",
                            "Za danie pieczątka, za " + Tavern.CARD + " mapa skarbu.");
        }
        Optional<Tasks.First> task = Tasks.next(journal);
        if (task.isPresent()) {
            return List.of("Najpierw naucz się łowić, potem gotujemy!", "Teraz: " + task.get().label + ".");
        }
        if (journal.tavern.stamps() >= Tavern.CARD) {
            return List.of(
                    "Pełna karta! Mapa skarbu już czeka.", "Masz jednak trzy mapy. Wykop skarb", "i wróć po następną.");
        }
        List<String> says = new ArrayList<>();
        if (journal.tavern.open() == 0) {
            says.add("Wszystko zjedzone, palce lizać!");
            says.add("Jutro ugotuję coś nowego.");
        } else {
            says.add("Płacę jak rybak i dokładam napiwek.");
            says.add("Rybak zostawi Ci ryby na moje dania.");
        }
        says.add("Za danie pieczątka, za " + Tavern.CARD + " mapa skarbu.");
        says.add("Podane dania: " + Market.number(journal.tavern.dishes()) + ". Nowe o 5 rano.");
        return says;
    }

    static String mood(Journal journal) {
        return journal.tavern.orders().isEmpty()
                ? "Kto to przyszedł?"
                : journal.tavern.open() == 0 ? "Pycha!" : "Garnek już bulgocze!";
    }

    @Override
    void paint(WindowArt art) {
        for (int i = 0; i < Tavern.CARD; i++) {
            double x = 7.25 + i * 18;
            boolean has = i < journal.tavern.stamps();
            boolean map = i == Tavern.CARD - 1;
            art.picture(map ? has ? "wybrana" : "karta_legendarna" : has ? "karta" : "pusta", 35, x);
            if (!map) {
                art.picture(has ? "pieczatka" : "pieczatka_brak", 37, x + 1.75);
            }
        }
        for (int i = 0; i < orders.size(); i++) {
            row(art, i);
        }
        if (orders.isEmpty()) {
            for (int top = 53; top <= 89; top += 18) {
                art.picture("pusta", top, 7.25).picture("danie_wydane", top, 25.25);
            }
            art.text(WindowArt.Size.S, 78, WORDS, SOON, WindowArt.SOFT);
        }
        List<Integer> ready = ready();
        if (here && !ready.isEmpty()) {
            art.picture("szeroki_zielony", 107, 25);
            RodWindow.price(art, 97, "Oddaj ryby", pays(ready), true);
        } else {
            boolean goes = !here && journal.tavern.open() > 0;
            art.picture(goes ? "szeroki_niebieski" : "szeroki_szary", 107, 25);
            art.middle(WindowArt.Size.M, 113, 97, goes ? "Idź do tawerny" : idle(), WindowArt.WHITE);
        }
        art.picture("notatka", 128, 7);
        art.text(WindowArt.Size.M, 133, 13, mood(journal), WindowArt.GOLD);
        List<String> says = says(journal);
        for (int i = 0; i < says.size(); i++) {
            art.text(WindowArt.Size.S, LINES[i], 13, says.get(i), i < 2 ? WindowArt.WHITE : WindowArt.SOFT);
        }
    }

    private String idle() {
        return orders.isEmpty()
                ? "Najpierw pierwsze zadania"
                : journal.tavern.open() > 0 ? "Brakuje jeszcze ryb" : learns(journal) ? "Do zobaczenia!" : "Do jutra!";
    }

    private void row(WindowArt art, int place) {
        Tavern.Order order = orders.get(place);
        int top = 53 + place * 18;
        boolean ready = ready(place);
        art.picture(
                switch (order.dish().want) {
                    case GATUNEK -> "karta_" + order.species().rarity.name().toLowerCase(Locale.ROOT);
                    case RZADKIE -> "karta_rzadka";
                    case EPICKA -> "karta_epicka";
                    case MUTACJA -> "karta_mutacja";
                    case WYSPA, WIELKA -> "karta";
                },
                top,
                7.25);
        switch (order.dish().want) {
            case WYSPA -> art.picture("strona_znak_" + AlbumWindow.sign(Page.of(order.island())), top + 2, 9);
            case WIELKA -> art.picture("znak_wielka", top + 2, 9);
            case RZADKIE, EPICKA, MUTACJA -> art.picture("znak_ryba", top + 3, 10);
            case GATUNEK -> {} // the fish itself lies in the slot
        }
        art.picture(order.done() ? "danie_wydane" : ready ? "danie_gotowe" : "danie_czeka", top, 25.25);
        art.text(WindowArt.Size.S, top + 3, WORDS, title(order), order.done() ? WindowArt.SOFT : WindowArt.WHITE);
        art.text(WindowArt.Size.S, top + 10, WORDS, brief(order), ready ? 0xE9FFE4 : WindowArt.SOFT);
        if (order.done()) {
            art.picture("mam", top + 10, 16);
            art.right(WindowArt.Size.S, top + 3, RIGHT, "Podane", WindowArt.GREEN);
            return;
        }
        art.right(
                WindowArt.Size.S,
                top + 3,
                RIGHT,
                "+" + purse(Tavern.pays(journal, order, plan.get(place))),
                ready ? 0xFFF3B0 : WindowArt.GOLD);
        art.right(WindowArt.Size.S, top + 10, RIGHT, plan.get(place).size() + " z " + order.count(), WindowArt.WHITE);
    }

    @Override
    void fill() {
        for (int i = 0; i < Tavern.CARD; i++) {
            boolean map = i == Tavern.CARD - 1;
            if (pictures || map) {
                put(
                        CARD + i,
                        icon(
                                map ? "lowisko/ikona_mapa_skarbu" : "gui/blank",
                                Material.FILLED_MAP,
                                map ? "<#ffb35c><b>Mapa skarbu" : "<#ff8a7a><b>Karta z pieczątkami",
                                "<gray>" + stamps(journal),
                                "<white>Każde danie to jedna pieczątka.",
                                "<white>Za " + Tavern.CARD + " dostaniesz mapę skarbu."),
                        null);
            }
        }
        for (int i = 0; i < orders.size(); i++) {
            int place = i;
            Runnable click = ready(place) ? () -> press(List.of(place)) : null;
            int first = FIRST + 9 * place;
            put(first, sign(place), click);
            for (int slot = first + 1; pictures && slot < first + 9; slot++) {
                put(slot, thing(place, "gui/blank", Material.PAPER), click);
            }
        }
        List<Integer> ready = ready();
        if (here && !ready.isEmpty() && learns(journal)) {
            put(40, icon("legendy/samouczek/strzalka", Material.ARROW, "<#6beb6b><b>Oddaj ryby"), () -> press(ready));
        }
        boolean goes = !here && journal.tavern.open() > 0;
        button(
                46,
                53,
                here && !ready.isEmpty() ? Material.EMERALD : goes ? Material.OAK_DOOR : Material.GRAY_DYE,
                here && !ready.isEmpty()
                        ? "<#6beb6b><b>Oddaj ryby na dania: " + ready.size()
                        : goes ? "<#8fe9ff><b>Idź do tawerny" : "<gray><b>" + idle(),
                here && !ready.isEmpty()
                        ? List.of("<gray>Razem: <#ffc93c>" + Words.shells(pays(ready)))
                        : goes
                                ? List.of(
                                        "<gray>Tawerna stoi na rynku osady.",
                                        "<gray>Z rybami najpierw dopłyń na wyspę.")
                                : List.of(),
                () -> press(ready));
    }

    /** What stands in the first slot of a row: the fish the cook waits for, or nothing before a painted sign. */
    private ItemStack sign(int place) {
        Tavern.Order order = orders.get(place);
        return order.species() == null
                ? thing(place, "gui/blank", order.done() ? Material.BOWL : Material.COD)
                : thing(place, Version.ZWYKLA.icon(order.species(), false), Material.COD);
    }

    private ItemStack thing(int place, String model, Material plain) {
        Tavern.Order order = orders.get(place);
        List<String> lore = new ArrayList<>();
        if (order.done()) {
            lore.add("<#6beb6b>Podane! Dziękuję.");
            return icon(model, plain, "<#ffb35c><b>" + order.label(), lore);
        }
        asks(order).forEach(line -> lore.add("<white>" + line));
        List<Catch> fish = plan.get(place);
        lore.add("<gray>Masz na pokładzie: " + (ready(place) ? "<#6beb6b>" : "<white>") + fish.size() + " z "
                + order.count());
        // Two are enough to know what the cook will take; more lines do not fit beside the window.
        for (Catch one : fish.subList(0, Math.min(2, fish.size()))) {
            lore.add("<gray>• " + Species.label(one.species()) + ", " + Fish.weight(one.grams() / 1000.0));
        }
        if (!ready(place)
                && journal.net.stream().anyMatch(one -> one.star() && order.fits(one) && !fish.contains(one))) {
            lore.add("<#ffe08a>Ryb z gwiazdką nie ruszam. Zdejmiesz ją u rybaka.");
        }
        lore.add("<gray>Za ryby jak u rybaka, a do tego napiwek:");
        lore.add("<#ffc93c>" + Words.shells(Tavern.tip(journal, order)) + "<gray> i pieczątka");
        if (ready(place)) {
            lore.add(here ? "<yellow>Kliknij, żeby oddać ryby" : "<yellow>Zawieź ryby do tawerny w osadzie");
        }
        return icon(model, plain, "<#ffb35c><b>" + order.label(), lore);
    }

    private void press(List<Integer> places) {
        if (!here && journal.tavern.open() > 0) {
            sound(Sound.UI_BUTTON_CLICK, 1.2f);
            game.homes().dine(player);
        } else if (places.isEmpty() || !Innkeeper.near(player)) {
            sound(Sound.ENTITY_VILLAGER_NO, 0.8f);
        } else {
            game.innkeeper().serve(player, journal, places);
        }
    }
}
