package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Gates of two buoys on the way out to the sea, for {@link ArrowLesson}: over the next one stand pillars of light, and it
 * plays a note when the boat is past it. Nobody has to hit them.
 */
final class ArrowGates {

    /** The way around the head of the pier and the rocks. */
    static final List<Track.Gate> WAY =
            gates(new double[][] {{-28, -24}, {-46, -41}, {-70, -52}, {-95, -57}, {-120, -60}});

    private static final double HALF = 4.5;
    private static final int GOLD = 0xFFC93C;
    private static final int GREEN = 0x5CF08A;
    private static final float TALL = 9;
    private static final float SLIM = 1.5f;
    private static final int ROCK = 4;

    private record Shown(ItemDisplay buoy, ItemDisplay light) {}

    private final LowiskoPlugin game;
    private final Player player;
    private final List<Shown> shown = new ArrayList<>();
    private int next;
    private int ticks;

    ArrowGates(LowiskoPlugin game, Player player) {
        this.game = game;
        this.player = player;
        for (int i = 0; i < WAY.size(); i++) {
            Track.Gate gate = WAY.get(i);
            int number = i;
            for (int side = -1; side <= 1; side += 2) {
                String model = side < 0 ? "wyscig_boja_lewa" : "wyscig_boja_prawa";
                ItemDisplay buoy = own(gate.buoyX(side), gate.buoyZ(side), Vessel.item(game, model), display -> {
                    display.setBrightness(new Display.Brightness(12, 15));
                    display.setInterpolationDuration(ROCK);
                    display.setTransformation(RaceShow.rocks(number * 13, 1.7f));
                });
                ItemStack beam = Vessel.item(game, "wyscig_slup");
                beam.editMeta(meta -> {
                    var data = meta.getCustomModelDataComponent();
                    data.setColors(List.of(Color.fromRGB(number == WAY.size() - 1 ? GREEN : GOLD)));
                    meta.setCustomModelDataComponent(data);
                });
                ItemDisplay light = own(gate.buoyX(side), gate.buoyZ(side), beam, display -> {
                    display.setBrightness(new Display.Brightness(15, 15));
                    display.setInterpolationDuration(10);
                    display.setTransformation(beam(number == 0));
                });
                shown.add(new Shown(buoy, light));
            }
        }
    }

    private static List<Track.Gate> gates(double[][] places) {
        List<Track.Gate> gates = new ArrayList<>();
        for (int i = 0; i < places.length; i++) {
            double[] before = places[Math.max(0, i - 1)];
            double[] after = places[Math.min(places.length - 1, i + 1)];
            Vector ahead = new Vector(after[0] - before[0], 0, after[1] - before[1]).normalize();
            gates.add(new Track.Gate(places[i][0], places[i][1], HALF, ahead.getX(), ahead.getZ()));
        }
        return List.copyOf(gates);
    }

    /** The corners of the way for {@link Arrows}. */
    static List<Vector> corners() {
        return WAY.stream()
                .map(gate -> new Vector(gate.x(), Vessel.WATER + 0.15, gate.z()))
                .toList();
    }

    void tick() {
        ticks++;
        if (ticks % ROCK == 0) {
            for (int i = 0; i < shown.size(); i++) {
                ItemDisplay buoy = shown.get(i).buoy;
                buoy.setInterpolationDelay(0);
                buoy.setTransformation(RaceShow.rocks(ticks + 37 * i, 1.7f));
            }
        }
        if (next >= WAY.size()) {
            return;
        }
        Track.Gate gate = WAY.get(next);
        double x = player.getX();
        double z = player.getZ();
        if (gate.past(x, z) > 0 && Math.abs(gate.aside(x, z)) < 14) {
            light(next, false);
            next++;
            if (next < WAY.size()) {
                light(next, true);
            }
            Sounds.perfect(player, next);
        }
    }

    private void light(int number, boolean on) {
        for (int side = 0; side < 2; side++) {
            ItemDisplay light = shown.get(2 * number + side).light;
            light.setInterpolationDelay(0);
            light.setTransformation(beam(on));
        }
    }

    private static Transformation beam(boolean on) {
        float tall = on ? TALL : 0.01f;
        float wide = on ? SLIM : 0.01f;
        return new Transformation(
                new Vector3f(0, 1.5f * tall + 2.4f, 0),
                new Quaternionf(),
                new Vector3f(wide, tall, wide),
                new Quaternionf());
    }

    private ItemDisplay own(double x, double z, ItemStack item, Consumer<ItemDisplay> look) {
        ItemDisplay made = player.getWorld()
                .spawn(new Location(player.getWorld(), x, Vessel.WATER, z), ItemDisplay.class, display -> {
                    display.setVisibleByDefault(false);
                    display.setPersistent(false);
                    display.setItemStack(item);
                    display.setViewRange(3);
                    look.accept(display);
                });
        player.showEntity(game, made);
        return made;
    }

    void remove() {
        shown.stream().map(Shown::buoy).forEach(Entity::remove);
        shown.stream().map(Shown::light).forEach(Entity::remove);
        shown.clear();
    }
}
