package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import pl.mchosting.server.api.PlayableGame;
import pl.mchosting.server.api.ProfileService;
import pl.mchosting.server.api.Stats;

/** Łowcy Okazów as a tile in the hub game menu. */
final class LowyGameEntry implements PlayableGame {

    private final Server server;
    private final HuntGame game;

    LowyGameEntry(Server server, HuntGame game) {
        this.server = server;
        this.game = game;
    }

    @Override
    public String id() {
        return Stats.LOWY;
    }

    @Override
    public int players() {
        return game.playerCount();
    }

    @Override
    public boolean isPlaying(UUID playerId) {
        return game.playing(playerId);
    }

    /** {@link LoadingScreen}, also between two copies of the map. */
    @Override
    public boolean showsLoadingScreen() {
        return true;
    }

    @Override
    public List<String> profileLines(UUID playerId) {
        return game.store().get(playerId).map(LowyGameEntry::profileLines).orElse(List.of());
    }

    /** What the hub profile shows about a hunter. */
    static List<String> profileLines(Hunter hunter) {
        Zone zone = hunter.farthestZone();
        List<String> lines = new ArrayList<>();
        lines.add("<gray>Monety: <gold>⛁ " + Money.format(hunter.money()));
        lines.add("<gray>Zarobek: <green>+" + Money.format(hunter.incomePerSecond()) + " ⛁/s");
        lines.add("<gray>Zasięg: <aqua>" + Text.number(hunter.range()));
        lines.add("<gray>Strefa: <" + zone.color() + ">" + zone.displayName());
        lines.add("<gray>Złapane okazy: <white>" + Text.number(hunter.caught()));
        lines.add("<gray>Zwierzęta: <white>" + hunter.placedCount() + "/" + hunter.slots() + " <gray>w zagrodzie");
        lines.add("<gray>Broń: <white>" + hunter.bestWeapon().displayName());
        lines.add("<gray>Szczęście: <yellow>×" + Menus.decimal(hunter.luck()));
        return lines;
    }

    @Override
    public void join(UUID playerId) {
        Player player = server.getPlayer(playerId);
        if (player == null) {
            return;
        }
        game.enter(player, true);
    }

    /** Count a session only once the player actually enters, including queued arrivals. */
    static void recordSession(Server server, UUID playerId) {
        ProfileService profiles = server.getServicesManager().load(ProfileService.class);
        if (profiles != null && profiles.profile(playerId).isPresent()) {
            profiles.recordStat(playerId, Stats.gamesPlayed(Stats.LOWY), 1);
        }
    }
}
