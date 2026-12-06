package pl.mchosting.server.kosmetyki;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Every cosmetic for sale, with its mcoin price. Only looks: nothing here changes a game. The
 * look of each one is in {@link CosmeticLook}; the pictures of wings and headwear are drawn by
 * {@code resourcepack/generator.py} (models {@code mchosting:kosmetyki/<id with _>}).
 */
enum Cosmetic {
    AURA_ZIELONA(Slot.AURA, "Mała zielona aura", "<green>", 40),
    AURA_NIEBIESKA(Slot.AURA, "Niebieska aura", "<aqua>", 60),
    AURA_OGNISTA(Slot.AURA, "Ognista aura", "<gold>", 90),
    AURA_CZARNA(Slot.AURA, "Czarna aura", "<dark_gray>", 90),
    AURA_SNIEZNA(Slot.AURA, "Śnieżna aura", "<white>", 120),
    AURA_TECZOWA(Slot.AURA, "Tęczowa aura", "<light_purple>", 200),

    SKRZYDLA_ANIOLA(Slot.SKRZYDLA, "Skrzydła anioła", "<white>", 250),
    SKRZYDLA_LODOWE(Slot.SKRZYDLA, "Lodowe skrzydła", "<aqua>", 300),
    SKRZYDLA_NIETOPERZA(Slot.SKRZYDLA, "Skrzydła nietoperza", "<dark_gray>", 300),
    SKRZYDLA_MOTYLA(Slot.SKRZYDLA, "Skrzydła motyla", "<light_purple>", 350),
    SKRZYDLA_OGNISTE(Slot.SKRZYDLA, "Ogniste skrzydła", "<gold>", 450),

    KORONA_ZLOTA(Slot.NAKRYCIE, "Złota korona", "<gold>", 150),
    KORONA_DIAMENTOWA(Slot.NAKRYCIE, "Diamentowa korona", "<aqua>", 300),
    HELM_RYCERZA(Slot.NAKRYCIE, "Hełm rycerza", "<gray>", 120),
    HELM_WIKINGA(Slot.NAKRYCIE, "Hełm wikinga", "<yellow>", 120),
    AUREOLA(Slot.NAKRYCIE, "Aureola", "<white>", 200),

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
