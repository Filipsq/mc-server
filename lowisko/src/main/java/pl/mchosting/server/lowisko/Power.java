package pl.mchosting.server.lowisko;

/** What makes a rod special besides its four traits. Every rod has at most one, and players read these words. */
enum Power {
    BRAK("", ""),
    SWIATLO("Światło latarni", "Ryba mruga dużo wcześniej, zanim skoczy."),
    KONICZYNA("Czterolistna koniczyna", "Co siódma ryba jest co najmniej rzadka."),
    KORAL("Koralowy blask", "Mutacje trafiają się dwa razy częściej."),
    DWA_HACZYKI("Dwa haczyki", "Co trzecie branie wyciąga dwie ryby naraz."),
    PERLA("Perła", "Każdy idealny hol daje perłę wartą dodatkowe muszelki."),
    MROZ("Mroźny dotyk", "Co cztery sekundy zamraża rybę na pasku, a lodowe ryby biorą cztery razy częściej."),
    HARPUN("Wielorybnik", "Wielkie ryby męczą się półtora raza szybciej, a ciężkie ryby biorą częściej."),
    MAGNES("Magnes", "Co ósme branie to skrzynia pełna muszelek."),
    ZAR("Żar magmy", "Ryby wychodzą usmażone: od razu dostajesz 40% ich ceny więcej."),
    OBSYDIAN(
            "Obsydianowa żyłka",
            "Raz w każdym holu ratuje rybę, która się zrywa. Za rzadkie i lepsze ryby dostajesz 60% więcej."),
    BURZA("Burza", "Burza rośnie z każdą rybą, a z idealnym holem trzy razy szybciej. Pełna przywołuje epicką rybę."),
    DUCHY("Łowca duchów", "Widmowe ryby trafiają się ponad trzydzieści razy częściej."),
    SPIEW(
            "Śpiew syreny",
            "Po złowionej rybie następna bierze dwa razy szybciej, a co drugie branie to dwie ryby naraz."),
    TROJZAB("Trójząb króla", "Za każdą rybę dostajesz połowę ceny więcej, a po idealnym holu drugie tyle."),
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
