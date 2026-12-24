package pl.mchosting.server.legendy;

/**
 * Everything the bar of the tutorial can say: one short sentence about what to do right now. Pure, so that a test can
 * measure every sentence.
 */
enum TutorialCue {
    WALK("Idź złotą ścieżką do Wylęgarni"),
    EGG("Kliknij pierwsze jajko, to pod strzałką"),
    EGG_LIST("Wybierz pierwsze jajko"),
    EGG_OPEN("Otwórz jajko, jest za darmo"),
    EGG_BUSY("Zobacz, kto się wykluje"),
    BOOK("Idź ścieżką i kliknij księgę"),
    HELPERS("Kliknij Pomocnicy"),
    EQUIP("Kliknij Weź do drużyny, a pójdzie z Tobą"),
    ADD("Kliknij Dodaj, żeby wziąć nową postać"),
    PICK("Kliknij nową postać"),
    DUMMY("Idź ścieżką do manekina"),
    WEAPON("Weź broń do ręki: klawisz 1"),
    HIT("Uderz manekina: lewy przycisk myszy"),
    DODGE("Teraz unik: klawisz Q albo szybko 2× A, S lub D"),
    MENU("Weź gwiazdę (klawisz 7) i kliknij prawym"),
    MAP("Kliknij Mapę lochów"),
    ENTER("Kliknij Wejdź"),
    ENTRY("Wejdź w portal"),
    WAVES("Pokonaj wszystkie potwory: lewy przycisk myszy"),
    HELPER("Wezwij pomocnika: klawisz 2, potem prawy przycisk"),
    WAY("Wybierz drogę: wejdź w jeden z portali"),
    TREASURE("Podejdź do skrzyni"),
    REST("Stań przy jednej z trzech rzeczy"),
    LORD("Wejdź w portal do bossa"),
    BOSS("Pokonaj bossa. Uciekaj z czerwonych pól"),
    VICTORY("Boss pokonany! Wracasz na plac"),
    ANVIL("Idź ścieżką i kliknij kowadło"),
    FORGE("Ulepsz broń, pierwszy raz za darmo"),
    WON("Brawo, umiesz już wszystko!");

    /** Widest sentence the bar has room for, in pixels of the game's font. */
    static final int WIDEST = 280;

    final String words;

    TutorialCue(String words) {
        this.words = words;
    }
}
