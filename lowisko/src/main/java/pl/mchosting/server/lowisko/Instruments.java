package pl.mchosting.server.lowisko;

import java.util.Collection;
import java.util.Comparator;
import java.util.Optional;
import java.util.stream.Stream;

/** The line above the hotbar while a player sails: the speed, the land ahead and what the sonar hears, or the way to an event or a berth. */
final class Instruments {

    private static final String ARROWS = "⬆⬈➡⬊⬇⬋⬅⬉";

    /** An island counts as ahead when it is not more than so many degrees off the bow. */
    private static final double AHEAD = 40;

    /** Knots in one block a second: a block is a metre. */
    static final double KNOTS = 1.944;

    /** Squares of the gauge of the turbo. */
    private static final int GAUGE = 6;

    /** How far the sonar hears with every level, on the map and for the arrow in this line. */
    private static final int SONAR = 130;

    /** From this level on the sonar also tells which big fish it is. */
    static final int NAMES = 2;

    /** What the sonar found, an event, a gate or a berth; the label is MiniMessage. */
    record Fish(String label, double x, double z) {}

    private Instruments() {}

    /** How far the sonar of a level hears, in blocks; nothing without one. */
    static int range(int level) {
        return SONAR * level;
    }

    /** Knots for a speed in blocks a second. */
    static int speed(double blocks) {
        return (int) Math.round(blocks * KNOTS);
    }

    /**
     * The line as MiniMessage.
     *
     * @param bow where the boat points
     * @param look where the player looks; the arrow of the sonar is meant from there
     * @param pace blocks a tick
     * @param found the sights the player knows: an island they have never seen has no name yet
     */
    static String line(
            double x,
            double z,
            double bow,
            double look,
            double pace,
            Collection<String> found,
            Optional<Fish> fish,
            boolean captain) {
        int knots = speed(20 * pace);
        String speed = knots == 0 && captain
                ? "<yellow>W<white>: płyń   <yellow>Wędka<white>: łów"
                : "<#8fe9ff>" + knots + " " + knots(knots);
        String land = ahead(x, z, bow)
                .map(island -> "   <white>"
                        + (island == Island.PORT || found.contains(island.id()) ? island.label : "Nieznany ląd")
                        + " <#aeb9c7>"
                        + distance(island, x, z) + " m")
                .orElse("");
        String deep = fish.map(shadow -> "   <#ffc93c>" + arrow(x, z, look, shadow.x(), shadow.z()) + " "
                        + shadow.label() + " " + Math.round(Math.hypot(shadow.x() - x, shadow.z() - z)) + " m")
                .orElse("");
        return speed + land + deep;
    }

    /** The nearer one of two things. */
    static Optional<Fish> nearer(double x, double z, Optional<Fish> one, Optional<Fish> other) {
        return Stream.concat(one.stream(), other.stream())
                .min(Comparator.comparingDouble(fish -> Math.hypot(fish.x() - x, fish.z() - z)));
    }

    /** The way out of a settlement. */
    static Fish gate(double x) {
        double[] gate = Lagoon.gate(x);
        return new Fish("Brama do portu", gate[0], gate[1]);
    }

    /** The place in the harbour of a settlement where a boat belongs. */
    static Fish berth(double x, Berth berth) {
        double middle = Lagoon.middle(Lagoon.number(x));
        return new Fish(
                "Twoje miejsce: <white><b>" + berth.label() + "</b></white>,",
                middle + berth.boatX(Berth.LONG - 4),
                berth.boatZ(Berth.LONG - 4));
    }

    /**
     * What the captain knows about the next sprint; at the end of the line.
     *
     * @param key the key for it
     */
    static String sprint(Sprint sprint, String key) {
        return sprint.on()
                ? "   <#6fc6ff><b>Zryw!</b>"
                : sprint.rest() > 0
                        ? "   <#aeb9c7>zryw za " + sprint.rest() + " s"
                        : "   <yellow>" + key + "<white>: zryw";
    }

    /** What the space bar does on this boat, or in how many seconds it does it again. */
    static String key(String does, int rest) {
        return rest > 0 ? "   <#aeb9c7>" + does + " za " + rest + " s" : "   <yellow>Spacja<white>: " + does;
    }

    /** How long the black flag of a player still flies, in seconds; nothing without one. */
    static String black(long left) {
        return left <= 0 ? "" : "   <#ff8a8a>czarna flaga " + clock(left);
    }

    /** "9:05". */
    static String clock(long seconds) {
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }

    /** The gauge of the {@link Turbo}. */
    static String turbo(Turbo turbo) {
        if (turbo.on()) {
            return "   <gradient:#ffe27a:#ff7a3c><b>TURBO!</b></gradient>";
        }
        int full = (int) Math.round(turbo.gauge() * GAUGE);
        return "   <#aeb9c7>turbo <#ff9a3c>" + "■".repeat(full) + "<dark_gray>" + "■".repeat(GAUGE - full);
    }

    /** The nearest island in front of the bow. */
    static Optional<Island> ahead(double x, double z, double bow) {
        if (Lagoon.here(x)) {
            return Optional.empty();
        }
        return Stream.of(Island.values())
                .filter(island -> Math.abs(off(x, z, bow, island.x, island.z)) <= AHEAD)
                .min(Comparator.comparingDouble(island -> island.away(x, z)));
    }

    /** Blocks to the nearest pier of an island. */
    private static long distance(Island island, double x, double z) {
        return Math.round(Sea.docks().stream()
                .filter(dock -> dock.island() == island)
                .mapToDouble(dock -> Math.hypot(dock.boatX() - x, dock.boatZ() - z))
                .min()
                .orElse(island.away(x, z)));
    }

    /** One of eight arrows: up is where the player looks. */
    static char arrow(double x, double z, double look, double toX, double toZ) {
        double off = off(x, z, look, toX, toZ);
        return ARROWS.charAt(Math.floorMod((int) Math.round(off / 45), 8));
    }

    /** Degrees from a direction to a place, to the right more than 0. */
    static double off(double x, double z, double yaw, double toX, double toZ) {
        return Math.IEEEremainder(Math.toDegrees(Math.atan2(x - toX, toZ - z)) - yaw, 360);
    }

    static String knots(int count) {
        if (count == 1) {
            return "węzeł";
        }
        int last = count % 10;
        boolean teen = count % 100 >= 12 && count % 100 <= 14;
        return last >= 2 && last <= 4 && !teen ? "węzły" : "węzłów";
    }
}
