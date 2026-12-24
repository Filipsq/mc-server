package pl.mchosting.server.kosmetyki;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Every cosmetic, with its mcoin price; the few without one are not for sale and come with a rank ({@link RankGifts}).
 * Only looks: nothing here changes a game. The look of each one is in {@link CosmeticLook}; their 3D models
 * ({@code mchosting:kosmetyki/<id with _>}) are drawn by {@code resourcepack/gear3d.py}, the wings by
 * {@code resourcepack/wings3d.py}.
 */
enum Cosmetic {
    AURA_ZIELONA(Slot.AURA, "Mała zielona aura", "<green>", 40),
    AURA_NIEBIESKA(Slot.AURA, "Niebieska aura", "<aqua>", 60),
    AURA_OGNISTA(Slot.AURA, "Ognista aura", "<gold>", 90),
    AURA_CZARNA(Slot.AURA, "Czarna aura", "<dark_gray>", 90),
    AURA_SNIEZNA(Slot.AURA, "Śnieżna aura", "<white>", 120),
    AURA_TECZOWA(Slot.AURA, "Tęczowa aura", "<light_purple>", 200),
    AURA_SAKURY(Slot.AURA, "Aura Sakury", "<light_purple>", 250),
    AURA_GALAKTYKI(Slot.AURA, "Aura Galaktyki", "<dark_purple>", 350),
    AURA_FENIKSA(Slot.AURA, "Aura Feniksa", "<gold>", 300),
    AURA_ZORZY(Slot.AURA, "Aura Zorzy", "<aqua>", 300),
    AURA_BURZOWA(Slot.AURA, "Burzowa aura", "<yellow>", 350),
    AURA_OTCHLANI(Slot.AURA, "Aura Otchłani", "<dark_purple>", 300),

    PELERYNA_BOHATERA(Slot.PELERYNA, "Peleryna bohatera", "<red>", 250),
    PELERYNA_OGNISTA(Slot.PELERYNA, "Ognista peleryna", "<gold>", 450),
    PELERYNA_NIETOPERZA(Slot.PELERYNA, "Peleryna nietoperza", "<dark_gray>", 350),
    PELERYNA_BALWANKA(Slot.PELERYNA, "Peleryna bałwanka", "<aqua>", 300),
    PELERYNA_KROLEWSKA(Slot.PELERYNA, "Królewska peleryna", "<dark_purple>", 400),
    PELERYNA_GWIEZDNA(Slot.PELERYNA, "Gwiezdna peleryna", "<blue>", 500),
    PELERYNA_KRESU(Slot.PELERYNA, "Peleryna Kresu", "<dark_aqua>", 450),
    PELERYNA_TECZOWA(Slot.PELERYNA, "Tęczowa peleryna", "<light_purple>", 300),
    PELERYNA_ZORZY_POLARNEJ(Slot.PELERYNA, "Peleryna Zorzy Polarnej", "<aqua>", 300),
    PLASZCZ_ZORZY(Slot.PELERYNA, "Płaszcz Zorzy", "<aqua>", 900),
    SKRZYDLA_FENIKSA(Slot.PELERYNA, "Skrzydła Feniksa", "<gold>", 500),
    PLECAK_LISEK(Slot.PELERYNA, "Plecak z liskiem", "<gold>", 800),
    PLECAK_PANDA(Slot.PELERYNA, "Plecak z pandą", "<white>", 800),
    PLECAK_CZARNY_KOTEK(Slot.PELERYNA, "Plecak z czarnym kotkiem", "<dark_purple>", 800),
    PLECAK_MALY_SMOK(Slot.PELERYNA, "Plecak z małym smokiem", "<green>", 1000),
    PLECAK_AKSOLOTL(Slot.PELERYNA, "Plecak z aksolotlem", "<light_purple>", 800),
    PLECAK_ZABKA(Slot.PELERYNA, "Plecak z żabką", "<green>", 700),
    PLECAK_KROLIK(Slot.PELERYNA, "Plecak z królikiem", "<white>", 700),
    PLECAK_DUSZEK(Slot.PELERYNA, "Plecak z duszkiem", "<aqua>", 900),
    PELERYNA_GWIAZDY_AVALONU(Slot.PELERYNA, "Gwiazda Avalonu", "<blue>", 900),
    PELERYNA_SPEKTRUM(Slot.PELERYNA, "Spektrum", "<white>", 700),
    PELERYNA_NOCNYCH_SZCZYTOW(Slot.PELERYNA, "Nocne Szczyty", "<dark_purple>", 700),
    PELERYNA_BURSZTYNOWA(Slot.PELERYNA, "Bursztynowy Kryształ", "<gold>", 800),
    PELERYNA_FENIKSA(Slot.PELERYNA, "Peleryna Feniksa", "<gold>", 300),
    PELERYNA_OTCHLANI(Slot.PELERYNA, "Peleryna Otchłani", "<dark_purple>", 900),
    PELERYNA_LODOWEGO_STRAZNIKA(Slot.PELERYNA, "Lodowy Strażnik", "<aqua>", 300),
    PELERYNA_SAKURY(Slot.PELERYNA, "Sakura", "<light_purple>", 300),
    PELERYNA_SMOCZEJ_LUSKI(Slot.PELERYNA, "Smocza Łuska", "<green>", 900),
    PELERYNA_MCHOSTING(Slot.PELERYNA, "MCHOSTING Exclusive", "<aqua>", 1500),
    SKRZYDLA_ZORZY(Slot.PELERYNA, "Skrzydła Zorzy", "<aqua>", 500),
    SKRZYDLA_SMOKA(Slot.PELERYNA, "Skrzydła Smoka", "<red>", 500),
    SKRZYDLA_ANIOLA(Slot.PELERYNA, "Skrzydła Anioła", "<white>", 500),
    SKRZYDLA_UPADLEGO(Slot.PELERYNA, "Skrzydła Upadłego", "<dark_red>", 500),
    SKRZYDLA_MOTYLA(Slot.PELERYNA, "Skrzydła Motyla", "<gold>", 500),
    SKRZYDLA_CYBER(Slot.PELERYNA, "Skrzydła Burzy", "<gold>", 500),
    SKRZYDLA_NIETOPERZA(Slot.PELERYNA, "Skrzydła Nietoperza", "<dark_gray>", 500),
    SKRZYDLA_KRYSZTALOWE(Slot.PELERYNA, "Kryształowe skrzydła", "<aqua>", 500),
    SKRZYDLA_GALAKTYKI(Slot.PELERYNA, "Skrzydła Galaktyki", "<light_purple>", 500),

