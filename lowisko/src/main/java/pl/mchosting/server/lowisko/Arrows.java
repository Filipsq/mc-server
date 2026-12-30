package pl.mchosting.server.lowisko;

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
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Golden arrows that lie on the planks or on the water and run to where the player should go, and a big one that turns over
 * that place. Only the player they are for sees them. The same arrows lead new players of the Legends.
 */
final class Arrows {

    /** Blocks between two arrows, how many there are at most, and how high over the ground they lie. */
    private static final double SPACING = 2.2;

    private static final int MOST = 16;
    private static final double LIFT = 0.08;

    /** Every sixth arrow is lit, and the light runs towards the goal. */
    private static final int WAVE = 6;

    private static final int FRAME = 5;

    /** The third arrow from the player says where to go; so many degrees beside where they look it is not on the screen. */
    private static final int THIRD = 3;

    private static final double SIDE = 70;

    private static final class Tile {
        private TextDisplay display;
        private int light = -1;
    }

    private final Plugin plugin;
    private final Player player;
    private final Map<Integer, Tile> tiles = new HashMap<>();
    private List<Vector> way = List.of();
    private float size = 1;
    private ItemDisplay pointer;
    private Location goal;
    private int ticks;
    private boolean behind;

    Arrows(Plugin plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
    }

    /**
     * Lays the way.
     *
     * @param corners the places where it turns, the goal last; the player's own place comes before them by itself
     * @param big how big the arrows are, 1 on the ground
     */
    void lay(List<Vector> corners, float big) {
        way = List.copyOf(corners);
        size = big;
    }

    /** Hangs the big arrow over a place, null for none. */
    void over(Location place) {
        if (goal != null && place != null && goal.distanceSquared(place) < 0.01) {
            return;
        }
        if (pointer != null) {
            pointer.remove();
            pointer = null;
        }
        goal = place == null ? null : place.clone();
    }

    /** Neither a way nor a goal. */
    void clear() {
        way = List.of();
        over(null);
    }

    /** Whether the player looks away from where the next arrows lie. */
    boolean behind() {
        return behind;
    }

    void tick() {
        ticks++;
        if (ticks % FRAME != 0) {
            return;
        }
        Set<Integer> wanted = new HashSet<>();
        int frame = ticks / FRAME;
        List<Mark> marks = marks();
        behind = !marks.isEmpty() && beside(marks.get(Math.max(0, marks.size() - THIRD)).at) > SIDE;
        for (Mark mark : marks) {
            if (!mark.at.isChunkLoaded()) {
                continue;
            }
            wanted.add(mark.number);
            Tile tile = tiles.computeIfAbsent(mark.number, key -> new Tile());
            if (tile.display == null || tile.display.isDead()) {
                tile.display = tile(mark.at);
                tile.light = -1;
            } else {
                tile.display.teleport(mark.at);
            }
            int wave = Math.floorMod(mark.number + frame, WAVE);
            int light = wave == 0 ? 2 : wave == 5 ? 1 : 0;
            if (light != tile.light) {
                tile.light = light;
                tile.display.setInterpolationDelay(0);
                tile.display.setInterpolationDuration(FRAME);
                tile.display.setTextOpacity((byte) (light == 2 ? 255 : light == 1 ? 215 : 165));
                tile.display.setTransformation(flat(light == 2 ? 1.18f : 1));
            }
        }
        tiles.entrySet().removeIf(entry -> {
            if (wanted.contains(entry.getKey())) {
                return false;
            }
            entry.getValue().display.remove();
            // The one under the feet: the nearer the goal, the higher the note.
            if (size == 1 && entry.getKey() >= wanted.size() && !way.isEmpty()) {
                Sounds.arrow(player, 1 - Math.min(1, entry.getKey() / 26.0));
            }
            return true;
        });
        point(frame);
    }

