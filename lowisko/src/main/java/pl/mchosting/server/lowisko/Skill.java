package pl.mchosting.server.lowisko;

import java.util.Locale;
import java.util.Optional;

/**
 * What an angler can learn in the tree of skills, see {@link Skills}. On every {@link Branch} grow four of them, one after
 * the other, and the crown of the tree is one more. Players read these words.
 */
enum Skill {
    CHWYT(Branch.SILA, "Pewny chwyt", "Twoje pole na pasku holu jest szersze.", "+%d%% szerokości", 5, 10, 15),
    ZYLKA(Branch.SILA, "Mocna żyłka", "Gdy ryba ucieknie z pola, tracisz mniej.", "straty mniejsze o %d%%", 12, 24, 36),
    SZARPNIECIE(
            Branch.SILA,
            "Szarpnięcie",
            "Raz w holu kliknij prawym, gdy ryba jest w polu, a pasek skoczy do przodu.",
            "skok o %d%% paska",
            12,
            20),
    ZACIECIE(
            Branch.SILA,
            "Błyskawiczne zacięcie",
            "Kliknij w ułamku sekundy, gdy spławik zniknie: zwykła, niezwykła i rzadka ryba wyskoczy od razu, bez holu."),

    ZANETA(Branch.SZCZESCIE, "Dobra zanęta", "Na każdą rybę czekasz krócej.", "o %d%% krócej", 6, 12, 18),
    HACZYK(Branch.SZCZESCIE, "Szczęśliwy haczyk", "Rzadkie ryby biorą częściej.", "+%d%% szczęścia", 5, 10, 15),
    OKO(
            Branch.SZCZESCIE,
            "Bystre oko",
            "Wykrzyknik przy braniu ma kolor ryby. Od razu widzisz, czy bierze coś rzadkiego."),
    LAWICA(Branch.SZCZESCIE, "Ławica", "Po idealnym holu czasem przypływa ławica: pięć następnych ryb bierze od razu."),

    WIATR(Branch.ZEGLUGA, "Wiatr w plecy", "Każda Twoja łódka płynie szybciej.", "+%d%% prędkości", 5, 10, 15),
    LUNETA(
            Branch.ZEGLUGA,
            "Luneta",
            "Widzisz dalej i odsłaniasz na mapie większy kawałek morza.",
            "+%d do zasięgu",
            16,
            32),
    ZRYW(
            Branch.ZEGLUGA,
            "Zryw",
            "Na łódce naciśnij spację, a popłynie dużo szybciej. Potem musi chwilę odpocząć.",
            "pęd przez %d s",
            3,
            5),
    ROG(
            Branch.ZEGLUGA,
            "Róg mórz",
            "Zadmij w róg, a wielka ryba z tych wód przypłynie do Twojej łódki. Raz na 10 minut."),

    TARGOWANIE(Branch.HANDEL, "Targowanie", "Rybak płaci Ci więcej za każdą rybę.", "+%d%% muszelek", 3, 6, 9),
    SKARBY(
            Branch.HANDEL,
            "Skarby z dna",
            "Zamiast ryby wędka wyciąga czasem skrzynię pełną muszelek.",
            "co %d. branie",
            80,
            50),
    MEWA(
            Branch.HANDEL,
            "Mewa zwiadowca",
            "Na łódce strzałka pokazuje, gdzie krążą ptaki. Pod nimi ryby biorą szybciej i lepiej."),
    RYBKA(Branch.HANDEL, "Złota Rybka", "Co setna ryba to Złota Rybka. Spełni jedno z trzech życzeń."),

    KORONA("Mały Lewiatan", "Umiesz wszystko! Obok Twojej łódki pływa Twój własny mały Lewiatan.");

    /** Empty for the crown. */
    final Optional<Branch> branch;

    final String label;
    final String words;

    private final String effect;
    private final int[] values;

    /** A skill with levels; {@code effect} says what one of them does, with a place for its number. */
    Skill(Branch branch, String label, String words, String effect, int... values) {
        this(Optional.of(branch), label, words, effect, values);
    }

    Skill(Branch branch, String label, String words) {
        this(Optional.of(branch), label, words, "", 1);
    }

    Skill(String label, String words) {
        this(Optional.empty(), label, words, "", 1);
    }

    Skill(Optional<Branch> branch, String label, String words, String effect, int... values) {
        this.branch = branch;
        this.label = label;
        this.words = words;
        this.effect = effect;
        this.values = values;
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The highest level; everybody starts with 0. */
    int most() {
        return values.length;
    }

    /** The number behind a level: percent, blocks or seconds; 0 for level 0. */
    int value(int level) {
        return level == 0 ? 0 : values[level - 1];
    }

    /** What a level does, in a few words; empty for a skill that is there or not. */
    String effect(int level) {
        return effect.isEmpty() ? "" : String.format(Locale.ROOT, effect, value(level));
    }

    /** Whether this is the last skill of its branch or the crown. */
    boolean top() {
        return branch.map(bough -> bough.skills().getLast() == this).orElse(true);
    }
}
