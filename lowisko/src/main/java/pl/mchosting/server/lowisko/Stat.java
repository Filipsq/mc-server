package pl.mchosting.server.lowisko;

import java.util.Locale;

/** What a {@link Trophy} on the boat, an {@link Animal} on board or the {@link Crew} makes better, see {@link Gains}. Players read these words. */
enum Stat {
    PREDKOSC("Prędkość łódki", "Prędkość", "Twoja łódka płynie szybciej."),
    ZWROTNOSC("Skręcanie", "Skręcanie", "Łódka szybciej skręca."),
    MIEJSCE("Miejsce w łódce", "Miejsce na ryby", "W łódce mieści się więcej ryb."),
    BRANIE("Szybsze branie", "Szybsze branie", "Na każdą rybę czekasz krócej."),
    SZCZESCIE("Szczęście", "Szczęście", "Rzadkie ryby biorą częściej."),
    /** For everybody aboard, crew or not. */
    ZALOGA(
            "Szczęście za osobę",
            "Szczęście załogi",
            "Im więcej osób w Twojej łódce, tym więcej szczęścia dla wszystkich."),
    ODMIANY("Mutacje", "Mutacje", "Częściej biorą ryby błyszczące, lodowe, złote i widmowe."),
    WAGA("Duże ryby", "Duże ryby", "Częściej biorą naprawdę wielkie sztuki."),
    PARY("Dwie ryby naraz", "Dwie ryby naraz", "Tyle brań na sto daje od razu dwie ryby."),
    /** Counted in tenths of a percent. */
    SKRZYNIE("Skrzynie z dna", "Skrzynie z dna", "Tyle brań na sto wyciąga z dna skrzynię muszelek."),
    CENA("Cena ryb", "Cena ryb", "Rybak płaci Ci więcej za każdą rybę."),
    DOSWIADCZENIE("Doświadczenie", "Doświadczenie", "Szybciej zdobywasz poziomy."),
    /** Not in percent: see {@link Might}. */
    SILA("Siła", "Siła", "Z większą Siłą utrzymasz większe i rzadsze ryby."),
    ZYLKA("Mocna żyłka", "Mocna żyłka", "Gdy ryba ucieknie z pola, tracisz mniej.");

    final String label;

    /** Its name where there is little room. */
    final String brief;

    final String words;

    Stat(String label, String brief, String words) {
        this.label = label;
        this.brief = brief;
        this.words = words;
    }

    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** "+10%", for chests "+0,7%", for the strength "+6". */
    String shown(int value) {
        if (this == SILA) {
            return "+" + value;
        }
        return this == SKRZYNIE && value % 10 != 0
                ? "+" + value / 10 + "," + value % 10 + "%"
                : "+" + (this == SKRZYNIE ? value / 10 : value) + "%";
    }

    /** All of it: "+10%", but the strength of an angler is "36" and not "+36". */
    String total(int value) {
        return this == SILA ? String.valueOf(value) : shown(value);
    }

    /** "Prędkość łódki +10%". */
    String line(int value) {
        return label + " " + shown(value);
    }

    /** "Prędkość +10%", where there is little room. */
    String briefly(int value) {
        return brief + " " + shown(value);
    }
}
