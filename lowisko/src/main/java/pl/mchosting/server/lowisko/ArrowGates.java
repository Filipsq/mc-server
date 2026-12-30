package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Display;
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
    static final List<Track.Gate> WAY = gates(Fairway.OUT);

    private static final double HALF = 4.5;
    private static final int GOLD = 0xFFC93C;
    private static final int GREEN = 0x5CF08A;
    private static final float TALL = 9;
    private static final float SLIM = 1.5f;
    private static final int ROCK = 4;

    /** The two buoys of a gate and the light over each of them. */
    private record Shown(ItemDisplay[] buoys, ItemDisplay[] lights) {

        private boolean dead() {
            return buoys[0].isDead();
        }

        private void remove() {
            for (int side = 0; side < 2; side++) {
                buoys[side].remove();
                lights[side].remove();
            }
        }
    }

    private final LowiskoPlugin game;
    private final Player player;

    /** Null where a gate is not there: it is too far away yet, or the boat is long past it. */
    private final Shown[] shown = new Shown[WAY.size()];

    private int next;
    private int ticks;

    ArrowGates(LowiskoPlugin game, Player player) {
        this.game = game;
        this.player = player;
    }

    private static List<Track.Gate> gates(List<Paths.Point> places) {
        List<Track.Gate> gates = new ArrayList<>();
        for (int i = 0; i < places.size(); i++) {
            Paths.Point before = places.get(Math.max(0, i - 1));
            Paths.Point after = places.get(Math.min(places.size() - 1, i + 1));
            Vector ahead = new Vector(after.x() - before.x(), 0, after.z() - before.z()).normalize();
            Paths.Point at = places.get(i);
            gates.add(new Track.Gate(at.x(), at.z(), HALF, ahead.getX(), ahead.getZ()));
        }
        return List.copyOf(gates);
    }

    void tick() {
        ticks++;
        // The one that was passed last is still beside the boat.
        for (int i = Math.max(0, next - 1); i < WAY.size(); i++) {
            Track.Gate gate = WAY.get(i);
            if (shown[i] != null && !shown[i].dead()) {
                if (ticks % ROCK == 0) {
                    rock(i);
                }
            } else if (place(gate.x(), gate.z()).isChunkLoaded()) {
                shown[i] = put(i);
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
            if (next > 0) {
                forget(next - 1);
            }
            next++;
            if (next < WAY.size()) {
                light(next, true);
            }
            Sounds.perfect(player, next);
        }
    }

    private Shown put(int number) {
        Track.Gate gate = WAY.get(number);
        ItemDisplay[] buoys = new ItemDisplay[2];
        ItemDisplay[] lights = new ItemDisplay[2];
        for (int side = 0; side < 2; side++) {
            double x = gate.buoyX(2 * side - 1);
            double z = gate.buoyZ(2 * side - 1);
            String model = side == 0 ? "wyscig_boja_lewa" : "wyscig_boja_prawa";
            buoys[side] = own(x, z, Vessel.item(game, model), display -> {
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
            lights[side] = own(x, z, beam, display -> {
                display.setBrightness(new Display.Brightness(15, 15));
                display.setInterpolationDuration(10);
                display.setTransformation(beam(number == next));
            });
        }
        return new Shown(buoys, lights);
    }

    private void rock(int number) {
        for (int side = 0; side < 2; side++) {
            ItemDisplay buoy = shown[number].buoys[side];
            buoy.setInterpolationDelay(0);
            buoy.setTransformation(RaceShow.rocks(ticks + 37 * (2 * number + side), 1.7f));
        }
    }

    private void light(int number, boolean on) {
        if (shown[number] == null) {
            return;
        }
        for (ItemDisplay light : shown[number].lights) {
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

    private Location place(double x, double z) {
        return new Location(player.getWorld(), x, Vessel.WATER, z);
    }

    private ItemDisplay own(double x, double z, ItemStack item, Consumer<ItemDisplay> look) {
        ItemDisplay made = player.getWorld().spawn(place(x, z), ItemDisplay.class, display -> {
            display.setVisibleByDefault(false);
            display.setPersistent(false);
            display.setItemStack(item);
            display.setViewRange(3);
            look.accept(display);
        });
        player.showEntity(game, made);
        return made;
    }

    private void forget(int number) {
        if (shown[number] != null) {
            shown[number].remove();
            shown[number] = null;
        }
    }

    void remove() {
        for (int i = 0; i < shown.length; i++) {
            forget(i);
        }
    }
}
