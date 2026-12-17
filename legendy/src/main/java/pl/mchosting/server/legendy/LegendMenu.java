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

    static ItemStack hero(Roster r, int id) {
        int rank = Roster.rank(id);
        ItemStack icon = item(
                Material.AMETHYST_SHARD,
                "<" + Roster.COLORS[rank] + ">" + Roster.NAMES[id] + " ★".repeat(r.stars[id]) + FINISH[r.stars[id]]
                        + Roster.FORMS[r.stars[id]],
                "Żywioł • " + Affinity.of(id).label + " • " + Affinity.cooldown(r, id) / 4 + " s",
                "Duplikaty " + r.copies[id] + " • Shift+LPM łączy 2",
                "Shift+PPM • zaoferuj kopię w duecie",
                Roster.RANKS[rank] + " • " + Roster.SKILLS[id],
                "Poziom " + r.level(id) + " • Moc " + r.power(id),
                r.team.contains(id) ? "<green>W drużynie • LPM usuwa" : "<yellow>LPM • dodaj do drużyny",
                r.stars[id] == Roster.MAX_STARS
                        ? "Maksymalna ewolucja"
                        : "PPM • " + Roster.FORMS[r.stars[id] + 1] + " za " + r.price(id) + " ◆");
        icon.editMeta(meta -> meta.setItemModel(
                new NamespacedKey("mchosting", "legendy/h" + id + (r.stars[id] > 0 ? "_s" + r.stars[id] : ""))));
        return icon;
    }

    private static String offer(Expedition.Member m) {
        return m.offer < 0 ? "—" : Roster.NAMES[m.offer];
    }

    static Inventory open(Expedition.Member member, Expedition room) {
        Player p = member.player;
        Roster r = member.roster;
        boolean duo = room.party.size() == 2;
        Inventory inv = Bukkit.createInventory(null, 27, LegendsUi.title(p, LegendsUi.HOME, "<white><bold>✦ LEGENDY"));
        inv.setItem(1, item(Material.GOLD_INGOT, "<gold>Gildia", "Członkowie, punkty i drzewko"));
        inv.setItem(7, item(Material.COMPASS, "<aqua>Koloseum", "Pawilony i szybka podróż"));
        inv.setItem(
                10,
                item(Material.FILLED_MAP, "<green>Mapa lochów", "Ukończone • " + member.completedDungeons() + "/50"));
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

    static Inventory companions(Expedition.Member member, Expedition room) {
        Roster r = member.roster;
        boolean duo = room.party.size() == 2;
        long owned = Arrays.stream(r.xp).filter(xp -> xp > 0).count();
        Inventory inv = Bukkit.createInventory(
                null,
                45,
                LegendsUi.title(member.player, LegendsUi.COMPANIONS, "<white><bold>Pomocnicy • " + owned + "/165"));
        if (duo) {
            Expedition.Member other = room.party.get(room.party.get(0) == member ? 1 : 0);
            inv.setItem(
                    38,
                    item(
                            Material.EMERALD,
                            "<green>Potwierdź wymianę",
                            "Dajesz • " + offer(member),
                            "Otrzymasz • " + offer(other),
                            other.accepted ? "Partner potwierdził" : "Partner wybiera",
                            "PPM • anuluj"));
        }
        inv.setItem(36, item(Material.ARROW, "<aqua>Poprzednia kolekcja"));
        inv.setItem(42, item(Material.ARROW, "<aqua>Następna kolekcja"));
        inv.setItem(
                37,
                item(
                        Material.BOOK,
                        "<gold>" + (member.collection == 0 ? "Pierwsze Legendy" : Atlas.REGIONS[member.collection - 1]),
                        "Kolekcja " + (member.collection + 1) + "/11",
                        "Strzałki na dole zmieniają kolekcję."));
        for (int i = 0; i < Roster.GROUP; i++) {
            int id = member.collection * Roster.GROUP + i;
            inv.setItem(
                    10 + i / 5 * 9 + i % 5,
                    r.xp[id] > 0
                            ? hero(r, id)
                            : Plaza.model(
                                    "shadow_h" + id,
                                    "<gray>" + Roster.NAMES[id],
                                    Roster.RANKS[Roster.rank(id)],
                                    Roster.SKILLS[id],
                                    "Jeszcze nieodkryty"));
        }
        inv.setItem(44, item(Material.ARROW, "<yellow>Wróć do menu Legend"));
        inv.setItem(
                40,
                item(
                        Material.BOOK,
                        "<yellow>Jak grać?",
                        "Wybierz do 4 bohaterów i kliknij świat.",
                        "1 • LPM atak, PPM moc, Shift+PPM zmiana.",
                        "F unik • Shift+F ultimate • E • wzmocnienia.",
                        "Sloty 2–5 • PPM aktywuje pomocnika.",
                        "Poza walką PPM otwiera to menu."));
        inv.setItem(
                41,
                item(
                        Material.NETHER_STAR,
                        "<gold>Synergie • 2 zdolności w 4 s",
                        "<aqua>" + Affinity.summary(r),
                        "Ogień + Wiatr • obrażenia obszarowe",
                        "Woda + Piorun • obrażenia i 2 znaki",
                        "Lód + Cień • zamrożenie i osłona",
                        "<yellow>Premie form sumują się przy użyciu mocy",
                        "Shiny • +3 energii   Rainbow • −1 s odnowienia",
                        "Awakened • dodatkowy znak",
                        "Divine • +6 osłony   Eclipse • dodatkowy cios"));
        member.player.openInventory(inv);
        return inv;
    }
}
