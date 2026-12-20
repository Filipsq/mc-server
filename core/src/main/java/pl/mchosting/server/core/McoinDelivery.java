package pl.mchosting.server.core;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;
import pl.mchosting.server.api.ProfileService;

/**
 * Gives players the mcoins they bought on mchosting.pl/mcoiny. When a player joins, and every
 * minute for everyone online, it asks the panel ({@code POST <panel>/api/mcoins/claim}, off the
 * main thread) and adds what comes back on the main thread. The panel gives each order out once.
 *
 * <p>Mcoins for a player who left before they were added wait for that nick to join again. They are
 * kept in {@code mcoiny-czekajace.txt} (written off the main thread), so a restart does not lose them.
 */
final class McoinDelivery implements Listener {

    static final long EVERY_TICKS = 20L * 60;

    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private static final Sound SOUND = Sound.sound(Key.key("entity.player.levelup"), Sound.Source.MASTER, 1f, 1.4f);

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(TIMEOUT)
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();
    private final JavaPlugin plugin;
    private final ProfileService profiles;
    private final URI claimUri;
    private final String key;
    private final Executor io;
    private final Path file;
    /** Mcoins taken from the panel for players who left meanwhile. Main thread. */
    private final PendingMcoins waiting = new PendingMcoins();
    /** False until the file was read, so an early save does not drop what it holds. Main thread. */
    private boolean loaded;

    /**
     * @param io one thread for the disk, so writes land in the order they were made
     */
    McoinDelivery(JavaPlugin plugin, ProfileService profiles, String panelUrl, String key, Executor io) {
        this.plugin = plugin;
        this.profiles = profiles;
        String base = panelUrl.endsWith("/") ? panelUrl.substring(0, panelUrl.length() - 1) : panelUrl;
        this.claimUri = URI.create(base + "/api/mcoins/claim");
        this.key = key;
        this.io = io;
        this.file = plugin.getDataPath().resolve("mcoiny-czekajace.txt");
    }

    /** Reads the mcoins kept from before the restart and gives them to whoever is already online. */
    void load() {
        io.execute(() -> {
            PendingMcoins read;
            try {
                read = Files.exists(file)
                        ? PendingMcoins.read(Files.readString(file, StandardCharsets.UTF_8))
                        : new PendingMcoins();
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not read " + file + "; mcoins waiting there are kept", e);
                return; // loaded stays false: nothing overwrites the file
            }
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                waiting.addAll(read);
                loaded = true;
                for (Player player : plugin.getServer().getOnlinePlayers()) {
                    giveWaiting(player);
                }
                save();
            });
        });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (profiles.profile(player.getUniqueId()).isEmpty()) {
            // The account did not load and the player is being kicked: kept mcoins stay for the
            // next join instead of failing to be added and getting lost.
            return;
        }
        if (giveWaiting(player)) {
            save();
        }
        claim(List.of(player.getName()));
    }

    /** Asks for everyone online, for mcoins bought while playing. Main thread. */
    void claimOnline() {
        List<String> nicks = new ArrayList<>();
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            nicks.add(player.getName());
        }
        // The panel reads at most 200 nicks at a time.
        for (int from = 0; from < nicks.size(); from += 200) {
            claim(List.copyOf(nicks.subList(from, Math.min(nicks.size(), from + 200))));
        }
    }

    private void claim(List<String> nicks) {
        if (nicks.isEmpty()) {
            return;
        }
        HttpRequest request = HttpRequest.newBuilder(claimUri)
                .timeout(TIMEOUT)
                .header("Authorization", "Bearer " + key)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(McoinOrder.request(nicks)))
                .build();
        http.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    if (response.statusCode() != 200) {
                        plugin.getLogger().warning("Panel did not give mcoins: HTTP " + response.statusCode());
                        return List.<McoinOrder>of();
                    }
                    return McoinOrder.parse(response.body());
                })
                .exceptionally(e -> {
                    // Visible in the console: otherwise nobody notices that bought mcoins stopped arriving.
                    plugin.getLogger().log(Level.WARNING, "Could not ask the panel for mcoins: " + e);
                    return List.of();
                })
                .thenAccept(orders -> {
                    if (!orders.isEmpty()) {
                        plugin.getServer().getScheduler().runTask(plugin, () -> deliver(orders));
                    }
                });
    }

    private void deliver(List<McoinOrder> orders) {
        boolean kept = false;
        for (McoinOrder order : orders) {
            plugin.getLogger()
                    .info("Mcoiny z zamówienia " + order.id() + ": " + order.mcoins() + " dla " + order.nick());
            // getPlayerExact ignores letter case, as the panel does.
            Player player = plugin.getServer().getPlayerExact(order.nick());
            if (player == null || profiles.profile(player.getUniqueId()).isEmpty()) {
                waiting.add(order.nick(), order.mcoins());
                kept = true;
                plugin.getLogger()
                        .warning("Gracz " + order.nick() + " wyszedł, " + order.mcoins()
                                + " mcoin czeka na jego powrót (zapisane w " + file.getFileName() + ")");
                continue;
            }
            give(player, order.mcoins());
        }
        if (kept) {
            save();
        }
    }

    /** Gives the player what waits for their nick; true if there was something. Main thread. */
    private boolean giveWaiting(Player player) {
        if (!loaded || profiles.profile(player.getUniqueId()).isEmpty()) {
            return false;
        }
        long kept = waiting.take(player.getName());
        if (kept > 0) {
            give(player, kept);
        }
        return kept > 0;
    }

    /** Writes the waiting mcoins off the main thread; a temporary file first, so a crash leaves the old one. */
    private void save() {
        if (!loaded) {
            return;
        }
        String text = waiting.write();
        io.execute(() -> {
            try {
                Files.createDirectories(file.getParent());
                Path temp = file.resolveSibling(file.getFileName() + ".tmp");
                Files.writeString(temp, text, StandardCharsets.UTF_8);
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not save waiting mcoins: " + text.strip(), e);
            }
        });
    }

    private void give(Player player, long mcoins) {
        profiles.changeMcoins(player.getUniqueId(), mcoins);
        player.sendMessage(MiniMessage.miniMessage()
                .deserialize(
                        "<gold>+<amount> mcoin <gray>z zakupu na mchosting.pl. Dziękujemy!",
                        Placeholder.unparsed("amount", String.valueOf(mcoins))));
        player.playSound(SOUND);
    }
}
