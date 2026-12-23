package pl.mchosting.server.legendy;

import java.util.List;
import pl.mchosting.server.legendy.combat.ArmorBonus;
import pl.mchosting.server.legendy.combat.ArmorStat;

final class Battle {
    private int hits;
    static final String[] BOSSES = {
        "Król Goblinów",
        "Avar, Złota Lanca",
        "Skeld, Smok Szronu",
        "Koronowany Krab",
        "Matka Zarodników",
        "Kragor, Żywy Wulkan",
        "Jadeitowa Kitsune",
        "Geodowy Strażnik",
        "Veyra, Smok Burzy",
        "Nox, Skoczek Cienia"
    };
    final int level;
    final int zone;
    private final int factor;
    /** Health of a party that wears no armour. */
    static final int HEALTH = 100;

    int wave = 1, health = HEALTH, enemy, freeze;
    /** The party's full health: its armour adds to {@link #HEALTH}. */
    int vigor = HEALTH;
    /** Health the party's armour gives back after every won room. */
    int mend;

    final Challenge mode;

    Battle(int zone, int players) {
        this(zone, players, Challenge.NORMAL, 1);
    }

    Battle(int zone, int players, Challenge mode, int floor) {
        this.mode = mode;
        if (mode != Challenge.NORMAL && mode != Challenge.NIGHTMARE) wave = FINAL;
        this.level = zone;
        this.zone = zone / 5;
        factor = (zone < 3 ? new int[] {1, 2, 4}[zone] : 4 + zone / 2) * (players == 2 ? 16 : 10);
        difficulty = mode.multiplier(floor);
        enemy = maxEnemy();
    }

    static final int FINAL = 10;

    /** The fight begins: everybody's armour adds to the health the party shares. */
    void wear(List<ArmorBonus> party) {
        vigor = HEALTH;
        mend = 0;
        for (ArmorBonus armor : party) {
            vigor += armor.points(ArmorStat.HEALTH);
            mend += armor.points(ArmorStat.MEND);
        }
        health = vigor;
    }

    void heal(int amount) {
        health = Math.min(vigor, health + amount);
    }

    boolean awakened, rescueUsed;

    boolean rescue(int players) {
        if (health > 0 || players != 2 || rescueUsed) return false;
        rescueUsed = true;
        health = 35;
        return true;
    }

    int threshold() {
        return maxEnemy() * (level % 5 == 4 ? 7 : 5) / 10;
    }

    boolean atThreshold() {
        if (!boss() || awakened || enemy > threshold()) return false;
        enemy = threshold();
        return true;
    }

    boolean boss() {
        return wave == FINAL;
    }

    boolean mini() {
        return wave % 3 == 0;
    }

    final int difficulty;

    int maxEnemy() {
        return (int) ((boss() ? 240L : mini() ? 85 + wave * 10 : 28 + wave * 7) * factor * difficulty / 1000);
    }

    /** Replaces the "room out of ten" part of names in dungeons that are not ten rooms in a row. */
    String progress;

    private String tag() {
        return progress != null ? progress : wave + "/10";
    }

    String name() {
        if (mini())
            return switch (wave) {
                        case 3 -> "Strażnik bramy";
                        case 6 -> "Egzekutor";
                        default -> "Czempion";
                    }
                    + " • " + tag();
        return boss()
                ? BOSSES[zone] + " • " + tag()
                : new String[] {
                                    "Goblin",
                                    "Mumia",
                                    "Lodowy duch",
                                    "Strażnik rafy",
                                    "Zarodnik",
                                    "Żarłacz",
                                    "Zwiadowca",
                                    "Kryształowy strażnik",
                                    "Duch burzy",
                                    "Cień"
                                }
                                [zone]
                        + " • " + tag();
    }

    int taken;
    /** The admin's test arena: nothing is won, nobody loses, enemies come only when summoned. */
    boolean practice;
    /** Times the party dropped to zero health in the test arena. */
    int knockouts;

    int shield, fire, burn, regen, marks, reflection;
    boolean phoenix, revived;

    void hurt(int amount) {
        if (reflection > 0) {
            enemy -= reflection;
            reflection = 0;
            return;
        }
        int absorbed = Math.min(shield, amount);
        shield -= absorbed;
        taken += amount - absorbed;
        health -= amount - absorbed;
        if (health <= 0 && practice) {
            // The admin's test arena: a knockout only refills the health, the fight goes on.
            health = vigor;
            knockouts++;
            return;
        }
        if (health <= 0 && phoenix) {
            health = 35;
            phoenix = false;
            revived = true;
        }
    }

