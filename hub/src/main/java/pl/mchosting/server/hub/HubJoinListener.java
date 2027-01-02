package pl.mchosting.server.hub;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.title.Title;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.bukkit.plugin.Plugin;
import pl.mchosting.server.api.PrizeRace;
import pl.mchosting.server.api.ProfileService;
import pl.mchosting.server.api.UnderConstruction;

/** Puts every joining player at spawn with a clean hub hotbar and greets them. */
final class HubJoinListener implements Listener {

    private static final ZoneId ZONE = ZoneId.of("Europe/Warsaw");

    private final ProfileService profiles;
    private final pl.mchosting.server.api.LobbyMusic music = new pl.mchosting.server.api.LobbyMusic();
    private final Plugin plugin;
    private final HubSettings settings;
    private final HubGames games;
    private final HubLobby lobby;
    private final HubSidebar sidebar;
    private final PlayerVisibility visibility;

    HubJoinListener(
            Plugin plugin,
            ProfileService profiles,
            HubSettings settings,
            HubGames games,
            HubLobby lobby,
            HubSidebar sidebar,
            PlayerVisibility visibility) {
        this.plugin = plugin;
        this.profiles = profiles;
        this.settings = settings;
        this.games = games;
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

    /** Once per visit to the server, after the login; not on every return from a game. */
    private void greet(Player player) {
        // Not the games being built, even for staff who may go in: the message is an invitation.
        List<String> open = Arrays.stream(HubDestination.values())
                .filter(destination -> destination
                        .gameId()
                        .filter(id -> games.isRunning(id) && !UnderConstruction.includes(id))
                        .isPresent())
                .map(HubDestination::displayName)
                .toList();
        Optional<WelcomeMessage.Contest> contest = Optional.ofNullable(
                        plugin.getServer().getServicesManager().load(PrizeRace.class))
                .flatMap(race -> race.lastDay()
                        .map(lastDay -> new WelcomeMessage.Contest(race.game(), race.prize(), race.rule(), lastDay)));
        WelcomeMessage.lines(open, contest, LocalDate.now(ZONE))
                .forEach(
                        line -> player.sendMessage(HubText.text(line, Placeholder.unparsed("nick", player.getName()))));
        profiles.profile(player.getUniqueId())
                .filter(profile -> !profile.tutorialDone())
                .ifPresent(profile -> {
                    player.showTitle(Title.title(
                            HubText.text("<green>Witaj!"),
                            HubText.text("<gray>Wejdź w tunel albo kliknij <green>Graj")));
                    profiles.completeTutorial(profile.playerId());
                });
        packNotice(player);
    }

    /** Last, so that it is right above the line where the player types. */
    private void packNotice(Player player) {
        PlayerResourcePackStatusEvent.Status status = player.getResourcePackStatus();
        if (status == null) return;
        PackNotice.Problem problem = switch (status) {
            case FAILED_DOWNLOAD, INVALID_URL -> PackNotice.Problem.DOWNLOAD;
            case FAILED_RELOAD, DISCARDED -> PackNotice.Problem.LOAD;
            default -> null;
        };
        if (problem == null) return;
        PackNotice.lines(problem).forEach(line -> player.sendMessage(HubText.text(line)));
        // Without this nobody knows how many players have no textures, or why.
        plugin.getLogger().info("Gracz bez paczki zasobów: " + status);
    }

    /** A player who comes into the hub world any other way (a command, staff) still gets the hotbar. */
    @EventHandler
    void onChangedWorld(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        visibility.onChangedWorld(player);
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
}
