package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import java.util.Arrays;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.MenuArt.Align;
import pl.mchosting.server.legendy.TutorialArt.Spot;
import pl.mchosting.server.legendy.TutorialStep.Door;
import pl.mchosting.server.legendy.combat.ArmorPart;
import pl.mchosting.server.legendy.combat.WeaponSpec;

/** The main Legends menu: one painted tile per part of the game (Fiq 2026-12-23: his picture, version A). */
final class HomeScreen extends MenuScreen {
    static final int[] MAP = rect(9, 20), WEAPONS = rect(12, 22), ARMOR = rect(14, 24), ALCHEMIST = rect(16, 26);
    static final int[] TRIALS = rect(27, 38), HELPERS = rect(30, 40), HATCHERY = rect(32, 42), GUILD = rect(34, 44);
    static final int[] COMPASS = rect(46, 47), STATS = rect(48, 49), DUO = rect(50, 51);
    static final int HELP = 52;
    /** The header counters (gems, dungeons) sit over row 0, columns 6..8. */
    static final int[] COUNTERS = {6, 7, 8};

    HomeScreen(Menus menus, Member member) {
        super(menus, member);
    }

    @Override
    Component title() {
        int done = member.completedDungeons();
        var title = new MenuArt.Title(MenuArt.HOME)
                .digits(String.valueOf(member.roster.gems), MenuArt.PILL_TOP, MenuArt.RIGHT, Align.RIGHT, "#F6C453")
                .digits(done + "/50", MenuArt.PILL_BOTTOM, MenuArt.RIGHT, Align.RIGHT, "#F6C453");
        if (done < 50) title.overlay(MenuArt.LOCK, MenuArt.LOCK_WIDTH, 47);
        lessons(title);
        return title.build(player, "<dark_gray>✦ Legendy");
    }

    @Override
    void fill() {
        Roster r = member.roster;
        int done = member.completedDungeons();
        String guild = menus.guilds.guild(player.getUniqueId());

        area(
                COUNTERS,
                item(Material.AMETHYST_SHARD)
                        .name(GOLD + "Twoje zasoby")
                        .line(TURQUOISE + "◆ " + r.gems + MUTED + " kryształów")
                        .line(SUCCESS + done + "/50" + MUTED + " ukończonych lochów")
                        .hidden(player)
                        .build(),
                (Runnable) null);
        tile(
                Door.DUNGEONS,
                MAP,
                item(Material.FILLED_MAP)
                        .name(GOLD + "Mapa lochów")
                        .line("50 lochów w 10 krainach. Wybierz loch")
                        .line("na mapie i wejdź z całą drużyną.")
                        .line(TEXT + "Ukończone: " + SUCCESS + done + "/50")
                        .action("LPM", "otwórz mapę lochów")
                        .hidden(player)
                        .build(),
                click -> menus.map(member));
        tile(
                Door.HELPERS,
                HELPERS,
                item(Material.AMETHYST_SHARD)
                        .name(TURQUOISE + "Pomocnicy")
                        .line("Twoja drużyna, kolekcja i bonusy.")
                        .line(TEXT + "Drużyna: " + SUCCESS + r.team.size() + "/" + Roster.TEAM_MAX)
                        .action("LPM", "otwórz pomocników")
                        .action("PPM", "ustawienia kompanów")
                        .hidden(player)
                        .build(),
                click -> {
                    if (click.right())
                        menus.companionSettings(member, new PaintedScreen.Way("menu Legend", this::open));
                    else menus.companions(member);
                });
        tile(
                Door.EGGS,
                HATCHERY,
                item(Material.TURTLE_EGG)
                        .name(SUCCESS + "Wylęgarnia")
                        .line("100 jajek: szanse, gwarancja i wyklucie.")
                        .action("LPM", "przeglądaj jajka")
                        .hidden(player)
                        .build(),
                click -> menus.hatchery(member));
        WeaponSpec weapon = member.weapon();
        tile(
                Door.FORGE,
                WEAPONS,
                item(Material.IRON_SWORD)
                        .name(ERROR + "Broń")
                        .line("20 broni z własnymi atakami i mocami.")
                        .line(TEXT + "W ręce: " + SUCCESS + weapon.name() + TEXT + " • poziom "
                                + member.loadout.state(weapon.id()).level())
                        .action("LPM", "ulepsz albo zmień broń")
                        .hidden(player)
                        .build(),
                click -> menus.weapons(member));
        long worn = Arrays.stream(ArmorPart.values())
                .filter(part -> member.wardrobe.worn(part) != null)
                .count();
        tile(
                Door.REST,
                ARMOR,
                item(Material.IRON_CHESTPLATE)
                        .name(TURQUOISE + "Zbroja")
                        .line("Sześć zestawów, każdy z innymi bonusami.")
                        .line(TEXT + "Założone części: " + SUCCESS + worn + "/" + ArmorPart.values().length)
                        .action("LPM", "otwórz okno zbroi")
                        .hidden(player)
                        .build(),
                click -> menus.armor(member));
        tile(
                Door.REST,
                ALCHEMIST,
                item(Material.BREWING_STAND)
                        .name(SUCCESS + "Alchemik")
                        .line("Mikstury na chwilę, talizmany na stałe i jajka bez kryształów.")
                        .line(TEXT + "Masz: " + GOLD + Alchemy.mcoins(Math.max(0, Shells.mcoins(member))))
                        .action("LPM", "zobacz, co sprzedaje")
                        .hidden(player)
                        .build(),
                click -> menus.alchemist(member));
        var trials = item(Material.NETHER_STAR)
                .name(GOLD + "Próby Mistrzów")
                .line("Koszmar, Boss Rush, Wieża i Rajd świata.");
        if (done < 50)
            trials.line(LOCKED + "🔒 " + WARNING + "Zablokowane: ukończ 50. loch")
                    .line(TEXT + "Postęp: " + done + "/50")
                    .action("LPM", "zobacz próby i warunki");
        else trials.line(SUCCESS + "✓ Odblokowane").action("LPM", "wybierz próbę");
        tile(Door.REST, TRIALS, trials.hidden(player).build(), click -> menus.trials(member));
        tile(
                Door.REST,
                GUILD,
                item(Material.GOLD_INGOT)
                        .name(GOLD + "Gildia")
                        .line(
                                guild.isEmpty()
                                        ? "Nie masz gildii. Załóż ją lub dołącz."
                                        : TEXT + "Twoja gildia: " + GOLD + "<guild>",
                                net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.unparsed("guild", guild))
                        .line("Skarbiec, drzewko, ranking i kronika.")
                        .action("LPM", "otwórz gildię")
                        .hidden(player)
                        .build(),
                click -> menus.guild(member));
        area(
                STATS,
                item(Material.BOOK)
                        .name(TURQUOISE + "Statystyki")
                        .line("Lochy, rekordy, pomocnicy i bronie.")
                        .action("LPM", "zobacz swoje postępy")
                        .hidden(player)
                        .build(),
                () -> menus.stats(member));
        tile(Door.REST, DUO, DuoScreen.tile(menus, member), click -> menus.duo(member));
        put(
                BACK,
                item(Material.OAK_DOOR)
                        .name(GOLD + "Wyjdź do lobby")
                        .line("Kończysz grę w Legendach. Postępy są zapisane.")
                        .action("LPM", "wróć do lobby")
                        .model(player, "common", "back")
                        .build(),
                () -> menus.lobby(member));
        area(
                COMPASS,
                item(Material.RECOVERY_COMPASS)
                        .name(GOLD + "Kompas Koloseum")
                        .line("Szybka podróż do stanowisk.")
                        .line(MUTED + "Też na pasku: slot 9.")
                        .action("LPM", "otwórz kompas")
                        .hidden(player)
                        .build(),
                () -> menus.compass(member));
        put(
                HELP,
                item(Material.WRITABLE_BOOK)
                        .name(GOLD + "Jak grać?")
                        .line("Slot 1: broń • LPM atak, PPM i Shift+PPM moce.")
                        .line("F: ultimate • Q lub 2× A/S/D: unik.")
                        .line("Nowe ruchy broni: poziom 2, 4, 8 i 12.")
                        .line("Czerwone pole: tu zaraz uderzy wróg, wyjdź z niego.")
                        .line("Złota poświata bossa: Twoje ciosy ×1,5.")
                        .line("Sloty 2–4: pomocnicy (PPM w walce).")
                        .line("Slot 6: kogo widzisz • 7: to menu • 8: sklep • 9: kompas.")
                        .model(player, "menu", "help")
                        .build(),
                (Runnable) null);
        close();
        int[] next = next();
        if (next != null) point(next[1]);
    }

