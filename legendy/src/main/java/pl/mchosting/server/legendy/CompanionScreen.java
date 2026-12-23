package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import pl.mchosting.server.legendy.CompanionBook.Filter;
import pl.mchosting.server.legendy.CompanionBook.Sort;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.MenuArt.Align;
import pl.mchosting.server.legendy.Roster.TeamChange;
import pl.mchosting.server.legendy.SynergyView.Bond;

/**
 * The companion menu ("Pomocnicy"), rebuilt after Fiq's test of 2026-12-20: fewer frames and colours, one clear
 * action per click. Six views share the team row on top and the tabs at the bottom:
 *
 * <ul>
 *   <li>{@link Mode#MINE} the team, its synergies in one strip, and only the owned companions;
 *   <li>{@link Mode#DETAIL} the owned list on the left and the chosen companion on the right with one big button
 *       (WYPOSAŻ, ZAMIEŃ or ZDEJMIJ);
 *   <li>{@link Mode#CATALOG} every companion with filter and sort;
 *   <li>{@link Mode#SYNERGY} one card per synergy, active first, then the ones the collection can turn on;
 *   <li>{@link Mode#SWAP} the comparison before a swap (power and synergies before and after); nothing changes until
 *       ZAMIEŃ;
 *   <li>{@link Mode#PLAN} "Dobierz drużynę": the recommended team ({@link TeamPlanner}, worked out off the server
 *       thread) against the current one.
 * </ul>
 *
 * <p>Art and glyphs: {@code resourcepack/legendy_gui_team.py} (slots and code points must match). While a view is
 * open the hotbar takes part: a click on a companion there (slots 1..4) takes it off the team. Every change saves
 * the roster, updates the hotbar and the companions that follow the player, and opens a fresh window, so a click on
 * the old one can never act twice.
 */
final class CompanionScreen implements Screen {
    /** What the plugin does for the menu. */
    interface Host {
        void home(Member member);

        void offersChanged(Expedition room, Member actor);

        void evolved(Member member, int hero);

        /** Opens "Ustawienia kompanów". */
        void settings(Member member);

        /** The plugin, for the planner's async task. */
        Plugin plugin();
    }

    /** The player's choices in this menu while they stay in the Colosseum. */
    static final class View {
        Filter filter = Filter.ALL;
        Sort sort = Sort.POWER;
        /** Page of the catalog. */
        int page;
        /** Page of the owned list (MINE and DETAIL). */
        int mine;
        /** Page of the synergy cards. */
        int cards;
        /** Show this companion's page on the next open (after hatching), or -1. */
        int focus = -1;
        /** A synergy picked on its card: its companions are marked in MINE until another view opens. */
        Bond highlight;
        /** How far the portrait of the card has turned (0..SPIN - 1): the same side stays in front on the next open. */
        int turn;
        /** The list the companion's card (DETAIL) was opened from: its door returns there. */
        Mode origin = Mode.MINE;
    }

    enum Mode {
        MINE,
        DETAIL,
        CATALOG,
        SYNERGY,
        SWAP,
        PLAN
    }

    // Slots (see legendy_gui_team.py, "windows v2").
    static final int[] TEAM = {2, 3, 4};
    static final int TRADE = 5;
    static final int[] PLAN_BUTTON = {6, 7, 8};
    private static final int[] STRIP = {9, 11, 13, 15};
    private static final int SETTINGS = 17;
    private static final int TAB_BACK = 45, PREVIOUS_PAGE = 46, NEXT_PAGE = 53;
    private static final int[] TAB_MINE = {47, 48}, TAB_CATALOG = {49, 50}, TAB_SYNERGY = {51, 52};
    private static final int PORTRAIT = 15, EVOLVE = 32, ELEMENT = 35;
    /** Beside the portrait: stop or go on turning, and one step by hand while it stands still. */
    static final int SPIN_BUTTON = 26, STEP_BUTTON = 23;

    private static final int[] PORTRAIT_AREA = {15, 16, 24, 25}, POWER = {33, 34}, ACTION = {41, 42, 43, 44};
    private static final int FILTER = 0, SORT = 1;
    private static final int[] CANCEL = {45, 46, 47, 48}, CONFIRM = {50, 51, 52, 53};
    private static final int[] BANNER = {36, 37, 38, 39, 40, 41, 42, 43, 44};
    private static final int CARDS = 5;
    /** Names in the title bar end at x = 170; there is this much room beside "POMOCNICY" and beside "ZAMIANA". */
    static final int HEADING_RIGHT = 170, HEADING_CARD = 110, HEADING_SWAP = 119;

    // Glyphs of the team area (legendy_gui_team.py).
    private static final int CHECK_ROWS = 0xE600, ACTIONS = 0xE608, BOND_NAMES = 0xE610, BOND_STATES = 0xE640;
    private static final int BANNERS = 0xE660, FRAMES = 0xE780, CHIPS = 0xE760, PAIR_CHIPS = 0xE772;
    private static final int FRAME_SELECTED = 1, FRAME_SWAP = 2, FRAME_MATCH = 5, FRAME_UNKNOWN = 7;
    private static final int ACTION_EQUIP = 0, ACTION_SWAP = 1, ACTION_REMOVE = 2, ACTION_PICK = 3;
    private static final int BANNER_GAIN = 0, BANNER_LOSS = 1, BANNER_MIXED = 2, BANNER_NONE = 3;

    static final String[] ELEMENT_COLORS = {"<#FF7A1A>", "<#7DF2D0>", "<#4AC8F0>", "<#FFE64A>", "<#8FD8FF>", "<#A66AFF>"
    };
    static final String[] ELEMENT_ICONS = {"fire", "wind", "water", "storm", "ice", "shadow"};
    static final String[] PAIR_ICONS = {"tornado", "chain", "eclipse"};

    private final Member member;
    private final Expedition room;
    private final Host host;
    private final Roster roster;
    private final Player player;
    private final Mode mode;
    /** DETAIL and SWAP: the companion shown (SWAP: the one coming in). */
    private final int selected;
    /** DETAIL: waiting for a team place to replace with {@code selected}. SWAP: the one going out. */
    private final int other;
    /** PLAN: the recommended team. */
    private final List<Integer> plan;

    private final ItemStack[] items = new ItemStack[54];
    private final MenuArt.Title title;
    private final Inventory inventory;
    private final java.util.Map<Integer, Runnable> clicks = new java.util.HashMap<>();
    private final java.util.Map<Integer, java.util.function.Consumer<Click>> rich = new java.util.HashMap<>();

    private CompanionScreen(
            Member member, Expedition room, Host host, Mode mode, int selected, int other, List<Integer> plan) {
        this.member = member;
        this.room = room;
        this.host = host;
        this.roster = member.roster;
        this.player = member.player;
        this.mode = mode;
        this.selected = selected;
        this.other = other;
        this.plan = plan;
        this.title = new MenuArt.Title(LegendStyle.TEAM + 4 * mode.ordinal(), true);
        if (mode != Mode.MINE) view().highlight = null;
        View view = view();
        if (view.focus >= 0) {
            view.mine = Math.max(0, mineList().indexOf(view.focus)) / perPage();
            view.focus = -1;
        }
        switch (mode) {
            case MINE -> fillMine();
            case DETAIL -> fillDetail();
            case CATALOG -> fillCatalog();
            case SYNERGY -> fillSynergies();
            case SWAP -> fillSwap();
            case PLAN -> fillPlan();
        }
        inventory = Bukkit.createInventory(null, 54, title.build(player, fallback()));
        inventory.setContents(items);
    }

