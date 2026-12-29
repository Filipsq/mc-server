package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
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

    private static final int[] BIG = {18, 19, 20, 27, 28, 29, 36, 37, 38};
    private static final int MIDDLE = 28;

    /** The fastest boat with the best engine, for the length of the bar. */
    private static final double FASTEST = 15;

    private static final Material[] TOOLS = {
        Material.PRISMARINE_SHARD, Material.BARREL, Material.LANTERN, Material.HEART_OF_THE_SEA, Material.LEAD
    };

    /** Either a boat or an upgrade is chosen. */
    private final Boat boat;

    private final Upgrade upgrade;

    /** The shelf the boat is on. */
    private final List<Boat> fleet;

    private BoatWindow(LowiskoPlugin game, Player player, Journal journal, Boat boat, Upgrade upgrade) {
        super(game, player, journal);
        this.boat = boat;
        this.upgrade = upgrade;
        this.fleet = Arrays.stream(Boat.values())
                .filter(one -> boat == null || one.kind == boat.kind)
                .toList();
    }

    static BoatWindow boats(LowiskoPlugin game, Player player, Journal journal) {
        return new BoatWindow(game, player, journal, first(journal), null);
    }

    static BoatWindow boats(LowiskoPlugin game, Player player, Journal journal, Boat boat) {
        return new BoatWindow(game, player, journal, boat, null);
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
        return new BoatWindow(game, player, journal, other, null);
    }

    private BoatWindow with(Upgrade other) {
        return new BoatWindow(game, player, journal, null, other);
    }

    @Override
    String name() {
        return "Szkutnik";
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
                RodWindow.card(art, x, chosen, one == journal.boat, journal.boats.contains(one));
                if (dream(one)) {
                    art.picture("zamek", 45, x + 9.5);
                }
            } else {
                Upgrade one = Upgrade.values()[place];
                RodWindow.card(art, x, chosen, false, journal.level(one) == one.most());
            }
        }
        art.picture("nisza", 54, 7).picture("opis", 54, 63);
        boolean paints = canvas().isPresent();
        art.picture(paints ? "pol_malarz" : "pol_szary", 107, 25);
        art.middle(WindowArt.Size.M, 113, paints ? 58 : 51.5, "Maluj", WindowArt.WHITE);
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

    /** What the painter would work on now; nothing while a boat is shown that the player does not have. */
    private Optional<Boat> canvas() {
        return boat != null && !journal.boats.contains(boat)
                ? Optional.empty()
                : Paintwork.canvas(journal, boat != null ? boat : journal.boat);
    }

    private void boat(WindowArt art) {
        art.text(WindowArt.Size.M, 58, 68, boat.label, WindowArt.WHITE);
        art.text(WindowArt.Size.S, 69, 68, "Prędkość", WindowArt.SOFT);
        art.picture("tor", 69, 107);
        int now = (int) Math.round(journal.boat.speed * 40 / FASTEST);
        int own = (int) Math.round(boat.speed * 40 / FASTEST);
        art.bar("pasek", 70, 108, Math.min(now, own), 0x4FC4F5);
        art.bar("pasek", 70, 108 + Math.min(now, own), Math.abs(own - now), own > now ? 0x5FE06B : 0x8A3A34);
        art.text(WindowArt.Size.S, 78, 68, "Załoga", WindowArt.SOFT);
        art.picture("osoba", 77, 107);
        art.text(WindowArt.Size.S, 78, 118, String.valueOf(boat.seats), WindowArt.WHITE);
        String hold = Words.fish(journal.hold(boat));
        art.right(
                WindowArt.Size.S,
                78,
                165,
                hold,
                journal.hold(boat) > journal.hold(journal.boat) ? WindowArt.GREEN : WindowArt.WHITE);
        art.picture("rybka", 77, 154 - WindowArt.width(WindowArt.Size.S, hold));
        for (Water water : Water.values()) {
            String sign = "woda_" + water.name().toLowerCase(Locale.ROOT) + (boat.sails(water) ? "_tak" : "_nie");
            art.picture(sign, 89, 68 + water.ordinal() * 24);
        }
        boolean mine = journal.boats.contains(boat);
        long price = Keel.price(journal, boat);
        boolean rich = !dream(boat) && journal.purse.minus(price).isPresent();
        art.picture(
                mine
                        ? boat == journal.boat ? "guzik_szary" : "guzik_niebieski"
                        : rich ? "guzik_zielony" : "guzik_szary",
                107,
                79);
        if (mine) {
            art.middle(WindowArt.Size.M, 113, 124, boat == journal.boat ? "Pływasz nią" : "Wybierz", WindowArt.WHITE);
        } else if (dream(boat)) {
            art.picture("zamek_duzy", 87, 43);
            art.middle(WindowArt.Size.M, 113, 124, "Do zdobycia", WindowArt.WHITE);
        } else {
            RodWindow.price(art, 124, Keel.next(journal, boat).orElse("Kup"), price, rich);
            if (!Keel.parts(boat).isEmpty()) {
                build(art);
                return;
            }
        }
        Told told = told(boat, !mine);
        art.text(WindowArt.Size.M, 133, 13, told.head(), WindowArt.GOLD);
        for (int i = 0; i < told.lines().size(); i++) {
            Line line = told.lines().get(i);
            art.text(WindowArt.Size.S, 146 + i * 10, 13, line.words(), line.colour());
        }
    }

    /** On the plate below: the parts of a boat, those that are paid and those that are missing. */
    private void build(WindowArt art) {
        List<String> parts = Keel.parts(boat);
        int built = Keel.built(journal, boat);
        art.text(
                WindowArt.Size.M,
                133,
                13,
                built == 0 ? "Budowa w " + parts.size() + " częściach" : "Zbudowane: " + built + " z " + parts.size(),
                WindowArt.GOLD);
        double wide = 150.0 / parts.size();
        for (int i = 0; i < parts.size(); i++) {
            art.middle(
                    WindowArt.Size.S,
                    146,
                    13 + (i + 0.5) * wide,
                    parts.get(i),
                    i < built ? WindowArt.GREEN : i == built ? WindowArt.WHITE : WindowArt.SOFT);
        }
        art.text(WindowArt.Size.S, 156, 13, "Zapłacona część czeka u szkutnika.", WindowArt.WHITE);
        art.text(WindowArt.Size.S, 166, 13, "Po ostatniej łódka jest gotowa.", WindowArt.WHITE);
        art.text(WindowArt.Size.S, 176, 13, "Nowe wody: " + opens(boat) + ".", WindowArt.SOFT);
    }

    /** The farthest island this boat gets to. */
    private static String opens(Boat boat) {
        return Arrays.stream(Island.values())
                .filter(island -> boat.sails(island.water))
                .reduce((near, far) -> far)
                .orElseThrow()
                .label;
    }

    record Line(String words, int colour) {}

    /** What stands on the plate below: a headline and at most four lines. */
    record Told(String head, List<Line> lines) {}

    /** What only this boat can do and where it can go; for one that is given for a deed first of all how to get it. */
    static Told told(Boat boat, boolean missing) {
        Optional<Deed> deed = Deed.of(boat).filter(each -> missing);
        boolean special = boat.trait != Trait.BRAK;
        List<Line> lines = new ArrayList<>();
        deed.ifPresent(each -> lines.addAll(lines(each.words, WindowArt.GREEN)));
        if (special) {
            lines.addAll(lines(
                    deed.isPresent() ? boat.trait.label + ": " + boat.trait.words : boat.trait.words, WindowArt.WHITE));
        }
        List<String> where = Arrays.stream(Island.values())
                .filter(island -> boat.sails(island.water))
                .map(island -> island.label)
                .toList();
        if (where.size() == Island.values().length) {
            lines.addAll(lines("Dopłynie wszędzie.", special ? WindowArt.SOFT : WindowArt.WHITE));
        } else if (special) {
            lines.addAll(lines("Nie dopłynie: " + String.join(", ", closed(boat)) + ".", WindowArt.SOFT));
        } else {
            lines.addAll(lines(String.join(", ", where) + ".", WindowArt.WHITE));
        }
        String head = deed.isPresent() ? "Jak zdobyć?" : special ? boat.trait.label : "Dokąd dopłynie?";
        return new Told(head, lines);
    }

    /** The islands a boat cannot reach. */
    private static List<String> closed(Boat boat) {
        return Arrays.stream(Island.values())
                .filter(island -> !boat.sails(island.water))
                .map(island -> island.label)
                .toList();
    }

    private static List<Line> lines(String words, int colour) {
        return WindowArt.lines(WindowArt.Size.S, words, 150).stream()
                .map(line -> new Line(line, colour))
                .toList();
    }

    /** What an upgrade gives on one of its levels, in a number; nothing for those that only show more. */
    record Gain(String of, String now) {}

    static Gain gain(Upgrade upgrade, Boat boat, int level) {
        return switch (upgrade) {
            case LADOWNIA -> new Gain("Mieści", String.valueOf(boat.holds(level)));
            case NAPED -> new Gain("Daje", more(Upgrade.FASTER * level));
            case WYCIAGARKA -> new Gain("Daje", more(Upgrade.STRONGER * level));
            case LATARNIA, ECHOSONDA -> new Gain("", "");
        };
    }

    private static String more(int percent) {
        return percent == 0 ? "0%" : "+" + percent + "%";
    }

    /** What it gives now and what the next level will give. */
    static String gains(Upgrade upgrade, Boat boat, int level) {
        String now = gain(upgrade, boat, level).now();
        return now.isEmpty() || level == upgrade.most()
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
        boolean rich = !full && journal.purse.minus(upgrade.price(level + 1)).isPresent();
        art.picture(rich ? "guzik_zielony" : "guzik_szary", 107, 79);
        if (full) {
            art.middle(WindowArt.Size.M, 113, 124, "Komplet", WindowArt.WHITE);
        } else {
            RodWindow.price(art, 124, "Kup", upgrade.price(level + 1), rich);
        }
        art.text(WindowArt.Size.M, 133, 13, "Co daje?", WindowArt.GOLD);
        List<String> lines = WindowArt.lines(WindowArt.Size.S, upgrade.words, 150);
        int[] tops = {146, 156};
        for (int i = 0; i < Math.min(tops.length, lines.size()); i++) {
            art.text(WindowArt.Size.S, tops[i], 13, lines.get(i), WindowArt.WHITE);
        }
        String step = upgrade.step(full ? level : level + 1);
        if (!step.isEmpty()) {
            art.text(WindowArt.Size.S, 166, 13, (full ? "Masz: " : "Następna: ") + step + ".", WindowArt.GREEN);
        }
        art.text(WindowArt.Size.S, 176, 13, "Zostaje, gdy zmienisz łódkę.", WindowArt.SOFT);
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
                                boat != null && !journal.boats.contains(boat)
                                        ? "<gray>Najpierw zdobądź tę łódkę."
                                        : "<gray>Tej łódki nie da się pomalować.")),
                () -> canvas().ifPresentOrElse(
                                one -> {
                                    sound(Sound.UI_BUTTON_CLICK, 1);
                                    new PaintWindow(game, player, journal, PaintTrial.of(journal, one), this).open();
                                },
                                () -> sound(Sound.ENTITY_VILLAGER_NO, 1)));
        button(49, 53, Material.EMERALD, "<#6beb6b><b>" + action(), List.of(), this::press);
    }

    private String action() {
        if (upgrade != null) {
            int level = journal.level(upgrade);
            return level == upgrade.most()
                    ? "Najwyższy poziom"
                    : "Poziom " + (level + 1) + " za " + Words.shells(upgrade.price(level + 1));
        }
        if (dream(boat)) {
            return "Do zdobycia";
        }
        return journal.boats.contains(boat)
                ? boat == journal.boat ? "Tą łódką teraz pływasz" : "Pływaj tą łódką"
                : Keel.next(journal, boat).orElse("Kup") + " za " + Words.shells(Keel.price(journal, boat));
    }

    private void press() {
        if (upgrade != null) {
            int next = journal.level(upgrade) + 1;
            long price = next > upgrade.most() ? 0 : upgrade.price(next);
            bought(Shop.buy(journal, upgrade), price);
            return;
        }
        if (journal.boats.contains(boat)) {
            if (boat != journal.boat) {
                journal.boat = boat;
                game.save(player);
                sound(Sound.ENTITY_BOAT_PADDLE_WATER, 1);
            }
            with(boat).open();
            return;
        }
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
            game.cheers()
                    .say(
                            player,
                            "<#8fe9ff><b>" + boat.label,
                            "<white>Nowa łódka czeka przy pomoście!",
                            60,
                            Cheers.Size.BUILT);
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
        List<String> waters = new ArrayList<>();
        for (Water water : Water.values()) {
            if (one.sails(water)) {
                waters.add(water.label);
            }
        }
        lore.addAll(wrapped("<white>", "Pływa po: " + String.join(", ", waters)));
        lore.add("<gray>Załoga: <white>" + one.seats + "<gray>, ładownia: <white>" + Words.fish(journal.hold(one)));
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
        return List.of(
                "<gray>" + one.words,
                "<gray>Poziom <white>" + level + " z " + one.most(),
                level == one.most() ? "<#6beb6b>✔ Komplet" : "<#ffc93c>" + Words.shells(one.price(level + 1)));
    }
}
