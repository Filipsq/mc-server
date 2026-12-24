package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.GuildMenu.plain;
import static pl.mchosting.server.legendy.LegendStyle.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import pl.mchosting.server.legendy.Duos.Person;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.GuildCanvas.Align;
import pl.mchosting.server.legendy.GuildCanvas.Size;

/**
 * Playing in two ({@code resourcepack/legendy_gui_duo.py}): friends and players of the server with one button each,
 * the invitations, who may send them, how it works, and the partner while the player has one. What it shows changes
 * without the player (somebody comes, answers, goes into a dungeon), so {@link #refresh} looks at it again every
 * second.
 */
final class DuoScreen extends MenuScreen {
    /** The tabs of row 0, in the order of the pack; settings have a button of their own. */
    enum Tab {
        FRIENDS(0, 2, "Znajomi"),
        PLAYERS(2, 2, "Gracze"),
        INVITES(4, 3, "Zaproszenia"),
        HELP(7, 2, "Pomoc"),
        PAIR(0, 3, "Twój duet"),
        SETTINGS(-1, 0, "Ustawienia");
        final int first, width;
        final String label;

        Tab(int first, int width, String label) {
            this.first = first;
            this.width = width;
            this.label = label;
        }
    }

    static final int ROWS = 4;
    private static final int PREVIOUS_PAGE = 46, NEXT_PAGE = 48, SEARCH = 52;
    private static final int[] OPTIONS = rect(49, 51),
            PLAN = rect(27, 29),
            TRADE = rect(30, 32),
            BEFRIEND = rect(33, 35);
    private static final int[] SPLIT = rect(36, 44);
    /** Slots of the two heads and the middle of the names under them. */
    private static final int MY_HEAD = 11, OTHER_HEAD = 15, MY_NAME = 52, OTHER_NAME = 124;

    private static final String WHITE = GuildMenu.TEXT, GREY = GuildMenu.MUTED;

    private final Duos duos;
    private Tab tab;
    private int page;
    /** What the window shows, read once each time it opens. */
    private List<Person> people = List.of();

    private String shown = "";
    private int ticks;

    DuoScreen(Menus menus, Member member, Duos duos) {
        super(menus, member);
        this.duos = duos;
        tab = duos.waiting(player) > 0 ? Tab.INVITES : Tab.FRIENDS;
    }

    // ---------------------------------------------------------------------------------- what it shows

    private Member partner() {
        Expedition room = menus.room(member);
        if (room == null || room.party.size() < 2) return null;
        return room.party.get(room.party.get(0) == member ? 1 : 0);
    }

    /** Reads the lists again and moves to a tab that makes sense now. */
    private void read() {
        boolean duo = partner() != null, lists = tab.ordinal() <= Tab.INVITES.ordinal();
        if (duo && lists) tab = Tab.PAIR;
        if (!duo && tab == Tab.PAIR) tab = Tab.FRIENDS;
        people = switch (tab) {
            case FRIENDS -> duos.friendsOf(player);
            case PLAYERS -> duos.playersFor(player);
            case INVITES -> duos.waitingFor(player);
            default -> List.of();
        };
        page = Math.clamp(page, 0, pages() - 1);
    }

    /** Everything on the window that can change by itself; the seconds of an invitation count in tens. */
    private String state() {
        Member partner = partner();
        StringBuilder all = new StringBuilder(
                tab + "|" + page + "|" + duos.waiting(player) + "|" + people.size() + "|" + online() + "|" + rows());
        if (partner != null) all.append(partner.player.getName()).append(duos.areFriends(player, partner.player));
        if (tab == Tab.INVITES)
            for (Person person : rows()) all.append('|').append(duos.seconds(player.getUniqueId(), person.id()) / 10);
        return all.toString();
    }

    /** Four times a second; the window looks at the lists again once a second. */
    void tick() {
        if (++ticks % 4 == 0) refresh();
    }

