package pl.mchosting.server.legendy;

import pl.mchosting.server.legendy.vfx.Quality;

/**
 * How a player wants to see companions (Fiq 2026-12-23, "Ustawienia kompanów") and other players (2026-12-24). Nothing
 * here changes what anybody does in a fight: one that is not shown hits as hard and as often. Pure; saved as one number.
 *
 * @param bulk how large the player's own companions are, for everybody who sees them
 * @param own how the player sees their own companions
 * @param around whom of the others the player sees
 * @param effects how much of the effects of companions the player sees, or null for as much as of everything else
 * @param outline whether the player's companions with stars have a glowing outline, for everybody
 * @param idle whether the player's companions do something of their own while they stand about
 * @param gentle whether the effects of companions are simpler while a boss is fought
 * @param camera whether companions make room for the player's camera
 */
record CompanionSettings(
        Bulk bulk,
        Own own,
        Around around,
        Quality effects,
        boolean outline,
        boolean idle,
        boolean gentle,
        boolean camera) {
    /** How large companions are. */
    enum Bulk {
        USUAL(1),
        SMALL(.75),
        LARGE(1.15);

        /** The share of their usual size. */
        final double share;

        Bulk(double share) {
            this.share = share;
        }
    }

    /** When a player sees their own companions. */
    enum Own {
        /** Always; half see-through when they are in the way. */
        DYNAMIC,
        /** Always, and never see-through for this player's sake. */
        SOLID,
        /** Only while they use an ability. */
        CASTING,
        NEVER
    }

    /** Whom of the others a player sees ({@link Sight}). */
    enum Around {
        /** Other players and their companions. */
        ALL,
        /** Other players without their companions. */
        PLAYERS,
        NOBODY;

        /** What the next click on the hotbar chooses. */
        Around next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    /** As it is for everybody who never opened the window. */
    static final CompanionSettings USUAL =
            new CompanionSettings(Bulk.USUAL, Own.DYNAMIC, Around.ALL, null, true, true, true, true);

    /** How far away the companions of others are not shown any more, and from where they are again, in blocks. */
    static final double FAR = 48, BACK = 40;

    /** Nobody sees a companion from this far away, whatever they chose: the game does not send it any more. */
    static final double GONE = 160;

    /** Reads the saved number; 0, and anything that makes no sense, is the usual. */
    static CompanionSettings read(int saved) {
        return new CompanionSettings(
                pick(Bulk.values(), saved),
                pick(Own.values(), saved >> 2),
                // The choice of two (their companions or not) is older than the one of three.
                (saved >> 11 & 1) != 0 ? Around.NOBODY : (saved >> 4 & 1) != 0 ? Around.PLAYERS : Around.ALL,
                switch (saved >> 5 & 3) {
                    case 1 -> Quality.LOW;
                    case 2 -> Quality.HIGH;
                    case 3 -> Quality.ULTRA;
                    default -> null;
                },
                (saved >> 7 & 1) == 0,
                (saved >> 8 & 1) == 0,
                (saved >> 9 & 1) == 0,
                (saved >> 10 & 1) == 0);
    }

    private static <T> T pick(T[] of, int bits) {
        return of[(bits & 3) < of.length ? bits & 3 : 0];
    }

    /** The number to save. */
    int save() {
        return bulk.ordinal()
                | own.ordinal() << 2
                | off(around == Around.ALL) << 4
                | (effects == null ? 0 : effects.tier()) << 5
                | off(outline) << 7
                | off(idle) << 8
                | off(gentle) << 9
                | off(camera) << 10
                | off(around != Around.NOBODY) << 11;
    }

    private static int off(boolean on) {
        return on ? 0 : 1;
    }

    /**
     * How much of the effects of companions the player sees.
     *
     * @param usual how much they see of everything else
     * @param boss whether a boss is fought right now
     */
    Quality effects(Quality usual, boolean boss) {
        Quality chosen = effects == null ? usual : effects;
        return boss && gentle ? chosen.simpler() : chosen;
    }

    /**
     * Whether the player sees a companion at all, wherever their camera is.
     *
     * @param mine whether it is their own
     * @param casts whether it uses an ability right now
     * @param away how far away it is, in blocks
     * @param was whether the player did not see it until now
     */
    boolean shows(boolean mine, boolean casts, double away, boolean was) {
        if (!mine) return around == Around.ALL && away < (was ? BACK : FAR);
        return switch (own) {
            case DYNAMIC, SOLID -> true;
            case CASTING -> casts;
            case NEVER -> false;
        };
    }

    /** Whether a companion turns half see-through when it is in the way of this player. */
    boolean yields(boolean mine) {
        return camera && !(mine && own == Own.SOLID);
    }

    CompanionSettings with(Bulk next) {
        return new CompanionSettings(next, own, around, effects, outline, idle, gentle, camera);
    }

    CompanionSettings with(Own next) {
        return new CompanionSettings(bulk, next, around, effects, outline, idle, gentle, camera);
    }

    CompanionSettings with(Quality next) {
        return new CompanionSettings(bulk, own, around, next, outline, idle, gentle, camera);
    }

    CompanionSettings with(Around next) {
        return new CompanionSettings(bulk, own, next, effects, outline, idle, gentle, camera);
    }

    CompanionSettings outline(boolean next) {
        return new CompanionSettings(bulk, own, around, effects, next, idle, gentle, camera);
    }

    CompanionSettings idle(boolean next) {
        return new CompanionSettings(bulk, own, around, effects, outline, next, gentle, camera);
    }

    CompanionSettings gentle(boolean next) {
        return new CompanionSettings(bulk, own, around, effects, outline, idle, next, camera);
    }

    CompanionSettings camera(boolean next) {
        return new CompanionSettings(bulk, own, around, effects, outline, idle, gentle, next);
    }
}
