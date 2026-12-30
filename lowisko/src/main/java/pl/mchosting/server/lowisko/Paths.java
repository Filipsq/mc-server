package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;

/**
 * The cheapest ways over a ground of squares: over the streets of a settlement for {@link Walkway} and over the water for
 * {@link Fairway}. They keep away from walls and shores where there is room for it. Pure.
 */
final class Paths {

    /** A place seen from above. */
    record Point(double x, double z) {

        double away(double toX, double toZ) {
            return Math.hypot(toX - x, toZ - z);
        }
    }

    /** Whether somebody can be on a square, counted from the corner in the north-west. */
    @FunctionalInterface
    interface Free {
        boolean at(int column, int row);
    }

    /** What a step costs, times ten: straight on and across. */
    private static final int STEP = 10;

    private static final int ACROSS = 14;

    /** So much worse is a step right beside something one could run into. */
    private static final int NARROW = 4;

    /** Who is where nobody can be is taken to the nearest free place at most so many squares away. */
    private static final int NEAREST = 7;

    /** A straight line may cost that much more than the way it takes the place of, and so many blocks: few corners look better. */
    private static final double SLACK = 1.02;

    private static final double SPARE = 6;

    private final double west;
    private final double north;
    private final double side;
    private final int columns;
    private final int rows;

    /** What a step onto every square costs; 0 where nobody can go. */
    private final byte[] costs;

    /**
     * Looks at the whole ground, which takes a moment.
     *
     * @param side of a square, in blocks
     */
    Paths(double west, double north, double side, int columns, int rows, Free free) {
        this.west = west;
        this.north = north;
        this.side = side;
        this.columns = columns;
        this.rows = rows;
        costs = new byte[columns * rows];
        for (int column = 0; column < columns; column++) {
            for (int row = 0; row < rows; row++) {
                if (free.at(column, row)) {
                    costs[square(column, row)] = NARROW;
                }
            }
        }
        for (int square = 0; square < costs.length; square++) {
            if (costs[square] > 0 && roomy(square / rows, square % rows)) {
                costs[square] = 1;
            }
        }
    }

