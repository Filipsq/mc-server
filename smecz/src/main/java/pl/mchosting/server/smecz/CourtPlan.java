package pl.mchosting.server.smecz;

import java.util.List;

/** Match hall centred on the net. Its shell and stands sit outside the existing play volume. */
final class CourtPlan {

    /** One block, as a Minecraft material name. */
    record Placement(int x, int y, int z, String block) {}

    /** Half the size of the inside of the walls, in blocks from the centre. */
    static final int WALL_X = 14;

    static final int WALL_Z = 24;
    /** High enough that even a double jump cannot get over the walls or the net. */
    static final int WALL_HEIGHT = 12;
    /** Changes whenever the plan changes, so built courts are rebuilt on the next start. */
    static final int VERSION = 7;

    static final int POST_X = 11;
    /** Rows of stands on each long side. */
    static final int STAND_ROWS = 4;

    static final int HALL_X = WALL_X + 2 * STAND_ROWS + 1;
    static final int HALL_Z = WALL_Z + 6;

    private static final HallPlan.Surface SURFACE =
            new HallPlan.Surface((int) Court.HALF_WIDTH, (int) Court.HALF_LENGTH, 6, WALL_X, WALL_Z);

    private CourtPlan() {}

    static List<Placement> blocks() {
        HallPlan hall = new HallPlan(HALL_X, HALL_Z, CourtPlan::floor);
        for (int side : new int[] {-1, 1}) {
            hall.stands(side, WALL_X + 1, 0, STAND_ROWS);
            hall.scoreboard(side);
            // Backlit team colours behind the serving area.
            for (int x = -HALL_X + 1; x < HALL_X; x++) {
                for (int y = 0; y < 5; y++) {
                    int stripe = Math.abs(x) % 8;
                    String team = side < 0 ? "BLUE_CONCRETE" : "RED_CONCRETE";
                    String block = y == 4 ? "SEA_LANTERN" : Math.abs(stripe - 4) == y ? "WHITE_CONCRETE" : team;
                    hall.put(x, y, side * (HALL_Z - 1), block);
                }
            }
        }
        // Invisible walls around the floor.
        for (int y = 0; y < WALL_HEIGHT; y++) {
            for (int x = -WALL_X; x <= WALL_X; x++) {
                hall.put(x, y, -WALL_Z, "BARRIER");
                hall.put(x, y, WALL_Z, "BARRIER");
            }
            for (int z = -WALL_Z + 1; z <= WALL_Z - 1; z++) {
                hall.put(-WALL_X, y, z, "BARRIER");
                hall.put(WALL_X, y, z, "BARRIER");
            }
        }
        // The net, its posts and invisible blocks above and beside it: the halves stay apart.
        for (int x = -WALL_X + 1; x <= WALL_X - 1; x++) {
            for (int y = 0; y < WALL_HEIGHT; y++) {
                String block;
                int netTop = (int) Court.NET_TOP;
                if (Math.abs(x) < POST_X && y < netTop) {
                    block = y == netTop - 1 ? "WHITE_STAINED_GLASS_PANE" : "BLACK_STAINED_GLASS_PANE";
                } else if (Math.abs(x) == POST_X && y <= netTop) {
                    block = y == netTop ? "OCHRE_FROGLIGHT" : x < 0 ? "BLUE_CONCRETE" : "RED_CONCRETE";
                } else {
                    block = "BARRIER";
                }
                hall.put(x, y, 0, block);
            }
        }
        return hall.blocks();
    }

    static String floor(int x, int z) {
        int dx = Math.abs(x);
        int dz = Math.abs(z);
        if (dx <= WALL_X && dz <= WALL_Z) {
            return SURFACE.floor(dx, dz);
        }
        return (dx + dz) % 8 == 0 ? "POLISHED_ANDESITE" : "SMOOTH_STONE";
    }
}
