package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import pl.mchosting.server.legendy.CompanionBook.Filter;
import pl.mchosting.server.legendy.CompanionBook.Sort;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.Roster.TeamChange;
import pl.mchosting.server.legendy.SynergyView.Bond;
import pl.mchosting.server.legendy.SynergyView.State;

/**
 * The companion menu ("Pomocnicy"): the team on top, its active synergies, the collection with filters, and a card
 * per companion with its synergies ("Synergie"). Art and overlay glyphs: {@code resourcepack/legendy_gui_team.py}
 * (the slot numbers and code points below must match it).
 *
 * <p>While it is open the player's hotbar takes part too: clicking a companion there (slots 1..4 hold the team in
 * order) takes it off the team. Every change saves the roster and updates the hotbar, the companions that follow
 * the player and this window at once. Each change makes a new window, so a click on the old one can never act.
 */
final class CompanionScreen implements Screen {
    /** What the plugin does for the menu: open the main menu and tell both duo players about changed offers. */
    interface Host {
        void home(Member member);

        void offersChanged(Expedition room, Member actor);

        void evolved(Member member, int hero);
    }

    /** The player's choices in this menu while they stay in the Colosseum. */
    static final class View {
        Filter filter = Filter.ALL;
        Sort sort = Sort.OWNED;
        int page;
        /** Show this companion's page on the next open (after hatching), or -1. */
        int focus = -1;
        /** Server tick of the last team change: a second click within 3 ticks is ignored. */
        int changed;
    }

    // Slots (see the module docstring of legendy_gui_team.py).
    static final int[] TEAM = {1, 3, 5, 7};
    private static final int INFO = 0, POWER = 8, STRIP = 9, ALL_SYNERGIES = 17, FIRST = 18;
    private static final int[] CHIP = {11, 13, 15};
    private static final int FILTER = 46, SORT = 48, PAGE = 50, TRADE = 52;
    private static final int HERO = 9, PLATE = 10, ACTION = 12, EVOLVE = 13, MERGE = 14, OFFER = 15, SOURCE = 16;
    private static final int STATS = 17, TRIO_LINE = 18, TRIO_FIRST = 20, TRIO_EFFECT = 24, TRIO_STATE = 25;
    private static final int PAIR_ICON = 29, PAIR_FIRST = 30, PAIR_STATE = 34, MATCH_FIRST = 38;

    // Overlay code points (legendy_gui_team.py).
    private static final int DIGITS_GOLD = 0xE7F0, DIGITS_WHITE = 0xE7E0, DIGITS_SMALL = 0xE7D0, TEAM_CHECK = 0xE7CF;
    private static final int FRAMES = 0xE780, CHIPS = 0xE760, PAIR_CHIPS = 0xE772, PLATES = 0xE740, STATES = 0xE748;
    private static final int HEADER_COUNT_X = 74, HEADER_TEAM_X = 154, DIGIT_W = 4;

    private enum Frame {
        EQUIPPED,
        SELECTED,
        SWAP,
        LOSS,
        GAIN,
        MATCH,
        AVAILABLE,
        UNKNOWN
    }

    static final String[] ELEMENT_COLORS = {"<#FF7A1A>", "<#7DF2D0>", "<#4AC8F0>", "<#FFE64A>", "<#8FD8FF>", "<#A66AFF>"
    };

    private static final String[] ELEMENT_ICONS = {"fire", "wind", "water", "storm", "ice", "shadow"};
    private static final String[] PAIR_ICONS = {"tornado", "chain", "eclipse"};

    private final Member member;
    private final Expedition room;
    private final Host host;
    private final Roster roster;
    private final Player player;
    /** The companion whose card is open, or -1 for the collection. */
    private final int selected;
    /** A companion waiting for a team place (the team is full): the next team click replaces that one. */
    private final int pending;

    private final Inventory inventory;
    private final ItemStack[] items = new ItemStack[54];
    private final List<Integer> list;
    private final List<Integer> shown;
    private final StringBuilder overlay = new StringBuilder();
    private int pen = 1;

    private CompanionScreen(Member member, Expedition room, Host host, int selected, int pending) {
        this.member = member;
        this.room = room;
        this.host = host;
        this.roster = member.roster;
        this.player = member.player;
        this.selected = selected;
        this.pending = pending;
        View view = member.companions;
        if (view.focus >= 0) {
            if (!view.filter.shows(roster, view.focus)) view.filter = Filter.ALL;
            view.page = CompanionBook.pageOf(CompanionBook.list(roster, view.filter, view.sort), view.focus);
            view.focus = -1;
        }
        list = CompanionBook.list(roster, view.filter, view.sort);
        view.page = Math.clamp(view.page, 0, CompanionBook.pages(list.size()) - 1);
        shown = CompanionBook.page(list, view.page);
        // The title needs the overlays found while filling the slots, so the chest is made afterwards.
        if (selected < 0) fillCollection();
        else fillCard();
        inventory = Bukkit.createInventory(null, 54, title());
        inventory.setContents(items);
    }

    @Override
    public Inventory inventory() {
        return inventory;
    }

    private void set(int slot, ItemStack item) {
        items[slot] = item;
    }

    /** Opens the collection (or, when the player already looks at a card here, the same card again). */
    static void open(Member member, Expedition room, Host host) {
        int card = member.screen instanceof CompanionScreen open
                        && member.player.getOpenInventory().getTopInventory() == open.inventory()
                ? open.selected
                : -1;
        Screens.show(member, new CompanionScreen(member, room, host, card, -1));
    }

    /** True when {@code member} looks at this menu now. */
    static boolean isOpen(Member member) {
        return member.screen instanceof CompanionScreen open
                && member.player.getOpenInventory().getTopInventory() == open.inventory();
    }

    private void show(int card, int waiting) {
        Screens.show(member, new CompanionScreen(member, room, host, card, waiting));
    }

    private void reopen() {
        show(selected, -1);
    }

    // ------------------------------------------------------------------------------------------ title

