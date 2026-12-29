package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Color;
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

/** A big fish as everybody sees it, or the shadow of one, see {@link Look}: one display for every part of its {@link GiantRig}. */
final class GiantBody {

    /** Seen from this many blocks away, in the 64 the game counts in. */
    private static final float SEEN = 2;

    private static final float SEEN_LITTLE = 0.8f;

    /** How thick its shadow is, in the height of its models. */
    private static final float THIN = 0.002f;

    /** How bright its shadow glows at night. By day the models of the shadow are dark by themselves. */
    private static final Color GLOW = Color.fromRGB(205, 205, 205);

    private final Plugin plugin;
    private final Giant giant;
    private final GiantRig rig;

    /** How long it is, in the lengths of a grown one, and in blocks. */
    private final double size;

    private final double length;
    private final World world;
    private final boolean flat;
    private final List<ItemDisplay> parts = new ArrayList<>();
    private Look look;
    private boolean night;

    /** What of a big fish is seen. */
    enum Look {
        /** Only its shadow, which lies on the water, see {@link Shade}. */
        SHADOW,
        /** The fish, but as dark as its shadow: nothing of it is seen but what is out of the water. */
        DARK,
        /** The fish in its colours. */
        BRIGHT
    }

    /** @param night whether it is so dark that its shadow has to glow, see {@link Climate#night} */
    GiantBody(Plugin plugin, World world, Giant giant, GiantRig.Pose pose, Look look, boolean night) {
        this(plugin, world, giant, pose, look, night, 1);
    }

    GiantBody(Plugin plugin, World world, Giant giant, GiantRig.Pose pose, Look look, boolean night, double size) {
        this.size = size;
        this.length = giant.length * size;
        this.plugin = plugin;
        this.world = world;
        this.giant = giant;
        this.rig = GiantRig.of(giant);
        this.look = look;
        this.night = night;
        this.flat = look == Look.SHADOW;
        List<Matrix4f> bent = bend(pose);
        for (int i = 0; i < bent.size(); i++) {
            ItemStack model = model(rig.names().get(i));
            Transformation lies = lies(bent.get(i));
            parts.add(world.spawn(place(pose), ItemDisplay.class, display -> {
                display.setPersistent(false);
                display.setItemStack(model);
                display.setBrightness(light());
                display.setViewRange(little() ? SEEN_LITTLE : SEEN);
                // The box is only for the game to know when it is in view.
                display.setDisplayWidth((float) length * 1.3f);
                display.setDisplayHeight((float) length);
                display.setTransformation(lies);
            }));
        }
        if (little()) {
            // All of it rides its head: one thing to move for the players' games instead of seven.
            parts.stream().skip(1).forEach(parts.getFirst()::addPassenger);
        }
    }

    /** Whether it is the one that swims with a boat. */
    private boolean little() {
        return size < 1;
    }

    /** The entities stand under the fish, so that the box above them holds all of it. */
    private Location place(GiantRig.Pose pose) {
        return flat
                ? Shade.above(world, pose.x(), pose.z())
                : new Location(world, pose.x(), pose.y() - length / 2, pose.z());
    }

    private List<Matrix4f> bend(GiantRig.Pose pose) {
        return rig.bend(pose, flat ? 0 : length / 2, size);
    }

    private Transformation lies(Matrix4f matrix) {
        // As turns and not as a matrix: the game would have to guess them, and turns the wrong way in between.
        Vector3f at = matrix.getTranslation(new Vector3f());
        Quaternionf turn = matrix.getUnnormalizedRotation(new Quaternionf());
        float large = (float) (rig.scale * size);
        return flat
                ? Shade.flat(at, turn, new Vector3f(large, THIN, large))
                : new Transformation(at, turn, new Vector3f(large), new Quaternionf());
    }

    /** Its shadow has the light of the water around it, its dark back that of the sky, and everything else shines by itself. */
    private Display.Brightness light() {
        return look == Look.BRIGHT || night
                ? new Display.Brightness(15, 15)
                : flat ? null : new Display.Brightness(0, 15);
    }

    private ItemStack model(String part) {
        ItemStack item = new ItemStack(Material.COD);
        if (plugin.getServer().isResourcePackRequired()) {
            // The little one has models of its own with half as many faces, see resourcepack/lowisko_maly.py.
            String model = "lowisko/" + (little() ? "maly_" : "wielka_") + giant.id() + "_" + part
                    + (look == Look.BRIGHT ? "" : "_cien");
            item.editMeta(meta -> {
                meta.setItemModel(new NamespacedKey("mchosting", model));
                if (night && look != Look.BRIGHT) {
                    var colours = meta.getCustomModelDataComponent();
                    colours.setColors(List.of(GLOW));
                    meta.setCustomModelDataComponent(colours);
                }
            });
        }
        return item;
    }

    /** Another look for the same fish, but its shadow always stays one. */
    void wears(Look now, boolean dark) {
        Look next = flat ? Look.SHADOW : now;
        if (next == look && dark == night) {
            return;
        }
        look = next;
        night = dark;
        for (int i = 0; i < parts.size(); i++) {
            parts.get(i).setItemStack(model(rig.names().get(i)));
            parts.get(i).setBrightness(light());
        }
    }

    /** From now on everybody sees it, or only those who are shown it. */
    void forAll(boolean seen) {
        parts.forEach(part -> part.setVisibleByDefault(seen));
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
        List<Matrix4f> bent = bend(pose);
        Location at = place(pose);
        for (int i = 0; i < parts.size(); i++) {
            ItemDisplay part = parts.get(i);
            if (i == 0 || !little()) {
                part.setTeleportDuration(beat);
                part.teleport(at);
            }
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
