package pl.mchosting.server.kosmetyki;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Every cosmetic for sale, with its mcoin price. Only looks: nothing here changes a game. The
 * look of each one is in {@link CosmeticLook}; the pictures of back pieces, crowns and the halo are drawn by
 * {@code resourcepack/generator.py} (models {@code mchosting:kosmetyki/<id with _>}).
 */
enum Cosmetic {
    AURA_ZIELONA(Slot.AURA, "Mała zielona aura", "<green>", 40),
    AURA_NIEBIESKA(Slot.AURA, "Niebieska aura", "<aqua>", 60),
    AURA_OGNISTA(Slot.AURA, "Ognista aura", "<gold>", 90),
    AURA_CZARNA(Slot.AURA, "Czarna aura", "<dark_gray>", 90),
    AURA_SNIEZNA(Slot.AURA, "Śnieżna aura", "<white>", 120),
    AURA_TECZOWA(Slot.AURA, "Tęczowa aura", "<light_purple>", 200),

    SZARFA_SLONCA(Slot.SZARFA, "Szarfa Słońca", "<gold>", 250),
    SZARFA_SERCA(Slot.SZARFA, "Szarfa Serca", "<red>", 300),
    SZARFA_NEFRYTU(Slot.SZARFA, "Nefrytowa szarfa", "<green>", 300),
    SZARFA_CIERNI(Slot.SZARFA, "Cierniowa szarfa", "<light_purple>", 350),
    SZARFA_LAZURU(Slot.SZARFA, "Lazurowa szarfa", "<aqua>", 400),
    SZARFA_PLOMIENI(Slot.SZARFA, "Płomienna szarfa", "<gold>", 500),

    KORONA_ZLOTA(Slot.NAKRYCIE, "Złota korona", "<gold>", 150),
    KORONA_DIAMENTOWA(Slot.NAKRYCIE, "Diamentowa korona", "<aqua>", 300),
    AUREOLA(Slot.NAKRYCIE, "Aureola", "<white>", 200),
    KSIEGA(Slot.NAKRYCIE, "Latająca księga", "<light_purple>", 150),
    GWIAZDA(Slot.NAKRYCIE, "Gwiazda Netheru", "<white>", 250),
    SERCE_OCEANU(Slot.NAKRYCIE, "Serce oceanu", "<aqua>", 200),
    LATARENKA(Slot.NAKRYCIE, "Duchowa latarenka", "<aqua>", 150),
    KRYSZTAL(Slot.NAKRYCIE, "Kryształ Kresu", "<light_purple>", 350),
    MIECZ(Slot.NAKRYCIE, "Miecz strażnika", "<aqua>", 300),

    PET_KURCZAK(Slot.PET, "Kurczaczek", "<yellow>", 80),
    PET_KOTEK(Slot.PET, "Kotek", "<gold>", 120),
    PET_LISEK(Slot.PET, "Lisek", "<gold>", 150),
    PET_PSZCZOLKA(Slot.PET, "Pszczółka", "<yellow>", 150),
    PET_ZABKA(Slot.PET, "Żabka", "<green>", 120),
    PET_AKSOLOTL(Slot.PET, "Aksolotl", "<light_purple>", 200);

    private final Slot slot;
    private final String displayName;
    private final String color;
    private final long price;

    Cosmetic(Slot slot, String displayName, String color, long price) {
        this.slot = slot;
        this.displayName = displayName;
        this.color = color;
        this.price = price;
    }

    Slot slot() {
        return slot;
    }

    String displayName() {
        return displayName;
    }

    /** Name in its colour, as MiniMessage. */
    String fancyName() {
        return color + displayName;
    }

    /** Mcoins. */
    long price() {
        return price;
    }

    /** Id in the player's account: "skrzydla.aniola". */
    String id() {
        String name = name().toLowerCase(Locale.ROOT);
        String prefix = slot.id() + "_";
        return slot.id() + "." + (name.startsWith(prefix) ? name.substring(prefix.length()) : name);
    }

    /** Resource pack model path: "kosmetyki/skrzydla_aniola". */
    String model() {
        return "kosmetyki/" + name().toLowerCase(Locale.ROOT);
    }

    static List<Cosmetic> in(Slot slot) {
        return Arrays.stream(values()).filter(c -> c.slot == slot).toList();
    }

    static Optional<Cosmetic> byId(String id) {
        return Arrays.stream(values()).filter(c -> c.id().equals(id)).findFirst();
    }
}