    private Component title() {
        String fallback = selected < 0
                ? "<white><bold>Pomocnicy</bold> <gray>• drużyna " + roster.team.size() + "/4"
                : "<white><bold>Synergie</bold> <gray>• " + Roster.NAMES[selected];
        if (!player.hasResourcePack()) return text(fallback);
        if (selected < 0) {
            long owned = java.util.stream.IntStream.range(0, Roster.NAMES.length)
                    .filter(roster::owns)
                    .count();
            digits(DIGITS_WHITE, owned + "/" + Roster.NAMES.length, HEADER_COUNT_X);
        }
        digits(DIGITS_GOLD, roster.team.size() + "/" + Roster.TEAM_MAX, HEADER_TEAM_X);
        String glyphs = overlay.toString();
        return LegendStyle.title(
                player,
                LegendStyle.TEAM + 4 * (selected < 0 ? 0 : 1),
                Component.empty().append(glyphs(glyphs)),
                0);
    }

    /** Adds a glyph at GUI x {@code x}; {@code width} is its drawn width (advance width + 1). */
    private void glyph(int code, int x, int width) {
        if (!player.hasResourcePack()) return;
        overlay.append(move(x - pen)).append((char) code);
        pen = x + width + 1;
    }

    private void digits(int base, String value, int x) {
        for (char c : value.toCharArray()) {
            glyph(base + (c == '/' ? 10 : c - '0'), x, DIGIT_W);
            x += DIGIT_W + 1;
        }
    }

    private static int slotX(int slot) {
        return 7 + slot % 9 * 18;
    }

    private void frame(Frame frame, int slot) {
        glyph(FRAMES + frame.ordinal() * 8 + slot / 9, slotX(slot) - 1, 20);
    }

    /** Chip glyphs are 34 wide, starting 1 px right of the slot. */
    private void chip(int code, int slot) {
        glyph(code, slotX(slot) + 1, 34);
    }

    // ------------------------------------------------------------------------------------------ shared parts

    private boolean duo() {
        return room.party.size() == 2;
    }

    private Member partner() {
        return room.party.get(room.party.get(0) == member ? 1 : 0);
    }

    static String element(int hero) {
        Affinity a = Affinity.of(hero);
        return ELEMENT_COLORS[a.ordinal()] + "◆ " + a.label;
    }

    private static String rank(int hero) {
        int rank = Roster.rank(hero);
        return "<" + Roster.COLORS[rank] + ">" + Roster.RANKS[rank];
    }

    private static String name(Roster r, int hero) {
        int rank = Roster.rank(hero);
        String stars = r.owns(hero) && r.stars[hero] > 0 ? " " + GOLD + "★".repeat(r.stars[hero]) : "";
        return "<" + Roster.COLORS[rank] + ">" + Roster.NAMES[hero] + stars;
    }

    private static String bonds(List<Bond> bonds) {
        return String.join(", ", bonds.stream().map(Bond::name).toList());
    }

    /** The companion's model with a full description; the caller adds the actions. */
    private Builder hero(int id) {
        Builder b;
        if (roster.owns(id)) {
            b = item(Material.AMETHYST_SHARD)
                    .model(new NamespacedKey(
                            "mchosting", "legendy/h" + id + (roster.stars[id] > 0 ? "_s" + roster.stars[id] : "")))
                    .name(name(roster, id))
                    .line(element(id) + MUTED + " • " + rank(id) + MUTED + " • " + Roster.FORMS[roster.stars[id]])
                    .line(TEXT + "Moc " + roster.power(id) + MUTED + " • poziom " + roster.level(id) + " • odnowienie "
                            + Affinity.cooldown(roster, id) / 4 + " s")
                    .line(TEXT + Roster.SKILLS[id]);
            if (roster.copies[id] > 0) b.line("Kopie: " + TEXT + roster.copies[id]);
            int place = roster.team.indexOf(id);
            // The enchantment shimmer is the "equipped" glow, also without the resource pack.
            b.glow(place >= 0);
            if (place >= 0)
                b.line(SUCCESS + "✓ W drużynie • miejsce " + (place + 1) + " (klawisz " + (place + 2) + ")");
        } else {
            CompanionBook.Source source = CompanionBook.source(id);
            b = item(Material.GRAY_DYE)
                    .model(new NamespacedKey("mchosting", "legendy/shadow_h" + id))
                    .name(LOCKED + "? " + MUTED + Roster.NAMES[id])
                    .line(element(id) + MUTED + " • " + rank(id))
                    .line(MUTED + Roster.SKILLS[id])
                    .line(LOCKED + "✗ Jeszcze nieodkryty");
            if (source != null) {
                b.line(TEXT + "Jak zdobyć: " + GOLD + "Jajo " + (source.egg() + 1) + " • "
                        + Atlas.SIGILS[source.egg() % 10] + MUTED + " (" + Atlas.REGIONS[source.egg() / 10] + ")");
                b.line(MUTED + "Szansa " + CompanionBook.percent(source.chance()) + " • "
                        + (source.dungeon() <= roster.unlocked
                                ? SUCCESS + "✓ jajo dostępne"
                                : WARNING + "🔒 ukończ loch " + source.dungeon()));
            }
        }
        return b;
    }

