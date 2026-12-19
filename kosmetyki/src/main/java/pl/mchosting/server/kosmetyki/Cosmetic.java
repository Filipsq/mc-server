package pl.mchosting.server.kosmetyki;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Every cosmetic for sale, with its mcoin price. Only looks: nothing here changes a game. The
 * look of each one is in {@link CosmeticLook}; the pictures of capes, the halo, the dragon and the fish bowl are drawn by
 * {@code resourcepack/generator.py}, the things worn on the head by {@code resourcepack/headwear.py} (models {@code mchosting:kosmetyki/<id with _>}).
 */
enum Cosmetic {
    AURA_ZIELONA(Slot.AURA, "Mała zielona aura", "<green>", 40),
    AURA_NIEBIESKA(Slot.AURA, "Niebieska aura", "<aqua>", 60),
    AURA_OGNISTA(Slot.AURA, "Ognista aura", "<gold>", 90),
    AURA_CZARNA(Slot.AURA, "Czarna aura", "<dark_gray>", 90),
    AURA_SNIEZNA(Slot.AURA, "Śnieżna aura", "<white>", 120),
    AURA_TECZOWA(Slot.AURA, "Tęczowa aura", "<light_purple>", 200),

    PELERYNA_BOHATERA(Slot.PELERYNA, "Peleryna bohatera", "<red>", 250),
    PELERYNA_OGNISTA(Slot.PELERYNA, "Ognista peleryna", "<gold>", 450),
    PELERYNA_NIETOPERZA(Slot.PELERYNA, "Peleryna nietoperza", "<dark_gray>", 350),
    PELERYNA_BALWANKA(Slot.PELERYNA, "Peleryna bałwanka", "<aqua>", 300),
    PELERYNA_KROLEWSKA(Slot.PELERYNA, "Królewska peleryna", "<dark_purple>", 400),
    PELERYNA_GWIEZDNA(Slot.PELERYNA, "Gwiezdna peleryna", "<blue>", 500),
    PELERYNA_KRESU(Slot.PELERYNA, "Peleryna Kresu", "<dark_aqua>", 450),
    PELERYNA_TECZOWA(Slot.PELERYNA, "Tęczowa peleryna", "<light_purple>", 300),
    PELERYNA_ZORZY_POLARNEJ(Slot.PELERYNA, "Peleryna Zorzy Polarnej", "<aqua>", 900),
    PLASZCZ_ZORZY(Slot.PELERYNA, "Płaszcz Zorzy", "<aqua>", 900),
    SKRZYDLA_FENIKSA(Slot.PELERYNA, "Skrzydła Feniksa", "<gold>", 1200),
    PLECAK_LISEK(Slot.PELERYNA, "Plecak z liskiem", "<gold>", 800),
    PELERYNA_GWIAZDY_AVALONU(Slot.PELERYNA, "Gwiazda Avalonu", "<blue>", 900),
    PELERYNA_SPEKTRUM(Slot.PELERYNA, "Spektrum", "<white>", 700),
    PELERYNA_NOCNYCH_SZCZYTOW(Slot.PELERYNA, "Nocne Szczyty", "<dark_purple>", 700),
    PELERYNA_BURSZTYNOWA(Slot.PELERYNA, "Bursztynowy Kryształ", "<gold>", 800),
    PELERYNA_FENIKSA(Slot.PELERYNA, "Peleryna Feniksa", "<gold>", 900),
    PELERYNA_OTCHLANI(Slot.PELERYNA, "Peleryna Otchłani", "<dark_purple>", 900),
    PELERYNA_LODOWEGO_STRAZNIKA(Slot.PELERYNA, "Lodowy Strażnik", "<aqua>", 800),
    PELERYNA_SAKURY(Slot.PELERYNA, "Sakura", "<light_purple>", 700),
    PELERYNA_SMOCZEJ_LUSKI(Slot.PELERYNA, "Smocza Łuska", "<green>", 900),
    PELERYNA_MCHOSTING(Slot.PELERYNA, "MCHOSTING Exclusive", "<aqua>", 1500),
    SKRZYDLA_ZORZY(Slot.PELERYNA, "Skrzydła Zorzy", "<aqua>", 1200),
    SKRZYDLA_SMOKA(Slot.PELERYNA, "Skrzydła Smoka", "<red>", 1400),
    SKRZYDLA_ANIOLA(Slot.PELERYNA, "Skrzydła Anioła", "<white>", 1200),
    SKRZYDLA_UPADLEGO(Slot.PELERYNA, "Skrzydła Upadłego", "<dark_red>", 1300),
    SKRZYDLA_MOTYLA(Slot.PELERYNA, "Skrzydła Motyla", "<gold>", 1000),
    SKRZYDLA_CYBER(Slot.PELERYNA, "Cyber skrzydła", "<aqua>", 1300),
    SKRZYDLA_NIETOPERZA(Slot.PELERYNA, "Skrzydła Nietoperza", "<dark_gray>", 1000),
    SKRZYDLA_KRYSZTALOWE(Slot.PELERYNA, "Kryształowe skrzydła", "<aqua>", 1400),
    SKRZYDLA_GALAKTYKI(Slot.PELERYNA, "Skrzydła Galaktyki", "<light_purple>", 1500),

