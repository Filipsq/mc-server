package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Where people stand who look at the aquarium of a house from outside, and how they get there from the street. Places are those of
 * the {@link Plot}. Pure: it knows no Bukkit.
 */
final class Terrace {

    /**
     * A place before the glass.
     *
     * @param yaw where the fish are from there
     */
    record Stand(Paths.Point at, double yaw) {}

    /** On the street right before the way that leads to the house. */
    static final Paths.Point GATE = new Paths.Point(0.5, -4.5);

    /** At most so many places are before one aquarium. */
    static final int PLACES = 14;

    /** Blocks between two people at least. */
    private static final double APART = 1.4;

    /** Blocks between the glass and who stands before it. */
    private static final double NEAR = 1.1;

    private static final double FAR = 3.4;

    /** Half of the way from the street to the deck. */
    private static final int WAY = 1;

    private static final Map<Integer, Terrace> ALL = new ConcurrentHashMap<>();

    /** The middle one first. */
    final List<Stand> stands;

    private final Paths ground;

    private Terrace(House house, Tank tank) {
        ground = new Paths(
                -Plot.WIDE,
                -5,
                1,
                2 * Plot.WIDE + 1,
                Plot.BACK + 6,
                (column, row) -> free(house, column - Plot.WIDE, row - 5));
        stands = stands(tank);
    }

    /** That of a stage with an aquarium. It is looked at when somebody asks for it the first time, which takes a moment. */
    static Terrace of(int stage) {
        return ALL.computeIfAbsent(
                stage, key -> new Terrace(House.of(key), House.of(key).tank().orElseThrow()));
    }

    private static boolean free(House house, int x, int z) {
        // The way to the house belongs to the settlement; beside it there is nobody but the post with the name.
        return z < 0 && Math.abs(x) <= WAY
                || z >= Plot.FRONT
                        && Walkway.floor(house.at(x, Harbour.DECK, z))
                        && Walkway.feet(house.at(x, Harbour.DECK + 1, z))
                        && house.at(x, Harbour.DECK + 2, z).equals("air");
    }

    /** What a step onto a block costs, or 0 where nobody can walk. */
    int cost(double x, double z) {
        return ground.cost(x, z);
    }

    /** The corners of the way between two places. */
    List<Paths.Point> way(Paths.Point from, Paths.Point to) {
        return ground.way(from, to);
    }

    /** Before a wall of glass they stand close together in two rows, around a column as far from each other as possible. */
    private List<Stand> stands(Tank tank) {
        List<Paths.Point> free = new ArrayList<>();
        Paths.Point front = new Paths.Point(tank.middleX(), tank.front() - 1.5);
        for (double x = 0.5 - Plot.WIDE; x < Plot.WIDE; x++) {
            for (double z = 0.5; z < Plot.BACK; z++) {
                Paths.Point at = new Paths.Point(x, z);
                if (cost(x, z) > 0 && sees(tank, at) && !way(GATE, at).isEmpty()) {
                    free.add(at);
                }
            }
        }
        List<Stand> stands = new ArrayList<>();
        Comparator<Paths.Point> first = Comparator.comparingDouble(at -> at.away(front.x(), front.z()));
        while (stands.size() < PLACES && !free.isEmpty()) {
            Paths.Point next = tank.round() && !stands.isEmpty()
                    ? free.stream()
                            .max(Comparator.comparingDouble(at -> least(stands, at)))
                            .orElseThrow()
                    : free.stream().min(first).orElseThrow();
            stands.add(new Stand(next, yaw(tank, next)));
            free.removeIf(at -> least(stands, at) < APART);
        }
        return List.copyOf(stands);
    }

    private static double least(List<Stand> stands, Paths.Point at) {
        return stands.stream()
                .mapToDouble(stand -> stand.at.away(at.x(), at.z()))
                .min()
                .orElseThrow();
    }

    /** Whether there is nothing but a few blocks of deck between a place and the glass. */
    private static boolean sees(Tank tank, Paths.Point at) {
        if (tank.round()) {
            double away = at.away(tank.x0(), tank.z0()) - tank.x1();
            // From behind one does not come around to the street.
            return away >= NEAR && away <= FAR && at.z() < tank.z0() + 1;
        }
        double away = tank.front() - at.z();
        return away >= NEAR - 0.7 && away <= FAR && at.x() > tank.x0() - 0.6 && at.x() < tank.x1() + 1.6;
    }

    /** To the glass right ahead, turned a little to its middle. */
    private static double yaw(Tank tank, Paths.Point at) {
        double toX = tank.round() ? tank.x0() : (at.x() + tank.middleX()) / 2;
        return Math.toDegrees(Math.atan2(at.x() - toX, tank.middleZ() - at.z()));
    }
}
