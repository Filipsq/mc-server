package pl.mchosting.server.lowy;

import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import pl.mchosting.server.lowy.ShotShow.Hit;

/** The big picture that opens behind the animal at the end of an attack ({@link ShotExtra#FINAL}). */
interface ShotFinale {

    /** The time from the first to the last tick of a finale that nothing hurries. */
    double WHOLE = 50;

    void draw(ShotStage stage, Backdrop place, Beat beat);

    static ShotFinale of(ExtraStyle style, ExtraLook look, ShotKit.Dice dice, LooseBits loose) {
        return switch (style) {
            case SAKURA -> new BlossomFinale(dice, loose);
            case GALAKTYKA -> new GalaxyFinale(dice);
            case FENIKS -> new PhoenixFinale(dice);
            case ZYWIOL -> new FireworkFinale(look, dice, loose);
        };
    }

    /**
     * A tick of a finale. Its time goes from 0 to {@link #WHOLE}, faster when the hunter does not watch the animal for
     * long, so a tick can skip a moment: {@link #passes} tells when it was in this one.
     */
    record Beat(double before, double now, int tick) {

        boolean passes(double moment) {
            return before < moment && moment <= now;
        }

        /** From 0 to 1 between two moments, slow at both ends. */
        double between(double start, double end) {
            return ShotKit.between(now, start, end);
        }
    }

    /**
     * Where a finale is: its {@code middle} over and behind the animal. It looks along {@code axis}, at the hunter and
     * a little up; {@code side} and {@code top} are its other two directions, and {@code way} is the one the shot came
     * along over the ground. All directions are one block long.
     */
    record Backdrop(Vector3dc middle, Vector3dc axis, Vector3dc side, Vector3dc top, Vector3dc way, Vector3dc floor) {

        private static final double LEANS = .3;

        static Backdrop behind(Hit hit) {
            Vector3d way = new Vector3d(hit.ahead().x(), 0, hit.ahead().z()).normalize();
            Vector3d axis = new Vector3d(way).mul(-Math.cos(LEANS)).add(0, Math.sin(LEANS), 0);
            Vector3d top = new Vector3d(way).mul(Math.sin(LEANS)).add(0, Math.cos(LEANS), 0);
            Vector3d middle =
                    new Vector3d(hit.feet()).fma(hit.width() * .5 + 1.7, way).add(0, hit.height() * .5 + 2.75, 0);
            return new Backdrop(middle, axis, ShotKit.right(way), top, way, hit.floor());
        }

        /** A place across the picture, and {@code forth} blocks before it. */
        Vector3d at(double aside, double up, double forth) {
            return new Vector3d(middle).fma(aside, side).fma(up, top).fma(forth, axis);
        }

        /** The direction {@code angle} radians from the side, turning up. */
        Vector3d out(double angle) {
            return new Vector3d(side).mul(Math.cos(angle)).fma(Math.sin(angle), top);
        }

        /** The turn of a flat picture that lies on the ground in the pack, so that it faces the hunter. */
        Quaternionf facing() {
            return ShotKit.facing(new Vector3d(top).negate(), axis);
        }
    }
}
