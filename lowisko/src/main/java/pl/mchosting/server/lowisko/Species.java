package pl.mchosting.server.lowisko;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * All fish: 24 for every {@link Island}, three guests for every {@link Occasion} and the six that hardly anybody has ever seen. The
 * name in lower case is also the name of its models (resourcepack/lowisko.py), and it is saved for the players, so it stays.
 */
enum Species {
    PLOTKA(Island.PORT, "Płotka", Rarity.ZWYKLA, 0.1, 1.6, 8),
    OKON(Island.PORT, "Okoń", Rarity.ZWYKLA, 0.2, 2.8, 8),
    SLEDZ(Island.PORT, "Śledź", Rarity.ZWYKLA, 0.2, 1.1, 9),
    MAKRELA(Island.PORT, "Makrela", Rarity.ZWYKLA, 0.2, 1.8, 10),
    DORSZ(Island.PORT, "Dorsz", Rarity.ZWYKLA, 0.8, 12, 11),
    LESZCZ(Island.PORT, "Leszcz", Rarity.ZWYKLA, 0.3, 4.5, 8),
    FLADRA(Island.PORT, "Flądra", Rarity.ZWYKLA, 0.2, 2.5, 8, true),
    CIERNIK(Island.PORT, "Ciernik", Rarity.ZWYKLA, 0.01, 0.08, 6),
    KREWETKA(Island.PORT, "Krewetka", Rarity.ZWYKLA, 0.01, 0.12, 7),
    PSTRAG(Island.PORT, "Pstrąg Tęczowy", Rarity.NIEZWYKLA, 0.8, 7.5, 9),
    WEGORZ(Island.PORT, "Węgorz", Rarity.NIEZWYKLA, 0.4, 4, 6),
    SZCZUPAK(Island.PORT, "Szczupak", Rarity.NIEZWYKLA, 1, 16, 11),
    SUM(Island.PORT, "Sum", Rarity.NIEZWYKLA, 3, 60, 8),
    // The joint of a crab is in front of its middle: it moves its claws.
    KRAB(Island.PORT, "Krab", Rarity.NIEZWYKLA, 0.1, 1.2, -4, true),
    MEDUZA(Island.PORT, "Meduza", Rarity.NIEZWYKLA, 0.1, 2, 0),
    NAJEZKA(Island.PORT, "Najeżka", Rarity.RZADKA, 1.2, 9.0, 6),
    KONIK(Island.PORT, "Konik Morski", Rarity.RZADKA, 0.02, 0.3, 1),
    OSMIORNICA(Island.PORT, "Ośmiornica", Rarity.RZADKA, 1.5, 12, -1),
    REKIN(Island.PORT, "Rekin Koleń", Rarity.BARDZO_RZADKA, 2, 9.5, 11),
    LATARNIK(Island.PORT, "Latarnik", Rarity.BARDZO_RZADKA, 4, 38, 7),
    MIECZNIK(Island.PORT, "Miecznik", Rarity.EPICKA, 40, 260, 10),
    SKARBNIK(Island.PORT, "Krab Skarbnik", Rarity.EPICKA, 2.5, 14, -4),
    KARP(Island.PORT, "Kryształowy Karp", Rarity.LEGENDARNA, 6, 32, 8),
    PLASZCZKA(Island.PORT, "Gwiezdna Płaszczka", Rarity.MITYCZNA, 90, 480, 9, true),

