package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.joml.Matrix4f;
import pl.mchosting.server.legendy.DangerShape.Patch;

/**
 * Red signs on the floor where a blow is about to land (pictures: {@code resourcepack/legendy_danger.py}). They mean the
 * same everywhere in Legends: leave the red, and mind how full it is.
 */
final class DangerMarks {
    /** Height over the floor of the fields; the rim and the filling of a circle lie a little higher. */
    private static final double HEIGHT = .04;

    private static final double STEP = .015;

    private final DangerShape shape;
    private final List<ItemDisplay> fields = new ArrayList<>(), rim = new ArrayList<>();
    /** The picture each field shows now. */
    private final int[] shown;

    /** Lays the whole shape at once, so there is all the time of the warning to leave it. */
    DangerMarks(Location origin, DangerShape shape) {
        this.shape = shape;
        shown = new int[shape.fields().size()];
        for (Patch patch : shape.fields()) fields.add(lay(origin, patch, "pole_0", HEIGHT));
        for (Patch patch : shape.rim()) rim.add(lay(origin, patch, "kreska", HEIGHT + STEP));
    }

    /**
     * Fills the shape as the blow comes closer; in the last frame all of it flashes.
     *
     * @param left frames until the blow
     * @param warn frames of the whole warning
     */
    void step(int left, int warn) {
        int filled = DangerShape.filled(shape.waves(), left, warn);
        for (int i = 0; i < fields.size(); i++) {
            int look = left <= 1 ? 2 : shape.fields().get(i).wave() < filled ? 1 : 0;
            if (look == shown[i]) continue;
            shown[i] = look;
            fields.get(i).setItemStack(sign("pole_" + look));
        }
    }

    /** Wipes the marks off the ground the danger has left behind. */
    void wipe(DangerShape.Ground safe) {
        wipe(fields, shape.fields(), safe);
        wipe(rim, shape.rim(), safe);
    }

    private static void wipe(List<ItemDisplay> signs, List<Patch> patches, DangerShape.Ground safe) {
        for (int i = 0; i < signs.size(); i++)
            if (safe.hits(patches.get(i).x(), patches.get(i).z())) signs.get(i).remove();
    }

    void remove() {
        fields.forEach(ItemDisplay::remove);
        rim.forEach(ItemDisplay::remove);
        fields.clear();
        rim.clear();
    }

    /** The circle under the blow of a common enemy, with a disc that grows until it is full. */
    static final class Circle {
        private final ItemDisplay edge, disc;
        private final float size;
        private final int start;
        /** How much of the circle the disc covers, 0 to 1. */
        private float full;

        /** @param radius how far from the middle the blow still hurts */
        Circle(Location at, double radius, int now) {
            size = (float) (2 * radius);
            start = now;
            // Circles of a crowd overlap; at slightly different heights they do not flicker.
            Location floor = at.clone();
            floor.setYaw(0);
            floor.setPitch(0);
            floor.add(0, HEIGHT + Math.random() * STEP, 0);
            edge = spawn(floor, "krag", size, size);
            disc = spawn(floor.clone().add(0, STEP, 0), "kolo", .1f, .1f);
        }

        /** Grows the disc over this frame; it fills the circle when the blow lands in frame {@code hit}. */
        void step(int now, int hit) {
            grow((now + 1 - start) / (float) Math.max(1, hit - start), Puppet.FRAME);
        }

        /** Grows the disc to this share of the circle within so many ticks. */
        void grow(float share, int ticks) {
            float next = Math.clamp(share, .05f, 1);
            if (next == full) return;
            full = next;
            disc.setInterpolationDelay(0);
            disc.setInterpolationDuration(ticks);
            disc.setTransformationMatrix(new Matrix4f().scale(size * full, 1, size * full));
        }

        void remove() {
            edge.remove();
            disc.remove();
        }
    }

    private static ItemDisplay lay(Location origin, Patch patch, String sign, double height) {
        Location at = origin.clone().add(patch.x(), height, patch.z());
        at.setYaw(0);
        at.setPitch(0);
        // A hair too big, so that no line of floor shines through between two fields.
        return spawn(at, sign, (float) patch.width() + .004f, (float) patch.depth() + .004f);
    }

    private static ItemDisplay spawn(Location at, String sign, float width, float depth) {
        return at.getWorld().spawn(at, ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(sign(sign));
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTransformationMatrix(new Matrix4f().scale(width, 1, depth));
        });
    }

    private static ItemStack sign(String name) {
        ItemStack item = new ItemStack(Material.PAPER);
        item.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "legendy/znak/" + name)));
        return item;
    }
}
