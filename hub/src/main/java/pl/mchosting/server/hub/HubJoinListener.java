package pl.mchosting.server.hub;

import java.util.List;
import net.kyori.adventure.title.Title;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;
import pl.mchosting.server.api.PlayerProfile;
import pl.mchosting.server.api.ProfileService;

/** Puts every joining player at spawn with a clean hub hotbar and greets new players. */
final class HubJoinListener implements Listener {

    private static final List<String> WELCOME = List.of(
            "<green><bold>Witaj na mchosting.pl!</bold>",
            "<gray>• Przed Tobą wejścia do gier: <white>wejdź w tunel</white>, aby zagrać.",
            "<gray>• <green>Graj</green> (kompas): wszystkie gry w jednym menu.",
            "<gray>• <yellow>Profil</yellow>, <light_purple>Znajomi</light_purple> i <aqua>Sklep mcoin</aqua> są na pasku.",
            "<gray>• <green>Zielony barwnik</green> ukrywa innych graczy, gdy gra się tnie.",
            "<gray>Codziennie odbierz nagrodę: <yellow>/nagroda</yellow>. Miłej zabawy!");

    private final ProfileService profiles;
    private final pl.mchosting.server.api.LobbyMusic music = new pl.mchosting.server.api.LobbyMusic();
    private final Plugin plugin;
    private final HubSettings settings;
    private final HubLobby lobby;
    private final HubSidebar sidebar;
    private final PlayerVisibility visibility;

    HubJoinListener(
            Plugin plugin,
            ProfileService profiles,
            HubSettings settings,
            HubLobby lobby,
            HubSidebar sidebar,
            PlayerVisibility visibility) {
        this.plugin = plugin;
        this.profiles = profiles;
        this.settings = settings;
        this.lobby = lobby;
        this.sidebar = sidebar;
        this.visibility = visibility;
        plugin.getServer()
                .getScheduler()
                .runTaskTimer(
                        plugin,
                        () -> {
                            for (Player player : plugin.getServer().getOnlinePlayers()) {
                                if (settings.isHubWorld(player.getWorld()) && settings.login.ready(player)) {
                                    if (player.hasResourcePack() && music.due(player.getUniqueId()))
                                        player.playSound(
                                                player,
                                                pl.mchosting.server.api.LobbyMusic.TRACK,
                                                org.bukkit.SoundCategory.MUSIC,
                                                .135f,
                                                1f);
                                }
                            }
                        },
                        20L,
                        20L);
        if (settings.login.enabled()) {
            plugin.getServer().getScheduler().runTaskTimer(plugin, this::checkLogins, 1L, 5L);
        }
    }

    private void checkLogins() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (settings.login.justReady(player) && settings.isHubWorld(player.getWorld())) {
                lobby.refresh(player);
                player.updateInventory();
                greet(player);
            }
        }
    }

    @EventHandler
    void onJoin(PlayerJoinEvent event) {
        // With hundreds of players "X joined" lines would flood the chat.
        event.joinMessage(null);
        Player player = event.getPlayer();
        lobby.arrive(player);
        visibility.onJoin(player);
        sidebar.show(player);
        if (!settings.login.enabled()) greet(player);
    }

    private void greet(Player player) {
        profiles.profile(player.getUniqueId())
                .filter(profile -> !profile.tutorialDone())
                .ifPresent(profile -> welcome(player, profile));
    }

    /** A player who comes into the hub world any other way (a command, staff) still gets the hotbar. */
    @EventHandler
    void onChangedWorld(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        if (settings.isHubWorld(event.getFrom())) {
            if (music.forget(player.getUniqueId()))
                player.stopSound(pl.mchosting.server.api.LobbyMusic.TRACK, org.bukkit.SoundCategory.MUSIC);
        }
        if (settings.isHubWorld(player.getWorld()) && !settings.isHubWorld(event.getFrom())) {
            // One tick later, so a game that clears the inventory as the player leaves it is done first.
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (player.isOnline() && settings.isHubWorld(player.getWorld())) {
                    lobby.refresh(player);
                    sidebar.show(player);
                }
            });
        }
    }

    @EventHandler
    void onQuit(PlayerQuitEvent event) {
        event.quitMessage(null);
        music.forget(event.getPlayer().getUniqueId());
        settings.login.forget(event.getPlayer());
        visibility.onQuit(event.getPlayer().getUniqueId());
        sidebar.remove(event.getPlayer().getUniqueId());
    }

    private void welcome(Player player, PlayerProfile profile) {
        player.showTitle(Title.title(
                HubText.text("<green>Witaj!"), HubText.text("<gray>Wejdź w tunel albo kliknij <green>Graj")));
        WELCOME.forEach(line -> player.sendMessage(HubText.text(line)));
        profiles.completeTutorial(profile.playerId());
    }
}
