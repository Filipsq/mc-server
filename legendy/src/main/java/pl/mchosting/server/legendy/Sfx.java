package pl.mchosting.server.legendy;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;
import org.bukkit.SoundCategory;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.combat.WeaponSpec;

/**
 * Plays the combat sounds of one room. Every weapon has its own set of sound events in the resource pack
 * ({@code mchosting:legendy.bron.<weapon>.<event>}); shared ones live under {@code legendy.walka}.
 */
final class Sfx {
    /** Most sounds a room starts in one tick; more than that only turns into noise. */
    private static final int PER_TICK = 6;

    private final Expedition room;
    private final Set<String> played = new HashSet<>();

    Sfx(Expedition room) {
        this.room = room;
    }

    /** Call once per tick: forgets what was played so the limits start over. */
    void tick() {
        played.clear();
    }

    /** One of a weapon's own sounds: swing_1, impact, skill_1, ultimate_release and so on. */
    void weapon(WeaponSpec weapon, String event, Location at, double volume) {
        play("legendy.bron." + weapon.id() + "." + event, at, volume, 1);
    }

    /** A shared sound: dash, kill, reakcja, poziom, odkrycie_start, odkrycie_blysk, odkrycie_wielkie. */
    void shared(String event, Location at, double volume, double pitch) {
        play("legendy.walka." + event, at, volume, pitch);
    }

    private void play(String key, Location at, double volume, double pitch) {
        // The same sound twice in one tick only gets louder, and too many at once drown each other.
        if (played.size() >= PER_TICK || !played.add(key)) return;
        float varied =
                (float) (pitch * (0.96 + 0.08 * ThreadLocalRandom.current().nextDouble()));
        for (Member m : room.party) {
            float heard = (float) (volume * m.loadout.volume / 100.0);
            if (heard > 0.01) m.player.playSound(at, "mchosting:" + key, SoundCategory.PLAYERS, heard, varied);
        }
    }
}
