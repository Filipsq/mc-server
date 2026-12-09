package pl.mchosting.server.smecz;

import java.util.List;
import org.bukkit.Color;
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

    private static final Particle.DustOptions SHADOW = new Particle.DustOptions(Color.fromRGB(0x6a3ab0), 0.9f);
    private static final Particle.DustOptions PETAL = new Particle.DustOptions(Color.fromRGB(0xff9ccf), 0.8f);
    private static final Particle.DustOptions FROST = new Particle.DustOptions(Color.fromRGB(0xe8f8ff), 0.7f);
    private static final Particle.DustOptions GOLD = new Particle.DustOptions(Color.fromRGB(0xffd23a), 0.8f);

    /** A few particles at a hand of a player wearing {@code gloves}, every few ticks. */
    static void hand(List<Player> viewers, BallEffect gloves, Location at) {
        for (Player player : viewers) {
            switch (gloves) {
                case GLOVES_FIRE -> player.spawnParticle(Particle.FLAME, at, 1, 0.06, 0.06, 0.06, 0.005);
                case GLOVES_SHADOW -> {
                    player.spawnParticle(Particle.DUST, at, 2, 0.1, 0.1, 0.1, 0, SHADOW);
                    player.spawnParticle(Particle.SMOKE, at, 1, 0.05, 0.05, 0.05, 0.005);
                }
                case GLOVES_ICE -> player.spawnParticle(Particle.SNOWFLAKE, at, 1, 0.08, 0.08, 0.08, 0.005);
                case GLOVES_STORM -> player.spawnParticle(Particle.ELECTRIC_SPARK, at, 2, 0.1, 0.1, 0.1, 0.02);
                case GLOVES_FLOWER -> player.spawnParticle(Particle.DUST, at, 2, 0.12, 0.08, 0.12, 0, PETAL);
                // Portal particles fly in towards the hand: stars pulled into the glove.
                case GLOVES_SPACE -> player.spawnParticle(Particle.PORTAL, at, 4, 0.2, 0.2, 0.2, 0.4);
                case GLOVES_GOLD -> player.spawnParticle(Particle.DUST, at, 1, 0.08, 0.08, 0.08, 0, GOLD);
                default -> {}
            }
        }
    }

    /** A burst at the ball when a player wearing {@code gloves} plays it. */
    static void touch(List<Player> viewers, BallEffect gloves, Location at) {
        for (Player player : viewers) {
            switch (gloves) {
                case GLOVES_FIRE -> {
                    player.spawnParticle(Particle.FLAME, at, 14, 0.25, 0.25, 0.25, 0.06);
                    player.spawnParticle(Particle.LAVA, at, 3, 0.2, 0.2, 0.2, 0);
                }
                case GLOVES_SHADOW -> {
                    player.spawnParticle(Particle.DUST, at, 18, 0.35, 0.35, 0.35, 0, SHADOW);
                    player.spawnParticle(Particle.LARGE_SMOKE, at, 4, 0.2, 0.2, 0.2, 0.02);
                }
                case GLOVES_ICE -> {
                    player.spawnParticle(Particle.SNOWFLAKE, at, 14, 0.3, 0.3, 0.3, 0.04);
                    player.spawnParticle(Particle.DUST, at, 10, 0.3, 0.3, 0.3, 0, FROST);
                }
                case GLOVES_STORM -> {
                    player.spawnParticle(Particle.ELECTRIC_SPARK, at, 20, 0.35, 0.35, 0.35, 0.15);
                    player.spawnParticle(Particle.FIREWORK, at, 4, 0.1, 0.1, 0.1, 0.08);
                }
                case GLOVES_FLOWER -> {
                    player.spawnParticle(Particle.DUST, at, 16, 0.4, 0.3, 0.4, 0, PETAL);
                    player.spawnParticle(Particle.HAPPY_VILLAGER, at, 5, 0.3, 0.3, 0.3, 0);
                }
                case GLOVES_SPACE -> {
                    player.spawnParticle(Particle.REVERSE_PORTAL, at, 20, 0.2, 0.2, 0.2, 0.1);
                    player.spawnParticle(Particle.END_ROD, at, 5, 0.15, 0.15, 0.15, 0.05);
                }
                case GLOVES_GOLD -> {
                    player.spawnParticle(Particle.WAX_ON, at, 12, 0.35, 0.35, 0.35, 0.5);
                    player.spawnParticle(Particle.DUST, at, 10, 0.3, 0.3, 0.3, 0, GOLD);
                }
                default -> {}
            }
        }
    }
}
