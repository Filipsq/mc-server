package pl.mchosting.server.legendy;

import java.util.List;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.DuelFight.Prey;
import pl.mchosting.server.legendy.EmperorFight.Act;
import pl.mchosting.server.legendy.EmperorFight.Dash;
import pl.mchosting.server.legendy.EmperorFight.Wave;
import pl.mchosting.server.legendy.FootMotion.Loose;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;
import pl.mchosting.server.legendy.rig.Stance.Foot;

/**
 * How the crowned crab moves: his feet stand on the sand and not under him (see {@link PlantedFeet}), his eyes follow
 * whoever he is after wherever the rest of him looks, and his claws are never quite still. Under the sand only his crown
 * and his eyes are left of him, and in his shell not even those. The {@link EmperorFight} says what he does and when.
 *
 * <p>All spots of a stance are in units of his model, seen from his middle on the ground: to his right side, up, ahead.
 * Whatever is said of an arm is said from the middle outwards, so it holds for both sides.
 */
final class EmperorMotion extends DuelMotion<Act> {
    /** Units to a block. */
    static final double UNITS = 5;
    /** The height of an ankle over the floor. */
    private static final float ANKLE = 2.6f;
    /** The joint of his hips, that of a shoulder seen from there, the links of an arm, and the joint of the crown. */
    private static final float HIPS = 14, SHOULDER = 14, UPPER = 11, FORE = 10;

    private static final Vector3f CROWN = new Vector3f(0, 12.6f, 1);
    /** The feet as they stand at rest: to the side, ahead, and which way the knees look. */
    private static final double[][] REST = {{25, -15.5, 2.2}, {29.5, -2, 1.57}, {26, 10.5, 1.1}};
    /** How far out his feet are when his legs are folded against his shell: a little farther than his hips, or they would twist. */
    private static final double TUCKED = .88;
    /** How much of him one can turn round in a tick. */
    private static final double TURNS = .34;

    /** How deep he lies in the sand when only his crown and his eyes look out of it, and when nothing does; in blocks. */
    static final double SUNK = 5.05, DEEP = 9;
    /** How deep he stands in the lagoon. */
    private static final double WADES = 2.1;
    /** How high he is thrown by a geyser, and how high he leaps into the sea. */
    static final double THROWN = 5.4, LEAPS = 6.5;
    /** How high his middle is when he lies on his back: the shell a little in the sand, the crown quite. */
    static final double UPSIDE = 5;
    /** Ticks from a geyser throwing him over to him lying on his back, and how many he needs to get up again. */
    static final int TURNED = 22, GETS_UP = 18;

    /**
     * Ticks of his end: he breaks down, his crown rolls away from him, the last wave sets out to get him, and all is
     * over.
     */
    static final int DROPS = 18, FETCHED = 40, ENDS = 134;
    /** How fast that wave is, and where it comes from. */
    static final double FAST = 1.15, FROM = -28;

    private final EmperorFight fight;
    private final PlantedFeet legs = new PlantedFeet(UNITS, 1.05, REST);

    /** The way he looked a tick ago, and what he still has to turn. */
    private double faced, late;
    /** How much his feet do what the stance says, 0 to 1, and how much they should. */
    private double folded, folds;
    /** Where his eyes look, seen from the way he stands, and how far they are drawn into the shell. */
    private double eyes, eyesIn;
    /** How far his crown has gone under the sand, too, 0 to 1. */
    private double hides;
    /** How fast he goes to his right side and ahead, in blocks. */
    private double aside, ahead;

    private final Loose swayAside = new Loose(), swayAhead = new Loose(), nods = new Loose(), rocks = new Loose();
    private final Loose gapes = new Loose();
    /** How wide the plates before his mouth stand open. */
    private double mouth;
    /** Where he lay when he died. */
    private double endX, endZ, endYaw;

    EmperorMotion(Rig rig, EmperorFight fight) {
        super(rig, fight, 0, ENDS);
        this.fight = fight;
        x = fight.x;
        z = fight.z;
        faced = fight.faces;
        legs.plant(x, z, faced);
    }

    /** Where feet have come down in this tick, as spots in the arena; none while he does not stand on them. */
    List<double[]> trod() {
        return folded > .4 ? List.of() : legs.trod();
    }

    /** Whether his feet go with him now, and do not stand on the sand. */
    boolean folds() {
        return folded > 0;
    }

    /** Whether he moves so fast that the client has to follow every tick. */
    boolean hurries() {
        return Math.hypot(aside, ahead) > .5 || Math.abs(y - lastY) > .3;
    }

    // ---------------------------------------------------------------- where he is

    /** How high the floor is under him: the beach, or the shallow part of the lagoon. */
    static double floor(double pz) {
        return -WADES * soft((-14.4 - pz) / 3);
    }

    @Override
    void place(Act act) {
        double turn = Math.IEEEremainder(fight.faces - faced, 2 * Math.PI);
        faced = fight.faces;
        if (Math.abs(turn) > TURNS) late = Math.IEEEremainder(late - turn, 2 * Math.PI);
        late -= Math.clamp(.34 * late, -TURNS, TURNS);
        yaw = fight.faces + late;
        double dx = fight.x - x, dz = fight.z - z, sin = Math.sin(yaw), cos = Math.cos(yaw);
        if (Math.hypot(dx, dz) > 3) dx = dz = 0;
        aside = dx * cos - dz * sin;
        ahead = dx * sin + dz * cos;
        x = fight.x;
        z = fight.z;
        y = floor(z);
        pitch = roll = 0;
        folds = 0;
        mouth = .1;
        eyesIn = 0;
        double to = Math.clamp(Math.IEEEremainder(Math.atan2(lookX - x, lookZ - z) - yaw, 2 * Math.PI), -2.4, 2.4);
        eyes += (to - eyes) * .3;
    }

