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
        var inventory = Bukkit.createInventory(
                null, 54, LegendsUi.title(m.player, LegendsUi.EGG, "<white><bold>" + Atlas.egg(egg)));
        int[] pool = Atlas.pool(egg), weights = Atlas.weights(egg);
        for (int i = 0; i < 5; i++) {
            int id = pool[i];
            boolean owned = m.roster.xp[id] > 0;
            double chance = m.roster.pity == 29 ? (i == 4 ? 100 : 0) : weights[i] / 1000.0;
            String title = (owned ? "<green>" : "<gray>") + Roster.NAMES[id];
            String odds = chance + "% • " + Roster.RANKS[Roster.rank(id)];
            inventory.setItem(
                    11 + i,
                    owned
                            ? Plaza.model("h" + id, title, odds, "Odblokowany")
                            : Plaza.model("shadow_h" + id, title, odds, "Jeszcze nieodkryty"));
        }
        inventory.setItem(49, LegendsUi.back("Wróć do wylęgarni"));
        inventory.setItem(22, egg(m, egg));
        for (int count : new int[] {1, 4, 10}) {
            int cost = Atlas.cost(egg) * count;
            int slot = LegendsUi.EGG_BUTTONS[count == 1 ? 0 : count == 4 ? 1 : 2];
            boolean unlocked = egg / 2 <= m.roster.unlocked;
            boolean canBuy = unlocked && m.roster.gems >= cost;
            ItemStack button = item(
                    canBuy ? Material.EMERALD : Material.GRAY_DYE,
                    (canBuy ? "<green>" : "<gray>") + "Otwórz ×" + count,
                    "<aqua>" + cost + " kryształów",
                    !unlocked
                            ? "<red>Odblokuj loch " + (egg / 2 + 1)
                            : canBuy ? "<green>Kliknij, aby otworzyć" : "<red>Za mało kryształów");
            if (m.player.hasResourcePack()) {
                String icon = "legendy/buy_" + count + (canBuy ? "" : "_locked");
                button.editMeta(meta -> meta.setItemModel(new org.bukkit.NamespacedKey("mchosting", icon)));
            } else button.setAmount(count);
            inventory.setItem(slot, button);
        }
        m.egg = egg;
        m.panel = 15;
        m.menu = inventory;
        m.player.openInventory(inventory);
    }

    static void open(Member m, boolean eggs) {
        if (!eggs) {
            openDungeons(m);
            return;
        }
        var inventory = Bukkit.createInventory(
                null,
                54,
                LegendsUi.title(m.player, LegendsUi.HATCHERY, "<white><bold>Wylęgarnia • " + Atlas.REGIONS[m.page]));
        for (int i = 0; i < 10; i++) {
            inventory.setItem(i, item(Islands.FLOOR[i], (i == m.page ? "<green>✓ " : "<gold>") + Atlas.REGIONS[i]));
            inventory.setItem(19 + i, egg(m, m.page * 10 + i));
        }
        inventory.setItem(
                40, item(Material.PAPER, "<aqua>Najedź na jajko, aby zobaczyć szanse", "✓ • już masz tego pomocnika"));
        inventory.setItem(49, LegendsUi.back("Menu główne Legend"));
        m.panel = 13;
        m.menu = inventory;
        m.player.openInventory(inventory);
    }

    private static void openDungeons(Member m) {
        int completed = m.completedDungeons();
        var inventory = Bukkit.createInventory(
                null,
                54,
                LegendsUi.title(m.player, LegendsUi.DUNGEONS, "<white><bold>Mapa lochów • " + completed + "/50"));
        for (int id = 0; id < 50; id++) {
            boolean clear = id < completed;
            boolean unlocked = id <= m.roster.unlocked;
            inventory.setItem(
                    id,
                    item(
                            unlocked ? Islands.FLOOR[id / 5] : Material.GRAY_STAINED_GLASS_PANE,
                            (clear ? "<green>✓ " : unlocked ? "<yellow>◆ " : "<gray>■ ") + (id + 1) + " • "
                                    + Atlas.dungeon(id),
                            Atlas.REGIONS[id / 5] + " • " + Battle.BOSSES[id / 5],
                            clear
                                    ? "<green>Ukończony • zagraj ponownie"
                                    : unlocked
                                            ? "<yellow>Odblokowany • rozpocznij"
                                            : "<gray>Zablokowany • ukończ poprzedni loch"));
        }
        inventory.setItem(51, item(Material.ENDER_PEARL, "<aqua>Koloseum", "Skróty do jajek, portali i pawilonów"));
        inventory.setItem(53, LegendsUi.back("Menu główne Legend"));
        m.panel = 14;
        m.menu = inventory;
        m.player.openInventory(inventory);
    }
}
