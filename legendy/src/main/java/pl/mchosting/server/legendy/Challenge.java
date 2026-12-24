package pl.mchosting.server.legendy;

import java.util.List;
import pl.mchosting.server.legendy.Expedition.Member;

enum Challenge {
    NORMAL("Kampania"),
    NIGHTMARE("Koszmar"),
    RUSH("Boss Rush"),
    TOWER("Wieża"),
    RAID("Rajd świata");
    final String title;

    Challenge(String title) {
        this.title = title;
    }

    static final int GOAL = 30;

    /** The four Masters' Trials in the order of their cards. */
    static final List<Challenge> TRIALS = List.of(NIGHTMARE, RUSH, TOWER, RAID);

    /** Opens the Masters' Trials (kept for callers outside the menu area). */
    static void open(Member m, Guilds guilds) {
        LegendyPlugin.menus().trials(m);
    }

    int level(int floor) {
        return this == RAID ? 49 : (floor - 1) % 10 * 5 + 4;
    }

    int multiplier(int floor) {
        return switch (this) {
            case NORMAL -> 100;
            case NIGHTMARE -> 200;
            case RAID -> 300;
            case RUSH -> 140;
            case TOWER -> Math.min(50000, 150 + floor * 25);
        };
    }

    boolean continues(int floor) {
        return this == TOWER || this == RUSH && floor < 10;
    }

    /**
     * Guild points for each won boss of this mode at dungeon {@code level} (0-based). Same values as
     * {@code Guilds.reward}; shown in the menus.
     */
    int guildPoints(int level) {
        return switch (this) {
            case NORMAL -> 50 + level * 5;
            case NIGHTMARE -> 200 + 10 * level;
            case RAID -> 250;
            case TOWER, RUSH -> 80 + level * 3;
        };
    }

    /** Short difficulty word of a trial card. */
    String difficulty() {
        return switch (this) {
            case NORMAL -> "Zwykły";
            case NIGHTMARE -> "Trudny";
            case RUSH -> "Bardzo trudny";
            case TOWER -> "Rośnie z każdym piętrem";
            case RAID -> "Wspólny cel serwera";
        };
    }

    /** One line under the card's name. */
    String tagline() {
        return switch (this) {
            case NORMAL -> "50 lochów";
            case NIGHTMARE -> "Wybrany loch, 2× zdrowia wrogów";
            case RUSH -> "10 bossów pod rząd";
            case TOWER -> "Piętra bez końca";
            case RAID -> "Nox • " + GOAL + " zwycięstw dziennie";
        };
    }

    /** The rules, as the code plays them. */
    List<String> rules() {
        return switch (this) {
            case NORMAL -> List.of();
            case NIGHTMARE ->
                List.of(
                        "Wybierasz dowolny z 50 lochów na mapie.",
                        "Pełny loch: wszystkie sale i boss.",
                        "Wrogowie mają " + multiplier(1) + "% zdrowia.");
            case RUSH ->
                List.of(
                        "10 bossów krain po kolei, bez zwykłych sal.",
                        "Bossowie mają " + multiplier(1) + "% zdrowia.",
                        "Po każdym zwycięstwie drużyna odzyskuje 10 ❤.",
                        "Porażka kończy serię.");
            case TOWER ->
                List.of(
                        "Kolejne piętra to bossowie krain po kolei.",
                        "Zdrowie bossa: " + multiplier(1) + "% na 1. piętrze, +25% na każdym.",
                        "Po każdym piętrze drużyna odzyskuje 10 ❤.",
                        "Zapisuje się Twoje najwyższe piętro.");
            case RAID ->
                List.of(
                        "Walka z Noxem, " + multiplier(1) + "% zdrowia.",
                        "Wygrane wszystkich drużyn liczą się razem.",
                        "Cel serwera: " + GOAL + " zwycięstw przed północą.");
        };
    }

    /** What a win gives, with the real values of the code. */
    List<String> rewards() {
        return switch (this) {
            case NORMAL -> List.of();
            case NIGHTMARE ->
                List.of(
                        "Za bossa: od " + guildPoints(0) + " do " + guildPoints(49) + " punktów gildii,",
                        "im dalszy loch, tym więcej",
                        "Kryształy za sale i bossa jak w lochu",
                        "Szansa na broń z bossa");
            case RUSH ->
                List.of(
                        "Za każdego bossa: " + guildPoints(4) + "–" + guildPoints(49) + " punktów gildii",
                        "i kryształy jak za bossa danej krainy",
                        "Szansa na broń z każdego bossa");
            case TOWER ->
                List.of(
                        "Za każde piętro: " + guildPoints(4) + "–" + guildPoints(49) + " punktów gildii",
                        "i kryształy jak za bossa danej krainy",
                        "Szansa na broń z każdego bossa");
            case RAID ->
                List.of(
                        "Za zwycięstwo: " + Chronicle.points(guildPoints(49)),
                        "Po osiągnięciu celu serwera: " + Chronicle.points(1000),
                        "(raz dziennie, kliknij Rozpocznij ponownie)");
        };
    }
}
