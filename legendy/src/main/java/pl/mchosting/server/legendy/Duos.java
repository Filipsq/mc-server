package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import pl.mchosting.server.api.FriendService;
import pl.mchosting.server.api.LobbyService;
import pl.mchosting.server.legendy.DuoInvites.Invite;
import pl.mchosting.server.legendy.Expedition.Member;

/**
 * Playing in two: who can be asked, the invitations ({@link DuoInvites}) with their messages, what every player lets
 * others do ({@link DuoPrivacy}) and the way into the other player's Colosseum. The window is {@link DuoScreen}. Main
 * thread only.
 */
final class Duos {
    /** The rooms of the plugin and the ways into them. */
    interface Rooms {
        /** The room of a player, or null when they are not in Legends. */
        Expedition of(UUID id);

        /** Takes a player who is in the hub into {@code room}. */
        boolean enter(UUID id, Expedition room);

        /** Takes a player who is in the Colosseum to {@code room}, or (null) to a new one of their own. */
        boolean move(UUID id, Expedition room);
    }

    /** Somebody on a list of the window: how to call them, where they are and what the player can do about them. */
    record Person(UUID id, String name, boolean friend, DuoState state, String place) {}

    /** Ticks a game gets to tidy up after a player who leaves it for a duo. */
    private static final int LEAVING = 10;

    private final Plugin plugin;
    private final LobbyService lobby;
    private final Rooms rooms;
    private final NamespacedKey key;
    private final DuoInvites invites = new DuoInvites();

    Duos(Plugin plugin, LobbyService lobby, Rooms rooms) {
        this.plugin = plugin;
        this.lobby = lobby;
        this.rooms = rooms;
        this.key = new NamespacedKey(plugin, "duet");
    }

    private static long now() {
        return System.currentTimeMillis();
    }

    // ------------------------------------------------------------------------------------- settings

    DuoPrivacy privacy(Player player) {
        return DuoPrivacy.of(player.getPersistentDataContainer().getOrDefault(key, PersistentDataType.INTEGER, 0));
    }

    void privacy(Player player, DuoPrivacy privacy) {
        player.getPersistentDataContainer().set(key, PersistentDataType.INTEGER, privacy.off());
    }

    /** The command: who may send the player invitations from now on. */
    void allow(Player player, boolean friends, boolean others) {
        privacy(player, new DuoPrivacy(friends, others, privacy(player).walkIn()));
        tell(
                player,
                SUCCESS + "Do duetu "
                        + (others
                                ? "może Cię teraz zaprosić każdy."
                                : friends ? "mogą Cię teraz zapraszać tylko znajomi." : "nikt Cię teraz nie zaprosi.")
                        + MUTED + " Zmienisz to w Legendach: menu → Duet → Ustawienia.",
                "");
    }

    /** Whether a friend may come to the player's Colosseum without an invitation. */
    boolean walkIn(UUID id) {
        Player player = plugin.getServer().getPlayer(id);
        return player != null && hasPlace(id) && privacy(player).walkIn();
    }

    // ---------------------------------------------------------------------------------------- lists

    Optional<FriendService> friends() {
        return Optional.ofNullable(plugin.getServer().getServicesManager().load(FriendService.class));
    }

    boolean areFriends(Player first, Player second) {
        return areFriends(first.getUniqueId(), second.getUniqueId());
    }

    private boolean areFriends(UUID first, UUID second) {
        return friends().map(friends -> friends.areFriends(first, second)).orElse(false);
    }

    /** The friends of a player: those who can come soonest first, then the rest, the offline ones last. */
    List<Person> friendsOf(Player viewer) {
        List<Person> people = new ArrayList<>();
        friends()
                .ifPresent(friends ->
                        friends.friends(viewer.getUniqueId()).forEach(id -> people.add(person(viewer, id, true))));
        people.sort(order());
        return people;
    }

    /** Everybody else on the server, in the same order. */
    List<Person> playersFor(Player viewer) {
        List<Person> people = new ArrayList<>();
        for (Player other : plugin.getServer().getOnlinePlayers())
            if (!other.equals(viewer))
                people.add(person(viewer, other.getUniqueId(), areFriends(viewer.getUniqueId(), other.getUniqueId())));
        people.sort(order());
        return people;
    }