    private boolean roomy(int column, int row) {
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                if (cost(column + i, row + j) == 0) {
                    return false;
                }
            }
        }
        return true;
    }

    private int square(int column, int row) {
        return column * rows + row;
    }

    private int cost(int column, int row) {
        return column >= 0 && column < columns && row >= 0 && row < rows ? costs[square(column, row)] : 0;
    }

    /** What a step onto the square at this place costs, or 0 where nobody can go. */
    int cost(double x, double z) {
        return cost(column(x), row(z));
    }

    private int column(double x) {
        return (int) Math.floor((x - west) / side);
    }

    private int row(double z) {
        return (int) Math.floor((z - north) / side);
    }

    private Point middle(int square) {
        return new Point(west + (square / rows + 0.5) * side, north + (square % rows + 0.5) * side);
    }

    /**
     * The way from one place to another.
     *
     * @return the corners where it turns without the place where it begins, the last one is where it ends; nothing if there is none
     */
    List<Point> way(Point from, Point to) {
        int start = nearest(from);
        int goal = nearest(to);
        if (start < 0 || goal < 0) {
            return List.of();
        }
        int[] whole = search(start, goal);
        if (whole.length == 0) {
            return List.of();
        }
        List<Point> corners = straight(whole);
        // A place that is free itself is met exactly.
        if (cost(to.x, to.z) > 0) {
            Point last = corners.size() > 1 ? corners.get(corners.size() - 2) : middle(start);
            if (line(last, to) < Double.MAX_VALUE) {
                corners.set(corners.size() - 1, to);
            } else {
                corners.add(to);
            }
        }
        return List.copyOf(corners);
    }

    /** Blocks along a way that begins somewhere. */
    static double length(Point from, List<Point> way) {
        double sum = 0;
        Point last = from;
        for (Point corner : way) {
            sum += corner.away(last.x, last.z);
            last = corner;
        }
        return sum;
    }

    /** How far a place is beside a way that begins somewhere. */
    static double aside(Point at, Point from, List<Point> way) {
        double least = at.away(from.x, from.z);
        Point last = from;
        for (Point corner : way) {
            double x = corner.x - last.x;
            double z = corner.z - last.z;
            double length = x * x + z * z;
            double part = length < 1e-9 ? 0 : Math.clamp(((at.x - last.x) * x + (at.z - last.z) * z) / length, 0, 1);
            least = Math.min(least, at.away(last.x + x * part, last.z + z * part));
            last = corner;
        }
        return least;
    }

    private int nearest(Point at) {
        int column = column(at.x);
        int row = row(at.z);
        int best = -1;
        double least = Double.MAX_VALUE;
        for (int i = -NEAREST; i <= NEAREST; i++) {
            for (int j = -NEAREST; j <= NEAREST; j++) {
                double away = Math.hypot(i, j);
                if (away < least && cost(column + i, row + j) > 0) {
                    least = away;
                    best = square(column + i, row + j);
                }
            }
        }
        return best;
    }

    /** Every square of the cheapest way, from the first to the last; nothing if there is none. */
    private int[] search(int start, int goal) {
        int[] spent = new int[costs.length];
        int[] before = new int[costs.length];
        Arrays.fill(spent, Integer.MAX_VALUE);
        PriorityQueue<Long> open = new PriorityQueue<>();
        spent[start] = 0;
        before[start] = -1;
        open.add((long) least(start, goal) << 32 | start);
        while (!open.isEmpty()) {
            long next = open.remove();
            int at = (int) next;
            if (at == goal) {
                return trace(before, goal);
            }
            if (next >> 32 > spent[at] + least(at, goal)) {
                continue;
            }
            int column = at / rows;
            int row = at % rows;
            for (int i = -1; i <= 1; i++) {
                for (int j = -1; j <= 1; j++) {
                    int step = cost(column + i, row + j);
                    boolean across = i != 0 && j != 0;
                    // Nobody squeezes through between two corners.
                    if (step == 0
                            || i == 0 && j == 0
                            || across && (cost(column + i, row) == 0 || cost(column, row + j) == 0)) {
                        continue;
                    }
                    int to = square(column + i, row + j);
                    int sum = spent[at] + step * (across ? ACROSS : STEP);
                    if (sum < spent[to]) {
                        spent[to] = sum;
                        before[to] = at;
                        open.add((long) (sum + least(to, goal)) << 32 | to);
                    }
                }
            }
        }
        return new int[0];
    }

    /** What the way to the goal costs at least. */
    private int least(int from, int goal) {
        int i = Math.abs(from / rows - goal / rows);
        int j = Math.abs(from % rows - goal % rows);
        return STEP * Math.max(i, j) + (ACROSS - STEP) * Math.min(i, j);
    }

    private static int[] trace(int[] before, int goal) {
        int count = 0;
        for (int at = goal; at >= 0; at = before[at]) {
            count++;
        }
        int[] way = new int[count];
        for (int at = goal; at >= 0; at = before[at]) {
            way[--count] = at;
        }
        return way;
    }

    /** Only the corners: from each one straight on to the farthest place that can be reached without a worse way. */
    private List<Point> straight(int[] way) {
        double[] spent = new double[way.length];
        for (int i = 1; i < way.length; i++) {
            spent[i] = spent[i - 1] + line(middle(way[i - 1]), middle(way[i]));
        }
        List<Point> corners = new ArrayList<>();
        for (int at = 0; at < way.length - 1; ) {
            int next = way.length - 1;
            while (next > at + 1
                    && line(middle(way[at]), middle(way[next])) > (spent[next] - spent[at]) * SLACK + SPARE) {
                next--;
            }
            corners.add(middle(way[next]));
            at = next;
        }
        if (corners.isEmpty()) {
            corners.add(middle(way[0]));
        }
        return corners;
    }

    /** What the straight line between two places costs, in blocks; more than anything if something is in the way. */
    double line(Point from, Point to) {
        double dx = Math.abs(to.x - from.x) / side;
        double dz = Math.abs(to.z - from.z) / side;
        int east = to.x < from.x ? -1 : 1;
        int south = to.z < from.z ? -1 : 1;
        int column = column(from.x);
        int row = row(from.z);
        int cost = cost(column, row);
        double partX = (from.x - west) / side - column;
        double partZ = (from.z - north) / side - row;
        // How much of the line is behind us, from 0 to 1, where the next square begins in each direction.
        double nextX = dx == 0 ? 2 : (east < 0 ? partX : 1 - partX) / dx;
        double nextZ = dz == 0 ? 2 : (south < 0 ? partZ : 1 - partZ) / dz;
        double sum = 0;
        double done = 0;
        while (cost > 0 && Math.min(nextX, nextZ) < 1) {
            double next = Math.min(nextX, nextZ);
            sum += (next - done) * cost;
            done = next;
            boolean corner = Math.abs(nextX - nextZ) < 1e-9;
            if (corner && (cost(column + east, row) == 0 || cost(column, row + south) == 0)) {
                return Double.MAX_VALUE;
            }
            boolean across = corner || nextX < nextZ;
            if (corner || !across) {
                row += south;
                nextZ += 1 / dz;
            }
            if (across) {
                column += east;
                nextX += 1 / dx;
            }
            cost = cost(column, row);
        }
        return cost == 0 ? Double.MAX_VALUE : (sum + (1 - done) * cost) * from.away(to.x, to.z);
    }
}
