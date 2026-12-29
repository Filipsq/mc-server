package pl.mchosting.server.hub;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;
import pl.mchosting.server.api.PlayableGame;

/**
 * Takes players from the hub into a game behind a loading screen in the colour of its portal. The screen comes up at
 * once and goes away when the player's game has the blocks around the place where they arrive.
 */
final class Departures implements Listener {

    /** Ticks between the screen and the way into the game, so that the player's game can draw the screen first. */
    static final int HEAD_START = 2;
    /** Ticks a game has to take the player away. After that it has said no, and the player sees the hub again. */
    static final int REFUSED = 40;
    /** Ticks after which the screen goes away even if a slow connection has not caught up. */
    static final int PATIENCE = 120;

    private static final int REDRAW = 5;
    /** Ticks the player's game gets to draw the last blocks behind the screen. */
    private static final int SETTLE = 8;
    /** Chunks around the player that have to be there. */
    static final int REACH = 4;

    /** One glyph of {@code resourcepack/legendy_loading.py}: a sheet larger than any screen. */
    static final String SHEET = "\uE000";

    private static final Key FONT = Key.key(HubPack.NAMESPACE, "legendy_loading");

    private static final Sound STEP_IN =
            Sound.sound(Key.key("entity.illusioner.mirror_move"), Sound.Source.MASTER, .7f, .8f);

    private static final class Trip {
        private final Player player;
        private final PlayableGame game;
        private final PortalLook look;
        private final World hub;
        private int age;
        /** Ticks since the player is in the world of the game. */
        private int there;

        private int whole;

        private Trip(Player player, PlayableGame game, PortalLook look) {
            this.player = player;
            this.game = game;
            this.look = look;
            hub = player.getWorld();
        }

        private boolean left() {
            return !player.getWorld().equals(hub);
        }
    }

    private final Plugin plugin;
    private final HubGames games;
    private final Map<UUID, Trip> trips = new HashMap<>();

    Departures(Plugin plugin, HubGames games) {
        this.plugin = plugin;
        this.games = games;
    }

    /** Takes the player into the game (or its queue). Call only if it is open for them. Main thread only. */
    void go(Player player, String gameId) {
        if (trips.containsKey(player.getUniqueId())) {
            return;
        }
        Optional<PlayableGame> game = games.game(gameId);
        Optional<PortalLook> look = PortalLook.of(gameId);
        if (game.isEmpty() || look.isEmpty()) {
            player.sendActionBar(HubText.text("<green>Wchodzisz do gry..."));
            games.join(player.getUniqueId(), gameId);
            return;
        }
        player.playSound(STEP_IN);
        if (game.get().showsLoadingScreen()) {
            game.get().join(player.getUniqueId());
            return;
        }
        Trip trip = new Trip(player, game.get(), look.get());
        trips.put(player.getUniqueId(), trip);
        draw(trip, 0);
    }

    /** Call every tick. */
    void tick() {
        for (Trip trip : List.copyOf(trips.values())) {
            if (step(trip)) {
                trips.remove(trip.player.getUniqueId(), trip);
            }
        }
    }

    @EventHandler
    void onQuit(PlayerQuitEvent event) {
        trips.remove(event.getPlayer().getUniqueId());
    }

    /** One tick; true once the trip is over. */
    private boolean step(Trip trip) {
        trip.age++;
        if (trip.age == HEAD_START) {
            join(trip);
        }
        if (!trip.left()) {
            if (trip.age >= HEAD_START + REFUSED) {
                trip.player.clearTitle();
                return true;
            }
            if (trip.age % REDRAW == 0) {
                draw(trip, 0);
            }
            return false;
        }
        if (trip.whole > 0) {
            if (++trip.whole <= SETTLE) {
                return false;
            }
            show(trip, 1, 0, 450);
            trip.game.arrived(trip.player.getUniqueId());
            return true;
        }
        trip.there++;
        double share = share(trip.player);
        if (share >= 1 || trip.there >= PATIENCE) {
            trip.whole = 1;
            draw(trip, 1);
        } else if (trip.there == 1 || trip.there % REDRAW == 0) {
            // At once after the arrival: the game may have put words of its own over the screen.
            draw(trip, share);
        }
        return false;
    }

    private void join(Trip trip) {
        UUID id = trip.player.getUniqueId();
        try {
            trip.game.join(id);
        } catch (RuntimeException error) {
            // The others who are on their way must not wait behind the screen because of one broken game.
            plugin.getLogger().log(Level.SEVERE, "Nie udało się wejść do gry " + trip.game.id(), error);
        }
    }

    /** The share of the blocks around the player that their game has got. */
    private static double share(Player player) {
        // The outermost chunks a player is to get are never all sent.
        int sees = Math.max(2, Math.min(player.getClientViewDistance(), player.getSendViewDistance()) - 1);
        Location at = player.getLocation();
        return share(chunks(at.getBlockX() >> 4, at.getBlockZ() >> 4, sees), player.getSentChunkKeys());
    }

    static double share(List<Long> wanted, Set<Long> sent) {
        return (double) wanted.stream().filter(sent::contains).count() / wanted.size();
    }

    /** Keys of the chunks around a chunk, no further than {@code sees} chunks away. */
    static List<Long> chunks(int midX, int midZ, int sees) {
        int reach = Math.min(REACH, sees);
        List<Long> keys = new ArrayList<>();
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                keys.add(Chunk.getChunkKey(midX + x, midZ + z));
            }
        }
        return keys;
    }

    private static void draw(Trip trip, double share) {
        show(trip, share, 1500, 300);
    }

    private static void show(Trip trip, double share, int stay, int fade) {
        Component sheet = trip.player.hasResourcePack()
                ? Component.text(SHEET, TextColor.color(trip.look.screen()))
                        .font(FONT)
                        .shadowColor(ShadowColor.none())
                : Component.empty();
        trip.player.showTitle(Title.title(
                sheet,
                HubText.text(trip.look.title() + "  " + bar(share)),
                Title.Times.times(Duration.ZERO, Duration.ofMillis(stay), Duration.ofMillis(fade))));
    }

    /** Ten marks that fill up as the map arrives. */
    static String bar(double share) {
        int full = (int) Math.clamp(Math.floor(share * 10), 0, 10);
        return "<white>" + "▰".repeat(full) + "<dark_gray>" + "▰".repeat(10 - full);
    }
}
