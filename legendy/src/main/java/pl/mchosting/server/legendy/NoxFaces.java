package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.NoxFight.CUTS;
import static pl.mchosting.server.legendy.NoxProps.soft;
import static pl.mchosting.server.legendy.NoxProps.spot;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.DuelBody.Solid;
import pl.mchosting.server.legendy.NoxFight.Act;
import pl.mchosting.server.legendy.NoxFight.Cut;
import pl.mchosting.server.legendy.NoxFight.Lane;
import pl.mchosting.server.legendy.NoxFight.Sickle;
import pl.mchosting.server.legendy.NoxFight.Star;

/**
 * The other two faces of Nox, which he shows in the second phase: one laughs, the other one weeps. Each is a hood with a
 * mask that glows, a wisp of smoke and a dagger. They hover behind his shoulders, and wherever {@link NoxFight} says that
 * one of them strikes, that is where it goes.
 */
final class NoxFaces {
    static final List<String> MODELS = List.of("laugh", "laugh_face", "weep", "weep_face", "wisp");

    private static final String DAGGER = "eclipse_fury_blade_r";
    /** How large they are, and how large their daggers: as large as his. */
    private static final double HEAD = 2.4, BLADE = 1.9;
    /** Where they hover, seen from his feet: how far beside him, how high and how far behind. */
    private static final double BESIDE = 2.5, OVER = 3.9, BEHIND = 1.1;
    /** How far under the hood the smoke begins. */
    private static final double NECK = .8;
    /** How high they fly when they pierce whoever is in their way. */
    private static final double LOW = 2.3;
    /** Ticks one stays where it has cut, and in which it is gone from there. */
    private static final int STAYS = 6, SINKS = 8;

    /**
     * How a dagger is held, seen from the hood.
     *
     * @param out to the side the hand is on, {@code down} how far the point looks down, {@code turn} and to the outside
     */
    private record Hand(double out, double up, double ahead, double down, double turn) {
        Hand towards(Hand to, double k) {
            return new Hand(
                    out + (to.out - out) * k,
                    up + (to.up - up) * k,
                    ahead + (to.ahead - ahead) * k,
                    down + (to.down - down) * k,
                    turn + (to.turn - turn) * k);
        }
    }

    private static final Hand RESTS = new Hand(1.25, -1.5, .9, .5, -.25), RAISED = new Hand(.8, .9, -.4, -2.1, .1);
    private static final Hand STRUCK = new Hand(.2, -1.3, 1.7, .75, 0), WOUND = new Hand(1.6, -1.1, -.9, .15, 2.2);
    private static final Hand SWEPT = new Hand(-.7, -1.2, 1.2, .1, -1.2), AHEAD = new Hand(.3, -.7, 1.8, .05, 0);
    private static final Hand HANGS = new Hand(1, -2, .4, 1.35, 0);

    /**
     * Where one of them wants to be.
     *
     * @param nods how far it looks down, {@code leans} how far to its side
     * @param size 0 when it is not to be seen
     * @param pull how much of the way there it goes in this tick
     */
    private record Pose(
            double x, double y, double z, double yaw, double nods, double leans, Hand hand, double size, double pull) {}

    private final NoxProps props;
    private final NoxFight fight;
    private final List<Face> faces = new ArrayList<>();
    private boolean beaten;

    NoxFaces(NoxProps props, NoxFight fight) {
        this.props = props;
        this.fight = fight;
    }

    private final class Face {
        /** Which one it is: 1 laughs, 2 weeps; and on which side of him it hovers. */
        private final int who, side;

        private final ItemDisplay hood, mask, wisp, blade;
        private double x, y, z, yaw, nods, leans, size;
        private Hand hand = RESTS;
        /** How far the smoke hangs back and to the side. */
        private double drags, sways;
        /** The cut it makes or has just made, or null. */
        private Cut cut;

        Face(int who, NoxMotion him) {
            this.who = who;
            side = who == 1 ? 1 : -1;
            x = him.x;
            y = him.y + OVER + .8;
            z = him.z;
            yaw = him.yaw;
            String name = "eclipse_" + (who == 1 ? "laugh" : "weep");
            hood = props.model(name, head(1));
            mask = props.model(name + "_face", head(1));
            wisp = props.model("eclipse_wisp", smoke());
            blade = props.model(DAGGER, dagger());
        }

        // ------------------------------------------------------------ what it does