    /** Opens the window again when something on it has changed. */
    private void refresh() {
        if (player.getOpenInventory().getTopInventory() != inventory()) return;
        read();
        if (!state().equals(shown)) open();
    }

    private int pages() {
        return Math.max(1, (people.size() + ROWS - 1) / ROWS);
    }

    private List<Person> rows() {
        int from = page * ROWS;
        return people.subList(Math.min(from, people.size()), Math.min(from + ROWS, people.size()));
    }

    private long online() {
        return people.stream()
                .filter(person -> person.state() != DuoState.OFFLINE)
                .count();
    }

    // -------------------------------------------------------------------------------------- the title

    @Override
    Component title() {
        read();
        shown = state();
        if (!player.hasResourcePack()) return text(GOLD + "Duet • " + tab.label);
        GuildCanvas canvas = new GuildCanvas();
        if (tab != Tab.SETTINGS) tabs(canvas);
        int window = switch (tab) {
            case PAIR -> {
                pair(canvas);
                yield MenuArt.DUO_PAIR;
            }
            case SETTINGS -> {
                switches(canvas);
                yield MenuArt.DUO_SETTINGS;
            }
            case HELP -> MenuArt.DUO_HELP;
            default -> {
                list(canvas);
                yield MenuArt.DUO_LIST;
            }
        };
        return LegendStyle.title(player, MenuArt.window(window), canvas.build(), -1);
    }

    private List<Tab> tabRow() {
        return partner() != null
                ? List.of(Tab.PAIR, Tab.HELP)
                : List.of(Tab.FRIENDS, Tab.PLAYERS, Tab.INVITES, Tab.HELP);
    }

    private void tabs(GuildCanvas canvas) {
        for (Tab one : tabRow())
            canvas.overlay(8 + 18 * one.first, MenuArt.duoTab(one.ordinal(), one == tab), 18 * one.width - 2);
        int waiting = partner() == null ? duos.waiting(player) : 0;
        if (waiting == 0) return;
        int right = 8 + 18 * (Tab.INVITES.first + Tab.INVITES.width) - 6;
        canvas.overlay(right - MenuArt.DUO_BADGE_WIDTH / 2, MenuArt.DUO_BADGE, MenuArt.DUO_BADGE_WIDTH);
        canvas.text(Size.S, right + 1, 17, waiting > 9 ? "9" : String.valueOf(waiting), WHITE, Align.CENTER, 0);
    }

    private void list(GuildCanvas canvas) {
        String summary = switch (tab) {
            case FRIENDS -> people.isEmpty() ? "" : "online " + online() + " z " + people.size();
            case PLAYERS -> "na serwerze " + (people.size() + 1);
            default -> "";
        };
        canvas.text(Size.S, 165, 7, summary, "#C9D6F5", Align.RIGHT, 70);
        List<Person> rows = rows();
        for (int i = 0; i < rows.size(); i++) {
            Person person = rows.get(i);
            int row = i + 1, y = 17 + 18 * row;
            boolean small = tab == Tab.PLAYERS || tab == Tab.INVITES && person.state() == DuoState.JOIN;
            int width = small ? 70 : 88;
            name(canvas, 27, y + 1, person.name(), WHITE, Align.LEFT, width);
            canvas.text(Size.S, 27, y + 10, under(person), color(person), Align.LEFT, width);
            if (small)
                canvas.overlay(
                        MenuArt.DUO_SMALL_X,
                        tab == Tab.INVITES
                                ? MenuArt.duoRefuse(row)
                                : person.friend() ? MenuArt.duoFriend(row) : MenuArt.duoAdd(row),
                        MenuArt.DUO_SMALL_WIDTH);
            canvas.overlay(MenuArt.DUO_BUTTON_X, MenuArt.duoButton(person.state(), row), MenuArt.BUTTON_WIDTH);
        }
        if (rows.isEmpty()) {
            String[] words = nobody();
            canvas.text(Size.M, 88, 57, words[0], WHITE, Align.CENTER, 156);
            canvas.text(Size.S, 88, 76, words[1], GREY, Align.CENTER, 156);
        }
        if (pages() > 1) canvas.text(Size.S, 52, 113, (page + 1) + "/" + pages(), GREY, Align.CENTER, 17);
    }

