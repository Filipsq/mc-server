package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.HatcheryResult.Drop;
import pl.mchosting.server.legendy.MenuArt.Align;

/**
 * The result of a hatch, shown right after the animation: the companion with its rarity, power and synergies, how it
 * compares with the team, and what to do next: equip it, open the same egg again (one click, one paid egg, never by
 * itself), go to the collection or back to the egg. After a ×4 or ×10 hatch every distinct companion can be picked.
 */
final class HatcheryResultScreen extends MenuScreen {
    static final int HERO = 19, SYNERGY = 21, COMPARE = 24;
    static final int[] DROPS = {13, 14, 15, 16, 17}, TEAM = {33, 34, 35};
    static final int[] EQUIP = {36, 37}, AGAIN = {38, 39, 40}, COMPANIONS = {41, 42}, EGG = {43, 44};
    static final int[] BALANCE = {47, 48, 49, 50, 51};

    /**
     * The egg the companions came from, as it is now: what another one costs (small digits on the button), whether it
     * can be opened, the lines that tell its price or what is missing, how to open it and its own window.
     */
    record Source(
            String name, String price, boolean ready, List<String> lines, BooleanSupplier again, Runnable window) {}

    private final Supplier<Source> source;
    private final List<Drop> drops;
    private int selected;

    HatcheryResultScreen(
            Menus menus, Member member, Supplier<Source> source, List<Integer> pulls, List<Boolean> fresh) {
        super(menus, member);
        this.source = source;
        this.drops = HatcheryResult.drops(pulls, fresh);
    }

    /** The result of an egg of the hatchery. */
    static HatcheryResultScreen of(Menus menus, Member m, int hatched, List<Integer> pulls, List<Boolean> fresh) {
        int egg = Math.clamp(hatched, 0, HatcheryInfo.EGGS - 1);
        Hatchery.remember(m, egg);
        return new HatcheryResultScreen(
                menus,
                m,
                () -> {
                    var info = HatcheryInfo.of(egg, m.roster, m.satchel);
                    String cost = info.free() > 0
                            ? SUCCESS + "Za darmo • masz jeszcze " + UltimateEgg.eggs(info.free())
                            : TEXT + "Koszt: " + TURQUOISE + "◆ " + info.cost() + MUTED + " za jedno jajko";
                    List<String> lines = info.ready()
                            ? List.of(cost)
                            : List.of(
                                    cost,
                                    info.unlocked()
                                            ? WARNING + HatcheryInfo.missing(info.missing())
                                            : ERROR + "🔒 " + info.requirement());
                    return new Source(
                            Atlas.egg(egg),
                            "◆" + info.price(1),
                            info.ready(),
                            lines,
                            () -> {
                                m.egg = egg;
                                // One click, one paid egg: the hatch itself checks the lock and the price again.
                                return menus.hatch(m, 1);
                            },
                            () -> menus.egg(m, egg, true));
                },
                pulls,
                fresh);
    }

    /** The result of rainbow eggs; {@code drops} are the companions that were in them, without crystals. */
    static HatcheryResultScreen rainbow(Menus menus, Member m, List<UltimateEgg.Drop> drops) {
        return new HatcheryResultScreen(
                menus,
                m,
                () -> {
                    int shells = m.roster.shells;
                    boolean ready = shells >= UltimateEgg.SHELLS;
                    String cost =
                            TEXT + "Koszt: " + UltimateEgg.SHELLS + " tęczowych skorupek" + MUTED + " • masz " + shells;
                    return new Source(
                            UltimateEgg.NAME,
                            RainbowScreen.shells(shells),
                            ready,
                            ready ? List.of(cost) : List.of(cost, WARNING + UltimateEgg.missing(shells)),
                            () -> menus.openRainbow(m, 1),
                            () -> menus.rainbow(m));
                },
                drops.stream().map(UltimateEgg.Drop::hero).toList(),
                drops.stream().map(UltimateEgg.Drop::fresh).toList());
    }

    /** Whether the tutorial waits for a click on "Pomocnicy". */
    private boolean pointed() {
        return Tutorial.at(member, TutorialStep.TEAM);
    }

    private int hero() {
        return drops.get(selected).hero();
    }