        private Pose wants(NoxMotion him) {
            int now = fight.now(), t = fight.at();
            if (fight.cut != null && fight.cut.who() == who) cut = fight.cut;
            if (cut != null && now > cut.hit() + STAYS + SINKS) cut = null;
            if (cut != null) return cuts(cut.hit() - now);
            for (Sickle sickle : fight.sickles)
                if (sickle.who == who && now < sickle.born + 11) return reaps(sickle, sickle.born - now);
            Star star = fight.act() == Act.STAR ? fight.star : null;
            if (star != null && star.who() != 0 && now < star.ends()) return draws(star, now);
            if (fight.act() == Act.DARKNESS && fight.at() > NoxFight.FALLS) {
                double k = (t - fight.impact() + 4) / 9.0;
                if (who >= fight.dashes.size() || k < 0 || k > 1) return away();
                Lane lane = fight.dashes.get(who);
                double along = k * lane.reach();
                return new Pose(lane.x(along), LOW, lane.z(along), lane.way(), .1, 0, AHEAD, 1, 1);
            }
            return hovers(him);
        }

        private Pose away() {
            return new Pose(x, y, z, yaw, nods, leans, hand, 0, 0);
        }

        /** Beside him, whatever he does; where he goes down into the floor or up into the sky they go along. */
        private Pose hovers(NoxMotion him) {
            double sin = Math.sin(him.yaw), cos = Math.cos(him.yaw), t = fight.now() * .09 + 2 * who, big = him.size;
            boolean dazed = fight.act() == Act.STUN, tired = dazed || fight.tired();
            double beside = side * (BESIDE + (tired ? .5 : 0)) * big, back = (BEHIND - (tired ? .7 : 0)) * big;
            double px = him.x + beside * cos - back * sin, pz = him.z - beside * sin - back * cos;
            double py = him.y + (OVER + .22 * Math.sin(t * 1.3) - (dazed ? 1.2 : tired ? .7 : 0)) * big;
            double laughs = who == 1 ? .07 * Math.sin(fight.now() * .8) : 0;
            return new Pose(
                    px,
                    py,
                    pz,
                    him.yaw - side * (tired ? 0 : .12),
                    dazed ? .55 + .12 * Math.sin(t) : .16 + laughs + (tired ? .25 : 0),
                    side * (dazed ? .3 * Math.sin(t * .8) : .1) + .05 * Math.sin(t * .7),
                    tired ? HANGS : RESTS,
                    big,
                    .34);
        }

        /** Out of the floor behind somebody, and down on them with the dagger. */
        private Pose cuts(int left) {
            double rises = soft((NoxFight.GROWS + 14 - left) / 12.0),
                    falls = left > 4 ? 0 : left < 0 ? 1 : 1 - left / 4.0;
            falls *= falls;
            double ahead = -.6 * rises * (1 - falls) + 2.4 * falls, sinks = soft((-left - STAYS) / (double) SINKS);
            double sin = Math.sin(cut.way()), cos = Math.cos(cut.way());
            return new Pose(
                    cut.x() + ahead * sin,
                    -2.4 + 6.4 * rises - 1.5 * falls - 4.5 * sinks,
                    cut.z() + ahead * cos,
                    cut.way(),
                    .25 + .35 * falls,
                    0,
                    left > 4 ? RAISED : RAISED.towards(STRUCK, falls),
                    sinks < 1 ? 1 : 0,
                    1);
        }

        /** Behind a sickle that grows, until it has thrown it. */
        private Pose reaps(Sickle sickle, int left) {
            double k = left > 0 ? 0 : Math.min(1, -left / 3.0), sin = Math.sin(sickle.way), cos = Math.cos(sickle.way);
            return new Pose(
                    sickle.x + .9 * k * sin,
                    3.1 - .3 * k,
                    sickle.z + .9 * k * cos,
                    sickle.way - side * (.35 - .8 * k),
                    .2,
                    side * (.2 - .4 * k),
                    WOUND.towards(SWEPT, k),
                    1,
                    left > 0 ? .3 : .7);
        }

        /** They take turns: while one of them cuts, the other one goes to where the next cut begins. */
        private Pose draws(Star star, int now) {
            int next = who - 1, cut = Math.floorDiv(now - star.first(), star.every());
            while (next < cut) next += 2;
            if (next >= CUTS) return new Pose(x, 3.2, z, yaw, .2, 0, RESTS, 1, .2);
            Lane lane = star.lane(next);
            boolean cuts = next == cut;
            double along = cuts ? (now - star.hits(next)) / (double) star.every() * lane.reach() : -.6;
            return new Pose(
                    lane.x(along),
                    cuts ? LOW : LOW + .5,
                    lane.z(along),
                    lane.way(),
                    .1,
                    0,
                    cuts ? AHEAD : WOUND,
                    1,
                    cuts ? 1 : .38);
        }

