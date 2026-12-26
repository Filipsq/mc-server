package pl.mchosting.server.lowisko;

/** What the sea is like around an island; a boat has to be built for it, see {@link Boat#sails}. */
enum Water {
    CALM("spokojne morze"),
    ICE("lodowe morze"),
    HOT("gorące morze"),
    STORM("sztorm");

    final String label;

    Water(String label) {
        this.label = label;
    }
}