    @Override
    Component title() {
        Roster r = member.roster;
        Source egg = source.get();
        var title = new MenuArt.Title(MenuArt.HATCH_RESULT);
        // "Otwórz ponownie" is green only when another egg can be paid.
        if (egg.ready()) title.overlay(MenuArt.AGAIN, MenuArt.BUTTON_WIDTH, 44);
        title.digits(String.valueOf(r.power(hero())), MenuArt.PEDESTAL, 57, Align.RIGHT, "#F6C453")
                .small(egg.price(), MenuArt.SMALL_ROW + 4, 70, Align.CENTER, egg.ready() ? "#F1F5FF" : "#FF6464")
                .digits(String.valueOf(r.gems), MenuArt.ROW5, 127, Align.RIGHT, "#F6C453");
        if (pointed()) TutorialArt.over(title, TutorialArt.Spot.LIT_RESULT, COMPANIONS[0]);
        int rank = Roster.rank(hero());
        title.label(LegendStyle.text("<" + Roster.COLORS[rank] + ">" + Roster.NAMES[hero()]), 10);
        return title.build(player, "<dark_gray>Wykluto • " + Roster.NAMES[hero()]);
    }

    @Override
    void fill() {
        Roster r = member.roster;
        int hero = hero();
        Drop drop = drops.get(selected);
        int rank = Roster.rank(hero);
        var card = item(Material.AMETHYST_SHARD)
                .name("<" + Roster.COLORS[rank] + ">" + Roster.NAMES[hero] + GOLD + " " + Roster.upgrade(r.stars[hero]))
                .line("<" + Roster.COLORS[rank] + ">" + Roster.RANKS[rank] + MUTED + " • "
                        + CompanionScreen.element(hero))
                .line(TEXT + "Siła: " + GOLD + r.power(hero) + MUTED + " • poziom " + r.level(hero))
                .skills(hero)
                .line(
                        drop.fresh()
                                ? SUCCESS + "✦ Nowy pomocnik w kolekcji"
                                : MUTED + "○ Kopia • masz ich " + TEXT + r.copies[hero] + MUTED
                                        + " (łączysz je w kolekcji)")
                .model(portrait(hero));
        large(rect(9, 29), HERO, card, null);
        for (int i = 0; i < DROPS.length && i < drops.size(); i++) {
            Drop other = drops.get(i);
            int index = i, otherRank = Roster.rank(other.hero());
            var item = item(Material.AMETHYST_SHARD)
                    .name("<" + Roster.COLORS[otherRank] + ">" + Roster.NAMES[other.hero()])
                    .line("<" + Roster.COLORS[otherRank] + ">" + Roster.RANKS[otherRank] + MUTED + " • wykluto ×"
                            + other.amount())
                    .line(other.fresh() ? SUCCESS + "✦ Nowy pomocnik" : MUTED + "○ Kopia")
                    .model(LegendMenu.hero(r, other.hero()).getItemMeta().getItemModel())
                    .amount(other.amount())
                    .glow(i == selected && drops.size() > 1);
            if (drops.size() > 1 && i != selected) item.action("LPM", "pokaż tego pomocnika");
            put(DROPS[i], item.build(), drops.size() > 1 && i != selected ? () -> select(index) : null);
        }
        var synergy = item(Material.NETHER_STAR).name(GOLD + "Synergie tego pomocnika");
        for (String line : HatcheryResult.synergyLines(r, hero)) synergy.line(line);
        put(SYNERGY, synergy.hidden(player).build(), (Runnable) null);
        var compare = item(Material.COMPARATOR).name(GOLD + "Porównanie z drużyną");
        for (String line : HatcheryResult.teamLines(r, hero)) compare.line(line);
        put(COMPARE, compare.hidden(player).build(), (Runnable) null);
        for (int i = 0; i < TEAM.length; i++) {
            if (i >= r.team.size()) {
                put(
                        TEAM[i],
                        item(Material.GRAY_STAINED_GLASS_PANE)
                                .name(MUTED + "Wolne miejsce w drużynie")
                                .hidden(player)
                                .build(),
                        (Runnable) null);
                continue;
            }
            int id = r.team.get(i), idRank = Roster.rank(id), delta = r.power(hero) - r.power(id);
            var item = item(Material.AMETHYST_SHARD)
                    .name("<" + Roster.COLORS[idRank] + ">" + Roster.NAMES[id])
                    .line("Miejsce " + (i + 1) + " w drużynie • siła " + TEXT + r.power(id));
            if (id == hero) item.line(SUCCESS + "✓ To ten pomocnik");
            else
                item.line(
                        delta > 0
                                ? SUCCESS + "▲ Nowy pomocnik jest silniejszy o " + delta
                                : delta < 0
                                        ? MUTED + "▼ Nowy pomocnik jest słabszy o " + -delta
                                        : MUTED + "= Taka sama siła");
            put(
                    TEAM[i],
                    item.model(LegendMenu.hero(r, id).getItemMeta().getItemModel())
                            .build(),
                    (Runnable) null);
        }
        equipButton(hero);
        Source egg = source.get();
        againButton(egg);
        area(
                COMPANIONS,
                item(Material.BOOK)
                        .name(GOLD + "Pomocnicy")
                        .line("Kolekcja i drużyna, na stronie tego pomocnika.")
                        .action("LPM", "otwórz kolekcję")
                        .hidden(player)
                        .build(),
                () -> {
                    member.companions.focus = hero;
                    menus.companions(member);
                });
        if (pointed()) point(COMPANIONS[0]);
        area(
                EGG,
                item(Material.TURTLE_EGG)
                        .name(GOLD + "Wróć do jajka")
                        .line(TEXT + egg.name())
                        .action("LPM", "okno tego jajka")
                        .hidden(player)
                        .build(),
                egg.window());
        area(
                BALANCE,
                item(Material.DIAMOND)
                        .name(GOLD + "Twoje kryształy")
                        .line(TURQUOISE + "◆ " + r.gems)
                        .hidden(player)
                        .build(),
                (Runnable) null);
        back("okno jajka", egg.window());
        close();
    }