    BLAZENEK(Island.ZATOKA, "Błazenek", Rarity.ZWYKLA, 0.02, 0.15, 7),
    POKOLEC(Island.ZATOKA, "Pokolec Królewski", Rarity.ZWYKLA, 0.1, 0.6, 9),
    CHETONIK(Island.ZATOKA, "Chetonik", Rarity.ZWYKLA, 0.05, 0.4, 7),
    KOSTERKA(Island.ZATOKA, "Kosterka", Rarity.ZWYKLA, 0.1, 0.9, 7),
    TRABKA(Island.ZATOKA, "Rybka Trąbka", Rarity.ZWYKLA, 0.2, 1.4, 13),
    // It waves with the arm in front.
    ROZGWIAZDA(Island.ZATOKA, "Rozgwiazda", Rarity.ZWYKLA, 0.1, 1.2, -5, true),
    // Only its hat turns.
    JEZOWIEC(Island.ZATOKA, "Jeżowiec w Kapeluszu", Rarity.ZWYKLA, 0.1, 0.9, 0),
    ROGATNICA(Island.ZATOKA, "Rogatnica", Rarity.ZWYKLA, 0.4, 3.5, 10),
    ANANASEK(Island.ZATOKA, "Ananasek", Rarity.ZWYKLA, 0.5, 2.5, 8),
    PAPUGORYBA(Island.ZATOKA, "Papugoryba", Rarity.NIEZWYKLA, 1.5, 14, 11),
    ZOLWIK(Island.ZATOKA, "Żółwik", Rarity.NIEZWYKLA, 2, 18, -8, true),
    LANGUSTA(Island.ZATOKA, "Langusta", Rarity.NIEZWYKLA, 0.5, 5, 4),
    OSMIORNICZKA(Island.ZATOKA, "Ośmiorniczka Uszatka", Rarity.NIEZWYKLA, 0.3, 2.4, 0),
    WSTAZNIK(Island.ZATOKA, "Wstążnik Błękitny", Rarity.NIEZWYKLA, 0.2, 1.3, 5),
    USTNIK(Island.ZATOKA, "Ustnik Cesarski", Rarity.NIEZWYKLA, 0.3, 2.2, 8),
    MANDARYN(Island.ZATOKA, "Mandaryn", Rarity.RZADKA, 0.03, 0.2, 7),
    LISCIASTY(Island.ZATOKA, "Konik Liściasty", Rarity.RZADKA, 0.04, 0.3, 7),
    BOKSER(Island.ZATOKA, "Krab Bokser", Rarity.RZADKA, 0.3, 2.4, -2),
    SKRZYDLICA(Island.ZATOKA, "Skrzydlica", Rarity.BARDZO_RZADKA, 0.3, 1.5, 8),
    // The pearl in it has a face and looks around.
    PERLOPLAW(Island.ZATOKA, "Perłopław", Rarity.BARDZO_RZADKA, 3, 28, -2),
    SAMOGLOW(Island.ZATOKA, "Samogłów", Rarity.EPICKA, 180, 1_400, 6),
    BOJOWNIK(Island.ZATOKA, "Pawi Bojownik", Rarity.EPICKA, 0.3, 2, 8),
    RAFOGRZBIET(Island.ZATOKA, "Rafogrzbiet", Rarity.LEGENDARNA, 45, 380, 12),
    PERLOWYSMOK(Island.ZATOKA, "Perłowy Smok", Rarity.MITYCZNA, 120, 900, 9),

    KARMAZYN(Island.FIORD, "Karmazyn", Rarity.ZWYKLA, 0.4, 4.8, 9),
    TASZA(Island.FIORD, "Tasza", Rarity.ZWYKLA, 0.5, 5.5, 7),
    IGLA(Island.FIORD, "Lodowa Igła", Rarity.ZWYKLA, 0.05, 0.5, 13),
    SZPROTKA(Island.FIORD, "Szprotka w Szaliku", Rarity.ZWYKLA, 0.01, 0.09, 8),
    KOSTKA(Island.FIORD, "Rybka w Kostce Lodu", Rarity.ZWYKLA, 0.3, 2.4, 7),
    GOLEC(Island.FIORD, "Golec", Rarity.ZWYKLA, 0.8, 9, 10),
    SOPLOWKA(Island.FIORD, "Soplówka", Rarity.ZWYKLA, 0.3, 2.6, 9),
    SZKLANA(Island.FIORD, "Szklana Rybka", Rarity.ZWYKLA, 0.02, 0.2, 8),
    LYZWIARKA(Island.FIORD, "Rybka Łyżwiarka", Rarity.ZWYKLA, 0.2, 1.5, 8),
    LODOWKA(Island.FIORD, "Ryba Lodówka", Rarity.NIEZWYKLA, 8, 60, 7),
    ZEBACZ(Island.FIORD, "Zębacz", Rarity.NIEZWYKLA, 2, 20, 7),
    KRABSNIEZNY(Island.FIORD, "Krab Śnieżny", Rarity.NIEZWYKLA, 0.8, 6, -5),
    KALMAR(Island.FIORD, "Kalmar Mroźny", Rarity.NIEZWYKLA, 1, 8, 5),
    FUTRZAK(Island.FIORD, "Pstrąg Futrzany", Rarity.NIEZWYKLA, 1, 9, 9),
    BALWANEK(Island.FIORD, "Rybka Bałwanek", Rarity.NIEZWYKLA, 1.5, 12, 9),
    ANIOLEK(Island.FIORD, "Morski Aniołek", Rarity.RZADKA, 0.01, 0.06, 0),
    RENIFER(Island.FIORD, "Łosoś Renifer", Rarity.RZADKA, 3, 28, 11),
    SNIEZYNKA(Island.FIORD, "Śnieżynka", Rarity.RZADKA, 0.1, 0.8, 0, true),
    // Its head turns.
    PINGWIN(Island.FIORD, "Pingwin Gapowicz", Rarity.BARDZO_RZADKA, 4, 22, 0),
    LAMPION(Island.FIORD, "Zimowy Lampion", Rarity.BARDZO_RZADKA, 2, 16, 0),
    MAMUT(Island.FIORD, "Rybi Mamut", Rarity.EPICKA, 90, 700, 12),
    LODOLAMACZ(Island.FIORD, "Rekin Lodołamacz", Rarity.EPICKA, 150, 900, 13),
    KROLOWASNIEGU(Island.FIORD, "Królowa Śniegu", Rarity.LEGENDARNA, 12, 80, 9),
    RUMAK(Island.FIORD, "Zorzowy Rumak", Rarity.MITYCZNA, 140, 850, 9),

