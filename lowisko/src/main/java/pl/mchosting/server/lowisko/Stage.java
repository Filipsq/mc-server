package pl.mchosting.server.lowisko;

/** The ten stages of a house, bought one after the other. How each one looks is in {@link House}. */
enum Stage {
    SZOPA("Szopa na palach", 1_500, 3, 60, 1),
    CHATA("Chata rybaka", 5_000, 5, 70, 2),
    DOMEK("Domek z werandą", 12_000, 7, 80, 3),
    KAMIENICZKA("Dom na dwa piętra", 30_000, 9, 90, 4),
    SZYBA("Dom z wielką szybą", 70_000, 12, 100, 6),
    DWOR("Dwór z wieżą", 150_000, 15, 115, 8),
    REZYDENCJA("Rezydencja z wysokim akwarium", 300_000, 18, 130, 10),
    WILLA("Willa nad rafą", 500_000, 22, 145, 13),
    ZAMEK("Zamek na wodzie", 800_000, 26, 160, 16),
    PALAC("Pałac na wodzie", 1_200_000, 30, 180, 20);

    /** The last stage. */
    static final int MOST = values().length;

    final String label;
    final long price;

    /** Fish the aquarium holds. */
    final int fish;

    /** Minutes for which the fish collect shells while their owner is away. */
    final int minutes;

    /** Places for treasures. */
    final int relics;

    Stage(String label, long price, int fish, int minutes, int relics) {
        this.label = label;
        this.price = price;
        this.fish = fish;
        this.minutes = minutes;
        this.relics = relics;
    }

    /** 1 to 10. */
    int number() {
        return ordinal() + 1;
    }

    static Stage of(int number) {
        return values()[number - 1];
    }
}
