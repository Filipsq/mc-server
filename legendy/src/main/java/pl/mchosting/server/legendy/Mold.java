package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Lair.GLADE;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import pl.mchosting.server.legendy.MatronFight.Daughter;

/**
 * The mold that creeps over the floor of the glade, {@link Lair#GLADE}, block by block: around every daughter who has dug
 * herself in, and behind whoever carries the plague. Pure logic without Bukkit.
 */
final class Mold {
    /** How many blocks from the middle of the glade it is looked for, both ways. */
    static final int REACH = 20;

    static final int SIDE = 2 * REACH + 1;
    /** How ragged its edge is. */
    private static final double RAGGED = 1.3;

    private static final double SLANTED = Math.sqrt(2);

    /** The blocks somebody can walk on, those it can grow on, and those it covers. */
    private final boolean[] open = new boolean[SIDE * SIDE],
            soil = new boolean[SIDE * SIDE],
            covered = new boolean[SIDE * SIDE];
    /** The tick until which a trail lasts on each of them. */
    private final int[] trail = new int[SIDE * SIDE];

    Mold() {
        for (int i = 0; i < soil.length; i++) {
            int x = x(i), z = z(i);
            boolean dry = MatronFight.SPRINGS.stream().allMatch(spring -> spring.far(x, z) > MatronFight.BASIN + .7);
            double far = Math.hypot(x, z);
            open[i] = GLADE.edge(x, z) < -.4 && far > MatronFight.STALK + .4;
            soil[i] = dry && GLADE.edge(x, z) < -.3 && far > MatronFight.STALK - .6;
        }
    }

    static int x(int block) {
        return block % SIDE - REACH;
    }

    static int z(int block) {
        return block / SIDE - REACH;
    }

    /** The number of the block a spot is on, or -1 outside the glade. */
    static int block(double x, double z) {
        int i = (int) Math.rint(x) + REACH, j = (int) Math.rint(z) + REACH;
        return i < 0 || j < 0 || i >= SIDE || j >= SIDE ? -1 : j * SIDE + i;
    }

    /** Whether anything grows there at all. */
    boolean grows(int block) {
        return soil[block];
    }

    boolean covers(int block) {
        return covered[block];
    }

    boolean covers(double x, double z) {
        int block = block(x, z);
        return block >= 0 && covered[block];
    }

    /** The same number for a block every time, 0 to 1. */
    static double ragged(int block) {
        double n = Math.sin(x(block) * 127.1 + z(block) * 311.7) * 43758.5453;
        return n - Math.floor(n);
    }

    /** It grows and withers. */
    void creep(List<Daughter> daughters, int now) {
        for (int i = 0; i < covered.length; i++) covered[i] = soil[i] && now < trail[i];
        for (Daughter daughter : daughters) {
            double reach = daughter.reach(now);
            if (reach <= 0) continue;
            int far = (int) Math.ceil(reach),
                    middleX = (int) Math.rint(daughter.x),
                    middleZ = (int) Math.rint(daughter.z);
            for (int x = middleX - far; x <= middleX + far; x++)
                for (int z = middleZ - far; z <= middleZ + far; z++) {
                    int i = block(x, z);
                    if (i >= 0 && soil[i] && Math.hypot(x - daughter.x, z - daughter.z) + RAGGED * ragged(i) <= reach)
                        covered[i] = true;
                }
        }
    }

    /** Somebody has walked here with the plague. */
    void tread(double x, double z, double wide, int until) {
        for (int i = (int) Math.floor(x - wide); i <= x + wide; i++)
            for (int j = (int) Math.floor(z - wide); j <= z + wide; j++) {
                int block = block(i, j);
                if (block >= 0 && Math.hypot(i - x, j - z) <= wide) trail[block] = Math.max(trail[block], until);
            }
    }

    /** All trails are gone. */
    void sweep() {
        Arrays.fill(trail, 0);
    }

    /** Where somebody can walk who does not want to touch any mold. */
    private boolean free(int x, int z) {
        int block = block(x, z);
        return block >= 0 && open[block] && !covered[block];
    }

    /**
     * How many blocks somebody has to go from a spot to every block of the glade without treading on mold; infinite where
     * there is no way.
     */
    double[] ways(double fromX, double fromZ) {
        double[] ways = new double[SIDE * SIDE];
        Arrays.fill(ways, Double.POSITIVE_INFINITY);
        int start = block(fromX, fromZ);
        if (start < 0) return ways;
        record Step(int block, double far) {}
        PriorityQueue<Step> next = new PriorityQueue<>(Comparator.comparingDouble(Step::far));
        ways[start] = 0;
        next.add(new Step(start, 0));
        while (!next.isEmpty()) {
            Step step = next.poll();
            if (step.far > ways[step.block]) continue;
            int x = x(step.block), z = z(step.block);
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) {
                    // Nobody squeezes through between two corners.
                    if (dx == 0 && dz == 0 || !free(x + dx, z + dz) || !free(x + dx, z) && !free(x, z + dz)) continue;
                    double far = step.far + (dx != 0 && dz != 0 ? SLANTED : 1);
                    int block = block(x + dx, z + dz);
                    if (far >= ways[block]) continue;
                    ways[block] = far;
                    next.add(new Step(block, far));
                }
        }
        return ways;
    }
}
