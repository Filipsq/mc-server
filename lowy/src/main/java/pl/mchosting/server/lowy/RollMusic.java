package pl.mchosting.server.lowy;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import pl.mchosting.server.api.LobbyMusic;

/** Only the newest roll owns a player's soundtrack. */
final class RollMusic {
    private static final String BUILD = "mchosting:music.roll";
    private static final String DROP = "mchosting:music.sigma";
    private static final Map<UUID, RollMusic> playing = new HashMap<>();
    private static final LobbyMusic ambient = new LobbyMusic();

    static void background(Player player) {
        UUID id = player.getUniqueId();
        if (player.hasResourcePack() && ambient.due(id))
            player.playSound(player, LobbyMusic.TRACK, SoundCategory.MUSIC, .095f, 1f);
    }

    static void leave(Player player) {
        playing.remove(player.getUniqueId());
        if (ambient.forget(player.getUniqueId())) player.stopSound(LobbyMusic.TRACK, SoundCategory.MUSIC);
        stopRoll(player);
    }

    private static void stopRoll(Player player) {
        player.stopSound(BUILD, SoundCategory.MUSIC);
        player.stopSound(DROP, SoundCategory.MUSIC);
    }

    void start(Player player) {
        if (!player.hasResourcePack()) return;
        stopRoll(player);
        playing.put(player.getUniqueId(), this);
        player.playSound(player, BUILD, SoundCategory.MUSIC, .31f, 1f);
    }

    void drop(Player player) {
        if (playing.get(player.getUniqueId()) != this) return;
        player.stopSound(BUILD, SoundCategory.MUSIC);
        player.playSound(player, DROP, SoundCategory.MUSIC, .42f, 1f);
    }

    void end(Player player) {
        if (playing.remove(player.getUniqueId(), this)) player.stopSound(BUILD, SoundCategory.MUSIC);
    }
}
