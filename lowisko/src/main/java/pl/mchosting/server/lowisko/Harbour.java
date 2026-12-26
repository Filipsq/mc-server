package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.function.BiConsumer;

/**
 * The map of Port Latarnia, block by block: a pier that reaches out to the west, where the sun sets, a small
 * fishing port with a lighthouse behind it and, far out, the shapes of the four islands that come later. Everything
 * else is sea. Blocks are written the way the game's commands write them.
 */
final class Harbour {

    /** One block of the map. */
    record Spot(int x, int y, int z) {}

    /** A place to stand: the feet are on {@code y}, the eyes look along {@code yaw}. */
    record Place(String name, double x, int y, double z, float yaw) {}

    /** The top layer of water. */
    static final int SEA = 62;

    /** The planks of the pier; players stand on top of them. */
    static final int DECK = SEA + 1;

    /** Where players arrive: at the end of the pier, so that already their first cast lands in the water. */
    static final double START_X = -37.5;

    static final double START_Z = 0.5;
    static final float START_YAW = 90;

    /** Places by the water with an open view; the yaw is the way to cast. */
    static final List<Place> FISHING = List.of(
            new Place("end of the pier", -39.5, DECK + 1, 0.5, 90),
            new Place("north side of the pier", -18.5, DECK + 1, -2.5, 180),
            new Place("rocks under the lighthouse", 9.5, DECK + 1, -38.5, 135),
            new Place("small jetty", -3.5, DECK + 1, 36.5, 90),
            new Place("rowing boat", -4.5, SEA, 39.5, 45));

    /** Where the buyer of fish, the rod maker and the album will stand, in this order. */
    static final List<Place> SELLERS = List.of(
            new Place("buyer of fish", 15.5, DECK + 1, -6.5, 0),
            new Place("rod maker", 17.5, DECK + 1, 8.5, 180),
            new Place("album", 26.5, DECK + 1, 0.5, 90));

    private static final int FLOOR = 47;

    private final Plan plan = new Plan();

    Harbour() {
        Shore.build(plan);
        Pier.build(plan);
        Town.build(plan);
        Lighthouse.build(plan);
        FarIsles.build(plan);
        Joins.connect(plan);
    }

    void each(BiConsumer<Spot, String> visitor) {
        plan.each(visitor);
    }

    String at(int x, int y, int z) {
        return plan.at(x, y, z);
    }

    /** The highest block of the ground: the sea floor, or the top of an island. */
    static int floor(int x, int z) {
        int deep = FLOOR + (int) (noise(x, z, 9, 7) * 5);
        return Math.max(deep, Math.max(Shore.height(x, z), FarIsles.height(x, z)));
    }

    /** The same number from 0 to 1 for the same place every time. */
    static double chance(int x, int z, int seed) {
        long mixed = x * 341873128712L + z * 132897987541L + seed * 42317861L;
        mixed = (mixed ^ mixed >>> 31) * 0x9E3779B97F4A7C15L;
        mixed = (mixed ^ mixed >>> 29) * 0xBF58476D1CE4E5B9L;
        return ((mixed ^ mixed >>> 32) & 0xFFFFFF) / (double) 0x1000000;
    }

    /** Soft hills from 0 to 1, about {@code size} blocks wide. */
    static double noise(int x, int z, int size, int seed) {
        int cx = Math.floorDiv(x, size);
        int cz = Math.floorDiv(z, size);
        double fx = smooth(Math.floorMod(x, size) / (double) size);
        double fz = smooth(Math.floorMod(z, size) / (double) size);
        double north = lerp(chance(cx, cz, seed), chance(cx + 1, cz, seed), fx);
        double south = lerp(chance(cx, cz + 1, seed), chance(cx + 1, cz + 1, seed), fx);
        return lerp(north, south, fz);
    }

    private static double smooth(double part) {
        return part * part * (3 - 2 * part);
    }

    private static double lerp(double from, double to, double part) {
        return from + (to - from) * part;
    }
}
