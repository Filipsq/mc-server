package pl.mchosting.server.lowisko;

/** What only one boat can do, so that every boat is a reason to sail differently. Players read these words. */
enum Trait {
    BRAK("", ""),
    START("Szybki start", "Rusza od razu pełną parą i staje w miejscu."),
    SKOK("Skok przez falę", "Naciśnij spację, a skuter wyskoczy nad wodę."),
    TURBO("Turbo", "Płyń prosto i o nic nie zahacz, a włączy się turbo."),
    WIOSLARZE("Wioślarze", "Każda osoba na pokładzie dodaje prędkości."),
    SIEC("Sieć za burtą", "W czasie rejsu sieć sama łapie małe ryby."),
    NUREK("Zanurzenie", "Naciśnij spację, a zejdziesz pod wodę popatrzeć na wielkie ryby."),
    SALWA("Salwa z armat", "Naciśnij spację, a armaty wystrzelą fajerwerki.");

    final String label;
    final String words;

    Trait(String label, String words) {
        this.label = label;
        this.words = words;
    }
}
