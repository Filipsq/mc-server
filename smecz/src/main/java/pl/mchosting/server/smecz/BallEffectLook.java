package pl.mchosting.server.smecz;

import java.util.List;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

/** How each {@link BallEffect} looks in the game. */
final class BallEffectLook {

    private static final Sound THUNDER =
            Sound.sound(Key.key("entity.lightning_bolt.thunder"), Sound.Source.PLAYER, 0.4f, 1.6f);
    private static final Sound BOOM = Sound.sound(Key.key("entity.generic.explode"), Sound.Source.PLAYER, 0.5f, 1.4f);
    private static final Sound POP =
            Sound.sound(Key.key("entity.firework_rocket.blast"), Sound.Source.PLAYER, 0.8f, 1f);

    private BallEffectLook() {}

    /** One tick of a trail behind the ball. */
    static void trail(List<Player> viewers, BallEffect effect, Location at) {
        for (Player player : viewers) {
            switch (effect) {
                case TRAIL_FLAME -> player.spawnParticle(Particle.FLAME, at, 2, 0.05, 0.05, 0.05, 0.01);
                case TRAIL_HEARTS -> player.spawnParticle(Particle.HEART, at, 1, 0.05, 0.05, 0.05, 0);
                case TRAIL_SPARKS -> player.spawnParticle(Particle.ELECTRIC_SPARK, at, 3, 0.1, 0.1, 0.1, 0.02);
                case TRAIL_SNOW -> player.spawnParticle(Particle.SNOWFLAKE, at, 2, 0.05, 0.05, 0.05, 0.01);
                case TRAIL_NOTES -> player.spawnParticle(Particle.NOTE, at, 1, 0.1, 0.1, 0.1, 1);
                default -> {}
            }
        }
    }

    /** The burst when the player spikes. */
    static void spike(List<Player> viewers, BallEffect effect, Location at) {
        for (Player player : viewers) {
            switch (effect) {
                case SPIKE_FIREWORK -> {
                    player.spawnParticle(Particle.FIREWORK, at, 40, 0.2, 0.2, 0.2, 0.2);
                    player.playSound(POP, at.getX(), at.getY(), at.getZ());
                }
                case SPIKE_LIGHTNING -> {
                    player.spawnParticle(Particle.END_ROD, at, 30, 0.1, 0.8, 0.1, 0.05);
                    player.spawnParticle(Particle.ELECTRIC_SPARK, at, 40, 0.4, 0.4, 0.4, 0.3);
                    player.playSound(THUNDER, at.getX(), at.getY(), at.getZ());
                }
                case SPIKE_CONFETTI -> player.spawnParticle(Particle.TOTEM_OF_UNDYING, at, 50, 0.3, 0.3, 0.3, 0.4);
                case SPIKE_BLAST -> {
                    player.spawnParticle(Particle.EXPLOSION, at, 1, 0, 0, 0, 0);
                    player.spawnParticle(
                            Particle.DUST, at, 25, 0.4, 0.4, 0.4, 0, new Particle.DustOptions(Color.ORANGE, 1.5f));
                    player.playSound(BOOM, at.getX(), at.getY(), at.getZ());
                }
                default -> {}
            }
        }
    }
}