    /** A nick of at most 16 letters in the size that shows all of it. */
    private static void name(GuildCanvas canvas, int x, int y, String name, String color, Align align, int width) {
        boolean fits = GuildCanvas.width(Size.M, name) <= width;
        canvas.text(fits ? Size.M : Size.S, x, fits ? y : y + 1, name, color, align, width);
    }

    /** What an empty list says: that nobody is there, and what a click on it does. */
    private String[] nobody() {
        return switch (tab) {
            case FRIENDS -> new String[] {"Nie masz jeszcze znajomych", "Kliknij tutaj i wybierz kogoś z serwera."};
            case PLAYERS -> new String[] {"Nie ma tu teraz nikogo więcej", "Zaprosisz kogoś, gdy wejdzie na serwer."};
            default -> new String[] {"Żadne zaproszenie nie czeka", "Tu odpowiesz, gdy ktoś Cię zaprosi."};
        };
    }

    private String under(Person person) {
        if (tab != Tab.INVITES) return person.place();
        int seconds = duos.seconds(player.getUniqueId(), person.id());
        return (person.state() == DuoState.JOIN ? "zaprasza Cię, " : "zaproszenie, ") + seconds + " s";
    }

    private String color(Person person) {
        if (tab == Tab.INVITES) return person.state() == DuoState.JOIN ? GuildMenu.GOLD : GREY;
        if (person.state() == DuoState.OFFLINE) return GREY;
        return menus.room(person.id()) != null
                ? person.state() == DuoState.TAKEN || person.state() == DuoState.FIGHTING ? GREY : GuildMenu.SUCCESS
                : "#7FE3FF";
    }

    private void pair(GuildCanvas canvas) {
        Player other = partner().player;
        name(canvas, MY_NAME, 58, player.getName(), GuildMenu.TURQUOISE, Align.CENTER, 70);
        name(canvas, OTHER_NAME, 58, other.getName(), WHITE, Align.CENTER, 70);
        canvas.overlay(
                MenuArt.DUO_BUTTON_X,
                duos.areFriends(player, other) ? MenuArt.DUO_BEFRIENDED : MenuArt.DUO_BEFRIEND,
                MenuArt.BUTTON_WIDTH);
    }

    private void switches(GuildCanvas canvas) {
        DuoPrivacy privacy = duos.privacy(player);
        boolean[] on = {privacy.friends(), privacy.others(), privacy.walkIn()};
        for (int i = 0; i < on.length; i++)
            canvas.overlay(MenuArt.DUO_SWITCH_X, MenuArt.duoSwitch(on[i], i + 1), MenuArt.DUO_SWITCH_WIDTH);
    }

    // ---------------------------------------------------------------------------------------- the items

    @Override
    void fill() {
        if (tab == Tab.SETTINGS) {
            settings();
            back("duet", () -> show(partner() != null ? Tab.PAIR : Tab.FRIENDS));
            close();
            return;
        }
        for (Tab one : tabRow())
            area(
                    rect(one.first, one.first + one.width - 1),
                    item(one == tab ? Material.PINK_DYE : Material.GRAY_DYE)
                            .name((one == tab ? GOLD : TEXT) + one.label)
                            .line(about(one))
                            .hidden(player)
                            .build(),
                    () -> show(one));
        switch (tab) {
            case PAIR -> pair();
            case HELP -> help();
            default -> list();
        }
        area(
                OPTIONS,
                item(Material.COMPARATOR)
                        .name(GOLD + "Ustawienia zaproszeń")
                        .line("Wybierz, kto może Cię zapraszać:")
                        .line("znajomi, inni gracze albo nikt.")
                        .action("LPM", "otwórz ustawienia")
                        .hidden(player)
                        .build(),
                () -> show(Tab.SETTINGS));
        back("menu Legend", () -> menus.home(member));
        close();
    }

