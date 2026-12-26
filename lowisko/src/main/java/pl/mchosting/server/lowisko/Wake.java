package pl.mchosting.server.lowisko;

import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;

/**
 * What a boat leaves behind and what it sounds like: spray at the bow, foam at the stern, smoke, oars, creaking wood and
 * the engine. Everything is quiet: the boat is there all the time, and the sea has its own sound and music.
 */
final class Wake {

    /** Slower than this, in blocks a tick, the water stays calm. */
    private static final double CALM = 0.06;

    private Wake() {}

    /** For every tick. */
    static void of(Vessel vessel, boolean empty) {
        double pace = vessel.hull.pace();
        double fast = Math.min(1, pace / vessel.speed);
        int age = vessel.age();
        Location middle = vessel.middle();
        World world = middle.getWorld();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        if (pace > CALM) {
            water(vessel, world, fast, age, random);
        }
        if (vessel.sprints) {
            double half = vessel.look.length() / 2;
            double side = vessel.look.width() / 2;
            Location stern = vessel.at(random.nextDouble(-side, side), 0, -half - 0.4);
            stern.setY(Vessel.WATER + 0.1);
            world.spawnParticle(Particle.SPLASH, stern, 14, 0.4, 0.1, 0.4, 0.15);
            world.spawnParticle(Particle.FISHING, stern, 4, 0.4, 0.02, 0.4, 0.06);
        }
        if (vessel.hull.bump() > 0.1) {
            play(world, middle, Sound.ENTITY_BOAT_PADDLE_LAND, 0.7f, 0.65f);
            world.spawnParticle(Particle.SPLASH, vessel.at(0, 0.1, vessel.look.length() / 2), 20, 0.5, 0.1, 0.5, 0);
        }
        if (empty) {
            return;
        }
        vessel.look.smoke().ifPresent(top -> {
            if (age % (fast > 0.3 ? 4 : 10) == 0) {
                Location from = vessel.at(top.x, top.y, top.z);
                world.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, from, 0, 0.02, 0.09, 0.02, 0.6);
            }
        });
        if (vessel.boat == Boat.WIDMO && age % 6 == 0) {
            Location deck = vessel.at(random.nextDouble(-1.6, 1.6), 1, random.nextDouble(-5, 5));
            world.spawnParticle(Particle.SOUL_FIRE_FLAME, deck, 1, 0, 0, 0, 0.01);
        }
        engine(vessel, world, middle, fast, age, random);
        if (age % 130 == vessel.owner.hashCode() % 60 + 60) {
            play(world, middle, Sound.BLOCK_BARREL_OPEN, 0.13f, 0.5f + random.nextFloat() * 0.2f);
        }
    }

    /** A sprint begins. */
    static void sprint(Vessel vessel) {
        Location middle = vessel.middle();
        World world = middle.getWorld();
        play(world, middle, Sound.ITEM_TRIDENT_RIPTIDE_2, 0.4f, 0.9f);
        play(world, middle, Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 0.35f, 0.8f);
        for (int way = -1; way <= 1; way += 2) {
            Location stern = vessel.at(way * vessel.look.width() / 2, 0, -vessel.look.length() / 2);
            stern.setY(Vessel.WATER + 0.2);
            world.spawnParticle(Particle.SPLASH, stern, 40, 0.5, 0.2, 0.5, 0.2);
        }
    }

    private static void water(Vessel vessel, World world, double fast, int age, ThreadLocalRandom random) {
        double half = vessel.look.length() / 2;
        double side = vessel.look.width() / 2;
        if (age % 2 == 0) {
            for (int way = -1; way <= 1; way += 2) {
                Location stern = vessel.at(way * side * 0.8, 0, -half - 0.6);
                stern.setY(Vessel.WATER + 0.05);
                world.spawnParticle(Particle.FISHING, stern, 2, 0.25, 0, 0.25, 0.02);
            }
        }
        if (fast > 0.55 && age % 2 == 1) {
            // The bow throws the water up to both sides.
            for (int way = -1; way <= 1; way += 2) {
                Location bow = vessel.at(way * side * 0.45, 0, half - 0.5);
                bow.setY(Vessel.WATER + 0.15);
                int drops = (int) (1 + (fast - 0.5) * 8 * Math.min(2, vessel.speed / 0.4));
                world.spawnParticle(Particle.SPLASH, bow, drops, 0.2, 0.1, 0.2, 0);
            }
        }
        if (age % 16 == 0) {
            play(
                    world,
                    vessel.middle(),
                    Sound.ENTITY_PLAYER_SWIM,
                    (float) (0.05 + 0.1 * fast),
                    random.nextFloat() * 0.2f + 0.6f);
        }
    }

    private static void engine(
            Vessel vessel, World world, Location middle, double fast, int age, ThreadLocalRandom random) {
        switch (vessel.boat) {
            case LODZ -> {
                double before = vessel.stroke() - Math.abs(vessel.hull.ahead()) * 0.55;
                if (fast > 0.1 && Math.floor(vessel.stroke() / (Math.PI * 2)) > Math.floor(before / (Math.PI * 2))) {
                    play(world, middle, Sound.ENTITY_BOAT_PADDLE_WATER, 0.35f, 0.9f + random.nextFloat() * 0.2f);
                }
            }
            case KUTER -> {
                if (age % (fast > 0.6 ? 4 : fast > 0.1 ? 6 : 12) == 0) {
                    play(world, middle, Sound.BLOCK_NOTE_BLOCK_BASEDRUM, 0.1f, (float) (0.5 + fast * 0.15));
                }
            }
            case PAROWIEC -> {
                if (age % (fast > 0.6 ? 10 : fast > 0.1 ? 15 : 34) == 0) {
                    play(world, middle, Sound.BLOCK_FIRE_EXTINGUISH, 0.05f, 0.55f + random.nextFloat() * 0.1f);
                }
            }
            case TRATWA, ZAGLOWKA, FREGATA, WIDMO -> {}
        }
    }

    private static void play(World world, Location at, Sound sound, float volume, float pitch) {
        world.playSound(at, sound, SoundCategory.PLAYERS, volume, pitch);
    }
}
