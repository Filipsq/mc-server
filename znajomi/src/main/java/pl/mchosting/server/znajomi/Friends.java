package pl.mchosting.server.znajomi;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;
import pl.mchosting.server.api.ActivitySource;
import pl.mchosting.server.api.FollowResult;
import pl.mchosting.server.api.FriendService;
import pl.mchosting.server.api.LobbyService;
import pl.mchosting.server.api.PlayerActivity;

/**
 * Connects the friend rules ({@link FriendBook}) with players: messages, sounds, where friends are
 * (asked from every mode's {@link ActivitySource}) and following them. Main thread only.
 */
final class Friends implements FriendService {

    private static final Sound PING = Sound.sound(Key.key("entity.experience_orb.pickup"), Sound.Source.MASTER, 1f, 1f);

    /** A friend's activity and the mode that reported it. */
    record Whereabouts(ActivitySource source, PlayerActivity activity) {}

    private final Server server;
    private final FriendBook book;
    private final Clock clock;

    Friends(Server server, FriendBook book, Clock clock) {
        this.server = server;
        this.book = book;
        this.clock = clock;
    }

    FriendBook book() {
        return book;
    }

    Instant now() {
        return clock.instant();
    }

    // ---- FriendService ----

    @Override
    public Set<UUID> friends(UUID playerId) {
        return book.friendsOf(playerId);
    }

    @Override
    public boolean areFriends(UUID first, UUID second) {
        return book.areFriends(first, second);
    }

    @Override
    public String name(UUID playerId) {
        Player player = server.getPlayer(playerId);
        return player != null ? player.getName() : book.nameOf(playerId);
    }

    @Override
    public void request(UUID from, UUID to) {
        Player sender = server.getPlayer(from);
        Player target = server.getPlayer(to);
        if (sender != null && target != null) {
            invite(sender, target);
        }
    }

    @Override
    public void openMenu(UUID playerId) {
        Player player = server.getPlayer(playerId);
        if (player != null) {
            FriendMenu.main(this, player, 0);
        }
    }

    @Override
    public void openAddFriend(UUID playerId) {
        Player player = server.getPlayer(playerId);
        if (player != null) {
            FriendMenu.add(this, player);
        }
    }

    /** Online players the player could invite: not themselves and not friends yet, by nick. */
    List<Player> invitable(Player player) {
        return server.getOnlinePlayers().stream()
                .map(Player.class::cast)
                .filter(other -> !other.equals(player) && !book.areFriends(player.getUniqueId(), other.getUniqueId()))
                .sorted(Comparator.comparing((Player other) -> other.getName().toLowerCase(java.util.Locale.ROOT)))
                .toList();
    }

    // ---- where friends are ----

    Optional<Player> online(UUID playerId) {
        return Optional.ofNullable(server.getPlayer(playerId));
    }

    /** Where an online player is, asked from the modes in priority order. Empty if offline. */
    Optional<Whereabouts> whereabouts(UUID playerId) {
        if (server.getPlayer(playerId) == null) {
            return Optional.empty();
        }
        // Bukkit returns registrations from the highest priority down.
        for (RegisteredServiceProvider<ActivitySource> registration :
                server.getServicesManager().getRegistrations(ActivitySource.class)) {
            ActivitySource source = registration.getProvider();
            Optional<PlayerActivity> activity = source.activity(playerId);
            if (activity.isPresent()) {
                return Optional.of(new Whereabouts(source, activity.get()));
            }
        }
        return Optional.empty();
    }

    /** Friends sorted for the menu and the list: online first by nick, then by last time online. */
    List<UUID> sortedFriends(UUID playerId) {
        Comparator<UUID> online = Comparator.comparing(id -> server.getPlayer(id) == null);
        Comparator<UUID> lastSeen = Comparator.comparing((UUID id) ->
                        book.person(id).map(FriendBook.Person::lastSeen).orElse(Instant.MIN))
                .reversed();
        Comparator<UUID> byName = Comparator.comparing(id -> book.nameOf(id).toLowerCase(java.util.Locale.ROOT));
        return book.friendsOf(playerId).stream()
                .sorted(online.thenComparing((a, b) -> server.getPlayer(a) != null
                        ? byName.compare(a, b)
                        : lastSeen.thenComparing(byName).compare(a, b)))
                .toList();
    }

