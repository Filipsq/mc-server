package pl.mchosting.server.legendy;

import java.util.List;
import pl.mchosting.server.legendy.Wilds.Cave;
import pl.mchosting.server.legendy.Wilds.Shape;

/**
 * The rules of a room where the party guards a crystal (Fiq 2026-12-24: "powinien być taki większy i fale z każdej
 * strony nadchodzą i trzeba bronić go"): every wave comes from all four sides at once, most of its enemies go
 * straight for the crystal, and only blows that really reach it hurt it. Places are offsets from the middle of the
 * room, x east and z south. No Bukkit here; what players see of the crystal is up to {@link CrystalHeart}.
 */
final class Siege {
    /** What the party is told on its way in. */
    static final String HINT = "Broń kryształu • fale idą z każdej strony";

    /** Full health of the crystal: its label and bar show it in percent. */
    static final int HEALTH = 100;
    /** Frames between the arrows on the floor and the first enemy of a wave (2.5 s). */
    static final int WARNING = 10;
    /** A wave left alone this long is joined by the next one anyway (24 s). */
    static final int PATIENCE = 96;
    /** Nobody comes closer to the middle than this: there stands the base of the crystal. */
    static final double KEEP = 2;
    /** Where those who strike the crystal with a blade stop, and from how far they still reach it. */
    static final double HOLD = 2.5, REACH = 3.5;
    /** How much faster than after a player enemies go for the crystal, so that some of a wave get there. */
    static final double HURRY = 1.35;
    /** Frames an enemy hit during its blow at the crystal needs to start it over. */
    static final int STAGGER = 5;
    /** The smaller stones round the great one; one breaks off for every fifth of the health. */
    static final int SHARDS = 5;

    /** How close a player has to come to draw an enemy off the crystal, and how far to leave for it to go back. */
    private static final double DRAW = 4, RETURN = 6.5;

    private static final double SIDE_STEP = 3;

    private Siege() {}

    /** The side the i-th enemy of a wave comes from: 0 east, 1 north, 2 west, 3 south. */
    static int side(int wave, int i) {
        return Math.floorMod(i + wave, 4);
    }

    /** The angle of a side, counted like in {@link Entrance#leap}: 0 east, a quarter turn north. */
    static double angle(int side) {
        return side * Math.PI / 2;
    }

    /**
     * How the i-th enemy of a wave comes in: out of a cave on its side, or, where there is none, the way its region
     * likes best, off the cliffs or out of the ground.
     *
     * @param start the frame the first ones move
     */
    static Entrance entrance(Shape shape, int region, int wave, int i, int start) {
        int side = side(wave, i), row = i / 4;
        // Those of one side come one after another, next to each other and not through each other.
        int begin = start + 2 * row;
        int places = (row + 1) / 2;
        double aside = SIDE_STEP * (row % 2 == 0 ? places : -places);
        List<Cave> dens =
                shape.dens().stream().filter(cave -> side(cave) == side).toList();
        if (!dens.isEmpty() && row % 2 == 0) return Entrance.cave(dens.get(wave % dens.size()), row, begin);
        double angle = angle(side), dx = Math.cos(angle), dz = -Math.sin(angle), r = 5;
        if (Entrance.way(region, wave + side, i) == Entrance.Way.LEAP)
            return Entrance.leap(shape, angle + Math.atan2(aside, 14), region, begin);
        while (shape.edge(dx * (r + .25) - dz * aside, dz * (r + .25) + dx * aside) < -2.5) r += .25;
        return Entrance.burrow(dx * r - dz * aside, dz * r + dx * aside, begin);
    }

    /** The side of the room a cave lies on. */
    static int side(Cave cave) {
        return cave.dx() > 0 ? 0 : cave.dz() < 0 ? 1 : cave.dx() < 0 ? 2 : 3;
    }

    /**
     * Whether an enemy goes for the crystal now. Assassins and trackers hunt players, a treasurer runs from them; the
     * heavy ones and the bomber let nothing distract them, and the rest turn on a player who stands close.
     *
     * @param player blocks to the nearest player
     * @param now whether it was going for the crystal until now
     */
    static boolean raids(int role, double player, boolean now) {
        return switch (role) {
            case 3, 6, 8 -> false;
            case 0, 4, 5 -> true;
            default -> player > (now ? DRAW : RETURN);
        };
    }

    /** What one blow takes off the crystal. */
    static int damage(int role) {
        return switch (role) {
            case 1, 2, 7 -> 3;
            case 4 -> 15;
            case 0, 5 -> 6;
            default -> 5;
        };
    }

    /** Whether a hit breaks off the blow this enemy is preparing: not of a shield bearer, a bomber or a berserker. */
    static boolean staggers(int role) {
        return role != 0 && role != 4 && role != 5;
    }

    /** How badly the crystal is cracked: 0 whole to 3 almost broken. */
    static int cracks(int health) {
        return health > 75 ? 0 : health > 50 ? 1 : health > 25 ? 2 : 3;
    }

    /** How many of the smaller stones are left. */
    static int shards(int health) {
        return Math.clamp((health * SHARDS + HEALTH - 1) / HEALTH, 0, SHARDS);
    }

    /** Whether the next wave sets out. */
    static boolean due(int alive, int size, int elapsed) {
        return alive <= Math.max(1, size / 4) || elapsed >= PATIENCE;
    }

    /** Enemy kinds of the three waves of a round room, which has {@code count} enemies in all. */
    static int[][] waves(int level, int wave, int count) {
        int[][] roles = new int[3][];
        int next = 0;
        for (int n = 0; n < roles.length; n++) {
            roles[n] = new int[count / 3 + (n < count % 3 ? 1 : 0)];
            for (int i = 0; i < roles[n].length; i++) roles[n][i] = Route.role(level, wave, next++);
        }
        return roles;
    }

    /** Crystals for a party whose crystal lasted: half of what the room itself gives, and never less than before. */
    static int reward(int zone, int prize) {
        return Math.max(15 * (zone + 1), prize / 2);
    }

    /**
     * A step that would lead into the base goes round it instead, the shorter way.
     *
     * @return where the step ends, as x and z
     */
    static double[] around(double x, double z, double toX, double toZ) {
        if (Math.hypot(toX, toZ) >= KEEP) return new double[] {toX, toZ};
        double step = Math.hypot(toX - x, toZ - z), way = x * (toZ - z) - z * (toX - x) < 0 ? -1 : 1;
        double angle = Math.atan2(z, x) + way * step / KEEP;
        return new double[] {KEEP * Math.cos(angle), KEEP * Math.sin(angle)};
    }
}