    /** The companion on the podium: large with the pack (the forms share three shapes), else its normal item. */
    private NamespacedKey portrait(int hero) {
        if (!player.hasResourcePack())
            return LegendMenu.hero(member.roster, hero).getItemMeta().getItemModel();
        int form = CompanionGait.stage(member.roster.stars[hero]);
        return new NamespacedKey("mchosting", "legendy/show/h" + hero + (form > 0 ? "_s" + 2 * form : ""));
    }

    private void select(int index) {
        selected = index;
        ping();
        open();
    }

    private void equipButton(int hero) {
        Roster r = member.roster;
        var c = HatcheryResult.compare(r, hero);
        if (c.inTeam()) {
            area(
                    EQUIP,
                    item(Material.LIME_DYE)
                            .name(SUCCESS + "✓ W drużynie")
                            .line("Ten pomocnik już walczy u Twojego boku.")
                            .hidden(player)
                            .build(),
                    (Runnable) null);
            return;
        }
        var item = item(Material.GOLDEN_SWORD).name(GOLD + "Wyposaż");
        if (c.room()) item.line("Dodaje pomocnika na wolne miejsce w drużynie.").action("LPM", "dodaj do drużyny");
        else
            item.line(WARNING + "Drużyna jest pełna (" + Roster.TEAM_MAX + "/" + Roster.TEAM_MAX + ").")
                    .line("W kolekcji wybierzesz, kogo zastąpić.")
                    .action("LPM", "otwórz kolekcję i zamień");
        area(EQUIP, item.hidden(player).build(), () -> equip(hero));
    }

    /** Equips with the rules of the collection; a full team goes to the collection's own replace flow. */
    private void equip(int hero) {
        Expedition room = menus.room(member);
        if (room == null) return;
        // The tutorial shows where the team is changed: the same button waits there.
        if (Tutorial.at(member, TutorialStep.TEAM)) {
            menus.companions(member);
            return;
        }
        switch (member.roster.equip(hero)) {
            case DONE -> {
                member.save();
                room.companionsChanged(member);
                player.playSound(player, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1, 1.3f);
                player.sendActionBar(LegendStyle.text(SUCCESS + "✓ " + Roster.NAMES[hero] + " w drużynie • slot "
                        + (member.roster.team.indexOf(hero) + 2)));
                open();
            }
            case FULL -> {
                member.tell(
                        WARNING + "Drużyna jest pełna (3/3). Kliknij nowego pomocnika, a potem miejsce do zamiany.");
                member.companions.focus = hero;
                menus.companions(member);
            }
            default -> open();
        }
    }

    private void againButton(Source egg) {
        var item = item(egg.ready() ? Material.EMERALD : Material.GRAY_DYE)
                .name((egg.ready() ? SUCCESS : MUTED) + "Otwórz ponownie")
                .line(TEXT + egg.name());
        egg.lines().forEach(item::line);
        if (egg.ready()) item.action("LPM", "wykluj jeszcze jedno jajko");
        area(AGAIN, item.hidden(player).build(), () -> {
            if (!egg.again().getAsBoolean() && menus.idle(member)) open();
        });
    }
}
