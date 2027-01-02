package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.MenuArt.Align;
import pl.mchosting.server.legendy.combat.ArmorStat;

/**
 * One egg: its region and number, the seven possible helpers with their real chances (the last one is the
 * star, which no other egg holds) and whether the player already
 * has them, the guarantee, price and balance, what is still missing (a dungeon or crystals) and hatching ×1, ×4 or
 * ×10. The arrows walk through all eggs. Opened at the egg in the hatchery (a click on it) or from the shelves list.
 * Opening the window never buys anything; every hatch is one click on a hatch button.
 */
final class EggScreen extends MenuScreen {
    static final int PREVIOUS_EGG = 0, SIGIL = 1, NEXT_EGG = 8, EGG = 19, INFO = 29;
    static final int[] REGION = {2, 3, 4}, BALANCE = {5, 6, 7};
    static final int[] RESULTS = {11, 12, 13, 14, 15, 16, 17};
    static final int[] ONE = {36, 37, 38}, FOUR = {39, 40, 41}, TEN = {42, 43, 44};
    static final int[] GUARANTEE = {30, 31, 32, 33, 34, 35}, STATUS = {46, 47, 48, 49, 50, 51, 52};
    static final int PITY = HatcheryInfo.PITY;
    /** Colour of a chance by the rank of the companion: common .. legendary, and the same gold for all rarer ones. */
    private static final String[] TIERS = {"#9AA8C4", "#64E99B", "#5AA9FF", "#C08BFF", "#F6C453"};

    private static String tier(int hero) {
        return TIERS[Math.min(TIERS.length - 1, Roster.rank(hero))];
    }

    private final int egg;
    private final boolean fromStand;

    EggScreen(Menus menus, Member member, int egg, boolean fromStand) {
        super(menus, member);
        this.egg = Math.clamp(egg, 0, HatcheryInfo.EGGS - 1);
        this.fromStand = fromStand;
        Hatchery.remember(member, this.egg);
    }

    /** Chance of result {@code index} in percent, as the hatch rolls it (pity 29: the last one is sure). */
    static double chance(int egg, int index, int pity, int target) {
        return HatcheryInfo.chance(egg, index, pity, target);
    }

    /** The chance of result {@code index} for this player, with the luck from the alchemist. */
    private double chance(int index) {
        Roster r = member.roster;
        return HatcheryInfo.chance(egg, index, r.pity[egg], r.target(egg), member.satchel.eggs());
    }

    /** A chance for the small digits: whole percents from 10 %, one decimal below ("0.1%" at least). */
    static String percent(double value) {
        return HatcheryInfo.percent(value);
    }

    /** Guarantee bar: filled segments (of 10) for {@code pity} opens without the top result. */
    static int pips(int pity) {
        return Math.clamp(pity * 10 / PITY, 0, 10);
    }

    private HatcheryInfo.Egg info() {
        return HatcheryInfo.of(egg, member.roster, member.satchel);
    }

