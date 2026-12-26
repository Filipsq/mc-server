package pl.mchosting.server.lowisko;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/** The boats, from the raft everyone starts with. What a player fits to a boat ({@link Upgrade}) moves to the next one. */
enum Boat {
    TRATWA("Tratwa", 5, 1, 0, Water.CALM),
    LODZ("Łódź Wiosłowa", 7, 2, 900, Water.CALM),
    ZAGLOWKA("Żaglówka", 10.5, 2, 3_200, Water.CALM),
    KUTER("Kuter", 8.5, 3, 5_500, Water.CALM, Water.ICE),
    PAROWIEC("Parowiec", 10, 3, 30_000, Water.CALM, Water.ICE, Water.HOT),
    FREGATA("Fregata", 11.5, 4, 125_000, Water.values()),
    // Not for sale: for everybody who has found all places of the map, see Voyage.
    WIDMO("Widmowy Okręt", 14, 4, 0, Water.values());

    final String label;

    /** Blocks in a second on open water, without upgrades. A player walks 4.3 and the boat of the game does 8. */
    final double speed;

    /** How many players fit in, with the captain. */
    final int seats;

    /** Shells at the shipwright's; 0 for a boat that is given, not sold. */
    final long price;

    private final Set<Water> waters;

    Boat(String label, double speed, int seats, long price, Water... waters) {
        this.label = label;
        this.speed = speed;
        this.seats = seats;
        this.price = price;
        this.waters = EnumSet.noneOf(Water.class);
        this.waters.addAll(Set.of(waters));
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Whether it can sail there; the current turns others back. */
    boolean sails(Water water) {
        return waters.contains(water);
    }
}
