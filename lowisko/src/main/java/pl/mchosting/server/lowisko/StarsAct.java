package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * {@link Occasion#GWIAZDY}: every star of {@link Stars} falls with a long tail, sends a ring over the water and leaves a
 * circle with a veil of light, as long as its light lasts. More of them go by high above, far out to be seen from.
 */
final class StarsAct implements Act {

    /** More stars than shine at the same time. */
    private static final int SLOTS = 6;

    private static final int PARTS = 5;
    private static final int METEORS = 14;
    private static final int MOTES = 6;
    private static final int QUARTERS = 4;

    private static final int STAR = 1;
    private static final int METEOR = STAR + SLOTS * PARTS;
    private static final int MOTE = METEOR + METEORS;
    private static final int GALAXY = MOTE + MOTES;

    private static final int METEOR_TAKES = 26;

    /** The scale at which the models of the circle and the veil are as wide as the light of a star. */
    private static final double CIRCLE = Stars.WIDE / (23.6 / 16);

    private final Almanac.Entry entry;
    private final int seed;

    /** All of them come from the same part of the sky. */
    private final double sky;

    private final List<Role> roles = new ArrayList<>();

    StarsAct(Almanac.Entry entry) {
        this.entry = entry;
        seed = (int) entry.number();
        sky = Harbour.chance(seed, 0, 841) * 2 * Math.PI;
        roles.add(Act.column(entry));
        for (int slot = 0; slot < SLOTS; slot++) {
            roles.add(new Role("event_gwiazda", 2, 4));
            roles.add(new Role("event_ogon", 2, 5));
            roles.add(new Role("event_krag", 5, 2.5f));
            roles.add(new Role("event_zaslona", 5, 3));
            roles.add(new Role("event_fala_gwiazdy", 3, 2.5f));
        }
        for (int i = 0; i < METEORS; i++) {
            roles.add(new Role("event_ogon", 3, 6));
        }
        for (int i = 0; i < MOTES; i++) {
            roles.add(new Role("event_pyl_gwiazdy", 10, 2));
        }
        for (int i = 0; i < QUARTERS; i++) {
            roles.add(new Role("event_galaktyka", 10, 6));
        }
    }

    @Override
    public List<Role> roles() {
        return roles;
    }

    @Override
    public Optional<Pose> pose(int role, double age) {
        if (role < STAR) {
            return Act.column(age);
        }
        if (role < METEOR) {
            return star((role - STAR) / PARTS, (role - STAR) % PARTS, age);
        }
        if (role < MOTE) {
            return meteor(role - METEOR, age);
        }
        return role < GALAXY ? mote(role - MOTE, age) : galaxy(role - GALAXY, age);
    }

    /** The star that a slot shows at an age. */
    Optional<Stars.Star> star(int slot, double age) {
        return Stars.seen(entry, age / 20).stream()
                .filter(star -> star.number() % SLOTS == slot)
                .findFirst();
    }

    private Optional<Pose> star(int slot, int part, double age) {
        return star(slot, age).flatMap(star -> {
            Vector3f lands = Act.place(
                    star.x() - entry.spot().x(), 0, star.z() - entry.spot().z());
            double since = age - star.lands() * 20;
            // The event ends for all of them at once, softly.
            double left = star.light(age / 20) * (1 - Act.rise(age, END - 30, END - 2));
            return switch (part) {
                case 0 -> head(star, lands, since, left);
                case 1 -> tail(lands, since);
                case 2 -> circle(lands, since, age, left);
                case 3 -> veil(lands, since, age, left);
                default -> Act.wave(lands, since, 30, 11);
            };
        });
    }

    /** From which side the stars come, for a fall of one block down. */
    private Vector3f slant() {
        return Act.place(Math.sin(sky) * 0.55, 1, Math.cos(sky) * 0.55);
    }

    private Optional<Pose> head(Stars.Star star, Vector3f lands, double since, double left) {
        if (since < 0) {
            Vector3f at =
                    slant().mul((float) (-since / (Stars.FLIGHT * 20) * 52)).add(lands);
            return Act.pose(at, new Quaternionf().rotateXYZ((float) since * 0.3f, (float) since * 0.4f, 0), 2.6, 2.6);
        }
        // It stays above its circle, turns and burns down.
        double size = (0.75 + 0.65 * left) * Act.rise(left, 0, 0.1) * (1 + 1.2 * Math.exp(-since / 4));
        double high =
                1.7 + 0.25 * Math.sin(since * 0.08 + star.number()) - 1.2 * Math.exp(-since / 9) - 1.2 * (1 - left);
        return Act.pose(
                new Vector3f(lands).add(0, (float) high, 0),
                Act.heading(since * 0.07).rotateX(0.4f),
                size,
                size);
    }

    /** The tail flies on for a moment when the star has landed: it is drawn into the water. */
    private Optional<Pose> tail(Vector3f lands, double since) {
        double left = since < 0 ? 1 : 1 - since / 9;
        if (left <= 0) {
            return Optional.empty();
        }
        double high = Math.max(0, -since) / (Stars.FLIGHT * 20) * 52;
        double grown = Math.min(1, (since + Stars.FLIGHT * 20) / 7 + 0.15);
        return streak(slant().mul((float) high).add(lands), slant().negate(), 3.4, 10 * left * grown);
    }

    /** A tail whose front end is at a place. */
    private static Optional<Pose> streak(Vector3f front, Vector3f way, double wide, double longer) {
        Vector3f ahead = new Vector3f(way).normalize();
        Quaternionf turn = new Quaternionf().rotationTo(new Vector3f(0, 0, 1), ahead);
        Vector3f middle = new Vector3f(front).sub(new Vector3f(ahead).mul((float) (1.5 * longer)));
        return Act.pose(middle, turn, Act.place(wide, wide, longer));
    }

    /** Its rim is always as wide as the light really is: who casts inside it is right. */
    private static Optional<Pose> circle(Vector3f lands, double since, double age, double left) {
        double open = since < 0 || left <= 0 ? 0 : Math.min(1, since / 6 + 0.1);
        return Act.pose(new Vector3f(lands).add(0, 0.05f, 0), Act.heading(age * 0.012), CIRCLE * open, 1);
    }

    private static Optional<Pose> veil(Vector3f lands, double since, double age, double left) {
        double open = since < 0 || left <= 0 ? 0 : Math.min(1, since / 9 + 0.1);
        double high = left * (4.2 + 0.4 * Math.sin(age * 0.09) + 5 * Math.exp(-Math.max(0, since) / 10));
        return Act.pose(new Vector3f(lands).add(0, 0.04f, 0), Act.heading(-age * 0.008), CIRCLE * open * 0.985, high);
    }

    private Optional<Pose> meteor(int meteor, double age) {
        int every = 48 + 5 * meteor;
        double since = ((age + meteor * 37) % every + every) % every;
        int number = (int) Math.floor((age + meteor * 37) / every);
        double lively = 0.35 * Act.rise(age, CALL + 300, -300)
                + 0.6 * Act.rise(age, 0, 400)
                - 0.95 * Act.rise(age, END - 400, END - 60);
        if (since > METEOR_TAKES || Harbour.chance(number, seed, 850 + meteor) > lively) {
            return Optional.empty();
        }
        double part = since / METEOR_TAKES;
        double angle = Harbour.chance(number, seed, 860 + meteor) * 2 * Math.PI;
        double away = 22 + 40 * Harbour.chance(number, seed, 870 + meteor);
        Vector3f way = Act.place(-Math.sin(sky) * 0.95, -0.62, -Math.cos(sky) * 0.95);
        Vector3f at = Act.place(
                        Math.sin(angle) * away,
                        30 + 26 * Harbour.chance(number, seed, 880 + meteor),
                        Math.cos(angle) * away)
                .add(new Vector3f(way).mul((float) (62 * (part - 0.3))));
        double shown = Math.sin(Math.PI * Math.clamp(part * 1.02 + 0.02, 0, 1));
        return streak(at, way, 2.6 * shown, 9 * shown);
    }

    /** The wheel of stars the rain comes from. It is tilted, so that one sees into it from everywhere. */
    private Optional<Pose> galaxy(int quarter, double age) {
        double open = 0.25 * Act.rise(age, CALL, -500) + 0.75 * Act.rise(age, -200, 700);
        double wide = 14 * open * (1 - Act.rise(age, END - 600, END - 30));
        Quaternionf turn = Act.heading(sky)
                .rotateX(0.42f + 0.05f * (float) Math.sin(age * 0.01))
                .rotateY((float) (-age * 0.006 + quarter * Math.PI / 2));
        // The model has its middle in the middle of the quarter; the game draws it turned around by half a circle.
        Vector3f middle = turn.transform(Act.place(-1.5 * wide, 0, -1.5 * wide)).add(0, 50, 0);
        return Act.pose(middle, turn, wide, 3);
    }

    /** Dust of stars that hangs over the water and climbs slowly. */
    private Optional<Pose> mote(int mote, double age) {
        double part = ((age + mote * 90) % 540 + 540) % 540 / 540;
        double here = (0.4 * Act.rise(age, CALL, -600) + 0.6 * Act.rise(age, 0, 300))
                * (1 - Act.rise(age, END - 400, END - 40));
        double angle = mote * 1.05 + 0.3 * Math.floor((age + mote * 90) / 540);
        double size = 5.5 * Math.sqrt(Math.sin(Math.PI * part)) * here;
        return Act.pose(
                Act.place(Math.sin(angle) * (6 + 2 * (mote % 4)), 1 + 6 * part, Math.cos(angle) * (6 + 2 * (mote % 4))),
                Act.heading(age * 0.006 + mote),
                size,
                size * 0.8);
    }
}