    private void teamRow() {
        for (int i = 0; i < TEAM.length; i++) {
            int slot = TEAM[i];
            if (i >= roster.team.size()) {
                set(
                        slot,
                        item(Material.LIME_STAINED_GLASS_PANE)
                                .model(player, "team", "add")
                                .name(TURQUOISE + "+ Wolne miejsce " + (i + 1))
                                .line("Kliknij posiadanego pomocnika w kolekcji,")
                                .line("aby dodać go do drużyny.")
                                .build());
                continue;
            }
            int id = roster.team.get(i);
            Builder b = hero(id);
            if (pending < 0) glyph(TEAM_CHECK, slotX(slot) + 13, 8);
            if (pending >= 0) {
                SynergyView.Change change = SynergyView.change(roster.team, pending, id);
                frame(
                        !change.lost().isEmpty() ? Frame.LOSS : !change.gained().isEmpty() ? Frame.GAIN : Frame.SWAP,
                        slot);
                b.blank().line(GOLD + "⇄ Zamiana na: " + name(roster, pending));
                changeLines(b, change);
                b.action("LPM", "zamień tego pomocnika").action("Inne miejsce", "anuluj zamianę");
            } else {
                if (id == selected) frame(Frame.SELECTED, slot);
                if (selected >= 0 && roster.owns(selected) && !roster.team.contains(selected)) {
                    b.blank().line(MUTED + "Gdyby zamienić na " + name(roster, selected) + MUTED + ":");
                    changeLines(b, SynergyView.change(roster.team, selected, id));
                } else {
                    SynergyView.Change loss = SynergyView.change(roster.team, -1, id);
                    if (!loss.lost().isEmpty()) b.line(ERROR + "✗ Bez niego stracisz: " + bonds(loss.lost()));
                }
                b.action("LPM", roster.team.size() > 1 ? "zdejmij z drużyny" : "ostatni pomocnik zostaje");
                if (id != selected) b.action("PPM", "karta i synergie");
            }
            set(slot, b.build());
        }
        int power = roster.team.stream().mapToInt(roster::power).sum();
        Builder info = item(Material.SHIELD)
                .model(player, "team", "team")
                .name(GOLD + "Twoja drużyna " + TEXT + roster.team.size() + "/" + Roster.TEAM_MAX)
                .line("Pomocnicy walczą obok Ciebie. Na pasku są")
                .line("na slotach 2–5, PPM w walce używa ich mocy.")
                .blank()
                .line(TEXT + "Gdy to okno jest otwarte:")
                .line("• kliknij pomocnika na swoim pasku albo tutaj,")
                .line("  aby zdjąć go z drużyny (zostaje min. 1),")
                .line("• kliknij pomocnika w kolekcji, aby go dodać.");
        if (selected < 0) set(INFO, info.build());
        Builder stats = item(Material.IRON_SWORD)
                .model(player, "team", "power")
                .name(GOLD + "Siła drużyny " + TEXT + power)
                .line("Suma mocy pomocników (bez premii gildii).");
        for (int id : roster.team)
            stats.line(name(roster, id) + MUTED + " • moc " + TEXT + roster.power(id) + MUTED + " • "
                    + Affinity.cooldown(roster, id) / 4 + " s");
        set(POWER, stats.build());
    }

    private static void changeLines(Builder b, SynergyView.Change change) {
        for (Bond g : change.gained()) b.line(SUCCESS + "✓ Zyskasz: " + g.name());
        for (Bond l : change.lost()) b.line(ERROR + "✗ Stracisz: " + l.name());
        if (change.none()) b.line(MUTED + "○ Synergie bez zmian");
    }

    private ItemStack hidden(Builder b) {
        return b.hidden(player).build();
    }

    // ------------------------------------------------------------------------------------------ collection

    private void fillCollection() {
        teamRow();
        // Active synergies strip.
        List<SynergyView.Chip> chips = SynergyView.chips(roster.team, CHIP.length);
        for (int i = 0; i < CHIP.length; i++) {
            Builder b;
            if (i < chips.size()) {
                SynergyView.Chip c = chips.get(i);
                b = item(Material.PAPER);
                if (c.pair() != null) {
                    chip(PAIR_CHIPS + c.pair().ordinal(), CHIP[i]);
                    int strongest = roster.team.stream()
                            .filter(id -> Affinity.of(id) == c.pair().a || Affinity.of(id) == c.pair().b)
                            .mapToInt(roster::power)
                            .max()
                            .orElse(0);
                    b.name(SUCCESS + "✓ " + c.pair().name)
                            .line(ELEMENT_COLORS[c.pair().a.ordinal()] + c.pair().a.label + MUTED + " + "
                                    + ELEMENT_COLORS[c.pair().b.ordinal()] + c.pair().b.label + MUTED
                                    + " • obie zdolności w 4 s")
                            .line(TEXT + SynergyView.pairEffect(c.pair(), strongest))
                            .line("(z najsilniejszym z pary; liczy się moc drugiego)");
                } else {
                    Affinity e = c.element();
                    int level = Math.min(c.count(), 3) - 1;
                    chip(CHIPS + e.ordinal() * 3 + level, CHIP[i]);
                    int power = roster.team.stream()
                            .filter(id -> Affinity.of(id) == e)
                            .mapToInt(roster::power)
                            .max()
                            .orElse(0);
                    b.name(ELEMENT_COLORS[e.ordinal()] + e.label + " " + Math.min(c.count(), 3) + "/3"
                                    + (c.active() ? SUCCESS + " ✓ Trio " + e.trio : ""))
                            .line(
                                    c.active()
                                            ? SUCCESS + "✓ Aktywne: " + SynergyView.trioEffect(e, power)
                                            : GOLD + "○ Brakuje " + (SynergyView.TRIO - c.count()) + " do tria "
                                                    + e.trio)
                            .line(MUTED + "Trio: 3 pomocników tego żywiołu w drużynie.");
                    if (!c.active()) b.line(MUTED + "Da: " + SynergyView.trioEffect(e, power));
                    var pair = SynergyView.pairOf(e);
                    b.line(MUTED + "Para: " + pair.name + " z żywiołem "
                            + ELEMENT_COLORS[SynergyView.partner(e).ordinal()] + SynergyView.partner(e).label);
                }
                ItemStack chipItem = hidden(b);
                set(CHIP[i], chipItem);
                set(CHIP[i] + 1, chipItem.clone());
            }
        }
        set(STRIP, synergyHelp(Material.NETHER_STAR, false));
        set(STRIP + 1, synergyHelp(Material.NETHER_STAR, false));
        set(ALL_SYNERGIES, synergyHelp(Material.BOOK, true));

        // Collection.
        for (int k = 0; k < shown.size(); k++) {
            int id = shown.get(k), slot = FIRST + k;
            Builder b = hero(id);
            if (!roster.owns(id)) {
                frame(Frame.UNKNOWN, slot);
                b.action("PPM", "karta i synergie");
            } else if (id == pending) {
                frame(Frame.SELECTED, slot);
                b.blank().line(GOLD + "⇄ Wybierz w drużynie, kogo zastąpić.").action("LPM", "anuluj zamianę");
            } else {
                boolean inTeam = roster.team.contains(id);
                if (inTeam) frame(Frame.EQUIPPED, slot);
                else if (roster.team.size() < Roster.TEAM_MAX) {
                    SynergyView.Change change = SynergyView.change(roster.team, id, -1);
                    for (Bond g : change.gained()) b.line(SUCCESS + "✓ Doda: " + g.name());
                }
                b.action(
                        "LPM",
                        inTeam
                                ? (roster.team.size() > 1 ? "zdejmij z drużyny" : "ostatni pomocnik zostaje")
                                : roster.team.size() < Roster.TEAM_MAX ? "dodaj do drużyny" : "wybierz, kogo zastąpić");
                b.action("PPM", "karta, synergie i ewolucja");
                if (roster.copies[id] >= 2 && roster.stars[id] < Roster.MAX_STARS)
                    b.action("Shift+LPM", "połącz 2 kopie (+1 ★)");
                if (duo() && roster.copies[id] > 0) b.action("Shift+PPM", "zaoferuj kopię w duecie");
            }
            set(slot, b.build());
        }

        // Bottom row.
        View view = member.companions;
        int pages = CompanionBook.pages(list.size());
        set(BACK, back(player, "Menu Legend"));
        Builder filter = item(Material.HOPPER)
                .model(player, "team", "filter_" + filterIcon(view.filter))
                .name(TURQUOISE + "Pokaż: " + TEXT + view.filter.label);
        for (Filter f : Filter.values())
            filter.line((f == view.filter ? GOLD + "▶ " : MUTED + "  ") + f.label + MUTED + " ("
                    + CompanionBook.list(roster, f, view.sort).size() + ")");
        set(FILTER, filter.action("LPM", "następny").action("PPM", "poprzedni").build());
        Builder sort = item(Material.COMPARATOR)
                .model(player, "team", "sort_" + view.sort.name().toLowerCase(java.util.Locale.ROOT))
                .name(TURQUOISE + "Kolejność: " + TEXT + view.sort.label);
        for (Sort s : Sort.values()) sort.line((s == view.sort ? GOLD + "▶ " : MUTED + "  ") + s.label);
        set(SORT, sort.action("LPM", "następna").action("PPM", "poprzednia").build());
        if (view.page > 0) set(PREVIOUS, page(player, false, view.page, pages));
        if (view.page < pages - 1) set(NEXT, page(player, true, view.page, pages));
        String label = (view.page + 1) + "/" + pages;
        digits(DIGITS_SMALL, label, slotX(PAGE) + 9 - (label.length() * (DIGIT_W + 1) - 1) / 2);
        set(
                PAGE,
                hidden(item(Material.PAPER)
                        .name(TEXT + "Strona " + label)
                        .line(view.filter.label + " • " + list.size() + " pomocników")));
        set(HOME, home(player));
        set(CLOSE, close(player));
        set(TRADE, trade());
    }

