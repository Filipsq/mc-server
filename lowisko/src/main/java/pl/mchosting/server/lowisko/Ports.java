package pl.mchosting.server.lowisko;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Which pier a player is brought to by the game, and where their voyage goes on when they come back to it. Pure: it knows no Bukkit.
 */
final class Ports {

    /** Whoever is so near to a pier, in blocks, is there already, whoever has brought them. */
    static final double THERE = 90;

    /**
     * Where the boats of the settlements come out on the sea near the port: before the bow is open water for a very long way, and all
     * the other islands lie on that side.
     */
    static final Isle.Dock OUT = out();

    private Ports() {}

    private static Isle.Dock out() {
        Isle.Dock pier = pier(Island.PORT);
        return new Isle.Dock(Island.PORT, pier.x(), pier.y(), pier.z(), pier.yaw(), -84, 58, 100);
    }

    /** The big pier of an island. */
    static Isle.Dock pier(Island island) {
        return Sea.docks().stream()
                .filter(dock -> dock.island() == island)
                .findFirst()
                .orElseThrow();
    }

    /** Where somebody looks who is set down on the big pier of an island: at its sellers and not at the water. */
    static float welcome(Island island) {
        List<Isle.Stand> sellers = Sea.stands().stream()
                .filter(stand -> stand.island() == island)
                .filter(stand -> stand.role() == Isle.Role.RYBAK || stand.role() == Isle.Role.WEDKARZ)
                .toList();
        double east = sellers.stream().mapToDouble(Isle.Stand::x).average().orElseThrow()
                - pier(island).x();
        double south = sellers.stream().mapToDouble(Isle.Stand::z).average().orElseThrow()
                - pier(island).z();
        return (float) Math.toDegrees(Math.atan2(-east, south));
    }

    /** The nearest pier that is {@link #open} to a player. There always is one, because everybody starts in the port. */
    static Isle.Dock nearest(Journal journal, double x, double z) {
        return nearest(x, z, dock -> open(journal, dock));
    }

    /** The nearest island a player knows and this boat sails to: there live people who pull it out of the water. */
    static Island harbour(Journal journal, Boat boat, double x, double z) {
        return Sea.docks().stream()
                .filter(dock -> Voyage.knows(journal, dock.island()) && boat.sails(dock.island().water))
                .min(Comparator.comparingDouble(dock -> away(dock, x, z)))
                .map(Isle.Dock::island)
                .orElse(Island.PORT);
    }

    /** The island at whose piers somebody is; nothing out on the sea. */
    static Optional<Island> beside(double x, double z) {
        return Sea.docks().stream()
                .filter(dock -> dock.island() != null && away(dock, x, z) < THERE)
                .min(Comparator.comparingDouble(dock -> away(dock, x, z)))
                .map(Isle.Dock::island);
    }

    /** The nearest pier for somebody who has to get out of the water: also a pier they do not know, if they are beside it anyway. */
    static Isle.Dock ashore(Journal journal, double x, double z) {
        return nearest(x, z, dock -> away(dock, x, z) < THERE || open(journal, dock));
    }

    /** Whether a player has been to a pier, and a boat of their own gets away from there. */
    static boolean open(Journal journal, Isle.Dock dock) {
        return known(journal, dock)
                && journal.boats.stream()
                        .anyMatch(boat -> Edge.at(dock.boatX(), dock.boatZ(), boat)
                                .flatMap(Edge::water)
                                .isEmpty());
    }

    private static boolean known(Journal journal, Isle.Dock dock) {
        if (dock.island() != null) {
            return Voyage.knows(journal, dock.island());
        }
        // The landings of the archipelago are no sights: whoever has been to one has it on their map.
        return Lagoon.here(dock.x()) || journal.chart.get(Sea.cell(dock.x(), dock.z()));
    }

    private static Isle.Dock nearest(double x, double z, Predicate<Isle.Dock> fits) {
        return Sea.docks(x).stream()
                .filter(fits)
                .min(Comparator.comparingDouble(dock -> away(dock, x, z)))
                .orElseThrow();
    }

    static double away(Isle.Dock dock, double x, double z) {
        return Math.hypot(dock.x() - x, dock.z() - z);
    }

    /**
     * Where the voyage of somebody goes on who stops to play at a place. Whoever steers their own boat sits in it again, and whoever
     * has fish with them comes to a pier not far away. Everybody else begins in the port, and there is not much of a way left beside
     * it either.
     *
     * @param boat the own boat they are the captain of right now
     * @param yaw where its bow looks
     */
    static Optional<Journal.Place> left(Journal journal, double x, double z, Optional<Boat> boat, double yaw) {
        if (!Sea.inside(x, z)
                || !Sea.open(x, z) && Sea.zone(x, z) == Island.PORT
                || boat.isEmpty() && journal.net.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new Journal.Place(
                (int) Math.floor(x), (int) Math.floor(z), boat, (int) Math.round(Math.IEEEremainder(yaw, 360))));
    }

    /** Whether the boat that somebody was the captain of can still be where they have left it. */
    static Optional<Boat> boat(Journal journal, Journal.Place place) {
        return place.boat()
                .filter(journal.boats::contains)
                .filter(boat -> Edge.at(place.x(), place.z(), boat)
                        .filter(edge -> edge.water().isPresent() && edge.depth() >= 1)
                        .isEmpty());
    }
}
