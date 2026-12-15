package pl.mchosting.server.legendy;

import java.util.List;

final class Battle {
    static final String[] ZONES = {"Zapomniana Wioska", "Pustynne Imperium", "Lodowe Królestwo"};
    static final String[] BOSSES = {"Król Goblinów", "Przeklęty Faraon", "Lodowy Tytan"};
    final int zone;
    private final int factor;
    int wave = 1, health = 100, freeze;
    private int[] hp;
    private Result terminal;

    private void formation() {
        hp = new int[wave == 5 ? 1 : wave + 2];
        int total = maxEnemy();
        for (int i = 0; i < hp.length; i++) hp[i] = total / hp.length + (i < total % hp.length ? 1 : 0);
    }

    int count() {
        return hp.length;
    }

    int hp(int index) {
        return hp[index];
    }

    int remaining() {
        return (int) java.util.Arrays.stream(hp).filter(h -> h > 0).count();
    }

    int totalHp() {
        return java.util.Arrays.stream(hp).sum();
    }

    int target(int hero) {
        int living = remaining();
        if (living == 0) return -1;
        int offset = hero % living;
        for (int i = 0; i < hp.length; i++) if (hp[i] > 0 && offset-- == 0) return i;
        throw new IllegalStateException();
    }

    // Carry excess damage forward so splitting the wave doesn't slow down the campaign.
    private void damage(int start, int amount) {
        if (start < 0) return;
        for (int i = 0; i < hp.length && amount > 0; i++) {
            int index = (start + i) % hp.length;
            int dealt = Math.min(amount, hp[index]);
            hp[index] -= dealt;
            amount -= dealt;
        }
    }

    Battle(int zone, int players) {
        this.zone = zone;
        factor = new int[] {1, 2, 4}[zone] * (players == 2 ? 16 : 10);
        formation();
    }

    int maxEnemy() {
        return (wave == 5 ? 240 : 30 + wave * 14) * factor / 10;
    }

    String name() {
        return wave == 5 ? BOSSES[zone] : new String[] {"Goblin", "Mumia", "Lodowy duch"}[zone] + " • " + wave + "/5";
    }

    void cast(int id, int power, int slot) {
        if (terminal != null || remaining() == 0) return;
        switch (id % 3) {
            case 0 -> damage(target(slot), power * 5);
            case 1 -> health = Math.min(100, health + 18);
            default -> {
                freeze = 3;
                damage(target(slot), power * 2);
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
        if (terminal != null) return terminal;
        int[] attacks = new int[hp.length];
        int index = 0;
        for (Roster r : party)
            for (int id : r.team) {
                int focus = target(index++);
                if (focus >= 0) attacks[focus] += r.power(id);
            }
        for (int i = 0; i < attacks.length; i++) damage(i, attacks[i]);
        if (remaining() == 0) {
            for (Roster r : party) r.reward(zone, wave == 5);
            if (wave == 5) {
                terminal = Result.WIN;
                return terminal;
            }
            wave++;
            formation();
            freeze = 0;
            return Result.CLEAR;
        }
        if (freeze > 0) freeze--;
        else health -= wave == 5 ? 6 : 3;
        if (health <= 0) {
            terminal = Result.LOSS;
            return terminal;
        }
        return Result.FIGHT;
    }
}
