package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

final class ReelTest {

    /** A tenth of a second of the connection both ways and a quarter of a second to react. */
    private static final int USUAL = 9;

    /** Whether to hold the button, decided from what is on the screen. */
    private interface Hand {
        boolean holds(Reel reel, double moving, int tick);
    }

    /** A quick fish, harder than the two rarities that are fought like this: what holds for it holds for them. */
    static final Rarity.Fight QUICK = new Rarity.Fight(0.015, 16, 32, 0.22, 0.64, 0.82);

    /** The wildest fish the bar was made for. */
    static final Rarity.Fight WILD = new Rarity.Fight(0.019, 12, 24, 0.28, 0.80, 0.73);

    /** The fish of the game that are fought like this, and the two above. */
    private static List<Rarity.Fight> fights() {
        return Stream.concat(
                        Arrays.stream(Rarity.values())
                                .map(rarity -> rarity.fight)
                                .filter(Objects::nonNull),
                        Stream.of(QUICK, WILD))
                .toList();
    }

    private static Reel reel(Rarity.Fight fight, FightLevel level, Random random) {
        return new Reel(fight, level, Grip.of(level.field), false, false, Power.BRAK, random);
    }

    /** Plays one fight; what the hand does arrives a number of ticks late. */
    private static Reel play(Reel reel, int late, Hand hand) {
        Deque<Boolean> hands = new ArrayDeque<>();
        for (int i = 0; i < late; i++) hands.add(false);
        double before = reel.field();
        for (int tick = 0; tick < 6000; tick++) {
            double moving = reel.field() - before;
            before = reel.field();
            hands.add(hand.holds(reel, moving, tick));
            if (reel.tick(hands.remove()) != Reel.State.FIGHTING) break;
        }
        return reel;
    }

    private static double seconds(Rod rod, Island waters) {
        int ticks = 0;
        for (int i = 0; i < 400; i++) {
            Random random = new Random(i);
            Grip grip = Grip.of(FightLevel.SREDNI.field).pulls(Might.pull(rod, waters));
            ticks += GrowthSim.fight(Rarity.ZWYKLA, grip, false, random);
        }
        return ticks / 400.0 / 20;
    }

    /** With a good rod an easy fish is out of the water in a moment, and out of waters it has outgrown in half of that. */
    @Test
    void aBetterRodReelsInEasyFishMuchFaster() {
        double stick = seconds(Rod.PATYK, Island.PORT);
        double port = seconds(Rod.PORTOWA, Island.PORT);
        double pearl = seconds(Rod.PERLOWA, Island.ZATOKA);
        double trident = seconds(Rod.TROJZAB, Island.MIASTO);
        double back = seconds(Rod.TROJZAB, Island.PORT);
        String all = String.format("%.1f %.1f %.1f %.1f %.1f s", stick, port, pearl, trident, back);
        assertTrue(stick > 3.5 && port < 0.75 * stick && pearl < port && trident < pearl && back < trident, all);
        assertTrue(trident < 0.55 * stick && back < 1.6, all);
        for (Rod rod : Rod.values()) {
            assertEquals(rod == Rod.PATYK ? 1 : 1 + rod.speed / 50.0, rod.pull(), 1e-9);
            for (Island island : Island.values()) {
                assertTrue(Might.pull(rod, island) >= rod.pull(), rod.label);
            }
        }
    }

    /** One fight with a hand that follows the fish and slows the field down before it gets there. */
    static boolean wins(Reel fight, int late, Random random) {
        Reel reel = play(fight, late, (bar, moving, tick) -> {
            double middle = bar.field() + bar.width() / 2;
            return bar.fish() > middle + moving * 6 + random.nextGaussian() * 0.03;
        });
        return reel.progress() == 1;
    }

    private static double won(Rarity.Fight fight, FightLevel level, int late) {
        int won = 0;
        for (int i = 0; i < 1000; i++) {
            Random random = new Random(i);
            if (wins(reel(fight, level, random), late, random)) won++;
        }
        return won / 1000.0;
    }

