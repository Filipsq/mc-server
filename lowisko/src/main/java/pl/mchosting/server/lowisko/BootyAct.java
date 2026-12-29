package pl.mchosting.server.lowisko;

import java.util.List;
import java.util.Optional;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A fish that has fallen out of somebody, see {@link Booty}: it turns over in the air, falls into the water and splashes about in a
 * ring of gold, until it dives away. It is pulled out at age 0.
 */
final class BootyAct implements Act {

    /** How high it flies above the straight way, in blocks. */
    private static final double HIGH = 2.4;

    /** So often it turns over on its way. */
    private static final double TURNS = 1.5;

    /** Ticks in which it comes out of the bag, in which the ring opens, and in which both are gone in the end. */
    private static final int OUT = 8;

    private static final int OPENS = 12;
    private static final int GOES = 16;

    /** As wide as the model of the ring is to each side, in blocks. */
    private static final double RING = 1.5;

    /** No fish is longer than this from its middle to its mouth, as it has to stay in the ring, or taller to each side. */
    private static final double LONGEST = 1.5;

    private static final double TALLEST = 1.1;

    /** So far from the middle it swims, and how fast around it, in radians. */
    private static final double ROUND = 0.5;

    private static final double SPEED = 0.045;

    /** The age at which nothing is left of it. */
    static final int ENDS = Booty.OVER + GOES;

    final Booty booty;
    private final Vector3f from;
    private final double size;
    private final double joint;
    private final boolean flat;
    private final double heading;
    private final List<Role> roles;

    /** @param from where it comes out of somebody, in blocks from the middle of the ring at the top of the water */
    BootyAct(Booty booty, Fish fish, Vector3f from) {
        this.booty = booty;
        this.from = from;
        this.size = size(fish);
        this.joint = fish.species().tail / 16.0;
        this.flat = fish.species().flat;
        this.heading = Math.atan2(-from.x, -from.z);
        roles = List.of(
                new Role("krag_lup", 5, 1.6f),
                new Role(fish.part("cialo"), 2, 1.6f),
                new Role(fish.part("ogon"), 2, 1.6f));
    }

    /** As large as its shadow would be: smaller ones could not be seen from the next boat. */
    static double size(Fish fish) {
        FishSize model = FishSize.of(fish.species().id());
        return Math.min(
                Shade.size(fish), Math.min(LONGEST / Math.max(model.ahead(), model.aside()), TALLEST / model.up()));
    }

    @Override
    public List<Role> roles() {
        return roles;
    }

    @Override
    public Optional<Pose> pose(int role, double age) {
        return role == 0 ? ring(age) : fish(age, role == 2);
    }

    private Optional<Pose> ring(double age) {
        double open = Act.rise(age, 0, OPENS) * (1 - Act.rise(age, Booty.OVER, ENDS));
        double wide = Booty.RING / RING * open * (1 + 0.02 * Math.sin(age * 0.25));
        return Act.pose(Act.place(0, 0.03, 0), Act.heading(age * 0.02), wide, open);
    }

    private Optional<Pose> fish(double age, boolean tail) {
        double grown = size * (0.15 + 0.85 * Act.rise(age, 0, OUT));
        if (age < 0 || age >= ENDS) {
            return Optional.empty();
        }
        Vector3f at = age < Booty.FLIES ? flies(age / Booty.FLIES) : swims(age);
        Quaternionf turn = age < Booty.FLIES ? tumbles(age / Booty.FLIES) : struggles(age);
        if (tail) {
            // The game turns item models around, so what is behind the middle in the file is in front of it here.
            Vector3f middle = Act.place(0, 0, -joint * grown);
            at.add(turn.transform(new Vector3f(middle)));
            turn.rotateY((float) (0.55 * Math.sin(age * 0.95)));
            at.sub(turn.transform(middle));
        }
        return Act.pose(at, turn, grown, grown);
    }

    /** @param part how much of the way is done, from 0 to 1 */
    private Vector3f flies(double part) {
        return new Vector3f(from)
                .mul((float) (1 - part))
                .add(around(Booty.FLIES).mul((float) part))
                .add(0, (float) (HIGH * 4 * part * (1 - part)), 0);
    }

    /** It turns over until it falls into the water the way it swims there. */
    private Quaternionf tumbles(double part) {
        return Act.heading(way(Booty.FLIES))
                .rotateX((float) (-2 * Math.PI * TURNS * (1 - part)))
                .rotateX((float) (0.9 * (1 - part)))
                .mul(lies());
    }

    /** Its back looks out of the water, and now and then more of it. */
    private Vector3f swims(double age) {
        double since = age - Booty.FLIES;
        double leaps = Math.pow(Math.max(0, Math.sin(since * 0.21)), 3);
        double falls = -0.5 * Math.exp(-since / 5) * Math.cos(since * 0.5);
        double dives = -2.2 * Act.rise(age, Booty.OVER, ENDS);
        return around(age).add(0, (float) (size * (0.05 + 0.3 * leaps) + falls * size + dives), 0);
    }

    private Quaternionf struggles(double age) {
        double since = age - Booty.FLIES;
        double calm = Act.rise(since, 0, 10);
        return Act.heading(way(age))
                .rotateX((float) (calm * (-0.35 * Math.sin(since * 0.21) + 0.9 * Act.rise(age, Booty.OVER, ENDS))))
                .rotateZ((float) (calm * 0.45 * Math.sin(since * 0.33)))
                .mul(lies());
    }

    /** A flat fish is tilted, so that one sees its back from a boat. */
    private Quaternionf lies() {
        return new Quaternionf().rotateZ(flat ? FishShow.FLAT : 0.25f);
    }

    private Vector3f around(double age) {
        double angle = heading + (age - Booty.FLIES) * SPEED;
        return Act.place(Math.sin(angle) * ROUND, 0, Math.cos(angle) * ROUND);
    }

    /** Where it looks: along the circle it swims in. */
    private double way(double age) {
        return heading + (age - Booty.FLIES) * SPEED + Math.PI / 2;
    }
}
