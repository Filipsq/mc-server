package pl.mchosting.server.lowisko;

import java.util.Arrays;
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

    /** A strip that has been gone for so many beats is lit anew: right after a teleport they are gone for a moment. */
    private static final int GONE = 3;

    private final World world;
    private final TextDisplay[] strips = new TextDisplay[STRIPS * COLOURS.length];
    private final int[] gone = new int[strips.length];
    private boolean lit;
    private int ticks;

    Aurora(World world) {
        this.world = world;
        Arrays.fill(gone, GONE);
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
        lit = true;
        for (int at = 0; at < strips.length; at++) {
            TextDisplay strip = strips[at];
            if (strip != null && strip.isValid()) {
                gone[at] = 0;
                strip.setInterpolationDelay(0);
                strip.setInterpolationDuration(BEAT);
                strip.setTransformation(shape(at / COLOURS.length, at % COLOURS.length));
            } else if (++gone[at] > GONE) {
                light(at);
            }
        }
    }

    /** Only where the players have loaded the world; the ends of the curtain follow when somebody comes closer. */
    private void light(int at) {
        double part = at / COLOURS.length / (STRIPS - 1.0);
        double x = Island.FIORD.x - 95 + part * 210;
        double z = Island.FIORD.z - 8 + 26 * Math.sin(part * 7.5) + 8 * Math.sin(part * 19);
        if (!world.isChunkLoaded((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4)) {
            return;
        }
        if (strips[at] != null) {
            strips[at].remove();
        }
        gone[at] = 0;
        strips[at] = world.spawn(new Location(world, x, Harbour.SEA + 84, z), TextDisplay.class, text -> {
            text.setPersistent(false);
            text.text(Component.text(" "));
            text.setBillboard(Display.Billboard.VERTICAL);
            text.setBackgroundColor(Color.fromARGB(COLOURS[at % COLOURS.length]));
            text.setBrightness(new Display.Brightness(15, 15));
            text.setViewRange(5);
            text.setTransformation(shape(at / COLOURS.length, at % COLOURS.length));
        });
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
        if (!lit) {
            return;
        }
        lit = false;
        for (int at = 0; at < strips.length; at++) {
            if (strips[at] != null) {
                strips[at].remove();
            }
            strips[at] = null;
            gone[at] = GONE;
        }
    }
}
