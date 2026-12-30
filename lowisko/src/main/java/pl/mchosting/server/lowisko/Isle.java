package pl.mchosting.server.lowisko;

import java.util.List;

/**
 * One island block by block, or all the small places between the islands. The ground is a height and a material for
 * every place, asked for while the world is made; houses, trees, corals and piers are drawn into the {@link Plan}.
 * All places are those of the world, not counted from the middle of the island. Everything here is the same every time
 * and runs on several threads at once, so an isle keeps nothing that changes.
 */
interface Isle {

    /** No ground of this isle at a place: there is the plain sea floor. */
    int NONE = Integer.MIN_VALUE;

    /** Enough for ground that does not fall off steeper than this. */
    int CRUST = 5;

    /** Who stands behind a counter. */
    enum Role {
        /** Buys fish. */
        RYBAK,
        /** Sells rods. */
        WEDKARZ,
        /** Sells boats and their upgrades. */
        SZKUTNIK,
        /** Keeps the album and the tasks. */
        KRONIKARZ,
        /** Sells treasure maps, on his raft. */
        PIRAT,
        /** Knows everything about the houses in the settlements. */
        GOSPODARZ,
        /** Cooks in the tavern of a settlement and waits for fish. */
        KARCZMARZ,
        /** Knows how one gets a crew. Only in the settlements: the riddles of {@link Trail} know nobody like that. */
        BOSMAN
    }

    /** Where somebody stands: the middle of the feet and where they look. */
    record Stand(Role role, Island island, double x, double y, double z, float yaw) {}

    /**
     * A pier where boats tie up.
     *
     * @param x where a player steps ashore; {@code y} is the height of the feet
     * @param boatX the middle of the boat, on open water at least 8 blocks long and 5 wide, with a free way out to sea
     * @param boatYaw where its bow looks
     */
    record Dock(Island island, double x, double y, double z, float yaw, double boatX, double boatZ, float boatYaw) {}

    /** What a sight looks like on the map. */
    enum Mark {
        WRAK,
        SKALA,
        LATARNIA,
        SKARB,
        RUINY,
        WIR,
        WYSPA
    }

    /**
     * A place worth finding. Coming within {@code near} blocks of it uncovers it on the map and pays shells once.
     *
     * @param id never changes, it is saved
     * @param label its Polish name on the map
     */
    record Sight(String id, String label, Mark mark, double x, double z, double near, long shells) {}

    /** The highest block of the ground, or {@link #NONE}. Must be quick: it is asked for every column of the world. */
    int height(int x, int z);

    /** The block of the natural ground at {@code y}, less than {@link #crust} blocks under {@code top}, the height there. */
    default String ground(int x, int y, int z, int top) {
        return y == top ? "sand" : "stone";
    }

    /** How many of the highest blocks of the ground are asked for one by one; below them is plain stone. */
    default int crust(int x, int z, int top) {
        return CRUST;
    }

    void build(Plan plan);

    default List<Dock> docks() {
        return List.of();
    }

    default List<Stand> stands() {
        return List.of();
    }

    /** Places ashore with an open view over deep water; the yaw is the way to cast. */
    default List<Harbour.Place> fishing() {
        return List.of();
    }

    default List<Sight> sights() {
        return List.of();
    }
}
