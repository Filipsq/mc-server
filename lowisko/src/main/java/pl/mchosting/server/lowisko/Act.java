package pl.mchosting.server.lowisko;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Where every model of a scene on the water is at every age: of an event, of a {@link Flock}, of a {@link Patch} or of a {@link Booty}. Only
 * numbers that follow from the age: all players see the same, and it can be entered in the middle. {@link Cast} shows it.
 *
 * <p>Places are in blocks from the middle of the scene at the top of the water. Ages are in ticks since it began, below 0
 * while an event is only announced.
 */
sealed interface Act permits ShoalAct, WreckAct, StarsAct, WhirlAct, FlockAct, BaitAct, BootyAct {

    /** How long an event lasts, in ticks. */
    int END = Almanac.STAYS * 20;

    /** The first tick of the announcement. */
    int CALL = -Almanac.CALL * 20;

    /**
     * One model of the scene.
     *
     * @param model its name in the pack, in the folder of the game
     * @param beat a new place is sent this often, in ticks; the games of the players draw everything between
     * @param sight how far away it is drawn, in the 64 blocks the game counts in
     * @param light how bright it is by itself at night, up to 15; the sky gives the rest
     */
    record Role(String model, int beat, float sight, int light) {

        /** Something that shines. */
        Role(String model, int beat, float sight) {
            this(model, beat, sight, 15);
        }
    }

    /** Where a model is. What points north in its file points to +z here. */
    record Pose(Vector3f at, Quaternionf turn, Vector3f size) {}

    /** All models, always the same ones in the same order. */
    List<Role> roles();

    /** Where a model is, or nothing while it is not there at all. */
    Optional<Pose> pose(int role, double age);

    static Act of(Almanac.Entry entry) {
        return switch (entry.occasion()) {
            case LAWICA -> new ShoalAct(entry);
            case GALEON -> new WreckAct(entry);
            case GWIAZDY -> new StarsAct(entry);
            case WIR -> new WhirlAct(entry);
        };
    }

    // ---------------------------------------------------------------- what they have in common

    /** From 0 to 1 between two ages, softly at both ends. */
    static double rise(double age, double from, double to) {
        double part = Math.clamp((age - from) / (to - from), 0, 1);
        return part * part * (3 - 2 * part);
    }

    /** Somewhere on the water around the middle, all places equally likely. */
    static Vector3f around(RandomGenerator random, double reach) {
        double angle = random.nextDouble() * 2 * Math.PI;
        double away = reach * Math.sqrt(random.nextDouble());
        return place(Math.sin(angle) * away, 0.08, Math.cos(angle) * away);
    }

    static Quaternionf heading(double angle) {
        return new Quaternionf().rotateY((float) angle);
    }

    static Vector3f place(double x, double y, double z) {
        return new Vector3f((float) x, (float) y, (float) z);
    }

    static Optional<Pose> pose(Vector3f at, Quaternionf turn, double wide, double high) {
        return pose(at, turn, new Vector3f((float) wide, (float) high, (float) wide));
    }

    /** Something without any size is not there. */
    static Optional<Pose> pose(Vector3f at, Quaternionf turn, Vector3f size) {
        return Math.min(size.x, Math.min(size.y, size.z)) < 0.01f
                ? Optional.empty()
                : Optional.of(new Pose(at, turn, size));
    }

    /** The column of light above every event, which is there to be seen from the next island. */
    static Role column(Almanac.Entry entry) {
        return new Role("event_slup_" + entry.occasion().id(), 20, 6);
    }

    static Optional<Pose> column(double age) {
        double open = 0.3 * rise(age, CALL, CALL + 200) + 0.7 * rise(age, 0, 160);
        double shut = 1 - rise(age, END - 700, END - 60);
        double wide = open * shut * (4.2 + 0.35 * Math.sin(age * 0.05));
        // The model is three blocks high and stands around its middle; its tip nearly touches the sea.
        double high = 24 * (0.4 + 0.6 * open);
        return pose(place(0, 1.5 * high + 2, 0), heading(age * 0.004), wide, high);
    }

    /** In so many models the line of floats is drawn, one after the other around the middle. */
    int QUARTERS = 4;

    /** Where the line runs in its model, and where its middle is, in blocks: both as in lowisko_events.py. */
    double RIM = 44.5 / 16;

    double RIM_MIDDLE = 21.4 / 16;

    /** A line of floats around an event: whoever casts inside of it takes part. */
    static List<Role> rim(Almanac.Entry entry) {
        return Collections.nCopies(
                QUARTERS, new Role("event_brzeg_" + entry.occasion().id(), 20, 2.5f));
    }

    /** One quarter of the line. It comes up out of the water when the event is announced and sinks when it is over. */
    static Optional<Pose> rim(int quarter, double age) {
        double here = rise(age, CALL, CALL + 100) * (1 - rise(age, END - 80, END));
        double wide = Almanac.REACH / RIM;
        Quaternionf turn = heading(quarter * Math.PI / 2 + age * 0.0012);
        // The model lies beside the middle, and the game draws it turned around by half a circle.
        Vector3f at = turn.transform(place(-RIM_MIDDLE * wide, 0, -RIM_MIDDLE * wide));
        at.y = (float) (0.04 * Math.sin(age * 0.045 + quarter * 1.7) - 0.6 * (1 - here));
        return here <= 0 ? Optional.empty() : pose(at, turn, wide, 1);
    }

    /**
     * Half of a gull, with its wing.
     *
     * @param way how far it flies in two ticks
     * @param side 1 for the left half and -1 for the right one
     * @param lean how far it leans into its turn
     * @param beat where its wings are in their beat
     */
    static Optional<Pose> gull(Vector3f at, Vector3f way, int side, double lean, double beat, double size) {
        double climb = Math.atan2(way.y, Math.hypot(way.x, way.z));
        double flap = way.y < -0.12 ? 0.55 : 0.08 + 0.5 * Math.sin(beat) * (climb > 0.1 ? 1 : 0.55);
        Quaternionf turn = heading(Math.atan2(way.x, way.z))
                .rotateX((float) (-0.7 * climb))
                .rotateZ((float) (lean - side * flap));
        return pose(at, turn, size, size);
    }

    /** A ring that runs over the water: how far it is on its way after so many ticks, up to a radius in blocks. */
    static Optional<Pose> wave(Vector3f middle, double ticks, double takes, double radius) {
        double part = ticks / takes;
        if (part < 0 || part >= 1) {
            return Optional.empty();
        }
        double wide = radius / 1.5 * (1 - (1 - part) * (1 - part));
        // At its end it sinks into the water.
        float low = (float) (0.09 - 0.16 * part * part);
        return pose(new Vector3f(middle.x, low, middle.z), new Quaternionf(), Math.max(0.1, wide), 1);
    }
}
