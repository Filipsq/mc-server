package pl.mchosting.server.lowisko;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * What lies in the treasure chests, four for every island: nobody sells these, and they stand in the house of whoever
 * dug them up. The name in lower case is saved and is also the name of the model, "lowisko/skarb_...".
 */
enum Relic {
    KOMPAS(Island.PORT, "Kompas Kłamczuch"),
    FAJKA(Island.PORT, "Fajka Kapitana"),
    BUTELKA(Island.PORT, "Statek w Butelce"),
    PAPUGA(Island.PORT, "Złota Papuga"),

    PERLA(Island.ZATOKA, "Olbrzymia Perła"),
    MUSZLA(Island.ZATOKA, "Śpiewająca Muszla"),
    MASKA(Island.ZATOKA, "Maska Rafy"),
    ANANAS(Island.ZATOKA, "Ananas z Bursztynu"),

    HELM(Island.FIORD, "Hełm Wikinga"),
    ROG(Island.FIORD, "Róg Olbrzyma"),
    SERCE(Island.FIORD, "Lodowe Serce"),
    KIEL(Island.FIORD, "Kieł Mamuta"),

    JAJO(Island.WULKAN, "Smocze Jajo"),
    RUBIN(Island.WULKAN, "Ognisty Rubin"),
    MLOT(Island.WULKAN, "Młot Kowala Lawy"),
    LAMPA(Island.WULKAN, "Lampa Dżina"),

    TROJZAB(Island.MIASTO, "Trójząb Strażnika"),
    DIADEM(Island.MIASTO, "Diadem Atlantydy"),
    ZEGAR(Island.MIASTO, "Zegar Głębin"),
    POSAG(Island.MIASTO, "Posąg Syreny");

    /** Where it is buried. */
    final Island island;

    final String label;

    Relic(Island island, String label) {
        this.island = island;
        this.label = label;
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    String model() {
        return "lowisko/skarb_" + id();
    }

    static List<Relic> of(Island island) {
        return Arrays.stream(values()).filter(relic -> relic.island == island).toList();
    }
}
