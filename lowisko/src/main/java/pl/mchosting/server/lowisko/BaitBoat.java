package pl.mchosting.server.lowisko;

import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** The small boat with groundbait in the world; its way is a {@link Dinghy}. */
final class BaitBoat implements Groundbaits.Flight {

    private static final int GLIDE = 2;

    /** For the players' games: the next one can go when this one is back. */
    private static final int ROUND = 140;

    private final LowiskoPlugin game;
    private final Player player;
    private final Groundbait kind;
    private final Aim.Spot middle;
    private final Dinghy dinghy;
    private final ItemDisplay boat;
    private final World world;
    private Dinghy.Phase before = Dinghy.Phase.OUT;
    private int age;

    BaitBoat(LowiskoPlugin game, Player player, Groundbait kind, Aim.Spot start, Aim.Spot middle) {
        this.game = game;
        this.player = player;
        this.kind = kind;
        this.middle = middle;
        world = player.getWorld();
        dinghy = new Dinghy(start, middle, Thrower.LODKA.radius);
        boat = world.spawn(at(), ItemDisplay.class, display -> {
            display.setPersistent(false);
            display.setItemStack(Vessel.item(game, "rzut_lodka"));
            display.setTeleportDuration(GLIDE);
            display.setInterpolationDuration(GLIDE);
            display.setViewRange(1.6f);
            display.setBrightness(new Display.Brightness(10, 15));
            display.setTransformation(lies());
        });
        Sounds.toss(player, Thrower.LODKA);
        world.spawnParticle(Particle.SPLASH, at(), 30, 0.4, 0.1, 0.4, 0.1);
    }

    @Override
    public int takes() {
        double out = Math.hypot(dinghy.x() - middle.x(), dinghy.z() - middle.z());
        return ROUND + (int) (2 * out / Dinghy.SPEED);
    }

    private Location at() {
        return new Location(world, dinghy.x(), Vessel.WATER + 0.02 * Math.sin(age * 0.21), dinghy.z());
    }

    private Transformation lies() {
        return new Transformation(
                new Vector3f(),
                new Quaternionf()
                        .rotateY((float) -Math.toRadians(dinghy.yaw()))
                        .rotateX(-0.06f)
                        .rotateZ((float) (0.07 * Math.sin(age * 0.17))),
                new Vector3f(1),
                new Quaternionf());
    }

    @Override
    public boolean tick() {
        age++;
        Dinghy.Phase phase = dinghy.tick(player.getX(), player.getZ());
        if (boat.isDead() || phase == Dinghy.Phase.GONE) {
            world.spawnParticle(Particle.SPLASH, at(), 24, 0.4, 0.1, 0.4, 0.1);
            remove();
            if (before == Dinghy.Phase.OUT) {
                // Its part of the sea was forgotten on the way; what it carried must not be lost.
                arrive();
            }
            return false;
        }
        boat.teleport(at());
        boat.setInterpolationDelay(0);
        boat.setTransformation(lies());
        Sounds.motor(at(), age);
        if (age % 2 == 0) {
            Location wake = at();
            double angle = Math.toRadians(dinghy.yaw());
            wake.add(Math.sin(angle) * 0.7, 0.05, -Math.cos(angle) * 0.7);
            world.spawnParticle(Particle.FISHING, wake, 2, 0.12, 0, 0.12, 0.01);
        }
        if (phase == Dinghy.Phase.SPREADS) {
            if (before == Dinghy.Phase.OUT) {
                arrive();
            }
            spread();
        }
        before = phase;
        return true;
    }

    private void arrive() {
        before = Dinghy.Phase.SPREADS;
        game.groundbaits().land(player.getUniqueId(), kind, Thrower.LODKA, middle.x(), middle.z());
    }

    /** It throws groundbait to both sides. */
    private void spread() {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Location from = at().add(0, 0.7, 0);
        Particle.DustOptions crumbs = new Particle.DustOptions(Color.fromRGB(kind.colour), 1.1f);
        double away = Thrower.LODKA.radius * Math.sqrt(random.nextDouble());
        double angle = random.nextDouble() * 2 * Math.PI;
        Location falls = new Location(
                world, middle.x() + Math.sin(angle) * away, Vessel.WATER + 0.1, middle.z() + Math.cos(angle) * away);
        world.spawnParticle(Particle.DUST, from, 4, 0.35, 0.25, 0.35, 0, crumbs);
        world.spawnParticle(Particle.DUST, falls, 5, 0.5, 0.05, 0.5, 0, crumbs);
        world.spawnParticle(Particle.SPLASH, falls, 5, 0.4, 0.05, 0.4, 0.02);
        if (age % 6 == 0) {
            Sounds.sprinkle(from);
        }
    }

    @Override
    public void remove() {
        boat.remove();
    }
}
