package pl.mchosting.server.hub;

import java.util.Locale;

/** A side of the world, clockwise from the north. */
enum Side {
    NORTH(0, -1),
    EAST(1, 0),
    SOUTH(0, 1),
    WEST(-1, 0);

    final int dx;
    final int dz;

    Side(int dx, int dz) {
        this.dx = dx;
        this.dz = dz;
    }

    /** The side after {@code quarters} quarter turns to the right. */
    Side turned(int quarters) {
        return values()[Math.floorMod(ordinal() + quarters, 4)];
    }

    Side opposite() {
        return turned(2);
    }

    /** The name used in block data. */
    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Which way something looks that faces this side, as the game counts it. */
    float yaw() {
        return switch (this) {
            case SOUTH -> 0;
            case WEST -> 90;
            case NORTH -> 180;
            case EAST -> 270;
        };
    }

    /** The side a direction mostly points to. */
    static Side towards(double dx, double dz) {
        if (Math.abs(dx) >= Math.abs(dz)) {
            return dx >= 0 ? EAST : WEST;
        }
        return dz >= 0 ? SOUTH : NORTH;
    }
}
