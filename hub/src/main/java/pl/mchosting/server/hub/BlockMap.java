package pl.mchosting.server.hub;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The hub while it is being planned: a box of blocks written like in commands
 * ({@code oak_log[axis=y]}), or a {@link Paint} that becomes a block at the end. x and z are those
 * of the world; h counts from the floor players walk on, which is h = 0.
 */
final class BlockMap {

    /** How far the map reaches to every side of the middle. */
    static final int REACH = 88;

    static final int LOW = -46;
    static final int HIGH = 78;
    static final String AIR = "air";

    private static final int WIDTH = 2 * REACH + 1;
    private static final int LAYERS = HIGH - LOW + 1;

    private final short[] cells = new short[WIDTH * WIDTH * LAYERS];
    private final List<String> blocks = new ArrayList<>(List.of(AIR));
    private final Map<String, Short> numbers = new HashMap<>(Map.of(AIR, (short) 0));

    static boolean inside(int x, int h, int z) {
        return Math.abs(x) <= REACH && Math.abs(z) <= REACH && h >= LOW && h <= HIGH;
    }

    private static int cell(int x, int h, int z) {
        return ((x + REACH) * WIDTH + z + REACH) * LAYERS + h - LOW;
    }

    /** Puts a block; outside the map nothing happens. */
    void set(int x, int h, int z, String block) {
        if (inside(x, h, z)) {
            cells[cell(x, h, z)] = numbers.computeIfAbsent(block, name -> {
                blocks.add(name);
                return (short) (blocks.size() - 1);
            });
        }
    }

    /** Puts a block only where there is none yet. */
    void setIfAir(int x, int h, int z, String block) {
        if (isAir(x, h, z)) {
            set(x, h, z, block);
        }
    }

    void column(int x, int z, int from, int to, String block) {
        for (int h = from; h <= to; h++) {
            set(x, h, z, block);
        }
    }

    void box(int x0, int h0, int z0, int x1, int h1, int z1, String block) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
            for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
                column(x, z, Math.min(h0, h1), Math.max(h0, h1), block);
            }
        }
    }

    String get(int x, int h, int z) {
        return inside(x, h, z) ? blocks.get(cells[cell(x, h, z)]) : AIR;
    }

    boolean isAir(int x, int h, int z) {
        return !inside(x, h, z) || cells[cell(x, h, z)] == 0;
    }

    /** The highest block of a column, or one below the map if it is empty. */
    int top(int x, int z) {
        for (int h = HIGH; h >= LOW; h--) {
            if (!isAir(x, h, z)) {
                return h;
            }
        }
        return LOW - 1;
    }

    /** The name of a block without its data. */
    static String name(String block) {
        int data = block.indexOf('[');
        return data < 0 ? block : block.substring(0, data);
    }

    /** Number of the block at a place in {@link #blocks}; 0 is air. */
    int number(int x, int h, int z) {
        return cells[cell(x, h, z)];
    }

    /** Every different block of the map; its place in the list is its {@link #number}. */
    List<String> blocks() {
        return List.copyOf(blocks);
    }

    interface Visitor {
        void visit(int x, int h, int z, String block);
    }

    /** Visits every place that is not air. The visitor may change the block it is given. */
    void forEach(Visitor visitor) {
        for (int x = -REACH; x <= REACH; x++) {
            for (int z = -REACH; z <= REACH; z++) {
                for (int h = LOW; h <= HIGH; h++) {
                    short number = cells[cell(x, h, z)];
                    if (number != 0) {
                        visitor.visit(x, h, z, blocks.get(number));
                    }
                }
            }
        }
    }

    /** Changes when any block of the map changes, so a server can tell whether it already has this map. */
    long fingerprint() {
        long hash = 1125899906842597L;
        for (short cell : cells) {
            hash = hash * 31 + (cell == 0 ? 0 : blocks.get(cell).hashCode());
        }
        return hash;
    }
}
