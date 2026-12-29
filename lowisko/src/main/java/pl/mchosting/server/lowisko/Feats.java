package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

/**
 * What only one boat can do, tick by tick: asks the rules ({@link Leap}, {@link Turbo}, {@link Rowers}, {@link Net}, {@link Dive},
 * {@link Salute}) and shows what comes of it.
 */
final class Feats {

    /** Blocks of the submarine under the water while it swims on top, and a little room to the ground. */
    private static final double DRAUGHT = 2;

    /** So many ticks ahead it looks for the ground. */
    private static final int AHEAD = 25;

    /**
     * Where the guns of the pirate ship are, in blocks: how high, where the middle of a row is and how far it goes from there to
     * the first and the last one; as in resourcepack/lowisko_boats_ships.py.
     */
    private static final double GUNS_HIGH = 0.95;

    private static final double GUNS_MIDDLE = 0.43;
    private static final double GUNS_ROW = 1.58;

    /** Ticks until a rocket bursts. */
    private static final int FUSE = 14;

    /** From here on the game shows no rocket any more, only its sparks; and who is behind the haze sees nothing. */
    private static final double NEAR = 60;

    private static final double HAZE = 240;

    private static final List<Color> COLOURS =
            List.of(Color.fromRGB(0xFFC93C), Color.fromRGB(0xFF5A4A), Color.fromRGB(0x6FC6FF), Color.fromRGB(0x8DFF6B));

    private static final List<PotionEffectType> BELOW =
            List.of(PotionEffectType.WATER_BREATHING, PotionEffectType.NIGHT_VISION);

    private final LowiskoPlugin game;
    private final Boats boats;
    private final Depths depths;

    Feats(LowiskoPlugin game, Boats boats, Depths depths) {
        this.game = game;
        this.boats = boats;
        this.depths = depths;
    }

    /**
     * For every tick, before the boat sails.
     *
     * @param pressed the captain has just pressed the space bar, and nothing is on a line
     * @param ahead the captain steers ahead
     */
    void tick(Vessel vessel, List<Player> crew, boolean pressed, boolean ahead) {
        double fast = vessel.hull.ahead() / vessel.speed;
        switch (vessel.boat.trait) {
            case SKOK -> leap(vessel, pressed);
            case TURBO -> turbo(vessel, ahead, fast);
            case WIOSLARZE -> {
                vessel.boost = Rowers.factor(crew.size());
                vessel.swing = Rowers.swing(crew.size(), vessel.boat.seats);
            }
            case SIEC -> vessel.captain().ifPresent(captain -> net(vessel, captain, fast));
            case NUREK -> dive(vessel, crew, pressed);
            case SALWA -> vessel.salute.tick(pressed).ifPresent(shot -> fire(vessel, shot));
            case BRAK, START -> {}
        }
    }

    // ---------------------------------------------------------------- out of the water

    /**
     * For every tick while a boat comes up from below.
     *
     * @param breaks its hull breaks through the water right now
     */
    static void rises(Vessel vessel, boolean breaks) {
        World world = vessel.middle().getWorld();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double wide = vessel.look.width() / 2;
        double half = vessel.look.length() / 2;
        // The longer the boat, the deeper it sounds.
        float pitch = (float) Math.clamp(1.25 - vessel.look.length() * 0.055, 0.6, 1.2);
        double high = vessel.rising.height();
        if (vessel.rising.age() % 12 == 1 && high < 0) {
            sound(vessel, Sound.BLOCK_BUBBLE_COLUMN_UPWARDS_INSIDE, 0.8f, pitch);
        }
        for (int i = 0; i < 1 + half; i++) {
            Location foam = vessel.at(random.nextDouble(-wide, wide), 0, random.nextDouble(-half, half));
            if (high < 0) {
                foam.setY(Vessel.WATER - random.nextDouble(0.2, 1.6));
                world.spawnParticle(Particle.BUBBLE_COLUMN_UP, foam, 3, 0.4, 0.3, 0.4, 0.15);
                foam.setY(Vessel.WATER + 0.1);
                world.spawnParticle(Particle.SPLASH, foam, 4, 0.5, 0.05, 0.5, 0.1);
            }
        }
        // The water runs off whatever is out of it already.
        double out = vessel.look.height() + high;
        for (int i = 0; i < 1 + half; i++) {
            Location drops = vessel.at(random.nextDouble(-wide, wide) * 0.8, 0, random.nextDouble(-half, half) * 0.8);
            drops.setY(Vessel.WATER + random.nextDouble(0.1, Math.max(0.3, Math.min(out, vessel.look.rail()))));
            world.spawnParticle(Particle.FALLING_WATER, drops, 2, 0.2, 0.1, 0.2, 0);
        }
        if (breaks) {
            sound(vessel, Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 0.7f, pitch);
            sound(vessel, Sound.ENTITY_GENERIC_SPLASH, 0.6f, pitch * 0.8f);
            for (double ahead = -half; ahead <= half; ahead += 1.5) {
                splash(vessel, ahead, 40);
            }
        }
    }