    AUREOLA(Slot.NAKRYCIE, "Aureola", "<white>", 200),
    KSIEGA(Slot.NAKRYCIE, "Latająca księga", "<light_purple>", 150),
    GWIAZDA(Slot.NAKRYCIE, "Gwiazda Netheru", "<white>", 250),
    SERCE_OCEANU(Slot.NAKRYCIE, "Serce oceanu", "<aqua>", 200),
    LATARENKA(Slot.NAKRYCIE, "Duchowa latarenka", "<aqua>", 150),
    KRYSZTAL(Slot.NAKRYCIE, "Kryształ Kresu", "<light_purple>", 350),
    KORONA(Slot.NAKRYCIE, "Unosząca się korona", "<yellow>", 400),
    PLANETA(Slot.NAKRYCIE, "Mała planeta", "<light_purple>", 350),

    PET_KURCZAK(Slot.PET, "Kurczaczek", "<yellow>", 80),
    PET_KOTEK(Slot.PET, "Kotek", "<gold>", 120),
    PET_LISEK(Slot.PET, "Lisek", "<gold>", 150),
    PET_ZABKA(Slot.PET, "Żabka", "<green>", 120),
    PET_AKSOLOTL(Slot.PET, "Aksolotl", "<light_purple>", 200),
    PET_KROLIK(Slot.PET, "Króliczek", "<white>", 100),
    PET_WILCZEK(Slot.PET, "Wilczek", "<gray>", 180),
    PET_PANDA(Slot.PET, "Panda", "<white>", 250),
    PET_PANCERNIK(Slot.PET, "Pancernik", "<gold>", 220),
    PET_DINOZAUR(Slot.PET, "Mały dinozaur", "<green>", 350),

