package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.MenuArt.Align;
import pl.mchosting.server.legendy.UltimateEgg.Prize;

/**
 * The window of the rainbow egg ({@code resourcepack/legendy_gui_rainbow.py}): the player's shells, all ultimate
 * companions, the exact chances of the next egg, the clover and the way to the sure companion. Opening the window buys
 * nothing. An egg is one click on its button; a clover costs mcoins, so it takes a second click.
 */
final class RainbowScreen extends MenuScreen {
    static final int[] GUARANTEE = rect(0, 5), SHELLS = rect(6, 8), COLLECTED = {12, 21, 30};
    static final int EGG = 19;
    static final int[] COMPANIONS = rect(13, 35);
    static final int[] PRIZES = rect(36, 44), CLOVER = rect(46, 48), OPEN = rect(49, 52);

    /** Where the numbers of the chances begin, in the order of {@link Prize}: the first one is the longest ("52.5%"). */
    static final int[] CHANCES = {19, 59, 89, 119, 143};
    /** Left edges of the two buttons whose look changes. */
    private static final int CLOVER_X = 26, OPEN_X = 80;
    /** Left edge of the first of the ten steps to the sure companion, and the way to the next one. */
    private static final int PIPS = 40, PIP = MenuArt.RAINBOW_PIP_WIDTH;
    /** Colours of the chances, in the order of {@link Prize}: those of the light on the altar. */
    private static final String[] COLORS = {"#20D6C7", "#FFAA00", "#FF5555", "#FF67C9", "#C8B6FF"};

    private static final String GOOD = "#64E99B", SHORT = "#FFB454", WHITE = "#F1F5FF";
    /** A second click sooner than this belongs to the first one and buys nothing. */
    private static final long DOUBLE_CLICK = 500;

    static final NamespacedKey SHELL_MODEL = new NamespacedKey("mchosting", "legendy/skorupka");
    static final NamespacedKey CLOVER_MODEL = new NamespacedKey("mchosting", "legendy/koniczyna");
    static final NamespacedKey EGG_MODEL = new NamespacedKey("mchosting", "legendy/egg" + UltimateEgg.ID);
    private static final NamespacedKey LARGE_EGG = new NamespacedKey("mchosting", "legendy/big/egg" + UltimateEgg.ID);

    /** When the clover was clicked for the first time; 0 while the window does not ask. */
    private long asked;

    RainbowScreen(Menus menus, Member member) {
        super(menus, member);
    }

    /** Filled steps (of 10) on the way to the sure companion. */
    static int pips(int opened) {
        return Math.clamp(opened * 10 / (UltimateEgg.PITY - 1), 0, 10);
    }

    /** The shells for the header, at most three digits wide. */
    static String shells(int shells) {
        return shells > 99 ? "99+" : shells + "/" + UltimateEgg.SHELLS;
    }

    private static int owned(Roster r) {
        int owned = 0;
        for (Ultimate ultimate : Ultimate.values()) if (r.owns(ultimate.id())) owned++;
        return owned;
    }

    /** The egg as a button of another window: what it is and what the player has for it. */
    static LegendStyle.Builder button(Member m) {
        var item = item(Material.DRAGON_EGG)
                .name("<#C8B6FF>" + UltimateEgg.NAME)
                .line(TEXT + Ultimate.COUNT + " postaci Ultimate • masz " + owned(m.roster))
                .model(EGG_MODEL);
        if (!Shells.unlocked(m)) return item.line(WARNING + locked(m));
        boolean enough = m.roster.shells >= UltimateEgg.SHELLS;
        return item.line(
                "Tęczowe skorupki: " + (enough ? SUCCESS : WARNING) + m.roster.shells + "/" + UltimateEgg.SHELLS);
    }

    private static String locked(Member m) {
        return "🔒 Ukończ loch " + UltimateEgg.DUNGEON + " • masz " + m.completedDungeons();
    }

