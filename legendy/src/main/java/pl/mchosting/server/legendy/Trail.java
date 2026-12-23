package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;

/**
 * The way over the plaza to one place, from wherever the player stands: around the fountain, the trees and the walls,
 * and straight where nothing is in the way. Worked out once from the blocks of the {@link Lobby}. Pure.
 */
final class Trail {
    /**
     * A mark on the way in lobby coordinates (whole numbers are the middles of blocks) and the way it points.
     *
     * @param number which mark it is, counted from the goal
     */
    record Step(int number, double x, double z, double dx, double dz) {}

    /** The plaza the trails lead over: beyond it is the ring wall. */
    private static final int REACH = 66;

    private static final int SIDE = 2 * REACH + 1;
    /** How many blocks a way keeps off what stands in it, where there is room. */
    private static final int ROOM = 3;

    /** The ground on which a player can walk, the same for every trail. */
    static final class Ground {
        /** For every cell what walking over it costs: 1 in the open, more beside a wall, 0 where nobody can walk. */
        private final float[] cost = new float[SIDE * SIDE];

        static Ground of(LobbyCanvas blocks) {
            Ground ground = new Ground();
            boolean[] free = new boolean[SIDE * SIDE];
            for (int x = -REACH; x <= REACH; x++)
                for (int z = -REACH; z <= REACH; z++)
                    free[index(x, z)] = Math.hypot(x, z) < REACH
                            && solid(blocks.get(x, 0, z))
                            && passable(blocks.get(x, 1, z))
                            && passable(blocks.get(x, 2, z));
            for (int x = -REACH; x <= REACH; x++)
                for (int z = -REACH; z <= REACH; z++) {
                    if (!free[index(x, z)]) continue;
                    double near = ROOM;
                    for (int i = -ROOM; i <= ROOM; i++)
                        for (int j = -ROOM; j <= ROOM; j++)
                            if (!inside(x + i, z + j) || !free[index(x + i, z + j)])
                                near = Math.min(near, Math.hypot(i, j));
                    ground.cost[index(x, z)] = (float) (1 + 2.5 * (ROOM - near) / ROOM);
                }
            return ground;
        }

        private static boolean solid(String block) {
            String name = LobbyCanvas.name(block);
            return !name.equals(LobbyCanvas.AIR) && !name.equals("water");
        }

        private static boolean passable(String block) {
            String name = LobbyCanvas.name(block);
            return switch (name) {
                case LobbyCanvas.AIR,
                        "light",
                        "short_grass",
                        "tall_grass",
                        "fern",
                        "allium",
                        "azure_bluet",
                        "cornflower",
                        "oxeye_daisy",
                        "poppy",
                        "dandelion",
                        "lily_of_the_valley",
                        "pink_petals" -> true;
                default -> name.endsWith("_carpet") || name.endsWith("_tulip");
            };
        }

        boolean free(int x, int z) {
            return inside(x, z) && cost[index(x, z)] > 0;
        }

        /** Whether a player can walk straight from one place to another without touching anything. */
        private boolean straight(double x0, double z0, double x1, double z1) {
            double length = Math.hypot(x1 - x0, z1 - z0);
            int steps = (int) Math.ceil(length * 3);
            for (int i = 0; i <= steps; i++) {
                double t = steps == 0 ? 0 : (double) i / steps;
                double x = x0 + (x1 - x0) * t, z = z0 + (z1 - z0) * t;
                // Close to its ends the way may pass a wall: the player or the goal stands there.
                double near = Math.min(t, 1 - t) * length;
                if (!free((int) Math.round(x), (int) Math.round(z))) {
                    if (near > 1.6) return false;
                } else if (near > 3 && cost[index((int) Math.round(x), (int) Math.round(z))] > 2.5) return false;
            }
            return true;
        }
    }

    private final Ground ground;
    private final double goalX, goalZ;
    /** For every cell the next one on the way to the goal, -1 where there is no way. */
    private final int[] next = new int[SIDE * SIDE];

    private final float[] far = new float[SIDE * SIDE];

