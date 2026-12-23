package pl.mchosting.server.legendy;

import java.util.List;

/**
 * The ultimate companions of the end game (Fiq 2026-12-23: "jeszcze 1 jajko, gdzie mamy kilka ultimate postaci", "nie
 * pod kolor konkretny, tylko każdy inny trochę"): a little stronger than a secret one, each with an ability and with
 * more than one element of its own. They come only from the rainbow egg ({@link UltimateEgg}). The order is that of
 * DESIGNS in resourcepack/v2/ultimate_build.py and their numbers are saved with the players: new ones go to the end.
 */
enum Ultimate {
    WALGAR(
            "Walgar",
            "Wędrowna Wyspa",
            "Wielka fala",
            "zmywa wrogów na 1 s, +20 ❤ i leczenie przez 3 s",
            Affinity.WATER,
            Affinity.WIND),
    KAIRON(
            "Kairon",
            "Jeleń Zorzy",
            "Taniec zorzy",
            "3 s zamrożenia i cztery podwójne trafienia",
            Affinity.ICE,
            Affinity.STORM),
    KARMELO(
            "Karmelo",
            "Smok Lampionów",
            "Noc lampionów",
            "wybuchające lampiony i 3 s podpalenia",
            Affinity.FIRE,
            Affinity.WIND),
    RECHOT(
            "Rechot",
            "Ropuch Alchemik",
            "Kocioł niespodzianek",
            "losowo mocny cios, leczenie, mróz albo znaki",
            Affinity.WATER,
            Affinity.SHADOW),
    ARLEKIN(
            "Arlekin",
            "Mistrz Masek",
            "Trzy maski",
            "wesoła leczy, smutna zamraża, wściekła bije",
            Affinity.SHADOW,
            Affinity.ICE),
    HETMAN(
            "Hetman",
            "Gryf Królewski",
            "Szarża z nieba",
            "spada na kilku wrogów naraz, bardzo mocny cios",
            Affinity.WIND,
            Affinity.STORM),
    ORBIT(
            "Kapitan Orbit",
            "Ośmiornica z Gwiazd",
            "Karuzela planet",
            "ciska planetami i odbija następny atak",
            Affinity.SHADOW,
            Affinity.WIND),
    TROJPYSK(
            "Trójpysk",
            "Wilk Trzech Ogni",
            "Trzy ognie",
            "3 s podpalenia, 1 s zamrożenia i znak",
            Affinity.FIRE,
            Affinity.ICE,
            Affinity.STORM),
    ZAROGRZYW(
            "Żarogrzyw",
            "Lew Wulkanu",
            "Ryk wulkanu",
            "2 s zatrzymania, lawa mocniejsza poniżej ⅓ ❤",
            Affinity.FIRE,
            Affinity.SHADOW),
    GIEWONT(
            "Giewont",
            "Golem z Gór",
            "Biała lawina",
            "zasypuje wrogów na 4 s i przygniata brzuchem",
            Affinity.WATER,
            Affinity.ICE),
    // The five pairs out of Polish legends (Fiq 2026-12-23: "Pary obok obecnych dziesięciu"): two who fight as one.
    ZACMIENIE(
            "Południca i Północnica",
            "Siostry Zaćmienia",
            "Wielkie zaćmienie",
            "2 s podpalenia, 2 s zamrożenia i mocny cios",
            Affinity.FIRE,
            Affinity.ICE),
    OLBRZYMY(
            "Waligóra i Wyrwidąb",
            "Bracia Olbrzymi",
            "Góra i dąb",
            "przygniatają wrogów górą i dają 16 osłony",
            Affinity.ICE,
            Affinity.WIND),
    LESZY(
            "Leszy i Licho",
            "Strażnik Puszczy i Jednooki",
            "Pech w puszczy",
            "trzy podwójne trafienia i leczenie przez 3 s",
            Affinity.WATER,
            Affinity.WIND,
            Affinity.SHADOW),
    TWARDOWSKI(
            "Twardowski i Kogut",
            "Czarownik z Księżyca",
            "Lustro z Księżyca",
            "odbija następny atak i daje dwa podwójne trafienia",
            Affinity.STORM,
            Affinity.SHADOW),
    SMOCZA_JAMA(
            "Smocza Jama",
            "Smok Wawelski i jego jaskinia",
            "Owca z siarką",
            "4 s podpalenia i 1 s ogłuszenia od wybuchu",
            Affinity.FIRE,
            Affinity.WATER);

    /** Power over a companion of the first rank at the same level; a secret one has 12. */
    static final int BONUS = 19;
    /** What a fresh one comes with: level 30 and the third upgrade. */
    static final int XP = 290, STARS = 2;

    final String label, title, skill, effect;
    final List<Affinity> elements;

    Ultimate(String label, String title, String skill, String effect, Affinity... elements) {
        this.label = label;
        this.title = title;
        this.skill = skill;
        this.effect = effect;
        this.elements = List.of(elements);
    }

    /** Its number among the companions. */
    int id() {
        return Roster.ULTIMATE + ordinal();
    }

    /** The ultimate companion with this number, or null for any other. */
    static Ultimate of(int hero) {
        return hero >= Roster.ULTIMATE && hero < Roster.ULTIMATE + VALUES.length
                ? VALUES[hero - Roster.ULTIMATE]
                : null;
    }

    private static final Ultimate[] VALUES = values();

    static final int COUNT = VALUES.length;
}
