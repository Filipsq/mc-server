package pl.mchosting.server.lowy;

import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * The End Crossbow: a bolt that jumps from portal to portal. Three portals open around the animal and shoot it through,
 * then everything is sucked into one point and bursts.
 */
final class PortalShot implements ShotShow {

    private static final int VIOLET = 0xb47bf5;
    private static final int PALE = 0xf0d6ff;
    private static final int TEAL = 0x5ff0cf;
    private static final int GATES = 3;
    /** When the first portal opens and when the first bolt comes out; the others follow. */
    private static final int OPENS = 1;

    private static final int SHOOTS = 6;
    private static final int APART = 2;
    private static final int STRIKE = 10;
    private static final int END = 26;
    private static final int SHARDS = 12;
    /** Ticks between two portals that the flying bolt leaves behind, and ticks one of them stays. */
    private static final int JUMP = 2;

    private static final int STAYS = 6;

    private final ShotKit.Dice dice;

    PortalShot(ShotKit.Dice dice) {
        this.dice = dice;
    }

    @Override
    public int hitTicks() {
        return END;
    }

    @Override
    public int blow() {
        return STRIKE;
    }

    @Override
    public View view() {
        return new View(4.6, 1.1, 6);
    }

    /** A small portal opens before the crossbow. */
    @Override
    public void draw(ShotStage stage, Vector3dc hand, Vector3dc ahead, int age, double drawn) {
        if (age == 0) {
            stage.sound("kusza_endu.naciag", 1, 1);
        }
        Quaternionf turn = ShotKit.standing(ahead).rotateY((float) (age * .2));
        Vector3d before = new Vector3d(hand).fma(.8, ahead);
        stage.part("portal", "end_portal", before, turn, .05 + drawn * .5);
        Vector3d from = dice.anywhere().mul(1.3).add(hand);
        stage.spark(from, before, dice.roll() < .3 ? TEAL : VIOLET, 6);
    }

    @Override
    public void fly(ShotStage stage, Flight flight) {
        int age = flight.age();
        if (age == 0) {
            stage.sound("kusza_endu.strzal", 1, 1);
        }
        Quaternionf turn = ShotKit.facing(flight.ahead(), ShotKit.UP).rotateZ((float) (age * .8));
        stage.part("belt", "end_belt", flight.at(), turn, 1.55);
        // Portals open before the bolt and close behind it.
        for (int gate = age / JUMP + 1; gate >= 0; gate--) {
            double old = age - gate * JUMP;
            if (old >= STAYS) {
                break;
            }
            double size = old < 0 ? .6 : 1 - ShotKit.ease(old / STAYS);
            Vector3d at = new Vector3d(flight.at()).fma(-old * flight.speed(), flight.ahead());
            Quaternionf ring = ShotKit.standing(flight.ahead()).rotateY((float) (age * .3 + gate));
            stage.part("portal" + gate, "end_portal", at, ring, 1.5 * size + .02);
        }
        ShotFx.tail(stage, dice, flight, .45, .3, VIOLET, PALE, TEAL);
    }

    @Override
    public void hit(ShotStage stage, Hit hit) {
        int age = hit.age();
        if (age == 0) {
            ShotFx.sparks(stage, dice, hit.touch(), 24, 2.4, 7, VIOLET, PALE, TEAL);
        }
        double gone = ShotKit.between(age, STRIKE + 5, END);
        ShotFx.light(stage, hit, VIOLET, .25 + .75 * gone, 8);
        for (int i = 0; i < GATES; i++) {
            gate(stage, hit, i);
        }
        if (age >= OPENS + GATES * APART && age < STRIKE) {
            Vector3d middle = hit.middle();
            for (int i = 0; i < 5; i++) {
                Vector3d from = dice.anywhere().mul(5).add(middle);
                stage.spark(from, middle, i % 2 == 0 ? VIOLET : TEAL, 5);
            }
        }
        if (age >= STRIKE) {
            burst(stage, hit, age - STRIKE);
        }
    }

