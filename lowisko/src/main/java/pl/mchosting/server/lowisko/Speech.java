package pl.mchosting.server.lowisko;

import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.joml.Matrix4f;

/** What a big fish says: white, over its head, for everybody who is near. */
final class Speech {

    private static final int PAPER = 0xF4FAFF;
    private static final int NAME = 0x0F7CA6;

    /** The widest a line may be, in pixels, and the narrowest that still looks like a sign and not like a pole. */
    static final int WIDEST = 170;

    private static final int NARROWEST = 90;

    /** Blocks from the place of the words to their lower edge: room for the tail, which points at who speaks. */
    private static final float TAIL = 0.2f;

    /** Blocks that one pixel of the letters takes, and pixels from one line to the next. */
    private static final double PIXEL = 0.025;

    private static final int LINE = 10;

    /** How big the letters are for every block between them and whoever reads them: a little bigger than those of the chat. */
    private static final double SIZE = 0.2;

    /** The words begin at most so far over the eyes of who reads them, for every block between them. */
    private static final double HIGH = 0.16;

    /** The same for somebody who looks down at the water: then they hang before the mouth. */
    private static final double LOW = -0.1;

    /** So many degrees over the middle of the screen one still sees everything. */
    private static final double SIGHT = 31;

    private static final int GLIDE = 2;

    /** Ticks in which it opens, a little too wide at first, and in which it closes. */
    private static final int OPENS = 5;

    private static final int CLOSES = 4;

    private final TextDisplay words;
    private final TextDisplay tail;
    private final float size;
    private int age;

    /** Ticks since it began to close; -1 as long as it is open. */
    private int closing = -1;

    /**
     * @param head over what it hangs
     * @param size how big the letters are, see {@link #size}
     */
    Speech(Location head, String name, String said, float size) {
        this.size = size;
        this.words = sign(head, Color.fromARGB(245, PAPER >> 16, PAPER >> 8 & 255, PAPER & 255));
        words.setLineWidth(line(said));
        this.tail = sign(head, Color.fromARGB(0, 0, 0, 0));
        words.text(Component.text(name, TextColor.color(NAME), TextDecoration.BOLD)
                .appendNewline()
                .append(Component.text(said, TextColor.color(Bubble.INK)).decoration(TextDecoration.BOLD, false)));
        tail.text(Component.text("▼", TextColor.color(PAPER)));
        pose(0.02f, 0);
    }

    /** How big the letters have to be for somebody so many blocks away. */
    static float size(double far) {
        return (float) Math.clamp(far * SIZE, 0.6, 3);
    }

    /**
     * How far over the eyes of somebody the words begin, for every block between them. Nobody should have to look up for them.
     *
     * @param pitch how far they look down, in degrees
     */
    static double over(double pitch, String said) {
        return Math.clamp(sight(pitch) - tall(said), LOW, HIGH);
    }

    /** How far over the eyes of somebody who looks down like this their screen ends, for every block before them. */
    static double sight(double pitch) {
        return Math.tan(Math.toRadians(SIGHT - pitch));
    }

    /** From the place of the words to their upper edge, for every block between them and whoever reads them. */
    static double tall(String said) {
        // The name stands over them.
        return (TAIL + (lines(said, line(said)) + 1) * LINE * PIXEL) * SIZE;
    }

    /** How wide the lines are, so that there are as few as possible and all about as long: no word stands alone in the last one. */
    static int line(String said) {
        int fewest = lines(said, WIDEST);
        int wide = WIDEST;
        while (wide > NARROWEST && lines(said, wide - 2) == fewest) {
            wide -= 2;
        }
        return wide;
    }

    /** How many lines the game makes of it. */
    static int lines(String said, int wide) {
        int lines = 1;
        int full = 0;
        for (String word : said.split(" ")) {
            int next = Texts.width(word, false);
            if (full > 0 && full + Texts.width(" ", false) + next > wide) {
                lines++;
                full = next;
            } else {
                full += (full > 0 ? Texts.width(" ", false) : 0) + next;
            }
        }
        return lines;
    }

    private static TextDisplay sign(Location head, Color ground) {
        Location at = head.clone();
        at.setYaw(0);
        at.setPitch(0);
        return at.getWorld().spawn(at, TextDisplay.class, display -> {
            display.setPersistent(false);
            display.setLineWidth(WIDEST);
            display.setBackgroundColor(ground);
            display.setBillboard(Display.Billboard.CENTER);
            // The mast or the winch of the boat may be in the way.
            display.setSeeThrough(true);
            display.setBrightness(new Display.Brightness(15, 15));
            display.setTeleportDuration(GLIDE);
            display.setViewRange(1);
        });
    }

    /**
     * One tick later.
     *
     * @return false when it is closed and gone
     */
    boolean tick(Location head) {
        if (closing >= 0) {
            if (++closing > CLOSES) {
                remove();
                return false;
            }
            return true;
        }
        age++;
        if (age == 2) {
            pose(1.12f * size, OPENS);
        } else if (age == 2 + OPENS) {
            pose(size, GLIDE);
        }
        if (age % GLIDE == 0) {
            Location at = head.clone();
            at.setYaw(0);
            at.setPitch(0);
            List.of(words, tail).forEach(display -> display.teleport(at));
        }
        return true;
    }

    /** It closes. */
    void close() {
        if (closing < 0) {
            closing = 0;
            pose(0.02f, CLOSES);
        }
    }

    private void pose(float now, int ticks) {
        for (TextDisplay display : List.of(words, tail)) {
            display.setInterpolationDuration(ticks);
            display.setInterpolationDelay(0);
            display.setTransformationMatrix(new Matrix4f().scale(now).translate(0, display == words ? TAIL : 0, 0));
        }
    }

    void remove() {
        words.remove();
        tail.remove();
    }
}