    /** He is in the air from one tick to another. */
    private void flies(double t, double from, double to, double high) {
        if (t <= from || t >= to) return;
        double k = (t - from) / (to - from);
        y += 4 * high * k * (1 - k);
    }

    // ---------------------------------------------------------------- how he holds himself

    /** His feet at rest, moved outwards and up; they only count as far as {@link #folds} says. */
    private static Stance stance(double wide, double up) {
        Foot[] feet = new Foot[6];
        for (int i = 0; i < feet.length; i++) feet[i] = foot(i, wide, up);
        return stance(feet);
    }

    private static Stance stance(Foot[] feet) {
        return new Stance(feet[0], feet[1])
                .midFeet(feet[2], feet[3])
                .foreFeet(feet[4], feet[5])
                .knees(2);
    }

    private static Foot foot(int i, double wide, double up) {
        double[] rest = REST[i / 2];
        int side = i % 2 == 0 ? 1 : -1;
        return new Foot((float) (side * rest[0] * wide), (float) (ANKLE + up), (float) (rest[1] * wide), 0, (float)
                (side * rest[2]));
    }

    private static String end(int side) {
        return side > 0 ? "_r" : "_l";
    }

    /**
     * Holds an arm; every angle is seen from the whole of him: how far a link looks outwards, and how far down.
     *
     * @param gape how wide the pincer stands open
     */
    private static Stance arm(
            Stance s,
            int side,
            double out1,
            double down1,
            double out2,
            double down2,
            double out,
            double down,
            double gape) {
        String end = end(side);
        s.free("arm" + end).free("fore" + end).free("claw" + end);
        return s.set("arm" + end, down1, side * out1, 0)
                .set("fore" + end, down2, side * out2, 0)
                .set("claw" + end, down, side * out, 0)
                .set("pincer" + end, -gape, 0, 0);
    }

    private static Stance arms(
            Stance s, double out1, double down1, double out2, double down2, double out, double down, double gape) {
        arm(s, 1, out1, down1, out2, down2, out, down, gape);
        return arm(s, -1, out1, down1, out2, down2, out, down, gape);
    }

    /**
     * Brings a wrist to a spot, or as near to it as the arm reaches; the elbow points outwards.
     *
     * @param up how much the elbow is lifted besides
     */
    private static Stance claw(
            Stance s, int side, double wx, double wy, double wz, double out, double down, double gape, double up) {
        float[] hips = s.angles("hips");
        Vector3f from = new Quaternionf()
                .rotateY(hips[1])
                .rotateX(hips[0])
                .rotateZ(hips[2])
                .transform(new Vector3f(side * SHOULDER, -.6f, 10))
                .add(s.x, HIPS + s.y, s.z);
        Vector3f way = new Vector3f((float) (side * wx), (float) wy, (float) wz).sub(from);
        float far = Math.clamp(way.length(), UPPER - FORE + 2.5f, (UPPER + FORE) * .995f);
        way.normalize();
        Vector3f elbow = new Vector3f(side, (float) up, -.2f);
        elbow.fma(-elbow.dot(way), way).normalize();
        float cos = Math.clamp((UPPER * UPPER + far * far - FORE * FORE) / (2 * UPPER * far), -1, 1);
        elbow.mul((float) Math.sqrt(1 - cos * cos)).fma(cos, way);
        Vector3f fore = new Vector3f(way).mul(far).fma(-UPPER, elbow).normalize();
        String end = end(side);
        s.free("arm" + end).free("fore" + end).free("claw" + end);
        return s.set("arm" + end, down(elbow), round(elbow, side), 0)
                .set("fore" + end, down(fore), round(fore, side), 0)
                .set("claw" + end, down, side * out, 0)
                .set("pincer" + end, -gape, 0, 0);
    }

    private static double down(Vector3f way) {
        return -Math.asin(Math.clamp(way.y, -1, 1));
    }

    /** Which way a link of an arm looks; one that looks back does so on its own side, or it would swing through him. */
    private static double round(Vector3f way, int side) {
        double turn = Math.atan2(way.x, way.z);
        return side * turn < -Math.PI / 2 ? turn + side * 2 * Math.PI : turn;
    }

    private static Stance claws(
            Stance s, double wx, double wy, double wz, double out, double down, double gape, double up) {
        claw(s, 1, wx, wy, wz, out, down, gape, up);
        return claw(s, -1, wx, wy, wz, out, down, gape, up);
    }

    /** Slow waves that never stop. */
    private double wave(double fast, double late) {
        return Math.sin(fight.now() * fast + late);
    }

    /** A claw that snaps now and then: how wide it stands open. */
    private double snaps(int side) {
        double beat = (fight.now() * .021 + (side > 0 ? 0 : .45)) % 1;
        return .16 + .34 * Math.max(0, Math.sin(beat * 34)) * soft((.2 - beat) / .06);
    }

    /** He pulls at a claw that is stuck, harder and harder: 0 to 1. */
    private static double tugs(double since, double open) {
        return soft((since - open * .3) / (open * .4)) * Math.max(0, Math.sin(since * .55));
    }

