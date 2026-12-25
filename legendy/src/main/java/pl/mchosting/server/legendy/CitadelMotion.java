package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.List;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.CitadelFight.Act;
import pl.mchosting.server.legendy.rig.Rig;
import pl.mchosting.server.legendy.rig.Stance;

/**
 * How the guardian of the geode moves. Shut he is a ball of four shells, and everything else is in it. When they open
 * like gates it comes out from between them and hangs in the air. Nothing of him is joined to anything else, so each
 * part goes its own way to where an act wants to have it, a little late and a little too far. Only what has to be
 * somewhere in time is put there. Pure logic, no Bukkit.
 */
final class CitadelMotion extends DuelMotion<Act> {
    /** Ticks: of his end; in which his shells fall down there, one after another; and in which his heart bursts. */
    static final int ENDS = 220;

    static final int[] SHELLS_FALL = {14, 28, 42, 56};
    static final int BURSTS = 96;
    /** How high his middle is over the floor when he hangs in the air, and under the ceiling. */
    static final double HOVERS = 5.2, UP = 15;
    /** The same when his point sticks in the floor. */
    static final double STUCK = 3.5;
    /** The tick of his entrance in which he strikes his fists together. */
    static final int CLASH = 98;
    /** Which way the middle of a gate and of a wall is from the middle of the ball. */
    private static final double GATE = Math.PI / 4, WALL = 3 * Math.PI / 4;
    /** Before he sets out as a boulder he goes back a little and spins where he is, so fast. */
    private static final double BACK = .9, WHIRLS = .5;
    /** Over so many ticks he falls from the ceiling, and his fists come down. */
    private static final int PLUNGE = 11, SLAM = 6;
    /** How high the lowest of his parts is over the floor. */
    private static final double LOW = .62;
    /** How high the middle of a fist is that lies on the floor, or of one that has struck it. */
    private static final double LIES = .95, SUNK = .72;

    static final int CANNONS = CitadelFight.SHARDS;
    /** So many ticks early he already points where his beams will be: that is how late everybody sees it. */
    static final int AHEAD = 2;
    /** Where his eye looks out of his head, in units from the middle of that. */
    private static final Vector3f WINDOW = new Vector3f(0, 5.75f, 7.59f);

    /** A part that hangs in the air, seen from his middle in the units of his model. */
    private final class Stone {
        private final String bone;
        private final Vector3f joint = new Vector3f();
        private final Vector3f at = new Vector3f(), speed = new Vector3f(), to = new Vector3f();
        private final Quaternionf turn = new Quaternionf(), turned = new Quaternionf();
        private double pull;

        private Stone(String bone) {
            this.bone = bone;
            // Every part hangs on his middle, so its joint says where it was drawn.
            joint.set(rig.bones().get(rig.index(bone)).joint());
            stones.add(this);
        }

        /**
         * Says where it has to go.
         *
         * @param pull how eagerly it goes there, 1 for being there at once
         */
        private void goes(Vector3f to, Quaternionf turned, double pull) {
            this.to.set(to);
            this.turned.set(turned);
            this.pull = pull;
        }

        private void goes(double x, double y, double z, Quaternionf turned, double pull) {
            goes(new Vector3f((float) x, (float) y, (float) z), turned, pull);
        }

        private void step(Stance s) {
            if (pull >= 1) {
                speed.zero();
                at.set(to);
                turn.set(turned);
            } else {
                speed.fma((float) pull, new Vector3f(to).sub(at)).mul(.6f);
                at.add(speed);
                turn.slerp(turned, (float) Math.min(1, 1.2 * pull)).normalize();
                // He may open while he lies on his head, and nothing may fall out of him through the floor.
                double under = LOW - y - CitadelMotion.this.turn.transform(new Vector3f(at)).y / toX(1);
                if (under > 0 && this != point)
                    at.add(CitadelMotion.this.turn.transformInverse(new Vector3f(0, (float) toX(under), 0)));
            }
            Vector3f angles = angles(turn);
            s.set(bone, angles.x, angles.y, angles.z).shift(bone, at.x - joint.x, at.y - joint.y, at.z - joint.z);
        }
    }

    private final Rig rig;
    private final CitadelFight fight;
    private final List<Stone> stones = new ArrayList<>();
    private final Stone helm, eye, point;
    /** Of every pair the right one comes first. */
    private final Stone[] gates, walls, towers, fists;

    private final Stone[] cannons = new Stone[CANNONS];

