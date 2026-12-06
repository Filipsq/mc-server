package pl.mchosting.server.smecz;

import java.util.List;
import java.util.UUID;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import pl.mchosting.server.api.PlayableGame;
import pl.mchosting.server.api.PlayerProfile;
import pl.mchosting.server.api.ProfileService;
import pl.mchosting.server.api.StatKey;
import pl.mchosting.server.api.Stats;

/** Smecz! as a tile in the hub game menu and behind its island portal. */
final class SmeczGameEntry implements PlayableGame {

    private final Server server;
    private final SmeczGame game;

    SmeczGameEntry(Server server, SmeczGame game) {
        this.server = server;
        this.game = game;
    }

    @Override
    public String id() {
        return Stats.SMECZ;
    }

    @Override
    public int players() {
        return game.playerCount();
    }

    @Override
    public boolean isPlaying(UUID playerId) {
        return game.inMatch(playerId) || game.queued(playerId).isPresent();
    }

    @Override
    public void join(UUID playerId) {
        Player player = server.getPlayer(playerId);
        if (player != null) {
            game.openMenu(player);
        }
    }

    @Override
    public List<String> profileLines(UUID playerId) {
        ProfileService profiles = server.getServicesManager().load(ProfileService.class);
        if (profiles == null) {
            return List.of();
        }
        return profiles.profile(playerId).map(SmeczGameEntry::profileLines).orElse(List.of());
    }

    static List<String> profileLines(PlayerProfile profile) {
        return List.of(
                "<gray>Mecze: <white>" + profile.stat(Stats.gamesPlayed(Stats.SMECZ)),
                "<gray>Wygrane: <white>" + profile.stat(Stats.wins(Stats.SMECZ)),
                "<gray>Punkty: <white>" + profile.stat(Stats.kills(Stats.SMECZ)),
                "<gray>Smecze: <white>" + profile.stat(StatKey.counter(Stats.SMECZ, "spikes")),
                "<gray>Najszybsza piłka: <white>" + profile.stat(StatKey.highest(Stats.SMECZ, "best_kmh")) + " km/h");
    }
}
