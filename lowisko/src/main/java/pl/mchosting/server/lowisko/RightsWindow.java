package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Two tables: who may do what on the boat of a player, with everybody who is on it or knocks right now, and what the captain leaves
 * to whom in the crew. A click on an answer turns it.
 */
final class RightsWindow extends Window {

    /**
     * Somebody who is on the boat of the player or would like to be.
     *
     * @param kin the best of what they are to the player
     * @param asks they wait for an answer
     * @param leaves they go ashore as soon as their fight is over
     */
    record Visitor(UUID id, String nick, Kin kin, boolean asks, boolean leaves) {}

    private static final String TITLE = "Kto może:";

    private static final String[] TABS = {"Moja łódka", "W załodze"};

    /** Slots of a tab, and of an answer. */
    private static final int WIDE = 3;

    private static final int CELL = 2;

    /** Where the first column of answers begins. */
    private static final double ANSWERS = 61.25;

    /** The upper edges of the rows of both tables and the slots of their first answers. */
    private static final int[] TOPS = {53, 71, 89, 138};

    private static final int[] SLOTS = {21, 30, 39, BELOW + 3};

    private static final int[] BELOWS = {138, 156, 174};

    /** Visitors that are shown at a time. */
    private static final int SHOWN = BELOWS.length;

    /** Slots of a visitor before their buttons. */
    private static final int NICK = 5;

    static final List<String> CAPTAIN = List.of("Zmienia tylko Kapitan. Rolę osoby", "zmienisz w zakładce Załoga.");

    private final Optional<Crew> crew;
    private final List<Visitor> visitors;

    /** The second table is open. */
    private final boolean ranks;

    private final int page;

    RightsWindow(
            LowiskoPlugin game,
            Player player,
            Journal journal,
            Optional<Crew> crew,
            List<Visitor> visitors,
            boolean ranks,
            int page) {
        super(game, player, journal);
        this.crew = crew;
        this.visitors = visitors;
        this.ranks = ranks && crew.isPresent();
        this.page = page % pages();
    }

    static RightsWindow of(LowiskoPlugin game, Player player, Journal journal, boolean ranks) {
        return of(game, player, journal, ranks, 0);
    }

    private static RightsWindow of(LowiskoPlugin game, Player player, Journal journal, boolean ranks, int page) {
        List<Player> asking = game.boats().asking(player);
        List<Visitor> visitors = Stream.concat(
                        asking.stream(),
                        game.boats().guestsOf(player).stream().filter(guest -> !asking.contains(guest)))
                .map(guest -> new Visitor(
                        guest.getUniqueId(),
                        guest.getName(),
                        best(game.crews().kin(player.getUniqueId(), guest.getUniqueId())),
                        asking.contains(guest),
                        game.boats().leaving(guest)))
                .toList();
        return new RightsWindow(game, player, journal, game.crews().of(player.getUniqueId()), visitors, ranks, page);
    }

    private static Kin best(Set<Kin> kin) {
        return kin.stream().min(Kin::compareTo).orElse(Kin.OBCY);
    }

    private RightsWindow again(int to) {
        return of(game, player, journal, ranks, to);
    }

    private int pages() {
        return Math.max(1, Math.ceilDiv(visitors.size(), SHOWN));
    }

    private boolean leads() {
        return crew.filter(one -> one.captain(player.getUniqueId())).isPresent();
    }

    @Override
    Window back() {
        return CrewWindow.of(game, player, journal);
    }

    @Override
    String name() {
        return "Kto co może";
    }

    @Override
    String under() {
        return "";
    }

    // ---------------------------------------------------------------- what one sees

    @Override
    void paint(WindowArt art) {
        for (int i = 0; i < tabs(); i++) {
            double x = 7.25 + i * WIDE * 18;
            art.picture("polka_szeroka_" + (i == (ranks ? 1 : 0) ? "tak" : "nie"), 21, x);
            art.middle(WindowArt.Size.M, 24, x + WIDE * 9 - 0.25, TABS[i], WindowArt.WHITE);
        }
        art.text(WindowArt.Size.S, 41, 10, TITLE, WindowArt.GOLD);
        buttons().forEach(button -> button.paint(art));
        art.picture("notatka", 128, 7);
        if (ranks) {
            ranks(art);
        } else {
            boat(art);
        }
    }

    private int tabs() {
        return crew.isPresent() ? TABS.length : 1;
    }

    private static double column(int column) {
        return ANSWERS + column * CELL * 18;
    }