    /** How all of him is turned. */
    private final Quaternionf turn = new Quaternionf();
    /** Ticks since the beginning, for everything that only breathes. */
    private int age;
    /** How far his heart has turned, how far the ring of his cannons, and how fast that turns. */
    private double heart, ring, whirl;
    /** Speed of his middle up and down, and how far he leans because he goes somewhere. */
    private double lift, leanX, leanZ;
    /** Where his fight was a tick ago, and for how many ticks he still hops off a wall. */
    private double wasX, wasZ;

    private int hop, leg;
    /** The height from which he falls. */
    private double high;
    /** How eagerly his eye goes back into its window, 0 when it has somewhere else to be. */
    private double home;

    CitadelMotion(Rig rig, CitadelFight fight) {
        super(rig, fight, 0, ENDS);
        this.rig = rig;
        this.fight = fight;
        gates = pair("gate");
        walls = pair("wall");
        towers = pair("tower");
        fists = pair("fist");
        helm = new Stone("helm");
        eye = new Stone("eye");
        point = new Stone("point");
        for (int i = 0; i < CANNONS; i++) cannons[i] = new Stone("cannon" + (i + 1));
        x = wasX = fight.x;
        z = wasZ = fight.z;
        y = CitadelFight.BALL;
        turn.rotationY((float) fight.faces);
    }

    private Stone[] pair(String name) {
        return new Stone[] {new Stone(name + "_r"), new Stone(name + "_l")};
    }

    // ---------------------------------------------------------------- where he is

    @Override
    void place(Act act) {
        // His height and the way he is turned are his own and stay from tick to tick.
        double goneX = fight.x - wasX, goneZ = fight.z - wasZ;
        if (Math.hypot(goneX, goneZ) > 1.5) goneX = goneZ = 0;
        x = wasX = fight.x;
        z = wasZ = fight.z;
        leanX += (goneX - leanX) * .15;
        leanZ += (goneZ - leanZ) * .15;
        age++;
        heart += .035;
    }

    /** All of him is in one tick what the last one left; nothing has to be blended. */
    @Override
    Stance blend(Stance from, Stance to, float k) {
        return to;
    }

    /** His middle goes to a height. */
    private void rises(double to, double pull) {
        lift = (lift + (to - y) * pull) * .62;
        y += lift;
    }

    private void lies(double at) {
        lift = 0;
        y = at;
    }

    /** All of him turns to a side, leaning forward by {@code nod} and to his left by {@code tilt}. */
    private void turns(double way, double nod, double tilt, double pull) {
        turns(turned(nod, way, tilt), pull);
    }

    private void turns(Quaternionf to, double pull) {
        double off = 2 * Math.acos(Math.min(1, Math.abs(turn.dot(to))));
        // Never so fast that one could not see it.
        turn.slerp(to, (float) Math.min(pull, .4 / Math.max(.4, off))).normalize();
    }

    /** He turns as a ball does that rolls so many blocks. */
    private void rolls(double way, double blocks) {
        double angle = blocks / CitadelFight.BALL;
        turn.premul(new Quaternionf().rotationAxis((float) angle, (float) Math.cos(way), 0, (float) -Math.sin(way)));
    }

    private static Quaternionf turned(double pitch, double yaw, double roll) {
        return new Quaternionf().rotateY((float) yaw).rotateX((float) pitch).rotateZ((float) roll);
    }

    /**
     * The angles of a turn as {@link Stance} and {@link DuelBody} want them: round the upright axis, then forward, then
     * sideways. Under the ceiling he looks straight down, where the first and the last of them are the same.
     */
    private static Vector3f angles(Quaternionf turn) {
        Vector3f ahead = turn.transform(new Vector3f(0, 0, 1)), side = turn.transform(new Vector3f(1, 0, 0));
        double pitch = Math.asin(Math.clamp(-ahead.y, -1, 1));
        if (Math.abs(ahead.y) > .99999) return new Vector3f((float) pitch, (float) Math.atan2(-side.z, side.x), 0);
        double roll = Math.atan2(side.y, turn.transform(new Vector3f(0, 1, 0)).y);
        return new Vector3f((float) pitch, (float) Math.atan2(ahead.x, ahead.z), (float) roll);
    }

    /** A spot of the arena, seen from his middle in the units of his model. */
    private Vector3f seen(double px, double py, double pz) {
        return turn.transformInverse(new Vector3f((float) toX(px - x), (float) toX(py - y), (float) toX(pz - z)));
    }

    /** The turn of something that is held that way in the arena, however he himself is turned. */
    private Quaternionf seen(Quaternionf turned) {
        return new Quaternionf(turn).conjugate().mul(turned);
    }

