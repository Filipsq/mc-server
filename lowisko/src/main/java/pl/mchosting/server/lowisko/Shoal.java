package pl.mchosting.server.lowisko;

import java.util.List;

/** Where the big fish are, for the sonar of a boat and for the map. */
interface Shoal {

    /** One that swims now, whether anybody sees it or not. */
    record Shadow(Giant giant, double x, double z) {}

    /** The big fish within {@code range} blocks, the nearest first. */
    List<Shadow> near(double x, double z, double range);
}