    private String fallback() {
        return switch (mode) {
            case MINE, DETAIL ->
                "<white><bold>Pomocnicy</bold> <gray>• drużyna " + roster.team.size() + "/" + Roster.TEAM_MAX;
            case CATALOG -> "<white><bold>Katalog</bold> <gray>• pomocnicy";
            case SYNERGY -> "<white><bold>Synergie</bold>";
            case SWAP -> "<white><bold>Zamiana</bold>";
            case PLAN -> "<white><bold>Dobierz drużynę</bold>";
        };
    }

    @Override
    public Inventory inventory() {
        return inventory;
    }

    /** Opens the companion menu (MINE), or the same view again when the player already looks at it. */
    static void open(Member member, Expedition room, Host host) {
        if (member.screen instanceof CompanionScreen open
                && member.player.getOpenInventory().getTopInventory() == open.inventory()) {
            open.show(open.mode, open.selected, open.other, open.plan);
            return;
        }
        // A companion to show (the hatch result's "Pomocnicy"): straight to its panel, where WYPOSAŻ or ZAMIEŃ waits.
        int focus = member.companions.focus;
        if (focus >= 0 && member.roster.owns(focus)) {
            member.companions.focus = -1;
            detail(member, room, host, focus);
            return;
        }
        Screens.show(member, new CompanionScreen(member, room, host, Mode.MINE, -1, -1, null));
    }

    /** Opens the companion's panel (after hatching: "Pomocnicy" from the result screen). */
    static void detail(Member member, Expedition room, Host host, int id) {
        Screens.show(
                member,
                member.roster.owns(id)
                        ? new CompanionScreen(member, room, host, Mode.DETAIL, id, -1, null)
                        : new CompanionScreen(member, room, host, Mode.MINE, -1, -1, null));
    }

    static boolean isOpen(Member member) {
        return member.screen instanceof CompanionScreen open
                && member.player.getOpenInventory().getTopInventory() == open.inventory();
    }

    /** Steps of one turn of the portrait (legendy_gui_team.py, SPIN). */
    static final int SPIN = 12;

    /** The player's choice to keep portraits still, saved with their other settings (0: they turn). */
    private static final String STILL = "portrait_still";

    /** The companion's card: the portrait item that turns, or null. */
    private ItemStack turning;

    /** Turns the portrait of the companion's card one step; the plugin calls it every 5 ticks while it is open. */
    void spin() {
        if (turning != null && !still()) step();
    }

    /** Whether the player stopped the portraits (Fiq 2026-12-23: "nie mogę go zatrzymać"). */
    private boolean still() {
        return Plaza.get(member, STILL) != 0;
    }

    private void step() {
        view().turn = (view().turn + 1) % SPIN;
        if (player.hasResourcePack()) inventory.setItem(PORTRAIT, turned());
    }

    /** The portrait as far turned as it is now. */
    private ItemStack turned() {
        ItemStack item = turning.clone();
        item.editMeta(meta -> {
            var data = meta.getCustomModelDataComponent();
            data.setFloats(List.of((float) view().turn));
            meta.setCustomModelDataComponent(data);
        });
        return item;
    }

    /** A click on the portrait or the buttons beside it: left stops it or lets it go on, right turns it by hand. */
    private void portraitClick(Click click) {
        boolean still = still(), byHand = click.right();
        if (byHand) step();
        sound(Sound.UI_BUTTON_CLICK, byHand ? 1.5f : 1.2f);
        if (byHand && still) return;
        Plaza.set(member, STILL, still ? 0 : 1);
        reopen();
    }

    /** The two buttons in the corners of the portrait, only with the pack: without it nothing turns. */
    private void spinButtons() {
        if (!player.hasResourcePack()) return;
        boolean still = still();
        set(
                SPIN_BUTTON,
                item(Material.CLOCK)
                        .model(player, "team", still ? "spin_play" : "spin_pause")
                        .name(still ? SUCCESS + "Obracaj dalej" : GOLD + "Zatrzymaj obracanie")
                        .line("Zapamiętam to dla wszystkich pomocników.")
                        .action("LPM", still ? "pomocnik znów się kręci" : "pomocnik stoi w miejscu")
                        .action("PPM", "obróć o kawałek")
                        .build(),
                this::portraitClick);
        if (still)
            set(
                    STEP_BUTTON,
                    item(Material.ARROW)
                            .model(player, "team", "spin_step")
                            .name(TURQUOISE + "Obróć")
                            .line("Obejrzyj pomocnika z każdej strony.")
                            .action("Kliknij", "obróć o kawałek")
                            .build(),
                    click -> {
                        step();
                        sound(Sound.UI_BUTTON_CLICK, 1.5f);
                    });
    }

    private void show(Mode next, int id, int with, List<Integer> team) {
        if (next == Mode.DETAIL && (mode == Mode.MINE || mode == Mode.CATALOG || mode == Mode.SYNERGY))
            view().origin = mode;
        Screens.show(member, new CompanionScreen(member, room, host, next, id, with, team));
    }

    private void reopen() {
        show(mode, selected, other, plan);
    }

    // ------------------------------------------------------------------------------------------ helpers

    private View view() {
        return member.companions;
    }

    private void set(int slot, ItemStack item, Runnable click) {
        items[slot] = item;
        if (click != null) clicks.put(slot, click);
    }

    private void set(int slot, ItemStack item, java.util.function.Consumer<Click> click) {
        items[slot] = item;
        if (click != null) rich.put(slot, click);
    }

    private void area(int[] slots, ItemStack item, Runnable click) {
        for (int slot : slots) set(slot, item.clone(), click);
    }

    private ItemStack hidden(Builder b) {
        return b.hidden(player).build();
    }

    private static int slotX(int slot) {
        return 7 + slot % 9 * 18;
    }

    private void frame(int state, int slot) {
        if (player.hasResourcePack()) title.overlay((char) (FRAMES + state * 8 + slot / 9), 20, slotX(slot) - 1);
    }

    private void check(int slot) {
        if (player.hasResourcePack()) title.overlay((char) (CHECK_ROWS + slot / 9), 7, slotX(slot) + 11);
    }

    private void overlay(int code, int width, int x) {
        if (player.hasResourcePack()) title.overlay((char) code, width, x);
    }

    private int teamPower(List<Integer> team) {
        return team.stream().mapToInt(roster::power).sum();
    }

    static String element(int hero) {
        return String.join(
                " ",
                Affinity.all(hero).stream()
                        .map(a -> ELEMENT_COLORS[a.ordinal()] + "◆ " + a.label)
                        .toList());
    }

    private static String rank(int hero) {
        int rank = Roster.rank(hero);
        return "<" + Roster.COLORS[rank] + ">" + Roster.RANKS[rank];
    }

    private static String name(Roster r, int hero) {
        int rank = Roster.rank(hero);
        String stars = r.owns(hero) && r.stars[hero] > 0 ? " " + GOLD + Roster.upgrade(r.stars[hero]) : "";
        return "<" + Roster.COLORS[rank] + ">" + Roster.NAMES[hero] + stars;
    }

    /** The companion's name for the title bar, in the colour of its rarity. */
    private static MenuArt.Words words(int hero) {
        return new MenuArt.Words(Roster.NAMES[hero], Roster.COLORS[Roster.rank(hero)]);
    }

    static String filterIcon(Filter f) {
        return switch (f) {
            case ALL -> "all";
            case MINE -> "mine";
            case MISSING -> "missing";
            case ULTIMATE -> "ultimate";
            default -> ELEMENT_ICONS[f.element.ordinal()];
        };
    }