    /** Which way somebody is from his middle, seen from the way he looks. */
    private double aside() {
        Vector3f to = seen(lookX, y, lookZ);
        return Math.atan2(to.x, to.z);
    }

    // ---------------------------------------------------------------- what he looks like

    private double sway(double fast, double late) {
        return Math.sin(age * fast + late);
    }

    /** A pair, given by its right one. */
    private static void both(
            Stone[] pair, double x, double y, double z, double pitch, double yaw, double roll, double pull) {
        pair[0].goes(x, y, z, turned(pitch, yaw, roll), pull);
        pair[1].goes(-x, y, z, turned(pitch, -yaw, -roll), pull);
    }

    /** Everything is in the ball, and its shells are {@code gap} units apart. */
    private void ball(double gap, double pull) {
        both(gates, gap, 0, gap, 0, 0, 0, pull);
        both(walls, gap, 0, -gap, 0, 0, 0, pull);
        both(towers, 1, -2, 0, 0, 0, 0, pull);
        both(fists, 1, -3, 0, 0, 0, 0, pull);
        helm.goes(0, -6, 0, new Quaternionf(), pull);
        point.goes(0, 8, 0, new Quaternionf(), pull);
        for (Stone cannon : cannons) cannon.goes(0, 0, 0, new Quaternionf(), pull);
    }

    /**
     * The fortress: his shells stand open behind him, his towers beside his head and his cannons over it like a crown.
     *
     * @param wide how far apart all of it is, 1 for as he likes it best
     */
    private void fort(double wide, double pull) {
        double breath = sway(.055, 0), other = sway(.055, 1.9);
        // Whatever hangs in the air stays back a little when he sets out.
        Vector3f late = seen(x + 9 * leanX, y, z + 9 * leanZ);
        shells(wide, late, breath, other, pull);
        for (int side = 0; side < 2; side++) {
            int s = side == 0 ? 1 : -1;
            towers[side].goes(
                    15.4 * s * wide - .8 * late.x,
                    11 + 1.1 * sway(.07, side),
                    -2 - .8 * late.z,
                    turned(0, .1 * s * breath, 0),
                    pull);
            fists[side].goes(
                    17.5 * s * wide - .5 * late.x,
                    -14 + 1.6 * sway(.06, 2.4 + side * 2.2),
                    14 - .5 * late.z,
                    turned(.25 + .06 * other, -.15 * s, 0),
                    pull);
        }
        double aside = aside(), far = Math.max(3, Math.hypot(lookX - x, lookZ - z));
        double down = Math.atan2(y + 2 - 1.6, far) * .7;
        helm.goes(0, 13 + .7 * sway(.05, 1), 3, turned(down, Math.clamp(aside, -.9, .9), .04 * other), pull);
        point.goes(-.6 * late.x, -13 + .8 * sway(.05, 3), -.6 * late.z, turned(0, .012 * age, 0), pull);
        crown(wide, pull);
    }

    private void shells(double wide, Vector3f late, double breath, double other, double pull) {
        for (int side = 0; side < 2; side++) {
            int s = side == 0 ? 1 : -1;
            gates[side].goes(
                    (28 + breath) * s * wide - 1.3 * late.x,
                    -8 * wide,
                    -6 - 1.3 * late.z,
                    turned(0, (2.2 + .05 * breath) * s, (.5 + .04 * other) * s),
                    .8 * pull);
            walls[side].goes(
                    (29 + other) * s * wide - 1.5 * late.x,
                    19 * wide,
                    -9 - 1.5 * late.z,
                    turned(0, (.62 + .05 * other) * s, (-.62 + .04 * breath) * s),
                    .8 * pull);
        }
    }

    /** His cannons over his head; they go in and out one after another like the pipes of an organ. */
    private void crown(double wide, double pull) {
        for (int i = 0; i < CANNONS; i++) {
            double a = (i - 2.5) * .27 + .03 * sway(.04, 0), far = 30 * wide + 1.7 * sway(.12, -.9 * i);
            cannons[i].goes(
                    far * Math.sin(a),
                    10 + far * Math.cos(a),
                    -4,
                    turned(0, .02 * age, 0).rotateLocalZ((float) -a),
                    pull);
        }
    }

    /** He has shot all he had and has to cool down: he sinks, and everything on him hangs. */
    private void cools(boolean well) {
        rises(well ? HOVERS : 4.1 + .12 * sway(.13, .8), .14);
        turns(fight.faces, well ? 0 : .14, well ? 0 : .06 * sway(.13, 0), .2);
        if (well) fort(1, .2);
        else droops(.5, .2);
    }

