package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.text;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import pl.mchosting.server.legendy.Chart.Site;

/**
 * The map of the dungeon as an old parchment in a wooden frame, hung over the portals: the way so far in green, the
 * portals the party may take now in orange, everything further in faded ink. Lanes are in the same order as the
 * portals below, so the left road on the map is the portal on the left.
 */
final class MapBoard {
    /** World height of the lower edge: above the signs of the portals. */
    static final double BASE = 72;

    private static final float LANE = 3.1f, WIDE = 10.4f, FOOT = 1.3f;

    private final Chart chart;
    /** The distance between two floors on the paper and the height of the board. */
    private final float rise, high;

    private final Location origin;
    private final List<Entity> parts = new ArrayList<>();
    private final List<Display> choices = new ArrayList<>();

    /**
     * @param origin the middle of the lower edge
     * @param trail the rooms entered so far, as floor and lane
     * @param exits lanes of the next floor the party may go to
     */
    MapBoard(Location origin, Chart chart, List<int[]> trail, int[] exits) {
        this.origin = origin;
        this.chart = chart;
        rise = chart.lesson ? 2 : 1.16f;
        high = FOOT + chart.length() * rise + 1.5f;
        int[] here = trail.isEmpty() ? new int[] {Chart.ENTRANCE, Chart.MIDDLE} : trail.getLast();
        // White terracotta is the colour of old paper; the frame is dark wood with corners of gold.
        slab(Material.WHITE_TERRACOTTA, 0, high / 2, -.12f, WIDE, high, .1f, 0, 11);
        for (int side : new int[] {-1, 1}) {
            slab(Material.STRIPPED_DARK_OAK_WOOD, side * WIDE / 2, high / 2, -.1f, .35f, high + .35f, .3f, 0, 11);
            slab(Material.STRIPPED_DARK_OAK_WOOD, 0, high / 2 + side * high / 2, -.1f, WIDE, .35f, .28f, 0, 11);
            for (int up : new int[] {-1, 1})
                slab(Material.GOLD_BLOCK, side * WIDE / 2, high / 2 + up * high / 2, -.1f, .5f, .5f, .4f, 0, 15);
        }
        for (int lane = 0; lane < Chart.LANES; lane++)
            if (chart.site(0, lane) != null)
                road(
                        Chart.ENTRANCE,
                        Chart.MIDDLE,
                        0,
                        lane,
                        ink(trail, here, exits, Chart.ENTRANCE, Chart.MIDDLE, lane));
        for (int floor = 0; floor < Chart.FLOORS; floor++)
            for (int lane = 0; lane < Chart.LANES; lane++) {
                Site site = chart.site(floor, lane);
                if (site == null) continue;
                boolean choice = floor == chart.after(here[0]) && has(exits, lane);
                room(site, floor, lane, choice, here[0] == floor && here[1] == lane, visited(trail, floor, lane));
                if (floor < Chart.FLOORS - 1)
                    for (int to = 0; to < Chart.LANES; to++)
                        if (chart.linked(floor, lane, to))
                            road(floor, lane, chart.after(floor), to, ink(trail, here, exits, floor, lane, to));
            }
        if (here[0] == Chart.ENTRANCE) spot(0, y(Chart.ENTRANCE));
        parts.add(origin.getWorld().spawn(origin.clone().add(0, high - 1.15, .1), TextDisplay.class, e -> {
            e.setPersistent(false);
            e.text(text("<#5a3a1c><bold>MAPA LOCHU"));
            e.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTransformationMatrix(new Matrix4f().scale(2.2f));
        }));
    }

    private static float x(int lane) {
        return (lane - Chart.MIDDLE) * LANE;
    }

    private float y(int floor) {
        if (floor == Chart.ENTRANCE) return .5f;
        return FOOT + (chart.number(floor) - 1) * rise + (floor == Chart.BOSS_FLOOR ? .1f : 0);
    }

    private static boolean has(int[] lanes, int lane) {
        for (int other : lanes) if (other == lane) return true;
        return false;
    }

    private static boolean visited(List<int[]> trail, int floor, int lane) {
        if (floor == Chart.ENTRANCE) return true;
        for (int[] step : trail) if (step[0] == floor && step[1] == lane) return true;
        return false;
    }

