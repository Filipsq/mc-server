package pl.mchosting.server.legendy;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import pl.mchosting.server.legendy.act.Gesture;
import pl.mchosting.server.legendy.act.Size;
import pl.mchosting.server.legendy.vfx.Quality;

/** The little a gesture of a companion lets others see and hear beside its moves: a puff of smoke, a spark, a croak. */
final class CompanionAir {
    /** How far away it is still seen and heard, in blocks. */
    private static final double SEEN = 20, HEARD = 10;

    /** What belongs to this tick of the gesture a companion is in. */
    static void breathe(ItemDisplay model, Expedition.Walk walk) {
        Gesture gesture = walk.gesture();
        int tick = walk.gestured();
        for (Gesture.Puff puff : gesture.puffs()) if (puff.at(tick)) puff(model, walk, puff, tick);
        for (Gesture.Noise noise : gesture.noises())
            if (noise.tick() == tick)
                for (Player player : near(model, HEARD))
                    if (player.canSee(model))
                        player.playSound(
                                model.getLocation(),
                                noise.play(),
                                SoundCategory.NEUTRAL,
                                (float) noise.volume(),
                                (float) noise.pitch());
    }

    private static void puff(ItemDisplay model, Expedition.Walk walk, Gesture.Puff puff, int tick) {
        Size size = walk.shown();
        double[] place = puff.place(tick);
        double high = size.height();
        Location at = model.getLocation();
        // The display looks the other way than the companion.
        double yaw = Math.toRadians(at.getYaw() - 180), ahead = place[2] * high, right = place[0] * high;
        at.add(
                -Math.sin(yaw) * ahead - Math.cos(yaw) * right,
                size.foot() + place[1] * high,
                Math.cos(yaw) * ahead - Math.sin(yaw) * right);
        double spread = puff.spread() * high;
        for (Player player : near(model, SEEN)) {
            if (!minds(player, model)) continue;
            switch (puff.kind()) {
                case MAGIC ->
                    player.spawnParticle(
                            Particle.DUST,
                            at,
                            puff.count(),
                            spread,
                            spread,
                            spread,
                            0,
                            new Particle.DustOptions(Color.fromRGB(walk.color), .7f));
                case SMOKE -> player.spawnParticle(Particle.SMOKE, at, puff.count(), spread, spread, spread, .008);
                case SPARKS ->
                    player.spawnParticle(Particle.ELECTRIC_SPARK, at, puff.count(), spread, spread, spread, .02);
                case SNOW -> player.spawnParticle(Particle.SNOWFLAKE, at, puff.count(), spread, spread, spread, .01);
                case DROPS -> player.spawnParticle(Particle.SPLASH, at, puff.count(), spread, spread, spread, .05);
                case EMBERS ->
                    player.spawnParticle(Particle.SMALL_FLAME, at, puff.count(), spread, spread, spread, .008);
                case LIGHT -> player.spawnParticle(Particle.END_ROD, at, puff.count(), spread, spread, spread, .008);
                case LEAVES ->
                    player.spawnParticle(Particle.CHERRY_LEAVES, at, puff.count(), spread, spread, spread, .01);
            }
        }
    }

    /** The sparks around a companion with stars, for those who see it. */
    static void glitter(ItemDisplay model, Location at, Particle particle, int count) {
        for (Player player : near(model, SEEN))
            if (minds(player, model)) player.spawnParticle(particle, at, count, .08, .08, .08, .01);
    }

    /** Whether a player sees the companion and wants more of its effects than the least. */
    private static boolean minds(Player player, ItemDisplay model) {
        if (!player.canSee(model)) return false;
        Expedition.Member member = LegendyPlugin.member(player);
        return member == null || member.settings.effects(VfxStage.quality(member), false) != Quality.LOW;
    }

    private static Iterable<Player> near(ItemDisplay model, double far) {
        return model.getLocation().getNearbyPlayers(far);
    }

    private CompanionAir() {}
}
