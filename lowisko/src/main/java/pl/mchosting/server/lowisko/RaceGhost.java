package pl.mchosting.server.lowisko;

import java.util.Optional;

/**
 * The way of a boat through a race, to sail it once more as a ghost. A place is kept four times a second, each as three letters: how
 * far the boat came to the east and to the south since the place before, and where its bow looks. So the best race of a player on a
 * track is a text of less than a thousand letters.
 */
final class RaceGhost {

    /** Ticks between two places. */
    static final int BEAT = 5;

    /** The longest race that is kept, in places. */
    static final int MOST = 20 * 60 * 5 / BEAT;

    /** Letters of one place. */
    private static final int WORD = 3;

    /** Steps of the way in a block, and the largest number of steps a letter can say to both sides. */
    private static final double FINE = 8;

    private static final int FAR = 45;

    /** Degrees between two letters of the bow. */
    private static final int TURN = 4;

    /** All letters stand between these two in the table, and the backslash is left out: JSON would write it twice. */
    private static final char FIRST = '#';

    private static final char LAST = '~';
    private static final char SKIPPED = '\\';

    record Pose(double x, double z, double yaw) {}

    private final Track track;
    private final StringBuilder text = new StringBuilder();
    private final int[][] places = new int[MOST][];
    private int count;
    private int ticks;

    /** An empty one that begins at the start line. */
    RaceGhost(Track track) {
        this.track = track;
        places[count++] =
                new int[] {0, 0, (int) Math.round(Math.floorMod(Math.round(track.start.yaw()), 360L) / (double) TURN)};
    }

    /** The boat is there after one more tick. */
    void tick(double x, double z, double yaw) {
        ticks++;
        if (ticks % BEAT != 0 || count == MOST) {
            return;
        }
        int[] last = places[count - 1];
        // From where the letters say it was, not from where it really was: so no error grows on the way.
        int east = Math.clamp(Math.round((x - track.startX()) * FINE) - last[0], -FAR, FAR);
        int south = Math.clamp(Math.round((z - track.startZ()) * FINE) - last[1], -FAR, FAR);
        add(east, south, (int) Math.round(Math.floorMod(Math.round(yaw * 100), 36_000L) / 100.0 / TURN) % (360 / TURN));
    }

    private void add(int east, int south, int bow) {
        int[] last = places[count - 1];
        places[count++] = new int[] {last[0] + east, last[1] + south, bow};
        text.append(letter(east + FAR)).append(letter(south + FAR)).append(letter(bow));
    }

    private static char letter(int number) {
        int code = FIRST + number;
        return (char) (code < SKIPPED ? code : code + 1);
    }

    /** The number of a letter, or -1 for one that was never written. */
    private static int number(char letter) {
        if (letter < FIRST || letter > LAST || letter == SKIPPED) {
            return -1;
        }
        return letter - FIRST - (letter > SKIPPED ? 1 : 0);
    }

    String write() {
        return text.toString();
    }

    /** The race of a text, or nothing if somebody else wrote it. */
    static Optional<RaceGhost> read(Track track, String text) {
        if (text.isEmpty() || text.length() % WORD != 0 || text.length() / WORD >= MOST) {
            return Optional.empty();
        }
        RaceGhost ghost = new RaceGhost(track);
        for (int i = 0; i < text.length(); i += WORD) {
            int east = number(text.charAt(i));
            int south = number(text.charAt(i + 1));
            int bow = number(text.charAt(i + 2));
            if (east < 0 || south < 0 || bow < 0 || bow >= 360 / TURN) {
                return Optional.empty();
            }
            ghost.add(east - FAR, south - FAR, bow);
        }
        return Optional.of(ghost);
    }

    /** Where it is so many ticks after the start; nothing once it is through the finish. */
    Optional<Pose> at(int tick) {
        int place = tick / BEAT;
        if (place + 1 >= count) {
            return Optional.empty();
        }
        double part = tick % BEAT / (double) BEAT;
        int[] from = places[place];
        int[] to = places[place + 1];
        return Optional.of(new Pose(
                track.startX() + (from[0] + (to[0] - from[0]) * part) / FINE,
                track.startZ() + (from[1] + (to[1] - from[1]) * part) / FINE,
                TURN * (from[2] + Math.IEEEremainder(to[2] - from[2], 360.0 / TURN) * part)));
    }
}
