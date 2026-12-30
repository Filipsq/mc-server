package pl.mchosting.server.lowisko;

/** What the sea is like around an island; a boat has to be built for it, see {@link Boat#sails}. */
enum Water {
    CALM("spokojne morze", "", "", 0xFFFFFF),
    ICE("lodowe morze", "Za gruby lód", "Lód pęka!", 0x8FE9FF),
    HOT("gorące morze", "Woda tu wrze", "Kadłub dymi!", 0xFF9A5C),
    STORM("sztorm", "Za silny sztorm", "Fale biją w łódkę!", 0xB9A6FF);

    final String label;

    /** Why a boat that is not built for it has to turn round, and what it is like where such a boat sails on, see {@link Peril}. */
    final String hard;

    final String cracks;

    /** The colour of these words. */
    final int colour;

    Water(String label, String hard, String cracks, int colour) {
        this.label = label;
        this.hard = hard;
        this.cracks = cracks;
        this.colour = colour;
    }

    /** Our own words in its colour, big ones. */
    String says(String words) {
        return String.format("<#%06x><b>%s", colour, words);
    }
}
