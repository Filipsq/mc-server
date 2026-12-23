package pl.mchosting.server.legendy;

enum Arsenal {
    PHOENIX("Katana Feniksa", "Ogniste cięcie", 14, 3, 5),
    STORM("Młot Burz", "Grom", 22, 5, 4.5),
    FROST("Kostur Wiecznej Zimy", "Zamrożenie", 10, 4, 19),
    SHADOW("Sztylety Otchłani", "Rzut sztyletem", 10, 2, 4),
    DRAGON("Smoczy Wielki Miecz", "Smocze paszcze", 20, 4, 5),
    STAR("Łuk Astralny", "Deszcz strzał", 12, 4, 22),
    REAPER("Kosa Żniwiarza", "Kradzież życia", 16, 4, 6),
    SUN("Lanca Słońca", "Szarża", 15, 3, 6);
    final String label, skill;
    final int power, delay;
    final double reach;

    Arsenal(String label, String skill, int power, int delay, double reach) {
        this.label = label;
        this.skill = skill;
        this.power = power;
        this.delay = delay;
        this.reach = reach;
    }

    int requiredDungeons() {
        return ordinal() * 3;
    }

    boolean available(Roster roster) {
        return roster.unlocked >= requiredDungeons() || roster.mastery[ordinal()] > 0;
    }

    Arsenal nextAvailable(Roster roster) {
        Arsenal[] weapons = values();
        for (int offset = 1; offset <= weapons.length; offset++) {
            Arsenal weapon = weapons[(ordinal() + offset) % weapons.length];
            if (weapon.available(roster)) return weapon;
        }
        return PHOENIX;
    }

    void apply(Battle b, int scale) {
        switch (this) {
            case PHOENIX -> {
                b.burn = b.fire > 0 ? Math.max(b.burn, 7 * scale) : 7 * scale;
                b.fire = Math.max(b.fire, 4);
            }
            case STORM -> b.marks += 2;
            case FROST -> b.freeze = Math.max(b.freeze, 3);
            case SHADOW -> b.enemy -= scale * (b.enemy * 2 < b.maxEnemy() ? 32 : 14);
            case DRAGON -> b.enemy -= 32 * scale;
            case STAR -> b.enemy -= 24 * scale;
            case REAPER -> b.heal(15);
            case SUN -> b.shield = Math.min(35, b.shield + 12);
        }
    }

    static final class Chain {
        /** Ticks for one percent of the ultimate outside a fight: a full bar in 15 seconds, to try weapons out. */
        static final int REST = 3;

        int combo, until, energy, dash, skill, evade, perfect;
        Arsenal last;

        int count(int now) {
            return now < until ? combo : 0;
        }

        void charge(int amount) {
            energy = Math.min(100, energy + amount);
        }

        /** Fills the ultimate by itself outside a fight. True on the tick it becomes ready. */
        boolean rest(int now) {
            if (energy >= 100 || now % REST != 0) return false;
            charge(1);
            return energy >= 100;
        }

        int hit(int now) {
            combo = count(now) + 1;
            until = now + 9;
            charge(combo % 3 == 0 ? 16 : 9);
            return (combo - 1) % 3 + 1;
        }

        boolean spend() {
            if (energy < 100) return false;
            energy = 0;
            return true;
        }
    }
}
