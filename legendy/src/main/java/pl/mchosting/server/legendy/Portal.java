package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.text;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.util.Transformation;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.Chart.Site;

/**
 * A portal to the next room: a round gate built of the region's own stone that assembles itself out of the ground, with
 * a whirl inside that draws the eye into its depth (see {@link Vortex}). The colour of the whirl and the mark over it
 * say what kind of room waits behind (see {@link Site#tint}). {@link Crossing} decides when a player has stepped in.
 */
final class Portal {
    /** Radius of the stone ring and height of its middle, in blocks. */
    private static final float RADIUS = 1.95f, MIDDLE = 2.15f;

    private static final int STONES = 14;

    /** Blocks from the front to the back of the gate, and where its middle stands: it is a short tunnel, not a hoop. */
    private static final float THICK = 1.7f, BACK = -.5f;

    /** The pictures of the whirl in the resource pack. */
    static final List<String> LAYERS = List.of("arms", "abyss", "throat", "lid", "core");

    /** Height of the mark that says what kind of room waits behind, and of the words over it. */
    private static final float KEYSTONE = 4f, WORDS = 5.35f;

    /** Frame in which the whirl opens, once the stones stand. */
    private static final int OPENS = 5;

    private record Piece(Display model, Transformation shape) {}

    /**
     * What a portal says about the place behind it.
     *
     * @param icon the mark over the gate; {@link Material#AIR} is a question mark
     * @param words the lines over it, as MiniMessage text
     */
    record Face(int tint, Material icon, String words) {
        /** The way out of a dungeon or a trial. */
        static final Face OUT = new Face(
                0xe8ecff,
                Material.OAK_DOOR,
                "<white><bold>Wyjdź</bold><newline><gray>Wracasz na plac<newline><yellow>stań tu chwilę");

        static Face of(Site site, String last) {
            return new Face(
                    site.tint(),
                    Portal.icon(site),
                    site.color + "<bold>" + site.label + "</bold><newline><gray>" + site.hint + "<newline><yellow>"
                            + last);
        }
    }

    private final Location foot;
    private final Face face;
    private final List<Entity> parts = new ArrayList<>();
    private final List<Piece> stones = new ArrayList<>();
    private final List<ItemDisplay> rings = new ArrayList<>();
    private final ItemStack[] shades = new ItemStack[Vortex.RINGS];
    private final ItemDisplay abyss, throat, lid, core;
    private final Display mark;
    private final int born;

    Portal(Location foot, int region, Face face, int now) {
        this.foot = foot;
        this.face = face;
        born = now;
        WildTheme theme = WildTheme.of(region);
        BlockData stone = Bukkit.createBlockData("minecraft:" + theme.frame());
        BlockData lamp = Bukkit.createBlockData("minecraft:" + theme.lamp());
        for (int i = 0; i < STONES; i++) {
            float a = (float) (2 * Math.PI * i / STONES);
            boolean light = i % 7 == 2 || i % 7 == 5;
            float size = light ? .7f : .62f, thick = light ? THICK + .14f : THICK;
            float x = RADIUS * (float) Math.cos(a), y = MIDDLE + RADIUS * (float) Math.sin(a);
            Quaternionf turn = new Quaternionf().rotateZ(a);
            // Every stone starts as a crumb on the ground under its place.
            stones.add(new Piece(
                    block(light ? lamp : stone, Solid.at(x, .1f, BACK, turn, .02f, .02f, .02f)),
                    Solid.at(x, y, BACK, turn, size, light ? .8f : .94f, thick)));
        }
        for (int side : new int[] {-1, 1})
            stones.add(new Piece(
                    block(stone, Solid.at(side * 1.75f, 0, BACK, new Quaternionf(), .02f, .02f, .02f)),
                    Solid.at(side * 1.75f, .35f, BACK, new Quaternionf(), 1.1f, .7f, THICK + .5f)));
        for (int i = 0; i < shades.length; i++) shades[i] = layer("arms", Vortex.shade(face.tint(), i));
        for (int i = 0; i < Vortex.RINGS; i++) rings.add(sheet(shades[i]));
        abyss = sheet(layer("abyss", Vortex.shade(face.tint(), 0)));
        throat = sheet(layer("throat", Vortex.shade(face.tint(), 0)));
        lid = sheet(layer("lid", Vortex.shade(face.tint(), 1)));
        core = sheet(layer("core", 0xffffff));
        mark = mark();
        parts.add(mark);
        words(WORDS, face.words());
    }

    /** A picture of {@code resourcepack/legendy_portal.py} in one colour. */
    private static ItemStack layer(String name, int color) {
        ItemStack stack = new ItemStack(Material.LEATHER_HORSE_ARMOR);
        stack.editMeta(LeatherArmorMeta.class, meta -> {
            meta.setColor(Color.fromRGB(color));
            meta.setItemModel(new NamespacedKey("mchosting", "legendy/portal/" + name));
        });
        return stack;
    }

