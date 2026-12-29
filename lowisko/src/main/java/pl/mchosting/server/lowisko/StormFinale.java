package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * The end of the {@link StormLesson}, seen from behind the raft: a shadow many times as long glides under it, and then Lewiatan
 * itself leaps across the sun.
 */
final class StormFinale {

    /** Ticks until the shadow comes, and blocks that it goes in one. */
    private static final int COMES = 14;

    private static final double PACE = 0.72;

    /** So far behind the raft it begins, and so far before it it dives. */
    private static final double FROM = 34;

    private static final double DIVES = 34;

    private static final int GONE = COMES + (int) ((FROM + DIVES) / PACE);

    /** The silence before the leap. */
    private static final int LEAPS = GONE + 14;

    private static final int FLIES = 62;
    /** The eyes go back into the head after so many ticks, and need so many for it. */
    private static final int BACK = LEAPS + FLIES + 44;

    private static final int RETURNS = 24;

    /** Where the eyes are: behind the raft, to the right of it and over the water. */
    private static final double BEHIND = 8.5;

    private static final double BESIDE = 4;
    private static final double OVER = 4.4;

    private static final double AWAY = 36;
    private static final double WIDE = 40;
    private static final double HIGHEST = 17;

    private final LowiskoPlugin game;
    private final Player player;
    private final World world;
    private final Location raft;
    private final Vector ahead;
    private final Vector right;
    private final double heading;
    private final List<StormSplash> splashes = new ArrayList<>();
    private StormBeast beast;
    private final Cinema cinema;
    /** The game does not draw the player while they look through other eyes: this one stands there instead. */
    private Twin twin;

    private Footing footing;
    private double shakes;
    private boolean out;
    private boolean down;
    private int age;

    StormFinale(LowiskoPlugin game, Player player, Rod rod) {
        this.game = game;
        this.player = player;
        this.world = player.getWorld();
        this.raft = player.getLocation();
        double yaw = Math.toRadians(way(raft));
        this.ahead = new Vector(-Math.sin(yaw), 0, Math.cos(yaw));
        this.right = new Vector(-ahead.getZ(), 0, ahead.getX());
        this.heading = Math.atan2(ahead.getX(), ahead.getZ());
        this.cinema = new Cinema(game, player, player.getEyeLocation());
        float west = (float) Math.toDegrees(yaw);
        game.boats().footings(player).stream()
                .min(Comparator.comparingDouble(
                        one -> Math.abs(Lens.turn(one.feet().getYaw(), west))))
                .ifPresent(place -> {
                    footing = place;
                    twin = new Twin(game, player, game.skins().of(player), rod, false, place.feet());
                    twin.tears();
                });
    }

    /** Where the player looks, or into the sun if that is not far away; nothing leaps through rocks. */
    private static double way(Location from) {
        double off = Math.IEEEremainder(from.getYaw() - Harbour.START_YAW, 360);
        if (Math.abs(off) < 50) {
            return Harbour.START_YAW;
        }
        for (int turn = 0; turn <= 180; turn += 20) {
            // Always towards the sun: there is the open sea.
            double yaw = from.getYaw() - Math.signum(off) * turn;
            if (deep(from, yaw)) {
                return yaw;
            }
        }
        return Harbour.START_YAW;
    }

    private static boolean deep(Location from, double yaw) {
        double x = -Math.sin(Math.toRadians(yaw));
        double z = Math.cos(Math.toRadians(yaw));
        for (int far = 12; far <= AWAY + 8; far += 8) {
            for (int side = -20; side <= 20; side += 10) {
                double atX = from.getX() + x * far - z * side;
                double atZ = from.getZ() + z * far + x * side;
                if (Sea.floor((int) Math.floor(atX), (int) Math.floor(atZ)) > Sea.LEVEL - 6) {
                    return false;
                }
            }
        }
        return true;
    }

    private Location at(double forth, double aside) {
        Location at = raft.clone()
                .add(ahead.clone().multiply(forth))
                .add(right.clone().multiply(aside));
        at.setY(Vessel.WATER);
        return at;
    }

    /** Whether it has shown itself: it is in the water again. */
    boolean shown() {
        return down;
    }

    /** One tick; false when nothing of it is left. */
    boolean tick() {
        age++;
        splashes.removeIf(splash -> !splash.tick());
        if (age >= COMES && age < GONE + 6) {
            glides();
        } else if (age == GONE + 6) {
            beast.remove();
            beast = null;
        } else if (age >= LEAPS && age <= LEAPS + FLIES) {
            leaps((age - LEAPS) / (double) FLIES);
        } else if (age == LEAPS + FLIES + 1) {
            beast.remove();
            beast = null;
        }
        if (beast != null) {
            beast.tick();
        }
        angler();
        eyes();
        return cinema.tick() || age < BACK;
    }

