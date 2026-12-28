package pl.mchosting.server.lowisko;

import java.util.SplittableRandom;
import java.util.function.Supplier;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A player has fed an animal: the fish flies to it, it eats, is glad and leaps to its place on the boat, or into the arms of
 * somebody on foot. All of it belongs to the player already; this only shows it.
 */
final class Treat {

    /** Ticks in which the fish flies, in which it is eaten bite by bite, in which the animal jumps for joy and in which it leaps. */
    static final int FLIES = 14;

    static final int EATS = 32;
    static final int GLAD = 2 * Poise.JUMP;
    static final int LEAPS = 18;

    /** Ticks after the leap in which the same animal appears on the boat. */
    private static final int STAYS = 3;

    /** Whoever has it closer to their eyes sees no hearts. */
    private static final double CLOSE = 2.6;

    private static final int BITE = 8;
    private static final int BEAT = 2;
    private static final int GLIDE = 3;

    /** How big the fish is beside the animal that eats it. */
    private static final float FISH = 0.48f;

    /**
     * Where it leaps to.
     *
     * @param at the ground under its paws; it looks where this looks
     * @param size how big it is there, see {@link AnimalBody#pose}
     */
    record Goal(Location at, float size) {}

    private final LowiskoPlugin game;
    private final Player player;
    private final Animal animal;
    private final StrayShow show;
    private final Supplier<Goal> goal;
    private final Runnable leaves;
    private final Runnable lands;
    private final Poise poise = new Poise(new SplittableRandom(), 1);
    private final Location hand;
    private final float size;
    private ItemDisplay fish;
    private AnimalBody body;
    private Location from;
    private double turn;
    private int age;
    private boolean landed;

    /**
     * @param show the animal where it has waited
     * @param goal its place on the boat, or the arms of the player, wherever that is by now
     * @param leaves told when it is no longer where it has waited
     * @param lands told when it is there
     */
    Treat(
            LowiskoPlugin game,
            Player player,
            Animal animal,
            Catch given,
            StrayShow show,
            Supplier<Goal> goal,
            Runnable leaves,
            Runnable lands) {
        this.game = game;
        this.player = player;
        this.animal = animal;
        this.show = show;
        this.goal = goal;
        this.leaves = leaves;
        this.lands = lands;
        this.size = FISH * StrayShow.size(animal);
        this.hand = hand(player);
        hand.setYaw(0);
        hand.setPitch(0);
        ItemStack item = ItemStack.of(Material.COD);
        if (game.getServer().isResourcePackRequired()) {
            Species.of(given.species())
                    .ifPresent(species -> item.editMeta(meta -> meta.setItemModel(new NamespacedKey(
                            "mchosting", Version.of(given.mutation()).icon(species, false)))));
        }
        this.fish = hand.getWorld().spawn(hand, ItemDisplay.class, display -> {
            display.setPersistent(false);
            display.setItemStack(item);
            display.setBrightness(new Display.Brightness(12, 15));
            display.setTeleportDuration(GLIDE);
            display.setInterpolationDuration(GLIDE);
            display.setTransformation(lies(0, 0));
        });
        hand.getWorld().playSound(hand, Sound.ENTITY_FISHING_BOBBER_RETRIEVE, SoundCategory.PLAYERS, 0.6f, 1.2f);
        show.faces(hand);
    }

    /** Beside the view, so that the fish does not fly through it. */
    private static Location hand(Player player) {
        Location eye = player.getEyeLocation();
        double yaw = Math.toRadians(eye.getYaw());
        return eye.add(eye.getDirection().multiply(0.8)).add(-0.45 * Math.cos(yaw), -0.5, -0.45 * Math.sin(yaw));
    }

    boolean of(Player other) {
        return player.equals(other);
    }

    /** False when it is over. */
    boolean tick() {
        age++;
        World world = hand.getWorld();
        if (!player.isOnline() || player.getWorld() != world || body == null && !show.whole()) {
            remove();
            return false;
        }
        if (age <= FLIES + EATS) {
            eat(world);
        }
        int glad = FLIES + EATS + GLAD;
        if (age == glad) {
            starts();
        } else if (age > glad && age <= glad + LEAPS && age % BEAT == 0) {
            leap((age - glad) / (double) LEAPS);
        }
        if (age == glad + LEAPS) {
            land();
        }
        if (age >= glad + LEAPS + STAYS) {
            remove();
            return false;
        }
        return true;
    }

