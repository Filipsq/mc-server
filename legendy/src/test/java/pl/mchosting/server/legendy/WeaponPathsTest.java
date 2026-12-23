package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.combat.*;
import pl.mchosting.server.legendy.combat.WeaponSpec.Slot;

class WeaponPathsTest {
    private static final Vec HERE = new Vec(0, 0, 0);
    private static final Vec AHEAD = Vec.ofYaw(0);

    @Test
    void everyComboHasItsOwnMechanicsAndEachStepHasAnAnimation() {
        var patterns = new HashSet<List<String>>();
        var anims = new HashSet<String>();
        for (var weapon : CombatData.armory().all()) {
            assertTrue(
                    patterns.add(weapon.combo().stream()
                            .map(m -> m.path() + "/" + m.flight())
                            .toList()),
                    weapon.id());
            for (var move : weapon.combo()) {
                assertTrue(anims.add(move.vfx()), weapon.id());
                assertTrue(CombatData.attack(weapon, move).layers().stream().anyMatch(l -> !l.isParticle()));
            }
            for (var slot : Slot.values()) {
                for (int step = 0; step < (slot == Slot.BASIC ? weapon.combo().size() : 1); step++) {
                    for (Move move = weapon.move(slot, step); move != null; move = move.then()) {
                        if (move.shape() == Move.Shape.GUARD || move.shape() == Move.Shape.CHAIN) continue;
                        if (move.shape() == Move.Shape.SHOT) {
                            assertNotEquals(Flight.STRAIGHT, move.flight());
                            assertTrue(CombatData.attack(weapon, move).flies());
                            continue;
                        }
                        assertNotEquals(StrikePath.CLASSIC, move.path(), move.name());
                        for (int hit = 0; hit < move.hits(); hit++) {
                            var zones = move.path().zones(move, HERE, AHEAD, HERE, hit, weapon.pulse(move, hit));
                            assertFalse(zones.isEmpty());
                            for (var z : zones) {
                                assertTrue(z.reach() > 0, move.name());
                                assertTrue(Double.isFinite(z.point(.5).length()));
                            }
                            var target = new Targeting.Body(AHEAD.mul(.4), .45, 2);
                            assertEquals(List.of(0), StrikePath.resolve(zones, List.of(target)), move.name());
                        }
                    }
                }
            }
        }
        assertEquals(20, patterns.size());
        assertEquals(62, anims.size());
    }

    @Test
    void forkHitsOuterLanesButNeverHitsTheCentreThreeTimes() {
        Move move = CombatData.armory().get("nereus").combo().getFirst();
        var zones = move.path().zones(move, HERE, AHEAD, HERE, 0, 1);
        var bodies = List.of(
                new Targeting.Body(AHEAD.mul(.7), .4, 2),
                new Targeting.Body(AHEAD.turn(23).mul(5.5), .4, 2),
                new Targeting.Body(AHEAD.turn(-23).mul(5.5), .4, 2),
                new Targeting.Body(AHEAD.mul(-3), .4, 2));
        var hits = StrikePath.resolve(zones, bodies);
        assertEquals(3, hits.size());
        assertTrue(hits.containsAll(List.of(0, 1, 2)));
    }

    @Test
    void arrowsConvergeAndReflectedBoltsKeepSpeed() {
        for (Flight flight : Flight.values()) {
            for (int lane = 0; lane < 3; lane++) {
                assertEquals(HERE, flight.offset(AHEAD, 0, lane, 15));
                assertEquals(HERE, flight.offset(AHEAD, 1, lane, 15));
                for (int tick = 0; tick <= 20; tick++) assertTrue(flight.speed(tick / 20.) > 0);
            }
        }
        assertTrue(Flight.VEE.offset(AHEAD, .5, 0, 15).x() > 1);
        assertTrue(Flight.VEE.offset(AHEAD, .5, 2, 15).x() < -1);
        assertEquals(new Vec(1, 0, -2), Flight.RICOCHET.reflect(new Vec(1, 0, 2), AHEAD));
        assertTrue(Flight.HARPOON.returns());
        assertTrue(Flight.RETURN.returns());
    }
}