    @Override
    public String describe(UUID friendId) {
        if (server.getPlayer(friendId) != null) {
            return whereabouts(friendId).map(found -> found.activity().label()).orElse("Online");
        }
        return book.person(friendId)
                .map(person -> "Offline, był(a) " + Ago.format(Duration.between(person.lastSeen(), now())))
                .orElse("Offline");
    }

    // ---- actions (from commands and menus) ----

    void invite(Player sender, String targetName) {
        Player target = server.getPlayerExact(targetName);
        if (target == null) {
            sender.sendMessage(Text.text(
                    "<red>Gracza <white><name></white> nie ma teraz na serwerze. Zaproszenie można wysłać tylko"
                            + " graczowi online.",
                    Placeholder.unparsed("name", targetName)));
            return;
        }
        invite(sender, target);
    }

    void invite(Player sender, Player target) {
        switch (book.invite(sender.getUniqueId(), target.getUniqueId(), now())) {
            case SENT -> {
                sender.sendMessage(Text.text(
                        "<green>Wysłano zaproszenie do <white><name></white>. Ważne przez 5 minut.",
                        Placeholder.unparsed("name", target.getName())));
                target.sendMessage(Text.text(
                        "<light_purple><name> <gray>chce zostać Twoim znajomym. <accept> <decline>",
                        Placeholder.unparsed("name", sender.getName()),
                        Placeholder.component("accept", button("<green>[Akceptuj]", "akceptuj", sender.getName())),
                        Placeholder.component("decline", button("<red>[Odrzuć]", "odrzuc", sender.getName()))));
                target.playSound(PING);
            }
            case BECAME_FRIENDS -> becameFriends(sender.getUniqueId(), target.getUniqueId());
            case ALREADY_FRIENDS ->
                sender.sendMessage(Text.text(
                        "<yellow><name> już jest Twoim znajomym.", Placeholder.unparsed("name", target.getName())));
            case ALREADY_SENT ->
                sender.sendMessage(Text.text(
                        "<yellow>Zaproszenie do <name> już czeka na odpowiedź.",
                        Placeholder.unparsed("name", target.getName())));
            case SELF -> sender.sendMessage(Text.text("<yellow>Nie możesz zaprosić samego siebie."));
            case YOUR_LIST_FULL -> sender.sendMessage(fullList());
            case THEIR_LIST_FULL ->
                sender.sendMessage(Text.text(
                        "<red><name> ma już komplet znajomych.", Placeholder.unparsed("name", target.getName())));
        }
    }

    void accept(Player receiver, String senderName) {
        Optional<UUID> sender = idOf(senderName);
        if (sender.isEmpty()) {
            noRequest(receiver, senderName);
            return;
        }
        accept(receiver, sender.get());
    }

    void accept(Player receiver, UUID sender) {
        switch (book.accept(receiver.getUniqueId(), sender, now())) {
            case BECAME_FRIENDS -> becameFriends(receiver.getUniqueId(), sender);
            case NO_REQUEST, DECLINED -> noRequest(receiver, book.nameOf(sender));
            case YOUR_LIST_FULL -> receiver.sendMessage(fullList());
            case THEIR_LIST_FULL ->
                receiver.sendMessage(Text.text(
                        "<red><name> ma już komplet znajomych.", Placeholder.unparsed("name", book.nameOf(sender))));
        }
    }

    void decline(Player receiver, String senderName) {
        Optional<UUID> sender = idOf(senderName);
        if (sender.isEmpty()) {
            noRequest(receiver, senderName);
            return;
        }
        decline(receiver, sender.get());
    }

