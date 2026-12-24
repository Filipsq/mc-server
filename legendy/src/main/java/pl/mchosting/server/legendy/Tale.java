package pl.mchosting.server.legendy;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import pl.mchosting.server.api.SteadyGlide.Pose;

/**
 * What a wanderer tells whoever comes to a region for the first time: who its boss used to be (Fiq 2026-12-23). One secret
 * runs through all the tales. The wanderer casts no shadow: it ran away from him, and now it goes from land to land with a
 * present for everybody who wants to be great. The boss of the last region is the Shadow itself.
 *
 * <p>Everything is in ticks of the scene and in blocks from the middle of the glade where a dungeon begins: x to the east, y
 * up from the ground, z to the south. The figures move by themselves (resourcepack/npc/opowiesc.py), pictures and sounds come
 * from resourcepack/legendy_opowiesc.py and legendy_opowiesc_dzwieki.py; the ticks there are the same as here.
 *
 * @param cut the tick in which the picture is dark: night and boss are gone after it, and the second camera takes over
 * @param end it is dark again, and the players are back in their places
 */
record Tale(
        int region,
        List<Line> lines,
        List<Role> roles,
        List<Moment> moments,
        List<Shake> shakes,
        List<Sound> sounds,
        Night night,
        Boss boss,
        TaleCamera camera,
        int cut,
        TaleCamera finale,
        int end) {

    /** A sentence and the ticks between which it is on the screen; marks of its colours are in it. */
    record Line(int from, int to, String words) {}

    /**
     * A figure. It is on the stage all the time, but too small to see until it plays.
     *
     * @param yaw where it faces, as the game counts: 0 south, -90 east
     */
    record Role(String figure, double x, double z, float yaw, float scale, int plays, int leaves, Growth... growth) {}

    /** It becomes so many times as large as its scale says. */
    record Growth(int at, float times, int ticks) {}

    /** Something in the air: from a tick to another one, around a place. */
    record Moment(int from, int to, Trick trick, double x, double y, double z) {}

    enum Trick {
        /** Little lights around the wanderer. */
        FIREFLIES,
        /** Somebody from the tale appears out of golden sparks. */
        WONDER,
        /** The Shadow comes out of the ground or goes back into it. */
        SMOKE,
        /** Its present shines. */
        GLINT,
        /** The ground gives a jolt. */
        JOLT,
        /** The present shows what it does: the small one is gone and somebody large stands there. */
        BURST
    }

    /** The picture trembles, from so many degrees to so many. */
    record Shake(int at, int ticks, double from, double to) {}

    record Sound(int at, String key) {}

    /** It gets dark between these ticks. */
    record Night(int from, int to) {
        /** The time of day at which the light begins to fade, and at which nothing is left of it. */
        private static final long DUSK = 11000, DARK = 14000;
    }

    /**
     * The boss as he is today.
     *
     * @param lands the tick he touches the ground, where he is seen from
     * @param card his name is on the screen from this tick on
     * @param raises he raises his weapon, and it comes down in the {@link #cut}
     */
    record Boss(double x, double z, int lands, int card, int raises) {}

    /** The tale of a region, or null while it has none. */
    static Tale of(int region) {
        return Tales.ALL.stream()
                .filter(tale -> tale.region == region)
                .findFirst()
                .orElse(null);
    }

    /** What is said in a region, from the file that the pictures of the sentences are made of too. */
    static List<Line> read(int region) {
        try (var in = new BufferedReader(new InputStreamReader(
                Objects.requireNonNull(Tale.class.getResourceAsStream("/opowiesci.txt")), StandardCharsets.UTF_8))) {
            return in.lines()
                    .filter(line -> line.startsWith(region + " "))
                    .map(line -> line.split(" ", 4))
                    .map(word -> new Line(Integer.parseInt(word[1]), Integer.parseInt(word[2]), word[3]))
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Whether the second camera is on. */
    boolean after(int t) {
        return t >= cut;
    }

    /** Where the players look from at a tick, and where to. */
    Pose eye(int t) {
        Pose at = (after(t) ? finale : camera).at(t);
        double yaw = at.yaw(), pitch = at.pitch(), y = at.y();
        for (Shake shake : shakes) {
            double k = (t - shake.at) / (double) shake.ticks;
            if (k < 0 || k >= 1) continue;
            double now = shake.from + (shake.to - shake.from) * k;
            yaw += now * .7 * Math.sin(t * 1.9 + 1);
            pitch += now * Math.sin(t * 2.4);
            y += now * .03 * Math.sin(t * 2.9 + 2);
        }
        return new Pose(at.x(), y, at.z(), yaw, pitch);
    }

    /** The time of day at a tick; {@code day}: that of the region. */
    long time(int t, long day) {
        if (after(t) || t <= night.from) return day;
        double k = Math.min(1, (t - night.from) / (double) (night.to - night.from));
        // The hours before would pass without a trace; where it is night already, it stays as it is.
        return Math.max(day, Math.round(Night.DUSK + (Night.DARK - Night.DUSK) * k));
    }
}
