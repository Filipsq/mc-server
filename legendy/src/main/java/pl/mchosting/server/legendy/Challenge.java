package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.*;

import org.bukkit.*;
import pl.mchosting.server.legendy.Expedition.Member;

enum Challenge {
    NORMAL("Kampania"),
    NIGHTMARE("Koszmar"),
    RUSH("Boss Rush"),
    TOWER("Wieża"),
    RAID("Rajd świata");
    final String title;

    Challenge(String title) {
        this.title = title;
    }

    static final int GOAL = 30;

    static void open(Member m, Guilds guilds) {
        var inv = Bukkit.createInventory(null, 27, text("<gold>Wyzwania po ukończeniu 50. lochu"));
        inv.setItem(
                10,
                item(
                        Material.NETHER_STAR,
                        "<red>Koszmar",
                        "Pełny loch • podwójne zdrowie wrogów",
                        "Wybierz loch na następnej stronie"));
        inv.setItem(
                12,
                item(
                        Material.DRAGON_HEAD,
                        "<gold>Boss Rush",
                        "10 bossów • wspólna pula życia",
                        "Po każdej walce odzyskujesz 10 ❤"));
        inv.setItem(
                14,
                item(
                        Material.BEACON,
                        "<aqua>Wieża",
                        "Kolejni bossowie z coraz większą pulą życia",
                        "Rekord • " + Plaza.get(m, "tower")));
        inv.setItem(
                16,
                item(
                        Material.END_CRYSTAL,
                        "<light_purple>Rajd świata • Nox",
                        "Drużyny pokonują wcielenia wspólnego bossa.",
                        "Dziś • " + guilds.amount("raid." + Plaza.today()) + "/" + GOAL,
                        "Po zwycięstwie serwera odbierz 1000 PG.",
                        "Kliknij, aby walczyć lub odebrać premię."));
        inv.setItem(22, item(Material.ARROW, "<yellow>Powrót"));
        m.panel = 10;
        m.menu = inv;
        m.player.openInventory(inv);
    }

    static void choose(Member m) {
        var inv = Bukkit.createInventory(null, 54, text("<red>Koszmar • wybierz loch"));
        for (int i = 0; i < 50; i++)
            inv.setItem(i, item(Islands.FLOOR[i / 5], "<gold>" + Atlas.dungeon(i), "Kliknij, aby rozpocząć"));
        inv.setItem(53, item(Material.ARROW, "<yellow>Powrót"));
        m.panel = 11;
        m.menu = inv;
        m.player.openInventory(inv);
    }

    int level(int floor) {
        return this == RAID ? 49 : (floor - 1) % 10 * 5 + 4;
    }

    int multiplier(int floor) {
        return switch (this) {
            case NORMAL -> 100;
            case NIGHTMARE -> 200;
            case RAID -> 300;
            case RUSH -> 140;
            case TOWER -> Math.min(50000, 150 + floor * 25);
        };
    }

    boolean continues(int floor) {
        return this == TOWER || this == RUSH && floor < 10;
    }
}
