package pl.mchosting.server.legendy;

import java.util.List;
import pl.mchosting.server.api.SteadyGlide.Pose;

/**
 * The way of a camera: where it is and what it looks at in its key moments, and softly on in between. It rests at both
 * ends and never goes further to a side than its keys do.
 */
final class TaleCamera {
    /** At a tick: the place of the camera and the place in the middle of the picture. */
    record Key(int at, double x, double y, double z, double toX, double toY, double toZ) {
        private double[] all() {
            return new double[] {x, y, z, toX, toY, toZ};
        }
    }

    private static final int WAYS = 6;

    private final List<Key> keys;
    /** How fast each of the six numbers changes at each key. */
    private final double[][] slopes;

    TaleCamera(Key... keys) {
        this.keys = List.of(keys);
        slopes = new double[keys.length][WAYS];
        for (int i = 1; i < keys.length - 1; i++) {
            double before = keys[i].at - keys[i - 1].at, after = keys[i + 1].at - keys[i].at;
            for (int way = 0; way < WAYS; way++) {
                double here = keys[i].all()[way];
                double came = (here - keys[i - 1].all()[way]) / before,
                        goes = (keys[i + 1].all()[way] - here) / after;
                // Where it turns back it stands still for a moment, so it never swings past a key.
                if (came * goes > 0)
                    slopes[i][way] = 3 * (before + after) / ((2 * after + before) / came + (after + 2 * before) / goes);
            }
        }
    }

    int from() {
        return keys.getFirst().at;
    }

    int to() {
        return keys.getLast().at;
    }

    Pose at(double t) {
        double now = Math.clamp(t, from(), to());
        int i = 0;
        while (i < keys.size() - 2 && keys.get(i + 1).at <= now) i++;
        Key a = keys.get(i), b = keys.get(i + 1);
        double long_ = b.at - a.at, k = (now - a.at) / long_;
        double[] v = new double[WAYS];
        for (int way = 0; way < WAYS; way++) {
            double start = a.all()[way], end = b.all()[way];
            v[way] = (1 + 2 * k) * (1 - k) * (1 - k) * start
                    + k * (1 - k) * (1 - k) * long_ * slopes[i][way]
                    + k * k * (3 - 2 * k) * end
                    - k * k * (1 - k) * long_ * slopes[i + 1][way];
        }
        double x = v[3] - v[0], y = v[4] - v[1], z = v[5] - v[2];
        return new Pose(
                v[0], v[1], v[2], Math.toDegrees(Math.atan2(-x, z)), -Math.toDegrees(Math.atan2(y, Math.hypot(x, z))));
    }
}