    /** He has no strength left: his fists lie on the floor, his shells hang down, and his head rolls about. */
    private void droops(double dizzy, double pull) {
        fort(1, pull);
        double rolls = sway(.19, 0), nods = sway(.19, 1.6);
        helm.goes(
                1.6 * rolls * dizzy,
                10.5 + nods * dizzy,
                6,
                turned(.42 + .2 * nods * dizzy, .3 * rolls * dizzy, .3 * rolls * dizzy),
                pull);
        for (int side = 0; side < 2; side++) {
            int s = side == 0 ? 1 : -1;
            Vector3f on = seen(x, LIES, z);
            fists[side].goes(20 * s, on.y, 11, turned(.1, -.5 * s, .1 * s), pull);
            gates[side].goes(27 * s, -5, -8, turned(-.25, 2.35 * s, .95 * s), .8 * pull);
            walls[side].goes(28 * s, 9, -13, turned(-.5, .75 * s, -1.25 * s), .8 * pull);
            towers[side].goes(16 * s, 6 + .8 * sway(.13, side), 0, turned(.1, 0, -.22 * s), pull);
        }
        for (int i = 0; i < CANNONS; i++) {
            double a = (i - 2.5) * .5;
            cannons[i].goes(31 * Math.sin(a), 4 + 25 * Math.cos(a), -9, turned(-.5, 0, -1.25 * a), pull);
        }
    }

    // ---------------------------------------------------------------- what he does

    @Override
    Stance hold(Act act, int t) {
        home = 1;
        switch (act) {
            case ENTER -> enters(t);
            case WATCH -> {
                hovers(HOVERS, .1);
                fort(1, .2);
            }
            case ROLL -> rolls(t);
            case EYE -> looks(t);
            case VOLLEY -> shoots(t);
            case STARS -> slams(t);
            case CROSS -> crosses(t);
            case MAZE -> hangs(t);
            case GEODE -> locks(t);
            case COLLAPSE -> collapses(t);
            case RAGE -> rages(t);
            case STUN -> {
                boolean out = t > fight.length() - 16;
                rises((out ? HOVERS : STUCK) + (out ? 0 : .05 * sway(.19, 0)), .16);
                turns(fight.faces, out ? 0 : .16, out ? 0 : .07 * sway(.095, 0), .2);
                if (out) fort(1, .2);
                else droops(1, .3);
            }
        }
        return stance();
    }

    /** He hangs in the air, turns to whom he fights and leans the way he goes. */
    private void hovers(double high, double pull) {
        rises(high + .18 * sway(.07, 0), pull);
        Vector3f goes = new Vector3f((float) leanX, 0, (float) leanZ).rotateY((float) -fight.faces);
        turns(fight.faces, Math.clamp(1.1 * goes.z, -.2, .2), Math.clamp(-1.1 * goes.x, -.2, .2), .3);
    }

    private Stance stance() {
        Stance s = Stance.floating().set("heart", 0, heart, 0);
        for (Stone stone : stones) if (stone != eye) stone.step(s);
        // His head has to be where it goes before the eye can be in its window.
        if (home > 0) eye.goes(new Vector3f(WINDOW).rotate(helm.turn).add(helm.at), helm.turn, home);
        eye.step(s);
        Vector3f angles = angles(turn);
        pitch = angles.x;
        yaw = angles.y;
        roll = angles.z;
        return s;
    }

    private static double shivers(int t, double wide) {
        return wide * Math.sin(t * 2.3) * (t % 2 == 0 ? 1 : -1);
    }

    /** A boulder lies there. It trembles, light comes out of its cracks, it bursts open, and there he is. */
    private void enters(int t) {
        if (t < CitadelFight.UNFOLDS) {
            double k = t / (double) CitadelFight.UNFOLDS,
                    gap = t < CitadelFight.CRACKS ? 0 : .5 + .5 * ((t - CitadelFight.CRACKS) / 7);
            lies(CitadelFight.BALL + .03 * k);
            x += shivers(t, .05 * k * k);
            turns(turned(.05 * k * sway(1.7, 0), fight.faces, .05 * k * sway(2.1, 1)), 1);
            ball(gap, t < 2 ? 1 : .8);
            return;
        }
        int since = t - CitadelFight.UNFOLDS;
        boolean proud = t < CitadelFight.RISES + 4;
        rises(t < CitadelFight.UNFOLDS + 8 ? CitadelFight.BALL : proud ? HOVERS + 1.1 : HOVERS, .09);
        turns(fight.faces, proud ? -.2 : 0, 0, .3);
        fort(since < 8 ? 1.4 : proud ? 1.16 : 1, since < 8 ? .34 : .2);
        if (proud) {
            // He stretches himself and looks up.
            helm.goes(0, 14, 1, turned(-.35, 0, 0), .2);
            both(fists, 30, 2, 8, -.4, .5, .3, .2);
            return;
        }
        clash(t - CLASH, -4);
    }

