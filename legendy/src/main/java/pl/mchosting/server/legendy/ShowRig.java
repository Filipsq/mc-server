package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The item displays of one showpiece. All of them stand at one anchor (a loaded spot that every player in the lobby
 * tracks) and reach their place through the transformation, so the parts never cross chunks and the client
 * interpolates position, turn and size together between two updates.
 */
final class ShowRig {
    /** Light of the parts: full daylight, dim at night; eyes, lava and crystals glow by themselves. */
    private static final Display.Brightness LIGHT = new Display.Brightness(9, 15);

    private final Location anchor;
    /** The anchor relative to the lobby centre, in blocks (ShowPart positions count from the centre). */
    private final double ax, ay, az;

    private final List<ItemDisplay> parts = new ArrayList<>();
    private final List<String> models = new ArrayList<>();
    private final List<Transformation> sent = new ArrayList<>();

    /**
     * @param around how far the parts ever get from the anchor to any side, in blocks, so that the player's game can leave
     *     the rig out while it is out of sight; 0 for one that flies everywhere and is always drawn
     * @param tall the same, up from the anchor
     */
    ShowRig(
            Location centre,
            double ax,
            double ay,
            double az,
            List<ShowPart> pose,
            float viewRange,
            float around,
            float tall) {
        this.ax = ax;
        this.ay = ay;
        this.az = az;
        anchor = centre.clone().add(ax, ay, az);
        anchor.setYaw(0);
        anchor.setPitch(0);
        for (ShowPart part : pose) {
            Transformation t = transformation(part);
            ItemDisplay display = anchor.getWorld().spawn(anchor, ItemDisplay.class, e -> {
                e.setPersistent(false);
                e.getPersistentDataContainer().set(Showpieces.TAG, PersistentDataType.BYTE, (byte) 1);
                e.setItemStack(item(part.model()));
                e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                e.setBillboard(Display.Billboard.FIXED);
                e.setBrightness(LIGHT);
                e.setViewRange(viewRange);
                e.setShadowRadius(0);
                Plaza.inSight(e, around, tall);
                e.setTransformation(t);
            });
            Showpieces.LIVE.add(display.getUniqueId());
            parts.add(display);
            models.add(part.model());
            sent.add(t);
        }
    }

    static ItemStack item(String model) {
        ItemStack stack = new ItemStack(Material.PAPER);
        stack.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "legendy/" + model)));
        return stack;
    }

    private Transformation transformation(ShowPart part) {
        Vector3f move = new Vector3f(
                (float) (part.position().x - ax), (float) (part.position().y - ay), (float) (part.position().z - az));
        float s = part.scale();
        return new Transformation(move, new Quaternionf(part.rotation()), new Vector3f(s, s, s), new Quaternionf());
    }

    /** Where the anchor is relative to the lobby centre. */
    Location anchor() {
        return anchor.clone();
    }

    /** False once a part was removed by the server (chunk unloaded, world closed): the rig must be rebuilt. */
    boolean valid() {
        for (ItemDisplay part : parts) if (!part.isValid()) return false;
        return true;
    }

    /** Moves every part to the pose, sliding there smoothly over {@code ticks}; unchanged parts send nothing. */
    void apply(List<ShowPart> pose, int ticks) {
        for (int i = 0; i < parts.size() && i < pose.size(); i++) {
            ShowPart part = pose.get(i);
            ItemDisplay display = parts.get(i);
            if (!Objects.equals(models.get(i), part.model())) {
                display.setItemStack(item(part.model()));
                models.set(i, part.model());
            }
            Transformation t = transformation(part);
            if (t.equals(sent.get(i))) continue;
            display.setInterpolationDelay(0);
            display.setInterpolationDuration(ticks);
            display.setTransformation(t);
            sent.set(i, t);
        }
    }

    int size() {
        return parts.size();
    }

    void remove() {
        for (ItemDisplay part : parts) {
            Showpieces.LIVE.remove(part.getUniqueId());
            part.remove();
        }
        parts.clear();
    }
}
