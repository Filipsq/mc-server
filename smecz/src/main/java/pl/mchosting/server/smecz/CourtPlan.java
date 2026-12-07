package pl.mchosting.server.smecz;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;
import java.util.random.RandomGeneratorFactory;

/**
 * Blocks of one court, relative to its centre block: the block under the middle of the net has
 * x = 0, z = 0, and y = 0 is the first block above the floor. A wooden court with white lines, an
 * orange free zone, blue and red ends, the net with its posts, invisible walls so nobody walks off
 * or over the net, and colourful stands along both sides. Built with a fixed seed, so every court
 * looks the same.
 */
final class CourtPlan {

    /** One block, as a Minecraft material name. */
    record Placement(int x, int y, int z, String block) {}

    static final long SEED = 20261206L;

    /** Half the size of the inside of the walls, in blocks from the centre. */
    static final int WALL_X = 14;

    static final int WALL_Z = 24;
    /** High enough that even a double jump cannot get over the walls or the net. */
    static final int WALL_HEIGHT = 12;
    /** Changes whenever the plan changes, so built courts are rebuilt on the next start. */
    static final int VERSION = 5;

    static final int POST_X = 11;
    /** Rows of stands on each long side. */
    static final int STAND_ROWS = 4;

    private static final List<String> CROWD = List.of(
            "RED_WOOL",
            "BLUE_WOOL",
            "YELLOW_WOOL",
            "LIME_WOOL",
            "WHITE_WOOL",
            "ORANGE_WOOL",
            "LIGHT_BLUE_WOOL",
            "MAGENTA_WOOL",
            "PINK_WOOL",
            "CYAN_WOOL");

    private CourtPlan() {}

    static List<Placement> blocks() {
        RandomGenerator random = RandomGeneratorFactory.of("L64X128MixRandom").create(SEED);
        List<Placement> list = new ArrayList<>();
        // Floor.
        for (int x = -WALL_X + 1; x <= WALL_X - 1; x++) {
            for (int z = -WALL_Z + 1; z <= WALL_Z - 1; z++) {
                list.add(new Placement(x, -1, z, floor(x, z)));
            }
        }
        // Invisible walls around the floor.
        for (int y = 0; y < WALL_HEIGHT; y++) {
            for (int x = -WALL_X; x <= WALL_X; x++) {
                list.add(new Placement(x, y, -WALL_Z, "BARRIER"));
                list.add(new Placement(x, y, WALL_Z, "BARRIER"));
            }
            for (int z = -WALL_Z + 1; z <= WALL_Z - 1; z++) {
                list.add(new Placement(-WALL_X, y, z, "BARRIER"));
                list.add(new Placement(WALL_X, y, z, "BARRIER"));
            }
        }
        // The net, its posts and invisible blocks above and beside it: the halves stay apart.
        for (int x = -WALL_X + 1; x <= WALL_X - 1; x++) {
            for (int y = 0; y < WALL_HEIGHT; y++) {
                String block;
                int netTop = (int) Court.NET_TOP;
                if (Math.abs(x) < POST_X && y < netTop) {
                    block = "WHITE_STAINED_GLASS_PANE";
                } else if (Math.abs(x) == POST_X && y <= netTop) {
                    block = y == netTop ? "YELLOW_CONCRETE" : "WHITE_CONCRETE";
                } else {
                    block = "BARRIER";
                }
                list.add(new Placement(x, y, 0, block));
            }
        }
        // Stands: rows going up and back, with a crowd of coloured wool.
        for (int row = 0; row < STAND_ROWS; row++) {
            for (int side = -1; side <= 1; side += 2) {
                int x = side * (WALL_X + 1 + row);
                for (int z = -WALL_Z + 2; z <= WALL_Z - 2; z++) {
                    for (int y = -1; y < row; y++) {
                        list.add(new Placement(x, y, z, "GRAY_CONCRETE"));
                    }
                    if (random.nextDouble() < 0.7) {
                        list.add(new Placement(x, row, z, CROWD.get(random.nextInt(CROWD.size()))));
                    }
                }
            }
        }
        return list;
    }

    /** Floor block at ({@code x}, {@code z}). */
    static String floor(int x, int z) {
        int halfWidth = (int) Court.HALF_WIDTH; // 9: blocks -9..9
        int halfLength = (int) Court.HALF_LENGTH; // 17: blocks -17..17
        if (Math.abs(x) <= halfWidth && Math.abs(z) <= halfLength) {
            boolean line = Math.abs(x) == halfWidth || Math.abs(z) == halfLength || z == 0 || Math.abs(z) == 6;
            return line ? "WHITE_CONCRETE" : "BIRCH_PLANKS";
        }
        if (z <= -halfLength - 4) {
            return "BLUE_CONCRETE";
        }
        if (z >= halfLength + 4) {
            return "RED_CONCRETE";
        }
        return "ORANGE_TERRACOTTA";
    }
}