    // ---------------------------------------------------------------- between the blows

    /** Both claws before his face like a boxer, and he sways from one foot to the other. */
    private Stance guards() {
        double step = Math.sin(Math.PI * legs.swing()) * (legs.standing() < 6 ? 1 : 0), breath = wave(.08, 0);
        Stance s = stance(1, 0).hips(.8 * wave(.05, 1), -.7 + .5 * breath - .9 * step, 0);
        s.set("hips", .02 * breath, .05 * wave(.037, 0), .03 * wave(.05, 1));
        for (int side = 1; side >= -1; side -= 2) {
            double own = side > 0 ? 0 : 2.1, lift = .8 * wave(.09, own) + (side > 0 ? -.6 : 1.2);
            claw(
                    s,
                    side,
                    18.4 + .5 * wave(.07, own),
                    11.4 + lift,
                    19.6 + .7 * wave(.06, own + 1),
                    -.92 + .05 * wave(.05, own),
                    .22 + .05 * wave(.09, own),
                    snaps(side),
                    .35);
        }
        mouth = .12 + .10 * wave(.23, 0);
        return s;
    }

    // ---------------------------------------------------------------- how he comes

    /** Everything of him close to his shell. */
    private Stance tucked() {
        folds = 1;
        eyesIn = 1;
        // His legs hang down in the sand, so that no knee looks out of it.
        Stance s = stance(.96, -17);
        return claws(s, 14, 9, 15, -1.45, .1, 0, .1);
    }

    /** Under the sand, his eyes like the periscope of a ship. */
    private Stance dives(double deep, double peeks) {
        Stance s = tucked();
        eyesIn = 1 - peeks;
        y -= deep;
        return s;
    }

    private Stance enters(int t) {
        if (t < EmperorFight.BREAKS) {
            double peeks = soft((t - EmperorFight.PEEKS) / 5.0);
            Stance s = dives(SUNK, peeks);
            // They look to one side and to the other before they find somebody.
            if (t < 30) eyes = -1.5 * soft((t - 21) / 4.0);
            else if (t < 40) eyes = mix(-1.5, 1.5, soft((t - 30) / 5.0));
            double shakes = soft((t - 48) / 12.0);
            y += .10 * shakes * wave(1.9, 0) - .5 * soft((t - 57) / 5.0);
            return s.set("hips", 0, 0, .06 * shakes * wave(1.3, 1));
        }
        int k = t - EmperorFight.BREAKS;
        Stance s;
        if (k < 14) {
            // He bursts out of the sand and comes down on all six.
            y += k < 7 ? mix(-SUNK - .5, 2.4, 1 - drop(1 - k / 7.0)) : 2.4 * (1 - drop((k - 7) / 6.0));
            folds = 1 - soft((k - 5) / 7.0);
            s = stance(.86, -4).set("hips", -.12, 0, 0);
            claws(s, 26, 34, 14, .3, -1.0, .8, .4);
            return part(1, t, 5, s);
        }
        double lands = Math.exp(-(k - 14) * .24);
        if (k < 44) {
            // The roar of a king: claws up, and they snap twice.
            double shakes = .05 * Math.sin(t * 2.4) * soft((k - 18) / 6.0);
            double snap = k > 24 && k < 28 || k > 33 && k < 37 ? 0 : .85;
            s = stance(1, 0).hips(0, 1.6 - 9 * lands, -1).set("hips", -.14 + shakes, 0, shakes);
            claws(s, 27, 30, 17, .18 + shakes, -.55 + 2 * shakes, snap, .3);
            mouth = .7;
            return part(2, t, 7, s);
        }
        return part(3, t, 12, guards());
    }

    // ---------------------------------------------------------------- the pincers shut

    /** Wide open to both sides, everything between them is theirs. */
    private Stance opens(double k) {
        double shakes = .03 * k * Math.sin(fight.now() * 1.9);
        Stance s = stance(1, 0).hips(0, -1 - 1.5 * k, -3 * k).set("hips", -.10 * k, 0, 0);
        mouth = .1 + .5 * k;
        return arms(s, 1.35, -.12, 1.30 + shakes, -.02, 1.22 + shakes, .16, .3 + .55 * k);
    }

    /** Stretched out as far as they go, one beside the other. */
    private Stance shut(double tug, double deep) {
        Stance s = stance(1, 0)
                .hips(0, -2.6 - tug, 3.4 - 4.4 * tug)
                .set("hips", .10 - .16 * tug, 0, .03 * tug * wave(.9, 0));
        return arms(s, .10, .20, -.30, .16, -.34, .10 + .16 * deep, 0);
    }

    private Stance closes(int t) {
        int hit = fight.impact();
        boolean drags = fight.awakened() && fight.drags == 0;
        if (t < hit && !drags) {
            if (t < hit - 6) return part(1, t, 12, opens(soft((t - 4) / (hit - 12.0))));
            // They sweep over the sand from both sides, faster and faster, and meet in the tick of the blow.
            return opens(1).towards(shut(0, 0), drop((t - hit + 7) / 7.0));
        }
        if (t < hit) {
            // Whatever is between them comes to his mouth.
            double k = soft((t - hit + EmperorFight.DRAGS) / (EmperorFight.DRAGS - 3.0));
            Stance s = shut(0, 1 - k).towards(crushes(0), (float) k);
            mouth = .7 * k;
            return s;
        }
        int since = t - hit, open = fight.open();
        if (since < open) {
            double tug = tugs(since, open);
            return drags ? crushes(tug) : shut(tug, soft(since / 5.0));
        }
        return part(4, t, 12, guards());
    }

