package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.*;

import java.util.ArrayList;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import pl.mchosting.server.legendy.Expedition.Member;

final class TravelMenu {
    static ItemStack egg(Member m, int egg) {
        var lore = new ArrayList<String>();
        int[] pool = Atlas.pool(egg), weights = Atlas.weights(egg);
        for (int i = 0; i < 5; i++) {
            int id = pool[i];
            String mark = m.roster.xp[id] > 0 ? "<green>✓ " : "<dark_gray>◼ ";
            double chance = m.roster.pity == 29 ? (i == 4 ? 100 : 0) : weights[i] / 1000.0;
            lore.add(mark + "<white>" + Roster.NAMES[id] + " • " + chance + "%");
        }
        lore.add("Gwarancja za " + (30 - m.roster.pity) + " otwarć");
        lore.add(
                egg / 2 <= m.roster.unlocked
                        ? "<green>Kliknij, aby wykluć za " + Atlas.cost(egg) + " ◆"
                        : "<red>Odblokuj loch " + (egg / 2 + 1));
        return Plaza.model("egg" + egg, "<gold>" + Atlas.egg(egg), lore.toArray(String[]::new));
    }

    static void preview(Member m, int egg) {
        var inventory = Bukkit.createInventory(null, 27, text("<gold>" + Atlas.egg(egg)));
        int[] pool = Atlas.pool(egg), weights = Atlas.weights(egg);
        for (int i = 0; i < 5; i++) {
            int id = pool[i];
            boolean owned = m.roster.xp[id] > 0;
            double chance = m.roster.pity == 29 ? (i == 4 ? 100 : 0) : weights[i] / 1000.0;
            String title = (owned ? "<green>" : "<gray>") + Roster.NAMES[id];
            String odds = chance + "% • " + Roster.RANKS[Roster.rank(id)];
            inventory.setItem(
                    2 + i,
                    owned
                            ? Plaza.model("h" + id, title, odds, "Odblokowany")
                            : item(Material.BLACK_DYE, title, odds, "Jeszcze nieodkryty"));
        }
        inventory.setItem(18, item(Material.ARROW, "<yellow>Wróć do wylęgarni"));
        inventory.setItem(22, egg(m, egg));
        m.egg = egg;
        m.panel = 15;
        m.menu = inventory;
        m.player.openInventory(inventory);
    }

    static void open(Member m, boolean eggs) {
        var inventory = Bukkit.createInventory(
                null, 54, text("<gold>" + (eggs ? "Wylęgarnia" : "Mapa lochów") + " • " + Atlas.REGIONS[m.page]));
        for (int i = 0; i < 10; i++)
            inventory.setItem(
                    i,
                    item(
                            Islands.FLOOR[i],
                            (i == m.page ? "<green>✓ " : "<gold>") + Atlas.REGIONS[i],
                            "Kliknij, aby zobaczyć " + (eggs ? "jajka" : "lochy")));
        for (int i = 0; i < (eggs ? 10 : 5); i++) {
            int id = m.page * (eggs ? 10 : 5) + i;
            inventory.setItem(
                    19 + i,
                    eggs
                            ? egg(m, id)
                            : item(
                                    id <= m.roster.unlocked ? Islands.FLOOR[m.page] : Material.BARRIER,
                                    "<gold>" + Atlas.dungeon(id),
                                    id == 0 ? "<green>Tutaj zacznij" : Battle.BOSSES[m.page],
                                    id <= m.roster.unlocked
                                            ? "<green>Kliknij, aby rozpocząć"
                                            : "<red>Ukończ poprzedni loch"));
        }
        inventory.setItem(
                40,
                item(
                        Material.PAPER,
                        "<aqua>" + (eggs ? "Najedź na jajko, aby zobaczyć szanse" : "Zacznij od pierwszego lochu"),
                        eggs ? "✓ • już masz tego pomocnika" : "Każda kraina ma pięć lochów."));
        inventory.setItem(49, item(Material.NETHER_STAR, "<aqua>Menu Legend"));
        m.panel = eggs ? 13 : 14;
        m.menu = inventory;
        m.player.openInventory(inventory);
    }
}
