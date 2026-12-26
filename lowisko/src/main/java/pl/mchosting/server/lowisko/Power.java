package pl.mchosting.server.lowisko;

/** What makes a rod special besides its four traits. Every rod has at most one, and players read these words. */
enum Power {
    BRAK("", ""),
    SWIATLO("Światło latarni", "Ryba mruga dużo wcześniej, zanim skoczy."),
    KONICZYNA("Czterolistna koniczyna", "Co siódma ryba jest co najmniej rzadka."),
    KORAL("Koralowy blask", "Mutacje trafiają się dwa razy częściej."),
    DWA_HACZYKI("Dwa haczyki", "Co piąte branie wyciąga dwie ryby naraz."),
    PERLA("Perła", "Każdy idealny hol daje perłę wartą dodatkowe muszelki."),
    MROZ("Mroźny dotyk", "Co cztery sekundy zamraża rybę na pasku."),
    HARPUN("Wielorybnik", "Wielkie ryby męczą się półtora raza szybciej."),
    MAGNES("Magnes", "Co ósme branie to skrzynia pełna muszelek."),
    ZAR("Żar magmy", "Ryby wychodzą usmażone: od razu dostajesz 40% ich ceny więcej."),
    OBSYDIAN("Obsydianowa żyłka", "Raz w każdym holu ratuje rybę, która już się zrywa."),
    BURZA("Burza", "Trzy idealne hole z rzędu przywołują piorun i epicką rybę."),
    DUCHY("Łowca duchów", "Widmowe ryby trafiają się dwadzieścia razy częściej."),
    SPIEW("Śpiew syreny", "Po złowionej rybie następna bierze dwa razy szybciej."),
    TROJZAB("Trójząb króla", "Za rybę z idealnego holu dostajesz podwójną zapłatę."),
    TYTAN("Siła tytana", "Żadna ryba nie jest za ciężka, a biorą same większe."),
    GLEBIA("Gniew głębin", "Co dziesiąta ryba jest co najmniej epicka."),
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
