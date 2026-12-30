package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The shipwright: a shelf for every {@link Boat.Kind}, and one with what can be fitted to all boats. The shelves are tabs in
 * the first row; one thing is chosen below them and shown big. Another button leads to the painter.
 */
final class BoatWindow extends Window {

    private static final int FIRST = 9;
    /** The first slots of the four shelves, and the end of the row. */
    private static final int[] TABS = {0, 2, 5, 7, 9};

    private static final int FITTINGS = Boat.Kind.values().length;

    static final String ELSEWHERE = "Kupisz u szkutnika";

    private static final String PARTS = "Części:";

    private static final int[] BIG = {18, 19, 20, 27, 28, 29, 36, 37, 38};
    private static final int MIDDLE = 28;

    /** The fastest boat with the best engine, for the length of the bar. */
    private static final double FASTEST = 15;

    private static final Material[] TOOLS = {
        Material.PRISMARINE_SHARD, Material.BARREL, Material.LANTERN, Material.HEART_OF_THE_SEA, Material.LEAD
    };

    /** The four rows of the plate, and the three lines at the bottom. */
    private static final int[] ROWS = {69, 78, 87, 96};

    private static final int[] LINES = {166, 176, 184};

    /** Pixels for these lines. */
    private static final double WIDE = 150;

    final Counter counter;

    /** Either a boat or an upgrade is chosen. */
    private final Boat boat;

    private final Upgrade upgrade;

    /** The shelf the boat is on. */
    private final List<Boat> fleet;

    private BoatWindow(
            LowiskoPlugin game, Player player, Journal journal, Counter counter, Boat boat, Upgrade upgrade) {
        super(game, player, journal);
        this.counter = counter;
        this.boat = boat;
        this.upgrade = upgrade;
        this.fleet = Arrays.stream(Boat.values())
                .filter(one -> boat == null || one.kind == boat.kind)
                .toList();
    }

    /** At the shipwright's, with the boat the player most likely came for. */
    static BoatWindow boats(LowiskoPlugin game, Player player, Journal journal) {
        return boats(game, player, journal, Counter.SHOP, first(journal));
    }

    static BoatWindow boats(LowiskoPlugin game, Player player, Journal journal, Counter counter, Boat boat) {
        return new BoatWindow(game, player, journal, counter, boat, null);
    }

    /** What the player most likely came for: the best boat they can afford now, or the one they sail. */
    static Boat first(Journal journal) {
        // The next boat of the way through the game comes first when a part of it can be paid.
        Optional<Boat> way = Stream.of(Boat.LODZ, Boat.KUTER, Boat.PAROWIEC, Boat.FREGATA)
                .filter(boat -> !journal.boats.contains(boat))
                .findFirst()
                .filter(boat -> !Keel.parts(boat).isEmpty()
                        && journal.purse.minus(Keel.price(journal, boat)).isPresent());
        if (way.isPresent()) {
            return way.get();
        }
        return Arrays.stream(Boat.values())
                .filter(boat -> boat.price > 0
                        && !journal.boats.contains(boat)
                        && journal.purse.minus(boat.price).isPresent())
                .max(Comparator.comparingLong(boat -> boat.price))
                // Whoever has only the raft looks for the next boat, also when it is too dear yet.
                .orElse(journal.boats.size() > 1 ? journal.boat : Boat.LODZ);
    }

    /** What one sees first on a shelf: the own boat, else the first one that is still missing. */
    static Boat first(Journal journal, Boat.Kind kind) {
        List<Boat> shelf =
                Arrays.stream(Boat.values()).filter(boat -> boat.kind == kind).toList();
        return shelf.contains(journal.boat)
                ? journal.boat
                : shelf.stream()
                        .filter(boat -> !journal.boats.contains(boat))
                        .findFirst()
                        .orElse(shelf.getLast());
    }

    private BoatWindow with(Boat other) {
        return new BoatWindow(game, player, journal, counter, other, null);
    }

    private BoatWindow with(Upgrade other) {
        return new BoatWindow(game, player, journal, counter, null, other);
    }

    @Override
    Window back() {
        return counter.before();
    }

    @Override
    String name() {
        return counter.sells() ? "Szkutnik" : "Moje łódki";
    }

    @Override
    String under() {
        return "";
    }

