package pl.mchosting.server.tab;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;
import pl.mchosting.server.api.ActivitySource;
import pl.mchosting.server.api.FriendService;
import pl.mchosting.server.api.PlayerActivity;
import pl.mchosting.server.api.PlayerRank;
import pl.mchosting.server.api.PrizeRace;
import pl.mchosting.server.api.RankService;

/**
 * Puts {@link TabText} on every player's Tab list. A few times a second only the moving parts
 * (logo, the race title) change; names, the race and friends are read once a second. The other
 * plugins are found through the services manager each time, so any of them may be missing.
 */
final class TabUpdater {

    /** Frames ({@link TabPlugin#FRAME_TICKS} apart) between two readings of names, race and friends. */
    static final int FRAMES_PER_REFRESH = 5;

    private static final MiniMessage MINI = MiniMessage.miniMessage();
    private static final ZoneId ZONE = ZoneId.of("Europe/Warsaw");
    private static final Component SEPARATOR = MINI.deserialize(TabText.SEPARATOR);

    private final Server server;
    private final Clock clock;
    private final Map<UUID, Component> bodies = new HashMap<>();
    private int frame;

    TabUpdater(Server server, Clock clock) {
        this.server = server;
        this.clock = clock;
    }

    /** One frame; runs every {@link TabPlugin#FRAME_TICKS} ticks on the main thread. */
    void frame() {
        if (frame % FRAMES_PER_REFRESH == 0) {
            refresh();
        }
        boolean pack = packActive();
        int online = server.getOnlinePlayers().size();
        Component logo = MINI.deserialize(TabText.header(frame, true, online));
        Component fallback = MINI.deserialize(TabText.header(frame, false, online));
        Optional<Component> title = race().map(race -> MINI.deserialize(TabText.raceTitle(frame, race.prize(), pack)));
        for (Player player : server.getOnlinePlayers()) {
            Component body = bodies.get(player.getUniqueId());
            if (body == null) {
                continue;
            }
            Component footer = title.map(shining -> Component.textOfChildren(
                            SEPARATOR, Component.newline(), shining, Component.newline(), body))
                    .orElseGet(() -> Component.textOfChildren(SEPARATOR, Component.newline(), body));
            player.sendPlayerListHeaderAndFooter(player.hasResourcePack() ? logo : fallback, footer);
        }
        frame++;
    }

    void forget(UUID playerId) {
        bodies.remove(playerId);
    }

    /** Reads names, the race and friends again. */
    private void refresh() {
        boolean pack = packActive();
        Optional<RankService> ranks = service(RankService.class);
        Optional<FriendService> friends = service(FriendService.class);
        Optional<PrizeRace> race = race();
        List<ActivitySource> sources = server.getServicesManager().getRegistrations(ActivitySource.class).stream()
                .map(RegisteredServiceProvider::getProvider)
                .toList();
        LocalDate today = LocalDate.now(clock.withZone(ZONE));
        bodies.keySet().removeIf(id -> server.getPlayer(id) == null);

        for (Player player : server.getOnlinePlayers()) {
            UUID id = player.getUniqueId();
            Optional<PlayerActivity> activity = activity(sources, id);
            Component name = listName(player, ranks.map(service -> service.rank(id)), activity, pack);
            // Compared with what is shown, as the ranks plugin also sets it when a rank changes.
            if (!name.equals(player.playerListName())) {
                player.playerListName(name);
            }

            TabText.Footer footer = new TabText.Footer(
                    race.map(prizeRace -> view(prizeRace, id)),
                    friends.map(service -> onlineFriends(service, id, sources)),
                    friends.map(service -> service.friends(id).size()).orElse(0),
                    player.getPing(),
                    today,
                    pack);
            TabText.Mini body = TabText.footerBody(footer);
            bodies.put(id, MINI.deserialize(body.text(), resolver(body.values())));
        }
    }

    /** The contest, unless there is a break and nobody has won before it. */
    private Optional<PrizeRace> race() {
        return service(PrizeRace.class)
                .filter(race -> race.lastDay().isPresent() || race.lastWinner().isPresent());
    }

    private static TabText.RaceView view(PrizeRace race, UUID playerId) {
        return new TabText.RaceView(
                race.game(),
                race.prize(),
                race.rule(),
                race.lastDay(),
                race.top(TabText.TOP_SHOWN),
                race.standing(playerId),
                race.lastWinner(),
                race::format);
    }

    private List<TabText.Friend> onlineFriends(FriendService service, UUID playerId, List<ActivitySource> sources) {
        List<TabText.Friend> online = new ArrayList<>();
        for (UUID friendId : service.friends(playerId)) {
            Player friend = server.getPlayer(friendId);
            if (friend != null) {
                String where =
                        activity(sources, friendId).map(PlayerActivity::label).orElse("Online");
                online.add(new TabText.Friend(friend.getName(), where));
            }
        }
        online.sort(Comparator.comparing(friend -> friend.name().toLowerCase(Locale.ROOT)));
        return online;
    }

    /** The rank badge, the nick in the rank's colour and the icon of the game the player is in. */
    private static Component listName(
            Player player, Optional<PlayerRank> rank, Optional<PlayerActivity> activity, boolean pack) {
        StringBuilder mini = new StringBuilder();
        String color = rank.map(PlayerRank::color).orElse("white");
        if (rank.isPresent() && rank.get().tagged()) {
            mini.append(pack ? rank.get().badge() : "<" + color + "><b><label></b></" + color + ">")
                    .append(' ');
        }
        mini.append('<').append(color).append("><nick></").append(color).append('>');
        if (pack) {
            activity.flatMap(found -> TabGlyphs.icon(found.modeId()))
                    .ifPresent(icon -> mini.append(' ').append(TabGlyphs.mini(icon)));
        }
        return MINI.deserialize(
                mini.toString(),
                Placeholder.unparsed("nick", player.getName()),
                Placeholder.unparsed(
                        "label",
                        rank.map(found -> found.label().toUpperCase(Locale.ROOT))
                                .orElse("")));
    }

    /** Where a player is, asked from the modes from the highest priority down (like the friends menu). */
    private static Optional<PlayerActivity> activity(List<ActivitySource> sources, UUID playerId) {
        for (ActivitySource source : sources) {
            Optional<PlayerActivity> found = source.activity(playerId);
            if (found.isPresent()) {
                return found;
            }
        }
        return Optional.empty();
    }

    private static TagResolver resolver(Map<String, String> values) {
        return TagResolver.resolver(values.entrySet().stream()
                .map(entry -> Placeholder.unparsed(entry.getKey(), entry.getValue()))
                .toList());
    }

    private <T> Optional<T> service(Class<T> type) {
        return Optional.ofNullable(server.getServicesManager().load(type));
    }

    /** Pictures only when every player must have the server's resource pack. */
    private boolean packActive() {
        String url = server.getResourcePack();
        return url != null && !url.isBlank() && server.isResourcePackRequired();
    }
}