    /** Both claws in the sand right before his mouth. */
    private Stance crushes(double tug) {
        Stance s = stance(1, 0)
                .hips(0, -4.4 + 1.6 * tug, 2.6 - 3 * tug)
                .set("hips", .20 - .16 * tug, 0, .04 * tug * wave(.9, 0));
        return claws(s, 15, 8.4 + 1.6 * tug, 18, -.95, .34, 0, .5);
    }

    // ---------------------------------------------------------------- both claws on the sand

    private Stance lifts(double k) {
        double shakes = .025 * k * Math.sin(fight.now() * 2.1);
        Stance s = stance(1, 0).hips(0, -1 + 3 * k, -2.6 * k).set("hips", -.24 * k + shakes, 0, 0);
        mouth = .1 + .6 * k;
        return claws(s, 18, mix(16, 34, k), mix(18, 7, k), .04, mix(.1, -.85, k), .5 * k, .6);
    }

    /** They lie where they have come down, see {@link EmperorFight#LANDS}. */
    private Stance lies(double tug) {
        double far = EmperorFight.LANDS * UNITS - 11.5, wide = EmperorFight.APART * UNITS;
        Stance s = stance(1, 0)
                .hips(0, -4.6 + 1.4 * tug, 3 - 3.4 * tug)
                .set("hips", .22 - .2 * tug, 0, .04 * tug * wave(.9, 0));
        return claws(s, wide + 1.4, 7 + 2.2 * tug, far, -.12, .16 - .12 * tug, .12 * tug, .5);
    }

    private Stance slams(int t) {
        int hit = fight.impact();
        if (t < hit - 5) return part(1, t, 10, lifts(soft((t - 2) / (hit - 11.0))));
        if (t < hit) return lifts(1).towards(lies(0), drop((t - hit + 6) / 6.0));
        int since = t - hit, open = fight.open();
        if (since < open) {
            Stance s = lies(tugs(since, open));
            return s.move(0, -2.4 * Math.exp(-since * .3), 0);
        }
        return part(4, t, 12, guards());
    }

    // ---------------------------------------------------------------- his side first

    /** While he turns round he holds both claws over everybody's heads. */
    private Stance seeks() {
        Stance s = stance(1, 0).hips(0, -1.4, 0).set("hips", 0, 0, .04 * wave(.5, 0));
        claws(s, 21, 26, 12, .35, -.55, .35, .5);
        mouth = .45;
        return s;
    }

    /** The claw on the side to which he runs is his ram, the other one covers his face. */
    private Stance rams(double k, double leans, double high) {
        int side = fight.side();
        double step = Math.sin(Math.PI * legs.swing());
        Stance s = stance(1, 0)
                .hips(-side * 3 * leans, -2.2 - 1.2 * step * k, 0)
                .set("hips", 0, 0, side * (.14 * leans + .03 * Math.sin(fight.now() * 1.1) * k));
        claw(s, side, 19, high, 10.5, 1.76, .06, .1 + .5 * (1 - k), 2.4);
        claw(s, -side, 16, 11, 19, -.95, .2, .1, .3);
        mouth = .45;
        return s;
    }

    /** It has gone into the sand as deep as it would go. */
    private Stance digs(double tug) {
        int side = fight.side();
        Stance s = stance(1, 0)
                .hips(side * (4 - 5 * tug), -4.2 + tug, 0)
                .set("hips", 0, 0, -side * (.15 - .16 * tug) + .03 * tug * wave(.9, 0));
        claw(s, side, 21, 7.8 + 2 * tug, 10.5, 1.76, .40 - .14 * tug, 0, 2);
        claw(s, -side, 18, 12, 18, -.8, .2, .2, .3);
        return s;
    }

    private Stance dashes(int t) {
        Dash dash = fight.dash;
        int now = fight.now();
        if (dash == null) return part(100 + fight.runs, t, 7, seeks());
        if (now <= dash.leaves()) {
            // One claw comes down into the lane, and he leans back before he leaves.
            int left = dash.leaves() - now;
            double high = mix(25, 11, soft((13 - left) / 8.0));
            return part(200 + fight.runs, t, 6, rams(0, .5 + 1.1 * soft((14 - left) / 12.0), high));
        }
        if (now < dash.ends()) return part(300 + fight.runs, t, 3, rams(1, -1.2, 11));
        int since = now - dash.ends(), open = fight.open();
        if (fight.runs > 0) return part(400 + fight.runs, t, 6, seeks());
        if (since < open) return part(500, t, 3, digs(tugs(since, open)));
        return part(501, t, 12, guards());
    }

    // ---------------------------------------------------------------- under the sand

    /** How far it is from him to whoever is nearest. */
    private double nearest() {
        return fight.party.stream()
                .filter(Prey::up)
                .mapToDouble(prey -> Math.hypot(prey.x() - x, prey.z() - z))
                .min()
                .orElse(99);
    }

