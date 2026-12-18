package pl.mchosting.server.lowy;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import pl.mchosting.server.api.LobbyMusic;

/** Only the newest roll owns a player's soundtrack. */
final class RollMusic {
    private static final String BUILD = "mchosting:music.roll";
    private static final String DROP = "mchosting:music.sigma";
    private static final Map<UUID, RollMusic> playing = new HashMap<>();
    private static final LobbyMusic ambient = new LobbyMusic();
    /** Lobby track stays silent until the roll's closing tune has faded. */
    private static final Map<UUID, Long> quietUntil = new HashMap<>();

    private static final Set<UUID> muted = new HashSet<>();
    private static final long DROP_FADE = TimeUnit.SECONDS.toNanos(14);

    static boolean muted(Player player) {
        return muted.contains(player.getUniqueId());
    }

    /** Turns all Łowcy music off or back on for this player. */
    static void setMuted(Player player, boolean off) {
        UUID id = player.getUniqueId();
        if (off) {
            muted.add(id);
            ambient.forget(id);
            player.stopSound(LobbyMusic.TRACK, SoundCategory.MUSIC);
            stopRoll(player);
        } else {
            muted.remove(id);
        }
    }

    static void background(Player player) {
        UUID id = player.getUniqueId();
        if (muted.contains(id) || playing.containsKey(id)) return;
        Long quiet = quietUntil.get(id);
        if (quiet != null) {
            if (System.nanoTime() - quiet < 0) return;
            quietUntil.remove(id);
        }
        if (player.hasResourcePack() && ambient.due(id))
            player.playSound(player, LobbyMusic.TRACK, SoundCategory.MUSIC, .095f, 1f);
    }

    static void leave(Player player) {
        playing.remove(player.getUniqueId());
        quietUntil.remove(player.getUniqueId());
        if (ambient.forget(player.getUniqueId())) player.stopSound(LobbyMusic.TRACK, SoundCategory.MUSIC);
        stopRoll(player);
    }

    private static void stopRoll(Player player) {
        player.stopSound(BUILD, SoundCategory.MUSIC);
        player.stopSound(DROP, SoundCategory.MUSIC);
    }

    void start(Player player) {
        UUID id = player.getUniqueId();
        if (!player.hasResourcePack() || muted.contains(id)) return;
        stopRoll(player);
        // The roll owns the soundtrack: silence the lobby loop so the two never overlap.
        if (ambient.forget(id)) player.stopSound(LobbyMusic.TRACK, SoundCategory.MUSIC);
        quietUntil.remove(id);
        playing.put(id, this);
        player.playSound(player, BUILD, SoundCategory.MUSIC, .31f, 1f);
    }

    void drop(Player player) {
        if (playing.get(player.getUniqueId()) != this) return;
        player.stopSound(BUILD, SoundCategory.MUSIC);
        player.playSound(player, DROP, SoundCategory.MUSIC, .42f, 1f);
    }

    void end(Player player) {
        if (playing.remove(player.getUniqueId(), this)) {
            player.stopSound(BUILD, SoundCategory.MUSIC);
            quietUntil.put(player.getUniqueId(), System.nanoTime() + DROP_FADE);
        }
    }
}
