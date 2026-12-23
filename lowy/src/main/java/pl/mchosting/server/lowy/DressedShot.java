package pl.mchosting.server.lowy;

import java.util.Optional;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import pl.mchosting.server.lowy.ShotFinale.Backdrop;
import pl.mchosting.server.lowy.ShotFinale.Beat;

/**
 * The attack of a weapon with the extras its hunter wears. The attack itself is the same as everybody's; the extras
 * only draw more on its stage.
 */
final class DressedShot implements ShotShow {

    /** The finale opens so many ticks after the blow. */
    private static final int LATE = 2;
    /** It is over before the hunter's camera leaves the animal, but it never runs faster than this. */
    private static final int SHORTEST_FINALE = 16;
    /** The last loose pieces are gone so long after the blow. */
    private static final int LOOSE = 22;
    /** The extras draw on the stage of the attack under this name. */
    private static final String PAINTER = "dodatki.";

    private final ShotShow plain;
    private final ExtraLook look;
    private final LooseBits loose;
    private final Optional<SparkExtra> sparks;
    private final Optional<RibbonExtra> ribbon;
    private final Optional<ShotFinale> finale;

    private Flight first;
    /** Ticks since the shot left the weapon. */
    private int clock;

    private int finaleTicks = (int) ShotFinale.WHOLE;
    private Backdrop place;

    DressedShot(ShotShow plain, Weapon weapon, Outfit outfit, ShotKit.Dice dice) {
        this.plain = plain;
        look = ExtraLook.of(outfit.style(), weapon);
        loose = new LooseBits(look);
        sparks = outfit.wears(ShotExtra.ISKIERKI) ? Optional.of(new SparkExtra(look, dice, loose)) : Optional.empty();
        ribbon = outfit.wears(ShotExtra.WSTEGA)
                ? Optional.of(new RibbonExtra(look, lead(weapon), dice, loose))
                : Optional.empty();
        finale = outfit.wears(ShotExtra.FINAL)
                ? Optional.of(ShotFinale.of(outfit.style(), look, dice, loose))
                : Optional.empty();
    }

    /** Blocks from the head of the shot to where its ribbons begin. */
    private static double lead(Weapon weapon) {
        return switch (weapon) {
            case LUK_SMOKA -> 4;
            case LUK_FENIKSA -> 3.2;
            default -> 1.4;
        };
    }

    @Override
    public void draw(ShotStage stage, Vector3dc hand, Vector3dc ahead, int age, double drawn) {
        plain.draw(stage, hand, ahead, age, drawn);
        sparks.ifPresent(extra -> extra.draw(stage.apart(PAINTER), hand, ahead, age, drawn));
    }

    @Override
    public void followed() {
        plain.followed();
        ribbon.ifPresent(extra -> extra.followed(view().behind()));
    }

    @Override
    public void fly(ShotStage stage, Flight flight) {
        if (first == null) {
            first = new Flight(
                    new Vector3d(flight.from()), new Vector3d(flight.at()), new Vector3d(flight.ahead()), 0, 0);
        }
        plain.fly(stage, flight);
        ShotStage own = stage.apart(PAINTER);
        ribbon.ifPresent(extra -> extra.fly(own, flight));
        fired(own);
    }

    /** The sparks that the shot blew away, in the air and after the hit. */
    private void fired(ShotStage stage) {
        if (first != null) {
            sparks.ifPresent(extra -> extra.fired(stage, first.from(), first.ahead(), clock));
            clock++;
        }
        loose.draw(stage);
    }

    @Override
    public void watched(int ticks) {
        plain.watched(ticks);
        finaleTicks = Math.clamp(ticks - blow() - LATE, SHORTEST_FINALE, (int) ShotFinale.WHOLE);
    }

    @Override
    public void hit(ShotStage stage, Hit hit) {
        if (hit.age() <= plain.hitTicks()) {
            plain.hit(stage, hit);
        }
        ShotStage own = stage.apart(PAINTER);
        ribbon.ifPresent(extra -> extra.hit(own, hit, blow()));
        finale.ifPresent(extra -> finale(own, extra, hit));
        fired(own);
    }

    private void finale(ShotStage stage, ShotFinale extra, Hit hit) {
        int since = hit.age() - blow() - LATE;
        if (since < 0 || since > finaleTicks) {
            return;
        }
        if (since == 0) {
            place = Backdrop.behind(hit);
            stage.sound(look.sound("final"), .8, 1);
        }
        double step = ShotFinale.WHOLE / finaleTicks;
        extra.draw(stage, place, new Beat((since - 1) * step, since * step, since));
    }

    @Override
    public int hitTicks() {
        int extras = blow() + (finale.isPresent() ? LATE + finaleTicks : ribbon.isPresent() ? LOOSE : 0);
        return Math.max(plain.hitTicks(), extras);
    }

    @Override
    public int blow() {
        return plain.blow();
    }

    @Override
    public double lift(int age) {
        return plain.lift(age);
    }

    @Override
    public double spin(int age) {
        return plain.spin(age);
    }

    @Override
    public View view() {
        return plain.view();
    }
}
