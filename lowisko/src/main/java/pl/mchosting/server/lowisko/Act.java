package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.Optional;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Where every model of an event is at every age. Only numbers that follow from the age and the {@link Almanac.Entry}: all
 * players see the same, and an event can be entered in the middle. {@link Cast} shows it.
 *
 * <p>Places are in blocks from the middle of the event at the top of the water. Ages are in ticks since it began, below 0
 * while it is only announced.
 */
sealed interface Act permits ShoalAct, WreckAct, StarsAct, WhirlAct {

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

    // ---------------------------------------------------------------- what the four have in common

    /** From 0 to 1 between two ages, softly at both ends. */
    static double rise(double age, double from, double to) {
        double part = Math.clamp((age - from) / (to - from), 0, 1);
        return part * part * (3 - 2 * part);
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