    @Override
    Component title() {
        Roster r = member.roster;
        boolean enough = r.shells >= UltimateEgg.SHELLS;
        var title = new MenuArt.Title(MenuArt.RAINBOW)
                .digits(shells(r.shells), MenuArt.PILL_BOTTOM, 163, Align.RIGHT, enough ? GOOD : SHORT)
                .small(String.valueOf(owned(r)), MenuArt.SMALL_ROW + 2, 70, Align.CENTER, WHITE);
        boolean better = UltimateEgg.sure(r) || UltimateEgg.lucky(r);
        for (Prize prize : Prize.values())
            title.digits(
                    CompanionBook.percent(UltimateEgg.chance(r, prize)).replace(',', '.'),
                    MenuArt.ROW4,
                    CHANCES[prize.ordinal()],
                    Align.LEFT,
                    better && prize == Prize.ULTIMATE ? GOOD : COLORS[prize.ordinal()]);
        if (asked != 0) title.overlay(MenuArt.CLOVER_ASK, MenuArt.CLOVER_WIDTH, CLOVER_X);
        else if (r.clover > 0)
            title.overlay(MenuArt.CLOVER_ON, MenuArt.CLOVER_WIDTH, CLOVER_X)
                    .small("x" + Math.min(99, r.clover), MenuArt.SMALL_ROW5, CLOVER_X + 48, Align.RIGHT, WHITE);
        if (!Shells.unlocked(member)) title.overlay(MenuArt.RAINBOW_CLOSED, MenuArt.RAINBOW_WIDTH, OPEN_X);
        else if (enough) title.overlay(MenuArt.RAINBOW_OPEN, MenuArt.RAINBOW_WIDTH, OPEN_X);
        for (int k = 0; k < pips(r.rainbow); k++)
            title.overlay(MenuArt.RAINBOW_PIP, MenuArt.RAINBOW_PIP_WIDTH, PIPS + PIP * k);
        title.digits(r.rainbow + "/" + UltimateEgg.PITY, MenuArt.PILL_BOTTOM, 111, Align.RIGHT, "#F6C453");
        for (Ultimate ultimate : Ultimate.values())
            if (r.owns(ultimate.id())) title.tick(COMPANIONS[ultimate.ordinal()]);
        return title.build(player, "<dark_gray>" + UltimateEgg.NAME);
    }

    @Override
    void fill() {
        Roster r = member.roster;
        shells(r);
        large(
                rect(9, 29),
                EGG,
                item(Material.DRAGON_EGG)
                        .name("<#C8B6FF>" + UltimateEgg.NAME)
                        .line("Tylko z niego wykluwają się postacie Ultimate.")
                        .line(TEXT + "Cena: " + UltimateEgg.SHELLS + " tęczowych skorupek")
                        .line("Dopóki którejś Ci brakuje, postać Ultimate")
                        .line("z tego jajka jest zawsze nowa.")
                        .model(player.hasResourcePack() ? LARGE_EGG : EGG_MODEL),
                (Runnable) null);
        area(
                COLLECTED,
                item(Material.NETHER_STAR)
                        .name(GOLD + "Postacie Ultimate")
                        .line(TEXT + "Masz " + owned(r) + " z " + Ultimate.COUNT)
                        .line("Są trochę silniejsze od Sekretnych,")
                        .line("a każda ma kilka żywiołów naraz.")
                        .hidden(player)
                        .build(),
                (Runnable) null);
        for (Ultimate ultimate : Ultimate.values()) companion(r, ultimate);
        prizes(r);
        clover(r);
        openButton(r);
        int left = UltimateEgg.PITY - r.rainbow;
        area(
                GUARANTEE,
                item(Material.EXPERIENCE_BOTTLE)
                        .name(GOLD + "Gwarancja postaci Ultimate")
                        .line(TEXT + UltimateEgg.eggs(r.rainbow) + MUTED + " od ostatniej postaci Ultimate")
                        .line(
                                UltimateEgg.sure(r)
                                        ? SUCCESS + "Następne jajko da ją na pewno!"
                                        : "Jajko numer " + UltimateEgg.PITY + " da ją na pewno (za "
                                                + UltimateEgg.eggs(left) + ").")
                        .line("Koniczyna nie zmienia tego licznika.")
                        .hidden(player)
                        .build(),
                (Runnable) null);
        back("Wylęgarnia", () -> menus.hatchery(member));
        close();
    }

