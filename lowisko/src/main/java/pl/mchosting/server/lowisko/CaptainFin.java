package pl.mchosting.server.lowisko;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

/**
 * A boat that lies upside down on the water and overtakes the player like the fin of a shark: only its keel is seen and the horns of
 * whoever wears it. Nobody says anything about it.
 */
final class CaptainFin {

    /** Blocks to the side of the raft, behind it at first, and what it makes in a tick. */
    private static final double ASIDE = 9.5;

    private static final double BEHIND = 5;
    private static final double PACE = 0.76;

    private static final int COMES_UP = 14;
    private static final int GOES_DOWN = 86;
    static final int LASTS = 110;

    /** How high the head is while the boat is on the water, and before and after. */
    private static final double SWIMS = Vessel.WATER - 1.3;

    private static final double DEEP = 7;
    private static final double SIZE = 1.6;

    private final Player player;
    private final double z;
    private final CaptainBeast beast;
    private double x;
    private int age;

    /** The raft sails to the west. */
    CaptainFin(LowiskoPlugin game, Player player) {
        this.player = player;
        this.x = player.getX() + BEHIND;
        this.z = player.getZ() - ASIDE;
        this.beast = new CaptainBeast(game, player, pose(0), SIZE, false);
    }

    private GiantRig.Pose pose(int at) {
        double under = Math.max(1 - at / (double) COMES_UP, (at - GOES_DOWN) / 18.0);
        double down = Math.clamp(under, 0, 1);
        return CaptainBeast.rears(
                x - PACE * (at - age),
                SWIMS - DEEP * down * down + 0.12 * Math.sin(at * 0.25),
                z + 0.5 * Math.sin(at * 0.06),
                -Math.PI / 2,
                0.07 * Math.sin(at * 0.12),
                at * 0.3,
                SIZE);
    }

    /** False when it is gone. */
    boolean tick() {
        age++;
        x -= PACE;
        if (age % 2 == 0) {
            beast.pose(pose(age + 2), 2);
        }
        if (age > COMES_UP - 4 && age < GOES_DOWN + 6) {
            Location at = new Location(player.getWorld(), x + 1, Vessel.WATER + 0.1, z);
            player.spawnParticle(Particle.SPLASH, at, 16, 0.6, 0.05, 1.1, 0.1, null, true);
            for (int side = -1; side <= 1; side += 2) {
                player.spawnParticle(
                        Particle.CLOUD, at.clone().add(0.5, 0, side * 1.3), 0, 0.05, 0.05, side * 0.12, 1, null, true);
            }
            if (age % 9 == 0) {
                player.playSound(at, Sound.ENTITY_PLAYER_SWIM, SoundCategory.VOICE, 1, 0.6f);
            }
        }
        if (age == COMES_UP || age == COMES_UP + 20 || age == COMES_UP + 40) {
            Sounds.deep(player, 0.7);
        }
        if (age < LASTS) {
            return true;
        }
        remove();
        return false;
    }

    void remove() {
        beast.remove();
    }
}