    /** He strikes his fists together before him; {@code t} is 0 when they meet. */
    private void clash(int t, double high) {
        if (t < -10 || t > 12) return;
        double k = t < 0 ? drop((t + 6) / 6.0) : 1 - soft(t / 12.0);
        both(
                fists,
                mix(27, 7.6, k),
                high,
                mix(12, 19, k),
                mix(-.2, .1, k),
                mix(-.3, -1.35, k),
                0,
                t >= -6 && t <= 0 ? 1 : .4);
    }

    private void rolls(int t) {
        double first = fight.legs.getFirst().way();
        int leaves = fight.leaves, open = t - fight.weary();
        if (t <= CitadelFight.SHUTS) {
            rises(CitadelFight.BALL, .3);
            turns(first, 0, 0, .35);
            ball(0, t < CitadelFight.SHUTS ? .42 : 1);
            hop = leg = 0;
            return;
        }
        if (open >= 0) {
            // He has bounced about for too long.
            boolean well = !fight.tired();
            rises(well ? HOVERS : 3.9 + .25 * sway(.19, .8), .14);
            turns(fight.faces, well ? 0 : .14 * sway(.19, 1.6), well ? 0 : .16 * sway(.19, 0), .22);
            if (well) fort(1, .2);
            else droops(1.3, open < 8 ? .4 : .25);
            return;
        }
        ball(0, 1);
        if (t <= leaves) {
            double k = (t - CitadelFight.SHUTS) / (double) (leaves - CitadelFight.SHUTS), back = BACK * soft(k);
            x -= back * Math.sin(first);
            z -= back * Math.cos(first);
            lies(CitadelFight.BALL + Math.abs(shivers(t, .06 * k)));
            rolls(first, WHIRLS * k * CitadelFight.BALL);
            return;
        }
        double way = fight.legs.get(fight.leg).way(), gone = fight.rolled(t - leaves) - fight.rolled(t - leaves - 1);
        double back = BACK * (1 - soft((t - leaves) / 5.0));
        x -= back * Math.sin(way);
        z -= back * Math.cos(way);
        rolls(way, gone);
        if (leg != fight.leg) {
            leg = fight.leg;
            hop = 9;
        }
        double up = hop > 0 ? .7 * Math.sin(Math.PI * --hop / 9) : 0;
        lies(CitadelFight.BALL + up + .05 * Math.abs(sway(.9, 0)));
    }

    /** His eye drops out of its window, and its beam sweeps over the floor while it goes round him. */
    private void looks(int t) {
        if (t >= fight.weary()) {
            cools(!fight.tired());
            home = t < fight.weary() + 9 ? .5 : 1;
            return;
        }
        double way = fight.points(t + AHEAD);
        hovers(HOVERS + 1.3, .12);
        // All of him turns after his eye, but not as far.
        turns(fight.faces + .55 * between(fight.faces, way), 0, 0, .25);
        fort(1.12, .2);
        double aside = between(fight.faces + .55 * between(fight.faces, way), way);
        helm.goes(0, 13, 5, turned(.55, Math.clamp(aside, -.9, .9), 0), .25);
        for (int side = 0; side < 2; side++) {
            int s = side == 0 ? 1 : -1;
            fists[side].goes(26 * s, 2, 4, turned(-.5, .4 * s, .3 * s), .2);
        }
        if (t < 4) return;
        home = 0;
        Vector3f to = seen(x + EYE * Math.sin(way), LOW, z + EYE * Math.cos(way));
        eye.goes(to, seen(turned(0, way, 0)), t < CitadelFight.AIMS ? .5 : 1);
    }

    /** How far from his middle his eye goes round him. */
    static final double EYE = 1.5;