    @Override
    void paint(WindowArt art) {
        for (int tab = 0; tab <= FITTINGS; tab++) {
            int wide = TABS[tab + 1] - TABS[tab];
            double x = 7.25 + TABS[tab] * 18;
            boolean open = tab == (boat != null ? boat.kind.ordinal() : FITTINGS);
            art.picture((wide > 2 ? "polka_szeroka_" : "polka_") + (open ? "tak" : "nie"), 21, x);
            art.narrow(WindowArt.Size.M, 24, x + wide * 9 - 0.25, wide * 18 - 6, shelf(tab), WindowArt.WHITE);
        }
        int count = boat != null ? fleet.size() : Upgrade.values().length;
        int left = (9 - count) / 2;
        for (int i = 0; i < 9; i++) {
            int place = i - left;
            boolean here = place >= 0 && place < count;
            double x = 7.25 + i * 18;
            boolean chosen = here && (boat != null ? fleet.get(place) == boat : Upgrade.values()[place] == upgrade);
            if (!here) {
                art.picture("pusta", 35, x);
            } else if (boat != null) {
                Boat one = fleet.get(place);
                Shelf.card(art, x, chosen, one == journal.boat, journal.boats.contains(one));
                if (dream(one)) {
                    art.picture("zamek", 45, x + 9.5);
                }
            } else {
                Upgrade one = Upgrade.values()[place];
                Shelf.card(art, x, chosen, false, journal.level(one) == one.most());
            }
        }
        art.picture("nisza", 54, 7).picture("opis", 54, 63);
        boolean paints = canvas().isPresent();
        art.picture(paints ? "pol_malarz" : "pol_szary", 107, 25);
        art.middle(WindowArt.Size.M, 113, paints ? 58 : 51.5, "Maluj", WindowArt.WHITE);
        main().paint(art);
        art.picture("notatka", 128, 7);
        if (boat != null) {
            boat(art);
        } else {
            upgrade(art);
        }
    }

    static String shelf(int tab) {
        return tab == FITTINGS ? "Dodatki" : Boat.Kind.values()[tab].label;
    }

    /** Not there yet and not for sale: it is shown as a dark picture. */
    private boolean dream(Boat one) {
        return one.price == 0 && !journal.boats.contains(one);
    }

    /** What the painter would work on now; nothing while a boat is shown that the player does not have, or far away from him. */
    private Optional<Boat> canvas() {
        return !counter.sells() || boat != null && !journal.boats.contains(boat)
                ? Optional.empty()
                : Paintwork.canvas(journal, boat != null ? boat : journal.boat);
    }

    private void boat(WindowArt art) {
        art.text(WindowArt.Size.M, 58, 68, boat.label, WindowArt.WHITE);
        List<Specs.Row> rows = Specs.rows(journal, boat);
        for (int i = 0; i < rows.size(); i++) {
            Specs.Row row = rows.get(i);
            art.text(WindowArt.Size.S, ROWS[i], 68, row.label(), WindowArt.SOFT);
            art.right(WindowArt.Size.S, ROWS[i], 165, row.more(), row.colour());
            art.right(WindowArt.Size.S, ROWS[i], boat == journal.boat ? 165 : 141.5, row.value(), WindowArt.WHITE);
        }
        boolean mine = journal.boats.contains(boat);
        if (dream(boat)) {
            art.picture("zamek_duzy", 87, 43);
        }
        where(art);
        if (!mine && !Keel.parts(boat).isEmpty()) {
            build(art);
        } else {
            Shelf.write(art, LINES, 13, told(boat, !mine));
        }
    }

    /** The big one: buys what is shown, or takes the boat. */
    private Button main() {
        Button.Place place = Button.Place.RIGHT;
        if (boat == null) {
            int level = journal.level(upgrade);
            if (level == upgrade.most()) {
                return Button.closed(place, "Komplet", List.of("To już najwyższy poziom."));
            }
            long price = upgrade.price(level + 1);
            return counter.sells()
                    ? buys(place, "Kup", price, List.of("Poziom " + (level + 1) + "."), this::fit)
                    : Button.closed(place, ELSEWHERE, List.of("Cena: " + Words.shells(price)));
        }
        if (journal.boats.contains(boat)) {
            return boat == journal.boat
                    ? Button.closed(place, "Pływasz nią", List.of())
                    : new Button(place, Button.Look.NIEBIESKI, "Wybierz", List.of("Pływaj tą łódką."), this::take);
        }
        if (dream(boat)) {
            return Button.closed(place, "Do zdobycia", List.of());
        }
        long price = Keel.price(journal, boat);
        return counter.sells()
                ? buys(place, Keel.next(journal, boat).orElse("Kup"), price, List.of(), this::buy)
                : Button.closed(place, ELSEWHERE, List.of("Cena: " + Words.shells(price)));
    }