    @Override
    Component title() {
        Roster r = member.roster;
        var info = info();
        var title = new MenuArt.Title(MenuArt.EGG);
        title.overlay((char) (MenuArt.REGION_NAME + info.region()), MenuArt.REGION_NAME_WIDTH, 44);
        title.balance(String.valueOf(r.gems), MenuArt.PILL_BOTTOM, 107, 147, "#F6C453");
        int[] pool = Atlas.pool(egg);
        for (int i = 0; i < pool.length; i++)
            title.digits(
                    percent(chance(i)).replace("%", ""),
                    MenuArt.ODDS,
                    16 + RESULTS[i] % 9 * 18,
                    Align.CENTER,
                    tier(pool[i]));
        title.small(r.pity[egg] + "/" + PITY, MenuArt.SMALL_GUARANTEE, 163, Align.RIGHT, "#F6C453");
        int pips = pips(r.pity[egg]);
        for (int k = 0; k < pips; k++)
            title.overlay(k == 9 ? MenuArt.PIP_GOLD : MenuArt.PIP, MenuArt.PIP_WIDTH, 66 + k * 10);
        title.digits("◆" + info.cost(), MenuArt.PEDESTAL, 25, Align.CENTER, "#F6C453");
        title.digits(r.found(egg) + "/" + pool.length, MenuArt.TITLE, 167, Align.RIGHT, "#F6C453");
        for (int i = 0; i < pool.length; i++) if (r.owns(pool[i])) title.tick(RESULTS[i]);
        int[][] buttons = {ONE, FOUR, TEN};
        int[] counts = {1, 4, 10};
        char[] lit = {MenuArt.HATCH_1, MenuArt.HATCH_4, MenuArt.HATCH_10};
        for (int i = 0; i < 3; i++) {
            int cost = info.price(counts[i]);
            int[] b = buttons[i];
            // One line per button (Fiq 2026-12-21: the label and the price ran into each other): "×N" is painted on the
            // left of the plate, the price stands on the right, in the middle of the row.
            // Green only when a click really opens the egg; the painted button is grey.
            int left = 7 + b[0] % 9 * 18, right = left + b.length * 18 - 4;
            boolean can = info.unlocked() && r.gems >= cost;
            if (can) title.overlay(lit[i], MenuArt.BUTTON_WIDTH, left + 1);
            title.balance("◆" + cost, MenuArt.ROW4, left + 19, right, can ? "#F1F5FF" : "#FF6464");
        }
        // The bottom strip says what is missing: a dungeon (its number), crystals (how many), or companions for the
        // prize.
        if (!info.unlocked()) {
            title.overlay(MenuArt.EGG_NEED, MenuArt.EGG_STATUS_WIDTH, 27);
            title.digits(String.valueOf(info.dungeon() + 1), MenuArt.ROW5, 83, Align.LEFT, "#FFB454");
        } else if (info.missing() > 0) {
            title.overlay(MenuArt.EGG_SHORT, MenuArt.EGG_STATUS_WIDTH, 27);
            title.digits("◆" + info.missing(), MenuArt.ROW5, 72, Align.LEFT, "#FFB454");
        } else if (r.prized[egg]) title.overlay(MenuArt.EGG_FULL, MenuArt.EGG_STATUS_WIDTH, 27);
        else {
            title.overlay(MenuArt.EGG_READY, MenuArt.EGG_STATUS_WIDTH, 27);
            title.digits("◆" + Atlas.prize(egg), MenuArt.ROW5, 104, Align.LEFT, "#F6C453");
        }
        if (pointed(info)) TutorialArt.over(title, TutorialArt.Spot.LIT_EGG, ONE[0]);
        // Number and name only: with the region the name ran past the header (the region has its own line below).
        title.label(LegendStyle.text("<#F1F5FF>" + (egg + 1) + " • " + info.name()), 10);
        return title.build(player, "<dark_gray>" + Atlas.egg(egg));
    }