    WEGIELEK(Island.WULKAN, "Węgielek", Rarity.ZWYKLA, 0.2, 1.8, 7),
    PAPRYCZKA(Island.WULKAN, "Rybka Papryczka", Rarity.ZWYKLA, 0.05, 0.4, 9),
    ZAPALKA(Island.WULKAN, "Rybka Zapałka", Rarity.ZWYKLA, 0.02, 0.2, 14),
    GRZANKA(Island.WULKAN, "Rybka Grzanka", Rarity.ZWYKLA, 0.1, 0.8, 8),
    ISKIERKA(Island.WULKAN, "Iskierka", Rarity.ZWYKLA, 0.01, 0.08, 4),
    SWIECZKA(Island.WULKAN, "Rybka Świeczka", Rarity.ZWYKLA, 0.3, 2.2, 8),
    SMIERDZIUSZEK(Island.WULKAN, "Śmierdziuszek", Rarity.ZWYKLA, 0.4, 3, 8),
    PETARDA(Island.WULKAN, "Rybka Petarda", Rarity.ZWYKLA, 0.2, 1.6, 9),
    DYMEK(Island.WULKAN, "Dymek", Rarity.ZWYKLA, 0.01, 0.1, 7),
    SALAMANDRA(Island.WULKAN, "Ognista Salamandra", Rarity.NIEZWYKLA, 0.2, 1.8, 5, true),
    KOMINIARZ(Island.WULKAN, "Kominiarz", Rarity.NIEZWYKLA, 1, 8, 9),
    SZASZLYK(Island.WULKAN, "Rybi Szaszłyk", Rarity.NIEZWYKLA, 0.5, 4, 12),
    BAZALTOWIEC(Island.WULKAN, "Bazaltowiec", Rarity.NIEZWYKLA, 6, 48, 9),
    OBSYDIANEK(Island.WULKAN, "Obsydianowy Grot", Rarity.NIEZWYKLA, 2, 15, 9),
    // It looks around from under its pot.
    KOCIOLEK(Island.WULKAN, "Ślimak Kociołek", Rarity.NIEZWYKLA, 1.5, 12, -9),
    SKORPION(Island.WULKAN, "Skorpion Żarowy", Rarity.RZADKA, 0.6, 5, 7),
    SMOCZEK(Island.WULKAN, "Smoczek", Rarity.RZADKA, 4, 30, 7),
    NIETOPEREK(Island.WULKAN, "Rybonietoperz", Rarity.RZADKA, 0.5, 4, 6),
    KOMETA(Island.WULKAN, "Kometa", Rarity.BARDZO_RZADKA, 9, 70, 4),
    KOWAL(Island.WULKAN, "Krab Kowal", Rarity.BARDZO_RZADKA, 5, 40, -4),
    ZOLWWULKAN(Island.WULKAN, "Żółw Wulkan", Rarity.EPICKA, 80, 640, -9),
    SAMURAJ(Island.WULKAN, "Obsydianowy Samuraj", Rarity.EPICKA, 14, 95, 10),
    SMOKWAWELSKI(Island.WULKAN, "Smok Wawelski", Rarity.LEGENDARNA, 180, 1_200, 8),
    FENIKS(Island.WULKAN, "Ognisty Feniks", Rarity.MITYCZNA, 25, 160, 6),

