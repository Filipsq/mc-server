package pl.mchosting.server.legendy;

import java.util.List;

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

    /** The first element of a companion; an ultimate one has more ({@link #all}). */
    static Affinity of(int hero) {
        Ultimate ultimate = Ultimate.of(hero);
        if (ultimate != null) return ultimate.elements.getFirst();
        return switch (hero % Roster.GROUP) {
            case 0, 2, 14 -> ICE;
            case 1, 7 -> WIND;
            case 3, 10, 11 -> FIRE;
            case 4, 9 -> STORM;
            case 5, 13 -> SHADOW;
            default -> WATER;
        };
    }

    /** Every element of a companion: it counts for the synergies of all of them. */
    static List<Affinity> all(int hero) {
        Ultimate ultimate = Ultimate.of(hero);
        return ultimate != null ? ultimate.elements : List.of(of(hero));
    }

    boolean in(int hero) {
        return all(hero).contains(this);
    }

    /** Whether the team has the trio of this element. */
    boolean trio(Roster r) {
        return r.team.stream().filter(this::in).count() >= 3;
    }

    static String summary(Roster r) {
        String active = java.util.Arrays.stream(values())
                .filter(a -> a.trio(r))
                .map(a -> a.trio + " • " + a.bonus)
                .collect(java.util.stream.Collectors.joining(", "));
        return "Trio • " + (active.isEmpty() ? "wybierz 3 pomocników jednego żywiołu" : active);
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

        /** Whether two different companions make this pair: one brings the one element, the other the other. */
        boolean matches(int x, int y) {
            return x != y && (a.in(x) && b.in(y) || b.in(x) && a.in(y));
        }
    }

    static final class Link {
        /** The companion whose ability came last, or -1 when a pair has just used it up. */
        int previous = -1;

        int deadline;

        Pair trigger(int current, int now) {
            if (now <= deadline && previous >= 0)
                for (Pair p : Pair.values())
                    if (p.matches(previous, current)) {
                        previous = -1;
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
        for (Affinity element : all(hero))
            if (element.trio(r))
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
