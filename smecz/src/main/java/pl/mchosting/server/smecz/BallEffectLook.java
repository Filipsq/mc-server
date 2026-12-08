package pl.mchosting.server.smecz;

import java.util.List;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

/** How each {@link BallEffect} looks in the game. */
final class BallEffectLook {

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
}