    LATAJACY_NIETOPERZ(Slot.LATAJACY, "Nietoperek", "<dark_gray>", 120),
    LATAJACY_PSZCZOLKA(Slot.LATAJACY, "Pszczółka", "<yellow>", 150),
    LATAJACY_PAPUGA(Slot.LATAJACY, "Papużka", "<red>", 200),
    LATAJACY_ALLAY(Slot.LATAJACY, "Allay", "<aqua>", 300),
    LATAJACY_AKWARIUM(Slot.LATAJACY, "Rybka w akwarium", "<gold>", 400),
    LATAJACY_GHAST(Slot.LATAJACY, "Mały ghast", "<white>", 600),
    LATAJACY_SMOK(Slot.LATAJACY, "Smok Kresu", "<dark_purple>", 10_000),
    LATAJACY_DUSZEK(Slot.LATAJACY, "Duszek", "<white>", 300),
    LATAJACY_FENIKS(Slot.LATAJACY, "Feniks", "<gold>", 800),
    LATAJACY_WIELORYB(Slot.LATAJACY, "Latający wieloryb", "<aqua>", 500),
    LATAJACY_LODOWY_SMOK(Slot.LATAJACY, "Lodowy smok", "<aqua>", 1500),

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
    GLOWA_CZAPKA_CZARNA(Slot.GLOWA, "Czarna czapka z daszkiem", "<dark_gray>", 150),
    GLOWA_CZAPKA_BIALA(Slot.GLOWA, "Biała czapka z daszkiem", "<white>", 150),
    GLOWA_KAPTUR_KOTKA(Slot.GLOWA, "Kaptur kotka", "<gray>", 400),
    GLOWA_KAPTUR_PANDY(Slot.GLOWA, "Kaptur pandy", "<white>", 400),
    GLOWA_KAPTUR_SMOKA(Slot.GLOWA, "Kaptur smoka", "<green>", 500),
    GLOWA_KOWBOJ(Slot.GLOWA, "Kapelusz kowboja", "<gold>", 300),
    GLOWA_PIRAT(Slot.GLOWA, "Kapelusz pirata", "<dark_gray>", 350),
    GLOWA_SLUCHAWKI(Slot.GLOWA, "Słuchawki RGB", "<aqua>", 450),

    REKAWICE_OGNISTE(Slot.REKAWICE, "Ogniste rękawice", "<gold>", 200),
    REKAWICE_LODOWE(Slot.REKAWICE, "Lodowe rękawice", "<aqua>", 200),
    REKAWICE_ZLOTE(Slot.REKAWICE, "Złote rękawice", "<yellow>", 200),
    REKAWICE_OTCHLANI(Slot.REKAWICE, "Rękawice Nietoperza", "<dark_purple>", 200),
    REKAWICE_ZORZY(Slot.REKAWICE, "Rękawice Zorzy", "<aqua>", 200),
    REKAWICE_SAKURY(Slot.REKAWICE, "Rękawice Sakury", "<light_purple>", 200),
    REKAWICE_GALAKTYKI(Slot.REKAWICE, "Rękawice Galaktyki", "<dark_purple>", 200),
    REKAWICE_CYBER(Slot.REKAWICE, "Rękawice Burzy", "<gold>", 200),
    REKAWICE_NATURY(Slot.REKAWICE, "Rękawice Drzewa Życia", "<green>", 200),
    REKAWICE_NIEBIOS(Slot.REKAWICE, "Rękawice Niebios", "<white>", 200),

    BUTY_OGNISTE(Slot.BUTY, "Ogniste buty", "<gold>", 150),
    BUTY_LODOWE(Slot.BUTY, "Lodowe buty", "<aqua>", 150),
    BUTY_ZLOTE(Slot.BUTY, "Złote buty", "<yellow>", 150),
    BUTY_OTCHLANI(Slot.BUTY, "Buty Nietoperza", "<dark_purple>", 150),
    BUTY_ZORZY(Slot.BUTY, "Buty Zorzy", "<aqua>", 150),
    BUTY_SAKURY(Slot.BUTY, "Buty Sakury", "<light_purple>", 150),
    BUTY_GALAKTYKI(Slot.BUTY, "Buty Galaktyki", "<dark_purple>", 150),
    BUTY_CYBER(Slot.BUTY, "Buty Burzy", "<gold>", 150),
    BUTY_NATURY(Slot.BUTY, "Buty Drzewa Życia", "<green>", 150),
    BUTY_NIEBIOS(Slot.BUTY, "Buty Niebios", "<white>", 150),

