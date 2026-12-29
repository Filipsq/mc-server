package pl.mchosting.server.lowisko;

/** How a boat lies in the water while it sails: a motorboat gets up on its own bow wave and leans into the turns, a ship hardly moves. */
final class Trim {

    /** Degrees of the bow of a motorboat at full speed, and what comes on top halfway there, when it climbs its own wave. */
    private static final double PLANES = 4.2;

    private static final double CLIMBS = 5;

    /** Degrees of the bow of all others at full speed. */
    private static final double SHIP = 2.6;

    /** Blocks a motorboat comes out of the water at full speed. */
    private static final double LIFT = 0.14;

    /** Degrees to the right of the bow: past the mast, and before the walls of the stern. */
    private static final double BESIDE = 70;

    private Trim() {}

    /**
     * Degrees the bow points up.
     *
     * @param fast the speed as a part of the full one, less than 0 backwards
     */
    static double bow(Boat boat, double fast) {
        if (boat.kind != Boat.Kind.MOTOROWKA || fast <= 0) {
            return fast * Math.abs(fast) * SHIP;
        }
        return PLANES * fast + CLIMBS * 4 * fast * Math.max(0, 1 - fast);
    }

    /**
     * Degrees it leans into a turn, to the right more than 0.
     *
     * @param spin degrees it turns in a tick
     */
    static double lean(Boat boat, double spin) {
        return switch (boat) {
            case SKUTER -> Math.clamp(spin * 4.4, -22, 22);
            case PONTON -> Math.clamp(spin * 1.6, -10, 10);
            case MOTOROWKA, SCIGACZ -> Math.clamp(spin * 3.8, -15, 15);
            default -> Math.clamp(spin * 1.9, -7, 7);
        };
    }

    /** Blocks it comes out of the water. */
    static double lift(Boat boat, double fast) {
        return boat.kind == Boat.Kind.MOTOROWKA ? LIFT * Math.clamp(fast * fast, 0, 1.4) : 0;
    }

    /**
     * Where the captain sees a big fish that tows the boat. Right ahead a mast, a sail or a cabin would hide nearly all of
     * it, so these boats turn their right side to it.
     */
    static Hull.View view(Boat boat) {
        return switch (boat) {
            case TRATWA, ZAGLOWKA, KUTER, SMOCZA, MOTOROWKA, FREGATA, SCIGACZ, PIRACKI, WIDMO ->
                new Hull.View(BESIDE, -BoatLook.of(boat).seats().getFirst().z);
            case LODZ, PONTON, SKUTER, PAROWIEC, TRAWLER, PODWODNA -> Hull.View.AHEAD;
        };
    }
}
