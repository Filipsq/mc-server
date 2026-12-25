package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.NoxFight.AWAY;
import static pl.mchosting.server.legendy.NoxFight.COLUMN;
import static pl.mchosting.server.legendy.NoxFight.HEATS;
import static pl.mchosting.server.legendy.NoxFight.HIGH;
import static pl.mchosting.server.legendy.NoxFight.OPENS;
import static pl.mchosting.server.legendy.NoxFight.TALL;
import static pl.mchosting.server.legendy.NoxFight.TIRES;

import org.bukkit.Color;
import org.bukkit.Particle;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.NoxFight.Act;
import pl.mchosting.server.legendy.NoxFight.Column;

/**
 * What hangs in the north over the ruins: the sun, the moon that covers it when Nox comes, and the eye that opens in
 * the covered sun when he looks down from there. The eye is made by {@code resourcepack/legendy_eclipse.py}.
 */
final class NoxSky {
    /** How large the pictures of the sun, of the moon alone and of both together are: the black disc is the same. */
    private static final double SUN = 44, MOON = 16, BOTH = 24;
    /** How large the eye is: twice that many blocks wide. */
    private static final float EYE = 6;
    /** How far beside the sun the moon comes from, and how far below. */
    private static final double ASIDE = 25, BELOW = 6;
    /** How much of a circle the eye goes on in a tick when it looks from somewhere else, and ticks between two moves. */
    private static final double SLIDES = .05;

    private static final int EVERY = 2;

    private final NoxProps props;
    private final NoxFight fight;
    private ItemDisplay sun, moon, both, lids, iris, glare, core, spot;
    /** From which side it looks now, and how far its lids are open. */
    private double gaze, open;
    /** Where the iris is in the eye: to the right and up, seen from the ruins. */
    private double looksX, looksY;
    /** Where the ray ends now. */
    private final Vector3f end = new Vector3f();

    NoxSky(NoxProps props, NoxFight fight) {
        this.props = props;
        this.fight = fight;
    }

    // ---------------------------------------------------------------- the sun and the moon

    /**
     * Shows them.
     *
     * @param covered how much of its way before the sun the moon has gone: 0 is far beside it, 1 covers it
     */
    void covers(double covered) {
        if (covered >= 1) {
            if (both == null) both = props.hung("kres_zacmienie", place(0, 0, 0, BOTH, BOTH));
            sun = gone(sun);
            moon = gone(moon);
            return;
        }
        both = gone(both);
        double left = 1 - covered;
        Transformation goes = place(ASIDE * left, -BELOW * left * left, .7, MOON, MOON);
        if (sun == null) {
            sun = props.hung("swiatlo_slonce", place(0, 0, -.4, SUN, SUN));
            moon = props.hung("kres_polowa", goes);
        } else if (props.clock % EVERY == 0) DuelProps.glide(moon, goes, EVERY);
    }

    /** The last light of the sun beside the moon, or the first one. */
    void flashes() {
        Vector3f at = at(4.6, 4.6, 1);
        props.puff(props.at(at.x, at.y, at.z), "kres_nowa_gwiazda", NoxProps.PLAIN, 17, 17, 4, 15, false);
    }

    private static ItemDisplay gone(ItemDisplay display) {
        if (display != null) display.remove();
        return null;
    }

    /** A spot in the sky: so far to the right of the middle of the sun, above it and nearer to the ruins. */
    private Vector3f at(double right, double up, double near) {
        double sin = Math.sin(gaze), cos = Math.cos(gaze), far = AWAY - near;
        return new Vector3f((float) (far * sin + right * cos), (float) (HIGH + up), (float) (-far * cos + right * sin));
    }

    private Transformation place(double right, double up, double near, double wide, double high) {
        return new Transformation(
                at(right, up, near),
                new Quaternionf().rotateY((float) -gaze),
                new Vector3f((float) wide, (float) high, 1),
                new Quaternionf());
    }

    // ---------------------------------------------------------------- the eye

    /** One tick of it. */
    void follow() {
        boolean looks = fight.act() == Act.EYE;
        // He falls out of where the eye was, so it stays there for a moment.
        double to = looks || fight.act() == Act.STUN && fight.at() < 14 ? fight.gaze : 0;
        gaze += Math.clamp(to - gaze, -SLIDES, SLIDES);
        double wide = !looks ? 0 : fight.stares() ? 1.25 : fight.since() < 0 ? 0 : 1;
        // It is dazzled whenever a pillar bursts, and shuts at once.
        open += Math.clamp(wide - open, -.25, fight.stares() ? .2 : 1.0 / (OPENS - 3));
        if (both != null && props.clock % EVERY == 0) DuelProps.glide(both, place(0, 0, 0, BOTH, BOTH), EVERY);
        opens();
        shines();
    }

    private void opens() {
        if (open < .02) {
            lids = gone(lids);
            iris = gone(iris);
            return;
        }
        // It looks at the spot where its ray goes: to a side of the ruins, and down to whoever is near.
        double dx = fight.aimX - fight.eyeX(), dz = fight.aimZ - fight.eyeZ();
        double right = dx * Math.cos(gaze) + dz * Math.sin(gaze), ahead = -dx * Math.sin(gaze) + dz * Math.cos(gaze);
        boolean stares = fight.stares();
        looksX += ((stares ? 0 : Math.clamp(right * .12, -1.8, 1.8)) - looksX) * .3;
        looksY += ((stares ? 0 : Math.clamp(ahead * .03 - 1.3, -.9, .3)) - looksY) * .3;
        double trembles = fight.stares() ? .16 : fight.held != null && fight.held.split >= 0 ? .1 : 0;
        double x = trembles * (Math.random() - .5), y = trembles * (Math.random() - .5);
        Transformation around = eye(x, y, 1), middle = eye(looksX + x, looksY + y, 1.25);
        if (lids == null) {
            lids = props.model("eclipse_lids", around);
            iris = props.model("eclipse_iris", middle);
        } else if (props.clock % EVERY == 0) {
            DuelProps.glide(lids, around, EVERY);
            DuelProps.glide(iris, middle, EVERY);
        }
    }

