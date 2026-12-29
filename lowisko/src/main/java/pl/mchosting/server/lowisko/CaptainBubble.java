package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.Locale;
import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * What the old captain says: one or two short lines in the cloud of the {@link Bubble}, letter by letter. It hangs over his hat
 * and grows upwards from there, so it never hides him, and it looks equally big from near and from far away.
 */
final class CaptainBubble {

    /** Blocks of a pixel of a text. */
    private static final float PIXEL = 1 / 40f;

    /** From the hat to the middle of the cloud: its tail hangs below it. */
    private static final float TAIL = 45 * PIXEL;

    /** The middle of the white in the cloud over the middle of the picture, and the height of a row of a text, in pixels. */
    private static final float WHITE = 1.5f;

    private static final float ROW = 10;

    /** From one line to the next: the big letters are higher than a row, and of three lines only one is big. */
    private static final float TWO = 20;

    private static final float THREE = 15;

    /** At this distance it has its usual size. */
    private static final double USUAL = 5.5;

    private static final float SCALE = 0.95f;

    /** Pixels that a line in the big letters may be wide. */
    private static final double WIDE = 92;

    /** One line: what is said is big and dark, everything else small and soft. */
    record Row(String words, boolean said) {
        static Row of(String words) {
            return new Row(words, true);
        }

        private WindowArt.Size size() {
            return !said
                    ? WindowArt.Size.M
                    : WindowArt.width(WindowArt.Size.L, words) <= WIDE ? WindowArt.Size.L : WindowArt.Size.M;
        }
    }

    private static final int GLIDE = 3;
    private static final int OPENS = 5;
    private static final int CLOSES = 3;

    /** Letters that come in a tick. */
    private static final double PACE = 1.1;

    /** The colour of the cloud: letters that are still to come are there already, but nobody sees them. */
    private static final int PAPER = 0xFFFFFF;

    private final LowiskoPlugin game;
    private final Player viewer;
    private final TextDisplay cloud;
    private final List<TextDisplay> words;
    private final List<Row> lines;
    private final int letters;
    private Location place;
    private float scale;
    private double said;
    private int age;
    private int closing = -1;

    CaptainBubble(LowiskoPlugin game, Player viewer, Location hat, Location eyes, List<Row> lines) {
        this.game = game;
        this.viewer = viewer;
        this.lines = List.copyOf(lines);
        this.letters = lines.stream().mapToInt(row -> row.words.length()).sum();
        this.place = hat.clone();
        this.scale = scale(eyes);
        this.cloud = text();
        this.words = this.lines.stream().map(line -> text()).toList();
        cloud.text(Bubble.sign(Bubble.CLOUD, Bubble.FONT, PAPER));
        size(0.02f, 0);
    }

    private TextDisplay text() {
        TextDisplay made = place.getWorld().spawn(place, TextDisplay.class, display -> {
            display.setPersistent(false);
            display.setVisibleByDefault(false);
            display.setBillboard(Display.Billboard.CENTER);
            display.setBrightness(new Display.Brightness(15, 15));
            display.setTeleportDuration(GLIDE);
            display.setViewRange(3);
            display.setLineWidth(1000);
            display.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
        });
        viewer.showEntity(game, made);
        return made;
    }

    private float scale(Location eyes) {
        return (float) (SCALE * Math.clamp(eyes.distance(place) / USUAL, 0.62, 7));
    }

    /** Whether all of it can be read. */
    boolean said() {
        return said >= letters;
    }

    /**
     * One tick later.
     *
     * @return true when a few more letters have come: then he makes a sound
     */
    boolean tick(Location hat, Location eyes) {
        if (closing >= 0) {
            closing++;
            return false;
        }
        age++;
        if (age == 2) {
            size(1.1f, OPENS);
        } else if (age == 2 + OPENS) {
            size(1, GLIDE);
        } else if (age > 2 + OPENS + GLIDE && age % GLIDE == 0) {
            float now = scale(eyes);
            if (Math.abs(now - scale) > 0.03 * scale) {
                scale = now;
                size(1, GLIDE);
            }
        }
        if (age % 2 == 0 && hat.distanceSquared(place) > 1e-5) {
            place = hat.clone();
            cloud.teleport(place);
            words.forEach(line -> line.teleport(place));
        }
        // The letters to come are white: they must not be there before the cloud is behind them.
        if (age < 2 + OPENS || said()) {
            return false;
        }
        int before = (int) said;
        said = Math.min(letters, said + PACE);
        write();
        return before / 4 != (int) said / 4;
    }

    private void write() {
        int left = (int) said;
        for (int i = 0; i < lines.size(); i++) {
            Row row = lines.get(i);
            String signs = WindowArt.line(row.size(), row.words);
            int cut = cut(signs, Math.clamp(left, 0, row.words.length()), row.words);
            String font = Bubble.FONT + "/" + row.size().name().toLowerCase(Locale.ROOT);
            words.get(i)
                    .text(Component.text()
                            .append(Bubble.sign(signs.substring(0, cut), font, row.said ? Bubble.INK : Bubble.SOFT))
                            .append(Bubble.sign(signs.substring(cut), font, PAPER))
                            .build());
            left -= row.words.length();
        }
    }

    /** Where in the signs of a line, which are letters with steps between them, so many letters of it have been written. */
    private static int cut(String signs, int count, String line) {
        long wanted =
                line.substring(0, count).chars().filter(letter -> letter != ' ').count();
        int at = 0;
        for (; at < signs.length() && wanted > 0; at++) {
            if (signs.charAt(at) < '\uE000' || signs.charAt(at) > '\uF8FF') {
                wanted--;
            }
        }
        return at;
    }

    void close() {
        if (closing < 0) {
            closing = 0;
            size(0.02f, CLOSES);
        }
    }

    boolean gone() {
        return closing > CLOSES;
    }

    /** All of it so many times its size, after so many ticks. */
    private void size(float times, int ticks) {
        float all = scale * times;
        float step = lines.size() > 2 ? THREE : TWO;
        pose(cloud, all, 0, 0, ticks);
        for (int i = 0; i < words.size(); i++) {
            float middle = WHITE + ((words.size() - 1) / 2f - i) * step;
            pose(words.get(i), all, (middle - ROW / 2) * PIXEL, 0.03f, ticks);
        }
    }

    private static void pose(Display display, float all, float up, float ahead, int ticks) {
        display.setInterpolationDuration(ticks);
        display.setInterpolationDelay(0);
        display.setTransformation(new Transformation(
                new Vector3f(0, (TAIL + up) * all, ahead * all),
                new Quaternionf(),
                new Vector3f(all),
                new Quaternionf()));
    }

    void remove() {
        cloud.remove();
        words.forEach(TextDisplay::remove);
    }
}
