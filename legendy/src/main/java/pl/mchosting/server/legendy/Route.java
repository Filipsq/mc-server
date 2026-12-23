package pl.mchosting.server.legendy;

final class Route {
    static final String[] FOREST = {
        "Gościniec zwiadowców",
        "Obóz przy tartaku",
        "Palisada",
        "Krypta łowców",
        "Kamienny krąg",
        "Wieża egzekutora",
        "Ciernisty trakt",
        "Dziedziniec gwardii",
        "Wrota króla",
        "Sala tronowa"
    };
    static final String[] SITES = {
        "Przedpole",
        "Obozowisko",
        "Brama",
        "Skarbiec",
        "Sanktuarium",
        "Bastion",
        "Korytarz pułapek",
        "Dziedziniec",
        "Próg cytadeli",
        "Tron"
    };

    /**
     * World z of the first round room. Move it whenever the rooms change: chunks a server already generated keep the
     * old look forever (until 2026-12-22 the rooms started at -512).
     */
    private static final int ORIGIN = -60000;

    static int z(int level, int wave) {
        return ORIGIN - 48 * (level * 10 + wave - 1);
    }

    static int index(int z) {
        return Math.floorDiv(ORIGIN - z + 24, 48);
    }

    /** The most enemies of one room. */
    static final int CROWD = 28;

    /**
     * Enemies of one room: 9 to 22 alone (Fiq 2026-12-21: "jest ich bardzo mało, mogłoby być znacznie więcej"; it
     * was 5 to 12). The room's health stays the same, so each of them falls faster.
     */
    static int size(int level, int wave, int players) {
        int few = 5 + level % 5 + wave / 3;
        return Math.min(CROWD, few * 7 / 4 + 1 + (players - 1) * 4 + (wave == 8 ? 3 : 0));
    }

    static int role(int level, int wave, int i) {
        return (level + wave * 3 + i) % 10;
    }

    static String grade(int frames, int taken) {
        int penalty = Math.max(0, frames / 4 - 120) + taken * 2;
        return penalty < 40
                ? "SSS"
                : penalty < 85
                        ? "SS"
                        : penalty < 135 ? "S" : penalty < 195 ? "A" : penalty < 260 ? "B" : penalty < 350 ? "C" : "D";
    }
}
