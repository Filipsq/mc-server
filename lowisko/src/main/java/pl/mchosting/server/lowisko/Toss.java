package pl.mchosting.server.lowisko;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A handful, a ball or a rocket with groundbait on its way through the air. */
final class Toss implements Groundbaits.Flight {

    private static final float BALL = 0.55f;
    private static final float ROCKET = 0.9f;

    /** Ticks in which the games of the players follow it. */
    private static final int GLIDE = 2;

    private final LowiskoPlugin game;
    private final Player player;
    private final Groundbait kind;
    private final Thrower thrower;
    private final Location from;
    private final Location to;
    private final double high;
    private final int takes;
    private final ItemDisplay ball;
    private int age;

    Toss(LowiskoPlugin game, Player player, Groundbait kind, Thrower thrower, Aim.Spot spot) {
        this.game = game;
        this.player = player;
        this.kind = kind;
        this.thrower = thrower;
        Location eye = player.getEyeLocation();
        World world = eye.getWorld();
        from = eye.clone().add(eye.getDirection().multiply(0.7)).subtract(0, 0.25, 0);
        from.setYaw(0);
        from.setPitch(0);
        to = new Location(world, spot.x(), Vessel.WATER, spot.z());
        double far = Math.hypot(to.getX() - from.getX(), to.getZ() - from.getZ());
        high = switch (thrower) {
            case REKA -> 0.8 + 0.14 * far;
            case PROCA -> 0.5 + 0.08 * far;
            case RAKIETA, LODKA -> 2 + 0.2 * far;
        };
        takes = (int) Math.round(
                switch (thrower) {
                    case REKA -> 9 + 0.9 * far;
                    case PROCA -> 6 + 0.55 * far;
                    case RAKIETA, LODKA -> 12 + 0.6 * far;
                });
        ball = world.spawn(from, ItemDisplay.class, display -> {
            display.setPersistent(false);
            display.setItemStack(
                    rocket()
                            ? Vessel.item(game, "rzut_rakieta")
                            : game.groundbaits().plain(kind));
            display.setTeleportDuration(GLIDE);
            display.setInterpolationDuration(GLIDE);
            display.setTransformation(lies());
        });
        Sounds.toss(player, thrower);
    }

    private boolean rocket() {
        return thrower == Thrower.RAKIETA;
    }

    @Override
    public int takes() {
        return takes;
    }

    /** Where it is after a part of its way. */
    private Location at(double part) {
        return from.clone()
                .add(
                        (to.getX() - from.getX()) * part,
                        (to.getY() - from.getY()) * part + 4 * high * part * (1 - part),
                        (to.getZ() - from.getZ()) * part);
    }

    /** A ball rolls over and over, a rocket points where it flies. */
    private Transformation lies() {
        Quaternionf turn;
        if (rocket()) {
            double part = (double) age / takes;
            Vector3f way = at(part + 0.02).subtract(at(part)).toVector().toVector3f();
            turn = new Quaternionf()
                    .rotateY((float) Math.atan2(way.x, way.z))
                    .rotateX((float) -Math.atan2(way.y, Math.hypot(way.x, way.z)))
                    .rotateZ(age * 0.35f);
        } else {
            turn = new Quaternionf().rotateY(age * 0.3f).rotateX(age * 0.55f);
        }
        return new Transformation(new Vector3f(), turn, new Vector3f(rocket() ? ROCKET : BALL), new Quaternionf());
    }

    @Override
    public boolean tick() {
        age++;
        if (ball.isDead() || age > takes) {
            remove();
            if (age > takes) {
                splash();
                game.groundbaits().land(player.getUniqueId(), kind, thrower, to.getX(), to.getZ());
            }
            return false;
        }
        Location now = at((double) age / takes);
        ball.teleport(now);
        ball.setInterpolationDelay(0);
        ball.setTransformation(lies());
        if (rocket()) {
            now.getWorld().spawnParticle(Particle.FIREWORK, now, 2, 0.05, 0.05, 0.05, 0.01);
            now.getWorld().spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, now, 1, 0.05, 0.05, 0.05, 0.002);
        } else if (age % 2 == 0) {
            now.getWorld().spawnParticle(Particle.DUST, now, 1, 0.08, 0.08, 0.08, 0, crumbs(0.8f));
        }
        return true;
    }

    private Particle.DustOptions crumbs(float size) {
        return new Particle.DustOptions(Color.fromRGB(kind.colour), size);
    }

    private void splash() {
        World world = to.getWorld();
        Location over = to.clone().add(0, 0.15, 0);
        double wide = thrower.radius * 0.45;
        world.spawnParticle(Particle.SPLASH, over, 50, 0.5, 0.1, 0.5, 0.1);
        world.spawnParticle(Particle.DUST, over, 40, wide, 0.12, wide, 0, crumbs(1.3f));
        if (rocket()) {
            world.spawnParticle(Particle.FIREWORK, over.add(0, 0.6, 0), 60, 0.4, 0.2, 0.4, 0.22);
        }
        Sounds.spread(to, thrower);
    }

    @Override
    public void remove() {
        ball.remove();
    }
}