    private static String filterIcon(Filter f) {
        return switch (f) {
            case ALL -> "all";
            case MINE -> "mine";
            case MISSING -> "missing";
            default -> ELEMENT_ICONS[f.element.ordinal()];
        };
    }

    private ItemStack synergyHelp(Material fallback, boolean rules) {
        Builder b = item(fallback).name(GOLD + "Synergie drużyny");
        var active = SynergyView.active(roster.team);
        if (active.isEmpty()) b.line(MUTED + "○ Brak aktywnych synergii.");
        for (Bond bond : active) b.line(SUCCESS + "✓ " + bond.name());
        for (Affinity e : SynergyView.elements(roster.team)) {
            int n = SynergyView.count(roster.team, e);
            if (n < SynergyView.TRIO)
                b.line(ELEMENT_COLORS[e.ordinal()] + e.label + " " + n + "/3" + MUTED + " • brakuje " + (3 - n)
                        + " do tria " + e.trio);
        }
        if (rules) {
            b.blank()
                    .line(TEXT + "Trio: 3 pomocników jednego żywiołu.")
                    .line("Moc każdego z nich daje wtedy premię:")
                    .line("Ogień podpala, Wiatr +12 energii, Woda +7 ❤,")
                    .line("Piorun +1 znak, Lód +1 s zamrożenia,")
                    .line("Cień dodatkowy cios za 2× moc.")
                    .blank()
                    .line(TEXT + "Pary: dwie zdolności w ciągu 4 s.")
                    .line("Ogień + Wiatr • Ogniste tornado (3× moc)")
                    .line("Woda + Piorun • Łańcuch burzy (2× moc, 2 znaki)")
                    .line("Lód + Cień • Mroźna otchłań (+2 s, +10 osłony)")
                    .blank()
                    .line("PPM na pomocniku pokazuje jego synergie.");
            return b.build();
        }
        return hidden(b);
    }

    private ItemStack trade() {
        if (!duo())
            return item(Material.GRAY_DYE)
                    .model(player, "team", "trade_off")
                    .name(MUTED + "Wymiana w duecie")
                    .line("Zagraj z kimś w duecie (/legendy zapros NICK),")
                    .line("aby wymieniać zapasowe kopie pomocników.")
                    .build();
        Member other = partner();
        return item(Material.EMERALD)
                .model(player, "team", "trade")
                .name(SUCCESS + "Wymiana kopii w duecie")
                .line("Dajesz: " + TEXT + (member.offer < 0 ? "—" : Roster.NAMES[member.offer]))
                .line("Otrzymasz: " + TEXT + (other.offer < 0 ? "—" : Roster.NAMES[other.offer]))
                .line(other.accepted ? SUCCESS + "✓ Partner potwierdził" : GOLD + "○ Partner jeszcze wybiera")
                .line(member.accepted ? SUCCESS + "✓ Ty potwierdziłeś" : MUTED + "Wybierz kopię: Shift+PPM w kolekcji")
                .action("LPM", "potwierdź wymianę")
                .action("PPM", "anuluj oferty")
                .build();
    }

    // ------------------------------------------------------------------------------------------ card

