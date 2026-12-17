package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.*;

import java.util.*;
import org.bukkit.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.SkullMeta;
import pl.mchosting.server.legendy.Expedition.Member;

final class GuildMenu {
    private final Guilds store;
    private final Member member;
    private final UUID me;
    private final String group;
    private final Map<Integer, Runnable> buttons = new HashMap<>();
    private Inventory inventory;

    GuildMenu(Guilds store, Member member) {
        this.store = store;
        this.member = member;
        me = member.player.getUniqueId();
        group = store.guild(me);
    }

    private void begin(String title) {
        buttons.clear();
        inventory = Bukkit.createInventory(null, 54, text("<dark_purple><bold>" + title));
        button(45, item(Material.ARROW, "<yellow>Panel gildii"), this::home);
        inventory.setItem(49, item(Material.NETHER_STAR, "<aqua>Menu Legend"));
    }

    private void button(int slot, ItemStack icon, Runnable action) {
        inventory.setItem(slot, icon);
        buttons.put(slot, action);
    }

    private void show() {
        member.guildMenu = this;
        member.panel = 12;
        member.menu = inventory;
        member.player.openInventory(inventory);
    }

    void click(int slot) {
        if (!group.equals(store.guild(me))) {
            store.open(member);
            return;
        }
        member.menu = inventory;
        buttons.getOrDefault(slot, () -> {}).run();
    }

    private boolean leader() {
        return store.owner(group, me);
    }

    private long balance() {
        return store.amount("bank." + group);
    }

    private long wallet() {
        return store.amount("points." + me);
    }

    private long bosses(UUID id) {
        return store.amount("bosses." + group + "." + id);
    }

    private String activity(UUID id) {
        long last = store.amount("last." + group + "." + id);
        return last == 0 ? "Brak wyniku od aktualizacji" : "Ostatni boss • " + java.time.LocalDate.ofEpochDay(last);
    }

    private String status(UUID id) {
        return (store.owner(group, id) ? "Lider" : "Członek") + " • "
                + (Bukkit.getPlayer(id) == null ? "<gray>offline" : "<green>online");
    }

