package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.joml.Matrix4f;

/**
 * The bags of crystals the treasurer loses on his run ({@link Runaway}). A bag flies out of his hands, turns over the
 * floor until a player walks into it, blinks when its time is nearly up and then goes. Those still there when the hall is
 * won come to the players by themselves. The model is made by legendy_loot.py.
 */
final class Loot {
    /** Frames a bag lies on the floor (15 s), the last of which it blinks. */
    static final int LASTS = 60, BLINKS = 12;
    /** How close a player has to come, in blocks. */
    private static final double REACH = 1.8;

    private static final Color GOLD = Color.fromRGB(0xFFC93C);

    private static final class Bag {
        final ItemDisplay model;
        final Location floor;
        final int worth, born;
        /** The frame it was picked up in; it flies to the player and goes in the next one. */
        int taken = -1;

        Bag(ItemDisplay model, Location floor, int worth, int born) {
            this.model = model;
            this.floor = floor;
            this.worth = worth;
            this.born = born;
        }
    }

    private final List<Bag> bags = new ArrayList<>();

    /** A bag falls out of the hands of somebody who stands here. */
    void drop(Location at, int worth, int now) {
        Location floor = at.clone();
        floor.setYaw(0);
        floor.setPitch(0);
        ItemStack item = new ItemStack(Material.GOLD_NUGGET);
        item.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "legendy/lup/mieszek")));
        ItemDisplay model = floor.getWorld().spawn(floor, ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(item);
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setGlowing(true);
            e.setGlowColorOverride(GOLD);
            e.setTeleportDuration(3);
            e.setInterpolationDuration(Puppet.FRAME);
            e.setTransformationMatrix(pose(0));
        });
        bags.add(new Bag(model, floor, worth, now));
        floor.getWorld().playSound(floor, Sound.ITEM_BUNDLE_DROP_CONTENTS, 1, .9f);
        floor.getWorld().playSound(floor, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1, 1.3f);
    }

    /** A bag of this age: thrown up, landing with a squash, then floating and turning until it blinks and shrinks away. */
    private static Matrix4f pose(int age) {
        Matrix4f pose = new Matrix4f();
        if (age == 0) return pose.translate(0, 1.1f, 0).scale(.3f);
        if (age == 1)
            return pose.translate(0, 1.9f, 0).rotateY(.9f).rotateZ(.3f).scale(.9f);
        if (age == 2) return pose.rotateY(1.4f).scale(1.2f, .75f, 1.2f);
        int left = LASTS - age;
        float size = left <= 1 ? .05f : left <= BLINKS && left % 2 == 0 ? .65f : 1;
        return pose.translate(0, .14f + .08f * (float) Math.sin(age * .5), 0)
                .rotateY(1.4f + (age - 2) * .3f)
                .scale(size);
    }

    /**
     * One frame of all bags.
     *
     * @param players where those who can pick something up stand
     * @param won whether the hall is won: the players get what still lies there
     * @return crystals picked up in this frame
     */
    int step(List<Location> players, int now, boolean won) {
        int found = 0;
        for (Bag bag : bags) {
            if (bag.taken >= 0 || now - bag.born >= LASTS) continue;
            Location hands = players.stream()
                    .min(Comparator.comparingDouble(at -> at.distanceSquared(bag.floor)))
                    .orElse(null);
            // Not while it is still in the air: whoever chases him sees it fall first.
            if (won || now - bag.born > 2 && hands != null && hands.distanceSquared(bag.floor) < REACH * REACH) {
                found += bag.worth;
                bag.taken = now;
                if (hands != null) take(bag, hands);
                continue;
            }
            bag.model.setInterpolationDelay(0);
            bag.model.setTransformationMatrix(pose(now - bag.born));
            if (now % 4 == 0)
                bag.floor
                        .getWorld()
                        .spawnParticle(Particle.WAX_ON, bag.floor.clone().add(0, .5, 0), 2, .25, .3, .25, 0);
        }
        bags.removeIf(bag -> {
            if (bag.taken >= 0 ? now == bag.taken : now - bag.born < LASTS) return false;
            bag.model.remove();
            return true;
        });
        return found;
    }

    private static void take(Bag bag, Location hands) {
        bag.model.setInterpolationDelay(0);
        bag.model.setInterpolationDuration(3);
        bag.model.setTransformationMatrix(new Matrix4f().scale(.2f));
        bag.model.teleport(hands.clone().add(0, 1, 0));
        var world = hands.getWorld();
        world.playSound(hands, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, .7f, 1.2f);
        world.playSound(hands, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1, 1.7f);
        world.spawnParticle(Particle.WAX_ON, bag.floor.clone().add(0, .5, 0), 10, .3, .3, .3, 0);
    }

    void clear() {
        bags.forEach(bag -> bag.model.remove());
        bags.clear();
    }
}
