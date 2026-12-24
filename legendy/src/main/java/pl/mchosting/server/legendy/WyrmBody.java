package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.WyrmFight.Part;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;

/**
 * Skeld as he is seen in his {@link Lair}: an item display for every bone, and the plates of ice that grow over him when
 * he shuts himself in. The models and the table of his bones are made by {@code resourcepack/legendy_lair.py}; {@link
 * WyrmMotion} says how he holds them.
 */
final class WyrmBody {
    static final String KEY = "wyrm";
    /** The bones a plate of ice grows on. */
    static final List<String> PLATES =
            List.of("chest", "neck2", "neck4", "head", "upper_r", "upper_l", "lower_r", "lower_l", "paw_r", "paw_l");

    /** Ticks a plate needs to grow. */
    private static final float GROWS = 14;
    /** Ticks a part flashes when it is hit. */
    private static final int FLASH = 5;
    /** The outline by which he is seen in the dark. */
    private static final int LOOMING = 0x8fdcff;

    private static final Map<Part, List<String>> PARTS = Map.of(
            Part.HEAD, List.of("head", "jaw", "horn_r", "horn_l", "horn2_r", "horn2_l"),
            Part.RIGHT, List.of("paw_r", "lower_r"),
            Part.LEFT, List.of("paw_l", "lower_l"));

    private final Rig rig;
    private final Location base;
    private final List<ItemDisplay> bones = new ArrayList<>();
    /** By the index of the bone they grow on. */
    private final Map<Integer, ItemDisplay> plates = new TreeMap<>();
    /** How much of them has grown, 0 to 1. */
    private float ice;

    private boolean shut, furious, looms;
    /** Where every bone is, in blocks from {@link #base}, and how it is turned. */
    private final Vector3f[] at;

    private final Quaternionf[] turn;
    /** The colour every part glows in, 0 for none, and how long it still flashes. */
    private final Map<Part, Integer> glow = new EnumMap<>(Part.class), flash = new EnumMap<>(Part.class);

    /** @param middle the middle of the arena, on the floor */
    WyrmBody(Rig rig, Location middle, Stance first, WyrmMotion motion) {
        this.rig = rig;
        base = middle.clone().add(0, 0, WyrmMotion.EDGE);
        base.setYaw(0);
        base.setPitch(0);
        at = new Vector3f[rig.bones().size()];
        turn = new Quaternionf[at.length];
        place(first, motion);
        for (int i = 0; i < at.length; i++) {
            int bone = i;
            bones.add(base.getWorld().spawn(base, ItemDisplay.class, e -> {
                dress(e, "wyrm_" + name(bone));
                e.setTransformation(held(bone, rig.scale()));
            }));
        }
        for (Part part : Part.values()) {
            glow.put(part, 0);
            flash.put(part, 0);
        }
    }

    private String name(int bone) {
        return rig.bones().get(bone).name();
    }

    private static void dress(ItemDisplay display, String model) {
        display.setPersistent(false);
        display.setItemStack(item(model));
        display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
        display.setBrightness(new Display.Brightness(15, 15));
    }