    /** His cannons leave his crown and stand side by side; he points at whom they have to shoot. */
    private void shoots(int t) {
        if (t >= fight.weary()) {
            cools(!fight.tired());
            return;
        }
        hovers(HOVERS, .1);
        fort(1, .2);
        if (t < 4) return;
        double way = t < CitadelFight.AIMS ? fight.faces : fight.rowWay;
        double sin = Math.sin(way), cos = Math.cos(way);
        int left = fight.impact() - t, since = t < CitadelFight.AIMS ? 99 : t - last(t);
        for (int i = 0; i < CANNONS; i++) {
            boolean loads = t >= CitadelFight.AIMS && fight.loads(i) && left >= 0 && left < 40;
            // They draw back before they shoot, and the shot throws them back.
            double ahead = 2.6
                    - (loads ? .8 * soft(1 - left / 14.0) : 0)
                    - (shot(i, since) ? 1.3 * (1 - soft(since / 9.0)) : 0);
            Vector3f to = seen(
                    x + fight.lane(i) * cos + ahead * sin,
                    1.2 + .06 * sway(.2, i),
                    z - fight.lane(i) * sin + ahead * cos);
            cannons[i].goes(to, seen(turned(Math.PI / 2, way, 0)), t < CitadelFight.AIMS + 6 ? .4 : 1);
        }
        double k = since < 12 ? 1 - soft(since / 12.0) : 0;
        fists[0].goes(13, -4, 20 + 8 * k, turned(-.1, 0, 0), .4);
    }

    /** The tick of the act in which they shot last, or long ago. */
    private int last(int t) {
        if (fight.impact() == t) salvo = t;
        return salvo > t ? -99 : salvo;
    }

    private int salvo = 9999;

    /** Whether a cannon is one of those that shot last. */
    private boolean shot(int cannon, int since) {
        return since < 10 && !fight.loads(cannon);
    }

    /** Both his fists come down beside him and stay in the floor. */
    private void slams(int t) {
        int left = fight.impact() - t;
        boolean out = left < 0 && !fight.sticks();
        double k = left > SLAM ? 0 : left >= 0 ? drop(1 - left / (double) SLAM) : 1;
        rises(out ? HOVERS : left > SLAM ? HOVERS + 1.2 : 4.5, left > SLAM || out ? .12 : .4);
        turns(fight.faces, out ? 0 : left > SLAM ? -.16 : .2, 0, left > SLAM || out ? .25 : .5);
        fort(left > SLAM ? 1.1 : 1, .2);
        if (out) return;
        helm.goes(0, 12, 6, turned(left > SLAM ? -.1 : .5, 0, 0), .3);
        for (int side = 0; side < 2; side++) {
            int s = side == 0 ? 1 : -1;
            Vector3f down = seen(fight.fistX(s), SUNK, fight.fistZ(s)), up = new Vector3f(24 * s, 24, 6);
            up.lerp(down, (float) k);
            Quaternionf held = turned(mix(-1.1, .15, k), mix(.2 * s, 0, k), 0);
            fists[side].goes(up, k > 0 ? seen(turned(mix(-1.1, .1, k), fight.faces, 0)) : held, k > 0 ? 1 : .3);
        }
    }

    /** He opens like a flower on the floor, and a beam goes out under each of his four shells. */
    private void crosses(int t) {
        if (t >= fight.weary()) {
            cools(!fight.tired());
            return;
        }
        if (t < CitadelFight.THERE - 8) {
            hovers(HOVERS, .1);
            fort(1, .2);
            return;
        }
        rises(5.5, .2);
        double way = t < CitadelFight.THERE ? fight.faces : fight.points(t + AHEAD) - Math.PI / 4;
        turns(way, 0, 0, t < CitadelFight.THERE + 12 ? .35 : 1);
        fort(1, .22);
        for (int side = 0; side < 2; side++) {
            int s = side == 0 ? 1 : -1;
            flower(gates[side], GATE * s);
            flower(walls[side], WALL * s);
            fists[side].goes(17 * s, 5 + 2 * sway(.1, side), 6, turned(-.9, -.2 * s, .2 * s), .25);
        }
        helm.goes(0, 14, 0, turned(.45, aside(), 0), .3);
    }

    /** A shell lies on its back with its crystals up. */
    private static void flower(Stone shell, double way) {
        shell.goes(23 * Math.sin(way), -10, 23 * Math.cos(way), laid(1.3, way, way), .3);
    }

    /** The turn of a shell that has fallen over to a side. */
    private static Quaternionf laid(double over, double way, double drawn) {
        return new Quaternionf()
                .rotationAxis((float) over, (float) Math.cos(way), 0, (float) -Math.sin(way))
                .rotateY((float) (way - drawn));
    }

