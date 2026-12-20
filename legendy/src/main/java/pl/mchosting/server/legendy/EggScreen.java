package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.MenuArt.Align;

/**
 * One egg: its five possible helpers with their chances, the guarantee, and hatching ×1, ×4 or
 * ×10. Opened at the egg in the hatchery (PPM) or from the hatchery list.
 */
final class EggScreen extends MenuScreen {
    static final int EGG = 19, INFO = 12;
    static final int[] RESULTS = {13, 14, 15, 16, 17};
    static final int[] ONE = {36, 37}, FOUR = {39, 40, 41}, TEN = {43, 44};
    static final int[] GUARANTEE = {30, 31, 32, 33, 34, 35}, BALANCE = {47, 48, 49, 50, 51};
    static final int PITY = 30;
    private static final String[] TIERS = {"#9AA8C4", "#64E99B", "#5AA9FF", "#C08BFF", "#F6C453"};

    private final int egg;
    private final boolean fromStand;

    EggScreen(Menus menus, Member member, int egg, boolean fromStand) {
        super(menus, member);
        this.egg = Math.clamp(egg, 0, 99);
        this.fromStand = fromStand;
    }

    /** Chance of result {@code index} in percent, as the hatch rolls it (pity 29: the last one is sure). */
    static double chance(int egg, int index, int pity) {
        if (pity >= PITY - 1) return index == 4 ? 100 : 0;
        return Atlas.weights(egg)[index] / 1000.0;
    }

    /** A chance for the small digits: whole percents from 10 %, one decimal below ("0.1%" at least). */
    static String percent(double value) {
        if (value >= 10) return Math.round(value) + "%";
        if (value <= 0) return "0%";
        double rounded = Math.max(0.1, Math.round(value * 10) / 10.0);
        return (rounded == Math.rint(rounded) ? String.valueOf((long) rounded) : String.valueOf(rounded)) + "%";
    }

    /** Guarantee bar: filled segments (of 10) for {@code pity} opens without the top result. */
    static int pips(int pity) {
        return Math.clamp(pity * 10 / PITY, 0, 10);
    }

    private boolean available() {
        return egg / 2 <= member.roster.unlocked;
    }

    @Override
    Component title() {
        Roster r = member.roster;
        var title = new MenuArt.Title(MenuArt.EGG);
        for (int i = 0; i < 5; i++)
            title.small(
                    percent(chance(egg, i, r.pity)),
                    MenuArt.SMALL_ODDS,
                    16 + RESULTS[i] % 9 * 18,
                    Align.CENTER,
                    TIERS[i]);
        title.small(r.pity + "/" + PITY, MenuArt.SMALL_GUARANTEE, 163, Align.RIGHT, "#F6C453");
        int pips = pips(r.pity);
        for (int k = 0; k < pips; k++)
            title.overlay(k == 9 ? MenuArt.PIP_GOLD : MenuArt.PIP, MenuArt.PIP_WIDTH, 66 + k * 10);
        title.digits("◆" + Atlas.cost(egg), MenuArt.PRICE, 34, Align.CENTER, "#F6C453");
        int[][] buttons = {ONE, FOUR, TEN};
        int[] counts = {1, 4, 10};
        for (int i = 0; i < 3; i++) {
            int cost = Atlas.cost(egg) * counts[i];
            int[] b = buttons[i];
            int center = 7 + (b[0] % 9) * 18 + b.length * 9;
            title.digits(
                    "◆" + cost,
                    MenuArt.BUTTONS,
                    center,
                    Align.CENTER,
                    available() && r.gems >= cost ? "#64E99B" : "#FF6464");
        }
        title.digits(String.valueOf(r.gems), MenuArt.ROW5, 129, Align.RIGHT, "#F6C453");
        // Number and name only: with the region the name ran past the header.
        title.label(LegendStyle.text("<#F1F5FF>" + (egg + 1) + " • Jajo " + Atlas.SIGILS[egg % 10]), 40);
        return title.build(player, "<dark_gray>" + Atlas.egg(egg));
    }

