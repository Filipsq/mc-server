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
import pl.mchosting.server.legendy.DuelFight.Part;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;

/**
 * The boss of a {@link Lair} as he is seen: an item display for every bone, and the plates that grow over him when he
 * shuts himself in. A {@link DuelMotion} says how he holds them.
 */
final class DuelBody {
    /**
     * What a boss is made of. The models are called {@code <key>_<bone>}, {@code <key>_fury_<bone>} in the second phase
     * and {@code <key>_<shell>_<bone>} for the plates.
     *
     * @param plates the bones a plate grows on
     * @param parts the bones that shine when a part is hit or lies open
     */
    record Look(String key, String shell, List<String> plates, Map<Part, List<String>> parts) {
        /** All models, for the check of the resource pack. */
        List<String> models() {
            List<String> out = new ArrayList<>();
            for (var bone : RigBoss.load(key).bones()) {
                out.add("legendy/" + key + "_" + bone.name());
                out.add("legendy/" + key + "_fury_" + bone.name());
            }
            for (String bone : plates) out.add("legendy/" + key + "_" + shell + "_" + bone);
            return out;
        }
    }

    /** Ticks a plate needs to grow. */
    private static final float GROWS = 14;
    /** Ticks a part flashes when it is hit. */
    private static final int FLASH = 5;

    private final Rig rig;
    private final Look look;
    private final Location base;
    /** Where his place is, seen from the middle of the arena. */
    private final float home;

    private final List<ItemDisplay> bones = new ArrayList<>();
    /** By the index of the bone they grow on. */
    private final Map<Integer, ItemDisplay> plates = new TreeMap<>();
    /** How much of them has grown, 0 to 1. */
    private float grown;

    private boolean furious;
    /** The outline of the whole body, 0 for none. */
    private int outline;
    /** Where every bone is, in blocks from {@link #base}, and how it is turned. */
    private final Vector3f[] at;

    private final Quaternionf[] turn;
    /** How large he is drawn, see {@link DuelMotion#size}. */
    private float size = 1;
    /** The colour every part glows in, 0 for none, and how long it still flashes. */
    private final Map<Part, Integer> glow = new EnumMap<>(Part.class), flash = new EnumMap<>(Part.class);