    void decline(Player receiver, UUID sender) {
        if (book.decline(receiver.getUniqueId(), sender, now()) == FriendBook.Answer.DECLINED) {
            receiver.sendMessage(Text.text(
                    "<gray>Odrzucono zaproszenie od <name>.", Placeholder.unparsed("name", book.nameOf(sender))));
        } else {
            noRequest(receiver, book.nameOf(sender));
        }
    }

    void remove(Player player, String friendName) {
        Optional<UUID> friend = idOf(friendName).filter(id -> book.areFriends(player.getUniqueId(), id));
        if (friend.isEmpty()) {
            player.sendMessage(
                    Text.text("<yellow><name> nie jest Twoim znajomym.", Placeholder.unparsed("name", friendName)));
            return;
        }
        remove(player, friend.get());
    }

    void remove(Player player, UUID friend) {
        if (book.remove(player.getUniqueId(), friend)) {
            player.sendMessage(Text.text(
                    "<gray>Usunięto <name> ze znajomych.", Placeholder.unparsed("name", book.nameOf(friend))));
        }
    }

    void follow(Player joiner, String friendName) {
        Optional<UUID> friend = idOf(friendName).filter(id -> book.areFriends(joiner.getUniqueId(), id));
        if (friend.isEmpty()) {
            joiner.sendMessage(Text.text(
                    "<yellow><name> nie jest Twoim znajomym. Zaproś: <white>/znajomi dodaj <name>",
                    Placeholder.unparsed("name", friendName)));
            return;
        }
        follow(joiner, friend.get());
    }

    void follow(Player joiner, UUID friendId) {
        String name = book.nameOf(friendId);
        if (!book.areFriends(joiner.getUniqueId(), friendId)) {
            return;
        }
        if (server.getPlayer(friendId) == null) {
            joiner.sendMessage(Text.text("<yellow><name> jest offline.", Placeholder.unparsed("name", name)));
            return;
        }
        Optional<Whereabouts> found = whereabouts(friendId);
        LobbyService lobby = server.getServicesManager().load(LobbyService.class);
        boolean reachable = found.isPresent() && found.get().source().reachable(joiner.getUniqueId(), friendId);
        if (lobby != null && !lobby.isInLobby(joiner.getUniqueId()) && !reachable) {
            joiner.sendMessage(Text.text("<yellow>Do znajomych dołączysz z lobby. Najpierw wyjdź z gry."));
            return;
        }
        if (found.isEmpty() || !found.get().activity().joinable()) {
            joiner.sendMessage(
                    Text.text("<yellow>Do <name> nie da się teraz dołączyć.", Placeholder.unparsed("name", name)));
            return;
        }
        joiner.closeInventory();
        FollowResult result = found.get().source().follow(joiner.getUniqueId(), friendId);
        String label = found.get().activity().label();
        switch (result) {
            case JOINED ->
                joiner.sendMessage(Text.text(
                        "<green>Dołączasz do <white><name></white> <gray>(<place>)",
                        Placeholder.unparsed("name", name),
                        Placeholder.unparsed("place", label)));
            case QUEUED ->
                joiner.sendMessage(Text.text(
                        "<green><name> jest w grze. Czekasz w tej samej kolejce, zagracie razem w następnym meczu.",
                        Placeholder.unparsed("name", name)));
            case ASKED ->
                joiner.sendMessage(Text.text(
                        "<yellow>Przy <white><name></white> nie ma miejsca. Pytamy, czy przeniesiecie się razem.",
                        Placeholder.unparsed("name", name)));
            case FULL ->
                joiner.sendMessage(Text.text(
                        "<yellow>Przy <name> nie ma teraz miejsca. Spróbuj za chwilę.",
                        Placeholder.unparsed("name", name)));
            case NOT_POSSIBLE -> {
                // The mode already told the player why.
            }
        }
    }

