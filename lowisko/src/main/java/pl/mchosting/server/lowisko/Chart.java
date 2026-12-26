package pl.mchosting.server.lowisko;

/** The map of the sea, which uncovers itself where a player has been. */
final class Chart implements Part {

    private final LowiskoPlugin game;

    Chart(LowiskoPlugin game) {
        this.game = game;
    }
}
