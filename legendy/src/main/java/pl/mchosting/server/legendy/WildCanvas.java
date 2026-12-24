package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The blocks of one room of a dungeon as block-state strings, built once by {@link WildBuilder} and then only read.
 * Coordinates are local to the middle of the room: x east, z south, h the height above the floor layer ({@code h = 0}
 * is the ground players walk on, world y = {@link #GROUND} + h).
 *
 * <p>Pure, no Bukkit: the chunk generator, the tests and the offline preview read the same grid.
 */
final class WildCanvas {
    /** World y of the floor layer. */
    static final int GROUND = 64;
    /** A room covers {@code -HALF_X <= x < HALF_X}, {@code -HALF_Z <= z < HALF_Z}: neighbours touch, never overlap. */
    static final int HALF_X = 40, HALF_Z = 44;

    /** Lowest and highest layer; only a lair with an abyss goes deeper than {@link WildBuilder#FLOOR}. */
    static final int LOW = -24, HIGH = 46;

    static final String AIR = "air";

    private static final int DEPTH = 2 * HALF_Z, LAYERS = HIGH - LOW + 1;

    private final short[] cells = new short[2 * HALF_X * DEPTH * LAYERS];
    private final List<String> states = new ArrayList<>(List.of(AIR));
    private final Map<String, Short> ids = new HashMap<>(Map.of(AIR, (short) 0));

    static boolean inside(int x, int h, int z) {
        return x >= -HALF_X && x < HALF_X && z >= -HALF_Z && z < HALF_Z && h >= LOW && h <= HIGH;
    }

    private static int index(int x, int h, int z) {
        return ((x + HALF_X) * DEPTH + z + HALF_Z) * LAYERS + h - LOW;
    }

    /** Puts a block; outside the room nothing happens. */
    void set(int x, int h, int z, String state) {
        if (!inside(x, h, z)) return;
        Short id = ids.get(state);
        if (id == null) {
            id = (short) states.size();
            states.add(state);
            ids.put(state, id);
        }
        cells[index(x, h, z)] = id;
    }

    /** Puts a block only where there is none yet. */
    void add(int x, int h, int z, String state) {
        if (air(x, h, z)) set(x, h, z, state);
    }

    void fill(int h0, int h1, int x, int z, String state) {
        for (int h = h0; h <= h1; h++) set(x, h, z, state);
    }

    String get(int x, int h, int z) {
        return inside(x, h, z) ? states.get(cells[index(x, h, z)]) : AIR;
    }

    boolean air(int x, int h, int z) {
        return !inside(x, h, z) || cells[index(x, h, z)] == 0;
    }

    /** Height of the highest block of a column, or {@code LOW - 1}. */
    int top(int x, int z) {
        for (int h = HIGH; h >= LOW; h--) if (!air(x, h, z)) return h;
        return LOW - 1;
    }

    /** Every distinct block state used, for validation. */
    List<String> states() {
        return List.copyOf(states);
    }

    /** Writes the blocks of one column that are not air, bottom up, with their world height. */
    void column(int x, int z, Lobby.Column out) {
        if (!inside(x, 0, z)) return;
        int start = index(x, LOW, z);
        for (int i = 0; i < LAYERS; i++) {
            short id = cells[start + i];
            if (id != 0) out.set(GROUND + LOW + i, states.get(id));
        }
    }
}