    private void eat(World world) {
        if (age < FLIES) {
            if (age % BEAT == 0) {
                double part = age / (double) FLIES;
                Location mouth = show.mouth();
                fish.teleport(hand.clone()
                        .add(mouth.clone().subtract(hand).toVector().multiply(part))
                        .add(0, 4 * (0.1 + 0.08 * hand.distance(mouth)) * part * (1 - part), 0));
                fish.setInterpolationDelay(0);
                fish.setTransformation(lies(age, size * (float) Math.min(1, 0.25 + part)));
            }
            return;
        }
        int eaten = age - FLIES;
        if (eaten % BITE == 0 && eaten < EATS) {
            Location mouth = show.mouth();
            fish.teleport(mouth);
            fish.setInterpolationDelay(0);
            fish.setTransformation(lies(FLIES, size * (1 - eaten / (float) EATS)));
            show.chews(eaten / BITE % 2 == 0);
            Sounds.eats(mouth, animal);
            world.spawnParticle(Particle.CRIT, mouth, 4, 0.12, 0.08, 0.12, 0.05);
        } else if (eaten == EATS) {
            fish.remove();
            show.cheer(GLAD / Poise.JUMP);
            Sounds.calls(show.middle(), animal, 1);
            world.spawnParticle(Particle.HEART, show.head().add(0, 0.2, 0), 5, 0.4, 0.25, 0.4, 0);
        }
    }

    private static Transformation lies(int flown, float size) {
        return new Transformation(
                new Vector3f(),
                new Quaternionf().rotateY(flown * 0.25f).rotateZ(flown * 0.35f),
                new Vector3f(Math.max(0.05f, size)),
                new Quaternionf());
    }

    /** From here on it is an animal of its own; on an island others still see the one that waits. */
    private void starts() {
        from = show.paws();
        turn = show.turn();
        body = new AnimalBody(game, from, animal, display -> {
            display.setVisibleByDefault(animal.rare());
            display.setBrightness(new Display.Brightness(12, 15));
            display.setTeleportDuration(GLIDE);
            display.setInterpolationDuration(GLIDE);
        });
        body.displays().forEach(display -> player.showEntity(game, display));
        leap(0);
        Sounds.leaps(from);
        leaves.run();
    }

    private void leap(double part) {
        Goal there = goal.get();
        Location at = from.clone();
        double way = from.distance(there.at);
        at.add(there.at.clone().subtract(from).toVector().multiply(part));
        at.add(0, 4 * (0.7 + 0.12 * way) * part * (1 - part), 0);
        double ahead = Math.atan2(there.at.getX() - from.getX(), there.at.getZ() - from.getZ());
        double end = -Math.toRadians(there.at.getYaw());
        // First it looks where it leaps, and in the end where it will look from its place.
        double now = part < 0.6 ? towards(turn, ahead, part / 0.3) : towards(ahead, end, (part - 0.6) / 0.4);
        at.setYaw(0);
        at.setPitch(0);
        body.displays().forEach(display -> display.teleport(at));
        float size = (float) (StrayShow.size(animal) + (there.size - StrayShow.size(animal)) * part);
        body.pose(new Vector3f(), new Quaternionf().rotateY((float) now), size, poise.step(BEAT));
    }

    private static double towards(double from, double to, double part) {
        return from + Math.IEEEremainder(to - from, Math.PI * 2) * Math.clamp(part, 0, 1);
    }

    private void land() {
        landed = true;
        Location at = goal.get().at;
        Sounds.lands(at);
        Location above = at.clone().add(0, 0.9, 0);
        at.getWorld().getPlayers().stream()
                .filter(one -> animal.rare() || one.equals(player))
                // Right before the eyes a heart is as big as the screen.
                .filter(one -> one.getEyeLocation().distance(above) > CLOSE)
                .forEach(one -> one.spawnParticle(Particle.HEART, above, 4, 0.35, 0.2, 0.35, 0));
        lands.run();
    }

    /** Takes away what is shown. If it is not over yet, the animal is at its place at once. */
    void remove() {
        fish.remove();
        if (body == null) {
            leaves.run();
        } else {
            body.remove();
        }
        if (!landed) {
            landed = true;
            lands.run();
        }
    }
}
