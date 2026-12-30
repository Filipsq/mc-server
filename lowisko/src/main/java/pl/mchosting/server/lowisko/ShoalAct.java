package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * {@link Occasion#LAWICA}: hundreds of small golden fish that turn as one crowd under the water, now a ball and now a long
 * ribbon. Big ones leap out of it, all together in a ring now and then, and once in a while the mother of them all.
 */
final class ShoalAct implements Act {

    /** The fish that leap; the last one is the mother. */
    static final List<Species> LEAPERS = List.of(
            Species.KARP,
            Species.MAKRELA,
            Species.MIECZNIK,
            Species.PSTRAG,
            Species.KARP,
            Species.PLOTKA,
            Species.PAPUGORYBA,
            Species.MIECZNIK,
            Species.SZCZUPAK,
            Species.KARP);

    static final int MOTHER = LEAPERS.size() - 1;

    private static final int CROWDS = 20;
    private static final int GULLS = 5;
    private static final int MOTES = 4;

    private static final int DISC = 1;
    private static final int RIM = 2;
    private static final int CROWD = RIM + QUARTERS;
    private static final int LEAP = CROWD + CROWDS;
    private static final int GULL = LEAP + 2 * LEAPERS.size();
    private static final int MOTE = GULL + 2 * GULLS;

    /** From one common leap to the next, and how long the ring of leaping fish runs. */
    private static final int RING = 640;

    private static final int RING_TAKES = 150;

    /** No lone leap takes longer. */
    private static final int LONE = 60;

    private static final int MOTHERS = 1280;
    private static final int MOTHER_FIRST = 750;

    private final int seed;
    private final List<Role> roles = new ArrayList<>();

    ShoalAct(Almanac.Entry entry) {
        seed = (int) entry.number();
        roles.add(Act.column(entry));
        roles.add(new Role("event_blask_lawica", 10, 3));
        roles.addAll(Act.rim(entry));
        for (int i = 0; i < CROWDS; i++) {
            roles.add(new Role("event_lawica_" + (1 + i % 2), 5, 1.8f));
        }
        for (Species species : LEAPERS) {
            roles.add(new Role(species.id() + "_cialo_zlota", 2, 2.5f));
            roles.add(new Role(species.id() + "_ogon_zlota", 2, 2.5f));
        }
        for (int i = 0; i < GULLS; i++) {
            roles.add(new Role("event_mewa_lewa", 3, 2, 11));
            roles.add(new Role("event_mewa_prawa", 3, 2, 11));
        }
        for (int i = 0; i < MOTES; i++) {
            roles.add(new Role("event_pyl_lawica", 10, 2));
        }
    }

    @Override
    public List<Role> roles() {
        return roles;
    }

    @Override
    public Optional<Pose> pose(int role, double age) {
        if (role < DISC) {
            return Act.column(age);
        }
        if (role < RIM) {
            double wide = 13.5 * here(age) * (1 + 0.06 * Math.sin(age * 0.06));
            return Act.pose(Act.place(0, -0.35, 0), Act.heading(age * 0.01), wide, 1);
        }
        if (role < CROWD) {
            return Act.rim(role - RIM, age);
        }
        if (role < LEAP) {
            return crowd(role - CROWD, age);
        }
        if (role < GULL) {
            int fish = (role - LEAP) / 2;
            return leap(fish, age).flatMap(leap -> leap.pose(age, (role - LEAP) % 2 == 1));
        }
        return role < MOTE ? gull((role - GULL) / 2, (role - GULL) % 2 == 0 ? 1 : -1, age) : mote(role - MOTE, age);
    }

    /** How much of the shoal is there: it comes up out of the deep and goes down again. */
    static double here(double age) {
        return (0.35 * Act.rise(age, CALL, -900) + 0.65 * Act.rise(age, -100, 240))
                * (1 - Act.rise(age, END - 700, END - 80));
    }

    // ---------------------------------------------------------------- the crowd

    /**
     * The middle of one part of the crowd. All of them always swim around at the same pace: only how far from the middle and how
     * deep changes, or some would shoot past the others whenever the ball becomes a ribbon.
     */
    private Vector3f swims(int part, double age) {
        double angle = part * 2 * Math.PI / CROWDS + age * 0.019;
        // It is a ball for a while and then a ribbon that waves up and down.
        double ribbon = Act.rise(Math.sin(age * 0.0065 + seed), -0.5, 0.5);
        double far = (4.2 + 1.7 * (part % 3)) * (1 - ribbon) + (10.5 + 2.8 * Math.sin(2 * angle + 1)) * ribbon;
        double deep = (-3.4 - 1.1 * (part % 4)) * (1 - ribbon) + (-4 + 0.75 * Math.sin(3 * angle)) * ribbon;
        return Act.place(Math.sin(angle) * far, deep - 7 * (1 - here(age)), Math.cos(angle) * far);
    }

    private Optional<Pose> crowd(int part, double age) {
        double here = here(age);
        if (here < 0.05) {
            return Optional.empty();
        }
        Vector3f at = swims(part, age);
        Vector3f way = swims(part, age + 2).sub(at);
        double flat = Math.hypot(way.x, way.z);
        Quaternionf turn = Act.heading(Math.atan2(way.x, way.z))
                .rotateX((float) -Math.atan2(way.y, Math.max(0.01, flat)))
                .rotateZ((float) (0.15 * Math.sin(age * 0.03 + part)));
        double size = (2.5 + 0.3 * (part % 3)) * Math.min(1, here * 2);
        return Act.pose(at, turn, size, size);
    }

    // ---------------------------------------------------------------- the leaps

    /**
     * One leap of a big fish.
     *
     * @param starts the age at which it leaves its place below
     * @param far how long and how high the leap is
     */
    record Leap(
            Species species,
            double x,
            double z,
            double heading,
            double far,
            double high,
            double starts,
            int takes,
            double size) {

        /** So many times its size it comes up from below and goes down again: there nobody sees it come and go. */
        private static final double DEEP = 1.75;

        /** Where it is after a part of the leap. */
        private Vector3f flies(double part) {
            double along = (part - 0.5) * far;
            double deep = DEEP * size;
            return Act.place(
                    x + Math.sin(heading) * along,
                    -deep + (high + deep) * 4 * part * (1 - part),
                    z + Math.cos(heading) * along);
        }

        /** The part of the leap after which its middle is out of the water. */
        private double out() {
            return (1 - Math.sqrt(high / (high + DEEP * size))) / 2;
        }

        /** Where it comes out of the water, or where it falls into it again. */
        Vector3f touches(boolean out) {
            Vector3f at = flies(out ? out() : 1 - out());
            at.y = 0;
            return at;
        }

        /** Whether it is out of the water, and not on its way up to it or down from it. */
        boolean above(double age) {
            double part = (age - starts) / takes;
            return part >= out() && part <= 1 - out();
        }

        Optional<Pose> pose(double age, boolean tail) {
            double part = (age - starts) / takes;
            Vector3f at = flies(part);
            Vector3f way = flies(part + 0.02).sub(at);
            Quaternionf turn = Act.heading(heading)
                    .rotateX((float) -Math.atan2(way.y, Math.hypot(way.x, way.z)))
                    // Some turn over in the air.
                    .rotateZ((float) (takes % 3 == 0 ? part * 2 * Math.PI : 0.5 * Math.sin(part * 6)));
            if (tail) {
                // The game turns item models around, so what is behind the middle in the file is in front of it here.
                Vector3f joint = Act.place(0, 0, -species.tail / 16.0 * size);
                Quaternionf wag = new Quaternionf().rotateY((float) (0.5 * Math.sin(age * 0.9)));
                at.add(turn.transform(new Vector3f(joint)));
                turn.mul(wag);
                at.sub(turn.transform(joint));
            }
            return Act.pose(at, turn, size, size);
        }
    }

    /** The leap a fish is in, or nothing while it swims below. */
    Optional<Leap> leap(int fish, double age) {
        return (fish == MOTHER ? mother(age) : ring(fish, age).or(() -> alone(fish, age)))
                .filter(leap -> age >= leap.starts && age < leap.starts + leap.takes);
    }

    private static Optional<Leap> mother(double age) {
        int number = (int) Math.floor((age - MOTHER_FIRST) / MOTHERS);
        double starts = number * MOTHERS + MOTHER_FIRST;
        if (starts < 0 || starts > END - 700) {
            return Optional.empty();
        }
        double heading = number * 2.1 + 0.6;
        return Optional.of(new Leap(LEAPERS.get(MOTHER), 0, 0, heading, 18, 8.5, starts, 110, 6));
    }

    /** All of them one after the other around the middle, like a wave that runs in a circle. */
    private Optional<Leap> ring(int fish, double age) {
        double begins = Math.floor(age / RING) * RING;
        if (begins < RING || begins > END - 900) {
            return Optional.empty();
        }
        double angle = fish * 2 * Math.PI / MOTHER + begins;
        return Optional.of(new Leap(
                LEAPERS.get(fish),
                Math.sin(angle) * 11,
                Math.cos(angle) * 11,
                angle + Math.PI / 2,
                7.8,
                4.2,
                begins + fish * 10,
                60,
                2.3));
    }

    private Optional<Leap> alone(int fish, double age) {
        int every = 74 + 9 * fish;
        int number = (int) Math.floor((age + fish * 31) / every);
        int salt = 700 + fish;
        double starts = number * every - fish * 31;
        double lively = 0.15 * Act.rise(age, CALL, -600)
                + 0.8 * Act.rise(age, 0, 300)
                - 0.8 * Act.rise(age, END - 900, END - 300);
        // The ring needs all of them.
        boolean ring = starts >= RING - LONE && (starts + LONE) % RING < RING_TAKES + LONE;
        if (ring || starts > END - 200 || Harbour.chance(number, seed, salt) > lively) {
            return Optional.empty();
        }
        double angle = Harbour.chance(number, seed, salt + 20) * 2 * Math.PI;
        double away = 4 + 16 * Math.sqrt(Harbour.chance(number, seed, salt + 40));
        double strong = Harbour.chance(number, seed, salt + 60);
        return Optional.of(new Leap(
                LEAPERS.get(fish),
                Math.sin(angle) * away,
                Math.cos(angle) * away,
                Harbour.chance(number, seed, salt + 80) * 2 * Math.PI,
                4.2 + 3.6 * strong,
                2 + 2.6 * strong,
                starts,
                43 + (int) (16 * strong),
                1.5 + 0.9 * strong));
    }

    // ---------------------------------------------------------------- above the water

    private Vector3f glides(int gull, double age) {
        double way = gull % 2 == 0 ? 1 : -1;
        double angle = gull * 1.26 + way * age * (0.017 + 0.002 * gull);
        double away = 7 + 2.6 * gull + 2 * Math.sin(age * 0.013 + gull);
        // Every now and then it shoots down to the water and up again.
        double dive = Math.floorMod((int) age + gull * 97, 260) + age - Math.floor(age);
        double down = dive < 80 ? Math.pow(Math.sin(Math.PI * dive / 80), 2) : 0;
        double high = 7.5 + 1.4 * gull + Math.sin(age * 0.021 + gull * 2);
        double gone = 14 * (1 - Act.rise(age, CALL, CALL + 300)) + 16 * Act.rise(age, END - 400, END - 20);
        return Act.place(Math.sin(angle) * away, high + (0.7 - high) * down + gone, Math.cos(angle) * away);
    }

    private Optional<Pose> gull(int gull, int side, double age) {
        Vector3f at = glides(gull, age);
        Vector3f way = glides(gull, age + 2).sub(at);
        double shown = Math.min(Act.rise(age, CALL, CALL + 100), 1 - Act.rise(age, END - 120, END - 10));
        return Act.gull(at, way, side, gull % 2 == 0 ? -0.35 : 0.35, age * 0.6 + gull, 1.5 * shown);
    }

    /** Clouds of golden sparks that climb out of the shoal. */
    private Optional<Pose> mote(int mote, double age) {
        double part = ((age + mote * 60) % 240 + 240) % 240 / 240;
        int number = (int) Math.floor((age + mote * 60) / 240);
        double angle = Harbour.chance(number, mote, seed) * 2 * Math.PI;
        double size = 5.2 * Math.sin(Math.PI * part) * here(age);
        return Act.pose(
                Act.place(Math.sin(angle) * 7, 0.5 + 6 * part, Math.cos(angle) * 7),
                Act.heading(age * 0.012 + mote),
                size,
                size);
    }
}