    @Override
    void fill() {
        Roster r = member.roster;
        var info = info();
        int[] pool = Atlas.pool(egg);
        var shell = item(Material.TURTLE_EGG).name(GOLD + Atlas.egg(egg));
        // The same lines as the description over the egg in the hatchery (without the name and the click hint).
        for (String line : HatcheryInfo.lines(info, null)
                .subList(1, HatcheryInfo.lines(info, null).size())) shell.line(line);
        // The egg stands large on its pedestal; the price under it carries the same description.
        large(
                rect(9, 28),
                EGG,
                shell.model(new NamespacedKey(
                        "mchosting",
                        player.hasResourcePack()
                                ? "legendy/big/egg" + Atlas.look(egg)
                                : "legendy/egg" + Atlas.look(egg))),
                null);
        var region = HatcheryScreen.sigil(player, info.region())
                .name(GOLD + info.regionName())
                .line("Region " + (info.region() + 1) + " z " + Atlas.REGIONS.length)
                .line("Jajko " + info.number() + " z " + HatcheryInfo.PER_REGION + " w tym regionie")
                .action("LPM", "pokaż jajka tego regionu");
        Runnable shelves = () -> new HatcheryScreen(menus, member, info.region()).open();
        put(SIGIL, region.build(), shelves);
        area(REGION, region.hidden(player).build(), shelves);
        egg(PREVIOUS_EGG, HatcheryInfo.previous(egg), false);
        egg(NEXT_EGG, HatcheryInfo.next(egg), true);
        put(
                INFO,
                item(Material.PAPER)
                        .name(GOLD + "Jak działają jajka?")
                        .line("Z jajka wykluwa się jeden z " + pool.length + " pomocników.")
                        .line("Liczby pod nimi to szanse w procentach.")
                        .line(GOLD + "★ Ostatni" + MUTED + " wykluwa się tylko z tego jajka.")
                        .line("Za komplet dostajesz raz " + TURQUOISE + "◆ " + Atlas.prize(egg) + MUTED + ".")
                        .line(
                                member.satchel.eggs() > 0
                                        ? SUCCESS + "Epiccy i rzadsi pomocnicy mają +"
                                                + ArmorStat.percent(member.satchel.eggs()) + " szansy od Alchemika."
                                        : "Szansę na epickich i rzadszych zwiększa Alchemik.")
                        .line("Co " + PITY + " otwarć tego jajka gwarancja daje")
                        .line("następną rzadszą postać, której Ci brakuje.")
                        .line("Duplikaty łączysz w kolekcji (ulepszenia).")
                        .hidden(player)
                        .build(),
                (Runnable) null);
        int found = r.found(egg);
        int goal = r.target(egg);
        for (int i = 0; i < pool.length; i++) {
            int id = pool[i];
            boolean owned = r.owns(id);
            var item = item(Material.CARVED_PUMPKIN)
                    .name("<" + Roster.COLORS[Roster.rank(id)] + ">" + Roster.NAMES[id])
                    .line(Roster.RANKS[Roster.rank(id)] + " • " + Affinity.of(id).label);
            if (id == Atlas.star(egg)) item.line(GOLD + "★ Gwiazda jajka • nie ma go w żadnym innym");
            item.line(TEXT + "Szansa: " + HatcheryInfo.exact(chance(i)))
                    .line(owned ? SUCCESS + "✓ Odkryty • masz tego pomocnika" : WARNING + "○ Brakuje w Twojej kolekcji")
                    .skills(id)
                    .line(MUTED + "Odkryte z tego jajka: " + TEXT + found + "/" + pool.length)
                    .model(new NamespacedKey("mchosting", "legendy/" + (owned ? "h" + id : "shadow_h" + id)));
            put(RESULTS[i], item.build(), (Runnable) null);
        }
        area(
                GUARANTEE,
                item(Material.EXPERIENCE_BOTTLE)
                        .name(GOLD + "Gwarancja nowej postaci")
                        .line(TEXT + r.pity[egg] + "/" + PITY + MUTED + " otwarć tego jajka")
                        .line(MUTED + "Daje następną rzadszą postać, której nie masz:")
                        .line("<" + tier(pool[goal]) + ">" + Roster.NAMES[pool[goal]])
                        .line(
                                r.pity[egg] >= PITY - 1
                                        ? SUCCESS + "Następne otwarcie da ją na pewno!"
                                        : "Gwarancja za " + (PITY - r.pity[egg]) + " otwarć.")
                        .line(MUTED + "Każde jajko ma własny licznik.")
                        .hidden(player)
                        .build(),
                (Runnable) null);
        hatchButton(info, ONE, 1);
        hatchButton(info, FOUR, 4);
        hatchButton(info, TEN, 10);
        if (pointed(info)) point(ONE[1]);
        area(
                BALANCE,
                item(Material.DIAMOND)
                        .name(GOLD + "Twoje kryształy")
                        .line(TURQUOISE + "◆ " + r.gems)
                        .line("Zdobywasz je w lochach i za zlecenie dnia.")
                        .hidden(player)
                        .build(),
                (Runnable) null);
        status(info);
        if (fromStand) back("menu Legend", () -> menus.home(member));
        else back("Wylęgarnia", () -> new HatcheryScreen(menus, member, info.region()).open());
        close();
    }