    STARYBUT(Island.MIASTO, "Stary But", Rarity.ZWYKLA, 0.5, 3, 8),
    OSCIAK(Island.MIASTO, "Ościak", Rarity.ZWYKLA, 0.1, 1, 9),
    MONECIAK(Island.MIASTO, "Moneciak", Rarity.ZWYKLA, 0.05, 0.5, 9),
    KLUCZNIK(Island.MIASTO, "Klucznik", Rarity.ZWYKLA, 0.2, 1.5, 6),
    KRANIK(Island.MIASTO, "Kranik", Rarity.ZWYKLA, 0.6, 5, 9),
    SIEKIERNIK(Island.MIASTO, "Siekiernik", Rarity.ZWYKLA, 0.02, 0.15, 5),
    SMUTAS(Island.MIASTO, "Smutas", Rarity.ZWYKLA, 1, 9, 9),
    SWIETLIK(Island.MIASTO, "Świetlik Głębinowy", Rarity.ZWYKLA, 0.01, 0.08, 6),
    OGOREK(Island.MIASTO, "Ogórek Morski", Rarity.ZWYKLA, 0.2, 2, 9),
    POLYKACZ(Island.MIASTO, "Połykacz", Rarity.NIEZWYKLA, 0.5, 5, 8),
    ZMIJOWIEC(Island.MIASTO, "Żmijowiec", Rarity.NIEZWYKLA, 0.1, 1, 9),
    DUSZEK(Island.MIASTO, "Rybi Duszek", Rarity.NIEZWYKLA, 0.01, 0.1, 6),
    LODZIK(Island.MIASTO, "Łodzik", Rarity.NIEZWYKLA, 0.4, 3, -6),
    // Who lives in the jar turns around, the jar stands still.
    AMFORNIK(Island.MIASTO, "Amfornik", Rarity.NIEZWYKLA, 3, 25, 0),
    BUTELKOWIEC(Island.MIASTO, "List w Butelce", Rarity.NIEZWYKLA, 0.4, 2.5, 9),
    NUREK(Island.MIASTO, "Miedziany Nurek", Rarity.RZADKA, 12, 80, 9),
    GORGONA(Island.MIASTO, "Gorgona", Rarity.RZADKA, 2, 18, 0),
    NAKRECANA(Island.MIASTO, "Nakręcana Rybka", Rarity.RZADKA, 3, 20, 9),
    // It shows its tongue.
    MIMIK(Island.MIASTO, "Skrzynia Mimik", Rarity.BARDZO_RZADKA, 10, 90, -2),
    GLADIATOR(Island.MIASTO, "Homar Gladiator", Rarity.BARDZO_RZADKA, 6, 45, 5),
    // The ship in its arms rocks.
    KRAKENEK(Island.MIASTO, "Mały Kraken", Rarity.EPICKA, 20, 180, 0),
    KAPITAN(Island.MIASTO, "Kapitan Widmo", Rarity.EPICKA, 30, 240, 9),
    POSEJDON(Island.MIASTO, "Król Posejdon", Rarity.LEGENDARNA, 200, 1_600, 10),
    ATLANTYDA(Island.MIASTO, "Ostatnia Atlantyda", Rarity.MITYCZNA, 900, 6_000, 12),

    SZTABKA(Occasion.LAWICA, "Rybka Sztabka", Rarity.RZADKA, 2, 12, 8),
    PIRAT(Occasion.GALEON, "Rybka Pirat", Rarity.RZADKA, 0.8, 7, 9),
    KOSMONAUTA(Occasion.GWIAZDY, "Rybka Kosmonauta", Rarity.RZADKA, 0.5, 4.5, 9),
    BACZEK(Occasion.WIR, "Rybka Bączek", Rarity.RZADKA, 0.2, 1.8, 0),
    SKARBONKA(Occasion.LAWICA, "Rybka Skarbonka", Rarity.EPICKA, 1, 8, 7),
    ARMATA(Occasion.GALEON, "Krab Armata", Rarity.EPICKA, 4, 35, -6),
    UFO(Occasion.GWIAZDY, "Meduza UFO", Rarity.EPICKA, 3, 40, 0),
    CYKLON(Occasion.WIR, "Konik Cyklon", Rarity.EPICKA, 2, 18, 0),
    MIDAS(Occasion.LAWICA, "Złoty Midas", Rarity.LEGENDARNA, 15, 90, 8),
    KORSARZ(Occasion.GALEON, "Rekin Korsarz", Rarity.LEGENDARNA, 60, 420, 11),
    KSIEZYC(Occasion.GWIAZDY, "Księżycowy Wieloryb", Rarity.LEGENDARNA, 500, 4_000, 9),
    CHARYBDA(Occasion.WIR, "Mała Charybda", Rarity.LEGENDARNA, 300, 2_400, 0),

