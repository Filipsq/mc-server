package pl.mchosting.server.kosmetyki;

import java.util.Arrays;
import java.util.List;

/**
 * The shelves of the shop: every category (a {@link Slot}) is split into at most four tabs. The order inside a
 * category is the order of the tab pictures in the resource pack ({@code TABS} in shop3.py).
 */
enum Shelf {
    PELERYNY(Slot.PELERYNA, "Peleryny"),
    SKRZYDLA(Slot.PELERYNA, "Skrzydła"),
    PLECAKI(Slot.PELERYNA, "Plecaki"),
    ZBROJE(Slot.PELERYNA, "Zbroje"),
    CZAPKI(Slot.GLOWA, "Czapki"),
    HELMY(Slot.GLOWA, "Hełmy"),
    ZWIERZAKI(Slot.GLOWA, "Zwierzaki"),
    DODATKI(Slot.GLOWA, "Dodatki"),
    REKAWICE_KLASYCZNE(Slot.REKAWICE, "Klasyczne"),
    REKAWICE_ANIMOWANE(Slot.REKAWICE, "Animowane"),
    REKAWICE_SPECJALNE(Slot.REKAWICE, "Specjalne"),
    BUTY_KLASYCZNE(Slot.BUTY, "Klasyczne"),
    BUTY_ANIMOWANE(Slot.BUTY, "Animowane"),
    BUTY_ZE_SLADAMI(Slot.BUTY, "Ze śladami"),
    AURY(Slot.AURA, "Aury"),
    SLADY(Slot.AURA, "Ślady"),
    TELEPORTY(Slot.AURA, "Teleporty"),
    AUREOLE(Slot.NAKRYCIE, "Aureole"),
    KRYSZTALY(Slot.NAKRYCIE, "Kryształy"),
    ORBITY(Slot.NAKRYCIE, "Orbity"),
    OZDOBY_LATAJACE(Slot.NAKRYCIE, "Latające"),
    ZWIERZETA(Slot.PET, "Zwierzęta"),
    FANTASY(Slot.PET, "Fantasy"),
    PTAKI(Slot.LATAJACY, "Ptaki"),
    SMOKI(Slot.LATAJACY, "Smoki"),
    MAGICZNE(Slot.LATAJACY, "Magiczne");

    /** The categories in the order of their tiles in the shop's main window. */
    static final List<Slot> CATEGORIES = List.of(
            Slot.PELERYNA, Slot.GLOWA, Slot.REKAWICE, Slot.BUTY, Slot.AURA, Slot.NAKRYCIE, Slot.PET, Slot.LATAJACY);

    private final Slot slot;
    private final String title;

    Shelf(Slot slot, String title) {
        this.slot = slot;
        this.title = title;
    }

    Slot slot() {
        return slot;
    }

    String title() {
        return title;
    }

    /** Which of its category's shelves this is, from 0. */
    int number() {
        return in(slot).indexOf(this);
    }

    static List<Shelf> in(Slot slot) {
        return Arrays.stream(values()).filter(shelf -> shelf.slot == slot).toList();
    }

    /** The shelves of the category that have something on them. */
    static List<Shelf> filled(Slot slot) {
        List<Cosmetic> all = Cosmetic.inCategory(slot);
        return in(slot).stream()
                .filter(shelf -> all.stream().anyMatch(cosmetic -> of(cosmetic) == shelf))
                .toList();
    }

    /** The shelf a cosmetic lies on. */
    static Shelf of(Cosmetic cosmetic) {
        String name = cosmetic.name();
        return switch (cosmetic.slot()) {
            case ZBROJA -> ZBROJE;
            case PELERYNA -> name.startsWith("SKRZYDLA_") ? SKRZYDLA : name.startsWith("PLECAK_") ? PLECAKI : PELERYNY;
            case GLOWA ->
                switch (cosmetic) {
                    case GLOWA_KOCIE_USZY,
                            GLOWA_KROLICZE_USZY,
                            GLOWA_KOTEK,
                            GLOWA_PIESEK,
                            GLOWA_SWINKA,
                            GLOWA_PTASZEK -> ZWIERZAKI;
                    case GLOWA_OKULARY, GLOWA_MASKA_LISA, GLOWA_IROKEZ, GLOWA_AFRO -> DODATKI;
                    default -> name.startsWith("GLOWA_HELM_") ? HELMY : CZAPKI;
                };
            case REKAWICE -> REKAWICE_KLASYCZNE;
            case BUTY -> BUTY_ZE_SLADAMI;
            case AURA -> AURY;
            case SLAD -> SLADY;
            case TELEPORT -> TELEPORTY;
            case NAKRYCIE ->
                switch (cosmetic) {
                    case AUREOLA -> AUREOLE;
                    case KRYSZTAL, SERCE_OCEANU, GWIAZDA -> KRYSZTALY;
                    default -> OZDOBY_LATAJACE;
                };
            case PET -> ZWIERZETA;
            case LATAJACY ->
                switch (cosmetic) {
                    case LATAJACY_SMOK -> SMOKI;
                    case LATAJACY_ALLAY, LATAJACY_AKWARIUM, LATAJACY_GHAST -> MAGICZNE;
                    default -> PTAKI;
                };
        };
    }
}
