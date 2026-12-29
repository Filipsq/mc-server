package pl.mchosting.server.uwagi;

/** Where a note comes from. */
enum Kind {
    /** An ordinary chat message. */
    CHAT("czat"),
    /** Written on purpose with {@code /pomysl}. */
    IDEA("pomysł");

    private final String label;

    Kind(String label) {
        this.label = label;
    }

    /** How the evening list calls it. */
    String label() {
        return label;
    }
}