    private void fillCard() {
        teamRow();
        int id = selected;
        boolean owned = roster.owns(id), inTeam = roster.team.contains(id);
        Affinity element = Affinity.of(id);
        set(HERO, hero(id).build());
        chip(PLATES + element.ordinal(), PLATE);
        int inCollection = SynergyView.owned(roster, element).size() + SynergyView.count(roster.team, element);
        ItemStack plate = hidden(item(Material.PAPER)
                .name(element(id))
                .line("W drużynie: " + TEXT + SynergyView.count(roster.team, element) + MUTED + " • w kolekcji: " + TEXT
                        + inCollection + MUTED + " z " + SynergyView.total(element))
                .line("Premia tria: " + TEXT + SynergyView.trioEffect(element, roster.power(id)))
                .line("Para: " + TEXT + SynergyView.pairOf(element).name));
        set(PLATE, plate);
        set(PLATE + 1, plate.clone());

        // Actions.
        Builder action;
        if (!owned)
            action = item(Material.GRAY_DYE)
                    .model(player, "team", "slot_empty")
                    .name(MUTED + "Najpierw zdobądź tego pomocnika")
                    .line("Wykluj go z jajka (opis obok).");
        else if (inTeam)
            action = item(Material.RED_DYE)
                    .model(player, "team", "remove")
                    .name(ERROR + "Zdejmij z drużyny")
                    .line(roster.team.size() > 1 ? "Zwolni miejsce na pasku." : WARNING + "To ostatni pomocnik.")
                    .action("LPM", "zdejmij");
        else if (roster.team.size() < Roster.TEAM_MAX)
            action = item(Material.LIME_DYE)
                    .model(player, "team", "add")
                    .name(SUCCESS + "Dodaj do drużyny")
                    .line("Trafi na slot " + (roster.team.size() + 2) + " paska.")
                    .action("LPM", "dodaj");
        else
            action = item(Material.ORANGE_DYE)
                    .model(player, "team", pending == id ? "swap_on" : "swap")
                    .name(GOLD + (pending == id ? "Wybierz w drużynie, kogo zastąpić" : "Zamień z kimś z drużyny"))
                    .line("Drużyna jest pełna (4/4).")
                    .line("Opis każdego pomocnika na górze mówi,")
                    .line("co zyskasz " + SUCCESS + "✓" + MUTED + " i co stracisz " + ERROR + "✗" + MUTED + ".")
                    .action("LPM", pending == id ? "anuluj" : "wybierz miejsce");
        if (owned && !inTeam) {
            SynergyView.Change change = SynergyView.change(roster.team, id, -1);
            if (roster.team.size() < Roster.TEAM_MAX) changeLines(action, change);
        }
        if (owned && inTeam) {
            SynergyView.Change change = SynergyView.change(roster.team, -1, id);
            for (Bond l : change.lost()) action.line(ERROR + "✗ Stracisz: " + l.name());
        }
        set(ACTION, action.build());

        Builder evolve;
        if (!owned)
            evolve = item(Material.GRAY_DYE)
                    .model(player, "team", "evolve_locked")
                    .name(MUTED + "Ewolucja");
        else if (roster.stars[id] >= Roster.MAX_STARS)
            evolve = item(Material.NETHER_STAR)
                    .model(player, "team", "evolve_max")
                    .name(GOLD + "★ Najwyższa forma • " + Roster.FORMS[roster.stars[id]]);
        else {
            int next = roster.stars[id] + 1;
            boolean enough = roster.gems >= roster.price(id);
            evolve = item(Material.NETHER_STAR)
                    .model(player, "team", enough ? "evolve" : "evolve_locked")
                    .name(GOLD + "Ewolucja: " + Roster.FORMS[next])
                    .line("Forma " + TEXT + Roster.FORMS[roster.stars[id]] + MUTED + " → " + GOLD + Roster.FORMS[next])
                    .line("Moc " + TEXT + roster.power(id) + MUTED + " → " + SUCCESS + powerAfter(id))
                    .line("Premia formy: " + TEXT + FORM_BONUS[next])
                    .line("Koszt: " + (enough ? GOLD : ERROR) + roster.price(id) + " ◆" + MUTED + " (masz "
                            + roster.gems + ")");
            if (enough) evolve.action("LPM", "kup ewolucję za " + roster.price(id) + " ◆");
            else evolve.line(ERROR + "✗ Brakuje " + (roster.price(id) - roster.gems) + " ◆");
        }
        set(EVOLVE, evolve.build());

        Builder merge = item(Material.PRISMARINE_SHARD)
                .model(
                        player,
                        "team",
                        owned && roster.copies[id] >= 2 && roster.stars[id] < Roster.MAX_STARS ? "merge" : "merge_off")
                .name(TURQUOISE + "Połącz kopie")
                .line("2 zapasowe kopie zamiast kryształów: +1 ★")
                .line("Masz kopii: " + TEXT + (owned ? roster.copies[id] : 0));
        if (owned && roster.copies[id] >= 2 && roster.stars[id] < Roster.MAX_STARS) merge.action("LPM", "połącz");
        set(MERGE, merge.build());

        Builder offer;
        if (duo() && owned && roster.copies[id] > 0)
            offer = item(Material.EMERALD)
                    .model(player, "team", "trade")
                    .name(SUCCESS + "Zaoferuj kopię w duecie")
                    .line(
                            member.offer == id
                                    ? SUCCESS + "✓ Ta kopia jest w Twojej ofercie"
                                    : "Wymiana zapasowej kopii.")
                    .line("Potwierdzenie: szmaragd w kolekcji.")
                    .action("LPM", "zaoferuj");
        else
            offer = item(Material.GRAY_DYE)
                    .model(player, "team", "trade_off")
                    .name(MUTED + "Wymiana w duecie")
                    .line(duo() ? "Potrzebna zapasowa kopia." : "Dostępna w duecie z kopią pomocnika.");
        set(OFFER, offer.build());

        CompanionBook.Source source = CompanionBook.source(id);
        Builder where = item(Material.DRAGON_EGG).model(new NamespacedKey("mchosting", "legendy/egg" + source.egg()));
        where.name(GOLD + "Jajo " + (source.egg() + 1) + " • " + Atlas.SIGILS[source.egg() % 10])
                .line(Atlas.REGIONS[source.egg() / 10] + " • szansa " + CompanionBook.percent(source.chance()))
                .line("Cena " + TEXT + Atlas.cost(source.egg()) + " ◆")
                .line(
                        source.dungeon() <= roster.unlocked
                                ? SUCCESS + "✓ Jajo dostępne w Wylęgarni"
                                : WARNING + "🔒 Ukończ loch " + source.dungeon())
                .line(owned ? "Kolejne kopie: do łączenia i wymiany." : "Stąd wyklujesz tego pomocnika.");
        set(SOURCE, where.build());

        Builder stats = item(Material.IRON_SWORD).model(player, "team", "power").name(GOLD + "Statystyki");
        if (owned)
            stats.line("Moc " + TEXT + roster.power(id) + MUTED + " • poziom " + TEXT + roster.level(id) + "/50")
                    .line("Doświadczenie " + TEXT + roster.xp[id] + MUTED + " (poziom co 10)")
                    .line("Odnowienie " + TEXT + Affinity.cooldown(roster, id) / 4 + " s")
                    .line("Gwiazdki " + GOLD + "★".repeat(roster.stars[id]) + LOCKED
                            + "☆".repeat(Roster.MAX_STARS - roster.stars[id]));
        else stats.line("Moc na start: " + TEXT + basePower(id));
        set(STATS, stats.build());

        trioLine(id, element);
        pairLine(id, element);

        // Row 4: the same element in the collection, outside the team.
        List<Integer> same = sameElement();
        for (int k = 0; k < 7 && k < same.size(); k++) {
            int other = same.get(k);
            frame(Frame.MATCH, MATCH_FIRST + k);
            set(
                    MATCH_FIRST + k,
                    hero(other)
                            .line(INFO + "◆ Pasuje: ten sam żywioł")
                            .action("LPM", "pokaż kartę")
                            .build());
        }
        ItemStack label = hidden(item(Material.PAPER)
                .name(INFO + "◆ Pasujący z kolekcji")
                .line("Twoi pomocnicy z żywiołem " + element(id))
                .line("spoza drużyny, od najsilniejszego.")
                .line(same.isEmpty() ? LOCKED + "✗ Nikogo więcej" : TEXT + same.size() + " pasujących"));
        set(36, label);
        set(37, label.clone());

        set(BACK, back(player, "Kolekcja"));
        int index = list.indexOf(id);
        if (list.size() > 1) {
            set(
                    PREVIOUS,
                    item(Material.ARROW)
                            .model(player, "common", "previous")
                            .name(TURQUOISE + "Poprzedni pomocnik")
                            .line(view().filter.label + " • " + (index < 0 ? "—" : (index + 1) + "/" + list.size()))
                            .action("Kliknij", "wstecz")
                            .build());
            set(
                    NEXT,
                    item(Material.ARROW)
                            .model(player, "common", "next")
                            .name(TURQUOISE + "Następny pomocnik")
                            .line(view().filter.label + " • " + (index < 0 ? "—" : (index + 1) + "/" + list.size()))
                            .action("Kliknij", "dalej")
                            .build());
        }
        set(HOME, home(player));
        set(CLOSE, close(player));
    }

