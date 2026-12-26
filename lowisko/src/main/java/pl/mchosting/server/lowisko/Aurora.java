package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The northern lights over the fjord: curtains of colour that wave slowly high above the cliffs. Every strip is the
 * empty background of a text, which can have any colour and any size and costs the players almost nothing.
 */
final class Aurora {

    private static final int STRIPS = 22;

    /** Colours from the bottom of a strip to its top, with how much one sees of them, and the height of each part. */
    private static final int[] COLOURS = {0x6E5CFFB0, 0x4A34E8D0, 0x2C8A6CFF};

    private static final float[] HEIGHTS = {15, 17, 20};
    private static final float WIDE = 10.5f;

    /** Ticks from one shape of the curtain to the next; the players see one smooth motion. */
    private static final int BEAT = 40;

    /** As far as somebody has to be for the lights to go out again. */
    private static final double SEEN = 190;

    private final World world;
    private final List<TextDisplay> strips = new ArrayList<>();
    private int ticks;

    Aurora(World world) {
        this.world = world;
    }

    void tick() {
        if (ticks++ % BEAT != 0) {
            return;
        }
        boolean seen =
                world.getPlayers().stream().anyMatch(player -> Island.FIORD.away(player.getX(), player.getZ()) < SEEN);
        if (!seen) {
            close();
            return;
        }
        // The pieces of the world they hang in may have been put away in the meantime.
        if (strips.isEmpty() || strips.stream().anyMatch(strip -> !strip.isValid())) {
            close();
            light();
        }
        for (int at = 0; at < strips.size(); at++) {
            strips.get(at).setInterpolationDelay(0);
            strips.get(at).setInterpolationDuration(BEAT);
            strips.get(at).setTransformation(shape(at / COLOURS.length, at % COLOURS.length));
        }
    }

    private void light() {
        for (int strip = 0; strip < STRIPS; strip++) {
            double part = strip / (STRIPS - 1.0);
            double x = Island.FIORD.x - 95 + part * 210;
            double z = Island.FIORD.z - 8 + 26 * Math.sin(part * 7.5) + 8 * Math.sin(part * 19);
            for (int height = 0; height < COLOURS.length; height++) {
                int number = strip;
                int layer = height;
                strips.add(world.spawn(new Location(world, x, Harbour.SEA + 84, z), TextDisplay.class, text -> {
                    text.setPersistent(false);
                    text.text(Component.text(" "));
                    text.setBillboard(Display.Billboard.VERTICAL);
                    text.setBackgroundColor(Color.fromARGB(COLOURS[layer]));
                    text.setBrightness(new Display.Brightness(15, 15));
                    text.setViewRange(5);
                    text.setTransformation(shape(number, layer));
                }));
            }
        }
    }

    /** Where a part of a strip is now: it grows, sinks and drifts with the wave that runs through the curtain. */
    private Transformation shape(int strip, int layer) {
        double wave = strip * 0.62 + ticks * 0.011;
        float tall = (float) (0.8 + 0.34 * Math.sin(wave) + 0.12 * Math.sin(wave * 2.7 + 1));
        float low = (float) (5 * Math.sin(wave * 0.6 + 2));
        for (int below = 0; below < layer; below++) {
            low += HEIGHTS[below] * tall;
        }
        // The background of a single space is an eighth of a block wide and a quarter high, a little off the middle.
        Vector3f move = new Vector3f(-0.1f * WIDE, low, layer * 0.02f);
        Vector3f size = new Vector3f(8 * WIDE, 4 * HEIGHTS[layer] * tall, 1);
        return new Transformation(move, new Quaternionf(), size, new Quaternionf());
    }

    void close() {
        strips.forEach(TextDisplay::remove);
        strips.clear();
    }
}