    @Test
    void everyFishCanBeCaughtWithAUsualConnection() {
        for (Rarity.Fight fight : fights()) {
            double won = won(fight, FightLevel.SREDNI, USUAL);
            assertTrue(won > 0.9, fight + " " + won);
        }
        assertTrue(won(WILD, FightLevel.SREDNI, USUAL + 4) > 0.5, "a slow connection");
    }

    @Test
    void aHarderLevelIsHarder() {
        int late = USUAL + 3;
        assertTrue(won(WILD, FightLevel.LATWY, late) > won(WILD, FightLevel.TRUDNY, late) + 0.1);
    }

    @Test
    void tappingWithoutLookingDoesNotCatchRareFish() {
        int won = 0;
        for (int i = 0; i < 500; i++) {
            Reel reel = reel(WILD, FightLevel.SREDNI, new Random(i));
            if (play(reel, 0, (bar, moving, tick) -> tick % 4 < 2).progress() == 1) won++;
        }
        assertTrue(won < 125, "won " + won);
    }

    @Test
    void aFishOnAFastRodDoesNotWaitLongForTheFirstPress() {
        assertTrue(waits(1) > 55, "a beginner has time to read");
        assertTrue(waits(2) < 35 && waits(4) < 20, "with a fast rod it goes on at once");
    }

    /** Ticks until a fish moves whose angler does nothing, with a rod that is so many times as fast as a stick. */
    private static int waits(double pull) {
        Reel reel = new Reel(
                Rarity.ZWYKLA.fight,
                FightLevel.SREDNI,
                Grip.of(FightLevel.SREDNI.field).pulls(pull),
                false,
                false,
                Power.BRAK,
                new Random(1));
        int ticks = 0;
        while (!reel.begun()) {
            reel.tick(false);
            ticks++;
        }
        return ticks;
    }

    @Test
    void nothingMovesBeforeTheFirstPress() {
        Reel reel = reel(WILD, FightLevel.SREDNI, new Random(3));
        for (int i = 0; i < 50; i++) reel.tick(false);
        assertEquals(0.5, reel.fish());
        assertEquals(0.34, reel.field(), 1e-9);
        assertEquals(Reel.START, reel.progress());
        reel.tick(true);
        assertTrue(reel.field() > 0.34);
    }

    @Test
    void whoDoesNothingLosesTheFishButNotInTheFirstFight() {
        int lost = 0;
        for (int i = 0; i < 200; i++) {
            if (play(reel(Rarity.ZWYKLA.fight, FightLevel.SREDNI, new Random(i)), 0, (bar, moving, tick) -> false)
                            .progress()
                    == 0) lost++;
            Reel first = new Reel(
                    WILD, FightLevel.TRUDNY, Grip.of(FightLevel.TRUDNY.field), false, true, Power.BRAK, new Random(i));
            play(first, 0, (bar, moving, tick) -> false);
            assertTrue(first.progress() >= Reel.START);
        }
        assertTrue(lost > 120, "lost " + lost);
    }

    @Test
    void theFishLooksWhereItIsAboutToGo() {
        Reel reel = reel(QUICK, FightLevel.SREDNI, new Random(8));
        int dashes = 0;
        for (int i = 0; i < 400; i++) {
            boolean ready = reel.nervous();
            double from = reel.fish();
            // Following it keeps the fight going without an end.
            reel.tick(reel.fish() > reel.field() + reel.width() / 2);
            if (ready && !reel.nervous()) {
                boolean right = reel.looksRight();
                for (int j = 0; j < 6; j++) reel.tick(reel.fish() > reel.field() + reel.width() / 2);
                if (reel.progress() == 1) break;
                assertEquals(right, reel.fish() > from);
                dashes++;
            }
        }
        assertTrue(dashes >= 2, "dashes " + dashes);
    }

    /** Holds the field where the fish is, without a mistake of the hand. */
    private static void follow(Reel reel) {
        reel.tick(reel.fish() > reel.field() + reel.width() / 2);
    }

