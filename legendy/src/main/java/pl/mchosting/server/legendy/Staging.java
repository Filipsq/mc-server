package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.List;

/** Decides how a boss attack is staged on the arena floor. Coordinates are relative to the arena centre. */
final class Staging {
    /** What the boss visibly does when the attack lands. */
    enum Kind {
        /** The boss's weapon sweeps across the marked ground. */
        CLEAVE,
        /** Blocks are ripped out of the floor, lifted and thrown at the marked ground. */
        HURL,
        /** Spikes, shadows or growths burst out of the marked ground. */
        ERUPT,
        /** Pillars of light or lightning come down on the marked ground. */
        BEAM
    }

    record Cell(int x, int z) {}

    static final int REACH = 11;
    static final int MAX_TILES = 160;

    private static final Kind C = Kind.CLEAVE, H = Kind.HURL, E = Kind.ERUPT, B = Kind.BEAM;
    // Rows are regions, columns are the three basic moves and the signature move.
    private static final Kind[][] BOSS = {
        {C, C, H, E},
        {C, B, E, B},
        {E, E, H, E},
        {C, E, C, E},
        {H, E, E, E},
        {H, E, H, E},
        {E, C, E, B},
        {E, H, B, E},
        {B, C, B, B},
        {C, E, E, E}
    };

    static Kind kind(int zone, int move) {
        return switch (move) {
            case 0, 1, 2 -> BOSS[zone][move];
            case 3 -> Kind.ERUPT;
            case 4 -> Kind.CLEAVE;
            case 5 -> Kind.BEAM;
            case Hazard.SIGNATURE -> BOSS[zone][3];
            default -> throw new IllegalArgumentException("Unknown move " + move);
        };
    }

    /** Every floor cell of the round arena that the attack will hit. */
    static List<Cell> cells(Hazard hazard) {
        List<Cell> cells = new ArrayList<>();
        for (int x = -REACH; x <= REACH; x++)
            for (int z = -REACH; z <= REACH; z++)
                if (x * x + z * z <= 120 && hazard.hits(x, z)) cells.add(new Cell(x, z));
        return cells;
    }

    /** Keeps large areas readable and cheap: above the limit only a chessboard of cells is marked. */
    static List<Cell> thin(List<Cell> cells, int limit) {
        if (cells.size() <= limit) return cells;
        return cells.stream().filter(c -> Math.floorMod(c.x() + c.z(), 2) == 0).toList();
    }

    /** Picks up to {@code count} cells spread over the area, starting with the one nearest to the given point. */
    static List<Cell> marks(List<Cell> cells, int count, double nearX, double nearZ) {
        List<Cell> picked = new ArrayList<>();
        if (cells.isEmpty() || count <= 0) return picked;
        double[] gap = new double[cells.size()];
        int next = 0;
        for (int i = 0; i < cells.size(); i++) {
            gap[i] = Double.MAX_VALUE;
            if (distance(cells.get(i), nearX, nearZ) < distance(cells.get(next), nearX, nearZ)) next = i;
        }
        while (picked.size() < Math.min(count, cells.size())) {
            Cell chosen = cells.get(next);
            picked.add(chosen);
            next = -1;
            for (int i = 0; i < cells.size(); i++) {
                gap[i] = Math.min(gap[i], distance(cells.get(i), chosen.x(), chosen.z()));
                if (next < 0 || gap[i] > gap[next]) next = i;
            }
        }
        return picked;
    }

    private static double distance(Cell cell, double x, double z) {
        return Math.hypot(cell.x() - x, cell.z() - z);
    }

    private Staging() {}
}