    private void show(Tab next) {
        if (next != tab) page = 0;
        tab = next;
        ping();
        open();
    }

    private String about(Tab one) {
        return switch (one) {
            case FRIENDS -> "Twoi znajomi i to, gdzie teraz grają.";
            case PLAYERS -> "Wszyscy, którzy są teraz na serwerze.";
            case INVITES -> "Kto Cię zaprasza i kogo zapraszasz Ty.";
            case HELP -> "Jak działa duet, w czterech krokach.";
            case PAIR -> "Z kim teraz grasz.";
            case SETTINGS -> "Kto może Cię zapraszać.";
        };
    }

    private void list() {
        List<Person> rows = rows();
        for (int i = 0; i < rows.size(); i++) row(9 * (i + 1), rows.get(i));
        if (rows.isEmpty()) {
            String[] words = nobody();
            area(
                    rect(9, 44),
                    item(Material.PAPER)
                            .name(TEXT + words[0])
                            .line(words[1])
                            .hidden(player)
                            .build(),
                    tab == Tab.FRIENDS ? () -> show(Tab.PLAYERS) : null);
        }
        int last = pages() - 1;
        if (page > 0) put(PREVIOUS_PAGE, page(player, false, page - 1, pages()), () -> turn(-1));
        if (page < last) put(NEXT_PAGE, page(player, true, page + 1, pages()), () -> turn(1));
        put(
                SEARCH,
                item(Material.SPYGLASS)
                        .name(TURQUOISE + "Zaproś po nicku")
                        .line("Dla gracza, którego nie widzisz na liście.")
                        .action("LPM", "wpisz nick na czacie")
                        .hidden(player)
                        .build(),
                () -> {
                    ping();
                    player.closeInventory();
                    player.sendMessage(text(TURQUOISE + "[Kliknij tutaj i dopisz nick gracza]")
                            .clickEvent(ClickEvent.suggestCommand("/legendy zapros ")));
                });
    }

    private void turn(int by) {
        page += by;
        ping();
        open();
    }

    /** One person: the head, the words beside it and the button all do the same, only the small sign is on its own. */
    private void row(int first, Person person) {
        DuoState state = person.state();
        var item = item(button(state))
                .name(TEXT + "<nick>", Placeholder.unparsed("nick", person.name()))
                .line(person.friend() ? SUCCESS + "♥ Twój znajomy" : "Gracz z serwera")
                .line(TEXT + "<place>", Placeholder.unparsed("place", person.place()))
                .line(why(person));
        String does = switch (state) {
            case INVITE -> "zaproś do duetu";
            case SENT -> "cofnij zaproszenie";
            case JOIN -> "dołącz do duetu";
            default -> null;
        };
        if (does != null) item.action("LPM", does);
        Runnable act = does == null ? null : () -> act(person);
        boolean small = tab == Tab.PLAYERS && !person.friend() || tab == Tab.INVITES && state == DuoState.JOIN;
        put(first, head(person.id(), person.name(), item), act);
        ItemStack side = item.hidden(player).build();
        for (int slot = first + 1; slot < first + 9; slot++)
            if (!small || slot != first + 5) put(slot, side.clone(), act);
        if (!small) return;
        if (tab == Tab.INVITES)
            put(
                    first + 5,
                    item(Material.BARRIER)
                            .name(ERROR + "Odrzuć zaproszenie")
                            .line("Przez 2 minuty ten gracz Cię nie zaprosi.")
                            .action("LPM", "odrzuć")
                            .hidden(player)
                            .build(),
                    () -> {
                        ping();
                        duos.refuse(player, person.id());
                        open();
                    });
        else put(first + 5, befriend(person.name()).hidden(player).build(), () -> befriend(person.id()));
    }

