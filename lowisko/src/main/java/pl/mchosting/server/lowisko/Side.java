package pl.mchosting.server.lowisko;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Strokes for things that stand on all four sides of the middle: x to the right and z away from the middle, for who looks out from
 * there. {@code turn} quarter turns bring them to their side, together with everything in a block that has a direction. Side 0 is the
 * south, where the directions are those of the world; then come the east, the north and the west.
 */
record Side(Site site, int turn) {

    private static final List<String> ROUND = List.of("south", "east", "north", "west");

    void set(int x, int y, int z, String block) {
        site.set(x(x, z), y, z(x, z), turned(block, turn));
    }

    void box(int x1, int y1, int z1, int x2, int y2, int z2, String block) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                    set(x, y, z, block);
                }
            }
        }
    }

    void pile(int x, int z, int top, String block) {
        site.pile(x(x, z), z(x, z), top, block);
    }

    /** The place on the site. */
    int x(int x, int z) {
        return switch (turn) {
            case 0 -> x;
            case 1 -> z;
            case 2 -> -x;
            default -> -z;
        };
    }

    int z(int x, int z) {
        return switch (turn) {
            case 0 -> z;
            case 1 -> -x;
            case 2 -> -z;
            default -> x;
        };
    }

    /** The same block after some quarter turns. */
    static String turned(String block, int turn) {
        int bracket = block.indexOf('[');
        if (bracket < 0 || turn == 0) {
            return block;
        }
        String states = Arrays.stream(
                        block.substring(bracket + 1, block.length() - 1).split(","))
                .map(state -> turnedState(state, turn))
                .collect(Collectors.joining(","));
        return block.substring(0, bracket) + "[" + states + "]";
    }

    private static String turnedState(String state, int turn) {
        int is = state.indexOf('=');
        String name = state.substring(0, is);
        String value = state.substring(is + 1);
        return switch (name) {
            case "facing" -> ROUND.contains(value) ? "facing=" + way(value, turn) : state;
            case "axis" -> turn % 2 == 0 || value.equals("y") ? state : "axis=" + (value.equals("x") ? "z" : "x");
            case "north", "east", "south", "west" -> way(name, turn) + "=" + value;
            default -> state;
        };
    }

    private static String way(String from, int turn) {
        return ROUND.get((ROUND.indexOf(from) + turn) % 4);
    }
}