    private String modelSuffix(int id) {
        return "h" + id + (roster.stars[id] > 0 ? "_s" + roster.stars[id] : "");
    }

    /** The companion's model with a full description; the caller adds the actions. */
    private Builder hero(int id) {
        Builder b;
        Ultimate ultimate = Ultimate.of(id);
        if (roster.owns(id)) {
            b = item(Material.AMETHYST_SHARD)
                    .model(new NamespacedKey("mchosting", "legendy/" + modelSuffix(id)))
                    .name(name(roster, id));
            if (ultimate != null) b.line(TEXT + ultimate.title);
            b.line(element(id) + MUTED + " • " + rank(id) + MUTED + " • ulepszenie " + (roster.stars[id] + 1))
                    .line(TEXT + "Siła " + roster.power(id) + MUTED + " • poziom " + roster.level(id) + " • odnowienie "
                            + Affinity.cooldown(roster, id) / 4 + " s")
                    .line(TEXT + Technique.of(id).name())
                    .line(MUTED + Technique.of(id).description(roster.stars[id]))
                    .skills(id);
            if (roster.copies[id] > 0) b.line("Kopie: " + TEXT + roster.copies[id]);
            int place = roster.team.indexOf(id);
            if (place >= 0) b.line(SUCCESS + "✓ W drużynie • klawisz " + (place + 2));
        } else {
            CompanionBook.Source source = CompanionBook.source(id);
            b = item(Material.GRAY_DYE)
                    .model(new NamespacedKey("mchosting", "legendy/shadow_h" + id))
                    .name(LOCKED + "? " + MUTED + Roster.NAMES[id] + (ultimate == null ? "" : ", " + ultimate.title))
                    .line(element(id) + MUTED + " • " + rank(id))
                    .line(LOCKED + "✗ Jeszcze nieodkryty");
            if (source != null)
                b.line(TEXT + "Skąd: " + GOLD + "Jajo " + (source.egg() + 1) + " • " + Atlas.SIGILS[source.egg() % 10]
                        + MUTED + " (" + Atlas.REGIONS[source.egg() / 10] + "), szansa "
                        + CompanionBook.percent(source.chance()));
            else
                b.line(TEXT + "Skąd: " + GOLD + UltimateEgg.NAME)
                        .line(MUTED + "Skorupki do niego dają Próby Mistrzów po lochu 50.")
                        .skills(id);
        }
        return b;
    }

    private static String bondEffect(Bond bond, int power) {
        return bond.pair() != null
                ? SynergyView.pairEffect(bond.pair(), power)
                : SynergyView.trioEffect(bond.element(), power);
    }

    /** The strongest power among the team members a bond uses (its effect scales with it). */
    private int bondPower(List<Integer> team, Bond bond) {
        return team.stream()
                .filter(id -> matches(bond, id))
                .mapToInt(roster::power)
                .max()
                .orElse(0);
    }

    // ------------------------------------------------------------------------------------------ shared rows

    /** Row 0: team places 2..4, the duo trade (5) and DOBIERZ (6-8). */
    private void teamRow() {
        for (int i = 0; i < TEAM.length; i++) {
            int slot = TEAM[i];
            if (i >= roster.team.size()) {
                set(
                        slot,
                        item(Material.LIME_STAINED_GLASS_PANE)
                                .model(player, "team", "add")
                                .name(TURQUOISE + "+ Wolne miejsce")
                                .line("Kliknij pomocnika na liście, a potem WYPOSAŻ.")
                                .build(),
                        (Runnable) null);
                continue;
            }
            int id = roster.team.get(i);
            Builder b = hero(id);
            if (mode == Mode.DETAIL && other >= 0) {
                frame(FRAME_SWAP, slot);
                b.blank().line(GOLD + "Zastąp go: " + name(roster, selected)).action("LPM", "porównaj i zamień");
                set(slot, b.build(), () -> show(Mode.SWAP, selected, id, null));
                continue;
            }
            if (id == selected && mode == Mode.DETAIL) frame(FRAME_SELECTED, slot);
            b.blank()
                    .action("LPM", "karta pomocnika")
                    .action("PPM", roster.team.size() > 1 ? "zdejmij z drużyny" : "ostatni pomocnik zostaje");
            set(slot, b.build(), click -> {
                if (click.right()) change(roster.unequip(id), id, mode == Mode.DETAIL ? selected : -1);
                else show(Mode.DETAIL, id, -1, null);
            });
        }
        set(TRADE, trade(), this::tradeClick);
        ItemStack planner = hidden(item(Material.NETHER_STAR)
                .name(GOLD + "Dobierz drużynę")
                .line("Rekomendowany skład z Twoich pomocników:")
                .line("siła każdego i premie synergii (trio, pary).")
                .line("Najpierw zobaczysz porównanie, nic się nie zmieni.")
                .action("LPM", "zaproponuj skład"));
        area(PLAN_BUTTON, planner, this::planTeam);
    }

    /** Row 5: the door out, then the three tabs between the arrows: previous page on their left, next on their right. */
    private void tabs(Runnable previous, Runnable next, String page) {
        // The door goes one step back (Fiq 2026-12-21): from a companion's card to the list it was opened from,
        // from a list to the Legends menu.
        if (mode == Mode.DETAIL && other >= 0)
            set(TAB_BACK, back(player, "karta pomocnika"), () -> show(Mode.DETAIL, selected, -1, null));
        else if (mode == Mode.DETAIL) {
            Mode origin = view().origin;
            String where = switch (origin) {
                case CATALOG -> "Katalog";
                case SYNERGY -> "Synergie";
                default -> "Moi pomocnicy";
            };
            set(TAB_BACK, back(player, where), () -> show(origin, -1, -1, null));
        } else set(TAB_BACK, back(player, "Menu Legend"), () -> host.home(member));
        area(
                TAB_MINE,
                hidden(item(Material.AMETHYST_SHARD)
                        .name(TURQUOISE + "Moje")
                        .line("Drużyna i Twoi pomocnicy.")
                        .action("LPM", "otwórz")),
                () -> show(Mode.MINE, -1, -1, null));
        area(
                TAB_CATALOG,
                hidden(item(Material.BOOK)
                        .name(TURQUOISE + "Katalog")
                        .line("Wszyscy pomocnicy gry, z filtrem.")
                        .line("Nieodkryci: skąd ich zdobyć.")
                        .action("LPM", "otwórz")),
                () -> show(Mode.CATALOG, -1, -1, null));
        area(
                TAB_SYNERGY,
                hidden(item(Material.NETHER_STAR)
                        .name(TURQUOISE + "Synergie")
                        .line("Karty synergii: aktywne, możliwe, reszta.")
                        .action("LPM", "otwórz")),
                () -> show(Mode.SYNERGY, -1, -1, null));
        arrow(PREVIOUS_PAGE, "previous", "Poprzednia strona", "To jest pierwsza strona.", page, previous);
        arrow(NEXT_PAGE, "next", "Następna strona", "To jest ostatnia strona.", page, next);
    }

    /** A page arrow; pale at the end of the list, so that the row looks the same on every page. */
    private void arrow(int slot, String icon, String name, String end, String page, Runnable turn) {
        boolean on = turn != null;
        if (!on && !player.hasResourcePack()) return;
        Builder b = item(on ? Material.ARROW : Material.GRAY_DYE)
                .model(player, "common", on ? icon : icon + "_off")
                .name((on ? TURQUOISE : MUTED) + name)
                .line(page);
        set(slot, (on ? b : b.line(end)).build(), turn);
    }