    private Stance burrows(int t) {
        int digs = EmperorFight.DIGS, hit = fight.impact();
        if (t < digs) {
            // He shakes himself down into the sand.
            double k = soft(t / (digs - 1.0)), shakes = Math.sin(t * 1.5) * Math.min(1, t / 4.0);
            hides = 0;
            folds = soft((t - 5) / 10.0);
            y -= SUNK * k * k;
            yaw += .07 * shakes;
            Stance s = stance(mix(1.05, .96, k), -17 * k).set("hips", 0, 0, .10 * shakes);
            for (int side = 1; side >= -1; side -= 2) {
                double scoops = Math.sin(t * .9 + (side > 0 ? 0 : Math.PI));
                claw(s, side, 19, 9 + 5 * scoops, 17 + 4 * scoops, -.5, .5 - .4 * scoops, .4, .4);
            }
            return part(1, t, 5, s);
        }
        if (t < hit) {
            // One sees a crown and two eyes, and nothing at all when he is near somebody or about to break out.
            hides += Math.clamp(soft((4.6 - nearest()) / 1.6) - hides, -.08, .14);
            double left = hit == EmperorFight.NEVER ? 99 : hit - t, ducks = Math.max(hides, soft((16 - left) / 8));
            Stance s = dives(SUNK + (DEEP - SUNK) * ducks, 1);
            y += .10 * wave(.5, 0) * (1 - ducks);
            return part(2, t, 5, s.set("hips", .05 * wave(.31, 0), 0, .07 * wave(.23, 1)));
        }
        int since = t - hit, open = fight.open();
        if (since < 13) {
            y += since < 6 ? mix(-DEEP + 2, 2.8, 1 - drop(1 - (since + 1) / 6.0)) : 2.8 * (1 - drop((since - 5) / 7.0));
            folds = 1 - soft((since - 5) / 6.0);
            Stance s = stance(.84, -4).set("hips", -.10, 0, 0);
            claws(s, 24, 36, 13, .2, -1.1, .9, .4);
            mouth = .8;
            return part(3, t, 2, s);
        }
        if (since < open) {
            // He gasps for air: his claws hang down and his mouth is open.
            double gasp = Math.sin((since - 13) * .42);
            Stance s = stance(1.04, 0).hips(0, -6.2 + gasp, 0).set("hips", .10 + .03 * gasp, 0, 0);
            claws(s, 21, 6.6, 20, -.35, .10, .22 + .06 * gasp, .3);
            mouth = .6 + .25 * gasp;
            return part(4, t, 7, s);
        }
        return part(5, t, 12, guards());
    }

    // ---------------------------------------------------------------- bubbles

    private Stance blows(int t) {
        int first = EmperorFight.FIRST, each = EmperorFight.EACH, since = t - first;
        boolean over = since >= each * EmperorFight.MANY;
        if (over) return part(3, t, 12, guards());
        // He draws a deep breath, and then he spits them out one by one.
        double full = soft(t / (first - 3.0)), puff = since < 0 ? 0 : Math.exp(-(since % each) * .5);
        Stance s = stance(1, 0)
                .hips(0, 2.2 * full - 3 * puff, -3.4 * full + 6 * puff)
                .set("hips", -.18 * full + .24 * puff, 0, 0);
        claws(s, 23, 14 + 2 * full, 15, .1 + .25 * puff, -.25, .5, .5);
        mouth = .3 + .5 * full;
        return part(1, t, 8, s);
    }

    // ---------------------------------------------------------------- the tide

    private Stance tide(int t) {
        int out = EmperorFight.GETS_OUT;
        if (t < out) {
            // One great leap over everybody's heads.
            double k = (t - 3) / (out - 3.0);
            flies(t, 3, out, LEAPS);
            folds = soft((t - 2) / 4.0);
            Stance s = stance(.9, -3 + 5 * k).hips(0, t < 4 ? -4 : 0, 0).set("hips", mix(-.3, .25, k), 0, 0);
            claws(s, 25, 22, 17, .5, -.5, .6, .4);
            return part(1, t, 3, s);
        }
        if (!fight.going()) {
            // Up to his belly in the water he throws one wave after the other at them.
            double up = 0, down = 0;
            for (Wave wave : fight.waves) {
                double k = fight.now() - wave.leaves;
                if (k < 0) up = Math.max(up, soft((k + EmperorFight.SEEN) / (EmperorFight.SEEN - 6.0)));
                else down = Math.max(down, Math.exp(-k * .09));
            }
            double sinks = Math.exp(-(t - out) * .16);
            y += .16 * wave(.11, 0) - 1.6 * sinks;
            Stance s = guards();
            Stance high = lifts(1), low = lies(0);
            if (down > .05) s = s.towards(low, (float) Math.min(1, down * 1.2));
            if (up > 0) s = s.towards(high, (float) up);
            return part(up > 0 ? 3 : down > .6 ? 4 : 2, t, up > 0 ? 6 : down > .6 ? 4 : 9, s);
        }
        // The water carries him back, whether he wants to or not.
        double k = Math.clamp((fight.z - EmperorFight.SEA) / (EmperorFight.STRANDS - EmperorFight.SEA), 0, 1);
        y += 1.1 * Math.sin(Math.PI * k);
        folds = soft(6 * (1 - k));
        Stance s = stance(1.02, 5).hips(0, -3 * k, 0).set("hips", .1 * wave(.5, 0), 0, .22 * wave(.37, 0) * (1 - k));
        for (int side = 1; side >= -1; side -= 2)
            arm(s, side, 1.2, -.3 + .3 * wave(.6, side), .9, -.4 + .4 * wave(.5, side + 1), .5, -.2, .5);
        mouth = .6;
        return part(5, t, 6, s);
    }

    // ---------------------------------------------------------------- in his shell