    /** All islands side by side, grey where the current turns this boat back. */
    private void where(WindowArt art) {
        art.text(WindowArt.Size.S, 132, 13, "Dokąd dopłynie?", WindowArt.GOLD);
        if (boat != journal.boat) {
            // The green and red numbers above are about this one.
            art.right(WindowArt.Size.S, 132, 163, "Twoja: " + journal.boat.label, WindowArt.SOFT);
        }
        for (Island island : Island.values()) {
            boolean gets = boat.sails(island.water);
            // A bit closer together than their slots, so that the last word stays on the plate.
            double middle = 20 + island.ordinal() * 33.5;
            art.picture((gets ? "znak_" : "szary_") + AlbumWindow.sign(Page.of(island)), 140, middle - 7);
            art.middle(WindowArt.Size.S, 156, middle, brief(island), gets ? WindowArt.WHITE : WindowArt.SOFT);
        }
    }

    /** In which of the nine places of the row its sign is, for what a player reads about it there. */
    private static int place(Island island) {
        return 2 * island.ordinal();
    }

    /** One word for an island, below its sign. */
    static String brief(Island island) {
        return switch (island) {
            case PORT -> "Port";
            case ZATOKA -> "Zatoka";
            case FIORD -> "Fiord";
            case WULKAN -> "Wulkan";
            case MIASTO -> "Miasto";
        };
    }

    /** The parts of a boat at the bottom, those that are paid and those that are missing. */
    private void build(WindowArt art) {
        List<String> parts = Keel.parts(boat);
        int built = Keel.built(journal, boat);
        double x = 13;
        art.text(WindowArt.Size.S, LINES[0], x, PARTS, WindowArt.GOLD);
        for (int i = 0; i < parts.size(); i++) {
            x += WindowArt.width(WindowArt.Size.S, i == 0 ? PARTS : parts.get(i - 1)) + 5;
            art.text(
                    WindowArt.Size.S,
                    LINES[0],
                    x,
                    parts.get(i),
                    i < built ? WindowArt.GREEN : i == built ? WindowArt.WHITE : WindowArt.SOFT);
        }
        art.text(WindowArt.Size.S, LINES[1], 13, parts(parts.size()), WindowArt.WHITE);
        art.text(
                WindowArt.Size.S,
                LINES[2],
                13,
                built > 0
                        ? "Zbudowane: " + built + " z " + parts.size() + "."
                        : Specs.farther(boat).orElse("Dopłynie wszędzie."),
                built > 0 ? WindowArt.GREEN : WindowArt.SOFT);
    }

    static String parts(int count) {
        return "Kupujesz w " + count + " częściach, jedną po drugiej.";
    }

    /** The lines at the bottom: how to get a boat that nobody sells, what only it can do and which one sails farther. */
    static List<Shelf.Line> told(Boat boat, boolean missing) {
        List<Shelf.Line> lines = new ArrayList<>();
        Deed.of(boat)
                .filter(deed -> missing)
                .ifPresent(deed -> lines.addAll(Shelf.lines("", deed.words, WindowArt.GREEN, WIDE)));
        if (boat.trait != Trait.BRAK) {
            lines.addAll(Shelf.lines(boat.trait.label + ".", boat.trait.words, WindowArt.WHITE, WIDE));
        }
        if (lines.size() < LINES.length) {
            lines.add(new Shelf.Line(Specs.farther(boat).orElse("Dopłynie wszędzie."), WindowArt.SOFT));
        }
        return lines;
    }

    /** What an upgrade gives on one of its levels, in a number. */
    record Gain(String of, String now) {}

    static Gain gain(Upgrade upgrade, Boat boat, int level) {
        return switch (upgrade) {
            case LADOWNIA -> new Gain("Mieści", String.valueOf(boat.holds(level)));
            case NAPED -> new Gain("Daje", more(Upgrade.FASTER * level));
            case WYCIAGARKA -> new Gain("Daje", more(Upgrade.STRONGER * level));
            case LATARNIA -> new Gain("Daje", more(100 * Voyage.LANTERN * level / Voyage.SIGHT));
            case ECHOSONDA -> new Gain("Kratki", String.valueOf(Instruments.range(level)));
        };
    }

    private static String more(int percent) {
        return percent == 0 ? "0%" : "+" + percent + "%";
    }

