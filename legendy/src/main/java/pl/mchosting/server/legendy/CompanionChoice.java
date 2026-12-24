package pl.mchosting.server.legendy;

import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.UnaryOperator;
import pl.mchosting.server.legendy.CompanionSettings.Around;
import pl.mchosting.server.legendy.CompanionSettings.Bulk;
import pl.mchosting.server.legendy.CompanionSettings.Own;
import pl.mchosting.server.legendy.vfx.Quality;

/**
 * The buttons of the window "Ustawienia kompanów", in the order and at the places of
 * {@code resourcepack/legendy_gui_companions.py}. Pure.
 */
enum CompanionChoice {
    SMALL(
            0,
            0,
            3,
            "Małe",
            of(Bulk.SMALL),
            s -> s.with(Bulk.SMALL),
            "Twoi kompani są o jedną czwartą mniejsi.",
            "Taką wielkość widzą też inni gracze."),
    USUAL(
            0,
            3,
            3,
            "Standardowe",
            of(Bulk.USUAL),
            s -> s.with(Bulk.USUAL),
            "Pełna wielkość na placu, w walce największe",
            "postacie są trochę mniejsze."),
    LARGE(
            0,
            6,
            3,
            "Duże",
            of(Bulk.LARGE),
            s -> s.with(Bulk.LARGE),
            "Twoi kompani są trochę więksi.",
            "Będą zasłaniać więcej."),
    DYNAMIC(
            1,
            0,
            2,
            "Dynamiczni",
            of(Own.DYNAMIC),
            s -> s.with(Own.DYNAMIC),
            "Widzisz ich cały czas, a gdy wchodzą",
            "w kadr, robią się półprzezroczyści."),
    SOLID(
            1,
            2,
            2,
            "Zawsze pełni",
            of(Own.SOLID),
            s -> s.with(Own.SOLID),
            "Nigdy nie robią się przezroczyści,",
            "nawet gdy zasłaniają wroga."),
    CASTING(
            1,
            4,
            3,
            "Tylko przy umiejętnościach",
            of(Own.CASTING),
            s -> s.with(Own.CASTING),
            "Pokazują się, gdy używają umiejętności.",
            "Zwykłe ciosy zadają tak samo, tylko ich nie widać."),
    NEVER(
            1,
            7,
            2,
            "Ukryci",
            of(Own.NEVER),
            s -> s.with(Own.NEVER),
            "Nie widzisz ich wcale.",
            "Walczą tak samo i zadają te same obrażenia."),
    EVERYBODY(
            2,
            0,
            3,
            "Z kompanami",
            of(Around.ALL),
            s -> s.with(Around.ALL),
            "Widzisz gracza, z którym grasz, i jego kompanów.",
            "Tych bardzo daleko gra sama nie pokazuje."),
    PLAYERS(
            2,
            3,
            3,
            "Sami gracze",
            of(Around.PLAYERS),
            s -> s.with(Around.PLAYERS),
            "Widzisz gracza, z którym grasz, ale nie jego",
            "kompanów ani ich efekty."),
    NOBODY(
            2,
            6,
            3,
            "Ukryci",
            of(Around.NOBODY),
            s -> s.with(Around.NOBODY),
            "Nie widzisz gracza, z którym grasz, ani jego",
            "kompanów i efektów. Pokaże się, gdy trzeba go ratować."),
    LOW(
            3,
            0,
            3,
            "Niskie",
            of(Quality.LOW),
            s -> s.with(Quality.LOW),
            "Najmniej ozdób i cząsteczek z kompanów.",
            "Najlepsze na słabszy telefon lub komputer."),
    MIDDLE(
            3,
            3,
            3,
            "Średnie",
            of(Quality.HIGH),
            s -> s.with(Quality.HIGH),
            "Zwykła ilość efektów.",
            "Efekty broni zmienisz osobno: okno Broń, zębatka."),
    HIGH(
            3,
            6,
            3,
            "Wysokie",
            of(Quality.ULTRA),
            s -> s.with(Quality.ULTRA),
            "Wszystkie ozdoby i najwięcej cząsteczek.",
            "Efekty broni zmienisz osobno: okno Broń, zębatka."),
    OUTLINE(
            4,
            0,
            2,
            "Obrys Shiny",
            (s, q) -> s.outline(),
            s -> s.outline(!s.outline()),
            "Świecąca obwódka ulepszonych kompanów.",
            "Tak samo widzą ich inni gracze."),
    IDLE(
            4,
            2,
            2,
            "Animacje bezczynności",
            (s, q) -> s.idle(),
            s -> s.idle(!s.idle()),
            "Gdy stoisz, kompani siadają, przeciągają się",
            "i rozglądają, każdy po swojemu."),
    GENTLE(
            4,
            5,
            2,
            "Mniej efektów u bossa",
            (s, q) -> s.gentle(),
            s -> s.gentle(!s.gentle()),
            "W walce z bossem efekty kompanów są o stopień",
            "niższe, żeby było widać jego ciosy."),
    CAMERA(
            4,
            7,
            2,
            "Ochrona kamery",
            (s, q) -> s.camera(),
            s -> s.camera(!s.camera()),
            "Kompan, który wchodzi Ci w kamerę, znika",
            "albo robi się półprzezroczysty.");
    private final int row, column, columns;
    /** The name of the button and what it does. */
    final String label;

    final List<String> says;
    private final BiPredicate<CompanionSettings, Quality> on;
    private final UnaryOperator<CompanionSettings> press;

    CompanionChoice(
            int row,
            int column,
            int columns,
            String label,
            BiPredicate<CompanionSettings, Quality> on,
            UnaryOperator<CompanionSettings> press,
            String... says) {
        this.row = row;
        this.column = column;
        this.columns = columns;
        this.label = label;
        this.on = on;
        this.press = press;
        this.says = List.of(says);
    }

    private static BiPredicate<CompanionSettings, Quality> of(Bulk bulk) {
        return (s, q) -> s.bulk() == bulk;
    }

    private static BiPredicate<CompanionSettings, Quality> of(Own own) {
        return (s, q) -> s.own() == own;
    }

    private static BiPredicate<CompanionSettings, Quality> of(Around around) {
        return (s, q) -> s.around() == around;
    }

    private static BiPredicate<CompanionSettings, Quality> of(Quality level) {
        return (s, q) -> s.effects(q, false).tier() == level.tier();
    }

    /** Its slots, from the left. */
    int[] slots() {
        return java.util.stream.IntStream.range(0, columns)
                .map(i -> row * 9 + column + i)
                .toArray();
    }

    /** Its picture in the window: how wide it is and where it begins, in GUI pixels. */
    int width() {
        return columns * 18 - 2;
    }

    int left() {
        return 8 + column * 18;
    }

    /** Whether it is one of the switches of the last row, that go on and off, and not a choice between several. */
    boolean switches() {
        return row == 4;
    }

    /**
     * Whether it is what the player chose.
     *
     * @param usual how much the player sees of all effects that are not of companions
     */
    boolean on(CompanionSettings settings, Quality usual) {
        return on.test(settings, usual);
    }

    /** The settings after a click on it. */
    CompanionSettings press(CompanionSettings settings) {
        return press.apply(settings);
    }
}