    /** Shut like a box: his claws are the lid. */
    private Stance shell() {
        folds = 1;
        eyesIn = 1;
        Stance s = stance(TUCKED, 0).hips(0, -7.4, 0);
        claw(s, 1, 14.5, 6.8, 16, -1.42, .02, 0, .1);
        return claw(s, -1, 13.5, 7.4, 13.4, -1.5, -.02, 0, .1);
    }

    private Stance hides(int t) {
        int shuts = EmperorFight.CLOSES;
        if (t < shuts) {
            // Once more he looks round, then he shuts himself in with a bang.
            if (t < 12) return part(1, t, 8, lifts(.5 * soft(t / 9.0)));
            double k = drop((t - 12) / 11.0), bang = t > 22 ? Math.exp(-(t - 23) * .35) : 0;
            Stance s = lifts(.5).towards(shell(), (float) k).move(0, 1.6 * bang, 0);
            folds = k;
            eyesIn = soft((t - 13) / 6.0);
            return s;
        }
        int since;
        if (fight.covered != EmperorFight.NEVER) {
            // The water under him wants out.
            double k = soft((t - fight.covered) / (double) EmperorFight.PLUGS);
            y += .5 * k + .10 * k * Math.sin(t * 2.6);
            return shell().set("hips", .05 * k * Math.sin(t * 1.9), 0, .09 * k * Math.sin(t * 2.3));
        }
        if (fight.lifted != EmperorFight.NEVER && (since = t - fight.lifted) < EmperorFight.FLIES + 14) {
            if (since < EmperorFight.FLIES) {
                double k = since / (double) EmperorFight.FLIES;
                y += .5 * (1 - k);
                flies(since, 0, EmperorFight.FLIES, THROWN);
                yaw += 2 * Math.PI * soft(k);
                roll = .35 * Math.sin(2 * Math.PI * k);
                return shell();
            }
            double lands = Math.exp(-(since - EmperorFight.FLIES) * .3);
            y += .5 * Math.abs(Math.sin((since - EmperorFight.FLIES) * .5)) * lands;
            return shell().move(0, -1.8 * lands, 0).set("hips", 0, 0, .12 * lands * Math.sin(since * 1.1));
        }
        int hit = fight.impact();
        if (hit != EmperorFight.NEVER) {
            // Nobody has done anything about it: he comes out with all he has.
            if (t < hit) return part(6, t, 14, lifts(soft((t - hit + 26) / 20.0)));
            return part(7, t, 3, lies(0));
        }
        double left = fight.bumps == EmperorFight.NEVER ? 99 : fight.bumps - t;
        if (left > -10 && left < 12) {
            // He jumps up a little and drops on whoever is too near.
            y += left > 0 ? 1.7 * Math.sin(Math.PI * (12 - left) / 12.0 * .8) : 0;
            double lands = left <= 0 ? Math.exp(left * .35) : 0;
            return shell().move(0, -2 * lands, 0);
        }
        // Otherwise he shuffles over the sand like a barrel with something alive in it.
        double fast = Math.min(1, Math.hypot(aside, ahead) / .15);
        y += .14 * fast * Math.abs(Math.sin(t * .42));
        return shell().set("hips", .03 * fast * Math.sin(t * .42), 0, .06 * fast * Math.sin(t * .42));
    }

    /** On his back: he waves his legs, and his soft belly lies open. */
    private Stance flipped(int t) {
        int up = fight.length() - GETS_UP;
        folds = 1;
        double struggle = .6 + .4 * Math.sin(t * .13);
        if (t < TURNED) {
            double k = t / (double) TURNED;
            y += mix(.5, UPSIDE, k);
            flies(t, 0, TURNED, THROWN);
            roll = Math.PI * soft(k * 1.05);
            Stance s = shell().towards(waves(t, struggle), soft((t - 6) / 12.0));
            eyesIn = 1 - soft((t - 8) / 10.0);
            folds = 1;
            return s;
        }
        if (t < up) {
            double lands = Math.exp(-(t - TURNED) * .3);
            y += UPSIDE - .5 * lands;
            roll = Math.PI + .10 * struggle * Math.sin(t * .21);
            return waves(t, struggle);
        }
        // He throws himself round, and stands again.
        double k = (t - up) / (GETS_UP - 4.0);
        y += k >= 1 ? 0 : UPSIDE * (1 - soft(k));
        flies(t, up, up + GETS_UP - 4, 1.6);
        roll = Math.PI * (1 + soft(k));
        folds = 1 - soft((k - .8) * 4);
        if (k >= 1) roll = 0;
        return waves(t, struggle).towards(guards(), soft((k - .35) / .65));
    }

    private Stance waves(int t, double struggle) {
        Foot[] feet = new Foot[6];
        for (int i = 0; i < feet.length; i++) {
            double beat = t * .42 + i * 1.9;
            // Down from him is up in the air now.
            feet[i] = foot(i, .80 + .14 * struggle * Math.sin(beat * .7), -8 + 8 * struggle * Math.sin(beat));
        }
        Stance s = stance(feet);
        for (int side = 1; side >= -1; side -= 2) {
            double beat = t * .23 + side;
            arm(
                    s,
                    side,
                    1.35 + .15 * Math.sin(beat),
                    .15,
                    .9 + .3 * Math.sin(beat * 1.3),
                    -.25 + .3 * struggle * Math.sin(beat),
                    .4 + .4 * Math.sin(beat * .8),
                    -.35 + .35 * struggle * Math.sin(beat * 1.1),
                    .3 + .3 * Math.sin(beat * 2));
        }
        mouth = .5 + .3 * Math.sin(t * .3);
        return s;
    }

