package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The golden arrows of the tutorial in the world: a row of them on the ground that runs to the place the player should
 * go to, and a large one that turns over that place. A learner is always alone in their Colosseum and in the short
 * dungeon, so nobody else ever sees them.
 */
final class Guide {
    /** Distance between two arrows on the ground, how many there are at most, and how high over it they lie. */
    static final double SPACING = 1.7;

    static final int MOST = 18;
    private static final double LIFT = .1;

    /** Every sixth arrow is lit, and the light runs towards the goal. */
    private static final int WAVE = 6;

    private static final int FRAME = 5;
    private static final Color GOLD = Color.fromRGB(0xFFC93C);

    /** An arrow on the ground: {@code key} is the same as long as it is the same one. */
    record Mark(int key, Location at) {}

    private static final class Tile {
        TextDisplay display;
        Location at;
        int light = -1;
    }

    private final boolean pack;
    private final Map<Integer, Tile> tiles = new HashMap<>();
    private final List<ItemDisplay> pointers = new ArrayList<>();
    private List<Location> targets = List.of();

    Guide(boolean pack) {
        this.pack = pack;
    }

    /** The marks of a way over the plaza, in the lobby whose middle is {@code center}. */
    static List<Mark> marks(List<Trail.Step> steps, Location center) {
        return steps.stream()
                .map(step -> mark(step.number(), center.clone().add(step.x(), LIFT, step.z()), step.dx(), step.dz()))
                .toList();
    }

    /** Straight from the player to a place that can be seen: {@code way} tells several of them apart. */
    static List<Mark> straight(int way, Location from, Location to) {
        double dx = to.getX() - from.getX(), dz = to.getZ() - from.getZ(), length = Math.hypot(dx, dz);
        List<Mark> marks = new ArrayList<>();
        int number = 0;
        for (double left = SPACING; left < length - 1.2; left += SPACING, number++)
            marks.add(mark(
                    way * 1000 + number,
                    to.clone().add(-dx / length * left, LIFT, -dz / length * left),
                    dx / length,
                    dz / length));
        // The nearest ones first, as far ahead as on the plaza.
        return marks.size() > MOST ? marks.subList(marks.size() - MOST, marks.size()) : marks;
    }

    private static Mark mark(int key, Location at, double dx, double dz) {
        // A text that lies on its back points away from where it faces.
        at.setYaw((float) Math.toDegrees(Math.atan2(dx, -dz)));
        at.setPitch(0);
        return new Mark(key, at);
    }

    /**
     * Lays these arrows on the ground, moves those that are there already and takes the others away.
     *
     * @return whether all of them lie there; a part of the world that is not loaded yet has none
     */
    boolean lay(List<Mark> marks) {
        Set<Integer> wanted = new HashSet<>();
        for (Mark mark : marks) {
            if (!mark.at.isChunkLoaded()) continue;
            wanted.add(mark.key);
            Tile tile = tiles.computeIfAbsent(mark.key, key -> new Tile());
            if (tile.display == null || !tile.display.isValid()) {
                tile.display = tile(mark.at);
                tile.light = -1;
            } else if (tile.at.distanceSquared(mark.at) > .0004 || Math.abs(tile.at.getYaw() - mark.at.getYaw()) > 1)
                tile.display.teleport(mark.at);
            tile.at = mark.at;
        }
        tiles.entrySet().removeIf(entry -> {
            if (wanted.contains(entry.getKey())) return false;
            entry.getValue().display.remove();
            return true;
        });
        return wanted.size() == marks.size();
    }

    private TextDisplay tile(Location at) {
        return at.getWorld().spawn(at, TextDisplay.class, e -> {
            e.setPersistent(false);
            e.text(
                    pack
                            ? Component.text(TutorialArt.CHEVRON, NamedTextColor.WHITE)
                                    .font(TutorialArt.FONT)
                            : LegendStyle.text("<#FFC93C><bold>▲"));
            e.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTeleportDuration(FRAME);
            e.setTextOpacity((byte) 90);
            e.setTransformation(flat(1));
        });
    }

    /** On its back; {@code size} 1 is a little more than a block. */
    private Transformation flat(float size) {
        float scale = size * (pack ? 1.7f : 7);
        return new Transformation(
                new Vector3f(),
                new Quaternionf().rotateX((float) -Math.PI / 2),
                new Vector3f(scale, scale, scale),
                new Quaternionf());
    }

    /** Puts an arrow over each of these places, given by the point it hangs above. */
    void over(List<Location> places) {
        boolean same = places.size() == targets.size();
        for (int i = 0; same && i < places.size(); i++)
            same = places.get(i).getWorld() == targets.get(i).getWorld()
                    && places.get(i).distanceSquared(targets.get(i)) < .01;
        // A place in a part of the world that is not loaded yet gets its arrow later.
        if (same && pointers.size() == places.size() && pointers.stream().allMatch(Entity::isValid)) return;
        pointers.forEach(Entity::remove);
        pointers.clear();
        targets = places;
        for (Location place : places) if (place.isChunkLoaded()) pointers.add(pointer(place));
    }

    private ItemDisplay pointer(Location at) {
        return at.getWorld().spawn(at, ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(pack ? Plaza.model("plaza/arrow", "Tutaj") : new ItemStack(Material.SPECTRAL_ARROW));
            e.setBrightness(new Display.Brightness(15, 15));
            // The outline shows it through walls and trees too.
            e.setGlowing(true);
            e.setGlowColorOverride(GOLD);
            e.setViewRange(2);
            e.setTransformationMatrix(new Matrix4f().scale(.02f));
        });
    }

    /**
     * One frame: the light runs along the way and the arrows over the goal turn, rising and falling. From far away they
     * are larger, so that {@code eye} sees them from the other end of the plaza too.
     */
    void step(int frame, Location eye) {
        for (var entry : tiles.entrySet()) {
            Tile tile = entry.getValue();
            int wave = Math.floorMod(entry.getKey() + frame, WAVE), light = wave == 0 ? 2 : wave == 5 ? 1 : 0;
            if (light == tile.light) continue;
            tile.light = light;
            tile.display.setInterpolationDelay(0);
            tile.display.setInterpolationDuration(FRAME);
            tile.display.setTextOpacity((byte) (light == 2 ? 255 : light == 1 ? 215 : 165));
            tile.display.setTransformation(flat(light == 2 ? 1.18f : 1));
        }
        for (ItemDisplay pointer : pointers) {
            pointer.setInterpolationDelay(0);
            pointer.setInterpolationDuration(FRAME);
            Location at = pointer.getLocation();
            float size = at.getWorld() == eye.getWorld() ? size(at.distance(eye)) : 1;
            Matrix4f shape = new Matrix4f()
                    .translate(0, .7f * (size - 1) + .2f * size * (float) Math.sin(frame * .75), 0)
                    .rotateY(frame * .32f)
                    .scale(size);
            pointer.setTransformationMatrix(pack ? shape.scale(1.5f) : shape.rotateZ((float) Math.toRadians(-135)));
        }
    }

    /** How large an arrow over a goal is, seen from this far away. */
    static float size(double distance) {
        return (float) Math.clamp(distance / 11, 1, 5);
    }

    void hide() {
        lay(List.of());
        over(List.of());
    }
}
