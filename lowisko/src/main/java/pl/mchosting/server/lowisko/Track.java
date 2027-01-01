package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;

/**
 * The tracks of the races against the clock, one in the waters of every island. A track is only a row of places counted from
 * the middle of its island: the start and the gates after it, the last of which is the finish. Which way a gate looks follows
 * from its neighbours. {@code TrackTest} sails all of them and says how long a simple helmsman takes.
 */
enum Track {
    PORT(Island.PORT, "Pętla Latarnika", 49.6, 500, -6.8, -8.5, new double[][] {
        {-16, -24},
        {-42, -44},
        {-74, -36},
        {-84, -6},
        {-74, 20},
        {-52, 27, 6},
        {-26, 32},
        {-10, 58},
        {34, 66},
        {78, 52},
        {100, 2},
        {84, -48},
        {42, -72},
        {2, -56},
        {-16, -24}
    }),
    ZATOKA(Island.ZATOKA, "Koralowy Slalom", 70.6, 4_000, 13, -5.5, new double[][] {
        {28, -16},
        {58, -30},
        {96, -14},
        {86, 48},
        {-10, 94},
        {-72, 62},
        {-84, 24},
        {-46, 10},
        {-46, -8},
        {-88, -20},
        {-80, -68},
        {-30, -94},
        {56, -76},
        {54, -36},
        {28, -16}
    }),
    FIORD(Island.FIORD, "Lodowa Rynna", 58.6, 12_000, -19.5, -22.5, new double[][] {
        {4, 6},
        {104, 4},
        {131, -22},
        {122, -74},
        {88, -106},
        {54, -106},
        {33, -90},
        {46, -77},
        {51, -92},
        {88, -106},
        {122, -74},
        {131, -22},
        {104, 4},
        {50, 6},
        {4, 6}
    }),
    WULKAN(Island.WULKAN, "Ognista Paszcza", 73.2, 35_000, -6, -3.5, new double[][] {
        {12, 4},
        {84, 0},
        {114, -66},
        {98, -104},
        {66, -78},
        {-4, -92},
        {-62, -62},
        {-84, 14},
        {-58, 64},
        {-16, 84},
        {58, 62},
        {98, 16},
        {76, 1},
        {46, 7},
        {12, 4}
    }),
    MIASTO(Island.MIASTO, "Taniec Wież", 46.6, 90_000, 18.5, 4.5, new double[][] {
        {39, 12},
        {50, 48},
        {40, 66},
        {-24, 68},
        {-54, 58},
        {-78, 30},
        {-84, 4},
        {-66, -22},
        {-46, -34},
        {-34, -42},
        {-26, -74},
        {8, -76},
        {12, -44},
        {29, -32},
        {39, 12}
    });

    /** Half the room between the two buoys of a gate, in blocks, where a track does not say anything else. */
    static final double HALF = 4.5;

    /** So far behind the start line the bow of the boat waits. */
    private static final double LINE_UP = 6;

    /** So many boats wait for the start side by side, and so many blocks from each other. */
    static final int LANES = 3;

    private static final double LANE = 3;

    /**
     * Two buoys in the world.
     *
     * @param half blocks from the middle to a buoy
     * @param aheadX the way through it, one block long
     */
    record Gate(double x, double z, double half, double aheadX, double aheadZ) {

        /** Blocks a place lies behind the line of the gate, below 0 before it. */
        double past(double atX, double atZ) {
            return (atX - x) * aheadX + (atZ - z) * aheadZ;
        }

        /** Blocks a place lies to the right of its middle. */
        double aside(double atX, double atZ) {
            return (atZ - z) * aheadX - (atX - x) * aheadZ;
        }

        /** Where a buoy lies, the left one for -1 and the right one for 1. */
        double buoyX(int side) {
            return x - aheadZ * half * side;
        }

        double buoyZ(int side) {
            return z + aheadX * half * side;
        }

        /** Where a boat looks that goes through it. */
        double yaw() {
            return Math.toDegrees(Math.atan2(-aheadX, aheadZ));
        }
    }

    final Island island;
    final String label;

    /** How long a simple helmsman takes in a boat without anything fitted to it, in milliseconds; see {@link RaceMedal}. */
    final int par;

    /** Shells for the gold medal: about what ten minutes of fishing bring at this island. */
    final long prize;

    /** Where the buoy with the flag floats beside the pier: a click at it opens the {@link RaceWindow}. */
    final double buoyX;

    final double buoyZ;

    /** The start line. */
    final Gate start;

    /** The gates in their order; the last one is the finish. */
    final List<Gate> gates;

    Track(Island island, String label, double seconds, long prize, double buoyX, double buoyZ, double[][] places) {
        this.island = island;
        this.label = label;
        this.par = (int) Math.round(seconds * 1000);
        this.prize = prize;
        this.buoyX = island.x + buoyX;
        this.buoyZ = island.z + buoyZ;
        List<Gate> all = new ArrayList<>();
        for (int i = 0; i < places.length; i++) {
            all.add(gate(places, i));
        }
        start = all.getFirst();
        gates = List.copyOf(all.subList(1, all.size()));
    }

    /** A gate looks half way between where one comes from and where one goes. */
    private Gate gate(double[][] places, int i) {
        double aheadX = 0;
        double aheadZ = 0;
        for (int j = Math.max(0, i - 1); j <= Math.min(places.length - 2, i); j++) {
            double wayX = places[j + 1][0] - places[j][0];
            double wayZ = places[j + 1][1] - places[j][1];
            double far = Math.hypot(wayX, wayZ);
            aheadX += wayX / far;
            aheadZ += wayZ / far;
        }
        double long_ = Math.hypot(aheadX, aheadZ);
        double[] place = places[i];
        return new Gate(
                island.x + place[0],
                island.z + place[1],
                place.length > 2 ? place[2] / 2 : HALF,
                aheadX / long_,
                aheadZ / long_);
    }

    String id() {
        return island.id();
    }

    static Track of(Island island) {
        return values()[island.ordinal()];
    }

    /**
     * Where a boat waits for the start: 0 in the middle, then left and right of it. All of them look at the first gate from
     * equally far away, so no place is better than another.
     */
    Glide.Pose lane(int number) {
        Gate first = gates.getFirst();
        double far = Math.hypot(first.x - startX(), first.z - startZ());
        double aside = number == 0 ? 0 : (number % 2 == 0 ? -LANE : LANE) / far;
        double angle = Math.toRadians(start.yaw()) + aside;
        return new Glide.Pose(first.x + Math.sin(angle) * far, first.z - Math.cos(angle) * far, Math.toDegrees(angle));
    }

    /** The place in the middle, where the way of every {@link RaceGhost} begins. */
    double startX() {
        return start.x - start.aheadX * LINE_UP;
    }

    double startZ() {
        return start.z - start.aheadZ * LINE_UP;
    }
}
