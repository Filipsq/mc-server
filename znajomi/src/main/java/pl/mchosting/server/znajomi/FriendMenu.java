package pl.mchosting.server.znajomi;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

/**
 * The friends menus: the list with where everyone plays, open requests, inviting online players and
 * confirming a removal. Built fresh every time they open, so they always show the current state.
 */
final class FriendMenu {

    private static final int ROWS = 6;
    /** Rows 1–4: row 0 is under the window's header, row 5 holds the buttons. */
    private static final int PER_PAGE = 36;

    private static final int FIRST = 9;
    private static final int PREVIOUS = 45;
    private static final int REQUESTS = 47;
    private static final int ADD = 49;
    private static final int CLOSE = 51;
    private static final int NEXT = 53;

    private FriendMenu() {}

    /** The friend list, {@code page} counted from 0. */
    static void main(Friends friends, Player player, int page) {
        List<UUID> list = friends.sortedFriends(player.getUniqueId());
        int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
        int shown = Math.clamp(page, 0, pages - 1);
        Menu menu = new Menu(
                ROWS,
                FriendWindows.title(
                        player.getServer(),
                        FriendWindows.LIST,
                        Text.text(
                                "<dark_purple>Znajomi <dark_gray>(<count>/<max>)",
                                Placeholder.unparsed("count", String.valueOf(list.size())),
                                Placeholder.unparsed("max", String.valueOf(FriendBook.MAX_FRIENDS)))));
        List<UUID> onPage = list.subList(shown * PER_PAGE, Math.min(list.size(), (shown + 1) * PER_PAGE));
        for (int i = 0; i < onPage.size(); i++) {
            UUID friend = onPage.get(i);
            menu.set(FIRST + i, friendHead(friends, friend), (clicker, click) -> {
                if (click.isRightClick()) {
                    confirmRemove(friends, clicker, friend);
                } else {
                    friends.follow(clicker, friend);
                }
            });
        }
        if (list.isEmpty()) {
            menu.set(
                    22,
                    icon(
                            Material.PAPER,
                            "<gray>Nie masz jeszcze znajomych",
                            List.of("Kliknij <white>Dodaj znajomego</white> na dole.")));
        }
        if (shown > 0) {
            menu.set(
                    PREVIOUS,
                    icon(Material.ARROW, "<white>Poprzednia strona", List.of()),
                    (clicker, click) -> main(friends, clicker, shown - 1));
        }
        if (shown < pages - 1) {
            menu.set(
                    NEXT,
                    icon(Material.ARROW, "<white>Następna strona", List.of()),
                    (clicker, click) -> main(friends, clicker, shown + 1));
        }
        int requests =
                friends.book().requestsFor(player.getUniqueId(), friends.now()).size();
        menu.set(
                REQUESTS,
                icon(
                        requests > 0 ? Material.WRITABLE_BOOK : Material.BOOK,
                        "<yellow>Zaproszenia <white>(" + requests + ")",
                        List.of("Kto chce zostać Twoim znajomym.")),
                (clicker, click) -> requests(friends, clicker));
        menu.set(
                ADD,
                icon(
                        Material.NAME_TAG,
                        "<green>Dodaj znajomego",
                        List.of(
                                "Wybierz gracza online z listy.",
                                "Albo wpisz <white>/znajomi dodaj nick</white>.",
                                "Albo kucnij i kliknij gracza w lobby.")),
                (clicker, click) -> add(friends, clicker));
        menu.set(
                CLOSE, icon(Material.BARRIER, "<red>Zamknij", List.of()), (clicker, click) -> clicker.closeInventory());
        menu.open(player);
    }

    /** Requests waiting for the player: left click accepts, right click declines. */
    static void requests(Friends friends, Player player) {
        List<UUID> senders = friends.book().requestsFor(player.getUniqueId(), friends.now());
        Menu menu = new Menu(
                ROWS,
                FriendWindows.title(
                        player.getServer(),
                        FriendWindows.REQUESTS,
                        Text.text("<dark_purple>Zaproszenia do znajomych")));
        for (int i = 0; i < Math.min(senders.size(), PER_PAGE); i++) {
            UUID sender = senders.get(i);
            menu.set(
                    FIRST + i,
                    head(
                            friends,
                            sender,
                            "<light_purple>",
                            List.of("<green>Lewy klik: akceptuj", "<red>Prawy klik: odrzuć")),
                    (clicker, click) -> {
                        if (click.isRightClick()) {
                            friends.decline(clicker, sender);
                        } else {
                            friends.accept(clicker, sender);
                        }
                        requests(friends, clicker);
                    });
        }
        if (senders.isEmpty()) {
            menu.set(22, icon(Material.PAPER, "<gray>Brak zaproszeń", List.of("Zaproszenia ważne są 5 minut.")));
        }
        backButton(friends, menu, player);
        menu.open(player);
    }