    /** Who waits for the player's answer, then whom the player waits for; the newest first. */
    List<Person> waitingFor(Player viewer) {
        UUID me = viewer.getUniqueId();
        List<Person> people = new ArrayList<>();
        for (Invite invite : invites.received(me, now()))
            people.add(person(viewer, invite.from(), areFriends(me, invite.from())));
        for (Invite invite : invites.sent(me, now()))
            people.add(person(viewer, invite.to(), areFriends(me, invite.to())));
        return people;
    }

    /** How many invitations wait for the player's answer. */
    int waiting(Player viewer) {
        return invites.received(viewer.getUniqueId(), now()).size();
    }

    /** Seconds left of the invitation between the two, whoever sent it; 0 when there is none. */
    int seconds(UUID first, UUID second) {
        long now = now();
        return invites.find(first, second, now)
                .or(() -> invites.find(second, first, now))
                .map(invite -> invite.seconds(now))
                .orElse(0);
    }

    private Person person(Player viewer, UUID id, boolean friend) {
        UUID me = viewer.getUniqueId();
        Player online = plugin.getServer().getPlayer(id);
        Expedition room = rooms.of(id);
        DuoState state = DuoState.of(
                online != null,
                room != null && room.battle != null,
                room != null && room.party.size() > 1,
                online != null && privacy(online).allows(friend),
                invites.find(id, me, now()).isPresent(),
                invites.find(me, id, now()).isPresent());
        String name = online != null
                ? online.getName()
                : friends().map(friends -> friends.name(id)).orElse("?");
        return new Person(id, name, friend, state, place(id, room));
    }

    /** Where somebody is, short enough for a row of the window. */
    private String place(UUID id, Expedition room) {
        // The button of the row already says "Offline".
        if (room == null)
            return friends()
                    .map(friends -> friends.describe(id).replaceFirst("^Offline, ", ""))
                    .orElse("Online");
        if (room.battle != null) return "Legendy: wyprawa";
        return room.party.size() > 1 ? "Legendy: duet" : "Legendy: Koloseum";
    }

    /** Never depends on the player's own invitations: a click must not move the row under the mouse. */
    private Comparator<Person> order() {
        return Comparator.comparingInt((Person person) -> {
                    if (plugin.getServer().getPlayer(person.id()) == null) return 4;
                    Expedition room = rooms.of(person.id());
                    if (room != null) return hasPlace(person.id()) ? 0 : 3;
                    return lobby.isInLobby(person.id()) ? 1 : 2;
                })
                .thenComparing(person -> person.name().toLowerCase(Locale.ROOT));
    }

    // ----------------------------------------------------------------------------------- invitations

    /** Whether the player stands alone in the Colosseum, so that somebody can join them. */
    boolean hasPlace(UUID id) {
        Expedition room = rooms.of(id);
        return room != null && room.battle == null && room.party.size() == 1 && !learning(room);
    }

    /** Whether the player of this room is still in the tutorial, which everybody plays alone. */
    private static boolean learning(Expedition room) {
        return room.party.stream().anyMatch(Tutorial::active);
    }

    /** The command: asks a player by nick. */
    boolean invite(Player host, String name) {
        Player friend = plugin.getServer().getPlayerExact(name);
        if (friend != null) return invite(host, friend.getUniqueId());
        tell(host, WARNING + "Gracza <nick> nie ma teraz na serwerze.", name);
        return false;
    }

