package pl.mchosting.server.lowisko;

import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;

/**
 * Shows an {@link Act}. All its models are displays that stand in the middle of the event and never move: where they are
 * seen is in their transformation, so one small message for every beat does it all.
 */
final class Cast implements Scenery {

    private final World world;
    private final Location middle;
    private final Act act;
    private final ItemDisplay[] all;

    /** In which tick a model was sent somewhere the last time, or -1 when it has only just appeared. */
    private final int[] sent;

    private int ticks;

    Cast(World world, Almanac.Spot spot, Act act) {
        this.world = world;
        this.act = act;
        middle = new Location(world, spot.x(), Vessel.WATER, spot.z());
        all = new ItemDisplay[act.roles().size()];
        sent = new int[all.length];
    }

    @Override
    public void tick(int age) {
        ticks++;
        if (!middle.isChunkLoaded()) {
            return;
        }
        List<Act.Role> roles = act.roles();
        for (int i = 0; i < all.length; i++) {
            int beat = roles.get(i).beat();
            int left = beat - Math.floorMod(ticks + i, beat);
            if (left == beat || all[i] == null || sent[i] < 0) {
                show(i, roles.get(i), age, left);
            }
        }
    }

    /** Sends a model to where it is at the next beat, or puts it there or takes it away. */
    private void show(int i, Act.Role role, int age, int left) {
        ItemDisplay display = all[i];
        if (display == null || display.isDead()) {
            all[i] = act.pose(i, age).map(pose -> spawn(role, pose)).orElse(null);
            sent[i] = -1;
            return;
        }
        var pose = act.pose(i, age + left);
        if (pose.isEmpty()) {
            if (act.pose(i, age).isEmpty()) {
                display.remove();
                all[i] = null;
            }
            return;
        }
        sent[i] = ticks;
        display.setInterpolationDelay(0);
        display.setInterpolationDuration(left);
        display.setTransformation(lies(pose.get()));
    }

    private ItemDisplay spawn(Act.Role role, Act.Pose pose) {
        // Not a block: the game draws glass only for items, or for blocks that are glass themselves.
        ItemStack item = new ItemStack(Material.COD);
        item.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "lowisko/" + role.model())));
        return world.spawn(middle, ItemDisplay.class, made -> {
            // Without a width and a height the game draws it wherever its transformation has put it.
            made.setPersistent(false);
            made.setItemStack(item);
            made.setBrightness(new Display.Brightness(role.light(), 15));
            made.setViewRange(role.sight());
            made.setTransformation(lies(pose));
        });
    }

    private static Transformation lies(Act.Pose pose) {
        return new Transformation(pose.at(), pose.turn(), pose.size(), new Quaternionf());
    }

    @Override
    public void remove() {
        for (int i = 0; i < all.length; i++) {
            if (all[i] != null) {
                all[i].remove();
                all[i] = null;
            }
        }
    }
}
