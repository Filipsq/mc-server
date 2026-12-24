package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.joml.Matrix3d;
import org.joml.Vector3d;
import pl.mchosting.server.api.Outfit;
import pl.mchosting.server.legendy.combat.ArmorSet;

/**
 * How the parts of the armour that hang on the body move: a robe flies behind a runner, a heart beats, crystals circle.
 * Every set shows the power it gives (Fiq 2026-12-23), and for a moment shows it more when that power was used
 * ({@link #flare}). No Bukkit here: {@link ArmorLook} tells what the player does and passes the poses on.
 */
final class ArmorMotion {
    /**
     * A model that hangs on the body, made by {@code resourcepack/legendy_armor.py}.
     *
     * @param x where its middle belongs, in the measures of {@link Outfit.Pose}
     * @param size of its display
     * @param own the wearer has a copy without the sides that would ever look at their eyes
     * @param behind it is on the back
     */
    record Mount(ArmorSet set, String part, double x, double y, double z, double size, boolean own, boolean behind) {
        String model() {
            return "legendy/zbroja/" + set.id() + "_" + part;
        }

        /** Shows only on a complete set. */
        boolean aura() {
            return AURA.contains(part);
        }

        /** How many of this model are on the body. */
        int copies() {
            return part.equals("blade") ? BLADES : 1;
        }

        /** Always turned to whoever looks at it. */
        boolean facing() {
            return part.startsWith("spark");
        }
    }

    /**
     * The next move of a part.
     *
     * @param rest ticks until the move after it, or {@link #STILL} for a part that never moves
     */
    record Step(Outfit.Pose pose, int rest) {}

    static final int STILL = -1;

    private static final Set<String> AURA =
            Set.of("crystals", "spores1", "spores2", "spark1", "spark2", "spark3", "blade");
    private static final int BLADES = 6;

    /** Blocks a sprinting player covers in a tick; more than {@link #LEAP} is a teleport. */
    private static final double SPRINT = 0.28;

    private static final double LEAP = 2;
    /** Blocks a player falls in a tick when cloth is torn up by the wind as much as by a sprint. */
    private static final double DIVE = 0.7;
    /** Ticks the power shows after it was used. */
    private static final int FLARE = 16;

    /** Ticks between two moves of a loose part: of somebody who runs or fights, and of somebody at rest. */
    private static final int BUSY = 2, CALM = 6;

    /** One beat of the heart: ticks to each size of it, and how much larger than at rest it is then. */
    private static final int[] BEAT_TICKS = {4, 4, 4, 20};

    private static final double[] BEAT = {.22, .05, .19, 0};

    /** Where each spark strikes, seen by whoever looks at the player: always before the body, never in the own view. */
    private static final double[][] SPARKS = {{6.4, 18, -3}, {-6.6, 17, -2.4}, {3, 5, -4}};

    private final Random random;
    private int time;
    private double pace, flare, sway, spin;

    ArmorMotion(Random random) {
        this.random = random;
    }