    /** He hangs under the ceiling with his face down like a lamp, and in the end he falls. */
    private void hangs(int t) {
        boolean falls = fight.round >= fight.rounds && fight.impact() < 9999;
        int left = fight.impact() - t;
        if (t < CitadelFight.THERE - 6) {
            hovers(HOVERS, .1);
            fort(1, .2);
            return;
        }
        if (falls && left <= PLUNGE) {
            if (left == PLUNGE) high = y;
            // The floor breaks in the first tick of the next act.
            lies(mix(high, STUCK - .4, drop(1 - (left - 1) / (PLUNGE - 1.0))));
            turns(fight.faces, 0, 0, .5);
            fort(.8, .3);
            both(fists, 15, 20, 4, -2.6, 0, .2, .4);
            return;
        }
        rises(UP + .3 * sway(.06, 0) + (falls ? 1 : 0), .07);
        double face =
                Math.PI / 2 * soft((t - CitadelFight.THERE + 6) / 24.0) * (falls ? soft((left - PLUNGE) / 14.0) : 1);
        turns(turned(face, fight.faces + .008 * (t - CitadelFight.THERE), 0), .3);
        fort(1.1, .2);
        helm.goes(0, 6, 12, turned(0, 0, 0), .2);
        for (int side = 0; side < 2; side++) {
            int s = side == 0 ? 1 : -1;
            // The four of them round his eye, like the leaves of a flower.
            leaf(gates[side], GATE * s, 24 * s, -17);
            leaf(walls[side], WALL * s, 27 * s, 11);
            fists[side].goes(16 * s, -4, 13, turned(-.4, -.3 * s, .5 * s), .2);
        }
    }

    /** A shell is held out to a side and shows all its crystals to those he looks at. */
    private static void leaf(Stone shell, double drawn, double x, double y) {
        Vector3f out = new Vector3f((float) x, (float) y, 0).normalize(.6f).add(0, 0, -.8f);
        shell.goes(x, y, -3, new Quaternionf().rotationTo(middle(drawn), out), .16);
    }

    /** Where the middle of a shell is, seen from the middle of the ball. */
    private static Vector3f middle(double drawn) {
        return new Vector3f((float) Math.sin(drawn), 0, (float) Math.cos(drawn));
    }

    /** He shuts himself in, and nothing opens his shell but the song. */
    private void locks(int t) {
        rises(CitadelFight.BALL, .2);
        if (t > CitadelFight.THERE) lies(CitadelFight.BALL);
        boolean cracked = fight.sung >= CitadelFight.VOICES;
        int left = fight.impact() - t;
        double gap = cracked
                ? 2.4 + shivers(t, .5)
                : .7 * fight.sung + (left >= 0 && left < 28 ? 1.7 * soft(1 - left / 20.0) : 0);
        turns(turned(cracked ? shivers(t, .05) : 0, fight.faces + .012 * Math.max(0, t - CitadelFight.THERE), 0), .4);
        ball(gap, t < CitadelFight.THERE ? .3 : .6);
    }

    /** His cannons shoot at the ceiling, and then they all shoot at once, round the beam of his eye. */
    private void collapses(int t) {
        hovers(HOVERS, .1);
        fort(1, .2);
        if (t < CitadelFight.THERE - 8) return;
        if (t < fight.charges - 6) {
            int since = t - CitadelFight.BREAKS;
            double back = since >= 0 ? 5 * (1 - soft(since / 12.0)) : 0;
            for (int i = 0; i < CANNONS; i++) {
                double a = i * 2 * Math.PI / CANNONS + .02 * age;
                cannons[i].goes(15 * Math.sin(a), 40 - back, 15 * Math.cos(a) - 2, turned(0, 0, 0), .3);
            }
            helm.goes(0, 12, 3, turned(-.3, 0, 0), .25);
            both(fists, 24, 8, 4, -1.2, .3, .3, .22);
            return;
        }
        int left = fight.impact() - t;
        double charge = left >= 0 ? soft(1 - left / 50.0) : 0;
        whirl += ((left >= 0 ? .1 + .42 * charge : .12) - whirl) * .2;
        ring += whirl;
        double kick = left < 0 && left > -CitadelFight.FIRES ? 5 * soft((left + CitadelFight.FIRES) / 6.0) : 0;
        rises(4.6, .15);
        turns(fight.faces, 0, 0, .3);
        point.goes(0, -5, 0, turned(0, .012 * age, 0), .25);
        helm.goes(0, 16, -1, turned(.3, 0, 0), .25);
        for (int i = 0; i < CANNONS; i++) {
            double a = ring + i * 2 * Math.PI / CANNONS, wide = 10 - 2.4 * charge;
            cannons[i].goes(
                    wide * Math.sin(a),
                    MUZZLE + wide * Math.cos(a),
                    16 - kick,
                    turned(Math.PI / 2, 0, 0),
                    t < fight.charges + 4 ? .4 : 1);
        }
        both(fists, 19, -12, 12 - kick, .1, -.2, 0, .3);
    }

    /** How high the mouth of his cannon is over his middle, in units. */
    static final double MUZZLE = -14;

