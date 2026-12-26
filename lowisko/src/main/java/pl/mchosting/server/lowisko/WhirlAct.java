package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * {@link Occasion#WIR}: arms of foam that turn on the slope of the {@link Funnel}, the faster the nearer to the middle, what
 * the sea has swallowed on its way down, and a spout of mist that winds up out of it. {@link WhirlShow} bends the water.
 */
final class WhirlAct implements Act {

    private static final String[] FLOTSAM = {
        "event_deski", "event_beczka", "event_deski", "event_skrzynka", "event_maszt", "event_beczka", "event_kufer"
    };

    private static final int DEBRIS = 20;
    private static final int STOREYS = 6;

    /** The radius of a ring of foam and how deep its middle lies, as in lowisko_events.py. */
    private static final double[] WIDE = {11.5, 6.4, 3.2};

    private static final double[] LOW = {0, 2, 4};
    private static final double[] TURNS = {0.03, 0.06, 0.115};

    private static final int FOAM = 1;
    private static final int THROAT = FOAM + WIDE.length;
    private static final int MIST = THROAT + 1;
    private static final int THING = MIST + STOREYS;
    private static final int WAVE = THING + DEBRIS;

    /** Ticks a thing needs from the outside to the throat. */
    private static final int WAY = 620;

    private static final int WAVES = 90;

    private final List<Role> roles = new ArrayList<>();

    WhirlAct(Almanac.Entry entry) {
        roles.add(Act.column(entry));
        for (int ring = 0; ring < WIDE.length; ring++) {
            roles.add(new Role("event_wir_" + (ring + 1), 4, 2.5f));
        }
        roles.add(new Role("event_gardziel", 20, 2.5f));
        for (int storey = 0; storey < STOREYS; storey++) {
            roles.add(new Role("event_mgla", 4, 4));
        }
        for (int thing = 0; thing < DEBRIS; thing++) {
            roles.add(new Role(FLOTSAM[thing % FLOTSAM.length], 4, 1.6f));
        }
        roles.add(new Role("event_fala_wir", 6, 2));
    }

    @Override
    public List<Role> roles() {
        return roles;
    }

    /** How strong it is: the water stirs, opens at the beginning, breathes a little and closes in the last half minute. */
    static double strength(double age) {
        return (0.16 * Act.rise(age, CALL, -400) + 0.84 * Act.rise(age, 0, 460))
                * (1 - Act.rise(age, END - 620, END - 60));
    }

    @Override
    public Optional<Pose> pose(int role, double age) {
        double strength = strength(age);
        if (role < FOAM) {
            return Act.column(age);
        }
        if (role < THROAT) {
            int ring = role - FOAM;
            double wide = WIDE[ring] / 1.5 * Math.min(1, 0.35 + strength) * Act.rise(strength, 0, 0.1);
            return Act.pose(
                    Act.place(0, -LOW[ring] * strength, 0),
                    Act.heading(age * TURNS[ring]),
                    Act.place(wide, WIDE[ring] / 1.5 * strength, wide));
        }
        if (role < MIST) {
            return Act.pose(
                    new Vector3f(),
                    new Quaternionf(),
                    Funnel.RIM / 1.5 * Act.rise(strength, 0.1, 0.5),
                    Funnel.RIM / 1.5 * strength);
        }
        if (role < THING) {
            return mist(role - MIST, age, strength);
        }
        if (role < WAVE) {
            return thing(role - THING, age, strength);
        }
        double part = (age % WAVES + WAVES) % WAVES / WAVES;
        // The other way round than elsewhere: the water is drawn in.
        return Act.pose(
                Act.place(0, 0.07, 0),
                Act.heading(age * 0.03),
                (17 - 8 * part) / 1.5 * Math.sin(Math.PI * part) * strength,
                1);
    }

    /** One storey of the spout. The higher it is, the wider and slower, and the more it sways. */
    private static Optional<Pose> mist(int storey, double age, double strength) {
        double grown = Act.rise(strength * 1.2, 0.1 + storey * 0.12, 0.35 + storey * 0.12);
        double wide = (1.5 + 0.62 * storey) * grown;
        double sway = 0.32 * storey * Math.sin(age * 0.023 + storey * 0.45);
        double aside = 0.32 * storey * Math.cos(age * 0.017 + storey * 0.4);
        return Act.pose(
                Act.place(sway, -2.4 + storey * 4.4, aside),
                Act.heading(age * (0.17 - 0.017 * storey) + storey * 1.4),
                wide,
                1.75 * grown);
    }

    /** How far a thing is from the middle, and at which angle, after a part of its way. */
    private static double[] drawn(int thing, double part) {
        double left = 1 - part;
        return new double[] {
            0.5 + (12.5 + 2 * Harbour.chance(thing, 0, 801)) * Math.pow(left, 0.75),
            Harbour.chance(thing, 0, 802) * 2 * Math.PI - 7.5 * Math.log(left + 0.045)
        };
    }

    private static Optional<Pose> thing(int thing, double age, double strength) {
        double part = ((age + thing * (double) WAY / DEBRIS) % WAY + WAY) % WAY / WAY;
        double[] at = drawn(thing, part);
        double size = (0.85 + 0.35 * Harbour.chance(thing, 0, 803))
                * Act.rise(part, 0, 0.05)
                * (1 - Act.rise(part, 0.95, 1))
                * Act.rise(strength, 0.08, 0.3);
        double low =
                -Funnel.down(at[0], strength) - 0.6 * (1 - Act.rise(part, 0, 0.06)) - 1.2 * Act.rise(part, 0.92, 1);
        double slope = Math.atan2(Funnel.down(at[0], strength) - Funnel.down(at[0] + 0.5, strength), 0.5);
        // It leans with the water and tumbles as it gets near the throat.
        Quaternionf turn = Act.heading(at[1])
                .rotateX((float) Math.min(1.1, slope))
                .rotateY((float) (1.57 + Harbour.chance(thing, 0, 804)))
                .rotateZ((float) (0.16 * Math.sin(age * 0.11 + thing) + 5 * Act.rise(part, 0.6, 1)));
        return Act.pose(
                Act.place(
                        Math.sin(at[1]) * at[0],
                        low + 0.12 + 0.05 * Math.sin(age * 0.09 + thing),
                        Math.cos(at[1]) * at[0]),
                turn,
                size * 1.35,
                size * 1.35);
    }
}
