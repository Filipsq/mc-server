package pl.mchosting.server.lowisko;

import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A fish that flies from the hand of its player into the mouth of the little Lewiatan and is eaten there. */
final class CalfTreat {

    /** Ticks until it is in the mouth, how long it is eaten, and from one bite to the next. */
    static final int FLIES = 14;

    private static final int EATS = 32;
    private static final int BITE = 8;
    private static final int BEAT = 2;
    private static final float LARGE = 0.95f;

    private final Player player;
    private final CalfFriend calf;
    private final Location hand;
    private final ItemDisplay fish;
    private int age;

    CalfTreat(LowiskoPlugin game, Player player, CalfFriend calf, Catch given) {
        this.player = player;
        this.calf = calf;
        this.hand = hand(player);
        ItemStack item = ItemStack.of(Material.COD);
        Optional<Species> kind = Species.of(given.species());
        if (player.hasResourcePack()) {
            kind.ifPresent(species -> item.editMeta(meta -> meta.setItemModel(
                    new NamespacedKey("mchosting", Version.of(given.mutation()).icon(species, false)))));
        }
        this.fish = hand.getWorld().spawn(hand, ItemDisplay.class, display -> {
            display.setPersistent(false);
            display.setVisibleByDefault(false);
            display.setItemStack(item);
            display.setBrightness(new Display.Brightness(15, 15));
            display.setTeleportDuration(BEAT);
            display.setInterpolationDuration(BEAT);
            display.setTransformation(lies(0, LARGE * 0.3f));
        });
        player.showEntity(game, fish);
        player.playSound(player, Sound.ENTITY_FISHING_BOBBER_RETRIEVE, 0.6f, 1.2f);
    }

    /** Beside the view, so that the fish does not fly through it. */
    private static Location hand(Player player) {
        Location eye = player.getEyeLocation();
        double yaw = Math.toRadians(eye.getYaw());
        Location hand = eye.add(eye.getDirection().multiply(1.5)).add(-0.8 * Math.cos(yaw), -0.7, -0.8 * Math.sin(yaw));
        hand.setYaw(0);
        hand.setPitch(0);
        return hand;
    }

    private Location mouth() {
        CalfSwim swim = calf.swim;
        // Before its nose and below its eyes: they are what one looks at.
        Vector out = player.getEyeLocation().toVector().subtract(new Vector(swim.headX(), swim.headY(), swim.headZ()));
        out.normalize().multiply(0.95);
        return new Location(
                hand.getWorld(),
                swim.headX() + out.getX(),
                swim.headY() + out.getY() - 0.45,
                swim.headZ() + out.getZ());
    }

    /** False when nothing is left of it. */
    boolean tick() {
        age++;
        if (age < FLIES) {
            if (age % BEAT == 0) {
                double part = age / (double) FLIES;
                Location mouth = mouth();
                fish.teleport(hand.clone()
                        .add(mouth.clone().subtract(hand).toVector().multiply(part))
                        .add(0, 4 * (0.3 + 0.12 * hand.distance(mouth)) * part * (1 - part), 0));
                turn(lies(age, LARGE * (float) Math.min(1, 0.3 + part)));
                player.spawnParticle(Particle.FALLING_WATER, fish.getLocation(), 2, 0.1, 0.1, 0.1, 0);
            }
            return true;
        }
        int eaten = age - FLIES;
        Location mouth = mouth();
        if (eaten % BITE == 0 && eaten < EATS) {
            fish.teleport(mouth);
            turn(lies(FLIES, LARGE * (1 - eaten / (float) EATS)));
            calf.plays(Sound.ENTITY_GENERIC_EAT, 0.9f, 1.35f);
            player.spawnParticle(Particle.CRIT, mouth.add(0, 0.2, 0), 7, 0.2, 0.12, 0.2, 0.08);
        } else if (eaten >= EATS) {
            remove();
            // Beside its head, not before what it says.
            Vector aside =
                    new Vector(calf.swim.headX() - player.getX(), 0, calf.swim.headZ() - player.getZ()).normalize();
            for (int side = -1; side <= 1; side += 2) {
                Location at = mouth().add(-aside.getZ() * 1.3 * side, 0.5, aside.getX() * 1.3 * side);
                player.spawnParticle(Particle.HEART, at, 3, 0.25, 0.35, 0.25, 0);
            }
            return false;
        }
        return true;
    }

    private void turn(Transformation pose) {
        fish.setInterpolationDelay(0);
        fish.setTransformation(pose);
    }

    private static Transformation lies(int flown, float size) {
        return new Transformation(
                new Vector3f(),
                new Quaternionf().rotateY(flown * 0.25f).rotateZ(flown * 0.35f),
                new Vector3f(Math.max(0.05f, size)),
                new Quaternionf());
    }

    void remove() {
        fish.remove();
    }
}
