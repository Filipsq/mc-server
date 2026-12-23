package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A thing made of blocks that belongs to an animal of a {@link ZoneEvent}: a parachute, a thread, a load, a burrow or
 * a portal. It unfolds, follows its animal or stays where it is, and folds up again. Shots fly through it.
 */
final class EventProp {

    static final String TAG = "lowy_wydarzenie";

    /** Ticks a thing takes to unfold, and to fold up. */
    private static final int FOLDING = 8;
    /** The client has to know a display before it can change its size smoothly. */
    private static final int KNOWN = 2;
    /** Displays glide between their places as smoothly as animals do. */
    private static final int GLIDE = 3;
    /** Smaller turns of a load are not worth telling the clients. */
    private static final double TURN = 2;

    private static final Matrix4f NOTHING = new Matrix4f().scale(.001f);

    private static final List<Material> STRIPES = List.of(
            Material.RED_WOOL,
            Material.LIGHT_BLUE_WOOL,
            Material.YELLOW_WOOL,
            Material.LIME_WOOL,
            Material.ORANGE_WOOL,
            Material.MAGENTA_WOOL);

    /** One block of a thing, placed as seen from the thing's own place. */
    record Part(Material block, Matrix4f shape) {}

    /** The whole thing moves with this empty display, on which the blocks ride. */
    private final BlockDisplay middle;

    private final List<BlockDisplay> blocks = new ArrayList<>();
    private final List<Matrix4f> shapes = new ArrayList<>();
    private int age;
    private int foldedAt = -1;

    EventProp(Location at, List<Part> parts) {
        middle = display(at);
        for (Part part : parts) {
            BlockDisplay block = display(at);
            block.setBlock(part.block().createBlockData());
            block.setTransformationMatrix(NOTHING);
            middle.addPassenger(block);
            blocks.add(block);
            shapes.add(part.shape());
        }
    }

    private static BlockDisplay display(Location at) {
        return at.getWorld().spawn(at, BlockDisplay.class, display -> {
            display.setPersistent(false);
            display.addScoreboardTag(TAG);
            display.setTeleportDuration(GLIDE);
            display.setInterpolationDuration(FOLDING);
            display.setBrightness(new Display.Brightness(13, 15));
        });
    }

    /** Out of the player's sight for as long as they do not see its animal either. */
    void show(Plugin plugin, Player player, boolean visible) {
        if (player.canSee(middle) == visible) return;
        show(plugin, player, middle, visible);
        for (BlockDisplay block : blocks) show(plugin, player, block, visible);
    }

    private static void show(Plugin plugin, Player player, BlockDisplay display, boolean visible) {
        if (visible) player.showEntity(plugin, display);
        else player.hideEntity(plugin, display);
    }

    /** A tick of folding and unfolding. False once nothing is left of the thing. */
    boolean tick() {
        age++;
        if (foldedAt >= 0 && age >= foldedAt) {
            remove();
            return false;
        }
        if (age == KNOWN && foldedAt < 0) {
            for (int i = 0; i < blocks.size(); i++) shape(i, shapes.get(i));
        }
        return true;
    }

    /** Moves the thing, turned the way its animal looks. */
    void follow(Location at) {
        float turned = middle.getLocation().getYaw();
        middle.teleport(at);
        if (Math.abs(Math.IEEEremainder(at.getYaw() - turned, 360)) > TURN) {
            for (BlockDisplay block : blocks) block.setRotation(at.getYaw(), 0);
        }
    }

    /** Changes the shape of its only block, for a thread. */
    void stretch(Matrix4f shape) {
        if (foldedAt >= 0) return;
        shapes.set(0, shape);
        if (age <= KNOWN) return;
        // Once it hangs, the thread is as quick as its animal.
        if (age > KNOWN + FOLDING) blocks.getFirst().setInterpolationDuration(GLIDE);
        shape(0, shape);
    }

    void fold() {
        if (foldedAt >= 0) return;
        foldedAt = age + FOLDING;
        for (int i = 0; i < blocks.size(); i++) {
            blocks.get(i).setInterpolationDuration(FOLDING);
            shape(i, NOTHING);
        }
    }

    private void shape(int i, Matrix4f shape) {
        BlockDisplay block = blocks.get(i);
        block.setInterpolationDelay(0);
        block.setTransformationMatrix(shape);
    }

    void remove() {
        blocks.forEach(BlockDisplay::remove);
        middle.remove();
    }

    // ---- the things: x to the left of the way they look, y up, z ahead ----

    /** A box with its middle at {@code x, y, z}. */
    private static Part box(Material block, double x, double y, double z, double wide, double high, double deep) {
        return box(block, x, y, z, new Quaternionf(), wide, high, deep);
    }

    private static Part box(
            Material block, double x, double y, double z, Quaternionf turn, double wide, double high, double deep) {
        return new Part(
                block,
                new Matrix4f()
                        .translate((float) x, (float) y, (float) z)
                        .rotate(turn)
                        .scale((float) wide, (float) high, (float) deep)
                        .translate(-.5f, -.5f, -.5f));
    }

