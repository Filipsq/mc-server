package pl.mchosting.server.lowisko;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/** The boats, from the raft everyone starts with. What a player fits to a boat ({@link Upgrade}) moves to the next one. */
enum Boat {
    TRATWA("Tratwa", 5, 1, 4, 0, Water.CALM),
    LODZ("Łódź Wiosłowa", 7, 2, 6, 700, Water.CALM),
    ZAGLOWKA("Żaglówka", 10.5, 2, 8, 3_200, Water.CALM),
    KUTER("Kuter", 8.5, 3, 12, 5_500, Water.CALM, Water.ICE),
    PAROWIEC("Parowiec", 10, 3, 16, 30_000, Water.CALM, Water.ICE, Water.HOT),
    FREGATA("Fregata", 11.5, 4, 22, 220_000, Water.values()),
    // Not for sale: for everybody who has found all places of the map, see Voyage.
    WIDMO("Widmowy Okręt", 14, 4, 26, 0, Water.values());

    final String label;

    /** Blocks in a second on open water, without upgrades. A player walks 4.3 and the boat of the game does 8. */
    final double speed;

    /** How many players fit in, with the captain. */
    final int seats;

    /** Fish that fit into its hold, without {@link Upgrade#LADOWNIA}. */
    final int hold;

    /** Shells at the shipwright's; 0 for a boat that is given, not sold. */
    final long price;

    private final Set<Water> waters;

    Boat(String label, double speed, int seats, int hold, long price, Water... waters) {
        this.label = label;
        this.speed = speed;
        this.seats = seats;
        this.hold = hold;
        this.price = price;
        this.waters = EnumSet.noneOf(Water.class);
        this.waters.addAll(Set.of(waters));
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Fish that fit into its hold with so many levels of {@link Upgrade#LADOWNIA}. */
    int holds(int level) {
        return Math.ceilDiv(hold * (100 + Upgrade.ROOMIER * level), 100);
    }

    /** Whether it can sail there; the current turns others back. */
    boolean sails(Water water) {
        return waters.contains(water);
    }
}