    private Transformation eye(double right, double up, double near) {
        float size = (float) (EYE * Math.max(1, open));
        return LooseProps.held(
                at(right, up, near),
                LooseProps.facing(-gaze),
                new Vector3f(size, (float) (size * Math.clamp(open, .04, 1)), size));
    }

    /** Where the light comes from. */
    Vector3f pupil() {
        return at(looksX, looksY, 1.6);
    }

    // ---------------------------------------------------------------- the ray

    /** From the eye to the floor, or to the pillar that is in its way. */
    private void shines() {
        int since = fight.since();
        if (since < OPENS || since >= TIRES) {
            glare = gone(glare);
            core = gone(core);
            spot = gone(spot);
            return;
        }
        boolean hot = since >= HEATS;
        Vector3f from = pupil();
        end.set((float) fight.aimX, .06f, (float) fight.aimZ);
        if (fight.held != null) stops(from, fight.held);
        // First a thread, so that everybody sees whom it is looking at; then it swells until it burns.
        double grows = Math.clamp((since - OPENS) / (double) (HEATS - OPENS), 0, 1);
        double wide = hot ? 2.3 + .25 * Math.sin(props.clock * 1.7) : .25 + .3 * grows;
        Transformation outer = ray(from, end, wide), inner = ray(from, end, hot ? .95 : .12);
        Transformation target = DuelProps.sized(3.1, 1, 3.1, props.clock * .05);
        if (glare == null) {
            glare = props.ray(NoxProps.VIOLET, outer);
            core = props.ray(NoxProps.PLAIN, inner);
            spot = props.paint("kres_celownik", NoxProps.PLAIN, 0, 0, 0, target);
        } else {
            DuelProps.glide(glare, outer, 1);
            DuelProps.glide(core, inner, 1);
        }
        // Behind a pillar there is nothing to burn.
        spot.setViewRange(fight.held == null ? 1 : 0);
        target.getTranslation().set((float) fight.aimX, .13f, (float) fight.aimZ);
        DuelProps.glide(spot, target, 1);
        if (hot) burns();
    }

    private void burns() {
        props.world.spawnParticle(
                Particle.DUST,
                props.at(end.x, end.y + .3, end.z),
                5,
                .5,
                .3,
                .5,
                0,
                new Particle.DustOptions(Color.fromRGB(0xd9a6ff), 1.3f));
        if (props.clock % 2 == 0)
            props.world.spawnParticle(Particle.WITCH, props.at(end.x, end.y + .2, end.z), 3, .6, .2, .6, 0);
        if (fight.held == null && props.clock % 4 == 0)
            props.splash("cien_krag", end.x, end.z, 2.4, 3, 16, NoxProps.PLAIN);
    }

    /** The ray meets the side of a pillar, or its top. */
    private void stops(Vector3f from, Column column) {
        double dx = end.x - from.x, dz = end.z - from.z, all = dx * dx + dz * dz;
        double middle = ((column.x - from.x) * dx + (column.z - from.z) * dz) / all;
        double beside = Math.hypot(from.x + middle * dx - column.x, from.z + middle * dz - column.z);
        double back = Math.sqrt(Math.max(0, COLUMN * COLUMN - beside * beside)) / Math.sqrt(all);
        double k = Math.clamp(middle - back, 0, 1);
        double top = (from.y - TALL) / (from.y - end.y);
        end.set(new Vector3f(from).lerp(new Vector3f(end), (float) Math.max(k, Math.min(top, middle))));
    }

    /** The picture is a block long and lies along z, with the spot in its middle. */
    static Transformation ray(Vector3f from, Vector3f to, double wide) {
        Vector3f way = new Vector3f(to).sub(from);
        Quaternionf turn = new Quaternionf()
                .rotateY((float) Math.atan2(way.x, way.z))
                .rotateX((float) -Math.atan2(way.y, Math.hypot(way.x, way.z)));
        return new Transformation(
                new Vector3f(from).lerp(to, .5f),
                turn,
                new Vector3f((float) wide, (float) wide, Math.max(.01f, way.length())),
                new Quaternionf());
    }

    /** The eye has had enough: light falls on everything. */
    void burst() {
        Vector3f from = pupil();
        for (int i = 0; i < 14; i++) {
            double way = i * 2.4, far = 3 + 1.2 * i;
            Vector3f to = new Vector3f((float) (far * Math.sin(way)), .1f, (float) (far * Math.cos(way)));
            props.flares(ray(from, to, 1.5), 7);
        }
    }

    // ---------------------------------------------------------------- the end

    /** The eye is shut for good; the sun stays. */
    void shut() {
        open = 0;
        lids = gone(lids);
        iris = gone(iris);
        glare = gone(glare);
        core = gone(core);
        spot = gone(spot);
    }

    void remove() {
        shut();
        sun = gone(sun);
        moon = gone(moon);
        both = gone(both);
    }
}