        // ------------------------------------------------------------ how it moves

        void step(NoxMotion him) {
            Pose to = wants(him);
            // Whoever is not to be seen may come out anywhere.
            double pull = size < .05 && to.size > 0 && cut != null ? 1 : to.pull, wasX = x, wasZ = z;
            if (size < .05 && to.size > 0 && Math.hypot(to.x - x, to.z - z) > 6) pull = 1;
            x += (to.x - x) * pull;
            y += (to.y - y) * pull;
            z += (to.z - z) * pull;
            yaw += FootFight.between(yaw, to.yaw) * Math.min(1, pull * 1.4);
            nods += (to.nods - nods) * Math.max(.3, pull);
            leans += (to.leans - leans) * Math.max(.3, pull);
            hand = hand.towards(to.hand, cut != null && cut.hit() - fight.now() > 4 ? .3 : Math.max(.3, pull));
            size += Math.clamp(to.size - size, -.2, .17);
            double dx = x - wasX, dz = z - wasZ, sin = Math.sin(yaw), cos = Math.cos(yaw);
            if (Math.hypot(dx, dz) > 5) dx = dz = 0;
            double t = fight.now() * .16 + who;
            drags += (Math.clamp(1.5 * (dx * sin + dz * cos), -.6, 1.25) + .12 + .07 * Math.sin(t) - drags) * .3;
            sways += (Math.clamp(-1.2 * (dx * cos - dz * sin), -.7, .7) + .09 * Math.sin(t * .8) - sways) * .3;
            boolean fast = to.pull >= 1;
            if (!fast && props.clock % 2 != 0) return;
            int ticks = fast ? 1 : 2;
            DuelProps.glide(hood, head(1), ticks);
            DuelProps.glide(mask, head(1.01), ticks);
            DuelProps.glide(wisp, smoke(), ticks);
            DuelProps.glide(blade, dagger(), ticks);
        }

        private float large(double much) {
            return (float) (much * Math.max(.01, size));
        }

        private Quaternionf turned() {
            return new Quaternionf().rotationYXZ((float) yaw, (float) nods, (float) leans);
        }

        private Transformation head(double more) {
            return LooseProps.held(spot(x, y, z), turned(), large(HEAD * more));
        }

        private Transformation smoke() {
            Quaternionf turn = new Quaternionf().rotationYXZ((float) yaw, (float) drags, (float) sways);
            return LooseProps.held(spot(x, y - NECK * size, z), turn, large(HEAD));
        }

        private Transformation dagger() {
            Quaternionf body = new Quaternionf().rotationYXZ((float) yaw, (float) (nods * .5), 0);
            Vector3f at = body.transform(
                            spot(side * hand.out, hand.up, hand.ahead).mul((float) size))
                    .add((float) x, (float) y, (float) z);
            Quaternionf turn = body.rotateY((float) (side * hand.turn)).rotateX((float) hand.down);
            return LooseProps.held(at, turn, large(BLADE));
        }

        List<ItemDisplay> parts() {
            return List.of(hood, mask, wisp, blade);
        }
    }

    // ---------------------------------------------------------------- both of them

    /** One tick, after he has moved. */
    void follow(NoxMotion him) {
        if (beaten || !fight.awakened()) return;
        if (faces.isEmpty()) for (int who = 1; who <= 2; who++) faces.add(new Face(who, him));
        for (Face face : faces) face.step(him);
    }

    /** Where they are low enough to be in somebody's way. */
    void solids(List<Solid> out) {
        for (Face face : faces) if (face.cut != null && face.y > 1.5) out.add(Solid.round(face.x, face.z, 1));
    }

    /** They were only what he made of them, so they go first. */
    void dies() {
        beaten = true;
        for (Face face : faces) {
            props.smokes(face.x, face.y - .6, face.z, 24, .6);
            for (ItemDisplay part : face.parts()) props.vanishes(part, 11);
        }
        faces.clear();
    }

    void remove() {
        for (Face face : faces) face.parts().forEach(ItemDisplay::remove);
        faces.clear();
    }
}
