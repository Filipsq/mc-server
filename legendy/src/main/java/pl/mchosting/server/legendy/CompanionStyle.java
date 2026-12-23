package pl.mchosting.server.legendy;

import pl.mchosting.server.legendy.act.Strikes;

/**
 * How a companion fights (Fiq 2026-12-23: "Każdy kompan powinien posiadać własny profil zachowania"): where it waits for
 * its turn and from which side it goes for the enemy. Taken from what its attack does, class by class. Pure.
 */
enum CompanionStyle {
    /** Beside a boss, on the side of its player, but never in front of it. */
    TANK(84, 0, 75),
    /** Next to its player, in from the flank and back again. */
    MELEE(86, .2, 60),
    /** The same, but it gets behind the enemy. */
    ASSASSIN(94, .4, 115),
    /** Off to the side, with a clear line to the enemy. */
    RANGED(98, 1, 50),
    /** A step further back, where it can take its time. */
    MAGE(116, .9, 50),
    /** Behind the shoulder of its player. */
    SUPPORT(138, 0, 50),
    /** Over the shoulders of its player, in from the side. */
    FLYING(0, 0, 70);

    /** Degrees round from where its player looks to its place, and how much further out than the others it stands. */
    final double angle, out;

    /** Degrees round the enemy, counted from its player, at which it strikes at least. */
    final double flank;

    CompanionStyle(double angle, double out, double flank) {
        this.angle = angle;
        this.out = out;
        this.flank = flank;
    }

    /** Whether it gives way to an enemy that comes close. */
    boolean shy() {
        return this == RANGED || this == MAGE || this == SUPPORT;
    }

    /** Its plain blow between two big attacks. */
    Strikes.Kind strike() {
        return switch (this) {
            case TANK -> Strikes.Kind.SLAM;
            case MELEE -> Strikes.Kind.SWING;
            case ASSASSIN -> Strikes.Kind.SLASH;
            case FLYING -> Strikes.Kind.SWOOP;
            case RANGED, MAGE, SUPPORT -> Strikes.Kind.THROW;
        };
    }

    private static final CompanionStyle[] FIRST = {
        TANK, SUPPORT, MAGE, ASSASSIN, RANGED, FLYING, SUPPORT, MAGE, MELEE, TANK, FLYING, MAGE, MAGE, MELEE, MAGE
    };

    /** Wolf, bee, axolotl, slime, owl, fox, turtle, spider, bat, golem, ronin, sorceress, monk, huntress, master. */
    private static final CompanionStyle[] CLASSES = {
        MELEE, SUPPORT, MAGE, MELEE, FLYING, ASSASSIN, SUPPORT, MELEE, FLYING, TANK, ASSASSIN, MAGE, MELEE, RANGED, MAGE
    };

    /** From Walgar to the dragon's den. */
    private static final CompanionStyle[] ULTIMATES = {
        FLYING, MAGE, FLYING, MELEE, ASSASSIN, MELEE, RANGED, MELEE, TANK, TANK, FLYING, TANK, SUPPORT, MELEE, RANGED
    };

    static CompanionStyle of(int hero) {
        if (hero >= Roster.ULTIMATE) return ULTIMATES[hero - Roster.ULTIMATE];
        if (CompanionOrbit.flies(hero)) return FLYING;
        return hero < Roster.GROUP ? FIRST[hero] : CLASSES[hero % Roster.GROUP];
    }

    /**
     * The post of a companion in a fight.
     *
     * @param side 1 on the right of its player, -1 on the left
     * @param rank 0 for the first of its side, 1 for the next one
     */
    record Post(CompanionStyle style, int side, int rank) {}

    /** The posts of a team: those that fight up close get the sides, the others stand behind them. */
    static Post[] posts(java.util.List<Integer> team) {
        Post[] posts = new Post[team.size()];
        int walkers = 0, birds = 0;
        for (CompanionStyle style : values())
            for (int i = 0; i < posts.length; i++) {
                if (of(team.get(i)) != style) continue;
                int taken = walkers + birds, side = taken % 2 == 0 ? 1 : -1;
                posts[i] = new Post(style, side, (style == FLYING ? birds++ : walkers++) / 2);
            }
        return posts;
    }
}