    /** The shape of a line from one place to another. */
    static Matrix4f line(Vector3f from, Vector3f to, double thick) {
        Vector3f way = new Vector3f(to).sub(from);
        float length = Math.max(.01f, way.length());
        return new Matrix4f()
                .translate(new Vector3f(from).add(to).mul(.5f))
                .rotate(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), way.div(length)))
                .scale((float) thick, length, (float) thick)
                .translate(-.5f, -.5f, -.5f);
    }

    /** A parachute over a chicken {@code size} times as big as a usual one. */
    static List<Part> parachute(int number, double size) {
        List<Part> parts = new ArrayList<>();
        double wide = .35 + .62 * size;
        double top = .7 * size + 1.35 * wide;
        Material stripe = STRIPES.get(number % STRIPES.size());
        parts.add(box(stripe, 0, top, 0, 1.05 * wide, .13 * wide, 1.05 * wide));
        for (int side = 0; side < 4; side++) {
            double angle = side * Math.PI / 2;
            double out = .79 * wide;
            // Each side hangs from an edge of the top.
            Quaternionf turn = new Quaternionf().rotationY((float) angle).rotateZ(-.56f);
            parts.add(box(
                    side % 2 == 0 ? Material.WHITE_WOOL : stripe,
                    out * Math.cos(angle),
                    top - .17 * wide,
                    -out * Math.sin(angle),
                    turn,
                    .64 * wide,
                    .12 * wide,
                    1.05 * wide));
            Vector3f edge = new Vector3f((float) (1.05 * wide * Math.cos(angle)), (float) (top - .33 * wide), (float)
                    (-1.05 * wide * Math.sin(angle)));
            parts.add(new Part(
                    Material.WHITE_CONCRETE, line(new Vector3f(0, (float) (.62 * size), 0), edge, .02 + .01 * size)));
        }
        return parts;
    }

    /** A thread; {@link #stretch} says from where to where. */
    static List<Part> thread() {
        return List.of(new Part(Material.WHITE_WOOL, new Matrix4f(NOTHING)));
    }

    /** What a camel {@code size} times as big as a usual one carries; the first one of the caravan has the gold. */
    static List<Part> load(int number, double size) {
        boolean gold = ZoneEvent.leads(number);
        Material cloth = gold ? Material.PURPLE_WOOL : STRIPES.get(number % STRIPES.size());
        List<Part> parts = new ArrayList<>();
        for (int side = -1; side <= 1; side += 2) {
            parts.add(box(cloth, side * .5 * size, 1.72 * size, 0, .07 * size, .66 * size, .95 * size));
            parts.add(box(
                    Material.BARREL, side * .74 * size, 1.62 * size, .02 * size, .42 * size, .52 * size, .66 * size));
        }
        parts.add(box(cloth, 0, 2.03 * size, 0, 1.06 * size, .07 * size, .95 * size));
        if (gold) {
            parts.add(box(Material.GOLD_BLOCK, 0, 2.55 * size, 0, .5 * size, .5 * size, .5 * size));
            parts.add(box(
                    Material.RAW_GOLD_BLOCK, .24 * size, 2.22 * size, .42 * size, .34 * size, .34 * size, .34 * size));
            parts.add(
                    box(Material.GOLD_BLOCK, -.2 * size, 2.22 * size, -.44 * size, .36 * size, .36 * size, .36 * size));
        } else {
            Material bundle = number % 3 == 0
                    ? Material.HAY_BLOCK
                    : number % 3 == 1 ? Material.TERRACOTTA : Material.CUT_SANDSTONE;
            parts.add(box(bundle, 0, 2.5 * size, 0, .46 * size, .4 * size, .6 * size));
        }
        return parts;
    }

    /** A hole in the ground with what was dug out of it around, for an animal {@code size} blocks wide. */
    static List<Part> burrow(double size) {
        List<Part> parts = new ArrayList<>();
        parts.add(box(Material.BLACK_CONCRETE, 0, .02, 0, new Quaternionf().rotationY(.785f), size, .05, size));
        parts.add(box(Material.BLACK_CONCRETE, 0, .03, 0, size, .05, size));
        int heaps = 8;
        for (int i = 0; i < heaps; i++) {
            double angle = 2 * Math.PI * i / heaps;
            double lump = size * (.34 + .16 * ShotKit.noise(i, 1));
            parts.add(box(
                    i % 3 == 1 ? Material.COARSE_DIRT : Material.SNOW_BLOCK,
                    .74 * size * Math.cos(angle),
                    .1 * size,
                    .74 * size * Math.sin(angle),
                    new Quaternionf().rotationXYZ((float) (ShotKit.noise(i, 2) * .5), i * .9f, (float)
                            (ShotKit.noise(i, 3) * .5)),
                    lump,
                    lump * .8,
                    lump));
        }
        return parts;
    }

    /** A portal {@code wide} blocks wide inside and twice as high, standing across the way it looks. */
    static List<Part> portal(double wide) {
        List<Part> parts = new ArrayList<>();
        double block = wide / 2;
        for (int row = 0; row < 4; row++) {
            for (int side = -1; side <= 1; side += 2) {
                Material stone = (row + side) % 3 == 0 ? Material.OBSIDIAN : Material.CRYING_OBSIDIAN;
                parts.add(box(stone, side * 1.5 * block, (row + .5) * block, 0, block, block, block));
            }
        }
        for (int column = 0; column < 4; column++) {
            Material stone = column % 3 == 0 ? Material.OBSIDIAN : Material.CRYING_OBSIDIAN;
            parts.add(box(stone, (column - 1.5) * block, 4.5 * block, 0, block, block, block));
        }
        for (int half = 0; half < 2; half++) {
            parts.add(box(Material.NETHER_PORTAL, 0, (half + .5) * wide, 0, wide, wide, block));
        }
        return parts;
    }
}
