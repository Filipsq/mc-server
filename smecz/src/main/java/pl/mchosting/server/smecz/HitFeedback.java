package pl.mchosting.server.smecz;

import java.util.List;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;

/**
 * What every kind of contact with the ball looks and sounds like, so a player can tell a soft
 * reception from a set, a spike or a perfect smash without looking at the text. Only particles and
 * vanilla sounds: no entities, nothing to clean up. The axes of a court are the world axes, so
 * offsets in blocks are the same in both.
 */
final class HitFeedback {

    private static final Sound RECEIVE =
            Sound.sound(Key.key("entity.player.attack.weak"), Sound.Source.PLAYER, 1f, 1.3f);
    private static final Sound RECEIVE_THUMP =
            Sound.sound(Key.key("block.note_block.basedrum"), Sound.Source.PLAYER, 0.5f, 1.2f);
    private static final Sound SET = Sound.sound(Key.key("entity.slime.jump"), Sound.Source.PLAYER, 0.8f, 1.4f);
    private static final Sound SET_CHIME =
            Sound.sound(Key.key("block.note_block.chime"), Sound.Source.PLAYER, 0.5f, 1.5f);
    private static final Sound SERVE =
            Sound.sound(Key.key("entity.player.attack.strong"), Sound.Source.PLAYER, 1f, 1.1f);
    private static final Sound SPIKE = Sound.sound(Key.key("entity.player.attack.crit"), Sound.Source.PLAYER, 1f, 0.8f);
    private static final Sound SPIKE_BLAST =
            Sound.sound(Key.key("entity.firework_rocket.large_blast"), Sound.Source.PLAYER, 0.7f, 1.4f);
    private static final Sound SPIKE_BOOM =
            Sound.sound(Key.key("entity.generic.explode"), Sound.Source.PLAYER, 0.25f, 1.8f);
    private static final Sound PERFECT_RING =
            Sound.sound(Key.key("entity.player.levelup"), Sound.Source.PLAYER, 0.6f, 1.8f);
    private static final Sound PERFECT_THUNDER =
            Sound.sound(Key.key("item.trident.thunder"), Sound.Source.PLAYER, 0.4f, 1.6f);
    private static final Sound BLOCK_THUD = Sound.sound(Key.key("block.anvil.land"), Sound.Source.PLAYER, 0.35f, 1.6f);
    private static final Sound DIG =
            Sound.sound(Key.key("entity.player.attack.sweep"), Sound.Source.PLAYER, 0.8f, 1.4f);

    private static final Particle.DustOptions SOFT = new Particle.DustOptions(Color.fromRGB(0xf4f4f4), 0.9f);
    private static final Particle.DustOptions SET_RING = new Particle.DustOptions(Color.fromRGB(0x49ffde), 1.1f);
    private static final Particle.DustOptions WHITE = new Particle.DustOptions(Color.WHITE, 1.3f);
    private static final Particle.DustOptions GOLD = new Particle.DustOptions(Color.fromRGB(0xffd23a), 1.7f);

    private HitFeedback() {}

    /** The moment a player (or the bot) plays the ball. */
    static void shot(List<Player> viewers, ShotKind kind, Location at) {
        for (Player player : viewers) {
            switch (kind) {
                case HIT, LOB -> {
                    sound(player, at, RECEIVE, RECEIVE_THUMP);
                    player.spawnParticle(Particle.CLOUD, at, 4, 0.1, 0.1, 0.1, 0.02);
                    ring(player, at, 0.55, 8, SOFT);
                }
                case SET -> {
                    sound(player, at, SET, SET_CHIME);
                    ring(player, at, 0.7, 12, SET_RING);
                    // A soft wave of light going up: the ball goes up for a teammate.
                    for (int i = 0; i < 6; i++) {
                        double angle = Math.PI * 2 * i / 6;
                        Location spot = at.clone().add(Math.cos(angle) * 0.4, -0.2, Math.sin(angle) * 0.4);
                        player.spawnParticle(Particle.END_ROD, spot, 0, 0, 1, 0, 0.12);
                    }
                }
                case DIG -> {
                    sound(player, at, DIG, RECEIVE_THUMP);
                    player.spawnParticle(Particle.CLOUD, at, 8, 0.3, 0.1, 0.3, 0.03);
                    ring(player, at, 0.8, 12, SOFT);
                }
                case SERVE -> {
                    sound(player, at, SERVE);
                    player.spawnParticle(Particle.CLOUD, at, 5, 0.1, 0.1, 0.1, 0.03);
                }
                case FAST_SERVE -> {
                    sound(player, at, SPIKE, SERVE);
                    player.spawnParticle(Particle.CRIT, at, 10, 0.2, 0.2, 0.2, 0.25);
                    player.spawnParticle(Particle.FLASH, at, 1, 0, 0, 0, 0, Color.WHITE);
                }
                case SPIKE, QUICK -> {
                    sound(player, at, SPIKE, SPIKE_BLAST, SPIKE_BOOM);
                    player.spawnParticle(Particle.FLASH, at, 1, 0, 0, 0, 0, Color.WHITE);
                    player.spawnParticle(Particle.CRIT, at, 18, 0.25, 0.25, 0.25, 0.35);
                    player.spawnParticle(Particle.SWEEP_ATTACK, at, 1, 0, 0, 0, 0);
                    ring(player, at, 1.2, 16, WHITE);
                }
                case BLOCK -> {
                    // The block has its own wave along the net, see block().
                }
            }
        }
    }

