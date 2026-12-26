package pl.mchosting.server.lowisko;

/** What makes a rod special besides its four traits. Every rod has at most one, and players read these words. */
enum Power {
    BRAK("", ""),
    SWIATLO("Światło latarni", "Ryba mruga dużo wcześniej, zanim skoczy."),
    KONICZYNA("Czterolistna koniczyna", "Co siódma ryba jest co najmniej rzadka."),
    KORAL("Koralowy blask", "Mutacje trafiają się dwa razy częściej."),
    DWA_HACZYKI("Dwa haczyki", "Co piąte branie wyciąga dwie ryby naraz."),
    PERLA("Perła", "Idealny hol daje perłę, za którą rybak dobrze płaci."),
    MROZ("Mroźny dotyk", "Co kilka sekund zamraża rybę na pasku."),
    HARPUN("Wielorybnik", "Wielkie ryby męczą się dużo szybciej."),
    MAGNES("Magnes", "Czasem zamiast ryby wyciąga skrzynię ze skarbem."),
    ZAR("Żar magmy", "Ryby wychodzą usmażone i są warte więcej."),
    OBSYDIAN("Obsydianowa żyłka", "Raz w każdym holu ryba nie może się zerwać."),
    BURZA("Burza", "Trzy idealne hole z rzędu przywołują piorun i coś rzadkiego."),
    DUCHY("Łowca duchów", "Widmowe ryby trafiają się dziesięć razy częściej."),
    SPIEW("Śpiew syreny", "Po złowionej rybie następna bierze dwa razy szybciej."),
    TROJZAB("Trójząb króla", "Idealny hol liczy się podwójnie."),
    TYTAN("Siła tytana", "Żadna ryba nie jest za ciężka."),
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
