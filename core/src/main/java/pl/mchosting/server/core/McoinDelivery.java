package pl.mchosting.server.core;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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
 * <p>Mcoins for a player who left before they were added wait in memory until that nick joins
 * again; the log keeps them too, so staff can add them by hand after a restart.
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
    /** Mcoins taken from the panel for players who left meanwhile, by lower-case nick. Main thread. */
    private final Map<String, Long> waiting = new HashMap<>();

    McoinDelivery(JavaPlugin plugin, ProfileService profiles, String panelUrl, String key) {
        this.plugin = plugin;
        this.profiles = profiles;
        String base = panelUrl.endsWith("/") ? panelUrl.substring(0, panelUrl.length() - 1) : panelUrl;
        this.claimUri = URI.create(base + "/api/mcoins/claim");
        this.key = key;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (profiles.profile(player.getUniqueId()).isEmpty()) {
            // The account did not load and the player is being kicked: kept mcoins stay for the
            // next join instead of failing to be added and getting lost.
            return;
        }
        Long kept = waiting.remove(player.getName().toLowerCase(Locale.ROOT));
        if (kept != null) {
            give(player, kept);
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
        for (McoinOrder order : orders) {
            plugin.getLogger()
                    .info("Mcoiny z zamówienia " + order.id() + ": " + order.mcoins() + " dla " + order.nick());
            // getPlayerExact ignores letter case, as the panel does.
            Player player = plugin.getServer().getPlayerExact(order.nick());
            if (player == null || profiles.profile(player.getUniqueId()).isEmpty()) {
                waiting.merge(order.nick().toLowerCase(Locale.ROOT), order.mcoins(), Long::sum);
                plugin.getLogger()
                        .warning("Gracz " + order.nick() + " wyszedł, " + order.mcoins()
                                + " mcoin czeka na jego powrót (po restarcie dodaj ręcznie: /konto)");
                continue;
            }
            give(player, order.mcoins());
        }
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