    /** What it gives now and what the next level will give. */
    static String gains(Upgrade upgrade, Boat boat, int level) {
        String now = gain(upgrade, boat, level).now();
        return level == upgrade.most()
                ? now
                : now + ", potem " + gain(upgrade, boat, level + 1).now();
    }

    private void upgrade(WindowArt art) {
        int level = journal.level(upgrade);
        art.text(WindowArt.Size.M, 58, 68, upgrade.label, WindowArt.WHITE);
        art.text(WindowArt.Size.S, 69, 68, "Poziom " + level + " z " + upgrade.most(), WindowArt.SOFT);
        for (int i = 0; i < upgrade.most(); i++) {
            art.picture(i < level ? "stopien_tak" : "stopien_nie", 79, 68 + i * 19.5);
        }
        boolean full = level == upgrade.most();
        art.text(WindowArt.Size.S, 96, 68, gain(upgrade, journal.boat, level).of(), WindowArt.SOFT);
        art.right(
                WindowArt.Size.S,
                96,
                165,
                gains(upgrade, journal.boat, level),
                full ? WindowArt.GOLD : WindowArt.GREEN);
        art.text(WindowArt.Size.M, 133, 13, "Co daje?", WindowArt.GOLD);
        List<Shelf.Line> lines = new ArrayList<>(Shelf.lines("", upgrade.words, WindowArt.WHITE, WIDE));
        lines.add(new Shelf.Line(Specs.next(journal, upgrade), full ? WindowArt.GOLD : WindowArt.GREEN));
        lines.add(new Shelf.Line("Zostaje, gdy zmienisz łódkę.", WindowArt.SOFT));
        Shelf.write(art, new int[] {146, 156, 166, 176}, 13, lines);
    }

    @Override
    void fill() {
        for (int tab = 0; tab <= FITTINGS; tab++) {
            int number = tab;
            button(
                    TABS[tab],
                    TABS[tab + 1] - 1,
                    tab == FITTINGS ? Material.CHEST : Material.OAK_BOAT,
                    "<#8fe9ff><b>" + shelf(tab),
                    List.of(),
                    () -> {
                        sound(Sound.UI_BUTTON_CLICK, 1);
                        (number == FITTINGS ? with(Upgrade.NAPED) : with(first(journal, Boat.Kind.values()[number])))
                                .open();
                    });
        }
        int count = boat != null ? fleet.size() : Upgrade.values().length;
        int left = (9 - count) / 2;
        for (int i = 0; i < count; i++) {
            if (boat != null) {
                Boat one = fleet.get(i);
                put(
                        FIRST + left + i,
                        picture((dream(one) ? "lowisko/cien_lodz_" : "lowisko/mala_lodz_") + one.id(), one),
                        () -> {
                            sound(Sound.UI_BUTTON_CLICK, 1.2f);
                            with(one).open();
                        });
            } else {
                Upgrade one = Upgrade.values()[i];
                put(
                        FIRST + left + i,
                        icon("lowisko/dodatek_" + one.id(), TOOLS[i], "<#8fe9ff><b>" + one.label, lore(one)),
                        () -> {
                            sound(Sound.UI_BUTTON_CLICK, 1.2f);
                            with(one).open();
                        });
            }
        }
        for (int slot : BIG) {
            if (slot == MIDDLE || pictures) {
                boolean blank = slot != MIDDLE;
                put(
                        slot,
                        boat != null
                                ? picture(blank ? "gui/blank" : big(boat), boat)
                                : icon(
                                        blank ? "gui/blank" : "lowisko/duzy_dodatek_" + upgrade.id(),
                                        TOOLS[upgrade.ordinal()],
                                        "<#8fe9ff><b>" + upgrade.label,
                                        lore(upgrade)),
                        null);
            }
        }
        button(
                46,
                48,
                Material.BRUSH,
                "<#d9b8ff><b>Malarz łódek",
                List.of(canvas().map(one -> "<gray>Pomaluj: <white>" + one.label)
                        .orElse(
                                !counter.sells()
                                        ? "<gray>Maluje szkutnik."
                                        : boat != null && !journal.boats.contains(boat)
                                                ? "<gray>Najpierw zdobądź tę łódkę."
                                                : "<gray>Tej łódki nie da się pomalować.")),
                () -> canvas().ifPresentOrElse(
                                one -> {
                                    sound(Sound.UI_BUTTON_CLICK, 1);
                                    new PaintWindow(game, player, journal, PaintTrial.of(journal, one), this).open();
                                },
                                () -> sound(Sound.ENTITY_VILLAGER_NO, 1)));
        main().put(this);
        if (boat != null) {
            for (Island island : Island.values()) {
                put(BELOW + place(island), icon("gui/blank", Material.PAPER, coloured(island), way(island)), null);
            }
        }
    }