    private Material ink(List<int[]> trail, int[] here, int[] exits, int floor, int lane, int to) {
        if (visited(trail, floor, lane) && visited(trail, chart.after(floor), to)) return Material.GREEN_CONCRETE;
        if (floor == here[0] && lane == here[1] && has(exits, to)) return Material.ORANGE_CONCRETE;
        return Material.BROWN_TERRACOTTA;
    }

    /** A room: a seal in the colour of its kind with its mark on it. */
    private void room(Site site, int floor, int lane, boolean choice, boolean here, boolean visited) {
        float x = x(lane), y = y(floor), size = site == Site.BOSS ? 1.05f : choice ? .92f : .8f;
        float turn = (float) Math.PI / 4;
        Material rim = choice
                ? Material.ORANGE_CONCRETE
                : visited
                        ? Material.LIME_CONCRETE
                        : site == Site.BOSS ? Material.RED_CONCRETE : Material.BROWN_CONCRETE;
        Display seal = slab(rim, x, y, .02f, size, size, .08f, turn, choice || here ? 15 : 11);
        slab(Material.WHITE_CONCRETE, x, y, .06f, size * .8f, size * .8f, .06f, turn, 12);
        if (choice) choices.add(seal);
        if (here) spot(x, y);
        float mark = size * 1.05f;
        Location at = origin.clone().add(x, y, .14);
        if (site == Site.MYSTERY) {
            parts.add(at.getWorld().spawn(at, TextDisplay.class, e -> {
                e.setPersistent(false);
                e.text(text("<#7a35c8><bold>?"));
                e.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
                e.setBrightness(new Display.Brightness(15, 15));
                e.setTransformationMatrix(
                        new Matrix4f().translate(0, -mark * .5f, 0).scale(mark * 4));
            }));
            return;
        }
        // Item displays show their front to the north; the party reads the map from the south.
        at.setYaw(180);
        parts.add(at.getWorld().spawn(at, ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(new ItemStack(Portal.icon(site)));
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setBrightness(new Display.Brightness(15, 15));
            // Pressed flat, so blocks and heads look drawn on the paper.
            e.setTransformationMatrix(new Matrix4f().scale(mark, mark, .2f));
        }));
    }

    /** The marker of where the party stands. */
    private void spot(float x, float y) {
        Display marker = slab(Material.RED_CONCRETE, x, y + .7f, .12f, .24f, .24f, .1f, (float) Math.PI / 4, 15);
        marker.setGlowing(true);
        marker.setGlowColorOverride(Color.fromRGB(0xff5040));
    }

    /** A dotted road between two rooms. */
    private void road(int fromFloor, int from, int toFloor, int to, Material ink) {
        float x0 = x(from), y0 = y(fromFloor), dx = x(to) - x0, dy = y(toFloor) - y0;
        float length = (float) Math.hypot(dx, dy), gap = fromFloor == Chart.ENTRANCE ? .12f : .62f;
        float turn = (float) Math.atan2(dy, dx);
        int dashes = Math.max(1, Math.round((length - gap - .62f) / .42f));
        float step = (length - gap - .62f) / dashes;
        for (int i = 0; i < dashes; i++) {
            float at = (gap + (i + .5f) * step) / length;
            slab(ink, x0 + dx * at, y0 + dy * at, 0, step * .62f, .1f, .06f, turn, 13);
        }
    }

    private Display slab(
            Material material, float x, float y, float z, float w, float h, float d, float turn, int light) {
        BlockDisplay part = origin.getWorld().spawn(origin, BlockDisplay.class, e -> {
            e.setPersistent(false);
            e.setBlock(material.createBlockData());
            e.setBrightness(new Display.Brightness(light, light));
            e.setTransformation(Solid.at(x, y, z, new Quaternionf().rotateZ(turn), w, h, d));
        });
        parts.add(part);
        return part;
    }

    /** The rooms the party can choose from blink slowly. */
    void step(int now) {
        if (now % 3 != 0) return;
        for (Display seal : choices) {
            int light = now % 6 == 0 ? 15 : 9;
            seal.setBrightness(new Display.Brightness(light, light));
        }
    }

    void remove() {
        parts.forEach(Entity::remove);
        parts.clear();
        choices.clear();
    }
}