    /** A flat round layer inside the gate, still closed to a point. */
    private ItemDisplay sheet(ItemStack picture) {
        ItemDisplay part = foot.getWorld().spawn(foot, ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(picture);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTransformation(flat(0, Vortex.END, 0));
        });
        parts.add(part);
        return part;
    }

    /** Places a layer: its radius in blocks, how deep behind the front of the gate it hangs, and its turn. */
    private static Transformation flat(double radius, double depth, double turn) {
        float size = Math.max(.02f, (float) (2 * radius));
        return new Transformation(
                new Vector3f(0, MIDDLE, (float) -depth),
                new Quaternionf().rotateZ((float) turn),
                new Vector3f(size, size, 1),
                new Quaternionf());
    }

    /** The item that stands for a kind of room, here and on the map. A mystery is a question mark instead. */
    static Material icon(Site site) {
        return switch (site) {
            case FIGHT -> Material.IRON_SWORD;
            case ELITE -> Material.WITHER_SKELETON_SKULL;
            case TREASURE -> Material.CHEST;
            case REST -> Material.CAMPFIRE;
            case MERCHANT -> Material.EMERALD;
            case GUARDIAN -> Material.IRON_AXE;
            case BOSS -> Material.DRAGON_HEAD;
            case MYSTERY -> Material.AIR;
        };
    }

    private Display mark() {
        // Over the opening like a keystone, so nothing stands in front of the whirl.
        Location at = foot.clone().add(0, KEYSTONE, .75);
        if (face.icon() == Material.AIR)
            return at.getWorld().spawn(at, TextDisplay.class, e -> {
                e.setPersistent(false);
                e.text(text("<yellow><bold>?"));
                e.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
                e.setBrightness(new Display.Brightness(15, 15));
                e.setTransformationMatrix(new Matrix4f().translate(0, -.32f, 0).scale(2.6f));
            });
        // Item displays show their front to the north; the party comes from the south.
        at.setYaw(180);
        return at.getWorld().spawn(at, ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(new ItemStack(face.icon()));
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setInterpolationDuration(5);
            e.setTransformationMatrix(new Matrix4f().scale(1.5f));
        });
    }

    private BlockDisplay block(BlockData data, Transformation shape) {
        BlockDisplay part = foot.getWorld().spawn(foot, BlockDisplay.class, e -> {
            e.setPersistent(false);
            e.setBlock(data);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTransformation(shape);
        });
        parts.add(part);
        return part;
    }

    private void words(float height, String message) {
        parts.add(foot.getWorld().spawn(foot.clone().add(0, height, 0), TextDisplay.class, e -> {
            e.setPersistent(false);
            e.text(text(message));
            e.setBillboard(Display.Billboard.VERTICAL);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setShadowed(true);
            e.setTransformationMatrix(new Matrix4f().scale(1.5f));
        }));
    }

    /** One frame: first the stones fly together one after another, then the whirl opens and keeps flowing inwards. */
    void step(int now) {
        int age = now - born;
        for (int i = 0; i < stones.size(); i++)
            if (age == 1 + i / 4) morph(stones.get(i).model, stones.get(i).shape, 7);
        if (age < OPENS) return;
        whirl(age - OPENS);
        if (mark instanceof ItemDisplay) {
            mark.setInterpolationDelay(0);
            mark.setTransformationMatrix(new Matrix4f()
                    .translate(0, .06f * (float) Math.sin(age * .35), 0)
                    .scale(1.1f));
        }
        // Sparks from around the gate are drawn into it.
        Location end = foot.clone().add(0, MIDDLE, -Vortex.END);
        for (int i = 0; i < 2; i++) {
            double a = Math.random() * 2 * Math.PI, far = 1.6 + Math.random();
            foot.getWorld()
                    .spawnParticle(
                            Particle.TRAIL,
                            foot.clone()
                                    .add(far * Math.cos(a), MIDDLE + .7 * far * Math.sin(a), 1.2 + 1.6 * Math.random()),
                            1,
                            0,
                            0,
                            0,
                            0,
                            new Particle.Trail(end, Color.fromRGB(face.tint()), 18 + (int) (Math.random() * 10)));
        }
    }

    private void whirl(int age) {
        // It opens from a point to its full size in three frames.
        double open = Math.min(1, (age + 1) / 3.0);
        for (int i = 0; i < rings.size(); i++) {
            Vortex.Ring ring = Vortex.ring(i, age);
            ItemDisplay part = rings.get(i);
            // Every item set is sent to the players again, so only when the ring moves on to the next shade.
            if (age % Vortex.PACE == 0) part.setItemStack(shades[ring.place()]);
            morph(part, flat(ring.radius() * open, ring.depth(), ring.turn()), ring.fresh() ? 0 : 5);
        }
        morph(abyss, flat(1.9 * open, Vortex.END + .05, age * Vortex.SPIN / 3), 5);
        morph(throat, flat(1.9 * open, .5, age * Vortex.SPIN), 5);
        morph(lid, flat(1.9 * open, Vortex.END + .06, 0), 5);
        morph(core, flat(.62 * open * (1 + .08 * Math.sin(age * .6)), Vortex.END - .02, 0), 5);
    }

    private static void morph(Display display, Transformation shape, int ticks) {
        display.setInterpolationDelay(0);
        display.setInterpolationDuration(ticks);
        display.setTransformation(shape);
    }

    void remove() {
        parts.forEach(Entity::remove);
        parts.clear();
    }
}
