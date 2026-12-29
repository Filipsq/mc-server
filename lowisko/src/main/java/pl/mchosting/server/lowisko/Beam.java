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
 * The light of the lighthouse in the port, which goes round once in 36 seconds. Four strips of the same kind as those of
 * {@link Aurora}, each long enough for both sides of the tower: two to be seen from either side, a wide faint one and a
 * narrow bright one. The server sends one small step every two seconds and the players see one smooth turn.
 */
final class Beam {

    private static final double X = Shore.ROCK_X + 0.5;
    private static final double Y = Harbour.DECK + 29.5;
    private static final double Z = Shore.ROCK_Z + 0.5;

    /** From one end over the tower to the other, in blocks. */
    private static final float LONG = 84;

    private static final float[] TALL = {3.4f, 1.3f};
    private static final int[] COLOURS = {0x1CFFE9A8, 0x34FFF6D8};

    /** Ticks for one step, and how far it goes: small steps, or the ends would cut the corner. */
    private static final int BEAT = 40;

    private static final double STEP = Math.PI / 9;

    /** As far as somebody has to be for the light to go out. */
    private static final double SEEN = 190;

    private final World world;
    private final TextDisplay[] strips = new TextDisplay[4];
    private int ticks;

    Beam(World world) {
        this.world = world;
    }

    void tick() {
        if (ticks++ % BEAT != 0) {
            return;
        }
        boolean seen =
                world.getPlayers().stream().anyMatch(player -> Island.PORT.away(player.getX(), player.getZ()) < SEEN);
        if (!seen || !world.isChunkLoaded((int) Math.floor(X) >> 4, (int) Math.floor(Z) >> 4)) {
            close();
            return;
        }
        for (int at = 0; at < strips.length; at++) {
            TextDisplay strip = strips[at];
            if (strip != null && strip.isValid()) {
                strip.setInterpolationDelay(0);
                strip.setInterpolationDuration(BEAT);
                strip.setTransformation(shape(at));
            } else {
                strips[at] = light(at);
            }
        }
    }

    private TextDisplay light(int at) {
        return world.spawn(new Location(world, X, Y, Z), TextDisplay.class, text -> {
            text.setPersistent(false);
            text.text(Component.text(" "));
            text.setBackgroundColor(Color.fromARGB(COLOURS[at % 2]));
            text.setBrightness(new Display.Brightness(15, 15));
            text.setViewRange(5);
            text.setTransformation(shape(at));
        });
    }

    private Transformation shape(int at) {
        return shape(ticks / BEAT * STEP + (at / 2) * Math.PI, TALL[at % 2]);
    }

    /** The background of a single space is an eighth of a block wide, a quarter high and a little off the middle. */
    static Transformation shape(double turn, float tall) {
        Quaternionf round = new Quaternionf().rotationY((float) turn);
        Vector3f move = new Vector3f(-0.1f * LONG, -tall / 2, 0).rotate(round);
        return new Transformation(move, round, new Vector3f(8 * LONG, 4 * tall, 1), new Quaternionf());
    }

    void close() {
        for (TextDisplay strip : strips) {
            if (strip != null) {
                strip.remove();
            }
        }
        Arrays.fill(strips, null);
    }
}