    private List<Integer> mineList() {
        return CompanionBook.list(roster, Filter.MINE, view().sort);
    }

    private int perPage() {
        return mode == Mode.DETAIL ? 20 : CompanionBook.PER_PAGE;
    }

    /** The owned list in {@code slots}: equipped ones get the small check, the selected one the turquoise frame. */
    private void ownedList(int[] slots) {
        View view = view();
        List<Integer> all = mineList();
        int per = slots.length;
        int pages = Math.max(1, (all.size() + per - 1) / per);
        view.mine = Math.clamp(view.mine, 0, pages - 1);
        List<Integer> shown = all.subList(view.mine * per, Math.min(all.size(), (view.mine + 1) * per));
        for (int k = 0; k < shown.size(); k++) {
            int id = shown.get(k), slot = slots[k];
            boolean inTeam = roster.team.contains(id);
            Builder b = hero(id);
            if (inTeam) check(slot);
            if (id == selected) frame(FRAME_SELECTED, slot);
            else if (view.highlight != null && matches(view.highlight, id)) frame(FRAME_MATCH, slot);
            own(b, id);
            if (roster.copies[id] >= 2 && roster.stars[id] < Roster.MAX_STARS)
                b.action("Shift+LPM", "połącz 2 kopie (+1 poziom ulepszenia)");
            if (duo() && roster.copies[id] > 0) b.action("Shift+PPM", "zaoferuj kopię w duecie");
            set(slot, b.build(), click -> heroClick(id, click));
        }
        String page = "Strona " + (view.mine + 1) + "/" + pages + " • " + all.size() + " pomocników";
        tabs(view.mine > 0 ? () -> turn(-1) : null, view.mine < pages - 1 ? () -> turn(1) : null, page);
    }

    /** The same two clicks on every own companion: left opens its card, right takes it off (or puts it on) the team. */
    private Builder own(Builder b, int id) {
        b.blank().action("LPM", "karta pomocnika");
        if (roster.team.contains(id))
            return b.action("PPM", roster.team.size() > 1 ? "zdejmij z drużyny" : "ostatni pomocnik zostaje");
        return b.action("PPM", roster.team.size() < Roster.TEAM_MAX ? "wyposaż" : "zamień z kimś z drużyny");
    }

    private void turn(int by) {
        View view = view();
        if (mode == Mode.CATALOG) view.page += by;
        else if (mode == Mode.SYNERGY) view.cards += by;
        else view.mine += by;
        sound(Sound.ITEM_BOOK_PAGE_TURN, 1);
        reopen();
    }

    private static boolean matches(Bond bond, int id) {
        return bond.pair() != null
                ? bond.pair().a.in(id) || bond.pair().b.in(id)
                : bond.element().in(id);
    }

    // ------------------------------------------------------------------------------------------ MINE

    private void fillMine() {
        teamRow();
        long owned = java.util.stream.IntStream.range(0, Roster.NAMES.length)
                .filter(roster::owns)
                .count();
        title.digits(owned + "/" + Roster.NAMES.length, 12, 68, Align.LEFT, "#F1F5FF")
                .digits(String.valueOf(teamPower(roster.team)), 12, 165, Align.RIGHT, "#F6C453");
        // Row 1: the synergies of the team (active first), effect on hover.
        List<SynergyView.Chip> chips = SynergyView.chips(roster.team, STRIP.length);
        for (int i = 0; i < chips.size(); i++) {
            SynergyView.Chip c = chips.get(i);
            int slot = STRIP[i];
            Builder b = item(Material.PAPER);
            if (c.pair() != null) {
                overlay(PAIR_CHIPS + c.pair().ordinal(), 34, slotX(slot) + 1);
                Bond bond = Bond.of(c.pair());
                b.name(SUCCESS + "✓ " + c.pair().name)
                        .line(ELEMENT_COLORS[c.pair().a.ordinal()] + c.pair().a.label + MUTED + " + "
                                + ELEMENT_COLORS[c.pair().b.ordinal()] + c.pair().b.label)
                        .line(TEXT + "Bonus: " + bondEffect(bond, bondPower(roster.team, bond)))
                        .line(MUTED + "Działa, gdy obie zdolności padną w 4 s.");
            } else {
                Affinity e = c.element();
                overlay(CHIPS + e.ordinal() * 3 + Math.min(c.count(), 3) - 1, 34, slotX(slot) + 1);
                Bond bond = Bond.trio(e);
                int power = bondPower(roster.team, bond);
                b.name(ELEMENT_COLORS[e.ordinal()] + e.label + " " + Math.min(c.count(), 3) + "/3"
                                + (c.active() ? SUCCESS + " ✓" : ""))
                        .line(
                                c.active()
                                        ? SUCCESS + "Aktywne: " + SynergyView.trioEffect(e, power)
                                        : GOLD + "Brakuje " + (SynergyView.TRIO - c.count()) + ". Da: "
                                                + SynergyView.trioEffect(e, power))
                        .line(MUTED + "Trio: 3 pomocników tego żywiołu w drużynie.");
            }
            b.action("LPM", "wszystkie synergie");
            ItemStack chip = hidden(b);
            set(slot, chip, () -> show(Mode.SYNERGY, -1, -1, null));
            set(slot + 1, chip.clone(), () -> show(Mode.SYNERGY, -1, -1, null));
        }
        set(
                SETTINGS,
                item(Material.COMPARATOR)
                        .model(player, "team", "settings")
                        .name(GOLD + "Ustawienia kompanów")
                        .line("Rozmiar, przezroczystość, efekty")
                        .line("i animacje, gdy stoisz.")
                        .action("LPM", "otwórz ustawienia")
                        .build(),
                () -> host.settings(member));
        int[] slots = new int[27];
        for (int i = 0; i < slots.length; i++) slots[i] = 18 + i;
        ownedList(slots);
    }

    // ------------------------------------------------------------------------------------------ DETAIL

    private static final int[] DETAIL_LIST = {
        9, 10, 11, 12, 13, 18, 19, 20, 21, 22, 27, 28, 29, 30, 31, 36, 37, 38, 39, 40
    };