    /** Asks a player to play in two, or joins them when they have asked first. True when something came of it. */
    boolean invite(Player host, UUID guest) {
        UUID me = host.getUniqueId();
        Player friend = plugin.getServer().getPlayer(guest);
        if (friend == null) {
            tell(host, WARNING + "Tego gracza nie ma już na serwerze.", "");
            return false;
        }
        String name = friend.getName();
        Expedition mine = rooms.of(me);
        if (!hasPlace(me)) {
            tell(
                    host,
                    WARNING
                            + (mine == null
                                    ? "Do duetu zaprosisz z Koloseum. Wejdź do Legend: /legendy"
                                    : learning(mine)
                                            ? "Najpierw dokończ samouczek. Potem zagracie razem."
                                            : mine.battle != null
                                                    ? "Zaprosisz kogoś po powrocie z wyprawy."
                                                    : "Grasz już w duecie."),
                    name);
            return false;
        }
        boolean friends = areFriends(me, guest);
        switch (person(host, guest, friends).state()) {
            case FIGHTING -> {
                tell(host, WARNING + "<nick> jest na wyprawie. Spróbuj za chwilę.", name);
                return false;
            }
            case TAKEN -> {
                tell(host, WARNING + "<nick> gra już w duecie z kimś innym.", name);
                return false;
            }
            case CLOSED -> {
                tell(host, WARNING + "<nick> nie przyjmuje teraz takich zaproszeń.", name);
                return false;
            }
            default -> {
                // The rest is up to the invitations themselves.
            }
        }
        switch (invites.send(me, guest, now())) {
            case SENT -> {
                tell(host, SUCCESS + "Zaproszenie do duetu wysłane: <nick>. " + MUTED + "Czeka 2 minuty.", name);
                ask(host, friend, friends);
                return true;
            }
            case INVITED_YOU -> {
                accept(host, friend, false);
                return true;
            }
            case WAITING -> tell(host, WARNING + "<nick> ma już Twoje zaproszenie. Poczekaj na odpowiedź.", name);
            case TOO_SOON ->
                tell(
                        host,
                        WARNING + "<nick> dostanie nowe zaproszenie dopiero za " + invites.pause(me, guest, now())
                                + " s.",
                        name);
            case TOO_MANY ->
                tell(
                        host,
                        WARNING + "Czeka już " + DuoInvites.MAX_SENT + " Twoich zaproszeń. Cofnij jedno albo poczekaj.",
                        name);
            case SELF -> tell(host, WARNING + "Nie możesz zaprosić siebie.", name);
        }
        return false;
    }

    private void ask(Player host, Player guest, boolean friends) {
        String name = host.getName();
        tell(guest, GOLD + "✦ Duet w Legendach • " + TEXT + "<nick>" + MUTED + " zaprasza Cię do wspólnej gry.", name);
        Component answer = button(SUCCESS + "<b>[Dołącz]</b>", "/legendy dolacz " + name)
                .appendSpace()
                .append(button(ERROR + "[Odrzuć]", "/legendy odrzuc " + name))
                .append(text(MUTED + "  Czeka 2 minuty."));
        guest.sendMessage(answer);
        if (!friends)
            guest.sendMessage(button(LOCKED + "[Nie chcę zaproszeń od obcych graczy]", "/legendy zaproszenia znajomi"));
        guest.playSound(guest, Sound.BLOCK_NOTE_BLOCK_BELL, .8f, 1.3f);
    }

    /** Takes back an invitation the player sent. */
    void cancel(Player host, UUID guest) {
        if (!invites.cancel(host.getUniqueId(), guest, now())) return;
        Player friend = plugin.getServer().getPlayer(guest);
        if (friend != null) tell(friend, MUTED + "<nick> cofa zaproszenie do duetu.", host.getName());
    }

    /** The player called {@code name}, or (null) whoever asked {@code player} last; null when there is nobody. */
    private Player asker(Player player, String name) {
        if (name != null) return plugin.getServer().getPlayerExact(name);
        var received = invites.received(player.getUniqueId(), now());
        return received.isEmpty()
                ? null
                : plugin.getServer().getPlayer(received.getFirst().from());
    }

    /**
     * The command: joins the player who invited {@code player}.
     *
     * @param name who, or null for whoever asked last
     * @param sure the player agreed to leave the game they are in
     */
    void accept(Player player, String name, boolean sure) {
        Player host = asker(player, name);
        accept(player, host, sure);
    }

    void accept(Player player, UUID host) {
        accept(player, plugin.getServer().getPlayer(host), false);
    }

