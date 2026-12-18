package pl.mchosting.server.legendy;

enum Affinity {
    FIRE("Ogień", "Pożoga", "podpalenie"),
    WIND("Wiatr", "Podmuch", "energia"),
    WATER("Woda", "Fala", "leczenie"),
    STORM("Piorun", "Napięcie", "znak"),
    ICE("Lód", "Szron", "zamrożenie"),
    SHADOW("Cień", "Echo", "dodatkowy cios");
    final String label, trio, bonus;

    Affinity(String label, String trio, String bonus) {
        this.label = label;
        this.trio = trio;
        this.bonus = bonus;
    }

    static Affinity of(int hero) {
        return switch (hero % Roster.GROUP) {
            case 0, 2, 14 -> ICE;
            case 1, 7 -> WIND;
            case 3, 10, 11 -> FIRE;
            case 4, 9 -> STORM;
            case 5, 13 -> SHADOW;
            default -> WATER;
        };
    }

    static Affinity trio(Roster r) {
        for (Affinity element : values())
            if (r.team.stream().filter(id -> of(id) == element).count() >= 3) return element;
        return null;
    }

    static String summary(Roster r) {
        Affinity a = trio(r);
        return a == null ? "Trio • wybierz 3 pomocników jednego żywiołu" : "Trio • " + a.trio + " • " + a.bonus;
    }

    enum Pair {
        TORNADO(FIRE, WIND, "Ogniste tornado"),
        CHAIN(WATER, STORM, "Łańcuch burzy"),
        ECLIPSE(ICE, SHADOW, "Mroźna otchłań");
        final Affinity a, b;
        final String name;

        Pair(Affinity a, Affinity b, String name) {
            this.a = a;
            this.b = b;
            this.name = name;
        }

        boolean matches(Affinity x, Affinity y) {
            return x == a && y == b || x == b && y == a;
        }
    }

    static final class Link {
        Affinity previous;
        int deadline;

        Pair trigger(Affinity current, int now) {
            if (now <= deadline)
                for (Pair p : Pair.values())
                    if (p.matches(previous, current)) {
                        previous = null;
                        return p;
                    }
            previous = current;
            deadline = now + 16;
            return null;
        }
    }

    static int cooldown(Roster r, int hero) {
        return (hero / Roster.GROUP == 9 ? 20 : 24) - (r.stars[hero] >= 2 ? 4 : 0);
    }

    static void enhance(Battle b, Roster r, int hero, Arsenal.Chain chain, Pair pair) {
        int tier = r.stars[hero], power = r.power(hero);
        if (tier >= 1) chain.charge(3);
        if (tier >= 3) b.marks++;
        if (tier >= 4) b.shield = Math.min(35, b.shield + 6);
        if (tier >= 5) b.enemy -= power;
        Affinity element = of(hero);
        if (element == trio(r))
            switch (element) {
                case FIRE -> {
                    b.burn = b.fire > 0 ? Math.max(b.burn, power) : power;
                    b.fire = Math.max(3, b.fire);
                }
                case WIND -> chain.charge(12);
                case WATER -> b.health = Math.min(100, b.health + 7);
                case STORM -> b.marks++;
                case ICE -> b.freeze = Math.min(5, b.freeze + 1);
                case SHADOW -> b.enemy -= power * 2;
            }
        if (pair == null) return;
        switch (pair) {
            case TORNADO -> b.enemy -= power * 3;
            case CHAIN -> {
                b.enemy -= power * 2;
                b.marks += 2;
            }
            case ECLIPSE -> {
                b.freeze = Math.min(5, b.freeze + 2);
                b.shield = Math.min(35, b.shield + 10);
            }
        }
    }
}