    private void fillDetail() {
        teamRow();
        int id = selected;
        ownedList(DETAIL_LIST);
        title.heading(HEADING_RIGHT, MenuArt.Heading.fit(HEADING_CARD, words(id)));
        boolean inTeam = roster.team.contains(id);
        // Portrait: the big model (drawn over 15, 16, 24, 25); the other three places carry the same tooltip.
        Builder portrait = hero(id);
        portrait.line(
                "Ulepszenie: " + GOLD + "poziom " + (roster.stars[id] + 1) + MUTED + " z " + (Roster.MAX_STARS + 1));
        if (player.hasResourcePack())
            portrait.action("LPM", still() ? "obracaj dalej" : "zatrzymaj obracanie")
                    .action("PPM", "obróć o kawałek");
        ItemStack big = portrait.build();
        // The portrait turns slowly: the item of the companion's form picks its model by custom model data (spin()).
        int form = CompanionGait.stage(roster.stars[id]);
        big.editMeta(meta -> meta.setItemModel(
                new NamespacedKey("mchosting", "legendy/spin/h" + id + (form > 0 ? "_s" + 2 * form : ""))));
        turning = big;
        set(PORTRAIT, turned(), this::portraitClick);
        ItemStack side = hidden(portrait);
        for (int slot : PORTRAIT_AREA) if (slot != PORTRAIT) set(slot, side.clone(), this::portraitClick);
        spinButtons();
        // Element and its synergies; of an ultimate companion, which has more elements, the nearest ones.
        SynergyView.Trio trio = SynergyView.trio(roster, id);
        SynergyView.Combo combo = SynergyView.combo(roster, id);
        Affinity element = trio.element();
        set(
                ELEMENT,
                item(Material.PAPER)
                        .model(player, "team", "el_" + ELEMENT_ICONS[element.ordinal()])
                        .name(element(id))
                        .line("Trio " + element.trio + ": " + TEXT
                                + trio.members().size() + "/3 w drużynie"
                                + (trio.state() == SynergyView.State.ACTIVE ? SUCCESS + " ✓" : ""))
                        .line(MUTED + "Da: " + SynergyView.trioEffect(element, roster.power(id)))
                        .line("Para " + combo.pair().name + ": z żywiołem "
                                + ELEMENT_COLORS[combo.partner().ordinal()] + combo.partner().label
                                + (combo.state() == SynergyView.State.ACTIVE ? SUCCESS + " ✓" : ""))
                        .line(MUTED + "Da: " + SynergyView.pairEffect(combo.pair(), roster.power(id)))
                        .build(),
                (Runnable) null);
        set(EVOLVE, evolveItem(id), click -> {
            if (click.shift()) merge(id);
            else evolve(id);
        });
        // Power.
        title.digits(String.valueOf(roster.power(id)), 4, 149, Align.RIGHT, "#F6C453");
        ItemStack power = hidden(item(Material.IRON_SWORD)
                .name(GOLD + "Siła " + TEXT + roster.power(id))
                .line("Poziom " + roster.level(id) + "/50 • doświadczenie " + roster.xp[id])
                .line("Odnowienie " + Affinity.cooldown(roster, id) / 4 + " s")
                .line(MUTED + "Siła rośnie z poziomem i z ulepszeniami."));
        area(POWER, power, null);
        // The big button.
        int kind;
        Builder action = item(Material.LIME_DYE);
        Runnable act;
        if (other >= 0) {
            kind = ACTION_PICK;
            action.name(GOLD + "Wybierz w drużynie, kogo zastąpić")
                    .line("Kliknij pomocnika w górnym rzędzie.")
                    .action("LPM", "anuluj");
            act = () -> show(Mode.DETAIL, id, -1, null);
        } else if (inTeam) {
            kind = ACTION_REMOVE;
            action.name(ERROR + "Zdejmij z drużyny");
            if (roster.team.size() <= 1) action.line(WARNING + "To ostatni pomocnik: zostaje.");
            SynergyView.Change loss = SynergyView.change(roster.team, -1, id);
            for (Bond l : loss.lost()) action.line(ERROR + "✗ Stracisz: " + l.name());
            action.action("LPM", "zdejmij");
            act = () -> change(roster.unequip(id), id, id);
        } else if (roster.team.size() < Roster.TEAM_MAX) {
            kind = ACTION_EQUIP;
            action.name(SUCCESS + "Wyposaż");
            SynergyView.Change gain = SynergyView.change(roster.team, id, -1);
            for (Bond g : gain.gained()) action.line(SUCCESS + "✓ Zyskasz: " + g.name());
            action.line("Trafi na klawisz " + (roster.team.size() + 2) + ".").action("LPM", "wyposaż");
            act = () -> change(roster.equip(id), id, id);
        } else {
            kind = ACTION_SWAP;
            action.name(GOLD + "Zamień")
                    .line("Drużyna jest pełna. Wybierzesz, kogo zastąpić,")
                    .line("i zobaczysz porównanie przed zmianą.")
                    .action("LPM", "wybierz miejsce");
            act = () -> {
                sound(Sound.BLOCK_NOTE_BLOCK_PLING, 1.4f);
                show(Mode.DETAIL, id, id, null);
            };
        }
        overlay(ACTIONS + kind, 70, slotX(ACTION[0]) + 1);
        area(ACTION, hidden(action), act);
        // The tutorial waits for this companion to join the team.
        if (Tutorial.at(member, TutorialStep.TEAM) && !inTeam && other < 0 && id == Tutorial.hero(member)) {
            TutorialArt.over(title, TutorialArt.Spot.LIT_CARD, ACTION[0]);
            items[ACTION[1]] = MenuScreen.pointed(player, items[ACTION[1]]);
        }
    }

    private ItemStack evolveItem(int id) {
        Builder evolve;
        if (roster.stars[id] >= Roster.MAX_STARS)
            evolve = item(Material.NETHER_STAR)
                    .model(player, "team", "evolve_max")
                    .name(GOLD + "▲ Ulepszenie • poziom " + (roster.stars[id] + 1) + " (najwyższy)");
        else {
            int next = roster.stars[id] + 1;
            boolean enough = roster.gems >= roster.price(id);
            evolve = item(Material.NETHER_STAR)
                    .model(player, "team", enough ? "evolve" : "evolve_locked")
                    .name(GOLD + "▲ Ulepszenie • poziom " + (next + 1))
                    .line("Siła " + TEXT + roster.power(id) + MUTED + " → " + SUCCESS + powerAfter(id))
                    .line("Premia: " + TEXT + FORM_BONUS[next])
                    .blank()
                    .line("Za kryształy: " + (enough ? GOLD : ERROR) + roster.price(id) + " ◆" + MUTED + " (masz "
                            + roster.gems + ")")
                    .line("Albo za darmo: 2 kopie " + MUTED + "(masz " + roster.copies[id] + ")");
            if (enough) evolve.action("LPM", "ulepsz za " + roster.price(id) + " ◆");
            if (roster.copies[id] >= 2) evolve.action("Shift+LPM", "połącz 2 kopie");
        }
        // The level stands in the corner of the button, like the number of a stack.
        return evolve.amount(roster.stars[id] + 1).build();
    }

    private static final String[] FORM_BONUS = {
        "—",
        "+4 energii ultimate",
        "odnowienie krótsze o 1 s",
        "dodatkowy znak podwójnego trafienia",
        "+8 osłony (do 35)",
        "dodatkowe obrażenia równe sile"
    };

    private int powerAfter(int id) {
        roster.stars[id]++;
        try {
            return roster.power(id);
        } finally {
            roster.stars[id]--;
        }
    }

    // ------------------------------------------------------------------------------------------ CATALOG

