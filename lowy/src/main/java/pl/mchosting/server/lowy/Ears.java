package pl.mchosting.server.lowy;

import net.kyori.adventure.sound.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

/**
 * Plays sounds right in a player's ears. While they look through a camera that follows a shot, their own body stays
 * where the camera started, and a sound played to it gets quieter with every block the camera flies away: most
 * sounds carry 16 blocks. So the camera carries them.
 */
final class Ears {

    private Ears() {}

    /** What carries a sound to the player's ears: the camera they look through, or they themselves. */
    static Entity of(Player player) {
        Entity camera = player.getSpectatorTarget();
        return camera == null ? player : camera;
    }

    static void play(Player player, Sound sound) {
        player.playSound(sound, of(player));
    }

    static void play(Player player, String key, SoundCategory category, float volume, float pitch) {
        player.playSound(of(player), key, category, volume, pitch);
    }
}
