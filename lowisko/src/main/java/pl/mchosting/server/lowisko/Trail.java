package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/**
 * The dotted line on a treasure map: from something everybody knows on the island to the X, on dry ground and without
 * climbing as long as there is such a way.
 */
final class Trail {

    /** What the line may start from. */
    enum Sign {
        PRZYSTAN("przystani"),
        RYBAK("rybaka"),
        WEDKARZ("wędkarza"),
        SZKUTNIK("szkutnika"),
        KRONIKARZ("kronikarza"),
        MIEJSCE(""),
        /** Nothing known is on the map: the line comes in from its edge. */
        BRZEG("");

        /** "Od rybaka". */
        private final String from;

        Sign(String from) {
            this.from = from;
        }
    }

    /**
     * Something on the island that is easy to find.
     *
     * @param from its name after "od"
     */
    record Start(Sign sign, String from, double x, double z) {}

    /** It has to be so far from the edge of the map, in blocks. */
    private static final int EDGE = 7;

    /** The line should be about this long, and never shorter than {@link #SHORT}. */
    private static final double LONG = 24;

    private static final double SHORT = 9;

    /** What a step costs that no one likes to make: up a wall, through water, through a house. */
    private static final int WALL = 25;

    private static final int WATER = 12;

    private Trail() {}

    /** Where the line to a spot begins. */
    static Start start(Spot spot) {
        List<Start> known = new ArrayList<>();
        for (Isle.Dock dock : Sea.docks()) {
            if (dock.island() == spot.island()) {
                known.add(new Start(Sign.PRZYSTAN, Sign.PRZYSTAN.from, dock.x(), dock.z()));
            }
        }
        for (Isle.Stand stand : Sea.stands()) {
            if (stand.island() == spot.island() && stand.role() != Isle.Role.PIRAT) {
                Sign sign = Sign.valueOf(stand.role().name());
                known.add(new Start(sign, sign.from, stand.x(), stand.z()));
            }
        }
        for (Isle.Sight sight : Sea.sights()) {
            if (ChartSheet.small(sight) && Sea.zone(sight.x(), sight.z()) == spot.island()) {
                known.add(new Start(Sign.MIEJSCE, "miejsca „" + sight.label() + "”", sight.x(), sight.z()));
            }
        }
        return known.stream()
                .filter(start -> inside(spot, start) && spot.away(start.x, start.z) >= SHORT)
                .min(Comparator.comparingDouble(start -> Math.abs(spot.away(start.x, start.z) - LONG)))
                // None is on the map: then the line comes in from the edge where the dock is.
                .orElseGet(() -> {
                    Start dock = known.getFirst();
                    return new Start(
                            Sign.BRZEG,
                            "strony " + dock.from,
                            Math.clamp(dock.x, spot.left() + EDGE, spot.left() + Survey.SIDE - EDGE),
                            Math.clamp(dock.z, spot.top() + EDGE, spot.top() + Survey.SIDE - EDGE));
                });
    }

    private static boolean inside(Spot spot, Start start) {
        double x = start.x - spot.left();
        double z = start.z - spot.top();
        return x >= EDGE && z >= EDGE && x <= Survey.SIDE - EDGE && z <= Survey.SIDE - EDGE;
    }

    /** The way as places of the {@link Survey}, from the start to the X. */
    static List<double[]> way(Survey survey, Spot spot, Start start) {
        int side = Survey.SIDE;
        double[] cost = new double[side * side];
        int[] from = new int[side * side];
        Arrays.fill(cost, Double.MAX_VALUE);
        PriorityQueue<double[]> open = new PriorityQueue<>(Comparator.comparingDouble(entry -> entry[1]));
        int goal = (spot.z() - spot.top()) * side + spot.x() - spot.left();
        int begin = (int) (start.z - spot.top()) * side + (int) (start.x - spot.left());
        cost[begin] = 0;
        open.add(new double[] {begin, 0});
        while (!open.isEmpty()) {
            double[] entry = open.poll();
            int place = (int) entry[0];
            if (entry[1] > cost[place]) {
                continue;
            }
            for (int dz = -1; dz <= 1; dz++) {
                for (int dx = -1; dx <= 1; dx++) {
                    int column = place % side + dx;
                    int row = place / side + dz;
                    if (column < 0 || row < 0 || column >= side || row >= side) {
                        continue;
                    }
                    double price = cost[place] + Math.hypot(dx, dz) * step(survey, place, column, row);
                    if (price < cost[row * side + column]) {
                        cost[row * side + column] = price;
                        from[row * side + column] = place;
                        open.add(new double[] {row * side + column, price});
                    }
                }
            }
        }
        List<double[]> way = new ArrayList<>();
        for (int place = goal; place != begin; place = from[place]) {
            way.add(new double[] {place % side + 0.5, place / side + 0.5});
        }
        way.add(new double[] {begin % side + 0.5, begin / side + 0.5});
        Collections.reverse(way);
        return smooth(way);
    }

    private static double step(Survey survey, int place, int column, int row) {
        Survey.Land land = survey.land(column, row);
        int up = Math.abs(survey.height(column, row) - survey.height(place % Survey.SIDE, place / Survey.SIDE));
        double price = 1 + Harbour.chance(column, row, 511) * 0.8 + (up > 1 ? WALL : 0);
        return switch (land) {
            case WATER, LAVA -> price + WATER;
            case WALL, ROOF -> price + WALL;
            default -> price;
        };
    }

    /** Nobody draws a line with corners. */
    private static List<double[]> smooth(List<double[]> way) {
        List<double[]> soft = new ArrayList<>();
        int reach = 3;
        for (int i = 0; i < way.size(); i++) {
            int wide = Math.min(reach, Math.min(i, way.size() - 1 - i));
            double x = 0;
            double z = 0;
            for (int j = i - wide; j <= i + wide; j++) {
                x += way.get(j)[0];
                z += way.get(j)[1];
            }
            soft.add(new double[] {x / (2 * wide + 1), z / (2 * wide + 1)});
        }
        return soft;
    }
}
