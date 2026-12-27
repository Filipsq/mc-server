package pl.mchosting.server.lowisko;

import java.util.Locale;
import java.util.Optional;

/**
 * The colours of the painter, from the free ones to those for a great deed: four rows of six in {@link PaintWindow}. A paint
 * is bought once and works on every boat. The models are painted in shades of grey and the game lays the colour over them, so
 * the colours here are a little brighter than what one sees.
 */
enum Paint {
    SMIETANKA("Śmietanka", 0xFFF6E0, 0),
    TRUSKAWKA("Truskawka", 0xF0383F, 0),
    SLONECZKO("Słoneczko", 0xFFD12E, 0),
    LISTEK("Zielony listek", 0x4CC44A, 0),
    NIEBO("Letnie niebo", 0x4DB8FF, 0),
    CZEKOLADA("Czekolada", 0x8A4B2A, 0),

    MARCHEWKA("Marchewka", 0xFF8420, 300),
    GUMA("Guma balonowa", 0xFF8AC8, 600),
    MIETA("Mięta", 0x8CF2CC, 1_000),
    SLIWKA("Śliwka", 0x8E44C8, 1_600),
    MORZE("Morska fala", 0x12A5A0, 2_400),
    WEGIEL("Czarny węgielek", 0x3A3F4A, 3_500),

    LAWENDA("Lawenda", 0xC3A6FF, 5_000),
    LIMONKA("Limonka", 0xB6F23C, 7_000),
    MALINA("Malina", 0xE0207F, 9_500),
    CHABER("Chaber", 0x2F5BEA, 12_500),
    WISNIA("Wiśnia", 0x9C1638, 16_000),
    NOC("Nocne niebo", 0x26307A, 20_000),

    SZMARAGD("Szmaragd", 0x0B9E57, 26_000),
    LAWA("Gorąca lawa", 0xF04A00, 33_000),
    DIAMENT("Diament", 0xBDEFFF, 42_000),
    BLYSKAWICA("Błyskawica", 0x35F0FF, Deed.WYSCIGI),
    ZLOTO("Pirackie złoto", 0xFFB800, Deed.SKARBY),
    DUCH("Zieleń duchów", 0x5BFFA3, Deed.MIEJSCA);

    final String label;
    final int colour;

    /** Shells at the painter's; 0 for one that is free or that is given for a deed. */
    final long price;

    /** What has to be done for it. */
    final Optional<Deed> deed;

    Paint(String label, int colour, long price) {
        this.label = label;
        this.colour = colour;
        this.price = price;
        this.deed = Optional.empty();
    }

    Paint(String label, int colour, Deed deed) {
        this.label = label;
        this.colour = colour;
        this.price = 0;
        this.deed = Optional.of(deed);
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