    SLAD_OGNISTY(Slot.SLAD, "Ognisty ślad", "<gold>", 200),
    SLAD_LODOWY(Slot.SLAD, "Lodowy ślad", "<aqua>", 200),
    SLAD_SERDUSZEK(Slot.SLAD, "Ślad serduszek", "<red>", 250),
    SLAD_NUTEK(Slot.SLAD, "Ślad nutek", "<green>", 250),
    SLAD_GWIEZDNY(Slot.SLAD, "Gwiezdny ślad", "<white>", 300),
    SLAD_TECZOWY(Slot.SLAD, "Tęczowy ślad", "<light_purple>", 350),
    SLAD_SAKURY(Slot.SLAD, "Ślad Sakury", "<light_purple>", 250),
    SLAD_CIENIA(Slot.SLAD, "Ślad cienia", "<dark_gray>", 250),
    SLAD_ISKIER(Slot.SLAD, "Ślad iskier", "<yellow>", 300),
    SLAD_NATURY(Slot.SLAD, "Ślad Natury", "<green>", 200),

    TELEPORT_BLYSK(Slot.TELEPORT, "Błysk", "<white>", 300),
    TELEPORT_PORTAL(Slot.TELEPORT, "Portal Kresu", "<dark_purple>", 400),
    TELEPORT_FENIKSA(Slot.TELEPORT, "Płomień Feniksa", "<gold>", 500),
    TELEPORT_MROZU(Slot.TELEPORT, "Mroźny podmuch", "<aqua>", 400),
    TELEPORT_SAKURY(Slot.TELEPORT, "Płatki Sakury", "<light_purple>", 400),
    TELEPORT_BURZY(Slot.TELEPORT, "Uderzenie burzy", "<yellow>", 500),
    TELEPORT_GWIAZD(Slot.TELEPORT, "Gwiezdny pył", "<white>", 500),
    TELEPORT_CHMURKA(Slot.TELEPORT, "Chmurka", "<white>", 300),

    SKRZYDLA_TECZY(Slot.PELERYNA, "Skrzydła Tęczy", "<light_purple>", 500),
    SKRZYDLA_DRZEWA_ZYCIA(Slot.PELERYNA, "Skrzydła Drzewa Życia", "<green>", 500),
    PELERYNA_NOCNEGO_NIETOPERZA(Slot.PELERYNA, "Peleryna Nocnego Nietoperza", "<dark_purple>", 300),
    PELERYNA_NIEBIOS(Slot.PELERYNA, "Peleryna Niebios", "<white>", 300),
    PELERYNA_BURZY(Slot.PELERYNA, "Peleryna Burzy", "<aqua>", 300),
    PELERYNA_GALAKTYKI(Slot.PELERYNA, "Peleryna Galaktyki", "<light_purple>", 300),
    PELERYNA_TECZY(Slot.PELERYNA, "Peleryna Tęczy", "<light_purple>", 300),
    PELERYNA_DRZEWA_ZYCIA(Slot.PELERYNA, "Peleryna Drzewa Życia", "<green>", 300),
    REKAWICE_TECZOWE(Slot.REKAWICE, "Tęczowe rękawice", "<light_purple>", 200),
    BUTY_TECZOWE(Slot.BUTY, "Tęczowe buty", "<light_purple>", 150),

