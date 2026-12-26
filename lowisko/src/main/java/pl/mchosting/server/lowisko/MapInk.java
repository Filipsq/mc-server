package pl.mchosting.server.lowisko;

/**
 * The colours a map can show. The game knows about 240 of them; the nearest one to every colour is worked out once,
 * by how the eye sees it, and then only looked up.
 */
final class MapInk {

    /** The colours of the game from number 1 on; every one also comes in three darker shades. */
    private static final int[] BASES = {
        0x7FB238, 0xF7E9A3, 0xC7C7C7, 0xFF0000, 0xA0A0FF, 0xA7A7A7, 0x007C00, 0xFFFFFF, 0xA4A8B8, 0x976D4D,
        0x707070, 0x4040FF, 0x8F7748, 0xFFFCF5, 0xD87F33, 0xB24CD8, 0x6699D8, 0xE5E533, 0x7FCC19, 0xF27FA5,
        0x4C4C4C, 0x999999, 0x4C7F99, 0x7F3FB2, 0x334CB2, 0x664C33, 0x667F33, 0x993333, 0x191919, 0xFAEE4D,
        0x5CDBD5, 0x4A80FF, 0x00D93A, 0x815631, 0x700200, 0xD1B1A1, 0x9F5224, 0x95576C, 0x706C8A, 0xBA8524,
        0x677535, 0xA04D4E, 0x392923, 0x876B62, 0x575C5C, 0x7A4958, 0x4C3E5C, 0x4C3223, 0x4C522A, 0x8E3C2E,
        0x251610, 0xBD3031, 0x943F61, 0x5C191D, 0x167E86, 0x3A8E8C, 0x562C3E, 0x14B485, 0x646464, 0xD8AF93,
        0x7FA796
    };

    /** How bright the four shades of a colour are, of 255. */
    private static final int[] SHADES = {180, 220, 255, 135};

    /** Steps of red, green and blue in the table. */
    private static final int SIDE = 32;

    /** The first colours are see-through. */
    private static final int FIRST = 4;

    private static final int COLOURS = FIRST + BASES.length * SHADES.length;

    private final byte[] nearest = new byte[SIDE * SIDE * SIDE];

    MapInk() {
        double[][] known = new double[COLOURS][];
        for (int i = FIRST; i < COLOURS; i++) {
            known[i] = seen(shown((byte) i));
        }
        for (int place = 0; place < nearest.length; place++) {
            int red = place / (SIDE * SIDE) * 255 / (SIDE - 1);
            int green = place / SIDE % SIDE * 255 / (SIDE - 1);
            int blue = place % SIDE * 255 / (SIDE - 1);
            double[] wanted = seen(red << 16 | green << 8 | blue);
            double best = Double.MAX_VALUE;
            for (int i = FIRST; i < COLOURS; i++) {
                double light = wanted[0] - known[i][0];
                double a = wanted[1] - known[i][1];
                double b = wanted[2] - known[i][2];
                double away = light * light + a * a + b * b;
                if (away < best) {
                    best = away;
                    nearest[place] = (byte) i;
                }
            }
        }
    }

    byte of(int rgb) {
        int red = (rgb >> 16 & 255) * (SIDE - 1) + 127;
        int green = (rgb >> 8 & 255) * (SIDE - 1) + 127;
        int blue = (rgb & 255) * (SIDE - 1) + 127;
        return nearest[(red / 255 * SIDE + green / 255) * SIDE + blue / 255];
    }

    /** What the player sees for a number. */
    static int shown(byte ink) {
        int number = ink & 255;
        int base = BASES[number / SHADES.length - 1];
        int light = SHADES[number % SHADES.length];
        return (base >> 16 & 255) * light / 255 << 16
                | (base >> 8 & 255) * light / 255 << 8
                | (base & 255) * light / 255;
    }

    /** Lightness and two hues in which equal steps look equal (Oklab). */
    private static double[] seen(int rgb) {
        double r = straight(rgb >> 16 & 255);
        double g = straight(rgb >> 8 & 255);
        double b = straight(rgb & 255);
        double l = Math.cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b);
        double m = Math.cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b);
        double s = Math.cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b);
        return new double[] {
            0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s,
            1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s,
            0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s
        };
    }

    private static double straight(int part) {
        double value = part / 255.0;
        return value <= 0.04045 ? value / 12.92 : Math.pow((value + 0.055) / 1.055, 2.4);
    }
}