    void weaponHit(int damage, boolean changed) {
        hits++;
        switch (level % 5) {
            case 0 -> {
                if (hits == 1) damage *= 2;
            }
            case 1 -> {
                if (hits % 3 == 0) heal(4);
            }
            case 2 -> {
                if (changed) damage += damage / 2;
            }
            default -> {}
        }
        enemy -= damage + (marks > 0 ? damage : 0);
        if (marks > 0) marks--;
    }

    void cast(int id, int power) {
        enemy -= prepareCast(id, power, power);
    }

    /** Apply support effects immediately. The caller delivers direct damage at contact. */
    int prepareCast(int id, int power, int strike) {
        int damage = 0;
        switch (id % Roster.GROUP) {
            case 0 -> {
                shield = Math.min(35, shield + 15);
                damage += strike * 5;
            }
            case 1 -> regen = 5;
            case 2 -> {
                freeze = 3;
                damage += strike * 2;
            }
            case 3 -> {
                fire = 5;
                burn = power;
            }
            case 4 -> marks += 2;
            case 5 -> {
                freeze = Math.max(2, freeze);
                marks++;
            }
            case 6 -> {
                heal(18);
                shield = Math.max(8, shield);
            }
            case 7 -> {
                damage += strike * 3;
                shield = Math.min(35, shield + 10);
            }
            case 8 -> reflection = power * 4;
            case 9 -> {
                damage += strike * 4;
                freeze = Math.max(freeze, 1);
            }
            case 10 -> phoenix = !revived;
            case 11 -> damage += strike * 2;
            case 12 -> {
                marks += 3;
                damage += strike;
            }
            case 13 -> damage += strike * (enemy * 3 < maxEnemy() ? 8 : 4);
            case 14 -> {
                freeze = 4;
                heal(10);
            }
            default -> throw new IllegalArgumentException("Invalid companion");
        }
        switch (id / Roster.GROUP) {
            case 1 -> heal(5);
            case 2 -> shield = Math.min(35, shield + 6);
            case 3 -> freeze = Math.min(5, freeze + 1);
            case 4 -> marks++;
            case 5 -> regen = Math.min(8, regen + 2);
            case 6 -> damage += strike * 2;
            case 7 -> {
                heal(3);
                shield = Math.min(35, shield + 3);
            }
            case 8 -> reflection += power;
            case 10 -> {
                if ((enemy - damage) * 2 < maxEnemy()) damage += strike * 2;
            }
            default -> {}
        }
        return damage;
    }

    enum Result {
        FIGHT,
        CLEAR,
        WIN,
        LOSS
    }

    Result tick(List<Roster> party) {
        return tick(party, true);
    }

    Result tick(List<Roster> party, boolean passiveDamage) {
        return tick(party, passiveDamage, false);
    }

    Result tick(List<Roster> party, boolean passiveDamage, boolean evading) {
        return tick(party, passiveDamage, evading, () -> {
            for (Roster r : party) for (int id : r.team) enemy -= companionDamage(r, id, passiveDamage);
        });
    }

    static int companionDamage(Roster roster, int id, boolean full) {
        return full ? roster.power(id) : Math.max(1, roster.power(id) / 3);
    }

    Result tick(List<Roster> party, boolean passiveDamage, boolean evading, Runnable volley) {
        if (health <= 0) return Result.LOSS;
        if (regen > 0) {
            regen--;
            heal(5);
        }
        if (fire > 0) {
            fire--;
            enemy -= burn;
        }
        volley.run();
        if (atThreshold()) return Result.FIGHT;
        // An empty test arena is not a won room: no rewards, no next room.
        if (practice) {
            if (freeze > 0) freeze--;
            return Result.FIGHT;
        }
        if (enemy <= 0) {
            for (Roster r : party) {
                r.reward(level, boss(), mini());
            }
            if (boss()) return Result.WIN;
            heal(mend + (mini() ? 8 : 0));
            hits = 0;
            wave++;
            enemy = maxEnemy();
            freeze = 0;
            fire = 0;
            return Result.CLEAR;
        }
        if (freeze > 0) freeze--;
        else if (passiveDamage && !evading) hurt(boss() ? 6 : mini() ? 4 : 2);
        return health <= 0 ? Result.LOSS : Result.FIGHT;
    }
}
