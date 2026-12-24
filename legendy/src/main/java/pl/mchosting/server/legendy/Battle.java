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

    /**
     * Health a boss with a fight of his own does not fall below now, because he has something to show first (see {@link
     * Duel}); 0 for all others, who only stop once to change their form.
     */
    int held;

    boolean atThreshold() {
        if (held > 0) {
            enemy = Math.max(enemy, held);
            return false;
        }
        if (!boss() || awakened || lesson || enemy > threshold()) return false;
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

    /** The mini bosses of halls 3, 6 and 9; every region has its own three. */
    static final String[] MINIS = {"Strażnik bramy", "Egzekutor", "Czempion"};

    /** Replaces the "room out of ten" part of names in dungeons that are not ten rooms in a row. */
    String progress;

    private String tag() {
        return progress != null ? progress : wave + "/10";
    }

    String name() {
        if (mini()) return MINIS[wave / 3 - 1] + " • " + tag();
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
    /** Times the party dropped to zero health in the test arena or in the tutorial. */
    int knockouts;
    /**
     * The short dungeon of the tutorial, which nobody can lose: its enemies hit three times weaker, its boss has half
     * the health and no second form, and a knockout only gives the health back.
     */
    private boolean lesson;

    /** Makes this the fight of the tutorial. */
    void teach() {
        lesson = true;
        enemy = maxEnemy();
    }

    boolean lesson() {
        return lesson;
    }

    int shield, fire, burn, regen, marks, reflection;
    boolean phoenix, revived;
    /** The feather of the phoenix has just been used up: the party has to see that. */
    boolean rose;

    /** Health the feather of the phoenix gives back. */
    static final int FEATHER = 35;

    /** The fallen party was brought back (see {@link Revival}): whole again, and the enemies hold their breath. */
    void rise() {
        health = vigor;
        freeze = Math.max(freeze, Revival.CALM);
    }

    void hurt(int amount) {
        if (lesson) amount = Math.max(1, amount / 3);
        if (reflection > 0) {
            enemy -= reflection;
            reflection = 0;
            return;
        }
        int absorbed = Math.min(shield, amount);
        shield -= absorbed;
        taken += amount - absorbed;
        health -= amount - absorbed;
        if (health <= 0 && (practice || lesson)) {
            // The admin's test arena and the tutorial: a knockout only refills the health, the fight goes on.
            health = vigor;
            knockouts++;
            return;
        }
        if (health <= 0 && phoenix) {
            health = FEATHER;
            phoenix = false;
            revived = true;
            rose = true;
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

    /**
     * Whether the ability of a companion guards the party from a blow that is about to land: a shield, frost, a mirror,
     * a second life. It is of no use after that blow.
     */
    static boolean guards(int id) {
        if (Ultimate.of(id) != null) return true;
        return switch (id % Roster.GROUP) {
            case 0, 2, 5, 6, 7, 8, 9, 10, 14 -> true;
            default ->
                switch (id / Roster.GROUP) {
                    case 2, 3, 7, 8 -> true;
                    default -> false;
                };
        };
    }

    /** Health a second of regeneration gives back. */
    private static final int REGEN = 7;

    /**
     * Apply support effects immediately. The caller delivers direct damage at contact. What heals, shields and marks is
     * four thirds of what it was in teams of four; the seconds of freezing are the same, as a longer one would hold a
     * boss for good.
     */
    int prepareCast(int id, int power, int strike) {
        Ultimate ultimate = Ultimate.of(id);
        if (ultimate != null) return prepareCast(ultimate, power, strike);
        outcome = null;
        int damage = 0;
        switch (id % Roster.GROUP) {
            case 0 -> {
                shield = Math.min(35, shield + 20);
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
            case 4 -> marks += 3;
            case 5 -> {
                freeze = Math.max(2, freeze);
                marks++;
            }
            case 6 -> {
                heal(24);
                shield = Math.max(11, shield);
            }
            case 7 -> {
                damage += strike * 3;
                shield = Math.min(35, shield + 13);
            }
            case 8 -> reflection = power * 4;
            case 9 -> {
                damage += strike * 4;
                freeze = Math.max(freeze, 1);
            }
            case 10 -> phoenix = !revived;
            case 11 -> damage += strike * 2;
            case 12 -> {
                marks += 4;
                damage += strike;
            }
            case 13 -> damage += strike * (enemy * 3 < maxEnemy() ? 8 : 4);
            case 14 -> {
                freeze = 4;
                heal(13);
            }
            default -> throw new IllegalArgumentException("Invalid companion");
        }
        switch (id / Roster.GROUP) {
            case 1 -> heal(7);
            case 2 -> shield = Math.min(35, shield + 8);
            case 3 -> freeze = Math.min(5, freeze + 1);
            case 4 -> marks++;
            case 5 -> regen = Math.min(8, regen + 2);
            case 6 -> damage += strike * 2;
            case 7 -> {
                heal(4);
                shield = Math.min(35, shield + 4);
            }
            case 8 -> reflection += power;
            case 10 -> {
                if ((enemy - damage) * 2 < maxEnemy()) damage += strike * 2;
            }
            default -> {}
        }
        return damage;
    }

    /** What came out of the last ability that does something else each time (for the player), or null. */
    String outcome;

    /** Which of its outcomes that was, counted from 0: the attack shows it. */
    int drawn;

    /** Arlekin's next mask, and the dice of Rechot's cauldron. */
    private int mask;

    java.util.random.RandomGenerator dice = new java.util.Random();

    /** The abilities of the ultimate companions: as strong as those of the rarest ones, each does something else. */
    private int prepareCast(Ultimate hero, int power, int strike) {
        outcome = null;
        return switch (hero) {
            case WALGAR -> {
                freeze = Math.max(1, freeze);
                heal(20);
                regen = Math.max(3, regen);
                yield strike * 2;
            }
            case KAIRON -> {
                freeze = Math.max(3, freeze);
                marks += 4;
                yield strike;
            }
            case KARMELO -> {
                burn(3, power);
                yield strike * 4;
            }
            case RECHOT ->
                switch (drawn = dice.nextInt(4)) {
                    case 0 -> {
                        outcome = "czerwona mikstura, mocny wybuch";
                        yield strike * 8;
                    }
                    case 1 -> {
                        outcome = "zielona mikstura, +33 ❤ i 13 osłony";
                        heal(33);
                        shield = Math.min(35, shield + 13);
                        yield strike;
                    }
                    case 2 -> {
                        outcome = "niebieska mikstura, 4 s mrozu";
                        freeze = Math.max(4, freeze);
                        yield strike * 3;
                    }
                    default -> {
                        outcome = "złota mikstura, pięć podwójnych trafień";
                        marks += 5;
                        yield strike * 2;
                    }
                };
            case ARLEKIN ->
                switch (drawn = mask++ % 3) {
                    case 0 -> {
                        outcome = "wesoła maska, +27 ❤ i leczenie przez 2 s";
                        heal(27);
                        regen = Math.max(2, regen);
                        yield strike;
                    }
                    case 1 -> {
                        outcome = "smutna maska, 4 s mrozu";
                        freeze = Math.max(4, freeze);
                        yield strike * 3;
                    }
                    default -> {
                        outcome = "wściekła maska, mocny cios";
                        yield strike * 8;
                    }
                };
            case HETMAN -> strike * 7;
            case ORBIT -> {
                reflection = power * 3;
                yield strike * 4;
            }
            case TROJPYSK -> {
                burn(3, power);
                freeze = Math.max(1, freeze);
                marks++;
                yield strike * 2;
            }
            case ZAROGRZYW -> {
                freeze = Math.max(2, freeze);
                yield strike * (enemy * 3 < maxEnemy() ? 9 : 5);
            }
            case GIEWONT -> {
                freeze = Math.max(4, freeze);
                yield strike * 4;
            }
            case ZACMIENIE -> {
                burn(2, power);
                freeze = Math.max(2, freeze);
                yield strike * 3;
            }
            case OLBRZYMY -> {
                shield = Math.min(35, shield + 16);
                yield strike * 5;
            }
            case LESZY -> {
                marks += 3;
                regen = Math.max(3, regen);
                yield strike * 2;
            }
            case TWARDOWSKI -> {
                reflection = power * 2;
                marks += 2;
                yield strike * 3;
            }
            case SMOCZA_JAMA -> {
                burn(4, power);
                freeze = Math.max(1, freeze);
                yield strike * 3;
            }
        };
    }

    /** Sets the enemy on fire for {@code seconds}; a fiercer fire that is still burning goes on. */
    private void burn(int seconds, int power) {
        burn = fire > 0 ? Math.max(burn, power) : power;
        fire = Math.max(seconds, fire);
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
            heal(REGEN);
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
