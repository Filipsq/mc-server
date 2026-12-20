package pl.mchosting.server.legendy;

import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import pl.mchosting.server.legendy.Expedition.Member;

/**
 * The hatchery's sounds, heard by the opening player only: the events of {@link Sfx} (made for the four phases of
 * {@link HatchTimeline}) and, for a player without the resource pack, a quiet vanilla sound in their place. A player
 * who turned the game's sounds off in the armoury hears nothing.
 */
final class HatcherySfx {
    /** Ticks the tension sound lasts; it peaks at its very end, so it starts this long before the first burst. */
    static final int TENSION = 28;
    /** Ticks between the first crack of the shell in the crack sound and its bright burst. */
    static final int CRACK_LEAD = 3;

    private static boolean silent(Member m) {
        return m.loadout.volume <= 0 || !m.player.isOnline();
    }

    private static boolean pack(Member m) {
        return m.player.hasResourcePack();
    }

    /** The crosshair came to rest on another egg. */
    static void highlight(Member m) {
        if (!silent(m) && pack(m)) Sfx.eggHighlight(m.player);
    }

    /** Phase 1: the egg lifts. */
    static void activate(Member m, Location at) {
        if (silent(m)) return;
        if (pack(m)) Sfx.eggActivate(m.player, at);
        else m.player.playSound(at, Sound.BLOCK_BEACON_ACTIVATE, .6f, 1.4f);
    }

    /** Phase 2: the growing hum; play it {@link #TENSION} ticks before the first burst. */
    static void tension(Member m, Location at) {
        if (!silent(m) && pack(m)) Sfx.eggTension(m.player, at);
    }

    /** The player skipped ahead: the hum must not peak after the burst. */
    static void cut(Member m) {
        Player player = m.player;
        if (player.isOnline()) player.stopSound(SfxPlan.EGG_TENSION);
    }

    /** Phase 2: one rock of the egg; {@code progress} 0..1 through the tension. */
    static void wobble(Member m, Location at, double progress) {
        if (silent(m)) return;
        if (pack(m)) Sfx.eggWobble(m.player, at, progress);
        else m.player.playSound(at, Sound.BLOCK_SNIFFER_EGG_CRACK, .5f, (float) (.9 + .5 * progress));
    }

    /** Phase 3: the shell breaks; play it {@link #CRACK_LEAD} ticks before the flash. */
    static void crack(Member m, Location at) {
        if (silent(m)) return;
        if (pack(m)) Sfx.eggCrack(m.player, at);
        else m.player.playSound(at, Sound.BLOCK_SNIFFER_EGG_HATCH, 1, 1);
    }

    /** Phase 4: the companion appears; the accent grows with its rarity ({@code Roster.rank}). */
    static void reveal(Member m, Location at, int rank) {
        if (silent(m)) return;
        if (pack(m)) Sfx.eggReveal(m.player, at, rank);
        else {
            m.player.playSound(at, Sound.BLOCK_AMETHYST_BLOCK_CHIME, .8f, .85f + rank * .08f);
            if (rank >= 4) m.player.playSound(at, Sound.UI_TOAST_CHALLENGE_COMPLETE, .7f, 1.1f);
        }
    }

    private HatcherySfx() {}
}
