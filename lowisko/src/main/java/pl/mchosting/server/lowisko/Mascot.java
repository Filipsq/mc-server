package pl.mchosting.server.lowisko;

import java.util.concurrent.ThreadLocalRandom;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * An animal that sails along on a {@link Vessel}: it has its place there, enjoys every fish and makes way for whoever fights with
 * one just there. It takes their seat then, which is empty as long as they stand.
 */
final class Mascot {

    /** Ticks of the leap to another place, and how high it is in blocks. */
    private static final int LEAP = 8;

    private static final float HIGH = 0.7f;

    final Animal animal;
    final Mount mount;
    final AnimalBody body;
    private final Poise poise;

    private Vector3f from;
    private Vector3f to;
    private float fromTurn;
    private float toTurn;
    private int leaps = LEAP;
    private Vector3f now;
    private int pace = -1;

    Mascot(Animal animal, Mount mount, AnimalBody body) {
        this.animal = animal;
        this.mount = mount;
        this.body = body;
        this.poise = new Poise(ThreadLocalRandom.current(), animal.calm(), Habit.of(animal));
        this.from = mount.at();
        this.to = from;
        this.now = from;
    }

    void cheer() {
        poise.cheer(3);
    }

    /** The games of the players follow it within so many ticks. */
    void pace(int ticks) {
        if (ticks != pace) {
            pace = ticks;
            body.displays().forEach(one -> one.setInterpolationDuration(ticks));
        }
    }

    /** Whether it does something that has to be shown at the usual beat; otherwise it only breathes and looks around. */
    boolean lively() {
        return leaps < LEAP || poise.lively();
    }

    /** Where its paws are now, on the boat. */
    Vector3f place() {
        return now;
    }

    /** It leaps to another place on the boat and looks at something from there. */
    void leap(Vector3f place, Vector3f look) {
        float turn = heading(place, look);
        go(place, turn);
        poise.watch(0, 0);
    }

    /** It looks at something on the boat from where it is. */
    void watch(Vector3f look) {
        poise.watch(Math.toDegrees(heading(to, look) - toTurn), 5);
    }

    /**
     * Back to its own place.
     *
     * @param now it is there at once: whoever fought sits in its place again already
     */
    void back(boolean now) {
        if (!to.equals(mount.at())) {
            go(mount.at(), 0);
        }
        if (now) {
            leaps = LEAP;
        }
    }

    private void go(Vector3f place, float turn) {
        from = now;
        fromTurn = toTurn;
        to = place;
        toTurn = turn;
        leaps = 0;
    }

    /** The turn around the mast with which something there looks at something else, between half a turn left and right. */
    private static float heading(Vector3f from, Vector3f to) {
        return (float) Math.atan2(to.x - from.x, to.z - from.z);
    }

    /**
     * @param turned how the boat lies now
     * @param middle the place of the displays, on the boat
     * @param ticks since the last pose
     */
    void pose(Quaternionf turned, Vector3f middle, int ticks) {
        leaps = Math.min(LEAP, leaps + ticks);
        float part = leaps / (float) LEAP;
        now = new Vector3f(from).lerp(to, part).add(0, HIGH * 4 * part * (1 - part), 0);
        float turn = fromTurn + (toTurn - fromTurn) * part;
        body.pose(
                turned.transform(new Vector3f(now).sub(middle)),
                new Quaternionf(turned).rotateY(turn),
                mount.scale() * animal.size(),
                poise.step(ticks));
    }
}
