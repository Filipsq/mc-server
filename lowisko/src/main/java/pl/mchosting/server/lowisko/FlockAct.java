package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.joml.Vector3f;

/** A {@link Flock}: gulls that circle over a place and shoot down to the water, and the small fish they are after. */
final class FlockAct implements Act {

    static final int GULLS = 7;

    /** The age at which the last bird is gone. */
    static final int LEAVES = Flock.STAYS * 20;

    private static final int COMES = Flock.FLIES * 20;

    /** Ticks between two dives of the same bird, and how long one takes. */
    private static final int DIVES = 330;

    private static final int DIVE = 76;

    private static final int GULL = 1;
    private static final int FRY = GULL + 2 * GULLS;

    private final int seed;
    final Fry fry;
    private final List<Role> roles = new ArrayList<>();

    FlockAct(Flock flock) {
        seed = (int) flock.number() * 31 + flock.index();
        fry = new Fry(flock.island(), Flock.REACH, seed, LEAVES);
        roles.add(new Role("krag_ptaki", 20, 2.5f));
        for (int gull = 0; gull < GULLS; gull++) {
            roles.add(new Role("event_mewa_lewa", 3, 3, 11));
            roles.add(new Role("event_mewa_prawa", 3, 3, 11));
        }
        roles.addAll(fry.roles());
    }

    @Override
    public List<Role> roles() {
        return roles;
    }

    @Override
    public Optional<Pose> pose(int role, double age) {
        if (role < GULL) {
            double wide = Flock.REACH
                    / 1.5
                    * Act.rise(age, COMES / 2.0, COMES + 60)
                    * (1 - Act.rise(age, LEAVES - COMES, LEAVES));
            return Act.pose(Act.place(0, 0.07, 0), Act.heading(age * 0.002), wide, 1);
        }
        return role < FRY ? gull((role - GULL) / 2, (role - GULL) % 2 == 0 ? 1 : -1, age) : fry.pose(role - FRY, age);
    }

    /** Where a bird is. */
    Vector3f glides(int gull, double age) {
        double way = gull % 2 == 0 ? 1 : -1;
        double angle = gull * 0.93 + seed + way * age * (0.019 + 0.0015 * gull);
        double away = 4.5 + 1.35 * gull + 1.5 * Math.sin(age * 0.013 + gull);
        double part = dive(gull, age);
        double down = part < 0 ? 0 : Math.pow(Math.sin(Math.PI * part), 2);
        double high = 6 + 0.95 * gull + 0.8 * Math.sin(age * 0.021 + gull * 2);
        Vector3f at = Act.place(Math.sin(angle) * away, high + (0.6 - high) * down, Math.cos(angle) * away);
        // They come out of the haze from one side and leave to another.
        double from = Harbour.chance(seed, 1, 11) * 2 * Math.PI;
        double to = Harbour.chance(seed, 2, 11) * 2 * Math.PI;
        double before = 1 - Act.rise(age, 0, COMES);
        double after = Act.rise(age, LEAVES - COMES, LEAVES);
        return at.add(Act.place(
                70 * (Math.sin(from) * before + Math.sin(to) * after),
                16 * (before + after),
                70 * (Math.cos(from) * before + Math.cos(to) * after)));
    }

    /** How far a bird is in its dive, from 0 to 1, or -1 while it circles. */
    static double dive(int gull, double age) {
        double since = (age + gull * 47) % DIVES;
        double starts = age - since;
        return since < DIVE && starts > COMES && starts + DIVE < LEAVES - COMES ? since / DIVE : -1;
    }

    private Optional<Pose> gull(int gull, int side, double age) {
        Vector3f at = glides(gull, age);
        Vector3f way = glides(gull, age + 2).sub(at);
        double shown = Math.min(Act.rise(age, 0, COMES / 2.0), 1 - Act.rise(age, LEAVES - COMES / 2.0, LEAVES));
        return Act.gull(at, way, side, gull % 2 == 0 ? -0.35 : 0.35, age * 0.6 + gull, 1.6 * shown);
    }
}
