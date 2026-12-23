package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import pl.mchosting.server.lowy.ShotShow.Flight;
import pl.mchosting.server.lowy.ShotShow.Hit;
import pl.mchosting.server.lowy.ShotStage.Eyes;

/**
 * The ribbons behind a hunter's shot ({@link ShotExtra#WSTEGA}). Two bands of silk wind around its way and hang in the
 * air for a moment. They reach the animal and wind up around it, and the blow throws them apart.
 *
 * <p>A hunter whose camera flies close behind the shot would only see silk before their eyes. They see a short tail
 * that flies with the shot instead.
 */
final class RibbonExtra {

    /** One piece is a model of both bands on half a turn around the way. It covers so many blocks of it. */
    private static final double SHORTEST = 3;

    private static final double LONGEST = 8;
    /** How long the models are in blocks; their bands are half a block away from the middle. */
    private static final double MODEL_LENGTH = 46 / 16.0;

    private static final double MODEL_OUT = .5;

    private static final int LIFE = 24;
    private static final int FADES = 13;
    /** Blocks from the first piece to the last one. */
    private static final double WHOLE = 36;

    /** How far from the way the bands are. */
    private static final double OUT = 1;

    /** The tail before the hunter's camera ends so far from it. */
    private static final double CAMERA_ROOM = 1.3;

    private static final int TAIL_FADES = 3;

    /** Around the animal the bands wind so many half turns, one model each. */
    private static final int COILS = 3;
    /** And one coil climbs so much, for each block it is wide. */
    private static final double CLIMB = 5 / 16.0;

    private static final int THROWN_APART = 8;

    private record Piece(int index, double from, double to) {

        double middle() {
            return (from + to) / 2;
        }
    }

    private final ExtraLook look;
    private final ShotKit.Dice dice;
    private final LooseBits loose;
    /** Blocks between the shot and its ribbons, so that they do not cut through a dragon. */
    private final double lead;
    /** The hunter's camera flies so far behind the shot; 0 while they just stand there. */
    private double camera;

    private final List<Piece> pieces = new ArrayList<>();
    private int count;
    private Vector3dc hand;
    private Vector3dc ahead;
    private double speed;
    /** Blocks from the hand to the shot, and to the end of the last piece. */
    private double flown;

    private double laid;
    /** Where the ribbons would be now if nothing stopped them; from here their ages count. */
    private double front;

    private Vector3dc tailEnd;
    private int struck;

    RibbonExtra(ExtraLook look, double lead, ShotKit.Dice dice, LooseBits loose) {
        this.look = look;
        this.lead = lead;
        this.dice = dice;
        this.loose = loose;
    }

    void followed(double behind) {
        camera = behind;
    }

    void fly(ShotStage stage, Flight flight) {
        if (hand == null) {
            hand = new Vector3d(flight.from());
            ahead = new Vector3d(flight.ahead());
        }
        speed = flight.speed();
        // The players see the shot glide from its last place to this one, so the silk is a tick behind it.
        front = flown - lead;
        flown = flight.at().distance(hand);
        if (flight.age() == 1) {
            stage.sound(look.sound("wstega"), .55, 1);
        }
        lay(front, SHORTEST);
        hang(stage);
        tail(stage, flight);
        if (flight.age() > 1) {
            shed();
        }
    }

    /** New pieces, from the last one up to {@code end}. */
    private void lay(double end, double shortest) {
        double gap = end - laid;
        if (gap < shortest) {
            return;
        }
        int parts = (int) Math.ceil(gap / LONGEST);
        for (int i = 0; i < parts; i++) {
            pieces.add(new Piece(count++, laid + gap * i / parts, laid + gap * (i + 1) / parts));
        }
        laid = end;
    }

    /** All pieces in the air: they open, wave, sink a little and fade. */
    private void hang(ShotStage stage) {
        ShotStage seen = camera > 0 ? stage.only(Eyes.OTHERS) : stage;
        for (Piece piece : pieces) {
            double back = front - piece.middle();
            double age = back / speed;
            double gone = Math.max((age - FADES) / (LIFE - FADES), (back / WHOLE - .6) / .4);
            if (gone >= 1) {
                continue;
            }
            Vector3d from = silk(piece.from());
            Vector3d way = silk(piece.to()).sub(from);
            double length = way.length();
            Vector3d middle = new Vector3d(from).fma(.5, way);
            double out = OUT * (.62 + .38 * ShotKit.ease(age / 1.6)) * (1 + .01 * age) / MODEL_OUT;
            seen.model(
                    "wstega" + piece.index(),
                    ShotKit.fading(look.model(piece.index() == 0 ? "poczatek" : "wstega"), gone),
                    ShotFx.WHITE,
                    middle,
                    ExtraLook.unlean(ShotKit.facing(way.div(length), ShotKit.UP)),
                    new Vector3d(out, out, length / MODEL_LENGTH));
        }
        pieces.removeIf(piece -> front - piece.middle() > Math.max(LIFE * speed, WHOLE));
    }