    private LegendStyle.Builder befriend(String name) {
        return item(Material.LIME_DYE)
                .name(SUCCESS + "Dodaj do znajomych")
                .line("Zawsze zobaczysz, czy <nick> gra", Placeholder.unparsed("nick", name))
                .line("i zaprosisz jednym kliknięciem.")
                .action("LPM", "wyślij prośbę");
    }

    private void befriend(UUID id) {
        ping();
        duos.friends().ifPresent(friends -> friends.request(player.getUniqueId(), id));
        refresh();
    }

    /** One line about what can be done now, or why not. */
    private String why(Person person) {
        return switch (person.state()) {
            case INVITE -> "Zaproszenie czeka 2 minuty.";
            case SENT -> "Czeka na odpowiedź jeszcze " + duos.seconds(player.getUniqueId(), person.id()) + " s.";
            case JOIN -> GOLD + "Zaprasza Cię! Jeszcze " + duos.seconds(player.getUniqueId(), person.id()) + " s.";
            case FIGHTING -> "Jest na wyprawie. Zaprosisz po powrocie.";
            case TAKEN -> "Gra już z kimś w duecie.";
            case CLOSED -> "Nie przyjmuje teraz takich zaproszeń.";
            case OFFLINE -> "Zaprosisz, gdy wejdzie na serwer.";
        };
    }

    private static Material button(DuoState state) {
        return switch (state) {
            case INVITE -> Material.LIME_DYE;
            case SENT -> Material.YELLOW_DYE;
            case JOIN -> Material.LIGHT_BLUE_DYE;
            default -> Material.GRAY_DYE;
        };
    }

    private void act(Person person) {
        boolean done;
        switch (person.state()) {
            case SENT -> {
                duos.cancel(player, person.id());
                done = true;
            }
            case JOIN -> {
                ping();
                duos.accept(player, person.id());
                // In the other Colosseum by now, or told why not.
                refresh();
                return;
            }
            default -> done = duos.invite(player, person.id());
        }
        if (done) ping();
        else player.playSound(player, org.bukkit.Sound.ENTITY_VILLAGER_NO, .6f, 1f);
        refresh();
    }