    private void boat(WindowArt art) {
        for (Kin kin : Kin.values()) {
            art.picture("kolumna_" + kin.id(), 37, column(kin.ordinal()));
        }
        for (Rights.Doing doing : Rights.Doing.values()) {
            int top = TOPS[doing.ordinal()];
            art.picture("wiersz_" + doing.id(), top, 7.25);
            for (Kin kin : Kin.values()) {
                String look =
                        Rights.open(doing, kin) ? journal.rights.of(doing, kin).id() : "nigdy";
                art.picture("prawo_" + look, top, column(kin.ordinal()));
            }
        }
        art.text(
                WindowArt.Size.S,
                130,
                13,
                visitors.isEmpty() ? "Nikogo nie ma teraz na Twojej łódce." : "Teraz przy Twojej łódce:",
                visitors.isEmpty() ? WindowArt.SOFT : WindowArt.GOLD);
        List<Visitor> shown = shown();
        for (int i = 0; i < shown.size(); i++) {
            Visitor one = shown.get(i);
            int top = BELOWS[i];
            art.picture(one.asks ? "gosc_pyta" : "gosc", top, 7.25);
            art.text(WindowArt.Size.S, top + 2, 25.75, WindowArt.cut(WindowArt.Size.S, one.nick, 67), WindowArt.WHITE);
            art.picture("rola_" + (one.asks ? "pyta_" : "") + one.kin.id(), top + 11, 25);
            if (one.asks) {
                art.picture("wpusc", top, 97.25).picture("nie_wpuszczaj", top, 133.25);
            } else if (!one.leaves) {
                art.picture("wysadz", top, 97.25);
            }
        }
    }

    private List<Visitor> shown() {
        return visitors.stream().skip((long) page * SHOWN).limit(SHOWN).toList();
    }

    private void ranks(WindowArt art) {
        Crew own = crew.orElseThrow();
        for (Rank rank : Rank.values()) {
            art.picture("kolumna_" + rank.id(), 37, column(rank.ordinal()));
            art.narrow(WindowArt.Size.S, 130, column(rank.ordinal()) + 17.5, 32, rank.label, WindowArt.SOFT);
        }
        // The last row lies below the buttons, so the heads of the columns are there once more.
        art.text(WindowArt.Size.S, 130, 13, TITLE, WindowArt.GOLD);
        for (Duty duty : Duty.values()) {
            int top = TOPS[duty.ordinal()];
            art.picture("wiersz_" + duty.id(), top, 7.25);
            for (Rank rank : Rank.values()) {
                boolean may = own.may(rank, duty);
                boolean fixed = rank == Rank.KAPITAN || !leads();
                art.picture(
                        "prawo_" + (fixed ? may ? "zawsze" : "nigdy" : may ? "tak" : "nie"),
                        top,
                        column(rank.ordinal()));
            }
        }
        for (int i = 0; i < CAPTAIN.size(); i++) {
            art.text(WindowArt.Size.S, 166 + i * 10, 13, CAPTAIN.get(i), WindowArt.SOFT);
        }
    }

    List<Button> buttons() {
        List<Button> buttons = new ArrayList<>();
        boolean more = !ranks && pages() > 1;
        if (more) {
            buttons.add(new Button(
                    Button.Place.LEFT,
                    Button.Look.NIEBIESKI,
                    "Dalej",
                    List.of("Następne osoby, " + (page + 1) + " z " + pages() + "."),
                    () -> {
                        sound(Sound.UI_BUTTON_CLICK, 1.2f);
                        again(page + 1).follow(this);
                    }));
        }
        Button.Place place = more ? Button.Place.RIGHT : Button.Place.ALL;
        String words = "Jak na początku";
        if (ranks && !leads()) {
            buttons.add(Button.closed(place, words, List.of("Zmienia tylko Kapitan.")));
        } else {
            buttons.add(new Button(
                    place, Button.Look.NIEBIESKI, words, List.of("Tabela będzie znowu taka jak na starcie."), () -> {
                        sound(Sound.UI_BUTTON_CLICK, 0.9f);
                        if (ranks) {
                            game.crews().firstRules(player);
                        } else {
                            journal.rights.reset();
                            game.save(player);
                        }
                        again(page).open();
                    }));
        }
        return buttons;
    }

    // ---------------------------------------------------------------- what one can click

    @Override
    void fill() {
        for (int i = 0; i < tabs(); i++) {
            boolean second = i == 1;
            button(
                    i * WIDE,
                    i * WIDE + WIDE - 1,
                    second ? Material.PAPER : Material.OAK_BOAT,
                    "<#8fe9ff><b>" + TABS[i],
                    List.of(
                            second
                                    ? "<gray>Co w załodze może Bosman, a co Marynarz"
                                    : "<gray>Co inni mogą na Twojej łódce"),
                    () -> {
                        sound(Sound.UI_BUTTON_CLICK, 1);
                        of(game, player, journal, second).open();
                    });
        }
        buttons().forEach(button -> button.put(this));
        if (ranks) {
            duties();
        } else {
            answers();
            guests();
        }
    }