    /** One portal: it opens, shoots a bolt through the animal and closes. */
    private void gate(ShotStage stage, Hit hit, int index) {
        int age = hit.age();
        int opens = OPENS + index * APART;
        int shoots = SHOOTS + index * APART;
        double open = ShotKit.pop((age - opens + 1) / 3.0) * (1 - ShotKit.between(age, shoots + 2, shoots + 7));
        Vector3d at = mouth(hit, index);
        Vector3d middle = hit.middle();
        Vector3d ahead = new Vector3d(middle).sub(at);
        double way = ahead.length();
        ahead.div(way);
        if (age >= opens && open > .04) {
            if (age == opens) {
                stage.sound("kusza_endu.portal", .8, .9 + index * .12);
                ShotFx.sparks(stage, dice, at, 12, 1.8, 7, VIOLET, TEAL);
            }
            Quaternionf turn = ShotKit.standing(ahead).rotateY((float) (age * .25));
            double kick = 1 + .25 * ShotKit.hop(age - shoots, 1, 3);
            stage.part("portal" + index, "end_portal", at, turn, 2 * open * kick);
        }
        int since = age - shoots;
        Quaternionf turn = ShotKit.facing(ahead, ShotKit.UP).rotateZ(age);
        if (since >= -2 && since < 0) {
            // The point of the bolt already looks out.
            Vector3d peeks = new Vector3d(at).fma(-.7 + .45 * (since + 2), ahead);
            stage.part("belt" + index, "end_belt", peeks, turn, 1.3);
        } else if (since == 0) {
            stage.part("belt" + index, "end_belt", middle, turn, 1.3);
            if (index < GATES - 1) {
                stage.sound("kusza_endu.przebicie", .8, 1 + index * .1);
                ShotFx.sparks(stage, dice, middle, 16, 2.4, 6, PALE, VIOLET);
            }
        }
        if (since >= 0) {
            Vector3d beyond = new Vector3d(middle).fma(since == 0 ? 0 : 1.8, ahead);
            ShotFx.beam(stage, "smuga" + index, PALE, at, beyond, since / 5.0, 1.1 - since * .15);
        }
    }

    /** Left, right and above behind the animal, so that the hunter sees all of them open. */
    private static Vector3d mouth(Hit hit, int index) {
        double high = hit.height() * .5;
        return switch (index) {
            case 0 -> hit.around(-1.15, hit.reach(2.2), high + 1.1);
            case 1 -> hit.around(1.15, hit.reach(2.2), high + 1.5);
            default -> hit.around(0, hit.reach(1.1), hit.height() + 2.2);
        };
    }

    private void burst(ShotStage stage, Hit hit, int since) {
        Vector3d middle = hit.middle();
        Vector3d floor = hit.floor();
        if (since == 0) {
            stage.sound("kusza_endu.uderzenie", 1, 1);
            ShotFx.spray(stage, dice, ShotStage.Puff.PORTAL, middle, 60, 1.1);
        }
        if (since == 1) {
            ShotFx.sparks(stage, dice, middle, 70, 5.6, 11, VIOLET, PALE, TEAL, ShotFx.WHITE);
        }
        // First inwards, then out.
        double pull = 1 - ShotKit.ease((since + 1) / 3.0);
        ShotFx.lying(
                stage,
                "wir",
                "vortex",
                VIOLET,
                new Vector3d(floor).add(0, .05, 0),
                since * .9,
                ShotKit.between(since, 3, 12),
                hit.reach(1) * 2 + 5 * pull);
        ShotFx.flash(stage, middle, PALE, since - 1, 4, 4.6);
        ShotFx.wave(stage, "fala0", "shock", VIOLET, new Vector3d(floor).add(0, .15, 0), since - 1, 7, 13);
        ShotFx.wave(stage, "fala1", "ring", TEAL, new Vector3d(floor).add(0, .36, 0), since - 3, 7, 13);
        for (int i = 0; i < SHARDS && since > 0 && since < 15; i++) {
            Vector3d spot =
                    ShotFx.thrown(middle, i, since * .8, .25, .4, hit.feet().y() + .1);
            double left = 1 - ShotKit.between(since, 8, 15);
            stage.part("odlamek" + i, "end_odlamek", spot, ShotFx.tumbling(i, since), .8 * left);
        }
    }
}
