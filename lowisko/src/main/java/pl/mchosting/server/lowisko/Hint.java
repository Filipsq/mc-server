package pl.mchosting.server.lowisko;

/** Something a player is told once and never again. The name in lower case is saved in the {@link Journal}, so it stays. */
enum Hint {
    /** What is in the inventory, see {@link Locker}. */
    EKWIPUNEK,
    /** People look at their fish and pay for it, see {@link Tourists}. */
    GOSCIE,
    /** Their boat has gone down in these waters for the first time, and the sea has not taken any fish, see {@link Drowning}. */
    LODOWE_MORZE,
    GORACE_MORZE,
    SZTORM;

    static Hint sunk(Water water) {
        return switch (water) {
            case ICE -> LODOWE_MORZE;
            case HOT -> GORACE_MORZE;
            case STORM -> SZTORM;
            case CALM -> throw new IllegalArgumentException("nobody goes down there");
        };
    }
}
