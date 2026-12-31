package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;

/**
 * The water of an aquarium, in the directions of its {@link Plot}: a box with glass in front, or a round column with glass all
 * around. Also says where every fish swims, so that none leaves the water, touches the corals or hides the dearest one.
 *
 * @param round a column: then {@code x1} is its radius and the two x and z are its middle
 * @param x1 the last block of the box, like {@code y1} and {@code z1}
 * @param reef how many blocks at the back of a box belong to the corals; the radius of the ones in the middle of a column
 */
record Tank(boolean round, double x0, int y0, double z0, double x1, int y1, double z1, double reef) {

    /** A pane of glass: the middle of its lower edge, its size and where it looks. */
    record Pane(double x, double y, double z, double wide, double high, double yaw) {}

    /**
     * Where a fish is.
     *
     * @param yaw where it looks, as the game counts it
     */
    record Spot(double x, double y, double z, double yaw) {}

    /** Blocks between a fish and the glass. */
    private static final double GAP = 0.18;

    /** The golden angle spreads the fish evenly, however many there are. */
    private static final double SPREAD = 2.39996;

    static Tank box(int x0, int y0, int z0, int x1, int y1, int z1, int reef) {
        return new Tank(false, x0, y0, z0, x1, y1, z1, reef);
    }

    static Tank round(int x, int y0, int z, double radius, int y1, double reef) {
        return new Tank(true, x + 0.5, y0, z + 0.5, radius, y1, z + 0.5, reef);
    }

    double middleX() {
        return round ? x0 : (x0 + x1 + 1) / 2;
    }

    double middleZ() {
        return round ? z0 : (z0 + z1 + 1) / 2;
    }

    /** The surface of the water. */
    double top() {
        return y1 + 0.88;
    }

    /** Blocks of water in height. */
    double high() {
        return top() - y0;
    }

    List<Pane> panes() {
        if (!round) {
            return List.of(new Pane(middleX(), y0, z0 - 0.86, x1 - x0 + 1, y1 - y0 + 1, 180));
        }
        List<Pane> panes = new ArrayList<>();
        double out = x1 + 0.72;
        for (int side = 0; side < 8; side++) {
            double angle = side * Math.PI / 4;
            panes.add(new Pane(
                    x0 + Math.cos(angle) * out,
                    y0,
                    z0 + Math.sin(angle) * out,
                    2 * out * Math.tan(Math.PI / 8),
                    y1 - y0 + 1,
                    Math.toDegrees(angle) - 90));
        }
        return panes;
    }

    /** The longest a fish may be, in blocks, so that it can turn in here. */
    double longest() {
        return round ? Math.max(3.2, x1 * 0.62) : Math.min(3, Math.min((x1 - x0 + 1) * 0.46, (y1 - y0 + 1) * 0.62));
    }

    /**
     * Where the middle of a fish is at a moment. The first of them is the dearest: it has the best place in front.
     *
     * @param fish its number, from 0
     * @param size its length and half its height, in blocks
     * @param second the time; the way is the same for every number, so nothing has to be remembered
     */
    Spot swim(int fish, int count, double size, double tall, double second) {
        double low = y0 + 0.25 + tall;
        double room = Math.max(0, top() - 0.25 - tall - low);
        // The first swims at the height of the eyes of who stands in front, the others above and below.
        double level = fish == 0 ? Math.min(0.42, 1.2 / high()) : (fish * 0.618034 + 0.2) % 1;
        double y =
                low + Math.clamp(level, 0, 1) * room + Math.sin(second * 0.55 + fish * 1.7) * Math.min(0.12, room / 6);
        y = Math.clamp(y, low, low + room);
        double pace = (0.17 + 0.09 * ((fish * 0.37) % 1)) * (fish % 2 == 0 ? 1 : -1);
        return round ? ring(fish, size, y, pace * 0.8, second) : oval(fish, count, size, y, pace, second);
    }

    /** Around the corals in the middle of a column. */
    private Spot ring(int fish, double size, double y, double pace, double second) {
        // A long fish on a round way reaches farther out with its head and its tail than with its middle.
        double most = Math.sqrt(Math.max(1, Math.pow(x1 - 0.45 - GAP, 2) - size * size / 4)) - 0.25;
        double least = Math.min(most, reef + 0.7);
        double away = fish == 0 ? most : least + (most - least) * ((fish * 0.755) % 1);
        // Small circles are not swum faster than large ones.
        double angle = fish * SPREAD + second * pace * 3.4 / Math.max(2, away) + Math.sin(second * 0.13 + fish) * 0.3;
        double way = pace > 0 ? 0 : 180;
        return new Spot(x0 + Math.cos(angle) * away, y, z0 + Math.sin(angle) * away, Math.toDegrees(angle) + way);
    }

    /** Along the glass and back again a little behind. */
    private Spot oval(int fish, int count, double size, double y, double pace, double second) {
        double left = x0 + GAP + size / 2;
        double right = x1 + 1 - GAP - size / 2;
        double wide = Math.max(0.05, (right - left) / 2);
        double front = z0 + GAP + 0.22;
        double back = Math.max(front + 0.3, z1 + 1 - reef - 0.35);
        double deep = (back - front) / 2;
        // Lanes one behind the other; the dearest has the one at the glass.
        double lane = fish == 0 ? 0.12 : 0.15 + 0.85 * ((fish * 0.755) % 1);
        double thick = Math.min(deep, 0.16 + size * 0.09);
        double middle = front + thick + (back - front - 2 * thick) * (fish == 0 ? 0 : lane);
        double angle = fish * SPREAD + second * pace * 2.2 / Math.max(1, wide);
        double x = (left + right) / 2 + Math.cos(angle) * wide * (0.82 + 0.18 * Math.cos(fish * 1.9 + count));
        double z = middle + Math.sin(angle) * thick;
        double dx = -Math.sin(angle) * wide * pace;
        double dz = Math.cos(angle) * thick * pace;
        return new Spot(x, y, z, Math.toDegrees(Math.atan2(-dx, dz)));
    }

    /** Whether a block belongs to the tank: the water and its glass or what is right around them. */
    boolean frame(int x, int y, int z) {
        boolean height = y >= y0 - 1 && y <= y1 + 2;
        return height
                && (round
                        ? Math.hypot(x + 0.5 - x0, z + 0.5 - z0) < x1 + 1.5
                        : x >= x0 - 2 && x <= x1 + 2 && z >= z0 - 2 && z <= z1 + 1);
    }

    /** Whoever stands before this place is in front of the whole house. */
    double front() {
        return round ? z0 - x1 - 4 : z0 - 1;
    }

    /** Whether a place is in the water. */
    boolean holds(double x, double y, double z) {
        boolean height = y > y0 && y < top();
        return height
                && (round
                        ? Math.hypot(x - x0, z - z0) < x1 - 0.4
                        : x > x0 && x < x1 + 1 && z > z0 - 0.02 && z < z1 + 1);
    }
}