    GLOWA_HELM_FENIKSA(Slot.GLOWA, "Hełm Feniksa", "<gold>", 250),
    ZBROJA_FENIKSA(Slot.ZBROJA, "Zbroja Feniksa", "<gold>", 400),
    GLOWA_HELM_LODOWCA(Slot.GLOWA, "Hełm Lodowca", "<aqua>", 250),
    ZBROJA_LODOWCA(Slot.ZBROJA, "Zbroja Lodowca", "<aqua>", 400),
    GLOWA_HELM_ZORZY(Slot.GLOWA, "Hełm Zorzy", "<aqua>", 250),
    ZBROJA_ZORZY(Slot.ZBROJA, "Zbroja Zorzy", "<aqua>", 400),
    GLOWA_HELM_NIETOPERZA(Slot.GLOWA, "Hełm Nietoperza", "<dark_purple>", 250),
    ZBROJA_NIETOPERZA(Slot.ZBROJA, "Zbroja Nietoperza", "<dark_purple>", 400),
    GLOWA_HELM_NIEBIOS(Slot.GLOWA, "Hełm Niebios", "<white>", 250),
    ZBROJA_NIEBIOS(Slot.ZBROJA, "Zbroja Niebios", "<white>", 400),
    GLOWA_HELM_SAKURY(Slot.GLOWA, "Hełm Sakury", "<light_purple>", 250),
    ZBROJA_SAKURY(Slot.ZBROJA, "Zbroja Sakury", "<light_purple>", 400),
    GLOWA_HELM_BURZY(Slot.GLOWA, "Hełm Burzy", "<gold>", 250),
    ZBROJA_BURZY(Slot.ZBROJA, "Zbroja Burzy", "<gold>", 400),
    GLOWA_HELM_GALAKTYKI(Slot.GLOWA, "Hełm Galaktyki", "<light_purple>", 250),
    ZBROJA_GALAKTYKI(Slot.ZBROJA, "Zbroja Galaktyki", "<light_purple>", 400),
    GLOWA_HELM_TECZY(Slot.GLOWA, "Hełm Tęczy", "<light_purple>", 250),
    ZBROJA_TECZY(Slot.ZBROJA, "Zbroja Tęczy", "<light_purple>", 400),
    GLOWA_HELM_DRZEWA_ZYCIA(Slot.GLOWA, "Hełm Drzewa Życia", "<green>", 250),
    ZBROJA_DRZEWA_ZYCIA(Slot.ZBROJA, "Zbroja Drzewa Życia", "<green>", 400),
    GLOWA_KORONA_WLASCICIELA(Slot.GLOWA, "Korona Właściciela", "<gold>"),
    ZBROJA_WLASCICIELA(Slot.ZBROJA, "Garnitur Właściciela", "<gold>"),
    REKAWICE_WLASCICIELA(Slot.REKAWICE, "Rękawice Właściciela", "<gold>"),
    BUTY_WLASCICIELA(Slot.BUTY, "Buty Właściciela", "<gold>");

    private final Slot slot;
    private final String displayName;
    private final String color;
    private final long price;
    private final boolean forSale;

    Cosmetic(Slot slot, String displayName, String color, long price) {
        this(slot, displayName, color, price, true);
    }

    /** Something nobody can buy: it comes with a rank. */
    Cosmetic(Slot slot, String displayName, String color) {
        this(slot, displayName, color, 0, false);
    }

    Cosmetic(Slot slot, String displayName, String color, long price, boolean forSale) {
        this.slot = slot;
        this.displayName = displayName;
        this.color = color;
        this.price = price;
        this.forSale = forSale;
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

    /** Mcoins; nothing for what is not for sale. */
    long price() {
        return price;
    }

    /** Whether the shop sells it. What it does not sell shows only to those whose rank gives it to them. */
    boolean forSale() {
        return forSale;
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
        if (name.startsWith("SKRZYDLA_")) {
            return BackMount.WINGS3D;
        }
        return name.startsWith("PLECAK_") ? BackMount.PACK : BackMount.CAPE;
    }

    /** Everything in a shop category: for the auras also the trails and the teleports. */
    static List<Cosmetic> inCategory(Slot category) {
        return Arrays.stream(values())
                .filter(c -> c.slot.category() == category)
                .toList();
    }

    static List<Cosmetic> in(Slot slot) {
        return Arrays.stream(values()).filter(c -> c.slot == slot).toList();
    }

    /**
     * Every cosmetic by its id. Looked up for every worn thing of every player every tick, so it is a map
     * and not a search that builds every id again.
     */
    private static final Map<String, Cosmetic> BY_ID = Map.copyOf(Arrays.stream(values())
            .collect(Collectors.toMap(Cosmetic::id, c -> c, (first, second) -> first, HashMap::new)));

    static Optional<Cosmetic> byId(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(BY_ID.get(id));
    }
}