    /** @param middle the middle of the arena, on the floor */
    DuelBody(Rig rig, Look look, Location middle, Stance first, DuelMotion<?> motion) {
        this.rig = rig;
        this.look = look;
        home = (float) motion.home;
        base = middle.clone().add(0, 0, motion.home);
        base.setYaw(0);
        base.setPitch(0);
        at = new Vector3f[rig.bones().size()];
        turn = new Quaternionf[at.length];
        place(first, motion);
        for (int i = 0; i < at.length; i++) {
            int bone = i;
            bones.add(base.getWorld().spawn(base, ItemDisplay.class, e -> {
                dress(e, name(bone));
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

    private void dress(ItemDisplay display, String model) {
        display.setPersistent(false);
        display.setItemStack(item(model));
        display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
        display.setBrightness(new Display.Brightness(15, 15));
    }

    private ItemStack item(String model) {
        ItemStack item = new ItemStack(Material.CARVED_PUMPKIN);
        item.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "legendy/" + look.key + "_" + model)));
        return item;
    }

    private void place(Stance stance, DuelMotion<?> motion) {
        Rig.Placed[] placed = rig.solve(stance);
        size = (float) motion.size;
        Quaternionf body = new Quaternionf()
                .rotateY((float) motion.yaw)
                .rotateX((float) motion.pitch)
                .rotateZ((float) motion.roll);
        for (int i = 0; i < placed.length; i++) {
            at[i] = body.transform(new Vector3f(placed[i].at()))
                    .mul(size * rig.scale() / 16)
                    .add((float) motion.x, (float) motion.y, (float) motion.z);
            turn[i] = new Quaternionf(body).mul(placed[i].turn());
        }
    }

    private Transformation held(int bone, float scale) {
        // An item display draws its item turned half a circle.
        return new Transformation(
                new Vector3f(at[bone]),
                new Quaternionf(turn[bone]).rotateY((float) Math.PI),
                new Vector3f(scale * size),
                new Quaternionf());
    }

    /**
     * Moves him into a stance.
     *
     * @param blend ticks in which the client gets there, 0 for at once
     */
    void show(Stance stance, DuelMotion<?> motion, int blend) {
        place(stance, motion);
        for (int i = 0; i < bones.size(); i++) move(bones.get(i), held(i, rig.scale()), blend);
        plates.forEach((bone, plate) -> move(plate, held(bone, rig.scale() * Math.max(.01f, grown)), blend));
    }

    private static void move(ItemDisplay display, Transformation to, int blend) {
        display.setInterpolationDelay(0);
        display.setInterpolationDuration(blend);
        display.setTransformation(to);
    }

    /** A point of a bone, given in the units of its model, in blocks from the middle of the arena. */
    Vector3f point(String bone, double x, double y, double z) {
        int i = rig.index(bone);
        return turn[i].transform(new Vector3f((float) x, (float) y, (float) z))
                .mul(size * rig.scale() / 16)
                .add(at[i])
                .add(0, 0, home);
    }

    /** Blocks to a unit of his model. */
    double unit() {
        return rig.scale() / 16;
    }

    /** One tick: the plates grow and the glow of what was hit goes out. */
    void tick() {
        if (!plates.isEmpty() && grown < 1) grown = Math.min(1, grown + 1 / GROWS);
        flash.replaceAll((part, left) -> {
            if (left == 1) light(part, glow.get(part));
            return Math.max(0, left - 1);
        });
    }

    /** The plates begin to grow over him. */
    void grow() {
        if (!plates.isEmpty()) return;
        grown = 0;
        for (String bone : look.plates) {
            int i = rig.index(bone);
            plates.put(i, base.getWorld().spawn(base, ItemDisplay.class, e -> {
                dress(e, look.shell + "_" + bone);
                e.setTransformation(held(i, .01f));
            }));
        }
    }

    /** The bones that wear a plate now. */
    List<String> plated() {
        return plates.keySet().stream().map(this::name).toList();
    }

    /** The plates on these bones burst. */
    void shed(List<String> from) {
        for (String bone : from) {
            ItemDisplay plate = plates.remove(rig.index(bone));
            if (plate != null) plate.remove();
        }
    }

    /** The second phase shows on him. */
    void rage() {
        if (furious) return;
        furious = true;
        wears(null, List.of());
    }

    /**
     * He looks like something else for a while.
     *
     * @param state what the models are called before the names of the bones, or null for what he is now
     * @param but the bones that stay as they are
     */
    void wears(String state, List<String> but) {
        String look = state != null ? state + "_" : furious ? "fury_" : "";
        for (int i = 0; i < bones.size(); i++)
            if (!but.contains(name(i))) bones.get(i).setItemStack(item(look + name(i)));
    }

    /** One bone looks like something else until all of him changes its look again. */
    void changes(String bone, String state) {
        bones.get(rig.index(bone)).setItemStack(item(state + "_" + bone));
    }

    /** A bone is not to be seen any more. */
    void hide(String bone) {
        bones.get(rig.index(bone)).setItemStack(null);
    }

    /** Nothing of him is to be seen any more. */
    void vanish() {
        bones.forEach(bone -> bone.setItemStack(null));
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
        for (String bone : look.parts.get(part)) light(bones.get(rig.index(bone)), color);
    }

    private static void light(ItemDisplay display, int color) {
        if (color != 0) display.setGlowColorOverride(Color.fromRGB(color));
        display.setGlowing(color != 0);
    }

    /**
     * Draws an outline round all of him: darkness hides him, but not that, so whoever looks sees from where he comes.
     *
     * @param color 0 for none
     */
    void loom(int color) {
        if (outline == color) return;
        outline = color;
        bones.forEach(bone -> light(bone, color));
        if (color == 0) glow.forEach(this::light);
    }

    // ---------------------------------------------------------------- where he is solid

    /**
     * A limb between two points of its middle, in blocks from the middle of the arena.
     *
     * @param wide half its width at the first point, like {@code thin} at the other
     */
    record Solid(Vector3f from, double wide, Vector3f to, double thin) {
        /** What hangs higher than this does not touch anybody, and how far a limb reaches down from its middle. */
        private static final double MAN = 1.6, DEEP = 2.1;

        /** Something round that stands on the floor. */
        static Solid round(double x, double z, double wide) {
            Vector3f at = new Vector3f((float) x, 1, (float) z);
            return new Solid(at, wide, at, wide);
        }

        /**
         * The way out for somebody who stands in it.
         *
         * @return how far to go in both directions, or null when it is not there
         */
        Vector3f wayOut(double x, double z) {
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
    }

    void remove() {
        bones.forEach(ItemDisplay::remove);
        plates.values().forEach(ItemDisplay::remove);
        bones.clear();
        plates.clear();
    }
}