    AUREOLA(Slot.NAKRYCIE, "Aureola", "<white>", 200),
    KSIEGA(Slot.NAKRYCIE, "Latająca księga", "<light_purple>", 150),
    GWIAZDA(Slot.NAKRYCIE, "Gwiazda Netheru", "<white>", 250),
    SERCE_OCEANU(Slot.NAKRYCIE, "Serce oceanu", "<aqua>", 200),
    LATARENKA(Slot.NAKRYCIE, "Duchowa latarenka", "<aqua>", 150),
    KRYSZTAL(Slot.NAKRYCIE, "Kryształ Kresu", "<light_purple>", 350),

    PET_KURCZAK(Slot.PET, "Kurczaczek", "<yellow>", 80),
    PET_KOTEK(Slot.PET, "Kotek", "<gold>", 120),
    PET_LISEK(Slot.PET, "Lisek", "<gold>", 150),
    PET_ZABKA(Slot.PET, "Żabka", "<green>", 120),
    PET_AKSOLOTL(Slot.PET, "Aksolotl", "<light_purple>", 200),
    PET_KROLIK(Slot.PET, "Króliczek", "<white>", 100),
    PET_WILCZEK(Slot.PET, "Wilczek", "<gray>", 180),
    PET_PANDA(Slot.PET, "Panda", "<white>", 250),
    PET_PANCERNIK(Slot.PET, "Pancernik", "<gold>", 220),

    LATAJACY_NIETOPERZ(Slot.LATAJACY, "Nietoperek", "<dark_gray>", 120),
    LATAJACY_PSZCZOLKA(Slot.LATAJACY, "Pszczółka", "<yellow>", 150),
    LATAJACY_PAPUGA(Slot.LATAJACY, "Papużka", "<red>", 200),
    LATAJACY_ALLAY(Slot.LATAJACY, "Allay", "<aqua>", 300),
    LATAJACY_AKWARIUM(Slot.LATAJACY, "Rybka w akwarium", "<gold>", 400),
    LATAJACY_GHAST(Slot.LATAJACY, "Mały ghast", "<white>", 600),
    LATAJACY_SMOK(Slot.LATAJACY, "Smok Kresu", "<dark_purple>", 10_000),