    /** On top of the spike: a perfect smash gets two golden rings and its own sound. */
    static void perfect(List<Player> viewers, Location at) {
        for (Player player : viewers) {
            sound(player, at, PERFECT_RING, PERFECT_THUNDER);
            ring(player, at, 1.7, 26, GOLD);
            ring(player, at, 1.0, 16, GOLD);
            player.spawnParticle(Particle.END_ROD, at, 18, 0.2, 0.2, 0.2, 0.18);
            player.spawnParticle(Particle.ELECTRIC_SPARK, at, 14, 0.4, 0.4, 0.4, 0.2);
        }
    }

    /** A block: a wave of the team colour runs along the top of the net from the blocked ball. */
    static void block(List<Player> viewers, Location at, Color team) {
        Particle.DustOptions dust = new Particle.DustOptions(team, 1.4f);
        for (Player player : viewers) {
            sound(player, at, BLOCK_THUD);
            for (int i = -6; i <= 6; i++) {
                double x = i * 0.5;
                double rise = 0.9 * (1 - Math.abs(i) / 7.0);
                for (double y = 0; y <= rise; y += 0.3) {
                    player.spawnParticle(Particle.DUST, at.clone().add(x, y - 0.4, 0), 1, 0, 0, 0, 0, dust);
                }
            }
            player.spawnParticle(Particle.CRIT, at, 20, 0.3, 0.3, 0.3, 0.2);
        }
    }

    /** One tick of a dive: dust and bits of the floor where the player slides. */
    static void slide(List<Player> viewers, Location feet, BlockData floor) {
        Location at = feet.clone().add(0, 0.1, 0);
        for (Player player : viewers) {
            player.spawnParticle(Particle.BLOCK, at, 4, 0.25, 0.02, 0.25, 0, floor);
            player.spawnParticle(Particle.CLOUD, at, 1, 0.15, 0.02, 0.15, 0.01);
        }
    }

    /** One tick of the streak behind a fast ball: from white to the colour of the hitting team. */
    static void streak(List<Player> viewers, Location ball, Color team) {
        Particle.DustTransition dust = new Particle.DustTransition(Color.WHITE, team, 1.5f);
        for (Player player : viewers) {
            player.spawnParticle(Particle.DUST_COLOR_TRANSITION, ball, 3, 0.08, 0.08, 0.08, 0, dust);
        }
    }

    /**
     * The spot where the ball fell for a point, while the point is shown: a ring in the colour of
     * the team that won it and a short column of light.
     */
    static void pointMark(List<Player> viewers, Location floor, Color winner, int age) {
        Particle.DustOptions dust = new Particle.DustOptions(winner, 1.5f);
        double radius = Math.min(1.3, 0.4 + age * 0.12);
        int points = (int) Math.round(radius * 14);
        for (Player player : viewers) {
            for (int i = 0; i < points; i++) {
                double angle = Math.PI * 2 * i / points;
                Location spot = floor.clone().add(Math.cos(angle) * radius, 0.1, Math.sin(angle) * radius);
                player.spawnParticle(Particle.DUST, spot, 1, 0, 0, 0, 0, dust);
            }
            if (age < 16) {
                for (double y = 0.2; y < 3; y += 0.5) {
                    player.spawnParticle(Particle.DUST, floor.clone().add(0, y, 0), 1, 0.05, 0, 0.05, 0, dust);
                }
            }
        }
    }

    private static void ring(Player player, Location at, double radius, int points, Particle.DustOptions dust) {
        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2 * i / points;
            Location spot = at.clone().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
            player.spawnParticle(Particle.DUST, spot, 1, 0, 0, 0, 0, dust);
        }
    }

    private static void sound(Player player, Location at, Sound... layers) {
        for (Sound layer : layers) {
            player.playSound(layer, at.getX(), at.getY(), at.getZ());
        }
    }
}
