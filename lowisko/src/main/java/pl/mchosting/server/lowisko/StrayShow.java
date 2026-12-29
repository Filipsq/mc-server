package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;
import java.util.stream.Stream;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Shows a {@link Stray}: an animal that sits on its island, or one that drifts on something that floats. It turns to whoever
 * comes near and calls every now and then.
 */
final class StrayShow {

    /** Ticks between two poses, and in which the games of the players go on to the next one. */
    private static final int BEAT = 2;

    private static final int GLIDE = 3;

    /** Ticks between two looks at who is near. */
    private static final int LOOK = 10;

    /** From so far away it looks at somebody, in blocks. */
    private static final double SEES = 18;

    /** Radians that it turns its head before it rather turns around. */
    private static final double NECK = Math.toRadians(Poise.WIDE * 0.75);

    /** Radians that it turns in a beat. */
    private static final double SPIN = 0.32;

    /** Ticks between two calls at least; up to twice as long. */
    private static final int CALLS = 110;

    /** How far away it is seen, as a part of the usual 64 blocks. */
    private static final float SIGHT = 2.5f;

    /** How far it drifts to every side of its place, and how fast a boat that comes too near pushes it on, in blocks. */
    private static final double DRIFTS = 2.2;

    private static final double PUSH = 0.07;

    /** Blocks between a hull and the middle of what it drifts on. */
    private static final double ROOM = 1.5;

    /** Ticks in which the float goes down when nobody sits on it any more. */
    private static final int SINKS = 36;

    private final LowiskoPlugin game;
    private final World world;
    private final Animal animal;
    private final float size;

    /** From the ground or the water to its paws. */
    private final float seat;

    private final AnimalBody body;

    /** What it drifts on; null on an island. */
    private final ItemDisplay raft;

    private final Interaction box;
    private final Poise poise;

    private double x;
    private double y;
    private double z;
    private final double homeX;
    private final double homeZ;
    private double pushedX;
    private double pushedZ;

    /** Which way it sits, and which way it wants to sit; in radians, see {@link AnimalBody#pose}. */
    private double turn = ThreadLocalRandom.current().nextDouble() * Math.PI * 2;

    private double wish = turn;
    private int ticks = ThreadLocalRandom.current().nextInt(1000);
    private int calls = CALLS / 2;

    /** Ticks since it has left its float; -1 as long as it is here. */
    private int left = -1;

    StrayShow(LowiskoPlugin game, World world, Stray stray) {
        this.game = game;
        this.world = world;
        this.animal = stray.animal;
        this.poise = new Poise(ThreadLocalRandom.current(), 1, Habit.of(animal));
        this.size = size(animal);
        this.homeX = stray.x;
        this.homeZ = stray.z;
        this.x = stray.x;
        this.y = stray.y;
        this.z = stray.z;
        this.body = new AnimalBody(game, at(), animal, StrayShow::dress);
        if (animal.rare()) {
            AnimalBody.Drift drift = AnimalBody.drift(animal);
            this.seat = drift.seat() * size;
            this.raft = world.spawn(at(), ItemDisplay.class, display -> {
                display.setPersistent(false);
                display.setItemStack(Vessel.item(game, drift.model()));
                dress(display);
            });
        } else {
            this.seat = 0;
            this.raft = null;
        }
        this.box = world.spawn(at(), Interaction.class, made -> {
            made.setPersistent(false);
            made.setInteractionWidth(1.4f * size);
            made.setInteractionHeight(seat + AnimalBody.tall(animal) * size + 0.25f);
            made.setResponsive(true);
        });
        pose();
    }

    /** What one has to find is bigger than what one has on board. */
    static float size(Animal animal) {
        return animal.rare() ? 1.35f : 1.1f;
    }

    private static void dress(ItemDisplay display) {
        display.setTeleportDuration(GLIDE);
        display.setInterpolationDuration(GLIDE);
        display.setViewRange(SIGHT);
        // Nothing of it is black at night; somebody has to find it.
        display.setBrightness(new Display.Brightness(12, 15));
    }

    private Location at() {
        return new Location(world, x, y, z);
    }

    /** Where its paws are. */
    Location paws() {
        return new Location(world, x, y + seat, z);
    }

    /** The middle of it, which one has to look at. */
    Location middle() {
        return paws().add(0, AnimalBody.tall(animal) * size / 2, 0);
    }

    /** The top of its head. */
    Location head() {
        return paws().add(0, AnimalBody.tall(animal) * size, 0);
    }

    /** In front of its mouth. */
    Location mouth() {
        return paws().add(
                        Math.sin(turn) * 0.45 * size,
                        AnimalBody.tall(animal) * size * 0.55,
                        Math.cos(turn) * 0.45 * size);
    }

    double turn() {
        return turn;
    }

    private Stream<Entity> all() {
        return Stream.concat(body.displays().stream(), Stream.of(box, raft)).filter(Objects::nonNull);
    }

    /** Whether nothing of it went away with the land around. */
    boolean whole() {
        return all().noneMatch(Entity::isDead);
    }

    boolean isBox(Entity entity) {
        return box.equals(entity);
    }

    /** It has gone along with this player; for others it is still here. */
    void hide(Player player) {
        all().forEach(entity -> player.hideEntity(game, entity));
    }

    /** It is glad and jumps. */
    void cheer(int jumps) {
        poise.cheer(jumps);
    }