    /** The head of a player with the description of {@code item}. */
    private static ItemStack head(UUID id, String name, LegendStyle.Builder item) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        head.setItemMeta(item.build().getItemMeta());
        head.editMeta(SkullMeta.class, meta -> {
            Player online = Bukkit.getPlayer(id);
            meta.setPlayerProfile(online != null ? online.getPlayerProfile() : Bukkit.createProfile(id, name));
        });
        return head;
    }

    // --------------------------------------------------------------------------------------- the pair

    private void pair() {
        Player other = partner().player;
        String name = other.getName();
        put(
                MY_HEAD,
                head(
                        player.getUniqueId(),
                        player.getName(),
                        item(Material.PLAYER_HEAD).name(TURQUOISE + "Ty")),
                (Runnable) null);
        put(
                OTHER_HEAD,
                head(
                        other.getUniqueId(),
                        name,
                        item(Material.PLAYER_HEAD)
                                .name(TEXT + "<nick>", Placeholder.unparsed("nick", name))
                                .line("Twój partner w duecie.")),
                (Runnable) null);
        area(
                PLAN,
                item(Material.FILLED_MAP)
                        .name(GOLD + "Mapa lochów")
                        .line("Loch zaczyna się dla Was obojga,")
                        .line("gdy jedno z Was w niego wejdzie.")
                        .action("LPM", "otwórz mapę")
                        .hidden(player)
                        .build(),
                () -> menus.map(member));
        area(
                TRADE,
                item(Material.EMERALD)
                        .name(TURQUOISE + "Wymiana kompanów")
                        .line("Zapasowe kopie zamienisz z partnerem:")
                        .line("każdy daje jedną, a potem oboje się zgadzacie.")
                        .action("LPM", "otwórz wymianę")
                        .hidden(player)
                        .build(),
                () -> menus.trade(member, new PaintedScreen.Way("Duet", this::open)));
        boolean friends = duos.areFriends(player, other);
        area(
                BEFRIEND,
                (friends
                                ? item(Material.PINK_DYE)
                                        .name(SUCCESS + "♥ Jesteście znajomymi")
                                        .line("Masz tego gracza na liście znajomych.")
                                : befriend(name))
                        .hidden(player)
                        .build(),
                friends ? null : () -> befriend(other.getUniqueId()));
        area(
                SPLIT,
                item(Material.OAK_DOOR)
                        .name(ERROR + "Zakończ duet")
                        .line("Wracasz do swojego Koloseum,")
                        .line("a partner zostaje w swoim.")
                        .line("Nikt nie traci postępów.")
                        .action("LPM", "zakończ duet")
                        .hidden(player)
                        .build(),
                () -> duos.split(player));
    }

    // ------------------------------------------------------------------------------ settings and help

    private void settings() {
        DuoPrivacy now = duos.privacy(player);
        option(1, now.friends(), "Zaproszenia od znajomych", "Osoby z Twojej listy znajomych.", now.toggleFriends());
        option(2, now.others(), "Zaproszenia od innych graczy", "Wszyscy spoza listy znajomych.", now.toggleOthers());
        option(
                3,
                now.walkIn(),
                "Znajomi wchodzą bez pytania",
                "Przez menu znajomych, gdy stoisz sam w Koloseum.",
                now.toggleWalkIn());
    }

    private void option(int row, boolean on, String name, String what, DuoPrivacy next) {
        area(
                rect(9 * row, 9 * row + 8),
                item(on ? Material.LIME_DYE : Material.GRAY_DYE)
                        .name((on ? SUCCESS : ERROR) + name + (on ? " • TAK" : " • NIE"))
                        .line(what)
                        .action("LPM", on ? "wyłącz" : "włącz")
                        .hidden(player)
                        .build(),
                () -> {
                    duos.privacy(player, next);
                    ping();
                    open();
                });
    }

    private void help() {
        step(1, "1. Kliknij „Zaproś”", "W zakładce Znajomi albo Gracze.", "Lupa na dole zaprasza po nicku.");
        step(2, "2. Drugi gracz klika „Dołącz”", "Na czacie albo w zakładce Zaproszenia.", "Ma na to 2 minuty.");
        step(
                3,
                "3. Wybierzcie loch na mapie",
                "Loch musi mieć odblokowany każdy z Was.",
                "Wrogowie mają o 60% więcej zdrowia.");
        step(
                4,
                "4. Nagrody dostaje każdy z Was",
                "Gdy partner upadnie, kucnij obok niego:",
                "raz na walkę możesz go uratować.");
    }

    private void step(int row, String name, String... lines) {
        var item = item(Material.PAPER).name(GOLD + name);
        for (String line : lines) item.line(line);
        area(rect(9 * row, 9 * row + 8), item.hidden(player).build(), (Runnable) null);
    }

    // ------------------------------------------------------------------------ the tile of the main menu

    /** The tile "Duet" of the main menu, for a click that opens this window ({@link Menus#duo}). */
    static ItemStack tile(Menus menus, Member member) {
        Player player = member.player;
        Expedition room = menus.room(member);
        int waiting = menus.duos.waiting(player);
        List<Component> partner = new ArrayList<>();
        if (room != null)
            for (Member other : room.party)
                if (other != member) partner.add(plain(TEXT + "<v0>", other.player.getName()));
        var item = item(Material.NAME_TAG).name(INFO + "Duet");
        if (!partner.isEmpty())
            item.line(SUCCESS + "✓ Grasz z: <partner>", Placeholder.component("partner", partner.getFirst()))
                    .action("LPM", "zobacz duet");
        else {
            if (waiting > 0) item.line(GOLD + "Czekające zaproszenia: " + waiting);
            item.line("Zaproś znajomego albo gracza z serwera")
                    .line("i idźcie do lochu we dwoje.")
                    .action("LPM", waiting > 0 ? "odpowiedz na zaproszenie" : "wybierz, z kim grasz");
        }
        return item.hidden(player).build();
    }
}
