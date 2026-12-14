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

    static ItemStack hero(Roster r, int id) {
        int rank = Roster.rank(id);
        ItemStack icon = item(
                Material.AMETHYST_SHARD,
                "<" + Roster.COLORS[rank] + ">" + Roster.NAMES[id] + " ★".repeat(r.stars[id]),
                Roster.RANKS[rank] + " • " + Roster.skill(id),
                "Poziom " + r.level(id) + " • Moc " + r.power(id),
                r.team.contains(id) ? "<green>W drużynie • LPM usuwa" : "<yellow>LPM • dodaj do drużyny",
                r.stars[id] == 3 ? "Maksymalna ewolucja" : "PPM • ewolucja za " + r.price(id) + " ◆");
        icon.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "legendy/h" + id)));
        return icon;
    }

    static int heroSlot(int id) {
        return 9 + id / 7 * 9 + id % 7;
    }

    static int heroAt(int slot) {
        for (int i = 0; i < Roster.NAMES.length; i++) if (heroSlot(i) == slot) return i;
        return -1;
    }

    private static ItemStack preview(int id) {
        if (id < Roster.ORIGINAL_COUNT) return item(Material.GRAY_DYE, "<gray>???", Roster.RANKS[Roster.rank(id)]);
        ItemStack icon = item(
                Material.AMETHYST_SHARD,
                "<gray>" + Roster.NAMES[id],
                Roster.RANKS[Roster.rank(id)],
                Roster.skill(id),
                "<yellow>Do zdobycia w przywołaniu");
        icon.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "legendy/h" + id)));
        return icon;
    }

    static Inventory open(Player p, Roster r, boolean duo) {
        Inventory inv = Bukkit.createInventory(
                null, 45, text("<dark_purple><b>LEGENDY</b>   ◆ " + r.gems + "   • " + r.team.size() + "/4"));
        Material[] icons = {Material.OAK_SAPLING, Material.CHISELED_SANDSTONE, Material.BLUE_ICE};
        for (int i = 0; i < 3; i++)
            inv.setItem(
                    2 + i * 2,
                    item(
                            i <= r.unlocked ? icons[i] : Material.BARRIER,
                            "<gold>" + Battle.ZONES[i],
                            Battle.BOSSES[i],
                            i <= r.unlocked ? "<green>Rozpocznij wyprawę" : "Pokonaj poprzedniego bossa"));
        for (int i = 0; i < Roster.NAMES.length; i++) inv.setItem(heroSlot(i), r.xp[i] > 0 ? hero(r, i) : preview(i));
        inv.setItem(
                16,
                item(
                        Material.END_CRYSTAL,
                        "<light_purple>Przywołaj • 50 ◆",
                        "Duplikat daje 10 PD",
                        "Do gwarancji legendy lub lepszej: " + (30 - r.pity)));
        inv.setItem(
                25,
                item(
                        Material.NAME_TAG,
                        duo ? "<green>Duet • opuść grupę" : "<aqua>Graj w duecie",
                        "Znajomy może dołączyć z huba",
                        "przez listę znajomych przed wyprawą."));
        inv.setItem(
                40,
                item(
                        Material.BOOK,
                        "<yellow>Jak grać?",
                        "Wybierz do 4 bohaterów i kliknij świat.",
                        "Atakują automatycznie. Wybierz slot",
                        "1–4 i kliknij PPM, aby użyć zdolności.",
                        "Poza walką PPM otwiera to menu."));
        inv.setItem(44, item(Material.RED_BED, "<red>Powrót do huba"));
        p.openInventory(inv);
        return inv;
    }
}
