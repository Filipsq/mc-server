package pl.mchosting.server.lowisko;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/**
 * The boats, from the raft everyone starts with; the cheaper ones first, then those that are given for something. What a player
 * fits to a boat ({@link Upgrade}) moves to the next one. The four that open new waters are the way through the game, all others
 * are there because they are fun: each of them can do something of its own, see {@link Trait}.
 */
enum Boat {
    TRATWA("Tratwa", Kind.LODKA, 5, 1, 4, 0, Trait.BRAK, Water.CALM),
    LODZ("Łódź Wiosłowa", Kind.LODKA, 7, 2, 6, 700, Trait.BRAK, Water.CALM),
    PONTON("Ponton", Kind.MOTOROWKA, 8.5, 2, 5, 1_900, Trait.START, Water.CALM),
    ZAGLOWKA("Żaglówka", Kind.LODKA, 10.5, 2, 8, 3_200, Trait.BRAK, Water.CALM),
    KUTER("Kuter", Kind.STATEK, 8.5, 3, 12, 5_500, Trait.BRAK, Water.CALM, Water.ICE),
    SKUTER("Skuter Wodny", Kind.MOTOROWKA, 12.5, 1, 3, 9_000, Trait.SKOK, Water.CALM),
    SMOCZA("Smocza Łódź", Kind.LODKA, 9, 5, 14, 14_000, Trait.WIOSLARZE, Water.CALM, Water.ICE),
    MOTOROWKA("Motorówka", Kind.MOTOROWKA, 12, 3, 8, 22_000, Trait.TURBO, Water.CALM, Water.ICE),
    PAROWIEC("Parowiec", Kind.STATEK, 10, 3, 16, 45_000, Trait.BRAK, Water.CALM, Water.ICE, Water.HOT),
    TRAWLER("Trawler", Kind.STATEK, 9, 3, 28, 75_000, Trait.SIEC, Water.CALM, Water.ICE, Water.HOT),
    FREGATA("Fregata", Kind.STATEK, 11.5, 4, 22, 360_000, Trait.BRAK, Water.values()),
    PODWODNA("Łódź Podwodna", Kind.STATEK, 10.5, 3, 18, 400_000, Trait.NUREK, Water.values()),
    // Not for sale: for the gold medals of all races.
    SCIGACZ("Ścigacz", Kind.MOTOROWKA, 15, 2, 3, 0, Trait.TURBO, Water.CALM, Water.ICE, Water.HOT),
    // Not for sale: for everybody who has found all treasures.
    PIRACKI("Statek Piracki", Kind.STATEK, 12.5, 6, 34, 0, Trait.SALWA, Water.values()),
    // Not for sale: for everybody who has found all places of the map, see Voyage.
    WIDMO("Widmowy Okręt", Kind.STATEK, 14, 4, 26, 0, Trait.BRAK, Water.values());

    /** The shelves of the shipwright. */
    enum Kind {
        LODKA("Łódki"),
        MOTOROWKA("Motorówki"),
        STATEK("Statki");

        final String label;

        Kind(String label) {
            this.label = label;
        }
    }

    final String label;
    final Kind kind;

    /** Blocks in a second on open water, without upgrades. A player walks 4.3 and the boat of the game does 8. */
    final double speed;

    /** How many players fit in, with the captain. */
    final int seats;

    /** Fish that fit into its hold, without {@link Upgrade#LADOWNIA}. */
    final int hold;

    /** Shells at the shipwright's; 0 for a boat that is given, not sold. */
    final long price;

    /** What only this boat can do. */
    final Trait trait;

    private final Set<Water> waters;

    Boat(String label, Kind kind, double speed, int seats, int hold, long price, Trait trait, Water... waters) {
        this.label = label;
        this.kind = kind;
        this.speed = speed;
        this.seats = seats;
        this.hold = hold;
        this.price = price;
        this.trait = trait;
        this.waters = EnumSet.noneOf(Water.class);
        this.waters.addAll(Set.of(waters));
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Fish that fit into its hold with so many levels of {@link Upgrade#LADOWNIA}. */
    int holds(int level) {
        return holds(level, 0);
    }

    /** @param more by how many percent the hold is bigger for something else */
    int holds(int level, int more) {
        return Math.ceilDiv(hold * (100 + Upgrade.ROOMIER * level + more), 100);
    }

    /** Whether it can sail there; the current turns others back. */
    boolean sails(Water water) {
        return waters.contains(water);
    }
}
