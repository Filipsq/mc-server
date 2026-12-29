package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.SplittableRandom;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class HabitTest {

    @ParameterizedTest
    @EnumSource
    void itComesAndGoesSoftly(Animal animal) {
        Habit habit = Habit.of(animal);
        assertEquals(Habit.Move.NONE, habit.after(-1));
        assertEquals(Habit.Move.NONE, habit.after(habit.lasts));
        Habit.Move last = Habit.Move.NONE;
        for (int age = 0; age <= habit.lasts; age += 2) {
            Habit.Move now = habit.after(age);
            assertTrue(now.lift() >= 0 && now.lift() < 0.1, animal + " " + now);
            assertTrue(Math.abs(now.sway()) < 12 && Math.abs(now.bow()) < 15, animal + " falls over: " + now);
            assertTrue(Math.abs(now.pitch()) < 35 && Math.abs(now.tilt()) < 30, animal + " " + now);
            assertTrue(
                    Math.abs(now.pitch() - last.pitch()) < 15 && Math.abs(now.sway() - last.sway()) < 6,
                    animal + " jerks: " + last + " " + now);
            last = now;
        }
    }

    @ParameterizedTest
    @EnumSource
    void everyAnimalDoesSomethingOfItsOwnButNotAllTheTime(Animal animal) {
        Poise poise = new Poise(new SplittableRandom(3), animal.calm(), Habit.of(animal));
        int busy = 0;
        for (int tick = 0; tick < 72_000; tick += 2) {
            Poise.Pose pose = poise.step(2);
            busy += pose.tilt() != 0 || pose.sway() != 0 || pose.bow() != 0 ? 1 : 0;
        }
        assertTrue(busy > 36_000 * 0.04 && busy < 36_000 * 0.3, animal + " " + busy);
    }

    @ParameterizedTest
    @EnumSource
    void aMooredBoatShowsNothingQuick(Animal animal) {
        Poise poise = new Poise(new SplittableRandom(3), animal.calm(), Habit.of(animal));
        for (int i = 0; i < 1000; i++) {
            Poise.Pose pose = poise.step(20);
            assertEquals(0, pose.sway() + pose.tilt() + pose.bow());
        }
    }
}
