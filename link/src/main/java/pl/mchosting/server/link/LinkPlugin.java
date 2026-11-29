package pl.mchosting.server.link;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.time.Clock;
import java.util.Optional;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

public final class LinkPlugin extends JavaPlugin implements Listener {

    private Cooldown cooldown;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        FileConfiguration file = getConfig();
        LinkConfig config = LinkConfig.from(
                file.getString("hub.host"),
                file.getInt("hub.port", LinkConfig.DEFAULT_PORT),
                file.getString("server-id"),
                file.getString("private-key"),
                file.getInt("cooldown-seconds", (int) LinkConfig.DEFAULT_COOLDOWN.toSeconds()),
                problem -> getLogger().warning(problem));

        Clock clock = Clock.systemUTC();
        cooldown = new Cooldown(config.cooldown(), clock);
        HubCommand hub = new HubCommand(config, new TicketIssuer(config.signing(), clock), cooldown);
        getServer().getPluginManager().registerEvents(this, this);

        // The owner's own linked servers ("Połącz z moimi serwerami"): /serwer, /lobby and logins
        // that carry over. They need this server's key, so without it they're off.
        NetworkConfig network = NetworkConfig.from(
                file.getMapList("network.servers"),
                file.getString("network.lobby"),
                problem -> getLogger().warning(problem));
        Optional<AuthMe> authMe = AuthMe.find(getServer().getPluginManager().getPlugin("AuthMe"), getLogger());
        Optional<ServerCommand> servers = config.signing()
                .filter(s -> !network.servers().isEmpty())
                .map(s -> new ServerCommand(getServer(), network, s, authMe, cooldown, clock));
        if (servers.isPresent() && authMe.isPresent()) {
            LoginListener logins = new LoginListener(
                    this, network, config.signing().orElseThrow().serverId(), authMe.get(), clock);
            getServer().getPluginManager().registerEvents(logins, this);
            logins.start();
        }

        // The panel turns /hub off on a server that has only its owner's linked servers.
        boolean hubCommand = file.getBoolean("hub.command", true);
        // /hub when on; /lobby only when the owner picked a lobby in the panel, since owners often have
        // their own /lobby or /spawn otherwise.
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            if (hubCommand) {
                event.registrar().register(hub.node("hub"), "Przenosi do huba sieci mchosting.pl");
            }
            servers.ifPresent(command -> {
                event.registrar().register(command.serverNode(), "Przenosi na inny serwer tego właściciela");
                network.lobby()
                        .ifPresent(lobby ->
                                event.registrar().register(command.lobbyNode(lobby), "Przenosi na serwer-lobby"));
            });
        });
    }

    @EventHandler
    void onQuit(PlayerQuitEvent event) {
        cooldown.forget(event.getPlayer().getUniqueId());
    }
}