    private void fillCatalog() {
        View view = view();
        long owned = java.util.stream.IntStream.range(0, Roster.NAMES.length)
                .filter(roster::owns)
                .count();
        title.digits(owned + "/" + Roster.NAMES.length, 12, 165, Align.RIGHT, "#F1F5FF");
        Builder filter = item(Material.HOPPER)
                .model(player, "team", "filter_" + filterIcon(view.filter))
                .name(TURQUOISE + "Pokaż: " + TEXT + view.filter.label);
        for (Filter f : Filter.values())
            filter.line((f == view.filter ? GOLD + "▶ " : MUTED + "  ") + f.label + MUTED + " ("
                    + CompanionBook.list(roster, f, view.sort).size() + ")");
        set(FILTER, filter.action("LPM", "następny").action("PPM", "poprzedni").build(), click -> {
            view.filter = view.filter.step(click.right() ? -1 : 1);
            view.page = 0;
            sound(Sound.UI_BUTTON_CLICK, 1.2f);
            reopen();
        });
        Builder sort = item(Material.COMPARATOR)
                .model(player, "team", "sort_" + view.sort.name().toLowerCase(java.util.Locale.ROOT))
                .name(TURQUOISE + "Kolejność: " + TEXT + view.sort.label);
        for (Sort s : Sort.values()) sort.line((s == view.sort ? GOLD + "▶ " : MUTED + "  ") + s.label);
        set(SORT, sort.action("LPM", "następna").action("PPM", "poprzednia").build(), click -> {
            view.sort = view.sort.step(click.right() ? -1 : 1);
            view.page = 0;
            sound(Sound.UI_BUTTON_CLICK, 1.2f);
            reopen();
        });
        List<Integer> all = CompanionBook.list(roster, view.filter, view.sort);
        int per = 36;
        int pages = Math.max(1, (all.size() + per - 1) / per);
        view.page = Math.clamp(view.page, 0, pages - 1);
        List<Integer> shown = all.subList(view.page * per, Math.min(all.size(), (view.page + 1) * per));
        for (int k = 0; k < shown.size(); k++) {
            int id = shown.get(k), slot = 9 + k;
            Builder b = hero(id);
            if (!roster.owns(id)) {
                frame(FRAME_UNKNOWN, slot);
                set(slot, b.build(), (Runnable) null);
                continue;
            }
            if (roster.team.contains(id)) check(slot);
            set(slot, own(b, id).build(), click -> {
                if (!click.right()) view.mine = Math.max(0, mineList().indexOf(id)) / 20;
                if (!click.shift()) heroClick(id, click);
            });
        }
        tabs(
                view.page > 0 ? () -> turn(-1) : null,
                view.page < pages - 1 ? () -> turn(1) : null,
                "Strona " + (view.page + 1) + "/" + pages + " • " + view.filter.label);
    }

    // ------------------------------------------------------------------------------------------ SYNERGY

    /** A synergy card: the bond, its state (0 active, 1-2 missing, 3 out of reach) and who fills it. */
    record Card(Bond bond, int state, List<Integer> members) {}

    /** The nine synergies, active first, then those the collection can complete (fewest missing first). */
    List<Card> cards() {
        List<Card> cards = new ArrayList<>();
        for (Affinity e : Affinity.values()) {
            List<Integer> in = new ArrayList<>();
            for (int id : roster.team) if (e.in(id)) in.add(id);
            List<Integer> spare = SynergyView.owned(roster, e);
            int missing = Math.max(0, SynergyView.TRIO - in.size());
            boolean reach = in.size() + spare.size() >= SynergyView.TRIO;
            List<Integer> members = new ArrayList<>(in);
            for (int id : spare) if (members.size() < SynergyView.TRIO) members.add(id);
            cards.add(new Card(Bond.trio(e), missing == 0 ? 0 : reach ? Math.min(missing, 2) : 3, members));
        }
        for (Affinity.Pair p : Affinity.Pair.values()) {
            // A companion with both elements can stand on either side of the pair.
            Card one = card(p, p.a, p.b), other = card(p, p.b, p.a);
            cards.add(other.state() < one.state() ? other : one);
        }
        cards.sort(Comparator.comparingInt(Card::state));
        return cards;
    }

    /** The card of a pair: the strongest companion of the first element, then another one of the second. */
    private Card card(Affinity.Pair pair, Affinity first, Affinity second) {
        List<Integer> members = new ArrayList<>();
        int missing = 0;
        boolean reach = true;
        for (Affinity e : new Affinity[] {first, second}) {
            int best = roster.team.stream()
                    .filter(id -> e.in(id) && !members.contains(id))
                    .max(Comparator.comparingInt(roster::power))
                    .orElse(-1);
            if (best < 0) {
                missing++;
                best = SynergyView.owned(roster, e).stream()
                        .filter(id -> !members.contains(id))
                        .findFirst()
                        .orElse(-1);
                if (best < 0) reach = false;
            }
            if (best >= 0) members.add(best);
        }
        return new Card(Bond.of(pair), missing == 0 ? 0 : reach ? missing : 3, members);
    }

    private static int bondIndex(Bond bond) {
        return bond.pair() != null ? 6 + bond.pair().ordinal() : bond.element().ordinal();
    }

    private void fillSynergies() {
        View view = view();
        List<Card> cards = cards();
        int pages = (cards.size() + CARDS - 1) / CARDS;
        view.cards = Math.clamp(view.cards, 0, pages - 1);
        for (int row = 0; row < CARDS; row++) {
            int index = view.cards * CARDS + row;
            if (index >= cards.size()) break;
            Card card = cards.get(index);
            Bond bond = card.bond();
            int first = row * 9;
            overlay(BOND_NAMES + row * 9 + bondIndex(bond), 52, slotX(first) + 1);
            overlay(BOND_STATES + row * 4 + card.state(), 52, slotX(first + 6) + 1);
            int power = card.members().stream().mapToInt(roster::power).max().orElse(0);
            Builder about = item(Material.PAPER)
                    .name(GOLD + bond.name())
                    .line(
                            bond.pair() != null
                                    ? ELEMENT_COLORS[bond.pair().a.ordinal()] + bond.pair().a.label + MUTED + " + "
                                            + ELEMENT_COLORS[bond.pair().b.ordinal()] + bond.pair().b.label
                                            + MUTED + ": po jednym w drużynie"
                                    : ELEMENT_COLORS[bond.element().ordinal()] + bond.element().label + MUTED
                                            + ": 3 pomocników w drużynie")
                    .line(TEXT + "Bonus: " + bondEffect(bond, power))
                    .line(
                            switch (card.state()) {
                                case 0 -> SUCCESS + "✓ Aktywne";
                                case 1 -> GOLD + "Brakuje 1 w drużynie";
                                case 2 -> GOLD + "Brakuje 2 w drużynie";
                                default -> MUTED + "Nie masz jeszcze potrzebnych pomocników";
                            })
                    .action("LPM", "pokaż pasujących w Moich");
            ItemStack plate = hidden(about);
            Runnable pick = () -> {
                view.highlight = bond;
                view.mine = 0;
                show(Mode.MINE, -1, -1, null);
            };
            for (int slot : new int[] {first, first + 1, first + 2, first + 6, first + 7, first + 8})
                set(slot, plate.clone(), pick);
            int places = bond.pair() != null ? 2 : SynergyView.TRIO;
            for (int k = 0; k < 3; k++) {
                int slot = first + 3 + k;
                if (k >= places) continue;
                if (k < card.members().size()) {
                    int id = card.members().get(k);
                    Builder b = hero(id);
                    if (roster.team.contains(id)) check(slot);
                    else b.line(GOLD + "○ Pasuje, nie jest w drużynie");
                    if (roster.owns(id))
                        set(slot, own(b, id).build(), click -> {
                            if (!click.shift()) heroClick(id, click);
                        });
                    else set(slot, b.blank().action("LPM", "szczegóły").build(), () -> show(Mode.DETAIL, id, -1, null));
                } else
                    set(
                            slot,
                            item(Material.GRAY_STAINED_GLASS_PANE)
                                    .model(player, "team", "slot_empty")
                                    .name(MUTED + "Wolne miejsce")
                                    .line("Brak pasującego pomocnika w kolekcji.")
                                    .build(),
                            (Runnable) null);
            }
        }
        tabs(
                view.cards > 0 ? () -> turn(-1) : null,
                view.cards < pages - 1 ? () -> turn(1) : null,
                "Strona " + (view.cards + 1) + "/" + pages);
    }

    // ------------------------------------------------------------------------------------------ SWAP

