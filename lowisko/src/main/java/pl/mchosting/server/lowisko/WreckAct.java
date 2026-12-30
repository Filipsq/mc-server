package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * {@link Occasion#GALEON}: an old galleon on fire comes in from the open sea, lies over, loses its masts and what it carried
 * with one explosion after the other, and goes down with its bow up at the end. The models are the frigate, burnt, from
 * resourcepack/lowisko_events.py; places on the ship are counted in the cubes of lowisko_boats.py.
 */
final class WreckAct implements Act {

    /** The ages at which powder blows up; with {@link #MAIN} and {@link #FORE} a mast goes over board. */
    static final List<Integer> BLASTS = List.of(40, 900, 1800, 2700, 3600, 4500, 5400, 6300, 7200, 8000, 8700);

    static final int MAIN = 4500;
    static final int FORE = 7200;

    /** The last tip of the bow is under water. */
    static final int GONE = 9330;

    /** Blocks of one cube: the ship is 1.8 times as big as a frigate. */
    private static final double CUBE = 11 / 46.0 * 1.8;

    private static final int TAKES_TO_FALL = 46;

    /** A piece of the ship: the middle of its model in cubes, right of the bow, up from the water and to the stern. */
    private record Piece(String model, double up, double back) {}

    private static final List<Piece> PIECES = List.of(
            new Piece("event_galeon_kadlub", 9, 0),
            new Piece("event_galeon_rufa", 9, 0),
            new Piece("event_galeon_dziob", 12, -28),
            new Piece("event_galeon_fok", 24, -9),
            new Piece("event_galeon_grot", 24, 6));

    private static final int FOREMAST = 3;
    private static final int MAINMAST = 4;

    /** The fires: right, up and back in cubes, how big they get, when they begin to burn and the piece they burn on. */
    private record Fire(double right, double up, double back, double size, double from, int on) {}

    private static final List<Fire> FIRES = List.of(
            new Fire(3, 9, 15, 3.4, CALL, 0),
            new Fire(-4, 9, 19, 2.8, CALL + 500, 0),
            new Fire(-1, 4, 3, 4, CALL + 900, 0),
            new Fire(4, 4, -4, 3, 0, 0),
            new Fire(-5, 6, 7, 3, 40, 0),
            new Fire(5, 27, 4, 2.3, 40, MAINMAST),
            new Fire(-4, 28, 4, 2, 900, MAINMAST),
            new Fire(-3, 5, -15, 2.4, 1800, 0),
            new Fire(2, 26, -11, 2.2, 2700, FOREMAST),
            new Fire(0, 13, -27, 1.5, 3600, 0),
            new Fire(3, 5, 9, 3.2, 4500, 0));

    private static final String[] CARGO = {
        "event_beczka", "event_skrzynka", "event_kufer", "event_beczka", "event_deski", "event_skrzynka", "event_beczka"
    };

    private static final int CARGOES = 22;

    private static final int DISC = 1;
    private static final int RIM = 2;
    private static final int SHIP = RIM + QUARTERS;
    private static final int FLAME = SHIP + PIECES.size();
    private static final int THING = FLAME + FIRES.size();
    private static final int WAVE = THING + CARGOES;
    private static final int LAST = WAVE + 1;
    private static final int LASTS = 3;

    private final int seed;

    /** Where it comes from, seen from the middle, and where its bow points in the end. */
    private final double from;

    private final List<Role> roles = new ArrayList<>();

    WreckAct(Almanac.Entry entry) {
        seed = (int) entry.number();
        Almanac.Spot spot = entry.spot();
        from = Math.atan2(spot.x() - spot.near().x, spot.z() - spot.near().z);
        roles.add(Act.column(entry));
        roles.add(new Role("event_blask_galeon", 5, 3));
        roles.addAll(Act.rim(entry));
        PIECES.forEach(piece -> roles.add(new Role(piece.model, 4, 4, 9)));
        for (int i = 0; i < FIRES.size(); i++) {
            roles.add(new Role("event_ogien_" + (1 + i % 2), 4, 4));
        }
        for (int i = 0; i < CARGOES; i++) {
            roles.add(new Role(CARGO[i % CARGO.length], 4, 1.6f, 9));
        }
        for (int i = 0; i <= LASTS; i++) {
            roles.add(new Role("event_fala_galeon", 4, 2));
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
            Vector3f under = middle(age);
            double glow = (9 + 4 * Act.rise(age, 0, 3000))
                    * (1 - Act.rise(age, GONE - 500, GONE))
                    * (1 + 0.09 * Math.sin(age * 0.7) + 0.06 * Math.sin(age * 1.31));
            return Act.pose(Act.place(under.x, -0.3, under.z), new Quaternionf(), glow, 1);
        }
        if (role < SHIP) {
            return Act.rim(role - RIM, age);
        }
        if (role < FLAME) {
            return piece(role - SHIP, age);
        }
        if (role < THING) {
            return flame(role - FLAME, age);
        }
        if (role < WAVE) {
            return cargo(role - THING, age);
        }
        if (role < LAST) {
            int blast = blast(age);
            return blast < 0 ? Optional.empty() : Act.wave(middle(age), age - BLASTS.get(blast), 34, 17);
        }
        return Act.wave(new Vector3f(), age - GONE + 40 - (role - LAST) * 16, 60, 15);
    }

    /** The last explosion before an age, or -1. */
    static int blast(double age) {
        int last = -1;
        while (last + 1 < BLASTS.size() && BLASTS.get(last + 1) <= age) {
            last++;
        }
        return last;
    }

    // ---------------------------------------------------------------- the ship

    private Vector3f middle(double age) {
        double part = Math.clamp((age - CALL) / (-60.0 - CALL), 0, 1);
        double away = 52 * Math.pow(1 - part, 1.35);
        double sunk = 0.1
                - 0.7 * Act.rise(age, 300, 3600)
                - 1.3 * Act.rise(age, 3600, 8000)
                - 28 * Math.pow(Math.clamp((age - 8250) / (9450 - 8250), 0, 1), 1.5);
        double waves = 0.12 * Math.sin(age * 0.045) * (1 - Act.rise(age, 7800, 8500));
        return Act.place(Math.sin(from) * away, sunk + waves, Math.cos(from) * away);
    }

    private Quaternionf turn(double age) {
        double heading = from + Math.PI + 1.15 * Act.rise(age, -1000, -60);
        double nose = 0.02
                + 0.13 * Act.rise(age, 300, 3400)
                + 0.15 * Act.rise(age, 3600, 8000)
                + 0.8 * Act.rise(age, 8200, 9150);
        double side = 0.04
                + 0.2 * Act.rise(age, 0, 700)
                + 0.13 * Act.rise(age, 1800, 6000)
                - 0.25 * Act.rise(age, 8300, 9100);
        // Every explosion shakes it.
        int blast = blast(age);
        double since = blast < 0 ? 1000 : age - BLASTS.get(blast);
        double shake = 0.09 * Math.exp(-since / 22) * Math.sin(since * 0.35);
        return Act.heading(heading)
                .rotateX((float) -(nose + 0.02 * Math.sin(age * 0.037)))
                .rotateZ((float) (side + 0.035 * Math.sin(age * 0.05) + shake));
    }

    /** From cubes of the ship to blocks from its middle; the game draws models turned around by half a circle. */
    private static Vector3f cubes(double right, double up, double back) {
        return Act.place(-right * CUBE, up * CUBE, -back * CUBE);
    }

    /** How a mast has fallen by now, around its foot. */
    private static Quaternionf fallen(int piece, double age) {
        double part = Math.clamp((age - (piece == MAINMAST ? MAIN : FORE)) / TAKES_TO_FALL, 0, 1);
        double fall = part * part;
        double wind = 0.05 * Math.sin(age * 0.04 + piece);
        return switch (piece) {
            case MAINMAST ->
                new Quaternionf().rotateZ((float) (1.62 * fall)).rotateY((float) (wind * (1 - fall) + 0.3 * fall));
            case FOREMAST ->
                new Quaternionf()
                        .rotateZ((float) (-1.35 * fall))
                        .rotateX((float) (0.35 * fall))
                        .rotateY((float) wind);
            default -> new Quaternionf();
        };
    }

    /** A place on a piece of the ship, moved with it. */
    private Vector3f on(int piece, Vector3f place, double age) {
        Vector3f at = new Vector3f(place);
        if (piece == MAINMAST || piece == FOREMAST) {
            Vector3f foot = cubes(0, 5, PIECES.get(piece).back);
            fallen(piece, age).transform(at.sub(foot)).add(foot);
        }
        return turn(age).transform(at).add(middle(age));
    }

    private Optional<Pose> piece(int piece, double age) {
        Piece what = PIECES.get(piece);
        Vector3f at = on(piece, cubes(0, what.up, what.back), age);
        return age > GONE + 60
                ? Optional.empty()
                : Act.pose(at, turn(age).mul(fallen(piece, age)), 16 * CUBE, 16 * CUBE);
    }

    /** Where a place of the ship is now, for smoke and sparks: right, up and back in cubes. */
    Vector3f deck(double right, double up, double back, double age) {
        return on(0, cubes(right, up, back), age);
    }

    // ---------------------------------------------------------------- the fire

    static int fires() {
        return FIRES.size();
    }

    /** The foot of a fire, or nothing before it burns and when the water has put it out. */
    Optional<Vector3f> fire(int fire, double age) {
        Fire what = FIRES.get(fire);
        if (age < what.from) {
            return Optional.empty();
        }
        Vector3f at = on(what.on, cubes(what.right, what.up, what.back), age);
        return at.y < 0.1 ? Optional.empty() : Optional.of(at);
    }

    private Optional<Pose> flame(int fire, double age) {
        return fire(fire, age).flatMap(at -> {
            Fire what = FIRES.get(fire);
            double size = what.size * Act.rise(age, what.from, what.from + 160) * Math.min(1, at.y + 0.15);
            double licks = 1 + 0.2 * Math.sin(age * 0.83 + fire) + 0.13 * Math.sin(age * 1.37 + fire * 2);
            return Act.pose(at, Act.heading(fire + age * 0.05), size * (1.06 - 0.1 * licks), size * licks);
        });
    }

    // ---------------------------------------------------------------- what floats around it

    private Optional<Pose> cargo(int thing, double age) {
        int thrown = BLASTS.get(thing % (BLASTS.size() - 1)) + thing % 3;
        double since = age - thrown;
        double sinks = Act.rise(age, END - 420 + thing * 9.0, END - 160 + thing * 7.0);
        if (since < 0 || sinks >= 1) {
            return Optional.empty();
        }
        double takes = 38 + 10 * Harbour.chance(thing, seed, 821);
        double flown = Math.min(1, since / takes);
        double angle = Harbour.chance(thing, seed, 822) * 2 * Math.PI + 0.00045 * since * (thing % 2 == 0 ? 1 : -1);
        double away = 6.5 + 7.5 * Harbour.chance(thing, seed, 823) + since * 0.0009;
        Vector3f start = deck(0, 7, 4, thrown);
        double x = start.x + (Math.sin(angle) * away - start.x) * flown;
        double z = start.z + (Math.cos(angle) * away - start.z) * flown;
        double high = 5 + 6 * Harbour.chance(thing, seed, 824);
        double floats = 0.07 * Math.sin(age * 0.07 + thing) + 0.05 - 4 * sinks;
        double y = flown < 1
                ? start.y * (1 - flown) + high * 4 * flown * (1 - flown)
                : floats - 0.5 * Math.exp(-(since - takes) / 9);
        double rolls = 7 * (1 - flown);
        Quaternionf turn = Act.heading(Harbour.chance(thing, seed, 825) * 6 + age * 0.004)
                .rotateX((float) (0.13 * Math.sin(age * 0.06 + thing * 2) + rolls))
                .rotateZ((float) (0.16 * Math.sin(age * 0.047 + thing) + rolls * 0.6));
        double size = 1.45 + 0.35 * Harbour.chance(thing, seed, 826);
        return Act.pose(Act.place(x, y, z), turn, size, size);
    }
}
