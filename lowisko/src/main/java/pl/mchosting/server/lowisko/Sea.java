package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * The whole sea: where its islands lie, whose waters a place belongs to, how deep it is, and every block that is not
 * plain water or ground. The map of the players shows the same square of the world.
 */
final class Sea {

    /** The world. Its finished chunks never change by themselves, so a new shape of the sea needs a new name. */
    static final String WORLD = "lowisko_morze_v3";

    /** The top layer of water. */
    static final int LEVEL = Harbour.SEA;

    /** The square of the world the game is played in, in blocks; also the edges of the map. */
    static final int WEST = -992;

    static final int EAST = 352;
    static final int NORTH = -672;
    static final int SOUTH = 672;

    /** The map is uncovered square by square; this is one side of a square in blocks, and the squares in a row. */
    static final int CELL = 32;

    static final int CELLS = (EAST - WEST) / CELL;

    /** The waters of an island reach this far from its middle; behind them is the open sea. */
    static final int WATERS = 130;

    /** So far from every island the sea is deep, see {@link #reach}. */
    static final int DEEP = 200;

    /** The middle of the Abyss, the deepest place, where Lewiatan lives. */
    static final int ABYSS_X = -480;

    static final int ABYSS_Z = -50;
    static final int ABYSS = 60;

    private static final Harbour PORT = new Harbour();

    /** The settlements of the players far in the east; they are not on the map. */
    static final Lagoon LAGOON = new Lagoon();

    static final List<Isle> ISLES = List.of(
            PORT,
            new Reef(),
            new Fjord(),
            new Volcano(),
            new Ruins(),
            new OpenSea(),
            new Archipelago(),
            new SeaMarks());

    /** Where one can sit down outside of the settlements: by the birch of the port, by the fire of the fjord, on the arch. */
    static final Set<Harbour.Spot> BENCHES = Set.of(
            new Harbour.Spot(17, 64, 3),
            new Harbour.Spot(19, 64, 3),
            new Harbour.Spot(18, 64, 2),
            new Harbour.Spot(18, 64, 4),
            new Harbour.Spot(25, 64, 12),
            new Harbour.Spot(26, 64, 12),
            new Harbour.Spot(-362, 64, -292),
            new Harbour.Spot(-362, 64, -291),
            new Harbour.Spot(-53, 76, 26),
            new Harbour.Spot(-53, 76, 27));

    /** The ground of a place: its highest block and the isle it belongs to, null for the plain sea floor. */
    record Ground(int top, Isle isle) {

        String at(int x, int y, int z) {
            return isle == null ? y == top ? "sand" : "stone" : isle.ground(x, y, z, top);
        }

        int crust(int x, int z) {
            return isle == null ? Isle.CRUST : isle.crust(x, z, top);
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

    /** The piers a boat at this place can tie up at: those of the settlement, or those of the sea. */
    static List<Isle.Dock> docks(double x) {
        return Lagoon.here(x) ? Lagoon.docks(x) : Landings.ALL;
    }

    // Keep remote jetties out of the list used by traders, races and the fish finder.
    private static final class Landings {
        static final List<Isle.Dock> ALL = java.util.stream.Stream.concat(
                        docks().stream(), Archipelago.STOPS.stream().map(Archipelago.Stop::dock))
                .toList();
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

    /** True outside the waters of every island. A settlement is no open sea: its fish are those of the port. */
    static boolean open(double x, double z) {
        return !Lagoon.here(x) && zone(x, z).away(x, z) > WATERS;
    }

    /**
     * How far out a place is: good fish live already in the waters of an island, a few casts off its {@link Coast}. Around a stop of the
     * {@link Archipelago} it is no deep sea: there nobody loses a fish.
     */
    static Reach reach(double x, double z) {
        if (!open(x, z)) {
            return Lagoon.here(x) || Coast.near(x, z) ? Reach.BRZEG : Reach.MORZE;
        }
        return zone(x, z).away(x, z) > DEEP && !Archipelago.calm(x, z) ? Reach.GLEBIA : Reach.MORZE;
    }

    /** Whether players may be at a place: on the map or in a settlement. */
    static boolean sailed(double x, double z) {
        return inside(x, z) || Lagoon.inside(x, z);
    }

    static boolean inside(double x, double z) {
        return x >= WEST && x < EAST && z >= NORTH && z < SOUTH;
    }

    /** The number of the square of the map, row by row from the north-west, or -1 outside the map. */
    static int cell(double x, double z) {
        return inside(x, z) ? (int) ((z - NORTH) / CELL) * CELLS + (int) ((x - WEST) / CELL) : -1;
    }

    static Ground ground(int x, int z) {
        if (Lagoon.here(x)) {
            return new Ground(LAGOON.height(x, z), LAGOON);
        }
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