    // ---------------------------------------------------------------- the jet ski and the motorboats

    private static void leap(Vessel vessel, boolean pressed) {
        World world = vessel.middle().getWorld();
        boolean begins = vessel.leap.tick(pressed);
        vessel.boost = vessel.leap.flies() ? Leap.FAST : 1;
        if (begins) {
            sound(vessel, Sound.ENTITY_DOLPHIN_JUMP, 0.7f, 0.9f);
            sound(vessel, Sound.ITEM_TRIDENT_RIPTIDE_1, 0.3f, 1.4f);
            splash(vessel, -vessel.look.length() / 2, 40);
        } else if (vessel.leap.flies()) {
            Location drops = vessel.at(0, 0.2, -vessel.look.length() / 2);
            world.spawnParticle(Particle.FALLING_WATER, drops, 8, 0.3, 0.1, 0.3, 0);
        } else if (vessel.leap.lands()) {
            vessel.leap.splash(vessel.hull);
            sound(vessel, Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 0.5f, 1);
            sound(vessel, Sound.ENTITY_GENERIC_SPLASH, 0.5f, 0.7f);
            for (int ahead = -1; ahead <= 1; ahead++) {
                splash(vessel, ahead * vessel.look.length() / 2, 60);
            }
        }
    }

    private static void turbo(Vessel vessel, boolean ahead, double fast) {
        boolean before = vessel.turbo.on();
        if (vessel.turbo.tick(ahead, fast, vessel.hull.spin(), vessel.hull.bump())) {
            sound(vessel, Sound.ITEM_TRIDENT_RIPTIDE_3, 0.35f, 0.8f);
            sound(vessel, Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 0.4f, 0.7f);
            splash(vessel, -vessel.look.length() / 2, 60);
        } else if (before && !vessel.turbo.on()) {
            sound(vessel, Sound.BLOCK_FIRE_EXTINGUISH, 0.12f, 0.8f);
        }
        vessel.boost = vessel.turbo.factor();
        if (!vessel.turbo.on()) {
            charge(vessel);
            return;
        }
        World world = vessel.middle().getWorld();
        for (int side = -1; side <= 1; side += 2) {
            Location pipe = pipe(vessel, side);
            Vector back = new Vector(-vessel.hull.aheadX(), 0.1, -vessel.hull.aheadZ());
            world.spawnParticle(Particle.FLAME, pipe, 0, back.getX(), back.getY(), back.getZ(), 0.16);
            world.spawnParticle(Particle.SMALL_FLAME, pipe, 2, 0.08, 0.05, 0.08, 0.02);
        }
    }

    /** While the gauge fills the captain hears it rise, with a soft click for every quarter. */
    private static void charge(Vessel vessel) {
        if (vessel.turbo.quarter()) {
            float pitch = (float) (0.7 + 1.1 * vessel.turbo.gauge());
            vessel.captain()
                    .ifPresent(captain -> captain.playSound(
                            captain, Sound.BLOCK_NOTE_BLOCK_HAT, SoundCategory.PLAYERS, 0.16f, pitch));
        }
    }

