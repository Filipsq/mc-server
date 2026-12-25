package pl.mchosting.server.legendy;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The shape of the rooms of a dungeon: flat ground to fight on, ringed by cliffs with caves in them. The caves are
 * where enemies run out from and, once the room is won, where the party looks for what they hid (see {@link Finds}).
 * Coordinates are local to the middle of the room, x east and z south, as in {@link WildCanvas}. No Bukkit here.
 */
final class Wilds {
    enum Shape {
        /** A wide hall of a mapped dungeon, fought in waves. */
        HALL(4),
        /** The round arena of a mini-boss or a boss, and the entrance glade. */
        ARENA(1),
        /** A round room of the ten-room challenges; they stand close together, so their caves lead only sideways. */
        ROUND(2),
        /** Where a boss with a fight of his own waits; nothing else comes out of its walls. */
        SHELF(Lair.SHELF),
        CRATER(Lair.CRATER),
        SUMMIT(Lair.SUMMIT),
        CAMP(Lair.CAMP),
        COURT(Lair.COURT),
        REEF(Lair.REEF),
        GLADE(Lair.GLADE),
        SHRINE(Lair.SHRINE),
        CAVERN(Lair.CAVERN),
        RUINS(Lair.RUINS);

        /** How many caves a room of this shape has. */
        final int caves;
        /** The lair it is, or null. */
        final Lair lair;

        Shape(int caves) {
            this.caves = caves;
            lair = null;
        }

        Shape(Lair lair) {
            caves = 0;
            this.lair = lair;
        }

        /** The room of a lair. */
        static Shape of(Lair lair) {
            for (Shape shape : values()) if (shape.lair == lair) return shape;
            throw new IllegalArgumentException(lair + " has no room");
        }

        /** Distance from the edge of the open ground: negative on it, positive in the cliffs. */
        double edge(double x, double z) {
            if (this == ARENA) return Math.hypot(x, z) - 13.6;
            if (this == ROUND) return Math.hypot(x, z) - 12.4;
            if (lair != null) return lair.edge(x, z);
            double qx = Math.abs(x) - (Vault.HALF_X + .5 - CORNER), qz = Math.abs(z) - (Vault.HALF_Z + .5 - CORNER);
            return Math.hypot(Math.max(qx, 0), Math.max(qz, 0)) + Math.min(Math.max(qx, qz), 0) - CORNER;
        }

        List<Cave> dens() {
            return switch (this) {
                case HALL -> HALL_CAVES;
                case ARENA -> ARENA_CAVES;
                case ROUND -> ROUND_CAVES;
                case SHELF, CRATER, SUMMIT, CAMP, COURT, REEF, GLADE, SHRINE, CAVERN, RUINS -> List.of();
            };
        }
    }

    /**
     * A tunnel into the cliffs that ends in a small chamber.
     *
     * @param x the last block of open ground in front of the mouth
     * @param dx the way in, one block long
     * @param length blocks from the mouth to the middle of the chamber
     */
    record Cave(int x, int z, int dx, int dz, int length) {
        /** A spot on the tunnel's axis, this many blocks in; negative is out on the open ground. */
        double axisX(double in) {
            return x + dx * in;
        }

        double axisZ(double in) {
            return z + dz * in;
        }

        /** How far in a spot is (negative: in front of the mouth). */
        double in(double px, double pz) {
            return (px - x) * dx + (pz - z) * dz;
        }

        /** How far to the side of the axis a spot is. */
        double aside(double px, double pz) {
            return Math.abs((px - x) * dz + (pz - z) * dx);
        }

        /** Whether the tunnel or its chamber covers a spot; {@code room} blocks more on every side. */
        boolean covers(double px, double pz, double room) {
            double in = in(px, pz), aside = aside(px, pz);
            return in > 0 && in <= length && aside <= HALF_WIDTH + room
                    || Math.hypot(in - length, aside) <= CHAMBER + room;
        }
    }

    /** Rounding of a hall's corners. */
    private static final double CORNER = 10;
    /** Half the width of a tunnel, and the radius of the chamber at its end. */
    static final double HALF_WIDTH = 2.2, CHAMBER = 3.7;
    /** How far in the invisible wall stands that keeps players out while the room is being fought for. */
    static final int GATE = 2;

    private static final List<Cave> HALL_CAVES = List.of(
            new Cave(-22, 3, -1, 0, 11),
            new Cave(22, -4, 1, 0, 11),
            new Cave(-12, -17, 0, -1, 12),
            new Cave(13, -17, 0, -1, 12));
    private static final List<Cave> ARENA_CAVES = List.of(new Cave(0, -13, 0, -1, 12));
    private static final List<Cave> ROUND_CAVES = List.of(new Cave(-12, 0, -1, 0, 9), new Cave(12, 0, 1, 0, 9));

    private Wilds() {}

    private record Key(int level, Shape shape, int variant) {}

    /** Rooms built lately; a chunk needs a few of them and its neighbours need the same ones. */
    private static final int KEPT = 20;

    private static final Map<Key, WildCanvas> ROOMS = new LinkedHashMap<>(32, .75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, WildCanvas> eldest) {
            return size() > KEPT;
        }
    };

    /** The blocks of a room; {@code variant} is any number that tells rooms of one dungeon apart. */
    static WildCanvas room(int level, Shape shape, int variant) {
        synchronized (ROOMS) {
            return ROOMS.computeIfAbsent(new Key(level, shape, variant), k -> WildBuilder.build(level, shape, variant));
        }
    }

    /** The hour of the day in a region: every sky suits its land. Players see it only inside a dungeon. */
    private static final int[] HOURS = {3000, 11800, 13200, 6000, 12700, 18000, 23300, 17000, 1500, 18000};

    static long time(int region) {
        return HOURS[region];
    }

    /** A repeatable random number from 0 to 1 for a spot. */
    static double random(int x, int z, int seed) {
        long h = x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL ^ seed * 0x165667B19E3779F9L;
        h = (h ^ h >>> 32) * 0xD6E8FEB86659FD93L;
        h = (h ^ h >>> 32) * 0xD6E8FEB86659FD93L;
        return ((h ^ h >>> 32) & 0xFFFFFFFFL) / 4294967296.0;
    }

    /** Smooth noise from 0 to 1 with hills about {@code size} blocks wide. */
    static double noise(double x, double z, double size, int seed) {
        double u = x / size, v = z / size;
        int i = (int) Math.floor(u), j = (int) Math.floor(v);
        double a = smooth(u - i), b = smooth(v - j);
        double top = random(i, j, seed) * (1 - a) + random(i + 1, j, seed) * a;
        double bottom = random(i, j + 1, seed) * (1 - a) + random(i + 1, j + 1, seed) * a;
        return top * (1 - b) + bottom * b;
    }

    private static double smooth(double t) {
        return t * t * (3 - 2 * t);
    }
}