    @Override
    void fill() {
        Roster r = member.roster;
        int[] pool = Atlas.pool(egg);
        put(
                EGG,
                item(Material.TURTLE_EGG)
                        .name(GOLD + Atlas.egg(egg))
                        .line("Cena: " + TURQUOISE + "◆ " + Atlas.cost(egg) + MUTED + " za jedno jajko")
                        .line(available() ? SUCCESS + "✓ Dostępne" : ERROR + "🔒 Odblokuj loch " + (egg / 2 + 1))
                        .model(new NamespacedKey("mchosting", "legendy/egg" + egg))
                        .build(),
                (Runnable) null);
        put(
                INFO,
                item(Material.PAPER)
                        .name(GOLD + "Jak działają jajka?")
                        .line("Z jajka wykluwa się jeden z 5 pomocników.")
                        .line("Liczby pod nimi to szanse w procentach.")
                        .line("Po " + (PITY - 1) + " otwarciach bez najrzadszego wyniku")
                        .line("kolejne jajko daje najrzadszą postać.")
                        .line("Duplikaty łączysz w kolekcji (gwiazdki).")
                        .hidden(player)
                        .build(),
                (Runnable) null);
        for (int i = 0; i < 5; i++) {
            int id = pool[i];
            boolean owned = r.xp[id] > 0;
            var item = item(Material.CARVED_PUMPKIN)
                    .name("<" + Roster.COLORS[Roster.rank(id)] + ">" + Roster.NAMES[id])
                    .line(Roster.RANKS[Roster.rank(id)] + " • " + Affinity.of(id).label)
                    .line(TEXT + "Szansa: " + percentLong(chance(egg, i, r.pity)))
                    .line(owned ? SUCCESS + "✓ Masz już tego pomocnika" : MUTED + "○ Jeszcze nieodkryty")
                    .line(MUTED + Roster.SKILLS[id])
                    .model(new NamespacedKey("mchosting", "legendy/" + (owned ? "h" + id : "shadow_h" + id)));
            put(RESULTS[i], item.build(), (Runnable) null);
        }
        area(
                GUARANTEE,
                item(Material.EXPERIENCE_BOTTLE)
                        .name(GOLD + "Gwarancja najrzadszej postaci")
                        .line(TEXT + r.pity + "/" + PITY + MUTED + " otwarć bez najrzadszego wyniku")
                        .line(
                                r.pity >= PITY - 1
                                        ? SUCCESS + "Następne jajko da najrzadszą postać!"
                                        : "Gwarancja za " + (PITY - r.pity) + " otwarć.")
                        .line(MUTED + "Licznik jest wspólny dla wszystkich jajek.")
                        .hidden(player)
                        .build(),
                (Runnable) null);
        hatchButton(ONE, 1);
        hatchButton(FOUR, 4);
        hatchButton(TEN, 10);
        area(
                BALANCE,
                item(Material.DIAMOND)
                        .name(GOLD + "Twoje kryształy")
                        .line(TURQUOISE + "◆ " + r.gems)
                        .line("Zdobywasz je w lochach i za zlecenie dnia.")
                        .hidden(player)
                        .build(),
                (Runnable) null);
        if (fromStand) back("menu Legend", () -> menus.home(member));
        else back("Wylęgarnia", () -> new HatcheryScreen(menus, member, egg / 10).open());
        // No home button: slot 49 lies in the middle of the balance pill.
        close();
    }

    private static String percentLong(double value) {
        return (value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value)) + "%";
    }

    private void hatchButton(int[] slots, int count) {
        int cost = Atlas.cost(egg) * count;
        boolean can = available() && member.roster.gems >= cost;
        var item = item(can ? Material.EMERALD : Material.GRAY_DYE)
                .name((can ? SUCCESS : MUTED) + "Wykluj ×" + count)
                .line(TEXT + "Koszt: " + TURQUOISE + "◆ " + cost);
        if (!available()) item.line(ERROR + "🔒 Odblokuj loch " + (egg / 2 + 1));
        else if (!can) item.line(ERROR + "Brakuje ◆ " + (cost - member.roster.gems));
        else item.action("LPM", "wykluj " + (count == 1 ? "jedno jajko" : count + " jajek"));
        if (!player.hasResourcePack()) item.amount(count);
        area(slots, item.hidden(player).build(), () -> {
            member.egg = egg;
            if (!menus.hatch(member, count) && menus.idle(member)) open();
        });
    }
}