    /** One of the pipes the flames come from, as in resourcepack/lowisko_boats_fast.py. */
    private static Location pipe(Vessel vessel, int side) {
        return vessel.boat == Boat.SCIGACZ
                // Four on every side of the engine behind the cockpit.
                ? vessel.at(
                        side, 1.95, -2.55 - 0.28 * ThreadLocalRandom.current().nextInt(4))
                : vessel.at(side * 0.61, 0.4, -vessel.look.length() / 2 - 0.15);
    }

    // ---------------------------------------------------------------- the trawler

    private void net(Vessel vessel, Player captain, double fast) {
        Journal journal = game.journal(captain).orElseThrow();
        Hull hull = vessel.hull;
        if (Lagoon.here(hull.x()) || !vessel.net.tick(fast, !journal.full())) {
            return;
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Island waters = Voyage.waters(journal, hull.x(), hull.z());
        Fish fish = Fish.small(waters, Luck.small(random), random);
        Catch caught = journal.land(waters, fish).fish();
        game.caught(captain, caught);
        Location stern = vessel.at(0, 0, -vessel.look.length() / 2 - 1);
        stern.setY(Vessel.WATER + 0.2);
        stern.getWorld().spawnParticle(Particle.SPLASH, stern, 40, 0.8, 0.1, 0.8, 0.1);
        captain.playSound(stern, Sound.ENTITY_FISH_SWIM, SoundCategory.PLAYERS, 0.8f, 1);
        captain.playSound(stern, Sound.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, 0.25f, 0.7f);
        boats.tell(
                captain,
                "<#8fe9ff>W sieci: <white>" + fish.species().label + "</white>, " + Fish.weight(fish.kilograms())
                        + " <#ffc93c>(" + Words.shells(caught.value()) + ")");
    }

    // ---------------------------------------------------------------- the submarine

    private void dive(Vessel vessel, List<Player> crew, boolean pressed) {
        Dive dive = vessel.dive;
        boolean before = dive.below();
        double here = 0;
        double soon = 0;
        if (before || dive.down() || pressed) {
            here = vessel.hull.under(depths, 0) - DRAUGHT;
            soon = here;
            // No step is longer than the boat, or it would look over a rock.
            for (double far = vessel.hull.pace() * AHEAD; far > 0; far -= vessel.look.length() * 0.8) {
                soon = Math.min(soon, vessel.hull.under(depths, far) - DRAUGHT);
            }
        }
        switch (dive.tick(pressed, vessel.captain().isPresent(), here, soon)) {
            case DIVES -> {
                sound(vessel, Sound.AMBIENT_UNDERWATER_ENTER, 0.7f, 0.8f);
                sound(vessel, Sound.BLOCK_BUBBLE_COLUMN_WHIRLPOOL_INSIDE, 0.5f, 0.7f);
                splash(vessel, 0, 60);
                // Longer than any dive, and taken away on top; without them nobody could breathe or see down there.
                crew.forEach(rider -> BELOW.forEach(effect ->
                        rider.addPotionEffect(new PotionEffect(effect, Dive.AIR + 400, 0, false, false, false))));
            }
            case RISES -> sound(vessel, Sound.BLOCK_BUBBLE_COLUMN_UPWARDS_INSIDE, 0.7f, 0.8f);
            case SHALLOW ->
                vessel.captain()
                        .ifPresent(captain ->
                                boats.tell(captain, "<yellow>Tu jest za płytko. <white>Popłyń dalej od brzegu."));
            case NOTHING -> {}
        }
        if (dive.below() && vessel.age() % 3 == 0) {
            Location bubbles = vessel.at(0, 0.8, -vessel.look.length() / 2);
            bubbles.getWorld().spawnParticle(Particle.BUBBLE, bubbles, 6, 0.5, 0.4, 0.5, 0.05);
        }
        if (before && !dive.below()) {
            sound(vessel, Sound.AMBIENT_UNDERWATER_EXIT, 0.7f, 0.9f);
            splash(vessel, 0, 90);
            crew.forEach(Feats::dry);
        }
    }

    /** The player is out of the submarine or on top again. */
    static void dry(Player player) {
        BELOW.forEach(player::removePotionEffect);
    }

    // ---------------------------------------------------------------- the pirate ship

    private void fire(Vessel vessel, Salute.Shot shot) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Hull hull = vessel.hull;
        Location muzzle = vessel.at(
                shot.side() * (vessel.look.width() / 2 + 0.3), GUNS_HIGH, GUNS_MIDDLE + shot.ahead() * GUNS_ROW);
        World world = muzzle.getWorld();
        Vector way = new Vector(-shot.side() * hull.rightX(), 0.75, -shot.side() * hull.rightZ()).multiply(0.75);
        world.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, muzzle, 5, 0.15, 0.1, 0.15, 0.02);
        world.spawnParticle(Particle.FLAME, muzzle, 0, way.getX(), 0.1, way.getZ(), 0.3);
        world.playSound(muzzle, Sound.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 1.6f, 1.3f);
        Color colour = COLOURS.get(random.nextInt(COLOURS.size()));
        way.add(new Vector(hull.aheadX(), 0, hull.aheadZ()).multiply(hull.ahead()));
        world.spawn(muzzle, Firework.class, rocket -> {
            rocket.setPersistent(false);
            var meta = rocket.getFireworkMeta();
            meta.addEffect(FireworkEffect.builder()
                    .with(shot.side() > 0 ? FireworkEffect.Type.BALL_LARGE : FireworkEffect.Type.BURST)
                    .withColor(colour)
                    .withFade(Color.WHITE)
                    .withTrail()
                    .withFlicker()
                    .build());
            rocket.setFireworkMeta(meta);
            rocket.setShotAtAngle(true);
            rocket.setVelocity(way);
            rocket.setTicksToDetonate(FUSE);
        });
        Location burst = muzzle.clone().add(way.clone().multiply(FUSE));
        game.getServer().getScheduler().runTaskLater(game, () -> sparks(burst), FUSE);
    }

    /** For everybody who is too far away for the rocket itself. */
    private static void sparks(Location burst) {
        for (Player player : burst.getWorld().getPlayers()) {
            double away = player.getLocation().distance(burst);
            if (away > NEAR && away < HAZE) {
                player.spawnParticle(Particle.FIREWORK, burst, 50, 0.6, 0.6, 0.6, 0.25, null, true);
            }
        }
    }

    // ---------------------------------------------------------------- what is written above the hotbar

    /** What the captain reads about it at the end of the line; empty for boats without one. */
    static Optional<String> words(Vessel vessel, int crew) {
        return Optional.ofNullable(
                switch (vessel.boat.trait) {
                    case SKOK -> Instruments.key("skok", vessel.leap.rest());
                    case TURBO -> Instruments.turbo(vessel.turbo);
                    case WIOSLARZE -> crew > 1 ? "   <#8dff6b>wioślarze: +" + Rowers.percent(crew) + "%" : null;
                    case NUREK ->
                        vessel.dive.down()
                                ? "   <yellow>Spacja<white>: w górę <#8fe9ff>" + vessel.dive.air() + " s"
                                : Instruments.key("zanurz się", vessel.dive.rest());
                    case SALWA -> Instruments.key("salwa", vessel.salute.rest());
                    case BRAK, START, SIEC -> null;
                });
    }

    private static void splash(Vessel vessel, double ahead, int drops) {
        double wide = vessel.look.width() / 2;
        Location water = vessel.at(0, 0, ahead);
        water.setY(Vessel.WATER + 0.15);
        water.getWorld().spawnParticle(Particle.SPLASH, water, drops, wide, 0.15, wide, 0.2);
        water.getWorld().spawnParticle(Particle.FISHING, water, drops / 6, wide, 0.02, wide, 0.08);
    }

    private static void sound(Vessel vessel, Sound sound, float volume, float pitch) {
        Location middle = vessel.middle();
        middle.getWorld().playSound(middle, sound, SoundCategory.PLAYERS, volume, pitch);
    }
}
