package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.Chart.Site;
import pl.mchosting.server.legendy.TutorialStep.Door;

/** The rules of the tutorial, its short dungeon and the ways over the plaza. */
final class TutorialTest {
    private static Trail.Ground ground;

    @BeforeAll
    static void plaza() {
        ground = Trail.Ground.of(Lobby.blocks());
    }

    @Test
    void newPlayersStartAndThoseWhoKnowTheGameDoNot() {
        assertEquals(TutorialStep.WALK, TutorialStep.of(0, 0));
        assertNull(TutorialStep.of(0, 1), "won a dungeon before there was a tutorial");
        assertNull(TutorialStep.of(TutorialStep.DONE, 0));
        for (TutorialStep step : TutorialStep.values()) {
            // Also with a dungeon won: the last step comes after the boss.
            assertEquals(step, TutorialStep.of(step.number(), 1));
            assertEquals(step.number() == 7 ? null : TutorialStep.values()[step.number()], step.next());
        }
        assertEquals(7, TutorialStep.COUNT);
    }

    @Test
    void partsOfTheGameOpenOneAfterAnother() {
        for (TutorialStep step : TutorialStep.values()) {
            int n = step.number();
            assertEquals(n >= 2, step.open(Door.EGGS));
            assertEquals(n >= 3, step.open(Door.HELPERS));
            assertEquals(n == 5 || n == 6, step.open(Door.DUNGEONS));
            assertEquals(n == 7, step.open(Door.FORGE));
            assertFalse(step.open(Door.REST));
        }
    }

    @Test
    void everySentenceFitsOnTheBar() {
        for (TutorialCue cue : TutorialCue.values()) {
            int width = Tooltip.width(cue.words);
            assertTrue(width <= TutorialCue.WIDEST, cue + " is " + width + " pixels wide");
            assertFalse(cue.words.endsWith("."), "one sentence, no full stop: " + cue);
        }
    }

    @Test
    void theShortDungeonHasAFightAChoiceAndTheBoss() {
        Chart chart = Chart.lesson();
        assertArrayEquals(new int[] {Chart.MIDDLE}, chart.exits(Chart.ENTRANCE, Chart.MIDDLE));
        assertEquals(Site.FIGHT, chart.site(0, Chart.MIDDLE));
        int[] choice = chart.exits(0, Chart.MIDDLE);
        assertEquals(2, choice.length);
        assertNotEquals(chart.site(1, choice[0]), chart.site(1, choice[1]));
        for (int lane : choice) {
            assertFalse(chart.site(1, lane).combat());
            assertArrayEquals(new int[] {Chart.MIDDLE}, chart.exits(1, lane));
        }
        assertEquals(Site.BOSS, chart.site(chart.after(1), Chart.MIDDLE));
        assertEquals(1, chart.count(Site.BOSS));
        int number = 0;
        for (int floor = Chart.ENTRANCE; floor != Chart.BOSS_FLOOR; floor = chart.after(floor))
            assertEquals(number++, chart.number(floor));
        assertEquals(chart.length(), chart.number(Chart.BOSS_FLOOR));
        // An ordinary map goes on floor by floor as before.
        Chart ordinary = Chart.draw(new Random(3).nextLong());
        for (int floor = Chart.ENTRANCE; floor < Chart.BOSS_FLOOR; floor++)
            assertEquals(floor + 1, ordinary.after(floor));
        assertEquals(Chart.FLOORS, ordinary.length());
    }

    @Test
    void nobodyLosesTheTutorialAndItsBossHasOneForm() {
        Battle lesson = new Battle(0, 1), full = new Battle(0, 1);
        lesson.teach();
        lesson.wave = full.wave = Battle.FINAL;
        lesson.enemy = 1;
        full.enemy = 1;
        assertTrue(full.atThreshold());
        assertFalse(lesson.atThreshold(), "no second form");
        lesson.hurt(30);
        full.hurt(30);
        assertEquals(Battle.HEALTH - 10, lesson.health);
        assertEquals(Battle.HEALTH - 30, full.health);
        for (int i = 0; i < 50; i++) lesson.hurt(30);
        assertTrue(lesson.health > 0 && lesson.knockouts > 0);
        int crowd = 0;
        for (int[] wave : Surge.lesson()) crowd += wave.length;
        assertTrue(
                crowd < java.util.Arrays.stream(Surge.sizes(Site.FIGHT, 0, 1)).sum() / 2);
    }

    /** Every way of the tutorial leads over ground on which one can walk, from anywhere near the last place. */
    @Test
    void theArrowsLeadAroundEverythingOnThePlaza() {
        var egg = HatcheryLayout.stand(0);
        double[][] goals = {
            {0, -Colosseum.HATCHERY_LANDING},
            {egg.x(), egg.z()},
            {Colosseum.STATIONS[1].x(), Colosseum.STATIONS[1].z()},
            {Colosseum.DUMMY.x(), Colosseum.DUMMY.z()},
            {Colosseum.STATIONS[0].x(), Colosseum.STATIONS[0].z()}
        };
        double[][] starts = {{0, 42}, {0, -43}, {22, -17}, {-40, -14}, {-20, 5}, {20, 10}, {-13, 30}, {30, -30}};
        for (double[] goal : goals) {
            Trail trail = new Trail(ground, goal[0], goal[1]);
            for (double[] start : starts) {
                String way = start[0] + "," + start[1] + " → " + goal[0] + "," + goal[1];
                double air = Math.hypot(start[0] - goal[0], start[1] - goal[1]);
                double walk = trail.length(start[0], start[1]);
                assertTrue(walk >= air - 1e-6 && walk < air * 1.6 + 6, way + ": " + walk + " instead of " + air);
                List<Trail.Step> steps = trail.from(start[0], start[1], 1.7, 200);
                if (air > 6) assertTrue(steps.size() > air / 3, way);
                for (Trail.Step step : steps) {
                    assertEquals(1, Math.hypot(step.dx(), step.dz()), 1e-6);
                    boolean close = Math.hypot(step.x() - goal[0], step.z() - goal[1]) < 3.5
                            || Math.hypot(step.x() - start[0], step.z() - start[1]) < 2;
                    assertTrue(
                            close || ground.free((int) Math.round(step.x()), (int) Math.round(step.z())),
                            way + " runs into something at " + step);
                }
                for (int i = 1; i < steps.size(); i++) {
                    Trail.Step one = steps.get(i - 1), two = steps.get(i);
                    assertEquals(one.number() - 1, two.number());
                    assertTrue(Math.hypot(one.x() - two.x(), one.z() - two.z()) < 1.71, way);
                }
            }
        }
    }

    /** The first step goes past the fountain in the middle, not through it. */
    @Test
    void theWayFromTheGateGoesAroundTheFountain() {
        Trail trail = new Trail(ground, 0, -Colosseum.HATCHERY_LANDING);
        for (Trail.Step step : trail.from(0, 42, 1, 200))
            assertTrue(Math.hypot(step.x(), step.z()) > 6.5, "in the fountain at " + step);
    }

    @Test
    void theArrowsFarAheadStayWhereTheyAreWhileThePlayerWalks() {
        Trail trail = new Trail(ground, 0, -Colosseum.HATCHERY_LANDING);
        var before = trail.from(0, -20, 1.7, 200);
        var after = trail.from(.4, -22, 1.7, 200);
        var last = before.getLast();
        assertEquals(0, last.number());
        assertEquals(last.x(), after.getLast().x(), .1);
        assertEquals(last.z(), after.getLast().z(), .1);
        assertTrue(after.size() < before.size());
    }
}
