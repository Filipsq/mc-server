package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The small fish in groundbait and under a {@link Flock}: little crowds of them circle in the water, and now and then one
 * leaps out of it. Only numbers, like every {@link Act}.
 */
final class Fry {

    /** Different fish that leap. */
    static final int LEAPERS = 3;

    /** Ticks in which they come and in which they go. */
    private static final int COMES = 160;

    private static final int GOES = 100;

    /** Ticks for which one word for quiet holds, and those of which everybody knows already what comes. */
    static final int HUSH = 20;

    private static final int KNOWN = 3;

    private final double reach;
    private final int crowds;
    private final int seed;
    private final int end;
    private final List<Species> leapers;
    private final List<Act.Role> roles = new ArrayList<>();

    /** None begins to leap from the first of these ages to the second one. */
    private double quietFrom = Double.NEGATIVE_INFINITY;

    private double quietTo = Double.NEGATIVE_INFINITY;

    /** When the last leap of every fish would have begun that was called off: it must not turn up in the air. */
    private final double[] off = new double[LEAPERS];

    Fry(Island island, double reach, int seed, int end) {
        this(island, reach, seed, end, false);
    }

    /**
     * @param reach half as wide as the place, in blocks
     * @param end the age at which everything is gone
     * @param sleepy none of them leaps
     */
    Fry(Island island, double reach, int seed, int end, boolean sleepy) {
        this.reach = reach;
        this.seed = seed;
        this.end = end;
        crowds = Math.clamp(Math.round(reach / 2.4), 2, 6);
        leapers = Arrays.stream(Species.values())
                .filter(fish -> fish.island == island && fish.rarity == Rarity.ZWYKLA && !fish.flat && fish.tail >= 7)
                .limit(sleepy ? 0 : LEAPERS)
                .toList();
        for (int part = 0; part < crowds; part++) {
            roles.add(new Act.Role("ryby_srebrne_" + (1 + part % 2), 5, 1.4f, 9));
        }
        for (Species fish : leapers) {
            roles.add(new Act.Role(fish.id() + "_cialo", 2, 1.6f, 9));
            roles.add(new Act.Role(fish.id() + "_ogon", 2, 1.6f, 9));
        }
    }

    List<Act.Role> roles() {
        return roles;
    }

    Optional<Act.Pose> pose(int role, double age) {
        if (role < crowds) {
            return crowd(role, age);
        }
        int fish = (role - crowds) / 2;
        return leap(fish, age).flatMap(leap -> leap.pose(age, (role - crowds) % 2 == 1));
    }

    /** How many different ones leap. */
    int fish() {
        return leapers.size();
    }

    private double here(double age) {
        return Act.rise(age, 0, COMES) * (1 - Act.rise(age, end - GOES, end));
    }

    /** How large a crowd is drawn: its highest fish is a little lower above its middle than this in blocks. */
    private double size() {
        return Math.clamp(reach / 7, 0.75, 1.7);
    }

    private Vector3f swims(int part, double age) {
        double way = part % 2 == 0 ? 1 : -1;
        double angle = part * 2 * Math.PI / crowds + way * age * (0.016 + 0.003 * (part % 3));
        double away = reach * (0.32 + 0.17 * (part % 3)) + 0.5 * Math.sin(age * 0.03 + part) + 8 * (1 - here(age));
        double deep =
                -0.3 - 1.1 * size() - 0.4 * (part % 3) + 0.12 * Math.sin(age * 0.05 + part * 2) - 4 * (1 - here(age));
        return Act.place(Math.sin(angle) * away, deep, Math.cos(angle) * away);
    }

    private Optional<Act.Pose> crowd(int part, double age) {
        Vector3f at = swims(part, age);
        Vector3f way = swims(part, age + 2).sub(at);
        double size = size() * Math.min(1, 3 * here(age));
        Quaternionf turn = Act.heading(Math.atan2(way.x, way.z)).rotateZ((float) (0.2 * Math.sin(age * 0.04 + part)));
        return Act.pose(at, turn, size, size);
    }

    /**
     * Somebody here fights with a fish of their own, and nobody should take another one for it: none begins to leap for the
     * next {@link #HUSH} ticks. Who is in the air already comes down as it would.
     */
    void hush(double age) {
        if (age > quietTo) {
            quietFrom = age + KNOWN;
        }
        quietTo = age + HUSH;
    }

    /** The leap a fish is in, or nothing while it swims below. */
    Optional<ShoalAct.Leap> leap(int fish, double age) {
        int every = 96 + 22 * fish;
        int number = (int) Math.floor((age + fish * 41) / every);
        int salt = 300 + fish;
        double starts = number * every - fish * 41;
        if (starts >= quietFrom && starts < quietTo) {
            off[fish] = starts;
        }
        if (starts < COMES || starts > end - GOES || starts == off[fish] || Harbour.chance(number, seed, salt) > 0.62) {
            return Optional.empty();
        }
        double strong = Harbour.chance(number, seed, salt + 60);
        double angle = Harbour.chance(number, seed, salt + 20) * 2 * Math.PI;
        double away = (reach - 1.5) * Math.sqrt(Harbour.chance(number, seed, salt + 40));
        ShoalAct.Leap leap = new ShoalAct.Leap(
                leapers.get(fish),
                Math.sin(angle) * away,
                Math.cos(angle) * away,
                Harbour.chance(number, seed, salt + 80) * 2 * Math.PI,
                1.9 + 1.8 * strong,
                1 + 1.3 * strong,
                starts,
                32 + (int) (11 * strong),
                0.9 + 0.4 * strong);
        return age < starts + leap.takes() ? Optional.of(leap) : Optional.empty();
    }
}