    /** Where the middle of the ribbons is {@code s} blocks from the hand: the longer it hangs, the more it waves. */
    private Vector3d silk(double s) {
        double age = Math.max(0, (front - s) / speed);
        return new Vector3d(hand)
                .fma(s, ahead)
                .fma(Math.sin(s * .23 + age * .2) * .02 * age, ShotKit.right(ahead))
                .sub(0, .0011 * age * age, 0);
    }

    /** What the hunter sees from the camera behind the shot. */
    private void tail(ShotStage stage, Flight flight) {
        double length = tailLength() * ShotKit.ease((flight.age() + 1) / 3.0);
        if (length < .4) {
            return;
        }
        tailEnd = new Vector3d(flight.at());
        tail(stage, flight.age(), length, 0);
    }

    private double tailLength() {
        return camera - lead - CAMERA_ROOM;
    }

    private void tail(ShotStage stage, int age, double length, double gone) {
        double out = Math.clamp(length * .2, .42, .85) / MODEL_OUT;
        Quaternionf rocking = ShotKit.facing(ahead, ShotKit.UP).rotateZ((float) (.4 * Math.sin(age * .5)));
        stage.only(Eyes.HUNTER)
                .model(
                        "ogon_wstegi",
                        ShotKit.fading(look.model("ogon"), gone),
                        ShotFx.WHITE,
                        new Vector3d(tailEnd).fma(-lead - length / 2, ahead),
                        ExtraLook.unlean(rocking),
                        new Vector3d(out, out, length / MODEL_LENGTH));
    }

    /** A small piece that the wind of the shot tears off. */
    private void shed() {
        double s = front - dice.roll() * speed;
        if (s < 1) {
            return;
        }
        double angle = dice.roll() * 2 * Math.PI;
        Vector3d away = ShotKit.right(ahead).mul(Math.cos(angle)).add(0, Math.sin(angle), 0);
        loose.add(new Vector3d(hand).fma(s, ahead).fma(OUT, away), away.mul(.09).fma(.2, ahead));
    }

    void hit(ShotStage stage, Hit hit, int blow) {
        if (hand == null) {
            return;
        }
        front += speed;
        if (hit.age() == 0) {
            // Up to the ring in which they wind around the animal.
            lay(hit.middle().sub(hand).dot(ahead) - .8 * ring(hit), .8);
        }
        hang(stage);
        if (tailEnd != null && ++struck < TAIL_FADES) {
            tail(stage, struck, tailLength(), (double) struck / TAIL_FADES);
        }
        coil(stage, hit, blow);
    }

    /** How far from the middle of the animal the ribbons wind around it. */
    private static double ring(Hit hit) {
        return Math.max(1.7, hit.width() * .6 + 1.2);
    }

    private void coil(ShotStage stage, Hit hit, int blow) {
        int age = hit.age();
        double apart = Math.max(0, (double) (age - blow) / THROWN_APART);
        if (age < 1 || apart >= 1) {
            return;
        }
        double wound = COILS * ShotKit.ease(.18 + .82 * age / Math.max(1, blow - 1));
        for (int i = 0; i < COILS; i++) {
            double tight = Math.clamp(wound - i, 0, 1);
            if (tight <= 0) {
                break;
            }
            double out = ring(hit) * (1.3 - .3 * tight) + 2.4 * apart;
            double high = hit.height() * .5 + (i - .5 * (COILS - 1)) * CLIMB * out + .5 * apart;
            stage.model(
                    "zwoj" + i,
                    ShotKit.fading(look.model("zwoj"), Math.max(apart, .7 * (1 - tight))),
                    ShotFx.WHITE,
                    new Vector3d(hit.feet()).add(0, high, 0),
                    ShotKit.turned(age * .42 + .35 * apart),
                    ShotKit.cube(out));
        }
        if (age == blow) {
            loose.ring(hit.middle(), ShotKit.UP, 12, ring(hit), .26, .12);
        }
    }
}
