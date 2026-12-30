package pl.mchosting.server.lowisko;

/** What makes a rod special besides its four traits. Every rod has at most one, and players read these words. */
enum Power {
    BRAK("", ""),
    SWIATLO("Światło latarni", "Ryba mruga dużo wcześniej, zanim skoczy."),
    KONICZYNA("Czterolistna koniczyna", "Co siódma ryba jest co najmniej rzadka."),
    KORAL("Koralowy blask", "Mutacje trafiają się dwa razy częściej."),
    DWA_HACZYKI("Dwa haczyki", "Co trzecie branie wyciąga dwie ryby naraz."),
    PERLA("Perła", "Każdy idealny hol daje perłę wartą dodatkowe muszelki."),
    MROZ("Mroźny dotyk", "Co 4 sekundy zamraża rybę. Lodowe ryby biorą 4 razy częściej."),
    HARPUN("Wielorybnik", "Wielkie ryby męczą się półtora raza szybciej, a ciężkie ryby biorą częściej."),
    MAGNES("Magnes", "Co ósme branie to skrzynia pełna muszelek."),
    ZAR("Żar magmy", "Ryby wychodzą usmażone: od razu dostajesz 40% ich ceny więcej."),
    OBSYDIAN("Obsydianowa żyłka", "Raz w holu ratuje rybę. Za rzadkie i lepsze dostajesz 60% więcej."),
    BURZA("Burza", "Rośnie z rybami, po idealnym holu 3 razy szybciej. Pełna woła epicką rybę."),
    DUCHY("Łowca duchów", "Widmowe ryby trafiają się ponad trzydzieści razy częściej."),
    SPIEW("Śpiew syreny", "Po rybie następna bierze dwa razy szybciej. Co drugie branie to dwie ryby."),
    TROJZAB("Trójząb króla", "Za rybę dostajesz półtorej ceny, a po idealnym holu dwie."),
    TYTAN("Siła tytana", "Żadna ryba nie jest za ciężka, a biorą same większe."),
    GLEBIA("Gniew głębin", "Co trzecia ryba jest co najmniej epicka."),
    TECZA("Tęcza", "Co trzecia ryba ma mutację.");

    /** Its name, empty for a rod without a power. */
    final String label;

    /** What it does, for the shop and the rod in the hand. */
    final String words;

    Power(String label, String words) {
        this.label = label;
        this.words = words;
    }
}
