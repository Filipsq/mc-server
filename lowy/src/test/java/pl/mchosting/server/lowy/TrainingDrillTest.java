package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.lowy.TrainingDrill.Mark;

class TrainingDrillTest {

    private static final int MINUTE = 60 * 20;

    private static TrainingDrill drill(long seed) {
        return new TrainingDrill(new Random(seed));
    }

    @Test
    void shootsByItselfSixtyTimesAMinute() {
        TrainingDrill drill = drill(1);
        int shots = 0;
        for (int tick = 0; tick < MINUTE; tick++) {
            shots += drill.tick(Optional.of(Mark.MIDDLE), 0, 0).isPresent() ? 1 : 0;
        }
        assertEquals(60, shots);
    }

    @Test
    void standingStillNeverHitsTheGoldenField() {
        for (Mark aim : new Mark[] {Mark.MIDDLE, new Mark(0.9, 0.3), new Mark(-0.4, -1.5)}) {
            TrainingDrill drill = drill(7);
            int golden = 0;
            for (int tick = 0; tick < 10 * MINUTE; tick++) {
                Optional<TrainingDrill.Shot> shot = drill.tick(Optional.of(aim), 0, 0);
                // The very first field is drawn before the drill knows the aim.
                golden += tick > MINUTE && shot.isPresent() && shot.get().gold() ? 1 : 0;
            }
            assertEquals(0, golden);
        }
    }

    @Test
    void followingTheFieldHitsItEveryTime() {
        TrainingDrill drill = drill(3);
        int streak = 0;
        Mark before = drill.field();
        for (int tick = 0; tick < 2 * MINUTE; tick++) {
            Optional<TrainingDrill.Shot> shot = drill.tick(Optional.of(drill.field()), tick, 0);
            if (shot.isEmpty()) {
                continue;
            }
            assertTrue(shot.get().gold());
            assertEquals(TrainingDrill.GOLD_FACTOR, shot.get().factor());
            assertEquals(++streak, shot.get().streak());
            // Two shots in one place, then on to another one on the board.
            assertEquals(streak % TrainingDrill.SHOTS_PER_FIELD == 0, shot.get().fieldMoves());
            if (shot.get().fieldMoves()) {
                assertTrue(drill.field().distance(before) >= TrainingDrill.FIELD_AWAY);
                assertTrue(drill.field().distance(Mark.MIDDLE) + TrainingDrill.FIELD_RADIUS
                        <= TrainingDrill.BOARD_RADIUS + 1e-9);
                before = drill.field();
            }
        }
        assertEquals(120, streak);
    }

    @Test
    void waitsLoadedWhileTheHunterLooksAway() {
        TrainingDrill drill = drill(4);
        for (int tick = 0; tick < 100; tick++) {
            assertTrue(drill.tick(Optional.empty(), tick, 0).isEmpty());
        }
        assertEquals(TrainingPose.LOADED, TrainingPose.at(drill.load()));
        assertTrue(drill.tick(Optional.of(Mark.MIDDLE), 0, 0).isPresent());
        assertEquals(TrainingPose.KICK, TrainingPose.at(drill.load()));
    }

    @Test
    void restsAfterFifteenMinutesWithoutTheMouse() {
        TrainingDrill drill = drill(5);
        int shots = 0;
        for (int tick = 0; tick < 60 * MINUTE; tick++) {
            shots += drill.tick(Optional.of(Mark.MIDDLE), 10, 5).isPresent() ? 1 : 0;
        }
        assertTrue(drill.resting());
        assertEquals(15 * 60, shots);
        // One move of the mouse and it goes on.
        assertTrue(drill.tick(Optional.of(Mark.MIDDLE), 11, 5).isEmpty());
        assertFalse(drill.resting());
        shots = 0;
        for (int tick = 0; tick < MINUTE; tick++) {
            shots += drill.tick(Optional.of(Mark.MIDDLE), 11, 5).isPresent() ? 1 : 0;
        }
        assertEquals(60, shots);
    }

    @Test
    void findsThePlaceOnTheBoardTheHunterLooksAt() {
        Point eye = new Point(1.5, 65.6, 20.5);
        Point middle = new Point(9.1, 66.4, 20.5);
        double ahead = middle.x() - eye.x();
        Mark mark =
                TrainingDrill.aim(eye, new Point(ahead, 0.8 + 0.5, 1.2), middle).orElseThrow();
        assertEquals(1.2, mark.right(), 1e-9);
        assertEquals(0.5, mark.up(), 1e-9);
        // Past the edge, and with the back to the board.
        assertTrue(TrainingDrill.aim(eye, new Point(ahead, 3, 0), middle).isEmpty());
        assertTrue(TrainingDrill.aim(eye, new Point(-1, 0, 0), middle).isEmpty());
    }

    @Test
    void theWeaponGoesThroughAllItsPosesBetweenTwoShots() {
        assertEquals(TrainingPose.KICK, TrainingPose.at(0));
        TrainingPose last = TrainingPose.KICK;
        int changes = 0;
        for (int load = 1; load <= TrainingDrill.SHOT_TICKS; load++) {
            TrainingPose now = TrainingPose.at(load);
            assertTrue(now.compareTo(last) >= 0);
            changes += now == last ? 0 : 1;
            last = now;
        }
        assertEquals(TrainingPose.LOADED, last);
        assertEquals(TrainingPose.values().length - 1, changes);
    }
}
