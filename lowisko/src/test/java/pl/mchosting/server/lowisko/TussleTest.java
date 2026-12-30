package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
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

    private static final Tussle.Hand STILL = Tussle.Hand.STILL;
    private static final Tussle.Hand HELD = new Tussle.Hand(0, 0, true, false, false, 0);
    private static final Tussle.Hand STRUCK = new Tussle.Hand(0, 0, false, true, false, 0);
    private static final Tussle.Hand REELED = new Tussle.Hand(0, 0, false, false, true, 0);

    private static Tussle fight(int tough, Temper temper, Power power, boolean lesson, boolean chested) {
        return new Tussle(tough, temper, FightLevel.SREDNI, PLAIN, power, false, lesson, chested, new Random(5));
    }

    private static Tussle.Hand swing(Order order, int way) {
        return new Tussle.Hand(order.x * way * 20, order.y * way * 20, false, false, false, 0);
    }

    /** Goes on with idle hands until the next order. */
    private static void next(Tussle fight) {
        do {
            fight.tick(STILL);
        } while (fight.state() == Tussle.State.FIGHTING && fight.phase() != Tussle.Phase.ASKS);
    }

    /** Follows the order that waits, as well as anybody can. */
    private static void perfect(Tussle fight) {
        switch (fight.order()) {
            case LEFT, RIGHT, UP, DOWN -> fight.tick(swing(fight.order(), 1));
            case HOLD -> {
                while (fight.gauge() < Tussle.GOLD + 0.03) {
                    fight.tick(HELD);
                }
                fight.tick(STILL);
            }
            case STRIKE -> {
                while (fight.phase() == Tussle.Phase.ASKS) {
                    // The hand comes in the tick in which the ring is closed.
                    fight.tick(fight.ring() * (fight.beat() == 0 ? Tussle.RING : Tussle.BEAT) <= 1.01 ? STRUCK : STILL);
                }
            }
            case REEL -> {
                while (fight.phase() == Tussle.Phase.ASKS) {
                    fight.tick(REELED);
                }
            }
        }
    }

    /** Lets the next orders go by until one of a kind comes, following all others. */
    private static Tussle until(Order wanted, Temper temper) {
        for (int seed = 0; seed < 200; seed++) {
            Tussle fight =
                    new Tussle(2, temper, FightLevel.SREDNI, PLAIN, Power.BRAK, false, false, false, new Random(seed));
            next(fight);
            for (int i = 0; i < 3 && fight.state() == Tussle.State.FIGHTING; i++) {
                if (fight.order() == wanted && !fight.last()) {
                    return fight;
                }
                perfect(fight);
                next(fight);
            }
        }
        throw new IllegalStateException("never " + wanted);
    }

    @ParameterizedTest
    @EnumSource(
            value = Order.class,
            names = {"LEFT", "RIGHT", "UP", "DOWN"})
    void aSwingIsPerfectAtOnceGoodLaterAndMissedTooLate(Order order) {
        Tussle fast = until(order, Temper.WARIAT);
        fast.tick(swing(order, 1));
        assertEquals(Tussle.Grade.PERFECT, fast.grade());

        Tussle slow = until(order, Temper.WARIAT);
        for (int i = 0; i < 18; i++) {
            slow.tick(STILL);
        }
        slow.tick(swing(order, 1));
        assertEquals(Tussle.Phase.ANSWERS, slow.phase());
        assertEquals(Tussle.Grade.GOOD, slow.grade());

        Tussle asleep = until(order, Temper.WARIAT);
        int lives = asleep.lives();
        for (int i = 0; i < 60 && asleep.phase() == Tussle.Phase.ASKS; i++) {
            asleep.tick(STILL);
        }
        assertEquals(Tussle.Grade.MISSED, asleep.grade());
        assertEquals(lives - 1, asleep.lives());
    }

    /** What the hand did before the sign was there is no answer, and one wrong swing is forgiven. */
    @Test
    void theFirstWrongSwingIsForgivenAndTheSecondIsNot() {
        Tussle fight = until(Order.LEFT, Temper.UCIEKINIER);
        for (int i = 0; i < 6; i++) {
            fight.tick(STILL);
        }
        fight.tick(swing(Order.RIGHT, 1));
        assertEquals(Tussle.Phase.ASKS, fight.phase());
        fight.tick(swing(Order.LEFT, 1));
        assertEquals(Tussle.Grade.GOOD, fight.grade(), "in time, but not perfect any more");

        fight = until(Order.LEFT, Temper.UCIEKINIER);
        for (int i = 0; i < 6; i++) {
            fight.tick(STILL);
        }
        fight.tick(swing(Order.RIGHT, 1));
        fight.tick(swing(Order.RIGHT, 1));
        assertEquals(Tussle.Phase.ASKS, fight.phase(), "a long swing is one mistake, not two");
        fight.tick(STILL);
        fight.tick(swing(Order.RIGHT, 1));
        assertEquals(Tussle.Grade.MISSED, fight.grade());
    }

    /** Circles with the mouse and clicks at everything are no way to fight. */
    @Test
    void whoDoesEverythingAtOnceWinsAlmostNothing() {
        int caught = 0;
        for (int i = 0; i < 500; i++) {
            Tussle fight = new Tussle(
                    2,
                    Temper.values()[i % 5],
                    FightLevel.SREDNI,
                    PLAIN,
                    Power.BRAK,
                    false,
                    false,
                    false,
                    new Random(i));
            for (int tick = i % 97; fight.state() == Tussle.State.FIGHTING; tick++) {
                double angle = tick * Math.PI / 8;
                fight.tick(new Tussle.Hand(
                        12 * Math.cos(angle), 12 * Math.sin(angle), tick % 24 < 22, tick % 11 == 0, tick % 3 == 0, 1));
            }
            caught += fight.state() == Tussle.State.CAUGHT ? 1 : 0;
            assertEquals(100, fight.pays());
        }
        assertTrue(caught < 50, caught + " of 500");
    }

    /** A child clicks as soon as the sign is there; the ring still comes. */
    @Test
    void oneNervousClickBeforeTheRingIsForgiven() {
        Tussle fight = until(Order.STRIKE, Temper.WARIAT);
        while (fight.since() < Tussle.RING - 9) {
            fight.tick(STILL);
        }
        fight.tick(STRUCK);
        assertEquals(Tussle.Phase.ASKS, fight.phase());
        fight.tick(STRUCK);
        assertEquals(Tussle.Grade.MISSED, fight.grade(), "but not a second one");
    }

    @Test
    void theLineIsLetGoInTheGoldenField() {
        Tussle golden = until(Order.HOLD, Temper.SILACZ);
        hold(golden, (Tussle.GOLD + golden.golden()) / 2);
        assertEquals(Tussle.Grade.PERFECT, golden.grade());

        Tussle early = until(Order.HOLD, Temper.SILACZ);
        hold(early, (Tussle.STRONG + Tussle.GOLD) / 2);
        assertEquals(Tussle.Grade.GOOD, early.grade());

        Tussle nervous = until(Order.HOLD, Temper.SILACZ);
        hold(nervous, Tussle.STRONG / 2);
        assertEquals(Tussle.Phase.ASKS, nervous.phase(), "much too early costs only time");
        hold(nervous, (Tussle.GOLD + nervous.golden()) / 2);
        assertEquals(Tussle.Grade.GOOD, nervous.grade());

        Tussle greedy = until(Order.HOLD, Temper.SILACZ);
        for (int i = 0; i < Tussle.FULL + 5 && greedy.phase() == Tussle.Phase.ASKS; i++) {
            greedy.tick(HELD);
        }
        assertEquals(Tussle.Grade.MISSED, greedy.grade());
    }

    private static void hold(Tussle fight, double much) {
        while (fight.gauge() < much) {
            fight.tick(HELD);
        }
        fight.tick(STILL);
    }

    /** Who sees everything late lets go late too: what counts is what was on their screen. */
    @Test
    void aSlowConnectionIsForgiven() {
        for (int late = 1; late <= 6; late++) {
            Tussle fight = until(Order.HOLD, Temper.SILACZ);
            while (fight.gauge() < (Tussle.GOLD + fight.golden()) / 2 + late / (double) Tussle.FULL - 1e-9
                    && fight.gauge() < 1) {
                fight.tick(new Tussle.Hand(0, 0, true, false, false, late));
            }
            fight.tick(new Tussle.Hand(0, 0, false, false, false, late));
            assertEquals(Tussle.Grade.PERFECT, fight.grade(), late + " ticks late");
        }
    }

    @Test
    void aStrikeCountsWhenTheRingCloses() {
        Tussle fight = until(Order.STRIKE, Temper.WARIAT);
        fight.tick(STRUCK);
        assertEquals(0, fight.beat(), "long before the ring is there a click does nothing");
        perfect(fight);
        assertEquals(Tussle.Grade.PERFECT, fight.grade());

        fight = until(Order.STRIKE, Temper.WARIAT);
        for (int i = 0; i < Tussle.RING + 20 && fight.phase() == Tussle.Phase.ASKS; i++) {
            fight.tick(STILL);
        }
        assertEquals(Tussle.Grade.MISSED, fight.grade());
    }

    /** The game of a player tells of a click in the air at most every ten ticks. */
    @Test
    void theRingsAreFartherApartThanTheGameCountsClicks() {
        assertTrue(Tussle.BEAT > 10 && Tussle.RING > 10);
    }

    @Test
    void aTiredFishIsReeledInByClicksOrByHoldingTheButton() {
        Tussle clicks = until(Order.REEL, Temper.UCIEKINIER);
        perfect(clicks);
        assertEquals(Tussle.Grade.PERFECT, clicks.grade());

        // A button that is held is heard every four ticks.
        Tussle holds = until(Order.REEL, Temper.UCIEKINIER);
        for (int i = 0; holds.phase() == Tussle.Phase.ASKS; i++) {
            holds.tick(i % 4 == 0 ? REELED : STILL);
        }
        assertEquals(Tussle.Grade.GOOD, holds.grade());

        Tussle lazy = until(Order.REEL, Temper.UCIEKINIER);
        while (lazy.phase() == Tussle.Phase.ASKS) {
            lazy.tick(STILL);
        }
        assertEquals(Tussle.Grade.MISSED, lazy.grade());
    }

    @Test
    void aChestHangsOnTheOtherSideAndCostsOnlyTime() {
        int chests = 0;
        for (int seed = 0; seed < 40; seed++) {
            Tussle fight = new Tussle(
                    1, Temper.UCIEKINIER, FightLevel.SREDNI, PLAIN, Power.BRAK, false, false, true, new Random(seed));
            next(fight);
            while (fight.state() == Tussle.State.FIGHTING) {
                if (!fight.chest()) {
                    perfect(fight);
                    assertFalse(fight.won());
                    next(fight);
                    continue;
                }
                chests++;
                double strength = fight.strength();
                int lives = fight.lives();
                int pays = fight.pays();
                fight.tick(swing(fight.order(), -1));
                assertTrue(fight.won());
                assertEquals(lives, fight.lives());
                assertEquals(pays, fight.pays());
                assertTrue(fight.strength() >= strength);
                fight.tick(STILL);
                assertFalse(fight.won(), "it is told once");
                next(fight);
                assertFalse(fight.chest(), "there is only one");
            }
        }
        assertTrue(chests > 20, chests + " chests in 40 fights");
    }

    @Test
    void theLineTearsAfterTheLastMiss() {
        Tussle fight = fight(0, Temper.UCIEKINIER, Power.BRAK, false, false);
        int lives = fight.most();
        for (int i = 0; i < lives; i++) {
            assertEquals(Tussle.State.FIGHTING, fight.state(), "after " + i);
            next(fight);
            while (fight.phase() == Tussle.Phase.ASKS && fight.state() == Tussle.State.FIGHTING) {
                fight.tick(STILL);
            }
        }
        assertEquals(Tussle.State.LOST, fight.state());
    }

    /** Whoever has never fought like this may miss a lot and only needs longer. */
    @Test
    void theFirstFightForgivesALot() {
        Tussle fight = fight(3, Temper.WARIAT, Power.BRAK, true, true);
        for (int missed = 0; missed < Tussle.PATIENCE / 2; missed++) {
            next(fight);
            while (fight.phase() == Tussle.Phase.ASKS) {
                assertFalse(fight.chest());
                fight.tick(STILL);
            }
        }
        assertEquals(Tussle.State.FIGHTING, fight.state());
        assertEquals(100, fight.pays());
        TussleSim hands = new TussleSim(TussleSim.CLUMSY, new Random(1));
        assertEquals(Tussle.State.CAUGHT, hands.fight(fight));
    }

    /** The first better fish of a player is a rare one or a little more; hardly anybody loses it who tries. */
    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3})
    void aClumsyBeginnerCatchesTheirFirstFish(int tough) {
        int caught = 0;
        for (int i = 0; i < 1000; i++) {
            Random random = new Random(i);
            Temper temper = Temper.values()[i % Temper.values().length];
            Tussle fight = new Tussle(tough, temper, FightLevel.SREDNI, PLAIN, Power.BRAK, false, true, false, random);
            caught += new TussleSim(TussleSim.CLUMSY, random).fight(fight) == Tussle.State.CAUGHT ? 1 : 0;
        }
        assertTrue(caught >= 990, caught + " of 1000");
    }

    /** Nobody stands in a fight for ever who has gone to make tea. */
    @Test
    void aFirstFightWithoutAnAnglerIsLostWithinAMinute() {
        Tussle fight = fight(0, Temper.UCIEKINIER, Power.BRAK, true, false);
        int ticks = 0;
        while (fight.tick(STILL) == Tussle.State.FIGHTING) {
            ticks++;
        }
        assertEquals(Tussle.State.LOST, fight.state());
        assertTrue(ticks > 400 && ticks < 1200, ticks + " ticks");
    }

    // ---- somebody who has never followed an order

    /** The first fight of a player who knows only these orders. */
    private static Tussle first(int tough, int seed, Temper temper, Set<Order> known) {
        return new Tussle(
                tough, temper, FightLevel.SREDNI, PLAIN, Power.BRAK, false, true, false, known, new Random(seed));
    }

    /** Whatever a hand does that looks for the way; it never follows the order. */
    private static Tussle.Hand looks(Order order, int tick) {
        if (order.swings()) {
            return tick % 3 == 0 ? STILL : swing(order.opposite(), 1);
        }
        return tick % 40 == 0 ? new Tussle.Hand(4, 0, false, false, false, 0) : STILL;
    }

    @ParameterizedTest
    @EnumSource(Order.class)
    void anOrderThatIsNewWaitsForTheHand(Order order) {
        boolean seen = false;
        for (int seed = 0; seed < 60 && !seen; seed++) {
            for (Temper temper : Temper.values()) {
                Tussle fight = first(3, seed, temper, EnumSet.noneOf(Order.class));
                next(fight);
                while (fight.state() == Tussle.State.FIGHTING && fight.order() != order) {
                    perfect(fight);
                    next(fight);
                }
                if (fight.state() != Tussle.State.FIGHTING) {
                    continue;
                }
                seen = true;
                assertTrue(fight.stands());
                double strength = fight.strength();
                for (int tick = 0; tick < 600; tick++) {
                    fight.tick(looks(order, tick));
                    assertEquals(Tussle.Phase.ASKS, fight.phase(), "after " + tick + " ticks");
                }
                assertEquals(strength, fight.strength(), "nothing is lost by looking for the way");
                assertTrue(fight.stands());
                perfect(fight);
                assertNotEquals(Tussle.Grade.MISSED, fight.grade());
                assertFalse(fight.stands());
                break;
            }
        }
        assertTrue(seen, "never " + order);
    }

    @Test
    void whatWasFollowedOnceDoesNotWaitAgain() {
        for (int seed = 0; seed < 40; seed++) {
            Tussle fight = first(0, seed, Temper.WARIAT, EnumSet.noneOf(Order.class));
            Set<Order> known = EnumSet.noneOf(Order.class);
            next(fight);
            while (fight.state() == Tussle.State.FIGHTING) {
                assertEquals(!known.contains(fight.order()), fight.stands());
                known.add(fight.order());
                perfect(fight);
                next(fight);
            }
            assertEquals(Tussle.State.CAUGHT, fight.state());
        }
    }

    /** Nobody is there: neither the mouse nor a key. Then the fish may not hold the line for ever. */
    @Test
    void whoIsNotThereLosesTheirFirstFishAllTheSame() {
        for (int seed = 0; seed < 40; seed++) {
            Tussle fight = first(0, seed, Temper.values()[seed % 5], EnumSet.noneOf(Order.class));
            int ticks = 0;
            while (fight.tick(STILL) == Tussle.State.FIGHTING) {
                ticks++;
            }
            assertEquals(Tussle.State.LOST, fight.state());
            assertTrue(ticks > Tussle.WAITS && ticks < 1400, ticks + " ticks");
        }
    }

    /** Whoever really tries needs a while to find out what is meant, but catches it. */
    @Test
    void whoLearnsEverythingInTheFirstFightCatchesTheFish() {
        int caught = 0;
        for (int i = 0; i < 1000; i++) {
            Tussle fight = first(0, i, Temper.values()[i % 5], EnumSet.noneOf(Order.class));
            caught += new TussleSim(TussleSim.CLUMSY, new Random(i)).fight(fight) == Tussle.State.CAUGHT ? 1 : 0;
        }
        assertTrue(caught >= 995, caught + " of 1000");
    }

    @Test
    void obsidianHoldsOnceMoreAndFrostForgivesEveryThirdOrder() {
        assertEquals(asleep(Power.BRAK) + 1, asleep(Power.OBSYDIAN));
        assertEquals(4, asleep(Power.MROZ), "the third one does not count");
    }

    /** How many orders somebody who sleeps gets. */
    private static int asleep(Power power) {
        Tussle fight = fight(0, Temper.UCIEKINIER, power, false, false);
        int asked = 0;
        next(fight);
        while (fight.state() == Tussle.State.FIGHTING) {
            asked++;
            while (fight.state() == Tussle.State.FIGHTING && fight.phase() == Tussle.Phase.ASKS) {
                fight.tick(STILL);
            }
            if (fight.state() == Tussle.State.FIGHTING) {
                next(fight);
            }
        }
        return asked;
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3, 4, 5, 6})
    void whoDoesEverythingPerfectlyGetsTheTop(int tough) {
        for (Temper temper : Temper.values()) {
            Tussle fight = fight(tough, temper, Power.BRAK, false, false);
            List<Order> asked = new ArrayList<>();
            next(fight);
            while (fight.state() == Tussle.State.FIGHTING) {
                asked.add(fight.order());
                perfect(fight);
                if (fight.state() == Tussle.State.FIGHTING) {
                    next(fight);
                }
            }
            assertEquals(Tussle.State.CAUGHT, fight.state());
            assertEquals(Tussle.TOP, fight.pays(), temper + " " + tough + " " + asked);
            assertTrue(fight.perfect());
            assertEquals(Order.HOLD, asked.getLast(), "the last pull");
            for (int i = 1; i < asked.size() - 1; i++) {
                assertNotEquals(asked.get(i - 1), asked.get(i), "never the same twice: " + asked);
            }
            for (int i = 0; i < Math.min(2, asked.size()); i++) {
                assertNotEquals(Order.REEL, asked.get(i), "nobody is tired so early: " + asked);
            }
        }
    }

    /** Simulated players: how often they win, how long it takes and what it brings. */
    @Test
    void aFightIsShortFairAndWorthIt() {
        for (int tough = 0; tough < 7; tough++) {
            Told usual = told(TussleSim.USUAL, PLAIN, tough);
            assertTrue(usual.caught > 0.97, "usual " + tough + " " + usual);
            assertTrue(usual.seconds > 6 && usual.seconds < 21, "usual " + tough + " " + usual);
            assertTrue(usual.pays > 130 && usual.pays < 165, "usual " + tough + " " + usual);
            Told clumsy = told(TussleSim.CLUMSY, PLAIN, tough);
            assertTrue(clumsy.caught > 0.55 && clumsy.caught < 0.95, "clumsy " + tough + " " + clumsy);
            assertTrue(clumsy.pays < usual.pays, "clumsy " + tough + " " + clumsy);
            Told skilled = told(TussleSim.SKILLED, PLAIN, tough);
            assertTrue(skilled.caught > 0.99 && skilled.pays > usual.pays + 15, "skilled " + tough + " " + skilled);
            Told equipped = told(TussleSim.CLUMSY, STRONG, tough);
            assertTrue(equipped.caught > clumsy.caught + 0.03, "better rods help " + tough + " " + equipped);
        }
    }

    private record Told(double caught, double seconds, double pays) {}

    private static Told told(TussleSim.Hands hands, Grip grip, int tough) {
        Random random = new Random(7);
        int fights = 1500;
        int caught = 0;
        long ticks = 0;
        long pays = 0;
        for (int i = 0; i < fights; i++) {
            Temper temper = Temper.values()[i % Temper.values().length];
            Tussle fight =
                    new Tussle(tough, temper, FightLevel.SREDNI, grip, Power.BRAK, i % 3 == 0, false, false, random);
            TussleSim sim = new TussleSim(hands, random);
            if (sim.fight(fight) == Tussle.State.CAUGHT) {
                caught++;
                pays += fight.pays();
            }
            ticks += sim.ticks;
        }
        return new Told(caught / (double) fights, ticks / 20.0 / fights, pays / (double) caught);
    }

    /** A better hook-up is worth the first step. */
    @Test
    void aQuickHookBeginsOnTheFirstStep() {
        Tussle quick =
                new Tussle(0, Temper.NUREK, FightLevel.SREDNI, PLAIN, Power.BRAK, true, false, false, new Random(1));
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