    void home() {
        begin(group.isEmpty() ? "Gildie Legend" : "Gildia • " + group);
        if (group.isEmpty()) {
            inventory.setItem(
                    20,
                    item(
                            Material.WRITABLE_BOOK,
                            "<gold>Załóż gildię",
                            "/legendy gildia stworz NAZWA",
                            "3–16 liter, cyfr lub _",
                            "Saldo • " + wallet() + " PG"));
            buttons.put(20, () -> {
                member.player.closeInventory();
                member.tell(
                        "<gold><click:suggest_command:'/legendy gildia stworz '>[Kliknij i dopisz nazwę gildii]</click>");
            });
            var invite = store.pending.get(me);
            if (invite != null && invite.until() > System.currentTimeMillis()) {
                button(
                        24,
                        item(Material.EMERALD, "<green>Dołącz • " + invite.guild(), "Kliknij, aby przyjąć zaproszenie"),
                        () -> {
                            if (store.pending.get(me) == invite) store.command(member, "dolacz");
                            if (store.guild(me).isEmpty()) home();
                        });
            } else
                inventory.setItem(
                        24, item(Material.PAPER, "<yellow>Oczekiwanie na zaproszenie", "Poproś lidera o zaproszenie."));
        } else {
            var ids = store.members(group);
            long online =
                    ids.stream().filter(id -> Bukkit.getPlayer(id) != null).count();
            int mask = (int) store.amount("tree." + group);
            long spent = store.spent(group);
            inventory.setItem(
                    4,
                    item(
                            Material.BEACON,
                            "<gold>" + group,
                            "Lider • " + store.name(UUID.fromString(store.data.getProperty("owner." + group))),
                            "Online • " + online + "/" + ids.size(),
                            "Rozwój • " + Integer.bitCount(mask) + "/21",
                            "Łączne wpłaty • " + (balance() + spent) + " PG"));
            button(
                    19,
                    item(
                            Material.PLAYER_HEAD,
                            "<green>Członkowie i ranking wpłat",
                            "Online • " + online + "/" + ids.size(),
                            "Kliknij gracza, aby zobaczyć profil"),
                    () -> players(0, false));
            button(
                    21,
                    item(
                            Material.GOLD_BLOCK,
                            "<gold>Skarbiec • " + balance() + " PG",
                            "Wydatki • " + spent + " PG",
                            "Twoje wpłaty • " + store.given(group, me) + " PG",
                            "Twoje saldo • " + wallet() + " PG"),
                    this::bank);
            button(
                    23,
                    item(
                            Material.OAK_SAPLING,
                            "<green>Drzewko • " + Integer.bitCount(mask) + "/21",
                            "Furia • " + store.rank(me, 0) + "/7",
                            "Bastion • " + store.rank(me, 1) + "/7",
                            "Więź • " + store.rank(me, 2) + "/7"),
                    () -> store.tree(member));
            button(
                    25,
                    item(
                            Material.BOOK,
                            "<aqua>Kronika gildii",
                            "90 ostatnich zdarzeń",
                            "Wpłaty, zakupy i zmiany w składzie"),
                    () -> history(0));
            button(
                    30,
                    item(Material.NAME_TAG, "<yellow>Mój profil", status(me), "Pokonani bossowie • " + bosses(me)),
                    () -> profile(me, 0));
            if (leader())
                button(
                        32,
                        item(Material.EMERALD, "<green>Zaproś gracza", "Wybierz osobę online bez gildii"),
                        () -> players(0, true));
            else
                button(
                        32,
                        item(Material.RED_BED, "<red>Opuść gildię", "Wpłacone PG zostają w skarbcu"),
                        () -> confirm("Opuścić " + group + "?", () -> store.command(member, "odejdz")));
            inventory.setItem(
                    40,
                    item(
                            Material.PAPER,
                            "<yellow>Zakres statystyk",
                            "Wpłaty graczy i bossowie od aktualizacji.",
                            "Łączne wpłaty obejmują też starsze saldo",
                            "oraz koszt zakupionych ulepszeń."));
        }
        button(53, item(Material.CLOCK, "<green>Odśwież"), this::home);
        show();
    }

    void bank() {
        begin("Skarbiec • " + balance() + " PG");
        inventory.setItem(
                4,
                item(
                        Material.GOLD_INGOT,
                        "<gold>Masz " + wallet() + " PG",
                        "Wpłacono • " + store.given(group, me) + " PG",
                        "Inna kwota • /legendy gildia wplac KWOTA"));
        long[] amounts = {100, 500, 1000, 5000, wallet()};
        for (int i = 0; i < amounts.length; i++) {
            long value = amounts[i];
            boolean can = value > 0 && wallet() >= value;
            ItemStack icon = item(
                    can ? Material.EMERALD : Material.GRAY_DYE,
                    (i == 4 ? "<gold>Całe saldo • " : "<green>Wpłać ") + value + " PG",
                    can ? "Kliknij, aby przejść do potwierdzenia" : "Za mało punktów");
            button(20 + i, icon, () -> {
                if (can)
                    confirm("Wpłacić " + value + " PG?", () -> {
                        member.tell(
                                store.donate(me, value)
                                        ? "<green>Wpłacono " + value + " PG"
                                        : "<yellow>Sprawdź saldo.");
                        bank();
                    });
            });
        }
        button(40, item(Material.BOOK, "<aqua>Historia"), () -> history(0));
        show();
    }

    private void confirm(String question, Runnable action) {
        begin("Potwierdzenie");
        button(20, item(Material.LIME_CONCRETE, "<green>" + question, "Kliknij, aby potwierdzić"), action);
        button(24, item(Material.RED_CONCRETE, "<red>Anuluj"), this::home);
        show();
    }