    private static String coloured(Island island) {
        return String.format("<#%06x><b>%s", island.colour, island.label);
    }

    private List<String> way(Island island) {
        return boat.sails(island.water)
                ? List.of("<#6beb6b>✔ Ta łódka tam dopłynie")
                : List.of("<#ff9a8a>Tam prąd ją zawróci", "<gray>Da radę: <white>" + Edge.helps(island.water).label);
    }

    private void fit() {
        int next = journal.level(upgrade) + 1;
        long price = upgrade.price(next);
        Shop.Answer answer = Shop.buy(journal, upgrade);
        if (answer == Shop.Answer.DONE) {
            game.cheers()
                    .say(
                            player,
                            "<#8fe9ff><b>" + upgrade.label + ": poziom " + next,
                            "<white>" + Specs.now(journal, upgrade),
                            60,
                            Cheers.Size.BUILT);
        }
        bought(answer, price);
    }

    private void take() {
        journal.boat = boat;
        game.save(player);
        sound(Sound.ENTITY_BOAT_PADDLE_WATER, 1);
        with(boat).open();
    }

    private void buy() {
        long price = Keel.price(journal, boat);
        Optional<String> part = Keel.next(journal, boat);
        Shop.Answer answer = Shop.buy(journal, boat);
        if (answer == Shop.Answer.DONE && !journal.boats.contains(boat)) {
            game.cheers()
                    .say(
                            player,
                            "<#8fe9ff><b>" + boat.label + ": "
                                    + part.orElseThrow().toLowerCase(Texts.POLISH),
                            "<white>Zbudowane " + Keel.built(journal, boat) + " z "
                                    + Keel.parts(boat).size(),
                            50,
                            Cheers.Size.BUILT);
        } else if (answer == Shop.Answer.DONE) {
            game.boats().bought(player);
        }
        bought(answer, price);
    }

    /** The big picture: a dream is dark, and a boat that is being built shows the parts that are there. */
    private String big(Boat one) {
        if (Keel.begun(journal, one)) {
            return "lowisko/budowa_lodz_" + one.id() + "_" + Keel.built(journal, one);
        }
        return (dream(one) ? "lowisko/duzy_cien_lodz_" : "lowisko/duza_lodz_") + one.id();
    }

    /** A boat in the colours its owner has given it. */
    private ItemStack picture(String model, Boat one) {
        ItemStack item = icon(model, Material.OAK_BOAT, "<#8fe9ff><b>" + one.label, lore(one));
        Vessel.colour(item, journal.paintwork.colours(one));
        return item;
    }

    private List<String> lore(Boat one) {
        List<String> lore = new ArrayList<>();
        for (Specs.Row row : Specs.rows(journal, one)) {
            lore.add("<gray>" + row.label() + " <white>" + row.value()
                    + (row.more().isEmpty() ? "" : String.format(" <#%06x>%s", row.colour(), row.more())));
        }
        if (one.trait != Trait.BRAK) {
            lore.add("<#8fe9ff>" + one.trait.label);
            lore.addAll(wrapped("<gray>", one.trait.words));
        }
        if (dream(one)) {
            Deed.of(one).ifPresent(deed -> lore.add("<#ffc93c>" + deed.words));
            return lore;
        }
        lore.add(
                journal.boats.contains(one)
                        ? one == journal.boat ? "<#ffc93c>★ Pływasz nią" : "<#6beb6b>✔ Masz ją"
                        : "<#ffc93c>" + Words.shells(one.price)
                                + (Keel.parts(one).isEmpty()
                                        ? ""
                                        : "<gray>, w " + Keel.parts(one).size() + " częściach"));
        return lore;
    }

    private List<String> lore(Upgrade one) {
        int level = journal.level(one);
        List<String> lore = new ArrayList<>(wrapped("<gray>", one.words));
        lore.add("<gray>Poziom <white>" + level + " z " + one.most());
        lore.add("<white>" + Specs.next(journal, one));
        lore.add(level == one.most() ? "<#6beb6b>✔ Komplet" : "<#ffc93c>" + Words.shells(one.price(level + 1)));
        return lore;
    }
}
