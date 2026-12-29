package pl.mchosting.server.lowisko;

import java.util.Locale;

/** The colours of a {@link Banner}. Players read the names. */
enum Dye {
    KREMOWY("Kremowy", 0xFFF6E0),
    ZOLTY("Żółty", 0xFFD12E),
    POMARANCZOWY("Pomarańczowy", 0xFF8420),
    CZERWONY("Czerwony", 0xF0383F),
    ROZOWY("Różowy", 0xFF8AC8),
    MALINOWY("Malinowy", 0xE0207F),
    LILIOWY("Liliowy", 0xC3A6FF),
    FIOLETOWY("Fioletowy", 0x8E44C8),
    NIEBIESKI("Niebieski", 0x2F6FD8),
    GRANATOWY("Granatowy", 0x26307A),
    BLEKITNY("Błękitny", 0x4DB8FF),
    MIETOWY("Miętowy", 0x8CF2CC),
    TURKUSOWY("Turkusowy", 0x12A5A0),
    ZIELONY("Zielony", 0x4CC44A),
    BRAZOWY("Brązowy", 0x8A4B2A),
    GRAFITOWY("Grafitowy", 0x3A3F4A);

    /** A sign on a bright cloth, and on a dark one. */
    private static final int INK = 0x1B2A3D;

    private static final int SNOW = 0xFFFAF0;

    /** From here on a cloth is a bright one. */
    private static final int BRIGHT = 165;

    final String label;
    final int colour;

    Dye(String label, int colour) {
        this.label = label;
        this.colour = colour;
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The colour in which a sign can be seen on it. */
    int ink() {
        double light = 0.30 * (colour >> 16) + 0.59 * (colour >> 8 & 0xFF) + 0.11 * (colour & 0xFF);
        return light > BRIGHT ? INK : SNOW;
    }
}