    void showList(Player player) {
        List<UUID> friends = sortedFriends(player.getUniqueId());
        if (friends.isEmpty()) {
            player.sendMessage(Text.text(
                    "<gray>Nie masz jeszcze znajomych. Zaproś kogoś: <white>/znajomi dodaj <nick>",
                    Placeholder.unparsed("nick", "<nick>")));
            return;
        }
        player.sendMessage(Text.text(
                "<light_purple>Znajomi <gray>(<count>/<max>)",
                Placeholder.unparsed("count", String.valueOf(friends.size())),
                Placeholder.unparsed("max", String.valueOf(FriendBook.MAX_FRIENDS))));
        for (UUID friend : friends) {
            boolean online = server.getPlayer(friend) != null;
            player.sendMessage(Text.text(
                    (online ? "<green>● " : "<dark_gray>● ") + "<white><name> <gray>– <where>",
                    Placeholder.unparsed("name", book.nameOf(friend)),
                    Placeholder.unparsed("where", describe(friend))));
        }
    }

    // ---- presence ----

    void joined(Player player) {
        UUID id = player.getUniqueId();
        book.seen(id, player.getName(), now());
        int online = 0;
        for (UUID friend : book.friendsOf(id)) {
            Player other = server.getPlayer(friend);
            if (other != null) {
                online++;
                other.sendMessage(Text.text(
                        "<light_purple>Znajomy <white><name></white> wszedł na serwer.",
                        Placeholder.unparsed("name", player.getName())));
            }
        }
        int requests = book.requestsFor(id, now()).size();
        if (online > 0 || requests > 0) {
            player.sendMessage(Text.text(
                    "<light_purple>Znajomi online: <white><online></white><gray>. Zaproszenia: <white><requests>"
                            + "</white>. Menu: <white>/znajomi",
                    Placeholder.unparsed("online", String.valueOf(online)),
                    Placeholder.unparsed("requests", String.valueOf(requests))));
        }
    }

    void left(Player player) {
        UUID id = player.getUniqueId();
        book.seen(id, player.getName(), now());
        for (UUID friend : book.friendsOf(id)) {
            Player other = server.getPlayer(friend);
            if (other != null) {
                other.sendMessage(Text.text(
                        "<gray>Znajomy <name> wyszedł z serwera.", Placeholder.unparsed("name", player.getName())));
            }
        }
    }

    // ---- helpers ----

    private void becameFriends(UUID first, UUID second) {
        for (UUID[] pair : new UUID[][] {{first, second}, {second, first}}) {
            Player player = server.getPlayer(pair[0]);
            if (player != null) {
                player.sendMessage(Text.text(
                        "<green>Ty i <white><name></white> jesteście teraz znajomymi! <gray>Zobacz, gdzie gra:"
                                + " <white>/znajomi",
                        Placeholder.unparsed("name", book.nameOf(pair[1]))));
                player.playSound(PING);
            }
        }
    }

    /** An online player by exact nick, else a player we have seen before. */
    private Optional<UUID> idOf(String name) {
        Player online = server.getPlayerExact(name);
        return online != null ? Optional.of(online.getUniqueId()) : book.idByName(name);
    }

    private static Component button(String label, String action, String name) {
        String command = "/znajomi " + action + " " + name;
        return Text.text(label)
                .clickEvent(ClickEvent.runCommand(command))
                .hoverEvent(HoverEvent.showText(Text.text("<gray>" + command.replace("<", "\\<"))));
    }

    private static void noRequest(Player player, String name) {
        player.sendMessage(Text.text(
                "<yellow>Nie masz zaproszenia od <name> (mogło wygasnąć po 5 minutach).",
                Placeholder.unparsed("name", name)));
    }

    private static Component fullList() {
        return Text.text("<red>Masz już " + FriendBook.MAX_FRIENDS + " znajomych. Usuń kogoś, żeby dodać nowego.");
    }
}