    private static ItemStack item(String model) {
        ItemStack item = new ItemStack(Material.CARVED_PUMPKIN);
        item.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "legendy/" + model)));
        return item;
    }

    private void place(Stance stance, WyrmMotion motion) {
        Rig.Placed[] placed = rig.solve(stance);
        Quaternionf body = new Quaternionf().rotateY((float) motion.yaw);
        for (int i = 0; i < placed.length; i++) {
            at[i] = body.transform(new Vector3f(placed[i].at()))
                    .mul(rig.scale() / 16)
                    .add((float) motion.x, (float) motion.y, (float) motion.z);
            turn[i] = new Quaternionf(body).mul(placed[i].turn());
        }
    }

    private Transformation held(int bone, float scale) {
        // An item display draws its item turned half a circle.
        return new Transformation(
                new Vector3f(at[bone]),
                new Quaternionf(turn[bone]).rotateY((float) Math.PI),
                new Vector3f(scale),
                new Quaternionf());
    }

    /**
     * Moves him into a stance.
     *
     * @param blend ticks in which the client gets there, 0 for at once
     */
    void show(Stance stance, WyrmMotion motion, int blend) {
        place(stance, motion);
        for (int i = 0; i < bones.size(); i++) move(bones.get(i), held(i, rig.scale()), blend);
        plates.forEach((bone, plate) -> move(plate, held(bone, rig.scale() * Math.max(.01f, ice)), blend));
    }

    private static void move(ItemDisplay display, Transformation to, int blend) {
        display.setInterpolationDelay(0);
        display.setInterpolationDuration(blend);
        display.setTransformation(to);
    }

    /** A point of a bone, given in the units of its model, in blocks from the middle of the arena. */
    Vector3f point(String bone, float x, float y, float z) {
        int i = rig.index(bone);
        return turn[i].transform(new Vector3f(x, y, z))
                .mul(rig.scale() / 16)
                .add(at[i])
                .add(0, 0, (float) WyrmMotion.EDGE);
    }

    /** One tick: the ice grows and the glow of what was hit goes out. */
    void tick() {
        if (shut && ice < 1) ice = Math.min(1, ice + 1 / GROWS);
        flash.replaceAll((part, left) -> {
            if (left == 1) light(part, glow.get(part));
            return Math.max(0, left - 1);
        });
    }

    /** The ice begins to grow over him, or bursts. */
    void shut(boolean on) {
        if (shut == on) return;
        shut = on;
        ice = 0;
        plates.values().forEach(ItemDisplay::remove);
        plates.clear();
        if (!on) return;
        for (String bone : PLATES) {
            int i = rig.index(bone);
            plates.put(i, base.getWorld().spawn(base, ItemDisplay.class, e -> {
                dress(e, "wyrm_ice_" + bone);
                e.setTransformation(held(i, .01f));
            }));
        }
    }

    /** The second phase shows in his scales. */
    void rage() {
        if (furious) return;
        furious = true;
        for (int i = 0; i < bones.size(); i++) bones.get(i).setItemStack(item("wyrm_fury_" + name(i)));
    }

    /** A part was hit. */
    void flash(Part part) {
        flash.put(part, FLASH);
        light(part, 0xff3030);
    }

    /** A part that lies open shines golden, like every boss who is open to a blow in return. */
    void open(Part part, boolean open) {
        int color = open ? RigBoss.OPEN : 0;
        if (glow.put(part, color) != color && flash.get(part) == 0) light(part, color);
    }

    private void light(Part part, int color) {
        for (String bone : PARTS.get(part)) light(bones.get(rig.index(bone)), color);
    }

    private static void light(ItemDisplay display, int color) {
        if (color != 0) display.setGlowColorOverride(Color.fromRGB(color));
        display.setGlowing(color != 0);
    }

    /** Darkness hides him, but not his outline: whoever looks sees from where he comes. */
    void loom(boolean on) {
        if (looms == on) return;
        looms = on;
        bones.forEach(bone -> light(bone, on ? LOOMING : 0));
        if (!on) glow.forEach(this::light);
    }

    /** From where to where his head reaches, in the units of its model, and half its width there in blocks. */
    private static final float NAPE = -4, SNOUT = 21, NAPE_WIDE = 3.9f, SNOUT_WIDE = 2.1f;

    /**
     * The way out for somebody who stands in his head or in one of his paws.
     *
     * @param x in blocks from the middle of the arena, like {@code z}
     * @param collapses whether his head is about to come down where it lies when he is stunned or dead
     * @return how far to go in both directions, or null when nothing of him is there
     */
    Vector3f wayOut(double x, double z, boolean collapses) {
        Vector3f nape = collapses ? lying(NAPE) : point("head", 0, -1, NAPE),
                snout = collapses ? lying(SNOUT) : point("head", 0, -1, SNOUT);
        Vector3f out = beside(x, z, nape, NAPE_WIDE, snout, SNOUT_WIDE);
        for (String paw : List.of("paw_r", "paw_l"))
            if (out == null) out = beside(x, z, point(paw, 0, -2, -3), 2.4f, point(paw, 0, -2, 8), 2.4f);
        return out;
    }

    /** Where a point of the middle of his head is when it lies there. */
    private Vector3f lying(float z) {
        double far = z * rig.scale() / 16;
        double x = WyrmMotion.LIES_X + Math.sin(WyrmMotion.LIES_YAW) * far;
        double south = WyrmMotion.LIES_Z + Math.cos(WyrmMotion.LIES_YAW) * far;
        return new Vector3f((float) x, 0, (float) south);
    }

    /** The same for a limb between two points of its middle, with half its width at each of them. */
    private static Vector3f beside(double x, double z, Vector3f from, float wide, Vector3f to, float thin) {
        double dx = to.x - from.x, dz = to.z - from.z, all = dx * dx + dz * dz;
        double k = all < .01 ? 0 : Math.clamp(((x - from.x) * dx + (z - from.z) * dz) / all, 0, 1);
        double half = wide + (thin - wide) * k;
        if (from.y + (to.y - from.y) * k - DEEP > MAN) return null;
        double outX = x - from.x - dx * k, outZ = z - from.z - dz * k, away = Math.hypot(outX, outZ);
        if (away >= half) return null;
        if (away < .05) {
            // In the very middle: to its side.
            outX = dz;
            outZ = -dx;
            away = Math.max(.05, Math.hypot(outX, outZ));
        }
        return new Vector3f((float) (outX / away), 0, (float) (outZ / away)).mul((float) (half - away));
    }

    /** What hangs higher than this does not touch anybody, and how far a limb reaches down from its middle. */
    private static final double MAN = 1.6, DEEP = 2.1;

    void remove() {
        bones.forEach(ItemDisplay::remove);
        plates.values().forEach(ItemDisplay::remove);
        bones.clear();
        plates.clear();
    }
}