    private void shells(Roster r) {
        var shells = item(Material.AMETHYST_SHARD)
                .name("<#C8B6FF>Tęczowe skorupki: " + (r.shells >= UltimateEgg.SHELLS ? SUCCESS : WARNING) + r.shells)
                .line("Jedno jajko kosztuje " + UltimateEgg.SHELLS + " skorupek.")
                .blank()
                .line(TEXT + "Skąd je wziąć: Próby Mistrzów");
        for (Challenge trial : Challenge.TRIALS)
            for (String reward : UltimateEgg.rewards(trial)) shells.line(GOLD + trial.title + MUTED + " • " + reward);
        shells.action("LPM", "otwórz Próby Mistrzów").model(SHELL_MODEL);
        large(SHELLS, SHELLS[0], shells, () -> menus.trials(member));
    }

    private void companion(Roster r, Ultimate ultimate) {
        int id = ultimate.id(), slot = COMPANIONS[ultimate.ordinal()];
        String colour = "<" + Roster.COLORS[Roster.rank(id)] + ">";
        boolean owned = r.owns(id);
        var item = item(owned ? Material.AMETHYST_SHARD : Material.GRAY_DYE)
                .name(colour + ultimate.label + GOLD + (owned ? " " + Roster.upgrade(r.stars[id]) : ""))
                .line(TEXT + ultimate.title)
                .line(CompanionScreen.element(id))
                .skills(id);
        if (owned)
            item.line(SUCCESS + "✓ Masz tę postać • siła " + r.power(id))
                    .action("LPM", "otwórz jej kartę")
                    .model(LegendMenu.hero(r, id).getItemMeta().getItemModel());
        else
            item.line(WARNING + "○ Jeszcze jej nie masz")
                    .line("Wykluwa się na poziomie 30, z ulepszeniem " + Roster.upgrade(Ultimate.STARS) + ".")
                    .model(new NamespacedKey("mchosting", "legendy/shadow_h" + id));
        put(
                slot,
                item.build(),
                !owned
                        ? null
                        : () -> {
                            member.companions.focus = id;
                            menus.companions(member);
                        });
    }

    private void prizes(Roster r) {
        boolean lucky = UltimateEgg.lucky(r);
        var odds = item(Material.PAPER).name(GOLD + "Co jest w następnym jajku?");
        for (Prize prize : Prize.values()) {
            int chance = UltimateEgg.chance(r, prize);
            String line =
                    "<" + COLORS[prize.ordinal()] + ">" + CompanionBook.percent(chance) + TEXT + " • " + prize.label;
            if (chance != prize.chance(false))
                line += MUTED + " (zwykle " + CompanionBook.percent(prize.chance(false)) + ")";
            odds.line(line);
        }
        if (UltimateEgg.sure(r)) odds.line(SUCCESS + "To jajko jest objęte gwarancją.");
        else if (lucky) odds.line("<#7BE26B>Działa tęczowa koniczyna.");
        odds.line("Pomocnik jest losowany spośród wszystkich tej rzadkości.");
        area(PRIZES, odds.hidden(player).build(), (Runnable) null);
    }

