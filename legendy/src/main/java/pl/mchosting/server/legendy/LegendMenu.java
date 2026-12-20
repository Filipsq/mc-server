package pl.mchosting.server.legendy;

import java.util.Arrays;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

final class LegendMenu {
    static Component text(String s) {
        return MiniMessage.miniMessage().deserialize(s);
    }

    static ItemStack item(Material type, String name, String... details) {
        ItemStack item = new ItemStack(type);
        item.editMeta(meta -> {
            meta.displayName(text("<!italic>" + name));
            meta.lore(Arrays.stream(details)
                    .map(line -> text("<!italic><gray>" + line))
                    .toList());
        });
        return item;
    }

    static ItemStack shell(int egg) {
        ItemStack shell = new ItemStack(Material.DRAGON_EGG);
        shell.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "legendy/egg" + egg)));
        return shell;
    }

    private static final String[] FINISH = {
        "<white> ", "<gold> ", "<aqua> ", "<light_purple> ", "<yellow> ", "<dark_purple> "
    };

    /**
     * A companion as an item: the hotbar (slots 2-5), the companions that follow the player and the hatching show.
     * The model shows the companion's form.
     */
    static ItemStack hero(Roster r, int id) {
        int rank = Roster.rank(id);
        int place = r.team.indexOf(id);
        ItemStack icon = item(
                Material.AMETHYST_SHARD,
                "<" + Roster.COLORS[rank] + ">" + Roster.NAMES[id] + " ★".repeat(r.stars[id]) + FINISH[r.stars[id]]
                        + Roster.FORMS[r.stars[id]],
                CompanionScreen.element(id) + "<gray> • " + Roster.RANKS[rank] + " • moc " + r.power(id) + " • "
                        + Affinity.cooldown(r, id) / 4 + " s",
                "<white>" + Roster.SKILLS[id],
                place >= 0 ? "<green>✓ W drużynie • miejsce " + (place + 1) : "<gray>Poza drużyną",
                "<#F6C453>» PPM: <white>moc w walce, pokaz w lobby",
                "<#F6C453>» Z otwartym menu Pomocników: <white>kliknij, aby zdjąć");
        icon.editMeta(meta -> meta.setItemModel(
                new NamespacedKey("mchosting", "legendy/h" + id + (r.stars[id] > 0 ? "_s" + r.stars[id] : ""))));
        return icon;
    }

    static Inventory open(Expedition.Member member, Expedition room) {
        Player p = member.player;
        Roster r = member.roster;
        boolean duo = room.party.size() == 2;
        Inventory inv = Bukkit.createInventory(null, 27, LegendsUi.title(p, LegendsUi.HOME, "<white><bold>✦ LEGENDY"));
        inv.setItem(1, item(Material.GOLD_INGOT, "<gold>Gildia", "Członkowie, punkty i drzewko"));
        inv.setItem(
                10,
                item(
                        Material.RECOVERY_COMPASS,
                        "<green>Podróże",
                        "Mapa lochów i skróty po Koloseum",
                        "Lochy ukończone • " + member.completedDungeons() + "/50"));
        inv.setItem(12, item(Material.AMETHYST_SHARD, "<light_purple>Pomocnicy", "Drużyna • " + r.team.size() + "/4"));
        inv.setItem(14, item(Material.IRON_SWORD, "<aqua>Zbrojownia", "Broń, rangi i trening"));
        inv.setItem(16, item(Material.DRAGON_EGG, "<gold>Wylęgarnia", "Jajka, zestawy i szanse"));
        inv.setItem(
                21,
                item(
                        Material.NAME_TAG,
                        duo ? "<green>Duet • opuść grupę" : "<aqua>Graj w duecie",
                        "/legendy zapros NICK"));
        inv.setItem(23, item(Material.BEACON, "<light_purple>Wyzwania końcowe", "Wybierz tryb wyzwania"));
        inv.setItem(26, item(Material.RED_BED, "<red>Powrót do huba"));
        p.openInventory(inv);
        return inv;
    }
}
