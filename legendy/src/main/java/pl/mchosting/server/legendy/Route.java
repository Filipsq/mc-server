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

    static int z(int level, int wave) {
        return -512 - 48 * (level * 10 + wave - 1);
    }

    static int index(int z) {
        return Math.floorDiv(-z - 512 + 24, 48);
    }

    static int size(int level, int wave, int players) {
        return Math.min(15, 5 + level % 5 + wave / 3 + (players - 1) * 3 + (wave == 8 ? 2 : 0));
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
