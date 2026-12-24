package pl.mchosting.server.legendy.combat;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import pl.mchosting.server.legendy.combat.WeaponSpec.Slot;

/**
 * A weapon against one enemy that stands still and never falls, by the rules of a real fight: what holding the left
 * button alone does to it, with the critical hits and with what the weapon leaves on it. So strong the windows say a
 * weapon is ({@link WeaponSpec#strength}).
 */
final class Sparring {
    /** Five minutes, so that it does not matter where in the combo the fight ends. */
    private static final int TICKS = 6000;
    /** Fights round damage to whole points; here a point has this many parts. */
    private static final int PARTS = 1000;
    /** Steps of this size, always starting over at 1, come by every number between 0 and 1 equally often. */
    private static final double GOLDEN = (Math.sqrt(5) - 1) / 2;

    private static final Map<WeaponSpec, Double> RESULTS = new ConcurrentHashMap<>();

    private Sparring() {}

    /** Damage in a second at the first level. */
    static double damage(WeaponSpec weapon) {
        return RESULTS.computeIfAbsent(weapon, Sparring::fight);
    }

    private static double fight(WeaponSpec weapon) {
        Fighter fighter = new Fighter(weapon);
        Afflictions enemy = new Afflictions();
        long dealt = 0;
        double roll = 0;
        for (int now = 1; now <= TICKS; now++) {
            dealt += enemy.tick(now);
            fighter.request(Slot.BASIC, now, false);
            for (Fighter.Event event : fighter.tick(now)) {
                if (!(event instanceof Fighter.Event.Impact impact)) continue;
                Move move = impact.move();
                for (int blow = 0; blow < move.blows(); blow++) {
                    roll = (roll + GOLDEN) % 1;
                    int damage = Damage.roll(
                                    weapon,
                                    move,
                                    Slot.BASIC,
                                    impact.step(),
                                    1,
                                    0,
                                    enemy.vulnerability(now),
                                    PARTS,
                                    ArmorBonus.NONE,
                                    roll)
                            .amount();
                    dealt += damage;
                    if (move.status() != null) enemy.apply(move.status(), now, move.statusTicks(), damage);
                }
                fighter.landed(now, 1, move.hitstop());
            }
        }
        return dealt * 20.0 / PARTS / TICKS;
    }
}