    private void point(int frame) {
        if (goal == null || !goal.isChunkLoaded()) {
            return;
        }
        if (pointer == null || pointer.isDead()) {
            pointer = goal.getWorld().spawn(goal, ItemDisplay.class, display -> {
                hide(display);
                ItemStack item = ItemStack.of(Material.SPECTRAL_ARROW);
                if (player.hasResourcePack()) {
                    item.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "legendy/plaza/arrow")));
                }
                display.setItemStack(item);
                display.setGlowing(true);
                display.setGlowColorOverride(Color.fromRGB(0xFFC93C));
                display.setViewRange(3);
                display.setTransformationMatrix(new Matrix4f().scale(0.02f));
            });
            player.showEntity(plugin, pointer);
        }
        // From far away it is bigger, so that it can be seen from the other end of the pier too; right beside it, it
        // must not hide
        // what it points at.
        float big = (float) Math.clamp(goal.distance(player.getEyeLocation()) / 11, 0.6, 5);
        pointer.setInterpolationDelay(0);
        pointer.setInterpolationDuration(FRAME);
        pointer.setTransformationMatrix(new Matrix4f()
                .translate(0, 0.7f * (big - 1) + 0.2f * big * (float) Math.sin(frame * 0.75), 0)
                .rotateY(frame * 0.32f)
                .scale(big * 1.5f));
    }

    private record Mark(int number, Location at) {}

    /** Counted from the goal, so those far ahead stay where they are while the player walks. */
    private List<Mark> marks() {
        if (way.isEmpty()) {
            return List.of();
        }
        List<Vector> all = new ArrayList<>();
        all.add(player.getLocation().toVector().setY(way.getFirst().getY()));
        all.addAll(way.subList(next(all.getFirst(), way), way.size()));
        List<Mark> marks = new ArrayList<>();
        double gap = SPACING * size;
        double ahead = gap * 0.75;
        int number = 0;
        for (int i = all.size() - 1; i > 0; i--) {
            Vector to = all.get(i);
            Vector step = to.clone().subtract(all.get(i - 1));
            double length = step.length();
            if (length < 1e-6) {
                continue;
            }
            step.multiply(1 / length);
            for (; ahead <= length; ahead += gap) {
                Location at = to.clone()
                        .subtract(step.clone().multiply(ahead))
                        .toLocation(player.getWorld())
                        .add(0, LIFT, 0);
                // A text that lies on its back points away from where it faces.
                at.setYaw((float) Math.toDegrees(Math.atan2(step.getX(), -step.getZ())));
                marks.add(new Mark(number++, at));
            }
            ahead -= length;
        }
        List<Mark> near = marks.size() > MOST ? marks.subList(marks.size() - MOST, marks.size()) : marks;
        return near.stream()
                .filter(mark -> Math.hypot(mark.at.getX() - player.getX(), mark.at.getZ() - player.getZ()) > 1.2 * size)
                .toList();
    }

    /** Degrees between where the player looks and a place. */
    private double beside(Location place) {
        return Math.abs(Instruments.off(player.getX(), player.getZ(), player.getYaw(), place.getX(), place.getZ()));
    }

    /** The place so many blocks from the beginning of a way, or its end if it is shorter. */
    static Vector along(List<Vector> way, double blocks) {
        double left = blocks;
        for (int i = 1; i < way.size(); i++) {
            Vector step = way.get(i).clone().subtract(way.get(i - 1));
            double length = step.length();
            if (length >= left && length > 0) {
                return way.get(i - 1).clone().add(step.multiply(left / length));
            }
            left -= length;
        }
        return way.getLast();
    }

    /** The number of the corner that comes next for somebody at a place: those behind them already are left out. */
    static int next(Vector at, List<Vector> way) {
        int next = 0;
        double least = Double.MAX_VALUE;
        for (int i = 0; i < way.size(); i++) {
            double far = aside(at, way.get(Math.max(0, i - 1)), way.get(i));
            if (far <= least) {
                least = far;
                next = i;
            }
        }
        return next;
    }

    /** How far a place is from a line between two others. */
    private static double aside(Vector at, Vector from, Vector to) {
        Vector line = to.clone().subtract(from);
        double length = line.lengthSquared();
        double part = length < 1e-9 ? 0 : Math.clamp(at.clone().subtract(from).dot(line) / length, 0, 1);
        return at.distance(from.clone().add(line.multiply(part)));
    }

    private TextDisplay tile(Location at) {
        TextDisplay tile = at.getWorld().spawn(at, TextDisplay.class, display -> {
            hide(display);
            display.text(
                    player.hasResourcePack()
                            ? Component.text("\uE000", NamedTextColor.WHITE).font(LessonBar.FONT)
                            : Texts.text("<#ffc93c><b>▲"));
            display.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            display.setTeleportDuration(FRAME);
            display.setTextOpacity((byte) 90);
            display.setViewRange(2);
            display.setTransformation(flat(1));
        });
        player.showEntity(plugin, tile);
        return tile;
    }

    private static void hide(Display display) {
        display.setPersistent(false);
        display.setVisibleByDefault(false);
        display.setBrightness(new Display.Brightness(15, 15));
    }

    /** On its back; 1 is a little more than a block. */
    private Transformation flat(float times) {
        float scale = times * size * (player.hasResourcePack() ? 1.7f : 7);
        return new Transformation(
                new Vector3f(),
                new Quaternionf().rotateX((float) -Math.PI / 2),
                new Vector3f(scale, scale, scale),
                new Quaternionf());
    }

    /** Takes everything away at once. */
    void hide() {
        clear();
        tiles.values().forEach(tile -> tile.display.remove());
        tiles.clear();
    }
}