    private static final String[] FORM_BONUS = {
        "—",
        "+3 energii ultimate",
        "odnowienie krótsze o 1 s",
        "dodatkowy znak podwójnego trafienia",
        "+6 osłony (do 35)",
        "dodatkowe obrażenia równe mocy"
    };

    private int powerAfter(int id) {
        roster.stars[id]++;
        try {
            return roster.power(id);
        } finally {
            roster.stars[id]--;
        }
    }

    private static int basePower(int id) {
        Roster fresh = new Roster();
        fresh.xp[id] = 1;
        return fresh.power(id);
    }

    private View view() {
        return member.companions;
    }

    private void trioLine(int id, Affinity element) {
        SynergyView.Trio trio = SynergyView.trio(roster, id);
        List<Integer> places = trioPlaces(trio);
        for (int k = 0; k < 3; k++) {
            int slot = TRIO_FIRST + k;
            if (k < places.size()) {
                int other = places.get(k);
                boolean member = roster.team.contains(other);
                frame(other == id && !member ? Frame.SELECTED : member ? Frame.EQUIPPED : Frame.MATCH, slot);
                Builder b = hero(other)
                        .line(member ? SUCCESS + "✓ W drużynie" : INFO + "◆ Pasujący z kolekcji (poza drużyną)");
                if (other != id) b.action("LPM", "pokaż kartę");
                set(slot, b.build());
            } else
                set(
                        slot,
                        item(Material.LIGHT_GRAY_STAINED_GLASS_PANE)
                                .model(player, "team", "slot_empty")
                                .name(LOCKED + "○ Brak pomocnika")
                                .line("Zdobądź więcej pomocników żywiołu")
                                .line(element(id) + MUTED + ", aby złożyć trio.")
                                .build());
        }
        int power = roster.power(id);
        Builder effect = item(Material.BLAZE_POWDER)
                .model(player, "team", "el_" + ELEMENT_ICONS[element.ordinal()])
                .name(ELEMENT_COLORS[element.ordinal()] + "Trio " + element.trio + MUTED + " • "
                        + Math.min(trio.members().size(), 3) + "/3")
                .line(stateWord(trio.state()))
                .line("Gdy pomocnik tego żywiołu użyje mocy:")
                .line(TEXT + SynergyView.trioEffect(element, power) + MUTED + " (moc " + power + ")");
        if (trio.state() != State.ACTIVE)
            effect.line(GOLD + "○ Brakuje " + trio.missing() + " w drużynie" + MUTED + " • pasujących w kolekcji: "
                    + trio.candidates().size());
        if (trio.state() == State.ACTIVE) frame(Frame.EQUIPPED, TRIO_EFFECT);
        else if (trio.state() == State.AVAILABLE) frame(Frame.AVAILABLE, TRIO_EFFECT);
        set(TRIO_EFFECT, effect.build());
        stateChip(0, trio.state(), TRIO_STATE, effect);
        set(
                TRIO_LINE,
                hidden(item(Material.PAPER)
                        .name(GOLD + "Trio")
                        .line("3 pomocników jednego żywiołu w drużynie.")
                        .line("Każdy z nich daje wtedy premię przy mocy.")));
        set(TRIO_LINE + 1, items[TRIO_LINE]);
    }

