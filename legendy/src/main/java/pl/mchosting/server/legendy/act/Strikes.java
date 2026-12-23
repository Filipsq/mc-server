package pl.mchosting.server.legendy.act;

import java.util.List;
import java.util.Map;
import pl.mchosting.server.legendy.vfx.Timeline;

/**
 * The plain blows of the companions, between their big attacks (Fiq 2026-12-23: "żeby nadal gdzieś tam te autoataki były
 * widoczne, szczególnie tych postaci melee"): those that fight up close run to the enemy, strike it once and are back at
 * once, the others throw something from where they stand. They are moves only; what they do to the enemy is counted
 * where they are called for. Pure data.
 */
public final class Strikes {
    /**
     * How a companion strikes. An enemy that is hit flashes until the next room frame, five ticks apart and counted from
     * the same moment as the blow: so none lands right before one.
     */
    public enum Kind {
        /** A swing of the weapon or a pounce. */
        SWING(20, 11),
        /** Quickly in, once round itself, out again. */
        SLASH(17, 7),
        /** Up on its toes and down on the enemy with its whole weight. */
        SLAM(20, 11),
        /** Down from the air. */
        SWOOP(20, 11),
        /** Something thrown from where it stands. */
        THROW(12, 3);

        /** The tick on which it is back in its place, and the one on which the blow lands or the shot leaves. */
        public final int end, lands;

        Kind(int end, int lands) {
            this.end = end;
            this.lands = lands;
        }

        /** Whether it goes to the enemy. */
        public boolean runs() {
            return this != THROW;
        }
    }

    private static final Timeline NOTHING = new Timeline("strike", List.of());

    /** Both hands of every kind; nothing in them changes. */
    private static final Act[][] ACTS = new Act[Kind.values().length][2];

    static {
        for (Kind kind : Kind.values())
            for (int hand = 0; hand < 2; hand++) ACTS[kind.ordinal()][hand] = act(kind, hand);
    }

    /** @param other whether it strikes with its other hand this time */
    public static Act of(Kind kind, boolean other) {
        return ACTS[kind.ordinal()][other ? 1 : 0];
    }

    private static Act act(Kind kind, int hand) {
        return new Act(
                "",
                "",
                0xFFFFFF,
                0xFFFFFF,
                1,
                kind.end,
                kind == Kind.SLASH ? .4 : .2,
                List.of(new Act.Hit(kind.lands, 1, false)),
                Track.parse(keys(kind, hand == 0 ? "arm" : "arm2", hand == 0 ? 1 : -1), kind.end),
                List.of(),
                NOTHING,
                List.of(),
                NOTHING,
                List.of(),
                NOTHING,
                List.of(),
                NOTHING,
                NOTHING);
    }

    /** Channels a companion has no part for do nothing, so one list is for all with two legs, four or none. */
    private static List<Map<String, Object>> keys(Kind kind, String arm, int side) {
        return switch (kind) {
            case SWING ->
                List.of(
                        Map.of("t", 2, "lean", 12, "way", .06),
                        Map.of("t", 7, "lean", 12, "up", 0),
                        Map.of(
                                "t", 9, "way", .97, arm, 165, "lean", -16, "up", .25, "legs", 32, "head", -15, "jaw",
                                30),
                        Map.of(
                                "t", 11, "way", 1, arm, 30, "lean", 28, "up", 0, "fwd", .25, "yaw", 16 * side, "ease",
                                "in"),
                        Map.of("t", 12, "way", 1, "lean", 24, "fwd", .2, "legs", 0, "head", 5, "jaw", 0));
            case SLASH ->
                List.of(
                        Map.of("t", 2, "lean", 18, "way", .1),
                        Map.of("t", 5, "arms", 95, "open", 50, "yaw", -40 * side, "tall", .85),
                        Map.of("t", 6, "way", 1),
                        Map.of("t", 7, "fwd", .2),
                        Map.of("t", 9, "way", 1, "yaw", 360 * side, "tall", 1, "lean", 12, "fwd", .1, "ease", "out"));
            case SLAM ->
                List.of(
                        Map.of("t", 2, "lean", 8, "way", .06),
                        Map.of("t", 6, "lean", 10, "up", 0, "arms", 40, "tall", 1),
                        Map.of("t", 9, "way", .94, "tall", 1.14, "lean", -16, "arms", 170, "up", .35, "jaw", 25),
                        Map.of(
                                "t", 11, "way", 1, "tall", .82, "lean", 24, "arms", 30, "up", 0, "fwd", .12, "ease",
                                "in"),
                        Map.of("t", 12, "way", 1, "tall", .86, "lean", 22, "jaw", 0));
            case SWOOP ->
                List.of(
                        Map.of("t", 3, "up", .45, "lean", -14, "wings", 35, "way", .08),
                        Map.of("t", 9, "way", .97, "up", .3, "lean", 10),
                        Map.of(
                                "t", 11, "way", 1, "up", 0, "lean", 32, "wings", -15, "fwd", .2, "legs", 25, "roll",
                                12 * side),
                        Map.of("t", 12, "way", 1, "lean", 24, "wings", 5),
                        Map.of("t", 15, "lean", -10, "wings", 25, "roll", 0, "fwd", 0));
            case THROW ->
                List.of(
                        Map.of("t", 2, arm, 150, "lean", -10, "tall", .94, "head", -10, "jaw", 20),
                        Map.of("t", 4, arm, 75, "lean", 14, "tall", 1.04, "fwd", .1, "head", 8, "ease", "out"),
                        Map.of("t", 7, arm, 60, "lean", 4, "tall", 1, "fwd", 0, "head", 0, "jaw", 0));
        };
    }

    private Strikes() {}
}