    private void accept(Player player, Player host, boolean sure) {
        UUID id = player.getUniqueId();
        long now = now();
        Invite invite =
                host == null ? null : invites.find(host.getUniqueId(), id, now).orElse(null);
        if (invite == null || !hasPlace(invite.from())) {
            if (invite != null) invites.cancel(invite.from(), id, now);
            tell(player, WARNING + "To zaproszenie już nie działa. Poproś o nowe.", "");
            return;
        }
        Expedition mine = rooms.of(id);
        String left = MUTED + " Zaproszenie czeka jeszcze " + invite.seconds(now) + " s.";
        if (mine == null) {
            if (lobby.isInLobby(id)) rooms.enter(id, rooms.of(invite.from()));
            else if (sure) {
                // The game the player is in sees them leave and tidies up on its own; only then they may come here.
                lobby.sendToLobby(id);
                plugin.getServer()
                        .getScheduler()
                        .runTaskLater(
                                plugin,
                                () -> {
                                    if (player.isOnline()) accept(player, host, false);
                                },
                                LEAVING);
            } else {
                tell(player, WARNING + "Jesteś teraz w innej grze i dołączenie ją przerwie." + left, "");
                player.sendMessage(button(
                        SUCCESS + "<b>[Wyjdź z gry i dołącz]</b>", "/legendy dolacz " + host.getName() + " teraz"));
            }
        } else if (learning(mine)) tell(player, WARNING + "Najpierw dokończ samouczek." + left, "");
        else if (mine.battle != null) tell(player, WARNING + "Najpierw skończ wyprawę." + left, "");
        else if (mine.party.size() > 1) tell(player, WARNING + "Najpierw zakończ swój duet (menu Legend → Duet).", "");
        else if (!busy(player, mine)) rooms.move(id, rooms.of(invite.from()));
    }

    /** The command: says no to {@code name}, or (null) to whoever asked last. */
    void refuse(Player player, String name) {
        refuse(player, asker(player, name));
    }

    void refuse(Player player, UUID host) {
        refuse(player, plugin.getServer().getPlayer(host));
    }

    private void refuse(Player player, Player host) {
        if (host == null || !invites.refuse(host.getUniqueId(), player.getUniqueId(), now())) {
            tell(player, WARNING + "To zaproszenie już nie działa.", "");
            return;
        }
        tell(player, MUTED + "Odrzucono zaproszenie: <nick>.", host.getName());
        tell(host, WARNING + "<nick> nie dołączy teraz do duetu.", player.getName());
    }

    /** Ends the duo: the player goes to a Colosseum of their own, the partner stays where they are. */
    void split(Player player) {
        Expedition room = rooms.of(player.getUniqueId());
        if (room == null || room.battle != null || room.party.size() < 2 || busy(player, room)) return;
        List<Member> others = room.party.stream()
                .filter(member -> !member.player.equals(player))
                .toList();
        if (!rooms.move(player.getUniqueId(), null)) return;
        tell(player, SUCCESS + "Duet zakończony. Grasz teraz w swoim Koloseum.", "");
        for (Member other : others)
            tell(
                    other.player,
                    WARNING + "<nick> kończy duet. " + MUTED + "Zostajesz w swoim Koloseum.",
                    player.getName());
    }

    /** True (and the player is told) while an egg opens or a tale is told for them: the show would be left behind. */
    private boolean busy(Player player, Expedition room) {
        for (Member member : room.party) {
            if (!member.player.equals(player)) continue;
            boolean tale = room.theatre.staged(member);
            if (!tale && !room.plaza.hatchery.busy(member)) continue;
            tell(player, WARNING + "Poczekaj na koniec " + (tale ? "opowieści." : "wykluwania."), "");
            return true;
        }
        return false;
    }

    /** Nobody can join the players of {@code room} any more: they went into a dungeon or are two by now. */
    void closed(Expedition room) {
        for (Member member : room.party) invites.withdraw(member.player.getUniqueId());
    }

    /** The player left Legends: nobody can join them there. */
    void left(UUID id) {
        invites.withdraw(id);
    }

    /** The player left the server. */
    void quit(UUID id) {
        invites.forget(id);
    }

    // -------------------------------------------------------------------------------------- messages

    /** The invitation to the window itself, for the chat of somebody who has just come alone. */
    static Component hint() {
        return button(TURQUOISE + "Graj we dwoje • " + SUCCESS + "[Zaproś do duetu]", "/legendy duet");
    }

    private static void tell(Player player, String message, String nick) {
        player.sendMessage(text(message, Placeholder.unparsed("nick", nick)));
    }

    /** Text that runs {@code command} when clicked. */
    private static Component button(String label, String command) {
        return text(label)
                .clickEvent(ClickEvent.runCommand(command))
                .hoverEvent(HoverEvent.showText(Component.text(command)));
    }
}