    @Test
    void theLighthouseWarnsMuchEarlier() {
        for (Rarity.Fight fight : fights()) {
            int[] nervous = new int[2];
            for (int lamp = 0; lamp < 2; lamp++) {
                Reel reel = new Reel(
                        fight,
                        FightLevel.SREDNI,
                        Grip.of(1),
                        false,
                        true,
                        lamp == 0 ? Power.BRAK : Power.SWIATLO,
                        new Random(6));
                for (int i = 0; i < 70; i++) {
                    follow(reel);
                    if (reel.nervous()) nervous[lamp]++;
                }
            }
            assertTrue(nervous[1] > nervous[0] * 1.4, fight + " " + nervous[0] + " " + nervous[1]);
        }
    }

    @Test
    void theFrostHoldsTheFishStill() {
        Reel reel = new Reel(WILD, FightLevel.SREDNI, Grip.of(0.3), false, true, Power.MROZ, new Random(2));
        int frozen = 0;
        int first = 0;
        for (int i = 0; i < Reel.FROST * 2 && reel.state() == Reel.State.FIGHTING; i++) {
            double before = reel.fish();
            reel.tick(i % 7 == 0);
            if (reel.frozen()) {
                frozen++;
                first = first == 0 ? i : first;
                assertEquals(before, reel.fish());
                assertFalse(reel.nervous());
            }
        }
        assertTrue(frozen > 15, "frozen " + frozen);
        assertTrue(first <= 40, "even in a short fight, but it came after " + first);
    }

    @Test
    void oneHardPullInAFightAndOnlyWithTheFishInTheField() {
        Reel reel = new Reel(QUICK, FightLevel.SREDNI, new Grip(0.3, 1, 0.2), false, false, Power.BRAK, new Random(5));
        assertFalse(reel.yank(), "the fight has not begun");
        reel.tick(true);
        while (reel.inside()) reel.tick(true);
        assertFalse(reel.yank(), "the fish is outside");
        while (!reel.inside()) reel.tick(reel.fish() > reel.field() + reel.width() / 2);
        double before = reel.progress();
        assertTrue(reel.yank());
        assertEquals(before + 0.2, reel.progress(), 1e-9);
        assertFalse(reel.yank(), "only once");
        Reel plain = reel(QUICK, FightLevel.SREDNI, new Random(5));
        plain.tick(true);
        assertFalse(plain.yank(), "nobody pulls who has not learned it");
    }

    @Test
    void aStrongLineLosesLess() {
        double[] left = new double[2];
        for (int strong = 0; strong < 2; strong++) {
            Reel reel = new Reel(
                    QUICK,
                    FightLevel.SREDNI,
                    new Grip(0.05, strong == 0 ? 1 : 0.64, 0),
                    true,
                    false,
                    Power.BRAK,
                    new Random(6));
            for (int i = 0; i < 40; i++) reel.tick(true);
            left[strong] = reel.progress();
        }
        assertTrue(left[1] > left[0], left[0] + " " + left[1]);
        assertEquals(0.64, (Reel.QUICK_START - left[1]) / (Reel.QUICK_START - left[0]), 0.12);
    }

    @Test
    void theObsidianLineHoldsOnce() {
        Reel reel = new Reel(WILD, FightLevel.TRUDNY, Grip.of(0.05), false, false, Power.OBSYDIAN, new Random(2));
        assertFalse(reel.saved());
        play(reel, 0, (bar, moving, tick) -> tick < 2);
        assertTrue(reel.saved());
        assertEquals(Reel.State.LOST, reel.state());
    }

    @Test
    void theBarAlwaysTakesTheSameWidth() {
        for (FightLevel level : FightLevel.values()) {
            Reel reel = reel(WILD, level, new Random(4));
            for (int i = 0; i < 400; i++) {
                int pen = 0;
                for (ReelBar.Piece piece : ReelBar.draw(reel, 0)) {
                    for (char glyph : piece.glyphs().toCharArray()) pen += ReelBar.advance(glyph);
                }
                assertEquals(ReelBar.FRAME, pen);
                reel.tick(i / 20 % 2 == 0);
            }
        }
    }
}