    /** Whether the tutorial waits for a click on the first button. */
    private boolean pointed(HatcheryInfo.Egg info) {
        return Tutorial.at(member, TutorialStep.HATCH) && info.ready();
    }

    /** An arrow to a neighbouring egg; the walk goes through all eggs, from one region into the next. */
    private void egg(int slot, int other, boolean next) {
        put(
                slot,
                item(Material.ARROW)
                        .name(TURQUOISE + (next ? "Następne jajko" : "Poprzednie jajko"))
                        .line(TEXT + Atlas.egg(other))
                        .action("Kliknij", next ? "dalej" : "wstecz")
                        .model(player, "common", next ? "next" : "previous")
                        .build(),
                () -> {
                    ping();
                    menus.egg(member, other, fromStand);
                });
    }

    /** The bottom strip: what the player has to do before this egg opens, with a way to the dungeon map. */
    private void status(HatcheryInfo.Egg info) {
        if (!info.unlocked())
            area(
                    STATUS,
                    item(Material.IRON_BARS)
                            .name(ERROR + "🔒 Jajko zablokowane")
                            .line(WARNING + info.requirement())
                            .line("Po zwycięstwie w tym lochu jajko się odblokuje.")
                            .action("LPM", "pokaż ten loch na mapie")
                            .hidden(player)
                            .build(),
                    () -> menus.map(member, info.dungeon() / 5));
        else if (info.missing() > 0)
            area(
                    STATUS,
                    item(Material.GRAY_DYE)
                            .name(WARNING + HatcheryInfo.missing(info.missing()))
                            .line("Jedno jajko kosztuje " + TURQUOISE + "◆ " + info.cost() + MUTED + ", masz "
                                    + TURQUOISE + "◆ " + member.roster.gems + MUTED + ".")
                            .line("Kryształy zdobywasz w lochach i za zlecenie dnia.")
                            .action("LPM", "otwórz mapę lochów")
                            .hidden(player)
                            .build(),
                    () -> menus.map(member));
        else
            area(
                    STATUS,
                    item(Material.LIME_DYE)
                            .name(SUCCESS + "✓ Możesz otworzyć to jajko")
                            .line("Wybierz ×1, ×4 albo ×10 powyżej.")
                            .line("Każde kliknięcie przycisku to jedno płatne otwarcie.")
                            .line(
                                    member.roster.prized[egg]
                                            ? SUCCESS + "✓ Masz komplet, nagroda odebrana"
                                            : GOLD + "Nagroda za komplet: " + TURQUOISE + "◆ " + Atlas.prize(egg)
                                                    + MUTED + " • masz " + member.roster.found(egg) + "/"
                                                    + Atlas.RESULTS)
                            .hidden(player)
                            .build(),
                    (Runnable) null);
    }

    private void hatchButton(HatcheryInfo.Egg info, int[] slots, int count) {
        int cost = info.price(count), free = Math.min(count, info.free());
        boolean can = info.unlocked() && member.roster.gems >= cost;
        var item = item(can ? Material.EMERALD : Material.GRAY_DYE)
                .name((can ? SUCCESS : MUTED) + "Wykluj ×" + count)
                .line(TEXT + "Koszt: " + TURQUOISE + "◆ " + cost);
        if (free > 0)
            item.line(SUCCESS + "W tym za darmo: " + UltimateEgg.eggs(free) + MUTED + " • masz " + info.free());
        if (!info.unlocked()) item.line(ERROR + "🔒 " + info.requirement());
        else if (!can) item.line(WARNING + HatcheryInfo.missing(cost - member.roster.gems));
        else item.action("LPM", "wykluj " + (count == 1 ? "jedno jajko" : UltimateEgg.eggs(count)));
        if (!player.hasResourcePack()) item.amount(count);
        area(slots, item.hidden(player).build(), () -> {
            member.egg = egg;
            if (!menus.hatch(member, count) && menus.idle(member)) open();
        });
    }
}