    private void answers() {
        for (Rights.Doing doing : Rights.Doing.values()) {
            for (Kin kin : Kin.values()) {
                boolean open = Rights.open(doing, kin);
                Rights.Answer now = journal.rights.of(doing, kin);
                String word = switch (now) {
                    case TAK -> "<#8df07e>Tak";
                    case PYTA -> "<#ffc93c>Pyta Cię o zgodę";
                    case NIE -> "<#ff9a8a>Nie";
                };
                cell(
                        SLOTS[doing.ordinal()] + kin.ordinal() * CELL,
                        kin.label + ": " + doing.label,
                        open
                                ? List.of(word, "<gray>Kliknij, żeby zmienić")
                                : List.of("<#ff9a8a>Nie", "<gray>Nikt obcy nie ruszy Twojej łódki."),
                        open
                                ? () -> {
                                    journal.rights.turn(doing, kin);
                                    game.save(player);
                                    sound(Sound.UI_BUTTON_CLICK, 1.2f);
                                    again(page).follow(this);
                                }
                                : null);
            }
        }
    }

    private void duties() {
        Crew own = crew.orElseThrow();
        for (Duty duty : Duty.values()) {
            for (Rank rank : Rank.values()) {
                boolean open = rank != Rank.KAPITAN && leads();
                cell(
                        SLOTS[duty.ordinal()] + rank.ordinal() * CELL,
                        rank.label + ": " + duty.label,
                        List.of(
                                own.may(rank, duty) ? "<#8df07e>Tak" : "<#ff9a8a>Nie",
                                open
                                        ? "<gray>Kliknij, żeby zmienić"
                                        : rank == Rank.KAPITAN
                                                ? "<gray>Kapitan może wszystko."
                                                : "<gray>Zmienia tylko Kapitan."),
                        open
                                ? () -> {
                                    game.crews().rule(player, rank, duty);
                                    sound(Sound.UI_BUTTON_CLICK, 1.2f);
                                    again(page).follow(this);
                                }
                                : null);
            }
        }
    }

    private void cell(int slot, String name, List<String> lore, Runnable action) {
        button(
                slot,
                slot + CELL - 1,
                Material.PAPER,
                "<#8fe9ff><b>" + name,
                lore,
                action == null ? () -> sound(Sound.ENTITY_VILLAGER_NO, 1) : action);
    }

    private void guests() {
        List<Visitor> shown = shown();
        for (int i = 0; i < shown.size(); i++) {
            Visitor one = shown.get(i);
            int slot = BELOW + i * 9;
            List<Component> lore = Stream.of(
                            one.asks
                                    ? "<#ffc93c>Chce wejść na Twoją łódkę"
                                    : one.leaves ? "<gray>Zejdzie, gdy skończy walkę z rybą" : "<gray>Płynie z Tobą")
                    .map(Texts::item)
                    .toList();
            ItemStack head = head(game.crews().face(one.id, one.nick), one.nick, lore);
            put(slot, head, null);
            for (int more = slot + 1; more < slot + NICK && pictures; more++) {
                put(more, blank(head), null);
            }
            if (one.asks) {
                button(
                        slot + 5,
                        slot + 6,
                        Material.LIME_DYE,
                        "<#8df07e><b>Wpuść",
                        List.of(),
                        () -> with(one, guest -> game.boats().welcome(player, guest)));
                button(
                        slot + 7,
                        slot + 8,
                        Material.RED_DYE,
                        "<#ff9a8a><b>Nie",
                        List.of(),
                        () -> with(one, guest -> game.boats().refuse(player, guest)));
            } else if (!one.leaves) {
                button(
                        slot + 5,
                        slot + 8,
                        Material.RED_DYE,
                        "<#ff9a8a><b>Wysadź na brzeg",
                        List.of(
                                "<gray>Ta osoba od razu będzie na wyspie.",
                                "<gray>Wróci najwcześniej za " + Guests.ASHORE / 1200 + " minut."),
                        () -> with(one, guest -> game.boats().dismiss(player, guest)));
            }
        }
    }

    private void with(Visitor one, Consumer<Player> then) {
        Player guest = game.getServer().getPlayer(one.id);
        if (guest != null) {
            then.accept(guest);
            sound(Sound.UI_BUTTON_CLICK, 1);
        }
        again(page).open();
    }
}
