package pl.mchosting.server.legendy;

import java.util.List;

final class Battle {
    static final String[] ZONES = {"Zapomniana Wioska", "Pustynne Imperium", "Lodowe Królestwo"};
    static final String[] BOSSES = {"Król Goblinów", "Przeklęty Faraon", "Lodowy Tytan"};
    final int zone;
    private final int factor;
    int wave = 1, health = 100, enemy, freeze;

    Battle(int zone, int players) {
        this.zone = zone;
        factor = new int[] {1, 2, 4}[zone] * (players == 2 ? 16 : 10);
        enemy = maxEnemy();
    }

    int maxEnemy() {
        return (wave == 5 ? 240 : 30 + wave * 14) * factor / 10;
    }

    String name() {
        return wave == 5 ? BOSSES[zone] : new String[] {"Goblin", "Mumia", "Lodowy duch"}[zone] + " • " + wave + "/5";
    }

    void cast(int id, int power) {
        switch (id % 3) {
            case 0 -> enemy -= power * 5;
            case 1 -> health = Math.min(100, health + 18);
            default -> {
                freeze = 3;
                enemy -= power * 2;
            }
        }
    }

    enum Result {
        FIGHT,
        CLEAR,
        WIN,
        LOSS
    }

    Result tick(List<Roster> party) {
        for (Roster r : party) for (int id : r.team) enemy -= r.power(id);
        if (enemy <= 0) {
            for (Roster r : party) r.reward(zone, wave == 5);
            if (wave == 5) return Result.WIN;
            wave++;
            enemy = maxEnemy();
            freeze = 0;
            return Result.CLEAR;
        }
        if (freeze > 0) freeze--;
        else health -= wave == 5 ? 6 : 3;
        return health <= 0 ? Result.LOSS : Result.FIGHT;
    }
}
