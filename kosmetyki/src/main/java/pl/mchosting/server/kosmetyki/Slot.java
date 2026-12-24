package pl.mchosting.server.kosmetyki;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Where a cosmetic is worn; one cosmetic per slot at a time. */
enum Slot {
    AURA("Aury", "Kolorowe cząsteczki wokół Ciebie."),
    PELERYNA("Na plecy", "Peleryny, skrzydła i plecaki."),
    NAKRYCIE("Latające ozdoby", "Unoszą się nad Tobą i lecą za Tobą."),
    PET("Chodzące pety", "Mały zwierzak, który chodzi za Tobą."),
    LATAJACY("Latające pety", "Mały zwierzak, który lata obok Ciebie."),
    GLOWA("Na głowę", "Czapki, hełmy, zwierzaki i dodatki na głowie."),
    REKAWICE("Rękawice", "Idą za Twoimi rękami i błyskają przy uderzeniu."),
    BUTY("Buty", "Zostawiają ślad przy chodzeniu i lądowaniu."),
    SLAD("Ślady", "Cząsteczki, które zostają za Tobą, gdy idziesz."),
    TELEPORT("Teleporty", "Efekt, gdy znikasz i pojawiasz się w nowym miejscu."),
    ZBROJA("Zbroje", "Napierśnik, naramienniki i pas w 3D. Tylko wygląd, bez pancerza.");

    private final String title;
    private final String description;

    Slot(String title, String description) {
        this.title = title;
        this.description = description;
    }

    String title() {
        return title;
    }

    String description() {
        return description;
    }

    /**
     * The shop category this slot is sold in: trails and teleports lie on shelves of the auras, armour on one of the
     * things for the back.
     */
    Slot category() {
        return switch (this) {
            case SLAD, TELEPORT -> AURA;
            case ZBROJA -> PELERYNA;
            default -> this;
        };
    }

    /** What the shop calls the category of this slot. */
    String categoryTitle() {
        return category() == PELERYNA ? "Strój" : category().title;
    }

    String categoryDescription() {
        return category() == PELERYNA ? "Peleryny, skrzydła, plecaki i zbroje." : category().description;
    }

    /** All slots sold in the shop category of {@code category}, itself first. */
    static List<Slot> in(Slot category) {
        return Arrays.stream(values())
                .filter(slot -> slot.category() == category)
                .toList();
    }

    /** Slot name in the player's account: "aura". */
    String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