    private void pairLine(int id, Affinity element) {
        SynergyView.Combo combo = SynergyView.combo(roster, id);
        Affinity other = combo.partner();
        int power = roster.power(id);
        int partnerPower = combo.inTeam().stream()
                .mapToInt(roster::power)
                .max()
                .orElse(combo.owned().stream().mapToInt(roster::power).max().orElse(0));
        Builder pair = item(Material.FIRE_CHARGE)
                .model(player, "team", "pair_" + PAIR_ICONS[combo.pair().ordinal()])
                .name(GOLD + combo.pair().name)
                .line(element(id) + MUTED + " + " + ELEMENT_COLORS[other.ordinal()] + "◆ " + other.label)
                .line(stateWord(combo.state()))
                .line("Użyj obu zdolności w ciągu 4 s (dowolna kolejność).")
                .line("Liczy się moc pomocnika użytego jako drugi:")
                .line(TEXT + "• ten pomocnik drugi: " + SynergyView.pairEffect(combo.pair(), power));
        if (partnerPower > 0)
            pair.line(TEXT + "• partner drugi: " + SynergyView.pairEffect(combo.pair(), partnerPower));
        if (combo.state() == State.ACTIVE) frame(Frame.EQUIPPED, PAIR_ICON);
        else if (combo.state() == State.AVAILABLE) frame(Frame.AVAILABLE, PAIR_ICON);
        set(PAIR_ICON, pair.build());
        stateChip(1, combo.state(), PAIR_STATE, pair);
        List<Integer> partners = partners(combo);
        for (int k = 0; k < 4; k++) {
            int slot = PAIR_FIRST + k;
            if (k < partners.size()) {
                int p = partners.get(k);
                boolean member = roster.team.contains(p);
                frame(member ? Frame.EQUIPPED : Frame.MATCH, slot);
                set(
                        slot,
                        hero(p).line(member ? SUCCESS + "✓ W drużynie: para gotowa" : INFO + "◆ Pasuje do pary")
                                .action("LPM", "pokaż kartę")
                                .build());
            } else if (k == partners.size())
                set(
                        slot,
                        item(Material.LIGHT_GRAY_STAINED_GLASS_PANE)
                                .model(player, "team", partners.isEmpty() ? "slot_empty" : "slot_open")
                                .name((partners.isEmpty() ? LOCKED + "✗ " : GOLD + "○ ") + "Partner: "
                                        + ELEMENT_COLORS[other.ordinal()] + other.label)
                                .line(
                                        partners.isEmpty()
                                                ? "Nie masz jeszcze pomocnika tego żywiołu."
                                                : "Więcej partnerów znajdziesz w kolekcji.")
                                .build());
        }
        set(
                27,
                hidden(item(Material.PAPER)
                        .name(GOLD + "Para żywiołów")
                        .line("Dwie zdolności pasujących żywiołów")
                        .line("w ciągu 4 s dają dodatkowy efekt.")));
        set(28, items[27]);
    }

    private static String stateWord(State state) {
        return switch (state) {
            case ACTIVE -> SUCCESS + "✓ Aktywne w drużynie";
            case AVAILABLE -> GOLD + "○ Możliwe: jedna zmiana w drużynie";
            case MATCH -> INFO + "◆ Pasuje";
            case LOCKED -> LOCKED + "✗ Niedostępne: brak pomocników";
            case LOSS -> ERROR + "✗ Stracisz";
        };
    }

    private void stateChip(int line, State state, int slot, Builder source) {
        int index = switch (state) {
            case ACTIVE -> 0;
            case AVAILABLE -> 1;
            default -> 2;
        };
        chip(STATES + line * 3 + index, slot);
        ItemStack copy = source.build().clone();
        if (player.hasResourcePack()) copy.editMeta(meta -> meta.setItemModel(EMPTY));
        set(slot, copy);
        set(slot + 1, copy.clone());
    }

    // ------------------------------------------------------------------------------------------ clicks

    @Override
    public void click(Click click) {
        if (!click.mouse() || room.battle != null || !room.party.contains(member)) return;
        if (!click.top()) {
            // The hotbar: slots 1..4 hold the team in order (Member.bar).
            int index = click.slot() - 1;
            if (index >= 0 && index < roster.team.size() && click.slot() <= Roster.TEAM_MAX) teamClick(index, click);
            return;
        }
        int slot = click.slot();
        for (int i = 0; i < TEAM.length; i++)
            if (slot == TEAM[i]) {
                if (i < roster.team.size()) teamClick(i, click);
                else if (pending >= 0) show(selected, -1);
                else member.tell(TURQUOISE + "Kliknij posiadanego pomocnika w kolekcji, aby go dodać.");
                return;
            }
        if (slot == HOME) {
            host.home(member);
            return;
        }
        if (slot == CLOSE) {
            player.closeInventory();
            return;
        }
        if (pending >= 0) {
            // Anything but a team place cancels the replacement.
            show(selected, -1);
            return;
        }
        if (selected < 0) collectionClick(slot, click);
        else cardClick(slot, click);
    }

    private void teamClick(int index, Click click) {
        int id = roster.team.get(index);
        if (pending >= 0) {
            change(roster.replace(id, pending), pending);
            return;
        }
        if (click.right() && click.top()) {
            show(id, -1);
            return;
        }
        change(roster.unequip(id), id);
    }

    private void collectionClick(int slot, Click click) {
        View view = view();
        switch (slot) {
            case BACK -> host.home(member);
            case FILTER -> {
                view.filter = view.filter.step(click.right() ? -1 : 1);
                view.page = 0;
                sound(Sound.UI_BUTTON_CLICK, 1.2f);
                reopen();
            }
            case SORT -> {
                view.sort = view.sort.step(click.right() ? -1 : 1);
                view.page = 0;
                sound(Sound.UI_BUTTON_CLICK, 1.2f);
                reopen();
            }
            case PREVIOUS, NEXT -> {
                int pages = CompanionBook.pages(list.size());
                int next = Math.clamp(view.page + (slot == NEXT ? 1 : -1), 0, pages - 1);
                if (next != view.page) {
                    view.page = next;
                    sound(Sound.ITEM_BOOK_PAGE_TURN, 1);
                    reopen();
                }
            }
            case TRADE -> tradeClick(click);
            default -> {
                int k = slot - FIRST;
                if (k < 0 || k >= shown.size()) return;
                heroClick(shown.get(k), click);
            }
        }
    }

