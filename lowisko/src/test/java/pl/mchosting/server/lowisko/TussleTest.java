package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

final class TussleTest {

    private static final Grip PLAIN = Grip.of(FightLevel.SREDNI.field);

    /** What the rods and skills of a player give late in the game. */
    private static final Grip STRONG = new Grip(FightLevel.SREDNI.field * 1.45, 0.64, 0.2);

    private static final Set<Order> ALL = EnumSet.allOf(Order.class);

    private static final Tussle.Hand STILL = Tussle.Hand.STILL;

    private static Tussle fight(int tough, Temper temper, Power power, boolean lesson, boolean chested) {
        return new Tussle(
                tough, temper, FightLevel.SREDNI, PLAIN, power, 0, false, lesson, chested, ALL, new Random(5));
    }

    private static Tussle fight(int tough, Temper temper, int seed) {
        return new Tussle(
                tough, temper, FightLevel.SREDNI, PLAIN, Power.BRAK, 0, false, false, false, ALL, new Random(seed));
    }

    private static Tussle.Hand presses(Order... keys) {
        return new Tussle.Hand(false, false, List.of(keys), false, 0);
    }

    /** The field below the fish goes up, and the one above it goes down: nobody holds it better. */
    private static Tussle.Hand holds(Tussle fight) {
        Reel reel = fight.reel();
        boolean below = reel.fish() > reel.field() + reel.width() / 2 - 1e-9;
        return new Tussle.Hand(below, false, List.of(), false, 0);
    }

    /** Holds the fish until it jerks or is tired; false if that is never. */
    private static boolean untilJerk(Tussle fight) {
        do {
            fight.tick(holds(fight));
        } while (fight.state() == Tussle.State.FIGHTING
                && fight.phase() != Tussle.Phase.JERKS
                && fight.phase() != Tussle.Phase.LANDS);
        return fight.phase() == Tussle.Phase.JERKS && fight.state() == Tussle.State.FIGHTING;
    }

    /** Does what the fight asks for, as well as anybody can. */
    private static void perfect(Tussle fight) {
        fight.tick(
                switch (fight.phase()) {
                    case OPENS, ANSWERS -> STILL;
                    case HOLDS -> holds(fight);
                    case JERKS -> answers(fight);
                    case LANDS -> fight.since() < 3 ? STILL : presses(Order.LAND);
                });
    }

    /** The right key, as soon as anybody can know it. */
    private static Tussle.Hand answers(Tussle fight) {
        return fight.stands() || fight.key() > 0 || fight.since() >= 3 ? presses(fight.order()) : STILL;
    }

    /** A fight in which the fish has jerked, everybody has seen it by now, and the angler has to answer with so many keys. */
    private static Tussle jerks(int keys) {
        for (int seed = 0; seed < 200; seed++) {
            for (int tough = 0; tough < 7; tough++) {
                Tussle fight = fight(tough, Temper.UCIEKINIER, seed);
                if (untilJerk(fight)
                        && fight.keys().size() == keys
                        && !fight.order().swings()) {
                    for (int i = 0; i < 3; i++) {
                        fight.tick(STILL);
                    }
                    return fight;
                }
            }
        }
        throw new IllegalStateException("never " + keys + " keys");
    }

    @Test
    void theSpaceBarLiftsTheFieldAndWithoutItItSinks() {
        Tussle fight = fight(0, Temper.UCIEKINIER, 1);
        while (fight.phase() == Tussle.Phase.OPENS) {
            fight.tick(STILL);
        }
        double low = fight.reel().field();
        for (int i = 0; i < 10; i++) {
            fight.tick(new Tussle.Hand(true, false, List.of(), false, 0));
        }
        double high = fight.reel().field();
        assertTrue(high > low + 0.1, low + " to " + high);
        for (int i = 0; i < 14; i++) {
            fight.tick(STILL);
        }
        assertTrue(fight.reel().field() < high - 0.05);
    }