    /** A tile of a part of the game that may still wait for its step of the tutorial. */
    private void tile(Door door, int[] slots, ItemStack item, Consumer<Click> action) {
        if (Tutorial.open(member, door)) {
            area(slots, item, action);
            return;
        }
        ItemStack shut = item(Material.IRON_BARS)
                .name(LOCKED + "🔒 " + MUTED + "Jeszcze zamknięte")
                .line(WARNING + "Najpierw dokończ samouczek.")
                .line("Otworzy się samo, gdy przyjdzie jego kolej.")
                .hidden(player)
                .build();
        area(slots, shut, click -> Tutorial.shut(member, door));
    }

    /** The tile the tutorial waits for, or null. */
    private int[] next() {
        if (Tutorial.at(member, TutorialStep.HATCH)) return HATCHERY;
        if (Tutorial.at(member, TutorialStep.TEAM)) return HELPERS;
        return Tutorial.at(member, TutorialStep.ROOM) || Tutorial.at(member, TutorialStep.BOSS) ? MAP : null;
    }

    /** Dark sheets with padlocks over what is shut, and a golden frame around what the tutorial waits for. */
    private void lessons(MenuArt.Title title) {
        if (!Tutorial.active(member)) return;
        if (!Tutorial.open(member, Door.DUNGEONS)) TutorialArt.over(title, Spot.SHUT_WIDE_TOP, MAP[0]);
        if (!Tutorial.open(member, Door.FORGE)) TutorialArt.over(title, Spot.SHUT_TOP, WEAPONS[0]);
        TutorialArt.over(title, Spot.SHUT_TOP, ARMOR[0]);
        TutorialArt.over(title, Spot.SHUT_TOP, ALCHEMIST[0]);
        TutorialArt.over(title, Spot.SHUT_WIDE_LOW, TRIALS[0]);
        if (!Tutorial.open(member, Door.HELPERS)) TutorialArt.over(title, Spot.SHUT_LOW, HELPERS[0]);
        if (!Tutorial.open(member, Door.EGGS)) TutorialArt.over(title, Spot.SHUT_LOW, HATCHERY[0]);
        TutorialArt.over(title, Spot.SHUT_LOW, GUILD[0]);
        TutorialArt.over(title, Spot.SHUT_SMALL, DUO[0]);
        int[] next = next();
        if (next != null) TutorialArt.over(title, next == MAP ? Spot.LIT_MAP : Spot.LIT_TILE, next[0]);
    }
}