    private void heroClick(int id, Click click) {
        if (!roster.owns(id)) {
            if (click.right()) show(id, -1);
            else {
                CompanionBook.Source source = CompanionBook.source(id);
                member.tell(MUTED + "Nieodkryty. " + TEXT + "Wykluj go z jajka " + (source.egg() + 1) + " ("
                        + Atlas.REGIONS[source.egg() / 10] + "). PPM: karta i synergie.");
            }
            return;
        }
        if (click.shift() && click.right()) {
            offer(id);
            return;
        }
        if (click.shift()) {
            merge(id);
            return;
        }
        if (click.right()) {
            show(id, -1);
            return;
        }
        if (roster.team.contains(id)) change(roster.unequip(id), id);
        else if (roster.team.size() >= Roster.TEAM_MAX) {
            sound(Sound.BLOCK_NOTE_BLOCK_PLING, 1.4f);
            show(selected, id);
        } else change(roster.equip(id), id);
    }

    private void cardClick(int slot, Click click) {
        int id = selected;
        switch (slot) {
            case BACK -> show(-1, -1);
            case PREVIOUS, NEXT -> {
                if (list.isEmpty()) return;
                int index = list.indexOf(id);
                int next = list.get(Math.floorMod(index + (slot == NEXT ? 1 : -1), list.size()));
                sound(Sound.ITEM_BOOK_PAGE_TURN, 1);
                show(next, -1);
            }
            case ACTION -> {
                if (!roster.owns(id)) return;
                if (roster.team.contains(id)) change(roster.unequip(id), id);
                else if (roster.team.size() < Roster.TEAM_MAX) change(roster.equip(id), id);
                else {
                    sound(Sound.BLOCK_NOTE_BLOCK_PLING, 1.4f);
                    show(id, id);
                }
            }
            case EVOLVE -> evolve(id);
            case MERGE -> merge(id);
            case OFFER -> offer(id);
            default -> {
                int other = heroIn(slot);
                if (other >= 0 && other != id) show(other, -1);
            }
        }
    }

    /** The three trio places of the card: team members of the element, then the best owned ones. */
    private List<Integer> trioPlaces(SynergyView.Trio trio) {
        List<Integer> places = new ArrayList<>(trio.members());
        if (!roster.team.contains(selected) && roster.owns(selected) && places.size() < 3) places.add(selected);
        for (int c : trio.candidates()) if (places.size() < 3 && !places.contains(c)) places.add(c);
        return places;
    }

    private List<Integer> partners(SynergyView.Combo combo) {
        List<Integer> partners = new ArrayList<>(combo.inTeam());
        partners.addAll(combo.owned());
        return partners;
    }

    private List<Integer> sameElement() {
        List<Integer> same = SynergyView.owned(roster, Affinity.of(selected));
        same.remove(Integer.valueOf(selected));
        return same;
    }

    /** The companion shown on a card slot that links to another card (trio, pair, matching rows). */
    private int heroIn(int slot) {
        List<Integer> source;
        int k;
        if (slot >= TRIO_FIRST && slot < TRIO_FIRST + 3) {
            source = trioPlaces(SynergyView.trio(roster, selected));
            k = slot - TRIO_FIRST;
        } else if (slot >= PAIR_FIRST && slot < PAIR_FIRST + 4) {
            source = partners(SynergyView.combo(roster, selected));
            k = slot - PAIR_FIRST;
        } else if (slot >= MATCH_FIRST && slot < MATCH_FIRST + 7) {
            source = sameElement();
            k = slot - MATCH_FIRST;
        } else return -1;
        return k < source.size() ? source.get(k) : -1;
    }

    /** Applies a team change: message, save, hotbar and models, then this window again. */
    private void change(TeamChange result, int id) {
        int now = Bukkit.getCurrentTick();
        View view = view();
        if (result == TeamChange.DONE) {
            if (now - view.changed < 3) return;
            view.changed = now;
            member.save();
            room.companionsChanged(member);
            sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, roster.team.contains(id) ? 1.3f : 0.8f);
            member.player.sendActionBar(text(
                    roster.team.contains(id)
                            ? SUCCESS + "✓ " + Roster.NAMES[id] + " w drużynie • slot " + (roster.team.indexOf(id) + 2)
                            : MUTED + "Zdjęto: " + TEXT + Roster.NAMES[id]));
            show(selected, -1);
            return;
        }
        sound(Sound.BLOCK_NOTE_BLOCK_BASS, 0.7f);
        member.tell(
                switch (result) {
                    case LAST -> WARNING + "W drużynie musi zostać co najmniej 1 pomocnik. Najpierw dodaj innego.";
                    case FULL -> WARNING + "Drużyna jest pełna (4/4). Wybierz, kogo zastąpić.";
                    case NOT_OWNED -> MUTED + "Najpierw wykluj tego pomocnika.";
                    case IN_TEAM -> MUTED + "Ten pomocnik jest już w drużynie.";
                    case NOT_IN_TEAM -> MUTED + "Tego pomocnika nie ma w drużynie.";
                    case DONE -> "";
                });
        show(selected, -1);
    }

    private void evolve(int id) {
        if (!roster.owns(id)) return;
        if (!roster.evolve(id)) {
            sound(Sound.BLOCK_NOTE_BLOCK_BASS, 0.7f);
            member.tell(WARNING + "Brak kryształów lub maksymalna ewolucja.");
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
            member.tell(WARNING + "Potrzebujesz 2 zapasowych kopii i miejsca na gwiazdkę.");
            return;
        }
        host.evolved(member, id);
        member.save();
        room.refresh();
        room.resetOffers();
        host.offersChanged(room, member);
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
