package pl.mchosting.server.lowisko;

import pl.mchosting.server.api.SidebarPanel;

/** The sellers in the harbours and their windows, and the album. */
final class Market implements Part {

    private final LowiskoPlugin game;

    Market(LowiskoPlugin game) {
        this.game = game;
    }

    /** "12 500": big numbers are read faster in groups. */
    static String number(long value) {
        return SidebarPanel.number(value);
    }
}
