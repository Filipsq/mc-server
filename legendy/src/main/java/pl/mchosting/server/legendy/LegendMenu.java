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
        int page = member.page;
        Inventory inv = Bukkit.createInventory(
                null, 45, text("<dark_purple><b>LEGENDY</b>   ◆ " + r.gems + "   • " + r.team.size() + "/4"));
        inv.setItem(1, item(Material.GOLD_INGOT, "<gold>Gildia • drzewko", "/legendy gildia stworz NAZWA"));
        inv.setItem(35, item(Material.BEACON, "<red>Wyzwania końcowe", "Ukończ 50. loch"));
        inv.setItem(0, item(Material.ARROW, "<yellow>Poprzednia dzielnica"));
        inv.setItem(7, item(Material.COMPASS, "<green>Mapa Koloseum", "8 pawilonów • szybka podróż"));
        inv.setItem(8, item(Material.ARROW, "<yellow>Następna dzielnica"));
        for (int i = 0; i < 5; i++) {
            int level = page * 5 + i;
            inv.setItem(
                    2 + i,
                    item(
                            level <= r.unlocked ? Islands.FLOOR[page] : Material.BARRIER,
                            "<gold>" + Atlas.dungeon(level),
                            Battle.BOSSES[level / 5],
                            Atlas.RULES[i],
                            level <= r.unlocked ? "<green>Rozpocznij wyprawę" : "Pokonaj poprzedniego bossa"));
        }
        inv.setItem(34, item(Material.ENDER_PEARL, "<aqua>Przenieś do jajek", Atlas.REGIONS[page]));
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
                            : item(
                                    Material.GRAY_DYE,
                                    "<gray>" + Roster.NAMES[id],
                                    Roster.RANKS[Roster.rank(id)],
                                    Roster.SKILLS[id],
                                    "Żywioł • " + Affinity.of(id).label));
        }
        if (member.egg < 0)
            inv.setItem(
                    16,
                    item(
                            Material.DRAGON_EGG,
                            "<light_purple>Jajka",
                            "Kliknij, aby przejść do dzielnicy.",
                            "Podejdź do jajka i kliknij PPM."));
        else {
            int egg = member.egg;
            java.util.List<String> lore = new java.util.ArrayList<>();
            int[] pool = Atlas.pool(egg), weights = Atlas.weights(egg);
            for (int i = 0; i < 5; i++)
                lore.add("<" + Roster.COLORS[Roster.rank(pool[i])] + ">" + Roster.NAMES[pool[i]] + " • "
                        + (r.pity == 29 ? (i == 4 ? 100 : 0) : weights[i] / 1000.0) + "%");
            lore.add("Gwarancja legendy za " + (30 - r.pity));
            lore.add(
                    egg / 2 <= r.unlocked
                            ? "<green>Wykluj za " + Atlas.cost(egg) + " ◆"
                            : "<red>Wymagany poziom " + (egg / 2 + 1));
            ItemStack display =
                    item(Material.DRAGON_EGG, "<light_purple>" + Atlas.egg(egg), lore.toArray(String[]::new));
            display.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "legendy/egg" + egg)));
            inv.setItem(16, display);
        }
        inv.setItem(
                25,
                item(
                        Material.NAME_TAG,
                        duo ? "<green>Duet • opuść grupę" : "<aqua>Graj w duecie",
                        "/legendy zapros NICK",
                        "Zaproś znajomego z huba przed wyprawą."));
        inv.setItem(
                40,
                item(
                        Material.BOOK,
                        "<yellow>Jak grać?",
                        "Wybierz do 4 bohaterów i kliknij świat.",
                        "1 • LPM atak, PPM moc, Shift+PPM zmiana.",
                        "F unik • Shift+F ultimate • 6/7 rozwój.",
                        "Sloty 2–5 • PPM aktywuje pomocnika.",
                        "Poza walką PPM otwiera to menu."));
        inv.setItem(
                43,
                item(
                        Material.ENDER_EYE,
                        "<aqua>Przenieś do portali",
                        Atlas.REGIONS[page],
                        "Minibossowie • 3, 6, 9",
                        "Główny boss • 10"));
        inv.setItem(44, item(Material.RED_BED, "<red>Powrót do huba"));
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
        p.openInventory(inv);
        return inv;
    }
}