    private void pages(int page, int size, java.util.function.IntConsumer render) {
        if (page > 0) button(47, item(Material.ARROW, "<yellow>Poprzednia"), () -> render.accept(page - 1));
        if (size > (page + 1) * 36) button(51, item(Material.ARROW, "<yellow>Następna"), () -> render.accept(page + 1));
    }

    private void players(int page, boolean recruiting) {
        List<UUID> ids = recruiting
                ? Bukkit.getOnlinePlayers().stream()
                        .filter(p -> member.player.canSee(p)
                                && store.guild(p.getUniqueId()).isEmpty())
                        .map(p -> p.getUniqueId())
                        .sorted()
                        .toList()
                : store.members(group);
        begin((recruiting ? "Zaproś gracza" : "Ranking wpłat") + " • " + (page + 1));
        if (ids.isEmpty()) inventory.setItem(22, item(Material.PAPER, "<yellow>Brak dostępnych graczy"));
        for (int i = page * 36; i < Math.min(ids.size(), page * 36 + 36); i++) {
            UUID target = ids.get(i);
            ItemStack icon = recruiting
                    ? item(
                            Material.PLAYER_HEAD,
                            "<green>" + store.name(target),
                            "Kliknij, aby wysłać zaproszenie na 60 s")
                    : item(
                            Material.PLAYER_HEAD,
                            "<gold>#" + (i + 1) + " • " + store.name(target),
                            status(target),
                            "Wpłaty • " + store.given(group, target) + " PG",
                            "Bossowie • " + bosses(target),
                            activity(target));
            icon.editMeta(SkullMeta.class, meta -> meta.setOwningPlayer(Bukkit.getOfflinePlayer(target)));
            button(i % 36, icon, () -> {
                if (recruiting) {
                    var player = Bukkit.getPlayer(target);
                    if (player != null && member.player.canSee(player))
                        store.command(member, "zapros " + player.getName());
                    home();
                } else profile(target, page);
            });
        }
        pages(page, ids.size(), p -> players(p, recruiting));
        show();
    }

    private void profile(UUID target, int page) {
        if (!group.equals(store.guild(target))) {
            home();
            return;
        }
        String name = store.name(target);
        begin("Profil • " + name);
        inventory.setItem(
                13,
                item(
                        Material.NAME_TAG,
                        "<gold>" + name,
                        status(target),
                        "Wpłaty • " + store.given(group, target) + " PG",
                        "Pokonani bossowie • " + bosses(target),
                        activity(target)));
        if (leader() && !target.equals(me)) {
            button(
                    29,
                    item(Material.GOLDEN_HELMET, "<yellow>Przekaż przywództwo"),
                    () -> confirm("Nowy lider • " + name + "?", () -> manage(target, true)));
            button(
                    33,
                    item(Material.BARRIER, "<red>Usuń z gildii"),
                    () -> confirm("Usunąć gracza " + name + "?", () -> manage(target, false)));
        }
        button(47, item(Material.PLAYER_HEAD, "<green>Lista członków"), () -> players(page, false));
        show();
    }

    private void manage(UUID target, boolean transfer) {
        if (!store.manage(me, group, target, transfer)) member.tell("<yellow>Skład lub uprawnienia uległy zmianie.");
        home();
    }

    private void history(int page) {
        long count = store.amount("seq." + group);
        int size = (int) Math.min(count, 90);
        begin("Kronika • " + (page + 1));
        for (int i = page * 36; i < Math.min(size, page * 36 + 36); i++) {
            long seq = count - i;
            String event = store.data.getProperty("event." + group + "." + seq % 90);
            inventory.setItem(i % 36, item(Material.PAPER, "<gold>#" + seq, event));
        }
        if (size == 0) inventory.setItem(22, item(Material.BOOK, "<yellow>Kronika jest pusta"));
        pages(page, size, this::history);
        show();
    }
}