    /** The ways to a place, which may itself be blocked: an anvil, an egg. */
    Trail(Ground ground, double goalX, double goalZ) {
        this.ground = ground;
        this.goalX = goalX;
        this.goalZ = goalZ;
        Arrays.fill(next, -1);
        Arrays.fill(far, Float.MAX_VALUE);
        int start = index((int) Math.round(goalX), (int) Math.round(goalZ));
        far[start] = 0;
        next[start] = start;
        record Reached(int cell, float far) {}
        PriorityQueue<Reached> open = new PriorityQueue<>((a, b) -> Float.compare(a.far, b.far));
        open.add(new Reached(start, 0));
        while (!open.isEmpty()) {
            Reached at = open.poll();
            if (at.far > far[at.cell]) continue;
            int x = at.cell / SIDE - REACH, z = at.cell % SIDE - REACH;
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0 || !inside(x + dx, z + dz)) continue;
                    int to = index(x + dx, z + dz);
                    float cost = ground.cost[to];
                    if (cost == 0) {
                        // Out of a blocked goal the way leads over what stands right around it.
                        if (Math.hypot(x + dx - goalX, z + dz - goalZ) > 3) continue;
                        cost = 4;
                    } else if (dx != 0 && dz != 0 && !(ground.free(x + dx, z) && ground.free(x, z + dz)) && at.far > 0)
                        continue;
                    float total = at.far + cost * (float) Math.hypot(dx, dz);
                    if (total >= far[to]) continue;
                    far[to] = total;
                    next[to] = at.cell;
                    open.add(new Reached(to, total));
                }
        }
    }

    private static boolean inside(int x, int z) {
        return Math.abs(x) <= REACH && Math.abs(z) <= REACH;
    }

    private static int index(int x, int z) {
        return (x + REACH) * SIDE + z + REACH;
    }

    /**
     * The way from a place to the goal: marks {@code spacing} blocks apart, the first of them nearest to the player.
     * They are counted from the goal, so those far ahead stay where they are while the player walks.
     *
     * @param most how many marks there may be; the ones by the player come first
     */
    List<Step> from(double x, double z, double spacing, int most) {
        List<double[]> corners = corners(x, z);
        if (corners.size() < 2) return List.of();
        // From the goal back to the player.
        List<Step> steps = new ArrayList<>();
        double ahead = spacing * .75;
        for (int i = corners.size() - 1; i > 0; i--) {
            double[] to = corners.get(i), from = corners.get(i - 1);
            double dx = to[0] - from[0], dz = to[1] - from[1], length = Math.hypot(dx, dz);
            if (length < 1e-6) continue;
            dx /= length;
            dz /= length;
            for (; ahead <= length; ahead += spacing)
                steps.add(new Step(steps.size(), to[0] - dx * ahead, to[1] - dz * ahead, dx, dz));
            ahead -= length;
        }
        java.util.Collections.reverse(steps);
        // Nothing under the player's feet.
        while (!steps.isEmpty() && Math.hypot(steps.getFirst().x - x, steps.getFirst().z - z) < 1.2)
            steps.removeFirst();
        return round(steps.size() > most ? steps.subList(0, most) : steps);
    }

    /** How far it is to the goal on foot, or a negative number where there is no way. */
    double length(double x, double z) {
        List<double[]> corners = corners(x, z);
        if (corners.isEmpty()) return -1;
        double length = 0;
        for (int i = 1; i < corners.size(); i++)
            length += Math.hypot(corners.get(i)[0] - corners.get(i - 1)[0], corners.get(i)[1] - corners.get(i - 1)[1]);
        return length;
    }

    /** Marks at a corner turn a little at a time instead of all at once. */
    private static List<Step> round(List<Step> steps) {
        List<Step> all = new ArrayList<>(steps.size());
        for (int i = 0; i < steps.size(); i++) {
            Step at = steps.get(i);
            Step before = steps.get(Math.max(0, i - 1)), after = steps.get(Math.min(steps.size() - 1, i + 1));
            double dx = before.dx + 2 * at.dx + after.dx, dz = before.dz + 2 * at.dz + after.dz;
            double length = Math.hypot(dx, dz);
            all.add(length < 1e-6 ? at : new Step(at.number, at.x, at.z, dx / length, dz / length));
        }
        return all;
    }

    /** The places where the way turns, from the player to the goal; empty where there is no way. */
    private List<double[]> corners(double x, double z) {
        int cell = nearest(x, z);
        if (cell < 0) return List.of();
        List<double[]> way = new ArrayList<>();
        way.add(new double[] {x, z});
        for (int at = cell; ; at = next[at]) {
            way.add(new double[] {at / SIDE - REACH, at % SIDE - REACH});
            if (next[at] == at) break;
        }
        way.set(way.size() - 1, new double[] {goalX, goalZ});
        // Straight on as far as one can see.
        List<double[]> corners = new ArrayList<>();
        int at = 0;
        corners.add(way.getFirst());
        while (at < way.size() - 1) {
            int to = at + 1;
            for (int far = way.size() - 1; far > to; far--)
                if (ground.straight(way.get(at)[0], way.get(at)[1], way.get(far)[0], way.get(far)[1])) {
                    to = far;
                    break;
                }
            corners.add(way.get(to));
            at = to;
        }
        return corners;
    }

    /** The cell nearest to a place from which there is a way, or -1. */
    private int nearest(double x, double z) {
        int cx = (int) Math.round(x), cz = (int) Math.round(z), best = -1;
        double least = Double.MAX_VALUE;
        for (int i = cx - 3; i <= cx + 3; i++)
            for (int j = cz - 3; j <= cz + 3; j++) {
                if (!inside(i, j) || next[index(i, j)] < 0) continue;
                double far = Math.hypot(i - x, j - z);
                if (far < least) {
                    least = far;
                    best = index(i, j);
                }
            }
        return best;
    }
}
