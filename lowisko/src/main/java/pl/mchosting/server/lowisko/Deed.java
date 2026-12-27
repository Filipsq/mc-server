package pl.mchosting.server.lowisko;

import java.util.Arrays;
import java.util.Optional;

/** The great deeds of the game. Each brings a boat that nobody can buy, and a paint to go with it. */
enum Deed {
    WYSCIGI(Boat.SCIGACZ, "Za złote medale we wszystkich wyścigach."),
    SKARBY(Boat.PIRACKI, "Za wszystkie 20 skarbów."),
    MIEJSCA(Boat.WIDMO, "Za wszystkie miejsca na mapie.");

    final Boat boat;

    /** What a player has to do for it. */
    final String words;

    Deed(Boat boat, String words) {
        this.boat = boat;
        this.words = words;
    }

    /** What brings this boat, if it is not for sale. */
    static Optional<Deed> of(Boat boat) {
        return Arrays.stream(values()).filter(deed -> deed.boat == boat).findFirst();
    }

    boolean done(Journal journal) {
        return journal.boats.contains(boat) || this == SKARBY && journal.hoard.complete();
    }
}