    GLOWA_CZAPKA(Slot.GLOWA, "Czapka z daszkiem", "<red>", 150),
    GLOWA_ZIMOWA(Slot.GLOWA, "Zimowa czapka z pomponem", "<aqua>", 200),
    GLOWA_CYLINDER(Slot.GLOWA, "Cylinder", "<dark_gray>", 300),
    GLOWA_CZARODZIEJ(Slot.GLOWA, "Kapelusz czarodzieja", "<light_purple>", 450),
    GLOWA_IROKEZ(Slot.GLOWA, "Tęczowy irokez", "<gold>", 250),
    GLOWA_AFRO(Slot.GLOWA, "Wielkie afro", "<gold>", 300),
    GLOWA_KOCIE_USZY(Slot.GLOWA, "Kocie uszy", "<white>", 200),
    GLOWA_KROLICZE_USZY(Slot.GLOWA, "Królicze uszy", "<white>", 250),
    GLOWA_OKULARY(Slot.GLOWA, "Ciemne okulary", "<dark_gray>", 150),
    GLOWA_MASKA_LISA(Slot.GLOWA, "Maska lisa", "<gold>", 400),
    GLOWA_KOTEK(Slot.GLOWA, "Kotek na głowie", "<gold>", 500),
    GLOWA_PIESEK(Slot.GLOWA, "Piesek na głowie", "<gold>", 500),
    GLOWA_SWINKA(Slot.GLOWA, "Świnka na głowie", "<light_purple>", 450),
    GLOWA_PTASZEK(Slot.GLOWA, "Ptaszek na głowie", "<aqua>", 400),

    REKAWICE_OGNISTE(Slot.REKAWICE, "Ogniste rękawice", "<gold>", 600),
    REKAWICE_LODOWE(Slot.REKAWICE, "Lodowe rękawice", "<aqua>", 600),
    REKAWICE_ZLOTE(Slot.REKAWICE, "Złote rękawice", "<yellow>", 800),
    REKAWICE_OTCHLANI(Slot.REKAWICE, "Rękawice Otchłani", "<dark_purple>", 800),
    REKAWICE_ZORZY(Slot.REKAWICE, "Rękawice Zorzy", "<aqua>", 700),
    REKAWICE_SAKURY(Slot.REKAWICE, "Rękawice Sakury", "<light_purple>", 600),
    REKAWICE_GALAKTYKI(Slot.REKAWICE, "Rękawice Galaktyki", "<dark_purple>", 800),
    REKAWICE_CYBER(Slot.REKAWICE, "Cyber rękawice", "<aqua>", 700),
    REKAWICE_NATURY(Slot.REKAWICE, "Rękawice Natury", "<green>", 600),
    REKAWICE_NIEBIOS(Slot.REKAWICE, "Rękawice Niebios", "<white>", 800),

    BUTY_OGNISTE(Slot.BUTY, "Ogniste buty", "<gold>", 500),
    BUTY_LODOWE(Slot.BUTY, "Lodowe buty", "<aqua>", 500),
    BUTY_ZLOTE(Slot.BUTY, "Złote buty", "<yellow>", 700),
    BUTY_OTCHLANI(Slot.BUTY, "Buty Otchłani", "<dark_purple>", 700),
    BUTY_ZORZY(Slot.BUTY, "Buty Zorzy", "<aqua>", 600),
    BUTY_SAKURY(Slot.BUTY, "Buty Sakury", "<light_purple>", 500),
    BUTY_GALAKTYKI(Slot.BUTY, "Buty Galaktyki", "<dark_purple>", 700),
    BUTY_CYBER(Slot.BUTY, "Cyber buty", "<aqua>", 600),
    BUTY_NATURY(Slot.BUTY, "Buty Natury", "<green>", 500),
    BUTY_NIEBIOS(Slot.BUTY, "Buty Niebios", "<white>", 700);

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

    /** How a thing for the back is put on the player; null for the other slots. */
    BackMount mount() {
        if (slot != Slot.PELERYNA) {
            return null;
        }
        String name = name();
        if (name.startsWith("SKRZYDLA_") || name.startsWith("PLASZCZ_")) {
            return BackMount.WINGS;
        }
        return name.startsWith("PLECAK_") ? BackMount.PACK : BackMount.CAPE;
    }

    static List<Cosmetic> in(Slot slot) {
        return Arrays.stream(values()).filter(c -> c.slot == slot).toList();
    }

    static Optional<Cosmetic> byId(String id) {
        return Arrays.stream(values()).filter(c -> c.id().equals(id)).findFirst();
    }
}