    /** It looks down at its fish. */
    void chews(boolean down) {
        poise.watch(0, down ? -28 : 6);
    }

    /** It turns to a place at once. */
    void faces(Location place) {
        wish = Math.atan2(place.getX() - x, place.getZ() - z);
    }

    /** Somebody took it along: only the float is left, and it goes down. */
    void leaves() {
        left = 0;
        body.remove();
        box.remove();
    }

    /**
     * @param near players it can look at
     * @param reads whether one of them sees its cloud
     * @return false if nothing of it is left
     */
    boolean tick(Collection<Player> near, Predicate<Player> reads) {
        ticks++;
        if (left >= 0) {
            return sink();
        }
        if (ticks % LOOK == 0) {
            look(near);
        }
        if (--calls <= 0) {
            calls = CALLS + ThreadLocalRandom.current().nextInt(CALLS);
            Sounds.calls(middle(), animal, animal.rare() ? 2 : 1.4f);
        }
        if (ticks % BEAT == 0) {
            if (raft != null) {
                drift();
            }
            double way = Math.IEEEremainder(wish - turn, Math.PI * 2);
            turn += Math.clamp(way, -SPIN, SPIN);
            pose();
        }
        if (raft == null ? ticks % 50 == 0 : ticks % 5 == 0) {
            // Nothing floats before the cloud of somebody who reads what it wants.
            glitter(near.stream().filter(reads.negate()).toList());
        }
        return true;
    }

    private boolean sink() {
        left++;
        if (raft == null || left > SINKS || raft.isDead()) {
            remove();
            return false;
        }
        if (left % BEAT == 0) {
            y = Vessel.WATER - 1.8 * Math.pow(left / (double) SINKS, 2);
            raft.teleport(at());
            world.spawnParticle(Particle.BUBBLE_POP, x, Vessel.WATER + 0.05, z, 3, 0.4, 0.02, 0.4, 0.02);
        }
        return true;
    }

    /** It turns to the nearest one, with the head alone if that is enough. */
    private void look(Collection<Player> near) {
        near.stream()
                .filter(player -> player.getLocation().distanceSquared(at()) < SEES * SEES)
                .min(Comparator.comparingDouble(player -> player.getLocation().distanceSquared(at())))
                .ifPresent(player -> {
                    Location eyes = player.getEyeLocation();
                    double wayX = eyes.getX() - x;
                    double wayZ = eyes.getZ() - z;
                    double side = Math.IEEEremainder(Math.atan2(wayX, wayZ) - turn, Math.PI * 2);
                    if (Math.abs(side) > NECK) {
                        wish = turn + side;
                        side = 0;
                        poise.cheer(1);
                    }
                    double up = Math.atan2(eyes.getY() - head().getY(), Math.hypot(wayX, wayZ));
                    poise.watch(Math.toDegrees(side), Math.toDegrees(up));
                });
    }

    /** It goes a little to and fro on the waves, and out of the way of every boat. */
    private void drift() {
        for (Vessel vessel : game.boats().afloat()) {
            Hull hull = vessel.hull;
            if (!vessel.dive.down() && hull.over(x, z, ROOM)) {
                double wayX = x - hull.x();
                double wayZ = z - hull.z();
                double way = Math.max(0.1, Math.hypot(wayX, wayZ));
                pushedX += wayX / way * PUSH * BEAT;
                pushedZ += wayZ / way * PUSH * BEAT;
            }
        }
        x = homeX + pushedX + DRIFTS * Math.sin(ticks * 0.0045);
        z = homeZ + pushedZ + DRIFTS * Math.sin(ticks * 0.0037 + 1);
        y = Vessel.WATER + 0.05 * Math.sin(ticks * 0.071) + 0.03 * Math.sin(ticks * 0.113 + 2);
        all().forEach(entity -> entity.teleport(at()));
    }

    private void pose() {
        Quaternionf rocks = new Quaternionf();
        if (raft != null) {
            rocks.rotateX((float) (0.06 * Math.sin(ticks * 0.053)))
                    .rotateZ((float) (0.075 * Math.sin(ticks * 0.061 + 1)));
            raft.setInterpolationDelay(0);
            raft.setTransformation(new Transformation(
                    new Vector3f(),
                    new Quaternionf(rocks).rotateY((float) (0.4 * Math.sin(ticks * 0.006))),
                    new Vector3f(size),
                    new Quaternionf()));
        }
        body.pose(
                rocks.transform(new Vector3f(0, seat, 0)),
                new Quaternionf(rocks).rotateY((float) turn),
                size,
                poise.step(BEAT));
    }

    /** One of the sea sends up sparks that can be seen from far away, one on an island hums a little. */
    private void glitter(Collection<Player> watchers) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Location head = head();
        if (raft == null) {
            watchers.forEach(player -> player.spawnParticle(
                    Particle.NOTE, head.getX(), head.getY() + 0.3, head.getZ(), 1, 0.2, 0.05, 0.2, 1));
            return;
        }
        double x = head.getX() + random.nextDouble() - 0.5;
        double y = head.getY() + random.nextDouble() * 7;
        double z = head.getZ() + random.nextDouble() - 0.5;
        watchers.forEach(player -> player.spawnParticle(Particle.END_ROD, x, y, z, 1, 0, 0, 0, 0.01, null, true));
    }

    void remove() {
        List<Entity> gone = new ArrayList<>(all().toList());
        gone.forEach(Entity::remove);
    }
}