    // ---------------------------------------------------------------- the whirlpool

    /** Both claws out to the sides, just over the sand, see {@link EmperorFight#CLAWS}. */
    private Stance spreads(double k) {
        double step = Math.sin(Math.PI * legs.swing());
        Stance s = stance(1, 0)
                .hips(0, -2.4 - .8 * step, 0)
                .set("hips", .05 * wave(.2, 0) * k, 0, .05 * wave(.2, 1.5) * k);
        for (int side = 1; side >= -1; side -= 2)
            claw(
                    s,
                    side,
                    EmperorFight.CLAWS * UNITS - 21,
                    9 + .8 * wave(.2, side),
                    2,
                    1.57,
                    .14,
                    .45 + .2 * wave(.3, side),
                    .8);
        mouth = .5;
        return s;
    }

    private Stance whirls(int t) {
        int there = EmperorFight.GETS_THERE;
        if (t < there) {
            flies(t, 3, there, 2.2);
            folds = Math.sin(Math.PI * Math.clamp((t - 3) / (there - 3.0), 0, 1));
            Stance s = stance(.94, -2).set("hips", -.12, 0, 0);
            return part(1, t, 5, claws(s, 25, 26, 14, .4, -.6, .7, .4));
        }
        if (t < EmperorFight.SWIRLS) {
            // He drives his legs into the sand and stretches his arms: from here on nothing moves him.
            double k = soft((t - there) / 20.0);
            Stance s = lifts(.7 * (1 - k)).towards(spreads(0), (float) k);
            return part(2, t, 6, s);
        }
        if (t < EmperorFight.OVER) return part(3, t, 6, spreads(1));
        return part(4, t, 14, dizzy());
    }

    // ---------------------------------------------------------------- rage and dizziness

    private Stance rages(int t) {
        int burst = EmperorFight.BURST;
        if (t < burst) {
            // Something in him wants out: he shakes, lower and lower.
            double k = soft(t / 20.0), shakes = k * Math.sin(t * 2.2);
            Stance s = stance(1, 0).hips(.6 * shakes, -5 * k, 0).set("hips", .14 * k, 0, .03 * shakes);
            claws(s, 17, 9, 16, -1.1, .3, 0, .4);
            return part(1, t, 6, s);
        }
        if (t < burst + 22) {
            double shakes = .03 * Math.sin(t * 2.4);
            Stance s = stance(1, 0).hips(0, 4.2, -3).set("hips", -.34 + shakes, 0, shakes);
            claws(s, 30, 34, 15, .5 + shakes, -.75 + shakes, .9, .4);
            mouth = .95;
            return part(2, t, 4, s);
        }
        return part(3, t, 10, guards());
    }

    /** His belly on the sand, his legs anywhere, and his eyes go round. */
    private Stance dizzy() {
        double round = fight.now() * .16;
        Stance s = stance(1.06, 0).hips(1.2 * Math.sin(round * .5), -6.4 + .4 * Math.sin(round), 0);
        s.set("hips", .07 + .03 * Math.sin(round * .5), 0, .06 * Math.sin(round * .5));
        for (int side = 1; side >= -1; side -= 2)
            claw(s, side, 22, 6.6 + .5 * Math.sin(round * .5 + side), 18, -.2, .10, .28, .3);
        mouth = .45 + .15 * Math.sin(round);
        return s;
    }

    private Stance stunned(int t) {
        if (fight.flipped) return flipped(t);
        int left = fight.length() - t;
        return left > 10 ? part(1, t, 8, dizzy()) : part(2, t, 10, guards());
    }

    @Override
    Stance hold(Act act, int t) {
        return switch (act) {
            case ENTER -> enters(t);
            case WATCH -> guards();
            case CLOSE -> closes(t);
            case SLAM -> slams(t);
            case DASH -> dashes(t);
            case BURROW -> burrows(t);
            case BUBBLES -> blows(t);
            case TIDE -> tide(t);
            case SHELL -> hides(t);
            case WHIRL -> whirls(t);
            case RAGE -> rages(t);
            case STUN -> stunned(t);
        };
    }

    // ---------------------------------------------------------------- his end

    /** The tick in which the last wave is over him. */
    double washed() {
        return FETCHED + (endZ - FROM) / FAST;
    }

    @Override
    Stance falls(int t) {
        if (t == 0) {
            endX = x;
            endZ = z;
            endYaw = yaw;
        }
        x = endX;
        z = endZ;
        yaw = endYaw;
        y = floor(z);
        double gone = Math.max(0, t - washed() - 4);
        Stance s;
        if (t < DROPS) {
            double k = soft(t / 10.0), shakes = Math.sin(t * 1.8);
            s = stance(1, 0).hips(0, 2.4 * k, -2.4 * k).set("hips", -.26 * k, 0, .08 * shakes);
            arms(s, 1.1, -.5 + .1 * shakes, .5, -.9, .2, -.9 + .15 * shakes, .9);
            mouth = .9;
        } else {
            // His legs give way, and he lies there until the sea comes for him.
            double lies = Math.exp(-(t - DROPS) * .22);
            folds = soft((t - DROPS) / 8.0);
            s = stance(1.12, 1).hips(0, -7.4 + 3 * lies, 0).set("hips", .04, 0, 0);
            claws(s, 24, 6.4, 17, .35, .12, .45, .2);
            mouth = .3;
            eyesIn = .45 * soft((t - DROPS) / 14.0);
        }
        s = part(t < DROPS ? 1 : 2, t, t < DROPS ? 6 : 9, s);
        shown = s.copy();
        if (gone > 0) {
            // It takes him along, out and down.
            double k = gone / (ENDS - washed() - 4);
            z -= .012 * gone * gone + .12 * gone;
            y += .5 * soft(gone / 6) - 11 * soft((k - .15) / .7);
            yaw += .5 * soft(k);
            s.set("hips", .04 + .10 * Math.sin(gone * .2), 0, .14 * Math.sin(gone * .16));
        }
        return crown(s, t);
    }

