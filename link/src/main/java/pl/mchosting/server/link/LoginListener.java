package pl.mchosting.server.link;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;
import pl.mchosting.server.link.ticket.LoginTicket;

/**
 * The landing side of {@link ServerCommand}: reads the login ticket a transferred player brought,
 * checks it and logs them in to AuthMe by {@link LoginRules}. Players who must type this server's
 * password once are watched until they do, and then their accounts are linked.
 */
final class LoginListener implements Listener {

    private static final MiniMessage MINI = MiniMessage.miniMessage();

    private final Plugin plugin;
    private final NetworkConfig network;
    private final String me;
    private final AuthMe authMe;
    private final LinkedAccounts linked = new LinkedAccounts();
    private final Path file;
    private final Clock clock;
    /** Players asked for this server's password once, with the server they came from. */
    private final Map<UUID, NetworkConfig.Sibling> waiting = new ConcurrentHashMap<>();

    LoginListener(Plugin plugin, NetworkConfig network, String me, AuthMe authMe, Clock clock) {
        this.plugin = plugin;
        this.network = network;
        this.me = me;
        this.authMe = authMe;
        this.file = plugin.getDataFolder().toPath().resolve("polaczone-konta.txt");
        this.clock = clock;
    }

    void start() {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                if (Files.exists(file)) {
                    linked.load(Files.readAllLines(file, StandardCharsets.UTF_8));
                }
            } catch (IOException e) {
                plugin.getLogger().warning("Can't read " + file + ": " + e);
            }
        });
        plugin.getServer().getScheduler().runTaskTimer(plugin, this::checkWaiting, 20, 20);
    }

    @EventHandler
    void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (!player.isTransferred()) {
            return;
        }
        player.retrieveCookie(ServerCommand.COOKIE)
                .thenAccept(cookie -> plugin.getServer().getScheduler().runTask(plugin, () -> arrived(player, cookie)))
                .exceptionally(e -> null); // no cookie, or the player left: they log in as usual
    }

    @EventHandler
    void onQuit(PlayerQuitEvent event) {
        waiting.remove(event.getPlayer().getUniqueId());
    }

    private void arrived(Player player, byte[] cookie) {
        if (!player.isOnline()) {
            return;
        }
        player.storeCookie(ServerCommand.COOKIE, new byte[0]); // one hop only
        var signed = LoginTicket.parse(cookie);
        if (signed.isEmpty()) {
            return;
        }
        var from = network.byId(signed.get().unverified().from());
        if (from.isEmpty()) {
            return;
        }
        var verdict = signed.get().check(from.get().key(), me, player.getName(), clock.instant());
        if (verdict != LoginTicket.Verdict.VALID) {
            plugin.getLogger().info("Login ticket of " + player.getName() + " not accepted: " + verdict);
            return;
        }
        if (authMe.isAuthenticated(player)) {
            return;
        }
        String name = player.getName();
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            boolean registered = authMe.isRegistered(name);
            plugin.getServer().getScheduler().runTask(plugin, () -> act(player, from.get(), registered));
        });
    }

    private void act(Player player, NetworkConfig.Sibling from, boolean registered) {
        if (!player.isOnline()) {
            return;
        }
        var fromName = Placeholder.unparsed("from", from.name());
        switch (LoginRules.decide(
                true, authMe.isAuthenticated(player), registered, linked.contains(from.id(), player.getName()))) {
            case NOTHING -> {}
            case LOG_IN -> {
                authMe.forceLogin(player);
                player.sendMessage(MINI.deserialize(
                        "<green>Zalogowano Cię automatycznie, bo przyszedłeś z serwera <white><from></white>.",
                        fromName));
            }
            case REGISTER -> {
                String password = Passwords.make();
                authMe.forceRegister(player, password);
                link(from, player.getName());
                player.sendMessage(MINI.deserialize(
                        "<green>Zalogowano Cię automatycznie, bo przyszedłeś z serwera <white><from></white>.\n"
                                + "<gray>Założyliśmy Ci tu konto. Gdy wejdziesz tu prosto, nie przez /serwer, hasło to "
                                + "<white><password></white>. Zmienisz je: <white>/changepassword <password> nowe</white>",
                        fromName,
                        Placeholder.unparsed("password", password)));
            }
            case ASK_ONCE -> {
                waiting.put(player.getUniqueId(), from);
                player.sendMessage(MINI.deserialize(
                        "<yellow>Masz już konto na tym serwerze. Zaloguj się tu raz swoim hasłem: <white>/login hasło</white>.\n"
                                + "<gray>Potem z serwera <white><from></white> wejdziesz tu już bez hasła.",
                        fromName));
            }
        }
    }

    private void checkWaiting() {
        waiting.forEach((id, from) -> {
            Player player = plugin.getServer().getPlayer(id);
            if (player == null) {
                waiting.remove(id);
            } else if (authMe.isAuthenticated(player)) {
                waiting.remove(id);
                link(from, player.getName());
                player.sendMessage(MINI.deserialize(
                        "<green>Gotowe: z serwera <white><from></white> wejdziesz tu już bez hasła.",
                        Placeholder.unparsed("from", from.name())));
            }
        });
    }

    private void link(NetworkConfig.Sibling from, String playerName) {
        linked.add(from.id(), playerName)
                .ifPresent(line -> plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> append(line)));
    }

    private synchronized void append(String line) {
        try {
            Files.createDirectories(file.getParent());
            Files.write(
                    file, List.of(line), StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            plugin.getLogger().warning("Can't save a linked account to " + file + ": " + e);
        }
    }
}
