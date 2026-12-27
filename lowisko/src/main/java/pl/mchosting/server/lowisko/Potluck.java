package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Fish fly one after another from a player over the counter into the pot of the cook; then it steams and he has a taste. */
final class Potluck {

    /** The soup in the pot on the counter, counted from the feet of the cook, who looks south; see lowisko.py. */
    private static final double POT_X = -4.6 / 16;

    private static final double POT_Y = 24.0 / 16;

    private static final double POT_Z = 21.8 / 16;

    /** The most that are seen; more would only be a swarm. */
    private static final int MOST = 9;

    /** Ticks between two fish, and how long one flies. */
    private static final int NEXT = 4;

    private static final int FLIES = 16;

    /** How high the way goes over the straight line. */
    private static final double HIGH = 1.6;

    /** Ticks after the last fish until the cook has had a taste. */
    private static final int TASTE = 24;

    private static final int GLIDE = 2;

    private record One(ItemStack item, int starts) {}

    private final Location from;
    private final Location pot;
    private final List<One> fish = new ArrayList<>();
    private final List<ItemDisplay> shown = new ArrayList<>();
    private final int last;
    private int age;

    Potluck(LowiskoPlugin game, Player player, List<Catch> given) {
        World world = player.getWorld();
        from = player.getEyeLocation().subtract(0, 0.4, 0);
        from.setYaw(0);
        from.setPitch(0);
        double middle = Lagoon.middle(Lagoon.number(player.getX()));
        pot = new Location(world, middle + Innkeeper.PLACE.x(), Harbour.DECK + 1 + POT_Y, Innkeeper.PLACE.z() + POT_Z);
        boolean pictures = game.getServer().isResourcePackRequired();
        for (Catch one : given.subList(0, Math.min(MOST, given.size()))) {
            ItemStack item = ItemStack.of(Material.COD);
            Optional<Species> species = Species.of(one.species());
            if (pictures && species.isPresent()) {
                item.editMeta(meta -> meta.setItemModel(new NamespacedKey(
                        "mchosting", Version.of(one.mutation()).icon(species.get(), false))));
            }
            fish.add(new One(item, fish.size() * NEXT));
        }
        last = fish.getLast().starts + FLIES;
    }

    /** False when it is over. */
    boolean tick() {
        World world = pot.getWorld();
        for (int i = 0; i < fish.size(); i++) {
            int flown = age - fish.get(i).starts;
            if (flown == 0) {
                ItemStack item = fish.get(i).item;
                shown.add(world.spawn(from, ItemDisplay.class, display -> {
                    display.setPersistent(false);
                    display.setItemStack(item);
                    display.setTeleportDuration(GLIDE);
                    display.setInterpolationDuration(GLIDE);
                    display.setTransformation(lies(0));
                }));
                world.playSound(from, Sound.ENTITY_FISHING_BOBBER_RETRIEVE, SoundCategory.PLAYERS, 0.5f, 1.3f);
            } else if (flown > 0 && flown < FLIES) {
                double part = flown / (double) FLIES;
                ItemDisplay display = shown.get(i);
                display.teleport(from.clone()
                        .add(
                                (pot.getX() - from.getX()) * part,
                                (pot.getY() - from.getY()) * part + 4 * HIGH * part * (1 - part),
                                (pot.getZ() - from.getZ()) * part));
                display.setInterpolationDelay(0);
                display.setTransformation(lies(flown));
            } else if (flown == FLIES) {
                shown.get(i).remove();
                world.spawnParticle(Particle.SPLASH, pot, 16, 0.15, 0.05, 0.15, 0.1);
                world.playSound(pot, Sound.ENTITY_GENERIC_SPLASH, SoundCategory.PLAYERS, 0.35f, 1.5f);
            }
        }
        if (age > last && age % 3 == 0) {
            world.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, pot, 1, 0.12, 0.05, 0.12, 0.012);
        }
        if (age == last + TASTE) {
            Location head = pot.clone().add(-POT_X, 1, -POT_Z);
            world.spawnParticle(Particle.HEART, head, 5, 0.5, 0.3, 0.3, 0);
            world.playSound(head, Sound.ENTITY_GENERIC_EAT, SoundCategory.PLAYERS, 0.8f, 0.9f);
        }
        if (age == last + TASTE + 14) {
            world.playSound(pot, Sound.ENTITY_PLAYER_BURP, SoundCategory.PLAYERS, 0.7f, 0.8f);
        }
        return age++ < last + TASTE + 14;
    }

    private static Transformation lies(int flown) {
        return new Transformation(
                new Vector3f(),
                new Quaternionf().rotateY(flown * 0.25f).rotateZ(flown * 0.4f),
                new Vector3f(0.6f),
                new Quaternionf());
    }

    void remove() {
        shown.forEach(ItemDisplay::remove);
    }
}