    /** The shell he has now is not strong enough for what is in it. */
    private void rages(int t) {
        if (t < CitadelFight.BURST) {
            double k = t / (double) CitadelFight.BURST;
            rises(CitadelFight.BALL + 1.6 * k, .3);
            turns(turned(shivers(t, .06 * k), fight.faces, shivers(t + 1, .06 * k)), .5);
            ball(t < 8 ? 0 : 3.4 * k + shivers(t, .5), .4);
            return;
        }
        int since = t - CitadelFight.BURST;
        rises(HOVERS + (since < 20 ? 1.6 : 0), .12);
        turns(fight.faces, since < 20 ? -.25 : 0, 0, .3);
        fort(since < 9 ? 1.7 : since < 22 ? 1.2 : 1, since < 9 ? .4 : .22);
        if (since < 22) {
            helm.goes(0, 14, 1, turned(-.4, 0, 0), .25);
            both(fists, 32, 6, 6, -.6, .6, .4, .3);
        }
    }

    // ---------------------------------------------------------------- the end

    /** One shell after another falls down, then his fists and his head, and only his heart still hangs in the air. */
    @Override
    Stance falls(int t) {
        double bare = soft((t - 60) / 24.0);
        rises(mix(3.8, 4.4, bare) + .15 * sway(.08, 0), .12);
        turns(
                turned(
                        .1 * (1 - bare),
                        Math.atan2(
                                2 * (turn.w * turn.y + turn.x * turn.z), 1 - 2 * (turn.x * turn.x + turn.y * turn.y)),
                        0),
                .15);
        if (t < 2) droops(.6, .2);
        Stone[] shells = {gates[1], walls[0], gates[0], walls[1]};
        double[] drawn = {-GATE, WALL, GATE, -WALL}, ways = {-1.2, 2.2, 1.15, -2.3};
        for (int i = 0; i < 4; i++)
            // On its back, and its crystals look up.
            lands(
                    shells[i],
                    5.2 * Math.sin(ways[i]),
                    2.75,
                    5.2 * Math.cos(ways[i]),
                    laid(1.5, ways[i], drawn[i]),
                    t - SHELLS_FALL[i] + 9);
        for (int side = 0; side < 2; side++) {
            int s = side == 0 ? 1 : -1;
            lands(fists[side], 3.1 * s, LIES, 3.2, turned(.05, -.7 * s, .12 * s), t - 4 - 5 * side);
            lands(towers[side], 4.4 * s, 1.15, -.6, turned(.3, s, 1.45 * s), t - 34 - 9 * side);
        }
        lands(helm, .4, 1.2, 3.6, turned(.25, .2, .1), t - 62);
        lands(point, 0, -.6, 0, turned(0, .4, 0), t - 70);
        for (int i = 0; i < CANNONS; i++) {
            double way = (i + .5) * Math.PI / 3 + .2 * (i % 2);
            lands(
                    cannons[i],
                    6.6 * Math.sin(way),
                    .42,
                    6.6 * Math.cos(way),
                    turned(Math.PI / 2, way + 1.1 + i, 0),
                    t - 18 - 7 * i);
        }
        // It may be out there when he is beaten.
        home = t < 9 ? .4 : 1;
        return stance();
    }

    /** It hangs there until its time has come; then it falls within nine ticks to a spot beside him and stays there. */
    private void lands(Stone stone, double aside, double high, double ahead, Quaternionf turned, int since) {
        if (since < 0) {
            stone.goes(stone.to, stone.turned, .15);
            return;
        }
        double sin = Math.sin(yaw), cos = Math.cos(yaw);
        Vector3f to = seen(x + aside * cos + ahead * sin, high, z - aside * sin + ahead * cos);
        if (since < 9) {
            float k = drop((since + 1) / 9.0) / (1 - (since == 0 ? 0 : drop(since / 9.0)));
            stone.goes(
                    new Vector3f(stone.at).lerp(to, Math.min(1, k)),
                    new Quaternionf(stone.turn).slerp(seen(turned), Math.min(1, k)),
                    1);
        } else stone.goes(to, seen(turned), 1);
    }

    @Override
    void shake(Stance s, float jolt) {
        s.add("helm", -.5 * jolt, 0, .3 * jolt).add("fist_r", .4 * jolt, 0, 0).add("fist_l", .4 * jolt, 0, 0);
        s.add("wall_r", 0, 0, .3 * jolt).add("wall_l", 0, 0, -.3 * jolt);
    }

    private static double between(double from, double to) {
        return Math.IEEEremainder(to - from, 2 * Math.PI);
    }
}
