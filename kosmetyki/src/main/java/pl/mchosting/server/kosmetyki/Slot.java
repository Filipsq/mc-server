package pl.mchosting.server.kosmetyki;

import java.util.Locale;

/** Where a cosmetic is worn; one cosmetic per slot at a time. */
enum Slot {
    AURA("Aury", "Kolorowe cząsteczki wokół Ciebie."),
    PELERYNA("Peleryny", "Powiewa za Tobą, gdy biegniesz."),
    NAKRYCIE("Latające ozdoby", "Unoszą się nad Tobą i lecą za Tobą."),
    PET("Chodzące pety", "Mały zwierzak, który chodzi za Tobą."),
    LATAJACY("Latające pety", "Mały zwierzak, który lata obok Ciebie."),
    GLOWA("Na głowę", "Czapki, fryzury, maski i zwierzaki na głowie."),
    REKAWICE("Rękawice", "Idą za Twoimi rękami i błyskają przy uderzeniu."),
    BUTY("Buty", "Zostawiają ślad przy chodzeniu i lądowaniu.");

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

    /** Slot name in the player's account: "aura". */
    String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
