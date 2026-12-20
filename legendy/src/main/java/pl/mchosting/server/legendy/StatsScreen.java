package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.MenuArt.Align;
import pl.mchosting.server.legendy.combat.WeaponSpec;

/** Statystyki: eight painted cards with the player's real numbers. */
final class StatsScreen extends MenuScreen {
    /** First slot of each card (4 slots wide), as STAT_CARDS in legendy_gui_menu.py. */
    static final int[] CARDS = {9, 18, 27, 36, 14, 23, 32, 41};

    StatsScreen(Menus menus, Member member) {
        super(menus, member);
    }

    private LegendStats stats() {
        List<WeaponSpec> all = CombatData.armory().all();
        int weapons = (int)
                all.stream().filter(w -> member.loadout.state(w.id()) != null).count();
        return LegendStats.of(
                member.roster,
                member.completedDungeons(),
                level -> Plaza.get(member, "time_" + level),
                weapons,
                all.size(),
                Plaza.get(member, "tower"),
                menus.guilds.amount("points." + player.getUniqueId()));
    }

    private static String[] values(LegendStats s) {
        return new String[] {
            s.completed() + "/50",
            s.records() + "/50",
            s.owned() + "/" + Roster.NAMES.length,
            String.valueOf(s.eclipse()),
            "◆" + s.gems(),
            s.weapons() + "/" + s.weaponsTotal(),
            s.tower() == 0 ? "-" : String.valueOf(s.tower()),
            String.valueOf(s.guildPoints())
        };
    }

    @Override
    Component title() {
        String[] values = values(stats());
        var title = new MenuArt.Title(MenuArt.STATS);
        for (int i = 0; i < CARDS.length; i++) {
            int right = 7 + (CARDS[i] % 9 + 4) * 18 - 5;
            title.digits(
                    values[i],
                    MenuArt.CARD_ROW1 + CARDS[i] / 9 - 1,
                    right,
                    Align.RIGHT,
                    i == 4 ? "#F6C453" : "#F1F5FF");
        }
        return title.build(player, "<dark_gray>Statystyki");
    }

    @Override
    void fill() {
        LegendStats s = stats();
        Roster r = member.roster;
        String guild = menus.guilds.guild(player.getUniqueId());
        card(
                0,
                Material.FILLED_MAP,
                "Ukończone lochy",
                TEXT + s.completed() + "/50",
                "Następny cel: " + (s.completed() >= 50 ? "Próby Mistrzów" : "loch " + (r.unlocked + 1)));
        card(
                1,
                Material.CLOCK,
                "Rekordy czasu",
                TEXT + s.records() + "/50 lochów z zapisanym czasem",
                "Najlepsze czasy zapisują się od aktualizacji Sali rekordów.");
        card(
                2,
                Material.AMETHYST_SHARD,
                "Pomocnicy",
                TEXT + s.owned() + "/" + Roster.NAMES.length + " odkrytych",
                "Drużyna: " + r.team.size() + "/4 • gwarancja jajka za " + (30 - r.pity) + " otwarć");
        card(
                3,
                Material.NETHER_STAR,
                "Formy Eclipse",
                TEXT + s.eclipse() + " pomocników w najwyższej formie",
                "Ewolucje kupujesz w kolekcji pomocników.");
        card(4, Material.DIAMOND, "Kryształy", GOLD + "◆ " + s.gems(), "Za sale, bossów i zlecenie dnia.");
        card(
                5,
                Material.IRON_SWORD,
                "Bronie",
                TEXT + s.weapons() + "/" + s.weaponsTotal() + " zdobytych",
                "Wypadają z bossów na końcu lochów.");
        card(
                6,
                Material.BEACON,
                "Wieża • rekord",
                TEXT + (s.tower() == 0 ? "jeszcze bez wyniku" : "piętro " + s.tower()),
                "Próba Mistrzów: Wieża.");
        put(
                CARDS[7],
                item(Material.GOLD_INGOT)
                        .name(GOLD + "Punkty gildii")
                        .line(TEXT + s.guildPoints() + " PG na Twoim koncie")
                        .line(
                                guild.isEmpty() ? "Nie należysz do gildii." : "Gildia: <guild>",
                                net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.unparsed("guild", guild))
                        .hidden(player)
                        .build(),
                (Runnable) null);
        for (int slot : rect(CARDS[7] + 1, CARDS[7] + 3))
            inventory().setItem(slot, inventory().getItem(CARDS[7]));
        back("menu Legend", () -> menus.home(member));
        home();
        close();
    }

    private void card(int index, Material icon, String name, String value, String note) {
        var item = item(icon)
                .name(GOLD + name)
                .line(value)
                .line(note)
                .hidden(player)
                .build();
        area(rect(CARDS[index], CARDS[index] + 3), item, (Runnable) null);
    }
}