    /** Online players to invite with one click. */
    static void add(Friends friends, Player player) {
        List<Player> players = friends.invitable(player);
        Menu menu = new Menu(
                ROWS,
                FriendWindows.title(
                        player.getServer(), FriendWindows.INVITE, Text.text("<dark_purple>Zaproś do znajomych")));
        for (int i = 0; i < Math.min(players.size(), PER_PAGE); i++) {
            Player target = players.get(i);
            menu.set(
                    FIRST + i,
                    head(friends, target.getUniqueId(), "<white>", List.of("<green>Kliknij, aby zaprosić")),
                    (clicker, click) -> {
                        clicker.closeInventory();
                        if (target.isOnline()) {
                            friends.invite(clicker, target);
                        }
                    });
        }
        if (players.isEmpty()) {
            menu.set(
                    22,
                    icon(
                            Material.PAPER,
                            "<gray>Nikogo nowego online",
                            List.of("Wpisz <white>/znajomi dodaj nick</white>, gdy ktoś wejdzie.")));
        }
        backButton(friends, menu, player);
        menu.open(player);
    }

    private static void confirmRemove(Friends friends, Player player, UUID friend) {
        Menu menu = new Menu(
                ROWS,
                FriendWindows.title(
                        player.getServer(),
                        FriendWindows.REMOVE,
                        Text.text(
                                "<dark_red>Usunąć <name>?",
                                Placeholder.unparsed("name", friends.book().nameOf(friend)))));
        menu.set(29, icon(Material.LIME_CONCRETE, "<green>Tak, usuń ze znajomych", List.of()), (clicker, click) -> {
            friends.remove(clicker, friend);
            main(friends, clicker, 0);
        });
        menu.set(31, head(friends, friend, "<white>", List.of()));
        menu.set(
                33,
                icon(Material.RED_CONCRETE, "<red>Nie, zostaw", List.of()),
                (clicker, click) -> main(friends, clicker, 0));
        menu.open(player);
    }

    private static void backButton(Friends friends, Menu menu, Player player) {
        menu.set(
                ADD,
                FriendWindows.door(player.getServer(), icon(Material.OAK_DOOR, "<white>Wróć do znajomych", List.of())),
                (clicker, click) -> main(friends, clicker, 0));
    }

    /** A friend's head: green nick when online, where they play and what a click does. */
    private static ItemStack friendHead(Friends friends, UUID friend) {
        boolean online = friends.online(friend).isPresent();
        List<String> lore = new ArrayList<>();
        Optional<Friends.Whereabouts> where = friends.whereabouts(friend);
        lore.add((online ? "<white>" : "<dark_gray>") + "<where>");
        if (where.isPresent() && where.get().activity().joinable()) {
            lore.add("");
            lore.add("<green>Lewy klik: dołącz");
        }
        lore.add("<red>Prawy klik: usuń");
        ItemStack head = head(friends, friend, online ? "<green>" : "<gray>", List.of());
        String place = friends.describe(friend);
        head.editMeta(meta -> meta.lore(lore.stream()
                .map(line -> Text.item(line, Placeholder.unparsed("where", place)))
                .toList()));
        return head;
    }

    private static ItemStack head(Friends friends, UUID playerId, String color, List<String> lore) {
        String name = friends.book().nameOf(playerId);
        ItemStack head = ItemStack.of(Material.PLAYER_HEAD);
        head.editMeta(SkullMeta.class, meta -> {
            meta.setPlayerProfile(Bukkit.createProfile(playerId, name));
            meta.customName(Text.item(color + "<name>", Placeholder.unparsed("name", name)));
            meta.lore(lore.stream().map(Text::item).toList());
        });
        return head;
    }

    private static ItemStack icon(Material material, String name, List<String> lore) {
        ItemStack stack = ItemStack.of(material);
        stack.editMeta(meta -> {
            meta.customName(Text.item(name));
            List<Component> lines = Text.lore(lore);
            meta.lore(lines);
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        });
        return stack;
    }
}
