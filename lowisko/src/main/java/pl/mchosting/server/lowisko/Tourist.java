package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.Locale;

/**
 * Who comes to the settlements on holiday to look at the fish. Their clothes and what they carry are made by
 * {@code resourcepack/lowisko_tourists.py}. What they say is about fish; {@code <ryba>} is the best one in the aquarium.
 */
enum Tourist {
    DAMA(
            "turysta_kapelusz",
            "",
            List.of("Cudowne! Po prostu cudowne!", "<ryba>! I to na żywo!", "Kapelusz mi spadnie z wrażenia."),
            List.of("Szukam najładniejszego akwarium.", "Pięknie tu. I te portale!")),
    TATA(
            "",
            "turysta_aparat",
            List.of("Uśmiech! Nie, nie Wy. Ryba.", "To już trzysetne zdjęcie. Tej jednej.", "<ryba>! Mam to w kadrze!"),
            List.of("Dzieci, zostajemy razem!", "Gdzie tu kupię magnes na lodówkę?")),
    BABCIA(
            "",
            "",
            List.of(
                    "Za moich czasów rybki były mniejsze.",
                    "Ta mała jest za chuda. Kto je karmi?",
                    "<ryba>? Pierwszy raz widzę."),
            List.of("Jeszcze jeden domek i na herbatkę.", "Nogi bolą, ale warto było.")),
    DZIADEK(
            "",
            "",
            List.of(
                    "Złowiłem kiedyś taką. No, prawie.",
                    "<ryba>... Na co to bierze?",
                    "Cisza, spokój, bąbelki. Tu zostaję."),
            List.of("Mówiłem, że zdążymy przed obiadem.", "Był tu gdzieś taki ładny domek...")),
    CHLOPIEC(
            "",
            "turysta_balon",
            List.of("Mamo, ona na mnie patrzy!", "Jak dorosnę, też będę mieć taką!", "<ryba>! <ryba>! Łaaał!"),
            List.of("Umiem już pływać! Prawie.", "Mam balon!")),
    DZIEWCZYNKA(
            "",
            "turysta_lody",
            List.of("Ta w środku do mnie mrugnęła.", "Czy ryby lubią lody?", "Dam jej na imię Kluska."),
            List.of("To już trzecie lody. Ćśś.", "Najpierw rybki, potem fontanna!")),
    NUREK(
            "",
            "",
            List.of(
                    "Z tej strony szyby jest jakoś sucho.",
                    "Znam tę rybę. Machamy sobie pod wodą.",
                    "<ryba>! Widać lepiej niż na dnie."),
            List.of("Chlup, chlup. Nie zwracajcie uwagi.", "Płetwy zostały na pomoście.")),
    PIRAT(
            "",
            "",
            List.of("Arrr! Prawdziwy skarb!", "Tylko patrzę. Naprawdę.", "<ryba>! To więcej warte niż moja skrzynia!"),
            List.of("Na urlopie nie rabuję. Słowo pirata.", "Statek zaparkowany, bilet kupiony. Arrr!")),
    PLECAK(
            "",
            "",
            List.of("Dla takiego widoku warto było tu dopłynąć.", "Zapisuję w notesie: <ryba>.", "Ale tu kolorowo!"),
            List.of("Piąta wyspa dzisiaj, a ja dalej idę.", "W plecaku mam same kanapki.")),
    ELEGANT(
            "turysta_panama",
            "",
            List.of("Wyborne. Po prostu wyborne.", "<ryba>. Co za elegancja ruchów.", "Bilet wart każdej muszelki."),
            List.of("Przyjechałem tylko na chwilę. Tydzień temu.", "Czy tu podają lemoniadę?")),
    SURFER(
            "",
            "",
            List.of("Ale fala kolorów!", "Rybki mają tu lepiej niż ja.", "<ryba>, czysty luz!"),
            List.of("Fale słabe, ale rybki super.", "Luzik. Mamy cały dzień.")),
    MARYNARZ(
            "",
            "",
            List.of(
                    "Sto rejsów, a takiej nie widziałem.",
                    "<ryba>! Melduję: pływa jak w bajce!",
                    "Pół floty by tu przypłynęło popatrzeć."),
            List.of("Mam przepustkę do wieczora.", "Ląd się dziwnie nie kołysze."));

    /** What they wear on the head and hold in the hand, as names of models; empty for nothing. */
    final String hat;

    final String hand;

    /** What they say before an aquarium, and what they say anywhere else. */
    final List<String> wonders;

    final List<String> chats;

    Tourist(String hat, String hand, List<String> wonders, List<String> chats) {
        this.hat = hat;
        this.hand = hand;
        this.wonders = wonders;
        this.chats = chats;
    }

    /** The picture of the clothes under textures/, without its ending. */
    String skin() {
        return "entity/lowisko/turysta_" + name().toLowerCase(Locale.ROOT);
    }

    boolean child() {
        return this == CHLOPIEC || this == DZIEWCZYNKA;
    }

    /** How large they are; a player is 1. */
    double size() {
        return child() ? 0.62 : 1;
    }

    /** How high above their feet there is room for words: over the hat, and over a balloon. */
    double top() {
        return this == CHLOPIEC ? 2 : 1.95 * size();
    }
}
