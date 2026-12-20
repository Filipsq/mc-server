package pl.mchosting.server.legendy;

import org.bukkit.Location;
import org.bukkit.SoundCategory;
import pl.mchosting.server.legendy.Expedition.Member;

/** The hatchery's own sounds ({@code mchosting:legendy.jajko.<event>}); a sound the pack lacks is simply silent. */
final class HatcherySfx {
    static void play(Member m, String event, Location at, double volume, double pitch) {
        float heard = (float) (volume * m.loadout.volume / 100.0);
        if (heard > 0.01)
            m.player.playSound(at, "mchosting:legendy.jajko." + event, SoundCategory.PLAYERS, heard, (float) pitch);
    }

    private HatcherySfx() {}
}