    private void fillSwap() {
        int in = selected, out = other;
        List<Integer> after = new ArrayList<>(roster.team);
        int index = after.indexOf(out);
        if (index >= 0) after.set(index, in);
        title.heading(
                HEADING_RIGHT,
                MenuArt.Heading.fit(HEADING_SWAP, words(out), new MenuArt.Words(" → ", "#9AA8C4"), words(in)));
        portrait(1, new int[] {2, 10, 11}, out);
        portrait(6, new int[] {7, 15, 16}, in);
        int before = teamPower(roster.team), now = teamPower(after);
        int diff = now - before;
        title.digits(String.valueOf(before), 3, 100, Align.RIGHT, "#F1F5FF")
                .digits(String.valueOf(now), 3, 140, Align.RIGHT, diff >= 0 ? "#64E99B" : "#FF6464")
                .digits((diff >= 0 ? "+" : "") + diff, 3, 168, Align.RIGHT, diff >= 0 ? "#64E99B" : "#FF6464");
        area(
                rect18(),
                hidden(item(Material.IRON_SWORD)
                        .name(GOLD + "Siła drużyny")
                        .line(TEXT + before + MUTED + " → " + (diff >= 0 ? SUCCESS : ERROR) + now)
                        .line(MUTED + "Suma sił pomocników w drużynie.")),
                null);
        Affinity lost = element(out, roster.team, null), gained = element(in, after, lost);
        elementLine(27, lost, after, 30, 60);
        if (gained != null) elementLine(32, gained, after, 120, 148);
        SynergyView.Change change = SynergyView.change(roster.team, in, out);
        banner(change, after);
        area(
                CANCEL,
                hidden(item(Material.RED_DYE).name(MUTED + "Anuluj").line("Drużyna zostaje bez zmian.")),
                () -> show(Mode.DETAIL, in, -1, null));
        area(
                CONFIRM,
                hidden(item(Material.LIME_DYE)
                        .name(SUCCESS + "Zamień")
                        .line(name(roster, out) + MUTED + " → " + name(roster, in))
                        .action("LPM", "zamień")),
                () -> change(roster.replace(out, in), in, in));
    }

    /** The companion's element that the team has the most of, apart from {@code except}; null when there is none. */
    private static Affinity element(int hero, List<Integer> team, Affinity except) {
        return Affinity.all(hero).stream()
                .filter(e -> e != except)
                .max(Comparator.comparingInt(e -> SynergyView.count(team, e)))
                .orElse(null);
    }

    private static int[] rect18() {
        return new int[] {18, 19, 20, 21, 22, 23, 24, 25, 26};
    }

