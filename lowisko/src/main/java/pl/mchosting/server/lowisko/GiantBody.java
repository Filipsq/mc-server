package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A big fish as everybody sees it: one display for every part of its {@link GiantRig}. */
final class GiantBody {

    /** Seen from this many blocks away, in the 64 the game counts in. */
    private static final float SEEN = 2;

    private static final float SEEN_LITTLE = 0.8f;

    private final Plugin plugin;
    private final Giant giant;
    private final GiantRig rig;

    /** How long it is, in the lengths of a grown one, and in blocks. */
    private final double size;

    private final double length;
    private final World world;
    private final List<ItemDisplay> parts = new ArrayList<>();
    private boolean shadow;

    GiantBody(Plugin plugin, World world, Giant giant, GiantRig.Pose pose, boolean shadow) {
        this(plugin, world, giant, pose, shadow, 1);
    }

    GiantBody(Plugin plugin, World world, Giant giant, GiantRig.Pose pose, boolean shadow, double size) {
        this.size = size;
        this.length = giant.length * size;
        this.plugin = plugin;
        this.world = world;
        this.giant = giant;
        this.rig = GiantRig.of(giant);
        this.shadow = shadow;
        List<Matrix4f> bent = rig.bend(pose, length / 2, size);
        for (int i = 0; i < bent.size(); i++) {
            ItemStack look = look(rig.names().get(i));
            Transformation lies = lies(bent.get(i));
            parts.add(world.spawn(place(pose), ItemDisplay.class, display -> {
                display.setPersistent(false);
                display.setItemStack(look);
                display.setBrightness(new Display.Brightness(15, 15));
                display.setViewRange(size < 1 ? SEEN_LITTLE : SEEN);
                // The box is only for the game to know when it is in view.
                display.setDisplayWidth((float) length * 1.3f);
                display.setDisplayHeight((float) length);
                display.setTransformation(lies);
            }));
        }
    }

    /** The entities stand under the fish, so that the box above them holds all of it. */
    private Location place(GiantRig.Pose pose) {
        return new Location(world, pose.x(), pose.y() - length / 2, pose.z());
    }

    private Transformation lies(Matrix4f matrix) {
        // As turns and not as a matrix: the game would have to guess them, and turns the wrong way in between.
        return new Transformation(
                matrix.getTranslation(new Vector3f()),
                matrix.getUnnormalizedRotation(new Quaternionf()),
                new Vector3f((float) (rig.scale * size)),
                new Quaternionf());
    }

    private ItemStack look(String part) {
        ItemStack item = new ItemStack(Material.COD);
        if (plugin.getServer().isResourcePackRequired()) {
            String model = "lowisko/wielka_" + giant.id() + "_" + part + (shadow ? "_cien" : "");
            item.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", model)));
        }
        return item;
    }

    /** A dark shape under the water, or the fish in its colours. */
    void dye(boolean dark) {
        if (dark == shadow) {
            return;
        }
        shadow = dark;
        for (int i = 0; i < parts.size(); i++) {
            parts.get(i).setItemStack(look(rig.names().get(i)));
        }
    }

    boolean dark() {
        return shadow;
    }

    /** From now on only those see it who are shown it. */
    void keepBack() {
        parts.forEach(part -> part.setVisibleByDefault(false));
    }

    void show(Player player, boolean seen) {
        for (ItemDisplay part : parts) {
            if (seen) {
                player.showEntity(plugin, part);
            } else {
                player.hideEntity(plugin, part);
            }
        }
    }

    /** Moves it; the games of the players draw everything between. */
    void pose(GiantRig.Pose pose, int beat) {
        List<Matrix4f> bent = rig.bend(pose, length / 2, size);
        Location at = place(pose);
        for (int i = 0; i < parts.size(); i++) {
            ItemDisplay part = parts.get(i);
            part.setTeleportDuration(beat);
            part.teleport(at);
            part.setInterpolationDuration(beat);
            part.setInterpolationDelay(0);
            part.setTransformation(lies(bent.get(i)));
        }
    }

    /** True when its piece of the world was put away and took a part along. */
    boolean broken() {
        return parts.stream().anyMatch(ItemDisplay::isDead);
    }

    void remove() {
        parts.forEach(ItemDisplay::remove);
        parts.clear();
    }
}