    // One in the waters of every island, and the last one swims everywhere.
    PASZCZA(Island.PORT, "Pancerna Paszcza", Rarity.PRADAWNA, 300, 1_100, 8),
    PLEZJOZAUR(Island.ZATOKA, "Plezjozaur", Rarity.PRADAWNA, 450, 1_600, -3),
    TRYLOBIT(Island.FIORD, "Lodowy Trylobit", Rarity.PRADAWNA, 1, 9, 5, true),
    ICHTIOZAUR(Island.WULKAN, "Ognisty Ichtiozaur", Rarity.PRADAWNA, 150, 950, 9),
    AMONIT(Island.MIASTO, "Król Amonit", Rarity.PRADAWNA, 40, 300, -4),
    KACZKA("Gumowa Kaczka", Rarity.SEKRETNA, 0.05, 0.4, -5);

    /** Where it lives; null for a guest and for the one that lives everywhere. */
    final Island island;

    /** What it comes with; null for a fish that always lives here. */
    final Occasion occasion;

    final String label;
    final Rarity rarity;
    final double lightest;

    /** The heaviest one that anybody expects; {@link Weight} knows heavier ones. */
    final double heaviest;

    /**
     * Where the part that wags is joined to the body: pixels of the model behind its middle. It is the tail of a fish,
     * but the claws of a crab or the arms of an octopus.
     */
    final int tail;

    /** A flat fish is shown from above, all others from the side. */
    final boolean flat;

    Species(Island island, String label, Rarity rarity, double lightest, double heaviest, int tail) {
        this(island, label, rarity, lightest, heaviest, tail, false);
    }

    Species(Island island, String label, Rarity rarity, double lightest, double heaviest, int tail, boolean flat) {
        this(island, null, label, rarity, lightest, heaviest, tail, flat);
    }

    Species(String label, Rarity rarity, double lightest, double heaviest, int tail) {
        this(null, null, label, rarity, lightest, heaviest, tail, false);
    }

    Species(Occasion occasion, String label, Rarity rarity, double lightest, double heaviest, int tail) {
        this(null, occasion, label, rarity, lightest, heaviest, tail, false);
    }

    Species(
            Island island,
            Occasion occasion,
            String label,
            Rarity rarity,
            double lightest,
            double heaviest,
            int tail,
            boolean flat) {
        this.island = island;
        this.occasion = occasion;
        this.label = label;
        this.rarity = rarity;
        this.lightest = lightest;
        this.heaviest = heaviest;
        this.tail = tail;
        this.flat = flat;
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The kind with this id, or empty for one the game does not know any more. */
    static Optional<Species> of(String id) {
        return Arrays.stream(values()).filter(fish -> fish.id().equals(id)).findFirst();
    }

    /** The name of a caught fish; there is one also for a kind the game does not know any more. */
    static String label(String id) {
        return of(id).map(fish -> fish.label).orElse("Dawna ryba");
    }

    /** What is joined to it turns round and round instead of wagging. */
    boolean spins() {
        return this == UFO || this == BACZEK || this == CYKLON || this == CHARYBDA;
    }

    /** One of the oldest and rarest kinds: they have a page of their own and never a mutation. */
    boolean alone() {
        return rarity.compareTo(Rarity.PRADAWNA) >= 0;
    }

    Page page() {
        return alone() ? Page.PRADAWNE : island == null ? Page.GOSCIE : Page.of(island);
    }

    /** The guests of an event, from the commonest to the rarest. */
    static List<Species> of(Occasion occasion) {
        return Arrays.stream(values()).filter(fish -> fish.occasion == occasion).toList();
    }

    /** The fish on a page of the album, from the commonest to the rarest. */
    static List<Species> of(Page page) {
        return Arrays.stream(values()).filter(fish -> fish.page() == page).toList();
    }

    /** The fish of one rarity that live around an island; the rarest of all lives around every one. */
    static List<Species> of(Island island, Rarity rarity) {
        return Arrays.stream(values())
                .filter(fish -> fish.rarity == rarity && (fish.island == island || rarity == Rarity.SEKRETNA))
                .toList();
    }

    /** The page of an island, from the commonest fish to the rarest. */
    static List<Species> of(Island island) {
        return of(Page.of(island));
    }
}
