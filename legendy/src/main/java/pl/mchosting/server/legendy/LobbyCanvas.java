package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The blocks of one Colosseum lobby as block-state strings ("smooth_sandstone", "dark_oak_stairs[facing=north]"),
 * built once by the lobby builders and then only read. Coordinates are local: x and z around the compass rose, h the
 * height above the paving layer ({@code h = 0} is the paving, world y = {@link Colosseum#FLOOR} + h).
 *
 * <p>Pure, no Bukkit: the chunk generator, the tests and the offline preview read the same grid.
 */
final class LobbyCanvas {
    /** The canvas covers {@code -SIZE <= x, z <= SIZE}. */
    static final int SIZE = 104;
    /** Lowest and highest height the canvas keeps. */
    static final int LOW = -16, HIGH = 72;

    static final String AIR = "air";

    private static final int SIDE = 2 * SIZE + 1, LAYERS = HIGH - LOW + 1;

    private final short[] cells = new short[SIDE * SIDE * LAYERS];
    private final List<String> states = new ArrayList<>(List.of(AIR));
    private final Map<String, Short> ids = new HashMap<>(Map.of(AIR, (short) 0));

    static boolean inside(int x, int h, int z) {
        return Math.abs(x) <= SIZE && Math.abs(z) <= SIZE && h >= LOW && h <= HIGH;
    }

    private static int index(int x, int h, int z) {
        return ((x + SIZE) * SIDE + z + SIZE) * LAYERS + h - LOW;
    }

    /** Puts a block; outside the canvas nothing happens. */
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

    void fill(int h0, int h1, int x, int z, String state) {
        for (int h = h0; h <= h1; h++) set(x, h, z, state);
    }

    void box(int x0, int h0, int z0, int x1, int h1, int z1, String state) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++)
            for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++)
                for (int h = Math.min(h0, h1); h <= Math.max(h0, h1); h++) set(x, h, z, state);
    }

    String get(int x, int h, int z) {
        return inside(x, h, z) ? states.get(cells[index(x, h, z)]) : AIR;
    }

    boolean air(int x, int h, int z) {
        return get(x, h, z).equals(AIR);
    }

    /** Block name without its properties. */
    static String name(String state) {
        int bracket = state.indexOf('[');
        return bracket < 0 ? state : state.substring(0, bracket);
    }

    /** Height of the highest block that is not air in a column, or {@code LOW - 1}. */
    int top(int x, int z) {
        for (int h = HIGH; h >= LOW; h--) if (!air(x, h, z)) return h;
        return LOW - 1;
    }

    /** Every distinct block state used, for validation. */
    List<String> states() {
        return List.copyOf(states);
    }

    /** Writes the blocks of column {@code x, z} that are not air, bottom up, at world height {@code base + h}. */
    void column(int x, int z, int base, Lobby.Column out) {
        if (Math.abs(x) > SIZE || Math.abs(z) > SIZE) return;
        int start = index(x, LOW, z);
        for (int i = 0; i < LAYERS; i++) {
            short id = cells[start + i];
            if (id != 0) out.set(base + LOW + i, states.get(id));
        }
    }
}