    /** Reads {@code zbroja/modele.txt}. */
    static Map<ArmorSet, List<Mount>> parse(List<String> lines) {
        Map<ArmorSet, List<Mount>> mounts = new EnumMap<>(ArmorSet.class);
        for (String line : lines) {
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] words = line.split(" ");
            ArmorSet set = ArmorSet.valueOf(words[0].toUpperCase(java.util.Locale.ROOT));
            double[] numbers =
                    Arrays.stream(words, 2, 6).mapToDouble(Double::parseDouble).toArray();
            List<String> flags = List.of(words).subList(6, words.length);
            mounts.computeIfAbsent(set, s -> new ArrayList<>())
                    .add(new Mount(
                            set,
                            words[1],
                            numbers[0],
                            numbers[1],
                            numbers[2],
                            numbers[3],
                            flags.contains("own"),
                            flags.contains("behind")));
        }
        return mounts;
    }

    /**
     * A tick passes.
     *
     * @param walked blocks the player moved over the ground in it
     * @param fallen blocks they came down
     */
    void tick(double walked, double fallen) {
        time++;
        double wind = Math.max(walked > LEAP ? 0 : walked / SPRINT, fallen > LEAP ? 0 : fallen / DIVE);
        pace += (Math.clamp(wind, 0, 1) - pace) * .2;
        if (pace < .01) pace = 0;
        flare = Math.max(0, flare - 1.0 / FLARE);
        // Counted up, because a wave whose length changed would jump.
        sway += swaying();
        spin += spinning();
    }

    private double swaying() {
        return .13 + .3 * pace;
    }

    private double spinning() {
        return .055 + .12 * flare;
    }

    /** The power of the armour was just used. */
    void flare() {
        flare = 1;
    }

    /** True while the player runs, falls or has just used the power of the armour: its parts move all the time. */
    boolean busy() {
        return pace > 0 || flare > 0;
    }

    /**
     * Where a part goes now.
     *
     * @param copy which of its {@link Mount#copies}
     * @param own whether it is the copy the wearer sees: a cape that flies high behind them would show them its outside,
     *     the side they are to see from behind only, so theirs stays lower ({@code moves()} in legendy_armor.py)
     */
    Step next(Mount mount, int copy, boolean own) {
        int wait = busy() ? BUSY : CALM;
        double t = time + wait, swing = Math.sin(sway + wait * swaying());
        return switch (mount.part) {
            case "tails" -> {
                double high = pace * (own ? .06 : .95);
                yield new Step(hinged(mount, 12.8, 3.4, -(.04 + high) - swing * (.025 + .09 * high), wait), wait);
            }
            case "cape" -> {
                double high = pace * (own ? .24 : .85);
                yield new Step(hinged(mount, 23.4, 3.6, -(.05 + high) - swing * (.03 + .08 * high), wait), wait);
            }
            case "ends" -> new Step(hinged(mount, 22, 6, -.9 * pace + swing * .05 * (1 + 3 * pace), wait), wait);
            case "ribbon" -> {
                double lift = Math.sin(t * .09) * .45;
                yield new Step(
                        pose(mount, new Vector3d(0, lift, 0), new Vector3d(), Math.sin(t * .06) * .03, 0, 0, 1, wait),
                        wait);
            }
            case "heart" -> {
                int beat = 0, left = time % Arrays.stream(BEAT_TICKS).sum();
                while (left >= BEAT_TICKS[beat]) left -= BEAT_TICKS[beat++];
                int ticks = BEAT_TICKS[beat] - left;
                Vector3d middle = new Vector3d(0, 19.7, -4);
                yield new Step(
                        pose(mount, middle, middle, 0, 0, 0, 1 + BEAT[beat] * (1 + flare), Math.min(ticks, 8)), ticks);
            }
            case "crystals" -> {
                Vector3d ring = new Vector3d(0, 14, 0);
                Vector3d at = new Vector3d(ring).add(0, Math.sin(t * .08) * .8 + 3 * flare, 0);
                double turn = (spin + wait * spinning()) % (2 * Math.PI);
                yield new Step(pose(mount, at, ring, 0, turn, 0, 1 + .35 * flare, wait), wait);
            }
            case "spores1", "spores2" -> spores(mount, mount.part.endsWith("1") ? 0 : .5, wait);
            case "blade" -> {
                double k = copy - (BLADES - 1) / 2.0, open = .3 + .7 * flare;
                double out = 8.2 + 3.4 * open + Math.sin(t * .09 + copy * .8) * .5;
                Vector3d hub = new Vector3d(0, 19, 7.4 - .5 * Math.abs(k));
                yield new Step(
                        pose(mount, hub, new Vector3d(0, -out, 0), -.1, 0, -k * (.2 + .21 * open), 1, wait), wait);
            }
            case "spark1", "spark2", "spark3" -> spark(mount, mount.part.charAt(5) - '1');
            default -> new Step(pose(mount, new Vector3d(), new Vector3d(), 0, 0, 0, 1, 0), STILL);
        };
    }

    /** A ring that rises around the player and opens on the way. It starts and ends so small that the body hides it. */
    private Step spores(Mount mount, double start, int wait) {
        double now = (time * .011 + start) % 1, then = now + wait * .011;
        if (then >= 1) return new Step(ring(mount, 0, 0), 1);
        return new Step(ring(mount, then, wait), wait);
    }

    private Outfit.Pose ring(Mount mount, double way, int ticks) {
        double size = Math.max(.02, Math.pow(Math.sin(way * Math.PI), .6)) * (1 + .3 * flare);
        double turn = ((time + ticks) * .02) % (2 * Math.PI);
        return pose(mount, new Vector3d(0, 2 + 15 * way, 0), new Vector3d(), 0, turn, 0, size, ticks);
    }

    /** Lightning that strikes here and there, more often around a runner, and everywhere right after a dodge. */
    private Step spark(Mount mount, int which) {
        int wait = flare > 0 ? 3 : 5 + random.nextInt(4);
        if (random.nextDouble() > .3 + .65 * Math.max(pace, flare))
            return new Step(pose(mount, new Vector3d(0, 14, 0), new Vector3d(), 0, 0, 0, .001, 0), wait);
        double[] spot = SPARKS[which];
        Vector3d at = new Vector3d(
                spot[0] + 3 * (random.nextDouble() - .5),
                spot[1] + 4 * (random.nextDouble() - .5),
                spot[2] + 2 * (random.nextDouble() - .5));
        double tilt = 1.6 * (random.nextDouble() - .5), size = .75 + .5 * random.nextDouble() + .3 * flare;
        return new Step(pose(mount, at, new Vector3d(), 0, 0, tilt, size, 0), wait);
    }

    /** Hangs on a line from side to side at the height {@code y}, and is swung around it. */
    private static Outfit.Pose hinged(Mount mount, double y, double z, double turn, int ticks) {
        Vector3d hinge = new Vector3d(0, y, z);
        return pose(mount, hinge, hinge, turn, 0, 0, 1, ticks);
    }

    /**
     * Turns and sizes a part around the point {@code from} of the figure it was made for, and brings that point to
     * {@code to}.
     */
    private static Outfit.Pose pose(
            Mount mount, Vector3d to, Vector3d from, double turnX, double turnY, double turnZ, double size, int ticks) {
        Vector3d middle = new Vector3d(mount.x, mount.y, mount.z).sub(from).mul(size);
        new Matrix3d().rotateX(turnX).rotateY(turnY).rotateZ(turnZ).transform(middle);
        middle.add(to);
        return new Outfit.Pose(middle.x, middle.y, middle.z, turnX, turnY, turnZ, mount.size * size, ticks);
    }
}
