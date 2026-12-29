package pl.mchosting.server.lowisko;

/** What only one boat can do, so that every boat is a reason to sail differently. Players read these words. */
enum Trait {
    BRAK("", ""),
    START("Szybki start", "Rusza pełną parą, staje w miejscu i zawraca jak bączek."),
    SKOK("Skok przez falę", "Naciśnij spację, a skuter poleci 30 kratek nad wodą."),
    TURBO("Turbo", "Płyń 3 sekundy prosto, a włączy się turbo. Ostry skręt je wyłącza."),
    WIOSLARZE("Wioślarze", "Każda osoba przy wiosłach dodaje 12% prędkości."),
    SIEC("Sieć za burtą", "W czasie rejsu do sieci wpada czasem mała ryba."),
    NUREK("Zanurzenie", "Naciśnij spację i popłyń pod wodą, blisko wielkich ryb."),
    SALWA("Salwa z armat", "Naciśnij spację, a armaty wystrzelą fajerwerki.");

    final String label;
    final String words;

    Trait(String label, String words) {
        this.label = label;
        this.words = words;
    }

    /** Whether the space bar belongs to it; then the captain sprints with the key for running, see {@link Sprint}. */
    boolean takesSpace() {
        return this == SKOK || this == NUREK || this == SALWA;
    }
}
