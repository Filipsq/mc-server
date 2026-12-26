package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * The whole sea: where its islands lie, whose waters a place belongs to, how deep it is, and every block that is not
 * plain water or ground. The map of the players shows the same square of the world.
 */
final class Sea {

    /** The world. Its finished chunks never change by themselves, so a new shape of the sea needs a new name. */
    static final String WORLD = "lowisko_morze_v1";

    /** The top layer of water. */
    static final int LEVEL = Harbour.SEA;

    /** The square of the world the game is played in, in blocks; also the edges of the map. */
    static final int WEST = -832;

    static final int EAST = 192;
    static final int NORTH = -512;
    static final int SOUTH = 512;

    /** The map is uncovered square by square; this is one side of a square in blocks, and the squares in a row. */
    static final int CELL = 32;

    static final int CELLS = 32;

    /** The waters of an island reach this far from its middle; behind them is the open sea. */
    static final int WATERS = 130;

    /** The middle of the Abyss, the deepest place, where Lewiatan lives. */
    static final int ABYSS_X = -480;

    static final int ABYSS_Z = -50;
    static final int ABYSS = 60;

    private static final Harbour PORT = new Harbour();

    static final List<Isle> ISLES = List.of(PORT, new Reef(), new Fjord(), new Volcano(), new Ruins(), new OpenSea());

    /** The ground of a place: its highest block and the isle it belongs to, null for the plain sea floor. */
    record Ground(int top, Isle isle) {

        String at(int x, int y, int z) {
            return isle == null ? y == top ? "sand" : "stone" : isle.ground(x, y, z, top);
        }
    }

    private final Plan plan = new Plan();

    /** Draws everything; takes a moment, so do it once and not on the main thread. */
    Sea() {
        ISLES.forEach(isle -> isle.build(plan));
        Joins.connect(plan);
    }

    void each(BiConsumer<Harbour.Spot, String> visitor) {
        plan.each(visitor);
    }

    /** What was built or planted at a place, or null where there is only the plain ground, water or air. */
    String drawn(int x, int y, int z) {
        return plan.drawn(x, y, z);
    }

    /** The block at a place, written the way the commands of the game write it. */
    String at(int x, int y, int z) {
        return plan.at(x, y, z);
    }

    static List<Isle.Dock> docks() {
        return all(Isle::docks);
    }

    static List<Isle.Stand> stands() {
        return all(Isle::stands);
    }

    static List<Isle.Sight> sights() {
        return all(Isle::sights);
    }

    static List<Harbour.Place> fishing() {
        return all(Isle::fishing);
    }

    private static <T> List<T> all(Function<Isle, List<T>> part) {
        return ISLES.stream().flatMap(isle -> part.apply(isle).stream()).toList();
    }

    /** The island whose fish live at a place: the nearest one. */
    static Island zone(double x, double z) {
        Island nearest = Island.PORT;
        for (Island island : Island.values()) {
            if (island.away(x, z) < nearest.away(x, z)) {
                nearest = island;
            }
        }
        return nearest;
    }

    /** True outside the waters of every island. */
    static boolean open(double x, double z) {
        return zone(x, z).away(x, z) > WATERS;
    }

    static boolean inside(double x, double z) {
        return x >= WEST && x < EAST && z >= NORTH && z < SOUTH;
    }

    /** The number of the square of the map, row by row from the north-west, or -1 outside the map. */
    static int cell(double x, double z) {
        return inside(x, z) ? (int) ((z - NORTH) / CELL) * CELLS + (int) ((x - WEST) / CELL) : -1;
    }

    static Ground ground(int x, int z) {
        int top = deep(x, z);
        Isle owner = null;
        for (Isle isle : ISLES) {
            int height = isle.height(x, z);
            if (height > top) {
                top = height;
                owner = isle;
            }
        }
        return new Ground(top, owner);
    }

    /** The highest block of the ground: the sea floor, or the top of an island. */
    static int floor(int x, int z) {
        return ground(x, z).top();
    }

    /** The plain sea floor: shallow around the islands, deeper outside and very deep in the Abyss. */
    private static int deep(int x, int z) {
        Island zone = zone(x, z);
        // The drowned city lies so deep that ships pass over its roofs.
        double shallow = (zone == Island.MIASTO ? 35 : 47) + Harbour.noise(x, z, 9, 7) * 5;
        double far = 34 + Harbour.noise(x, z, 21, 11) * 10;
        double out = Math.clamp((zone.away(x, z) - 95) / 50, 0, 1);
        double floor = shallow + (far - shallow) * out;
        double hole = 1 - Math.hypot(x - ABYSS_X, z - ABYSS_Z) / ABYSS;
        return (int) (hole > 0 ? floor - Math.min(1, hole * 1.6) * (floor - 6) : floor);
    }
}
