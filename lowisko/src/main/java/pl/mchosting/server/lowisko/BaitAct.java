package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Groundbait on the water, see {@link Patch}: a ring in its colour that shows how wide it works, and the fish that came for it. */
final class BaitAct implements Act {

    /** Ticks in which the ring grows. */
    private static final int OPENS = 24;

    final Patch patch;

    /** The age at which nothing is left. */
    private final int end;

    final Fry fry;
    private final List<Role> roles = new ArrayList<>();

    BaitAct(Patch patch) {
        this.patch = patch;
        end = patch.ends() - patch.begins();
        fry = new Fry(
                Sea.zone(patch.x(), patch.z()),
                patch.radius(),
                patch.begins(),
                end,
                patch.kind().calms());
        roles.add(new Role("krag_" + patch.kind().id(), 10, 2));
        roles.addAll(fry.roles());
    }

    @Override
    public List<Role> roles() {
        return roles;
    }

    @Override
    public Optional<Pose> pose(int role, double age) {
        if (role > 0) {
            return fry.pose(role - 1, age);
        }
        // It breathes a little, and in its last seconds it shrinks.
        double wide = patch.radius() / 1.5 * Act.rise(age, 0, OPENS) * (1 + 0.012 * Math.sin(age * 0.08));
        double left = 0.35 + 0.65 * (1 - Act.rise(age, end - 200, end - 30));
        return Act.pose(Act.place(0, 0.08, 0), Act.heading(age * 0.006), age >= end ? 0 : wide * left, 1);
    }
}
