package pl.mchosting.server.lowisko;

import java.util.Locale;

/** What one player is to another. Somebody can be a friend and of the crew; a stranger is neither. Players read these words. */
enum Kin {
    ZALOGA("Załoga"),
    ZNAJOMY("Znajomi"),
    OBCY("Obcy");

    final String label;

    Kin(String label) {
        this.label = label;
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