    private void clover(Roster r) {
        int usual = Prize.ULTIMATE.chance(false), better = Prize.ULTIMATE.chance(true);
        var item = item(Material.LIME_DYE)
                .name(
                        asked != 0
                                ? WARNING + "Na pewno kupić za " + UltimateEgg.CLOVER + " mcoinów?"
                                : "<#7BE26B>Tęczowa koniczyna")
                .line(TEXT + "Postać Ultimate: " + CompanionBook.percent(usual) + " → <#7BE26B>"
                        + CompanionBook.percent(better))
                .line("Działa na " + UltimateEgg.LUCKY + " następne jajka. O tyle rzadsze są kryształy: "
                        + CompanionBook.percent(Prize.GEMS.chance(false)) + " → "
                        + CompanionBook.percent(Prize.GEMS.chance(true)) + ".");
        if (r.clover > 0) item.line(SUCCESS + "✓ Masz ją jeszcze na " + UltimateEgg.eggs(r.clover));
        item.blank()
                .line(TEXT + "Za darmo: " + MUTED + "cały Boss Rush, raz w tygodniu")
                .line(
                        Shells.cloverWaits(member)
                                ? "Ta z tego tygodnia jeszcze czeka."
                                : SUCCESS + "✓ Ta z tego tygodnia już odebrana");
        if (!Shells.unlocked(member)) item.line(WARNING + locked(member));
        else {
            long mcoins = Shells.mcoins(member);
            item.line(TEXT + "Cena: " + UltimateEgg.CLOVER + " mcoinów"
                    + (mcoins < 0 ? "" : MUTED + " • masz " + mcoins));
            item.action("LPM", asked != 0 ? "tak, kup" : "kup (okno zapyta jeszcze raz)");
        }
        large(CLOVER, CLOVER[0], item.model(CLOVER_MODEL), this::buyClover);
    }

    private void buyClover() {
        if (!Shells.unlocked(member)) {
            deny(WARNING + "Koniczyna przyda się dopiero, gdy otworzysz tęczowe jajko, czyli po lochu "
                    + UltimateEgg.DUNGEON + ".");
            return;
        }
        long now = System.currentTimeMillis();
        if (asked == 0) {
            asked = now;
            ping();
        } else {
            if (now - asked < DOUBLE_CLICK) return;
            asked = 0;
            if (Shells.buyClover(member)) player.playSound(player, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1, 1.5f);
            else player.playSound(player, Sound.ENTITY_VILLAGER_NO, .6f, 1f);
        }
        open();
    }

    /** Eggs a click opens: one, four with the right button, ten with Shift. */
    static int eggs(Screen.Click click) {
        return click.shift() ? 10 : click.right() ? 4 : 1;
    }

    private void openButton(Roster r) {
        boolean unlocked = Shells.unlocked(member), ready = unlocked && r.shells >= UltimateEgg.SHELLS;
        var item = item(ready ? Material.EMERALD : Material.GRAY_DYE)
                .name((ready ? SUCCESS : MUTED) + "Otwórz jajko")
                .line(TEXT + "Koszt: " + UltimateEgg.SHELLS + " tęczowych skorupek" + MUTED + " • masz " + r.shells);
        if (!unlocked) item.line(WARNING + locked(member)).action("LPM", "otwórz mapę lochów");
        else if (!ready)
            item.line(WARNING + UltimateEgg.missing(r.shells)).action("LPM", "zobacz, skąd wziąć skorupki");
        else {
            item.action("LPM", "otwórz jedno jajko");
            for (int eggs : new int[] {4, 10}) {
                int cost = eggs * UltimateEgg.SHELLS;
                String what = "otwórz " + UltimateEgg.eggs(eggs);
                item.action(
                        eggs == 4 ? "PPM" : "Shift+LPM",
                        what + (r.shells >= cost ? MUTED + " (" : WARNING + " (") + cost + " skorupek)");
            }
        }
        area(OPEN, item.hidden(player).build(), click -> {
            if (!unlocked) menus.map(member);
            else if (!ready) menus.trials(member);
            else if (!menus.openRainbow(member, eggs(click)) && menus.idle(member)) open();
        });
    }
}