    /** With S it sinks faster than alone. */
    @Test
    void theFieldCanBePulledDown() {
        double[] at = new double[2];
        for (int way = 0; way < 2; way++) {
            Tussle fight = fight(0, Temper.UCIEKINIER, 1);
            while (fight.phase() == Tussle.Phase.OPENS || fight.reel().field() < 0.5) {
                fight.tick(new Tussle.Hand(true, false, List.of(), false, 0));
            }
            for (int i = 0; i < 12; i++) {
                fight.tick(new Tussle.Hand(false, way == 1, List.of(), false, 0));
            }
            at[way] = fight.reel().field();
        }
        assertTrue(at[1] < at[0] - 0.05, at[0] + " alone, " + at[1] + " with the key");
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4})
    void aJerkIsAnsweredWithItsKeysOneAfterTheOther(int many) {
        Tussle fast = jerks(many);
        List<Order> keys = fast.keys();
        for (int i = 0; i < many; i++) {
            assertEquals(Tussle.Phase.JERKS, fast.phase());
            assertEquals(i, fast.key());
            fast.tick(presses(keys.get(i)));
            assertTrue(fast.hit());
        }
        assertEquals(Tussle.Phase.ANSWERS, fast.phase());
        assertEquals(Tussle.Grade.PERFECT, fast.grade());

        Tussle slow = jerks(many);
        while (slow.phase() == Tussle.Phase.JERKS) {
            slow.tick(slow.left() < 0.3 ? presses(slow.order()) : STILL);
        }
        assertEquals(Tussle.Grade.GOOD, slow.grade());

        Tussle asleep = jerks(many);
        double strength = asleep.strength();
        while (asleep.phase() == Tussle.Phase.JERKS) {
            asleep.tick(STILL);
        }
        assertEquals(Tussle.Grade.MISSED, asleep.grade());
        assertTrue(asleep.strength() > strength);
    }

    /** While the keys wait nothing else moves: nobody has to do two things at once. */
    @Test
    void theFishAndTheFieldStandStillInAJerk() {
        Tussle fight = jerks(2);
        double fish = fight.reel().fish();
        double field = fight.reel().field();
        double done = fight.reel().progress();
        while (fight.phase() == Tussle.Phase.JERKS) {
            assertEquals(fish, fight.reel().fish());
            assertEquals(field, fight.reel().field());
            assertEquals(done, fight.reel().progress());
            fight.tick(new Tussle.Hand(true, false, List.of(), false, 0));
        }
        while (fight.phase() == Tussle.Phase.ANSWERS) {
            fight.tick(STILL);
        }
        // And whoever needs a moment to find the space bar again has it.
        for (int i = 0; i < 8; i++) {
            assertEquals(fish, fight.reel().fish(), "after " + i);
            fight.tick(STILL);
        }
    }

    @Test
    void oneWrongKeyIsForgivenAndTheSecondIsNot() {
        Tussle fight = jerks(1);
        Order right = fight.order();
        for (int i = 0; i < 6; i++) {
            fight.tick(STILL);
        }
        fight.tick(presses(right.opposite()));
        assertEquals(Tussle.Phase.JERKS, fight.phase());
        assertTrue(fight.stumbled());
        fight.tick(presses(right));
        assertEquals(Tussle.Grade.GOOD, fight.grade(), "in time, but not perfect any more");

        fight = jerks(1);
        for (int i = 0; i < 6; i++) {
            fight.tick(STILL);
        }
        fight.tick(presses(right.opposite()));
        fight.tick(presses(right.opposite()));
        assertEquals(Tussle.Phase.ANSWERS, fight.phase());
        assertEquals(Tussle.Grade.MISSED, fight.grade());
    }

    /** What the fingers did before they could know anything of the jerk is no answer, and the space bar never is one. */
    @Test
    void whatWasPressedBeforeIsNoMistakeAndNoAnswer() {
        Tussle fight = fight(0, Temper.UCIEKINIER, 1);
        assertTrue(untilJerk(fight));
        Order right = fight.order();
        fight.tick(presses(right));
        assertEquals(Tussle.Phase.JERKS, fight.phase(), "that was luck");
        fight.tick(STILL);
        fight.tick(presses(right.opposite(), right.opposite(), Order.LAND));
        assertEquals(Tussle.Phase.JERKS, fight.phase());
        assertFalse(fight.stumbled());
        for (int i = 0; i < 6; i++) {
            fight.tick(presses(Order.LAND));
        }
        fight.tick(presses(right));
        assertEquals(Tussle.Grade.PERFECT, fight.grade());
    }

    // ---- the mouse

    /** A fight in which the mouse has to move so many times now, and everybody has seen it. */
    private static Tussle swings(int many) {
        for (int seed = 0; seed < 200; seed++) {
            Tussle fight = fight(many == 1 ? 1 : 5, Temper.WARIAT, seed);
            while (untilJerk(fight)) {
                if (fight.order().swings()) {
                    for (int i = 0; i < 3; i++) {
                        fight.tick(STILL);
                    }
                    assertEquals(many, fight.keys().size());
                    return fight;
                }
                while (fight.phase() == Tussle.Phase.JERKS) {
                    fight.tick(answers(fight));
                }
            }
        }
        throw new IllegalStateException("the mouse never moves");
    }

    /** Often enough that everybody gets to know it, and never together with keys. */
    @Test
    void someJerksAskForTheMouse() {
        int keys = 0;
        int mouse = 0;
        for (int seed = 0; seed < 210; seed++) {
            Tussle fight = fight(seed % 7, Temper.values()[seed % 5], seed);
            while (untilJerk(fight)) {
                boolean swings = fight.order().swings();
                assertTrue(fight.keys().stream().allMatch(one -> one.pulls() && one.swings() == swings));
                keys += swings ? 0 : 1;
                mouse += swings ? 1 : 0;
                while (fight.phase() == Tussle.Phase.JERKS) {
                    fight.tick(answers(fight));
                }
            }
        }
        double share = mouse / (double) (keys + mouse);
        assertTrue(share > 0.3 && share < 0.5, mouse + " with the mouse, " + keys + " with keys");
    }

    /** Whoever presses A when the mouse has to go to the left is told so, but has lost nothing by it. */
    @Test
    void aKeyIsNoAnswerForTheMouseAndNoMistakeEither() {
        Tussle fight = swings(1);
        for (int i = 0; i < 4; i++) {
            fight.tick(presses(fight.order().way()));
            assertTrue(fight.strayed());
            assertFalse(fight.stumbled());
        }
        fight.tick(presses(Order.LAND));
        assertFalse(fight.strayed(), "the space bar was held before");
        fight.tick(presses(fight.order()));
        assertEquals(Tussle.Grade.PERFECT, fight.grade());
    }

    /** Nobody keeps the mouse still while they press keys. */
    @Test
    void theMouseIsNoMistakeWhileKeysAreAsked() {
        Tussle fight = jerks(3);
        for (Order key : fight.keys()) {
            fight.tick(presses(Order.SWING_UP));
            fight.tick(presses(Order.SWING_LEFT));
            assertFalse(fight.strayed() || fight.stumbled());
            fight.tick(presses(key));
        }
        assertEquals(Tussle.Grade.PERFECT, fight.grade());
    }

    /** It knows only two sides, and with two moves there would be nothing left for the second one. */
    @Test
    void aFirstFightAsksForOneMoveAtMost() {
        for (Temper temper : Temper.values()) {
            for (int tough = 0; tough <= 6; tough++) {
                for (int seed = 0; seed < 40; seed++) {
                    Tussle fight = new Tussle(
                            tough,
                            temper,
                            FightLevel.SREDNI,
                            PLAIN,
                            Power.BRAK,
                            0,
                            false,
                            true,
                            false,
                            ALL,
                            new Random(seed));
                    while (fight.state() == Tussle.State.FIGHTING) {
                        perfect(fight);
                        if (fight.phase() == Tussle.Phase.JERKS && fight.order().swings()) {
                            assertEquals(1, fight.keys().size());
                        }
                    }
                }
            }
        }
    }

    /** After a move to the left the hand comes back to the right, and that is no answer to anything. */
    @Test
    void theHandMayComeBackBetweenTwoMoves() {
        Tussle fight = swings(2);
        Order first = fight.order();
        fight.tick(presses(first));
        assertEquals(1, fight.key());
        assertNotEquals(first.opposite(), fight.order(), "the hand goes there by itself");
        for (int i = 0; i < 3; i++) {
            fight.tick(presses(first.opposite()));
            assertFalse(fight.stumbled());
        }
        for (int i = 0; i < 4; i++) {
            fight.tick(STILL);
        }
        fight.tick(presses(fight.order()));
        assertEquals(Tussle.Grade.PERFECT, fight.grade());
    }

    @Test
    void theSecondWrongMoveIsAMistake() {
        Tussle fight = swings(1);
        for (int i = 0; i < 4; i++) {
            fight.tick(STILL);
        }
        Order across = across(fight.order());
        fight.tick(presses(across));
        assertTrue(fight.stumbled());
        assertEquals(Tussle.Phase.JERKS, fight.phase());
        fight.tick(presses(fight.order().opposite()));
        assertEquals(Tussle.Grade.MISSED, fight.grade());
    }

    /** A move that lies beside the one that is asked for. */
    private static Order across(Order swing) {
        return swing.x != 0 ? Order.SWING_UP : Order.SWING_LEFT;
    }

    /** The hand also comes back from a wrong move: that is one slip and not two. */
    @Test
    void aWrongMoveAndTheWayBackAreOneMistake() {
        Tussle fight = swings(1);
        for (int i = 0; i < 4; i++) {
            fight.tick(STILL);
        }
        Order across = across(fight.order());
        fight.tick(presses(across));
        assertTrue(fight.stumbled());
        for (int i = 0; i < 4; i++) {
            fight.tick(presses(i % 2 == 0 ? across : across.opposite()));
            assertFalse(fight.stumbled());
        }
        fight.tick(presses(fight.order()));
        assertEquals(Tussle.Grade.GOOD, fight.grade());
    }

    /** Somebody who waves the mouse around has missed it before long. */
    @Test
    void wavingTheMouseAroundIsNoAnswer() {
        Tussle fight = swings(1);
        Order across = across(fight.order());
        for (int i = 0; fight.phase() == Tussle.Phase.JERKS; i++) {
            fight.tick(presses(i % 2 == 0 ? across : across.opposite()));
        }
        assertEquals(Tussle.Grade.MISSED, fight.grade());
    }

    /** The mouse was already on its way when the jerk began: that is no answer, also not the first time when the time waits. */
    @Test
    void aMoveFromBeforeTeachesNothing() {
        for (int seed = 0; seed < 200; seed++) {
            Set<Order> known = EnumSet.of(Order.HOLD, Order.LEFT, Order.RIGHT);
            Tussle fight = new Tussle(
                    1,
                    Temper.WARIAT,
                    FightLevel.SREDNI,
                    PLAIN,
                    Power.BRAK,
                    0,
                    false,
                    false,
                    false,
                    known,
                    new Random(seed));
            if (untilJerk(fight) && fight.order().swings()) {
                assertTrue(fight.stands());
                Order order = fight.order();
                for (int i = 0; i < 4; i++) {
                    fight.tick(new Tussle.Hand(false, false, List.of(order), false, 4));
                    assertEquals(Tussle.Phase.JERKS, fight.phase());
                }
                for (int i = 0; i < 40; i++) {
                    fight.tick(STILL);
                }
                fight.tick(presses(order));
                assertEquals(Tussle.Grade.GOOD, fight.grade());
                return;
            }
        }
        throw new IllegalStateException("never the mouse");
    }

    /** Two keys that go down at once count one after the other. */
    @Test
    void twoFingersAreNotTooFast() {
        Tussle fight = jerks(2);
        fight.tick(presses(fight.keys().getFirst(), fight.keys().getLast()));
        assertEquals(Tussle.Phase.ANSWERS, fight.phase());
        assertEquals(Tussle.Grade.PERFECT, fight.grade());
    }

    /** Who sees everything late answers late, too: what counts is what was on their screen. */
    @Test
    void aSlowConnectionIsForgiven() {
        int last = 0;
        for (int late = 0; late <= 6; late++) {
            Tussle fight = jerks(1);
            int ticks = 0;
            while (fight.phase() == Tussle.Phase.JERKS) {
                fight.tick(new Tussle.Hand(false, false, List.of(), false, late));
                ticks++;
            }
            assertTrue(late == 0 || ticks == last + 1, late + " ticks late: " + ticks + " after " + last);
            last = ticks;
        }
    }

    /** Ten keys in a second, whatever they are, and the space bar half of the time: that is no way to fight. */
    @Test
    void whoHammersAtAllKeysWinsLittle() {
        List<Order> keys = List.of(Order.LEFT, Order.RIGHT, Order.UP, Order.DOWN);
        int[] caught = new int[7];
        for (int i = 0; i < 1400; i++) {
            Tussle fight = fight(i % 7, Temper.values()[i % 5], i);
            Random random = new Random(i);
            boolean lifts = false;
            for (int tick = 0; fight.state() == Tussle.State.FIGHTING; tick++) {
                lifts = tick % 6 == 0 ? random.nextBoolean() : lifts;
                List<Order> pressed = tick % 2 == 0 ? List.of(keys.get(random.nextInt(4))) : List.of();
                fight.tick(new Tussle.Hand(lifts, false, pressed, tick % 5 == 0, 1));
            }
            caught[i % 7] += fight.state() == Tussle.State.CAUGHT ? 1 : 0;
        }
        for (int tough = 0; tough < 7; tough++) {
            assertTrue(caught[tough] < (tough == 0 ? 90 : 60), "of 200 " + java.util.Arrays.toString(caught));
        }
    }

    @Test
    void aChestHangsOnTheOtherKeyAndCostsOnlyTime() {
        int chests = 0;
        for (int seed = 0; seed < 60; seed++) {
            Tussle fight = new Tussle(
                    3,
                    Temper.UCIEKINIER,
                    FightLevel.SREDNI,
                    PLAIN,
                    Power.BRAK,
                    0,
                    false,
                    false,
                    true,
                    ALL,
                    new Random(seed));
            while (untilJerk(fight)) {
                if (!fight.chest()) {
                    assertFalse(fight.won());
                    while (fight.phase() == Tussle.Phase.JERKS) {
                        fight.tick(answers(fight));
                    }
                    assertFalse(fight.took());
                    continue;
                }
                chests++;
                assertEquals(1, fight.keys().size(), "one key for the fish and one for the chest");
                double strength = fight.strength();
                int pays = fight.pays();
                for (int i = 0; i < 3; i++) {
                    fight.tick(STILL);
                }
                fight.tick(presses(fight.order().opposite()));
                assertTrue(fight.won());
                assertTrue(fight.took());
                assertEquals(pays, fight.pays());
                assertTrue(fight.strength() >= strength);
                fight.tick(STILL);
                assertFalse(fight.won(), "it is told once");
                while (untilJerk(fight)) {
                    assertFalse(fight.chest(), "there is only one");
                    while (fight.phase() == Tussle.Phase.JERKS) {
                        fight.tick(answers(fight));
                    }
                }
                break;
            }
        }
        assertTrue(chests > 35, chests + " chests in 60 fights");
    }

    // ---- the last pull

    private static Tussle tired() {
        Tussle fight = fight(0, Temper.UCIEKINIER, 2);
        while (fight.phase() != Tussle.Phase.LANDS) {
            assertEquals(Tussle.State.FIGHTING, fight.state());
            perfect(fight);
        }
        return fight;
    }

    @Test
    void aTiredFishIsPulledOutWithTheSpaceBar() {
        Tussle fight = tired();
        fight.tick(STILL);
        assertEquals(Tussle.State.FIGHTING, fight.state());
        fight.tick(presses(Order.LAND));
        assertEquals(Tussle.State.CAUGHT, fight.state());

        fight = tired();
        fight.tick(presses(Order.UP));
        assertEquals(Tussle.State.CAUGHT, fight.state(), "with W, too");

        fight = tired();
        fight.tick(new Tussle.Hand(false, false, List.of(), true, 0));
        assertEquals(Tussle.State.CAUGHT, fight.state(), "and with the right button");
    }

    /** Whoever never lets go of the space bar gets it a little later, and whoever does nothing later still. */
    @Test
    void theLastPullComesByItselfInTheEnd() {
        int[] ticks = new int[2];
        for (int way = 0; way < 2; way++) {
            Tussle fight = tired();
            while (fight.state() == Tussle.State.FIGHTING) {
                fight.tick(new Tussle.Hand(way == 0, false, List.of(), false, 0));
                ticks[way]++;
            }
            assertEquals(Tussle.State.CAUGHT, fight.state());
        }
        assertTrue(ticks[0] > 5 && ticks[0] < 20, ticks[0] + " with the key down");
        assertTrue(ticks[1] > ticks[0] && ticks[1] < 60, ticks[1] + " without any key");
    }

    // ---- the first fight

    /** Whoever has never fought like this may slip a lot and only needs longer. */
    @Test
    void theFirstFightForgivesALot() {
        Tussle fight = fight(3, Temper.WARIAT, Power.BRAK, true, true);
        for (int i = 0; i < Tussle.PATIENCE / 2; i++) {
            fight.tick(STILL);
            assertFalse(fight.chest());
        }
        assertEquals(Tussle.State.FIGHTING, fight.state());
        assertEquals(100, fight.pays());
        assertEquals(Tussle.State.CAUGHT, new TussleSim(TussleSim.CLUMSY, new Random(1)).fight(fight));
    }

    /** The first better fish of a player is a rare one or a little more; hardly anybody loses it who tries. */
    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3})
    void aClumsyBeginnerCatchesTheirFirstFish(int tough) {
        int caught = 0;
        for (int i = 0; i < 1000; i++) {
            Tussle fight = first(tough, i, Temper.values()[i % 5], EnumSet.noneOf(Order.class));
            caught += new TussleSim(TussleSim.CLUMSY, new Random(i)).fight(fight) == Tussle.State.CAUGHT ? 1 : 0;
        }
        assertTrue(caught >= 990, caught + " of 1000");
    }

    /** Nobody stands in a fight for ever who has gone to make tea. */
    @Test
    void aFirstFightWithoutAnAnglerIsLostWithinAMinute() {
        for (int seed = 0; seed < 20; seed++) {
            Tussle fight = first(0, seed, Temper.values()[seed % 5], EnumSet.noneOf(Order.class));
            int ticks = 0;
            while (fight.tick(STILL) == Tussle.State.FIGHTING) {
                ticks++;
            }
            assertEquals(Tussle.State.LOST, fight.state());
            assertTrue(ticks > Tussle.WAITS && ticks < 1200, ticks + " ticks");
        }
    }

    /** Whoever only looks for a while and then does what the picture shows still catches their first fish. */
    @ParameterizedTest
    @ValueSource(ints = {0, 3, 6})
    void aLongLookIsNotTheEndOfAFirstFight(int tough) {
        for (int seed = 0; seed < 60; seed++) {
            Tussle fight = first(tough, seed, Temper.values()[seed % 5], EnumSet.of(Order.HOLD));
            Coach coach = new Coach();
            boolean lifts = false;
            int looks = 0;
            for (int tick = 0; fight.state() == Tussle.State.FIGHTING; tick++) {
                boolean waits =
                        fight.stands() || fight.sleeps() || !fight.reel().begun();
                List<Order> pressed = List.of();
                switch (fight.phase()) {
                    case HOLDS -> {
                        Gestures.Kind kind = coach.says(fight.reel(), waits, lifts, tick);
                        lifts = kind != Gestures.Kind.RELEASE && kind != Gestures.Kind.RELEASED;
                    }
                    case JERKS -> {
                        lifts = false;
                        pressed = ++looks <= 300 ? List.of() : answers(fight).pressed();
                    }
                    case LANDS -> pressed = fight.since() < 3 ? List.of() : List.of(Order.LAND);
                    default -> lifts = false;
                }
                fight.tick(new Tussle.Hand(lifts, false, pressed, false, 0));
            }
            assertEquals(Tussle.State.CAUGHT, fight.state(), "seed " + seed);
        }
    }

    /** A careful hand that has not found out yet how quick it has to be is there, and the fight goes on waiting for it. */
    @Test
    void aSlowMouseIsSomebodyToWaitFor() {
        Tussle fight = first(0, 5, Temper.values()[0], EnumSet.of(Order.HOLD, Order.LEFT, Order.RIGHT));
        while (fight.phase() != Tussle.Phase.JERKS || !fight.order().swings()) {
            perfect(fight);
        }
        double strength = fight.strength();
        for (int i = 0; i < Tussle.PATIENCE * 2; i++) {
            fight.tick(new Tussle.Hand(false, false, List.of(), false, 0, i % 60 < 40));
            assertTrue(fight.stands(), "after " + i + " ticks");
        }
        assertEquals(strength, fight.strength());
        fight.tick(presses(fight.order()));
        assertEquals(Tussle.Grade.GOOD, fight.grade());
    }

    /** But whoever only plays with the mouse does not hold a fish. */
    @Test
    void theMouseAloneDoesNotKeepAFirstFightGoing() {
        Tussle fight = first(0, 5, Temper.values()[0], EnumSet.noneOf(Order.class));
        int ticks = 0;
        while (fight.tick(new Tussle.Hand(false, false, List.of(), false, 0, true)) == Tussle.State.FIGHTING) {
            assertTrue(++ticks < 1200);
        }
        assertEquals(Tussle.State.LOST, fight.state());
    }

    /** Somebody goes the wrong way the first time: they hear of it, and nothing else happens. */
    @Test
    void theWrongWayIsToldWhileTheFightWaits() {
        Tussle fight = first(0, 5, Temper.values()[0], EnumSet.of(Order.HOLD, Order.LEFT, Order.RIGHT));
        while (fight.phase() != Tussle.Phase.JERKS || !fight.order().swings()) {
            perfect(fight);
        }
        fight.tick(STILL);
        fight.tick(STILL);
        fight.tick(STILL);
        fight.tick(presses(fight.order().opposite()));
        assertTrue(fight.astray() && fight.stands() && !fight.stumbled());
        fight.tick(STILL);
        assertFalse(fight.astray());
    }

    /** The first fight of a player who knows only these orders. */
    private static Tussle first(int tough, int seed, Temper temper, Set<Order> known) {
        return new Tussle(
                tough, temper, FightLevel.SREDNI, PLAIN, Power.BRAK, 0, false, true, false, known, new Random(seed));
    }

    /** Nothing moves before the space bar was found, whatever else is pressed on the way. */
    @Test
    void theFirstFishWaitsForTheSpaceBar() {
        Tussle fight = first(0, 1, Temper.UCIEKINIER, EnumSet.noneOf(Order.class));
        while (fight.phase() == Tussle.Phase.OPENS) {
            fight.tick(STILL);
        }
        double fish = fight.reel().fish();
        for (int i = 0; i < 600; i++) {
            assertTrue(fight.stands());
            fight.tick(i % 40 == 0 ? presses(Order.LEFT) : STILL);
            assertEquals(fish, fight.reel().fish());
        }
        fight.tick(new Tussle.Hand(true, false, List.of(Order.LAND), false, 0));
        assertFalse(fight.stands());
    }

    /** First the field, and nothing else until it works: only then the fish jerks for the first time. */
    @Test
    void oneThingAfterTheOther() {
        for (int seed = 0; seed < 40; seed++) {
            Tussle fight = first(0, seed, Temper.values()[seed % 5], EnumSet.noneOf(Order.class));
            int held = 0;
            while (fight.phase() == Tussle.Phase.OPENS || fight.phase() == Tussle.Phase.HOLDS) {
                fight.tick(holds(fight));
                held += fight.reel().inside() && fight.reel().begun() ? 1 : 0;
            }
            assertTrue(held >= 50, held + " ticks in the field");
            assertTrue(fight.reel().progress() > 0.5);
            if (fight.phase() == Tussle.Phase.JERKS) {
                assertEquals(1, fight.keys().size());
                assertTrue(fight.stands());
                assertTrue(fight.order().x != 0, "first the sides");
            }
        }
    }

    @ParameterizedTest
    @EnumSource(
            value = Order.class,
            names = {"HOLD", "LAND"},
            mode = EnumSource.Mode.EXCLUDE)
    void whatIsNewWaitsForTheHandAndComesAlone(Order order) {
        Set<Order> known = EnumSet.complementOf(EnumSet.of(order));
        int seen = 0;
        for (int seed = 0; seed < 60; seed++) {
            Tussle fight = new Tussle(
                    5,
                    Temper.values()[seed % 5],
                    FightLevel.SREDNI,
                    PLAIN,
                    Power.BRAK,
                    0,
                    false,
                    false,
                    false,
                    known,
                    new Random(seed));
            while (untilJerk(fight)) {
                if (!fight.keys().contains(order)) {
                    assertFalse(fight.stands());
                    while (fight.phase() == Tussle.Phase.JERKS) {
                        fight.tick(answers(fight));
                    }
                    continue;
                }
                seen++;
                assertEquals(List.of(order), fight.keys());
                double strength = fight.strength();
                for (int tick = 0; tick < 600; tick++) {
                    assertTrue(fight.stands());
                    fight.tick(tick % 40 == 0 ? presses(order.opposite()) : STILL);
                    assertEquals(Tussle.Phase.JERKS, fight.phase(), "after " + tick + " ticks");
                }
                assertEquals(strength, fight.strength(), "nothing is lost by looking for the way");
                fight.tick(presses(order));
                assertNotEquals(Tussle.Grade.MISSED, fight.grade());
                assertFalse(fight.stands());
                break;
            }
        }
        assertTrue(seen > 10, seen + " times " + order);
    }

    @Test
    void whatWasFollowedOnceDoesNotWaitAgain() {
        for (int seed = 0; seed < 40; seed++) {
            Tussle fight = first(3, seed, Temper.WARIAT, EnumSet.noneOf(Order.class));
            Set<Order> known = EnumSet.noneOf(Order.class);
            Tussle.Phase before = fight.phase();
            while (fight.state() == Tussle.State.FIGHTING) {
                if (fight.phase() != before && fight.phase() != Tussle.Phase.ANSWERS) {
                    assertEquals(!known.contains(fight.order()), fight.stands(), fight.phase() + " " + fight.order());
                }
                before = fight.phase();
                if (fight.phase() != Tussle.Phase.OPENS) {
                    known.add(fight.order());
                }
                perfect(fight);
            }
            assertEquals(Tussle.State.CAUGHT, fight.state());
        }
    }

    // ---- what rods do

    @Test
    void obsidianHoldsOnceMore() {
        int plain = asleep(Power.BRAK);
        int obsidian = asleep(Power.OBSYDIAN);
        assertTrue(obsidian > plain + 40, plain + " ticks and with obsidian " + obsidian);
    }

    /** For how long somebody who sleeps still has the fish. */
    private static int asleep(Power power) {
        Tussle fight = fight(0, Temper.UCIEKINIER, power, false, false);
        int ticks = 0;
        while (fight.tick(STILL) == Tussle.State.FIGHTING) {
            ticks++;
        }
        assertEquals(Tussle.State.LOST, fight.state());
        return ticks;
    }

    /** A better rod does not only make the field wider: there is more time for the keys, too. */
    @Test
    void lightAndAWideFieldLeaveMoreTime() {
        assertTrue(time(PLAIN, Power.SWIATLO, 0) > time(PLAIN, Power.BRAK, 0) + 5);
        assertTrue(time(STRONG, Power.BRAK, 0) > time(PLAIN, Power.BRAK, 0) + 3);
        assertTrue(time(PLAIN, Power.BRAK, 30) < time(PLAIN, Power.BRAK, 0) - 3);
    }

    /** Ticks until a jerk with one key is missed. */
    private static int time(Grip grip, Power power, int lacks) {
        for (int seed = 0; seed < 100; seed++) {
            Tussle fight = new Tussle(
                    0,
                    Temper.UCIEKINIER,
                    FightLevel.SREDNI,
                    grip,
                    power,
                    lacks,
                    false,
                    false,
                    false,
                    ALL,
                    new Random(seed));
            if (untilJerk(fight)) {
                int ticks = 0;
                while (fight.phase() == Tussle.Phase.JERKS) {
                    fight.tick(STILL);
                    ticks++;
                }
                return ticks;
            }
        }
        throw new IllegalStateException("it never jerks");
    }

    /** The hard pull of the tree of skills takes a piece of the way at once, and only once. */
    @Test
    void theHardPullComesWithTheRightButton() {
        Tussle fight = new Tussle(
                0,
                Temper.UCIEKINIER,
                FightLevel.SREDNI,
                STRONG,
                Power.BRAK,
                0,
                false,
                false,
                false,
                ALL,
                new Random(1));
        while (fight.phase() == Tussle.Phase.OPENS
                || !fight.reel().begun()
                || !fight.reel().inside()) {
            fight.tick(new Tussle.Hand(true, false, List.of(), false, 0));
        }
        assertTrue(fight.yankable());
        double before = fight.reel().progress();
        fight.tick(new Tussle.Hand(true, false, List.of(), true, 0));
        assertTrue(fight.pulled());
        assertTrue(fight.reel().progress() > before + 0.15);
        assertFalse(fight.yankable());
        fight.tick(new Tussle.Hand(true, false, List.of(), true, 0));
        assertFalse(fight.pulled());
    }

    // ---- how it feels as a whole

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3, 4, 5, 6})
    void whoDoesEverythingPerfectlyGetsTheTop(int tough) {
        for (Temper temper : Temper.values()) {
            for (int seed = 0; seed < 20; seed++) {
                Tussle fight = fight(tough, temper, seed);
                Order last = null;
                while (fight.state() == Tussle.State.FIGHTING) {
                    if (fight.phase() == Tussle.Phase.JERKS && fight.rests() == 0) {
                        assertNotEquals(last, fight.order(), "never the same twice");
                        last = fight.order();
                    }
                    perfect(fight);
                }
                assertEquals(Tussle.State.CAUGHT, fight.state());
                assertEquals(Tussle.TOP, fight.pays(), temper + " " + tough + " " + seed);
                assertTrue(fight.perfect(), temper + " " + tough + " " + seed);
            }
        }
    }

    /** Simulated players: how often they win, how long it takes and what it brings. The rarest fish need a good rod. */
    @Test
    void aFightIsShortFairAndWorthIt() {
        for (int tough = 0; tough < 7; tough++) {
            Grip grip = tough < 4 ? PLAIN : STRONG;
            Told usual = told(TussleSim.USUAL, grip, tough, 0);
            assertTrue(usual.caught > 0.97, "usual " + tough + " " + usual);
            assertTrue(usual.seconds > 8 && usual.seconds < 22, "usual " + tough + " " + usual);
            assertTrue(usual.pays > 150 && usual.pays < 195, "usual " + tough + " " + usual);
            Told clumsy = told(TussleSim.CLUMSY, grip, tough, 0);
            assertTrue(clumsy.caught > 0.5, "clumsy " + tough + " " + clumsy);
            assertTrue(clumsy.seconds < 36, "clumsy " + tough + " " + clumsy);
            assertTrue(clumsy.pays < usual.pays, "clumsy " + tough + " " + clumsy);
            Told skilled = told(TussleSim.SKILLED, grip, tough, 0);
            assertTrue(skilled.caught > 0.99 && skilled.pays > usual.pays, "skilled " + tough + " " + skilled);
        }
    }

    @Test
    void aBetterRodHelpsTheClumsy() {
        for (int tough = 0; tough < 7; tough++) {
            Told plain = told(TussleSim.CLUMSY, PLAIN, tough, 0);
            Told strong = told(TussleSim.CLUMSY, STRONG, tough, 0);
            assertTrue(strong.caught >= plain.caught, tough + ": " + strong + " after " + plain);
            // Who loses nearly everything is ready sooner, too.
            assertTrue(plain.caught < 0.5 || strong.seconds < plain.seconds - 1, tough + ": " + strong + " " + plain);
        }
    }

    /** Whoever is too weak for a fish hardly holds it, and the more they lack the less. */
    @Test
    void whoIsTooWeakLosesTheFish() {
        for (int tough = 0; tough < 7; tough++) {
            double before = 1.001;
            for (int lacks : new int[] {0, 15, 30, 45, 60, 80}) {
                Told told = told(TussleSim.USUAL, PLAIN, tough, lacks);
                assertTrue(told.caught <= before + 0.03, tough + " lacks " + lacks + ": " + told + " after " + before);
                before = told.caught;
            }
            assertTrue(before < 0.15, tough + " lacks 80: " + before);
        }
    }

    /** And from some number of missing points on nobody wins, not even who reads every turn of its head. */
    @Test
    void withFarTooLittleStrengthNotEvenTheBestPlayerWins() {
        for (int tough = 0; tough < 7; tough++) {
            assertTrue(told(TussleSim.MASTER, PLAIN, tough, 0).caught > 0.97, tough + " with enough");
            for (int lacks : new int[] {Tussle.HOPELESS, 40, 65}) {
                Told told = told(TussleSim.MASTER, PLAIN, tough, lacks);
                assertEquals(0, told.caught, tough + " lacks " + lacks);
                assertTrue(told.seconds < 40, tough + " lacks " + lacks + " and goes on for " + told.seconds + " s");
            }
        }
    }

    private record Told(double caught, double seconds, double pays) {}

    private static Told told(TussleSim.Hands hands, Grip grip, int tough, int lacks) {
        Random random = new Random(7);
        int fights = 1000;
        int caught = 0;
        long ticks = 0;
        long pays = 0;
        for (int i = 0; i < fights; i++) {
            Temper temper = Temper.values()[i % Temper.values().length];
            Tussle fight = new Tussle(
                    tough, temper, FightLevel.SREDNI, grip, Power.BRAK, lacks, i % 3 == 0, false, false, ALL, random);
            TussleSim sim = new TussleSim(hands, random);
            if (sim.fight(fight) == Tussle.State.CAUGHT) {
                caught++;
                pays += fight.pays();
            }
            ticks += sim.ticks;
        }
        return new Told(caught / (double) fights, ticks / 20.0 / fights, pays / (double) Math.max(1, caught));
    }

    /** A better hook-up is worth the first step. */
    @Test
    void aQuickHookBeginsOnTheFirstStep() {
        Tussle quick = new Tussle(
                0, Temper.NUREK, FightLevel.SREDNI, PLAIN, Power.BRAK, 0, true, false, false, ALL, new Random(1));
        assertEquals(Tussle.LADDER[1], quick.pays());
    }

    @ParameterizedTest
    @EnumSource(Species.class)
    void everyFishHasACharacter(Species species) {
        Temper temper = Temper.of(species);
        assertFalse(temper.words.isBlank());
        int all = 0;
        for (Order order : Order.values()) {
            all += temper.likes(order);
        }
        assertTrue(all > 0);
        assertEquals(0, temper.likes(Order.HOLD) + temper.likes(Order.LAND));
    }

    /** All characters are there, and none of them is nearly everywhere. */
    @Test
    void theCharactersAreMixed() {
        int fought = 0;
        int[] count = new int[Temper.values().length];
        for (Species species : Species.values()) {
            if (Tussle.fights(species.rarity)) {
                fought++;
                count[Temper.of(species).ordinal()]++;
            }
        }
        for (Temper temper : Temper.values()) {
            int share = 100 * count[temper.ordinal()] / fought;
            assertTrue(share >= 10 && share <= 40, temper + " has " + share + "%");
        }
    }
}