    /** The angler looks down at the shadow, and nearly falls over when it leaps. */
    private void angler() {
        if (twin == null) {
            return;
        }
        double way = (age - COMES) * PACE - FROM;
        if (age < LEAPS) {
            twin.stance().take(new Stance.Pose(way > -14 ? 22 : 8, 0, 0, 1.6, 1.4, 9, 0, 40, 26, 1, 14));
        } else {
            twin.stance().take(new Stance.Pose(-16, 0, 0, 2.6, -2, 12, 0, 62, 30, 1, -18));
        }
        if (age == LEAPS + 8) {
            twin.stance().jolt(-14, 0, -18, 26);
        }
        Vector sway = footing.now().get().subtract(footing.feet().toVector());
        twin.tick(age, at(12, 0), sway, false);
        if (age == BACK + RETURNS - 10) {
            twin.remove();
            twin = null;
        }
    }

    /** They leave the head, look after the shadow, and up when it leaps. */
    private void eyes() {
        if (age == 1) {
            cinema.look(place(0), 34);
        } else if (age == BACK) {
            cinema.back(RETURNS);
        } else if (age > 36 && age < BACK) {
            double up = Math.clamp((age - GONE + 10) / 30.0, 0, 1);
            Location now = place(up * up * (3 - 2 * up));
            if (shakes > 0.02) {
                now.setPitch(now.getPitch() + (float) (shakes * Math.sin(age * 2.3)));
                now.setYaw(now.getYaw() + (float) (shakes * Math.sin(age * 1.7)));
                shakes *= 0.9;
            }
            cinema.look(now, 1);
        }
    }

    /** @param up from 0 for a look at the shadow to 1 for one at the leap */
    private Location place(double up) {
        Location from = at(-BEHIND, BESIDE);
        from.setY(Vessel.WATER + OVER - up);
        Location to = at(16, -1);
        to.setY(Vessel.WATER + 1 + up * 5);
        return Cinema.eyes(from, to.toVector());
    }

    private void glides() {
        double way = (age - COMES) * PACE - FROM;
        Location now = at(way, 0);
        if (beast == null) {
            beast = new StormBeast(
                    game,
                    player,
                    now.getX(),
                    Beast.SURFACE - 2,
                    now.getZ(),
                    heading,
                    GiantBody.Look.SHADOW,
                    false,
                    StormBeast.SIZE);
        }
        beast.put(now.getX(), Beast.SURFACE - 2, now.getZ(), heading, 0);
        double near = Math.clamp(1 - Math.abs(way) / 40, 0.05, 1);
        int pause = (int) (26 - 14 * near);
        if ((age - COMES) % pause == 0) {
            Sounds.deep(player, near);
        }
        if (age % 3 == 0) {
            now.setY(Vessel.WATER + 0.1);
            player.spawnParticle(Particle.BUBBLE_POP, now, 4, 5, 0.02, 5, 0.02);
        }
        if (Math.abs(way) < PACE / 2) {
            // It lifts the raft a little when it is right under it.
            Sounds.blow(world, raft, 12);
        }
    }

    private void leaps(double part) {
        if (beast == null) {
            Location from = at(AWAY, BESIDE - WIDE / 2);
            beast = new StormBeast(
                    game,
                    player,
                    from.getX(),
                    Vessel.WATER - 16,
                    from.getZ(),
                    Math.atan2(right.getX(), right.getZ()),
                    GiantBody.Look.BRIGHT,
                    false,
                    StormBeast.SIZE);
        }
        double eased = Math.clamp(part + 0.45 * Math.sin(Math.PI * 2 * part) / (Math.PI * 2), 0, 1);
        double low = Vessel.WATER - beast.top() - 3;
        double high = Vessel.WATER + HIGHEST - low;
        double y = low + high * 4 * eased * (1 - eased);
        double steep = Math.atan2(high * 4 * (1 - 2 * eased), WIDE) * 0.8;
        double top = Math.sin(Math.PI * eased);
        Location now = at(AWAY, BESIDE + (eased - 0.5) * WIDE);
        double across = Math.atan2(right.getX(), right.getZ());
        beast.put(now.getX(), y, now.getZ(), across, steep);
        beast.bend(across, steep, top * -0.3, top * 0.6, 1);
        beast.effort(1.4);
        if (!out && y > Vessel.WATER - 6) {
            out = true;
            splash(at(AWAY, BESIDE - WIDE / 2 + 6), 4.5, 12, 70);
            Sounds.leap(world, now, 34);
        }
        if (out && !down && eased > 0.5 && y < Vessel.WATER + 6) {
            down = true;
            shakes = 1.6;
            splash(at(AWAY, BESIDE + WIDE / 2 - 3), 5.5, 15, 110);
            Sounds.crash(world, now, 34);
            // The wave reaches the raft.
            game.boats()
                    .steered(player)
                    .ifPresent(vessel -> vessel.hull.nudge(-ahead.getX() * 0.16, -ahead.getZ() * 0.16));
        }
        if (y > Vessel.WATER && age % 2 == 0) {
            beast.drips();
        }
    }

    private void splash(Location at, double wide, double high, int many) {
        splashes.add(new StormSplash(game, player, at, wide, high, many, 13));
    }

    void remove() {
        cinema.remove();
        if (twin != null) {
            twin.remove();
            twin = null;
        }
        splashes.forEach(StormSplash::remove);
        splashes.clear();
        if (beast != null) {
            beast.remove();
            beast = null;
        }
    }
}