    private void portrait(int slot, int[] rest, int id) {
        ItemStack big = hero(id).build();
        big.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "legendy/big/" + modelSuffix(id))));
        set(slot, big, (Runnable) null);
        for (int r : rest) set(r, hidden(hero(id)), (Runnable) null);
    }

    /** One element on the swap row: its icon in {@code slot}, its count before and after, a check when 3/3. */
    private void elementLine(int slot, Affinity e, List<Integer> after, int beforeX, int afterX) {
        int was = SynergyView.count(roster.team, e), will = SynergyView.count(after, e);
        set(
                slot,
                item(Material.PAPER)
                        .model(player, "team", "el_" + ELEMENT_ICONS[e.ordinal()])
                        .name(ELEMENT_COLORS[e.ordinal()] + e.label)
                        .line("W drużynie: " + TEXT + was + "/3" + MUTED + " → " + TEXT + will + "/3")
                        .line(MUTED + "Trio " + e.trio + " (3 w drużynie): " + e.bonus)
                        .build(),
                (Runnable) null);
        title.digits(Math.min(was, 3) + "/3", 4, beforeX, Align.LEFT, was >= 3 ? "#64E99B" : "#F1F5FF")
                .digits(Math.min(will, 3) + "/3", 4, afterX, Align.LEFT, will >= 3 ? "#64E99B" : "#F1F5FF");
        if (will >= 3) overlay(CHECK_ROWS + 3, 7, afterX + 19);
    }

    /** Row 4: what the change does to the synergies; the tooltip names each bonus. */
    private void banner(SynergyView.Change change, List<Integer> after) {
        int kind = change.none()
                ? BANNER_NONE
                : change.lost().isEmpty() ? BANNER_GAIN : change.gained().isEmpty() ? BANNER_LOSS : BANNER_MIXED;
        overlay(BANNERS + kind, 164, 6);
        Builder b = item(Material.PAPER).name(GOLD + "Synergie po zmianie");
        for (Bond g : change.gained())
            b.line(SUCCESS + "✓ Nowy bonus: " + g.name() + MUTED + " • " + bondEffect(g, bondPower(after, g)));
        for (Bond l : change.lost())
            b.line(ERROR + "⚠ Stracisz: " + l.name() + MUTED + " • " + bondEffect(l, bondPower(roster.team, l)));
        Set<Bond> kept = new java.util.LinkedHashSet<>(SynergyView.active(after));
        change.gained().forEach(kept::remove);
        for (Bond k : kept) b.line(MUTED + "Bez zmian: " + k.name());
        if (change.none() && kept.isEmpty()) b.line(MUTED + "Brak aktywnych synergii przed i po.");
        area(BANNER, hidden(b), null);
    }

    // ------------------------------------------------------------------------------------------ PLAN

    /** Works the recommended team out off the server thread, then shows the comparison. */
    private void planTeam() {
        List<TeamPlanner.Candidate> owned = new ArrayList<>();
        for (int id = 0; id < Roster.NAMES.length; id++) if (roster.owns(id)) owned.add(roster.candidate(id));
        Plugin plugin = host.plugin();
        sound(Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1.3f);
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            List<Integer> best = TeamPlanner.recommend(owned, Roster.TEAM_MAX);
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (member.screen == this && isOpen(member) && room.battle == null && room.party.contains(member))
                    show(Mode.PLAN, -1, -1, best);
            });
        });
    }

    private void fillPlan() {
        List<Integer> now = roster.team, next = plan == null ? List.of() : plan;
        for (int i = 0; i < Roster.TEAM_MAX; i++) {
            if (i < now.size()) set(2 + i, hero(now.get(i)).build(), (Runnable) null);
            if (i < next.size()) {
                int id = next.get(i);
                Builder b = hero(id);
                if (!now.contains(id)) b.line(GOLD + "Nowy w drużynie");
                set(11 + i, b.build(), (Runnable) null);
            }
        }
        int before = teamPower(now), after = teamPower(next);
        title.digits(String.valueOf(before), 1, 167, Align.RIGHT, "#F1F5FF")
                .digits(String.valueOf(after), 2, 167, Align.RIGHT, after >= before ? "#64E99B" : "#FF6464");
        int k = 0;
        for (Bond bond : SynergyView.active(next)) {
            if (k >= 6) break;
            set(
                    20 + k++,
                    item(Material.PAPER)
                            .model(
                                    player,
                                    "team",
                                    bond.pair() != null
                                            ? "pair_" + PAIR_ICONS[bond.pair().ordinal()]
                                            : "el_"
                                                    + ELEMENT_ICONS[
                                                            bond.element().ordinal()])
                            .name(SUCCESS + "✓ " + bond.name())
                            .line(TEXT + "Bonus: " + bondEffect(bond, bondPower(next, bond)))
                            .build(),
                    (Runnable) null);
        }
        Set<Bond> was = SynergyView.active(now), will = SynergyView.active(next);
        List<Bond> gained = will.stream().filter(b -> !was.contains(b)).toList();
        List<Bond> lost = was.stream().filter(b -> !will.contains(b)).toList();
        banner(new SynergyView.Change(new ArrayList<>(gained), new ArrayList<>(lost)), next);
        area(
                CANCEL,
                hidden(item(Material.RED_DYE).name(MUTED + "Anuluj").line("Drużyna zostaje bez zmian.")),
                () -> show(Mode.MINE, -1, -1, null));
        boolean same = next.isEmpty() || new java.util.HashSet<>(next).equals(new java.util.HashSet<>(now));
        area(
                CONFIRM,
                hidden(item(Material.LIME_DYE)
                        .name(same ? MUTED + "Ten skład już masz" : SUCCESS + "Ustaw rekomendowany skład")
                        .line(MUTED + "Pomocnicy wejdą na klawisze 2-4 w tej kolejności.")
                        .action("LPM", same ? "wróć" : "ustaw")),
                () -> {
                    if (same) {
                        show(Mode.MINE, -1, -1, null);
                        return;
                    }
                    if (roster.assign(next)) {
                        member.save();
                        room.companionsChanged(member);
                        sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.2f);
                        member.player.sendActionBar(text(SUCCESS + "✓ Ustawiono rekomendowany skład"));
                    }
                    show(Mode.MINE, -1, -1, null);
                });
    }

    // ------------------------------------------------------------------------------------------ clicks

    @Override
    public void click(Click click) {
        if (!click.mouse() || room.battle != null || !room.party.contains(member)) return;
        if (!click.top()) {
            // The hotbar: slots 1..3 hold the team in order (Member.bar).
            int index = click.slot() - 1;
            if (index < 0 || index >= roster.team.size() || click.slot() > Roster.TEAM_MAX) return;
            int id = roster.team.get(index);
            if (mode == Mode.DETAIL && other >= 0) show(Mode.SWAP, selected, id, null);
            else if (click.right()) change(roster.unequip(id), id, mode == Mode.DETAIL ? selected : -1);
            else show(Mode.DETAIL, id, -1, null);
            return;
        }
        Runnable plain = clicks.get(click.slot());
        if (plain != null) {
            plain.run();
            return;
        }
        var detailed = rich.get(click.slot());
        if (detailed != null) detailed.accept(click);
    }

    private void heroClick(int id, Click click) {
        if (click.shift() && click.right()) {
            offer(id);
            return;
        }
        if (click.shift()) {
            merge(id);
            return;
        }
        if (!click.right()) {
            show(Mode.DETAIL, id, -1, null);
            return;
        }
        if (roster.team.contains(id)) change(roster.unequip(id), id, mode == Mode.DETAIL ? selected : -1);
        else if (roster.team.size() < Roster.TEAM_MAX)
            change(roster.equip(id), id, mode == Mode.DETAIL ? selected : -1);
        else {
            sound(Sound.BLOCK_NOTE_BLOCK_PLING, 1.4f);
            show(Mode.DETAIL, id, id, null);
        }
    }

    /** Applies a team change: message, save, hotbar and models, then the panel of {@code next} (or MINE). */
    private void change(TeamChange result, int id, int next) {
        if (result == TeamChange.DONE) {
            member.save();
            room.companionsChanged(member);
            sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, roster.team.contains(id) ? 1.3f : 0.8f);
            member.player.sendActionBar(text(
                    roster.team.contains(id)
                            ? SUCCESS + "✓ " + Roster.NAMES[id] + " w drużynie • klawisz "
                                    + (roster.team.indexOf(id) + 2)
                            : MUTED + "Zdjęto: " + TEXT + Roster.NAMES[id]));
        } else {
            sound(Sound.BLOCK_NOTE_BLOCK_BASS, 0.7f);
            member.tell(
                    switch (result) {
                        case LAST -> WARNING + "W drużynie musi zostać co najmniej 1 pomocnik. Najpierw dodaj innego.";
                        case FULL -> WARNING + "Drużyna jest pełna (3/3). Wybierz, kogo zastąpić.";
                        case NOT_OWNED -> MUTED + "Najpierw wykluj tego pomocnika.";
                        case IN_TEAM -> MUTED + "Ten pomocnik jest już w drużynie.";
                        case NOT_IN_TEAM -> MUTED + "Tego pomocnika nie ma w drużynie.";
                        case DONE -> "";
                    });
        }
        if (next >= 0) show(Mode.DETAIL, next, -1, null);
        else show(Mode.MINE, -1, -1, null);
    }

    private void evolve(int id) {
        if (!roster.owns(id)) return;
        if (!roster.evolve(id)) {
            sound(Sound.BLOCK_NOTE_BLOCK_BASS, 0.7f);
            member.tell(WARNING + "Brak kryształów lub najwyższa forma.");
            return;
        }
        host.evolved(member, id);
        member.save();
        room.refresh();
        reopen();
    }

    private void merge(int id) {
        if (!roster.merge(id)) {
            sound(Sound.BLOCK_NOTE_BLOCK_BASS, 0.7f);
            member.tell(WARNING + "Potrzebujesz 2 zapasowych kopii, a pomocnik nie może mieć najwyższego ulepszenia.");
            return;
        }
        host.evolved(member, id);
        member.save();
        room.refresh();
        room.resetOffers();
        host.offersChanged(room, member);
    }

    // ------------------------------------------------------------------------------------------ duo trade

    private boolean duo() {
        return room.party.size() == 2;
    }

    private Member partner() {
        return room.party.get(room.party.get(0) == member ? 1 : 0);
    }

    private ItemStack trade() {
        if (!duo())
            return item(Material.GRAY_DYE)
                    .model(player, "team", "trade_off")
                    .name(MUTED + "Wymiana w duecie")
                    .line("Zagraj z kimś w duecie (menu Legend: Duet),")
                    .line("aby wymieniać zapasowe kopie pomocników.")
                    .build();
        Member other = partner();
        return item(Material.EMERALD)
                .model(player, "team", "trade")
                .name(SUCCESS + "Wymiana kopii w duecie")
                .line("Dajesz: " + TEXT + (member.offer < 0 ? "—" : Roster.NAMES[member.offer]))
                .line("Otrzymasz: " + TEXT + (other.offer < 0 ? "—" : Roster.NAMES[other.offer]))
                .line(other.accepted ? SUCCESS + "✓ Partner potwierdził" : GOLD + "○ Partner jeszcze wybiera")
                .line(member.accepted ? SUCCESS + "✓ Ty potwierdziłeś" : MUTED + "Wybierz kopię: Shift+PPM na liście")
                .action("LPM", "potwierdź wymianę")
                .action("PPM", "anuluj oferty")
                .build();
    }

    private void offer(int id) {
        if (!duo() || roster.copies[id] == 0) {
            member.tell(WARNING + "Potrzebujesz partnera w duecie i zapasowej kopii.");
            return;
        }
        for (Member a : room.party) a.accepted = false;
        member.offer = id;
        host.offersChanged(room, member);
    }

    private void tradeClick(Click click) {
        if (!duo()) return;
        Member partner = partner();
        if (click.right()) room.resetOffers();
        else if (member.offer < 0 || partner.offer < 0) {
            member.tell(WARNING + "Oboje wybierzcie kopię przez Shift+PPM.");
            return;
        } else if (!Roster.fair(member.offer, partner.offer)) {
            member.tell(WARNING + "Postać Ultimate można wymienić tylko na inną Ultimate.");
            return;
        } else if (!partner.accepted) member.accepted = true;
        else {
            boolean ok = roster.trade(member.offer, partner.roster, partner.offer);
            room.resetOffers();
            for (Member a : room.party) {
                a.save();
                a.tell(ok ? SUCCESS + "Wymiana zakończona!" : ERROR + "Wymiana anulowana.");
            }
            room.refresh();
        }
        host.offersChanged(room, member);
    }

    private void sound(Sound sound, float pitch) {
        player.playSound(player, sound, 0.7f, pitch);
    }
}