    /** Where on the beach his crown is left. */
    double[] stays() {
        double sin = Math.sin(endYaw), cos = Math.cos(endYaw);
        return Lair.REEF.within(endX + 6.6 * sin + 1.6 * cos, endZ + 6.6 * cos - 1.6 * sin, 2.6);
    }

    /** His crown falls from his head, rolls over the sand and stays there. */
    private Stance crown(Stance s, int t) {
        if (t < DROPS + 4) return s;
        double k = (t - DROPS - 4) / 16.0, roll = soft(k);
        float[] hips = s.angles("hips");
        Quaternionf turn = new Quaternionf().rotateY(hips[1]).rotateX(hips[0]).rotateZ(hips[2]);
        double sin = Math.sin(endYaw), cos = Math.cos(endYaw);
        double hops = k >= 1 ? 0 : Math.abs(Math.sin(Math.PI * Math.min(1, k) * 2.5)) * 1.1 * (1 - k);
        double[] stays = stays();
        double cx = mix(endX + 1.4 * sin, stays[0], roll), cz = mix(endZ + 1.4 * cos, stays[1], roll);
        double cy = mix(4.3, .42, drop(k * 2)) + hops;
        // Seen from him, wherever the water has taken him by now.
        double dx = cx - x, dz = cz - z, s2 = Math.sin(yaw), c2 = Math.cos(yaw);
        Vector3f to = new Vector3f((float) ((dx * c2 - dz * s2) * UNITS), (float) ((cy - y) * UNITS), (float)
                ((dx * s2 + dz * c2) * UNITS));
        to.sub(s.x, HIPS + s.y, s.z);
        turn.conjugate().transform(to).sub(CROWN);
        s.free("crown").shift("crown", to.x, to.y, to.z);
        return s.set("crown", 2 * Math.PI * roll + .30, endYaw - yaw, .16 * roll);
    }

    // ---------------------------------------------------------------- whatever hangs loose on him

    @Override
    void shake(Stance s, float jolt) {
        s.add("hips", -.35 * jolt, 0, .2 * jolt * Math.sin(fight.now()));
        feet(s);
        double side = swayAside.pulled(Math.clamp(-aside * 1.1, -.6, .6), .16, .80);
        double front = swayAhead.pulled(Math.clamp(-ahead * 1.1 + (y - lastY) * .35, -.6, .6), .16, .80);
        double nod = nods.pulled(Math.clamp((y - lastY) * .5, -.5, .5), .20, .76);
        double rock = rocks.pulled(Math.clamp(-aside * .3, -.14, .14) + jolt * .5, .22, .74);
        double open = gapes.pulled(mouth, .3, .62);
        for (int hand = 1; hand >= -1; hand -= 2) {
            String end = end(hand);
            double own = wave(.13, hand), look = Math.clamp(eyes + .05 * wave(.09, hand), -1.5, 1.5);
            boolean round = fight.act() == Act.STUN && !fight.flipped || dying();
            if (round) look = Math.sin(fight.now() * .16 + hand);
            s.set(
                    "eye" + end,
                    .10 + .05 * own + .5 * nod + (round ? .3 * Math.cos(fight.now() * .16) : 0),
                    look,
                    side * .5);
            s.shift("eye" + end, -hand * 1.4 * eyesIn, -10.5 * eyesIn, -4 * eyesIn);
            s.set("jaw" + end, .05 * own, hand * open, 0);
            s.set(
                    "feeler" + end,
                    .10 * own + front - nod,
                    hand * .12 * wave(.11, hand + 1),
                    .10 * wave(.17, hand) + .45 * side + hand * nod);
            s.set("fan" + end, -.18 + front + .06 * own, hand * .25, hand * .16 + side * .9);
        }
        s.set("beard", .06 + front - .5 * nod + .05 * wave(.12, 0), 0, side * .8 + .05 * wave(.09, 2));
        if (!dying()) s.set("crown", .5 * front, 0, rock);
    }

    /** They stand where they stand, however the rest of him is held; only what is folded goes with him. */
    private void feet(Stance s) {
        folded += (folds - folded) * (folds > folded ? .5 : .6);
        if (Math.abs(folds - folded) < .02) folded = folds;
        if (folded >= 1) legs.plant(x, z, yaw);
        else legs.walk(x, z, yaw);
        float k = (float) folded;
        s.feet(foot(0, s.right, k), foot(1, s.left, k));
        s.midFeet(foot(2, s.midRight, k), foot(3, s.midLeft, k));
        s.foreFeet(foot(4, s.foreRight, k), foot(5, s.foreLeft, k));
    }

    private Foot foot(int i, Foot folded, float k) {
        return k >= 1
                ? folded
                : legs.seen(i, x, y, z, yaw, floor(legs.z(i)), ANKLE).towards(folded, k);
    }
}
