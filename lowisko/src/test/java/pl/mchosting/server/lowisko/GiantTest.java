package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

final class GiantTest {

    private static final Path ITEMS = Path.of("..", "resourcepack", "pack", "assets", "mchosting", "items", "lowisko");

    private static final int RUNS = 300;

    /** Which of {@link GiantSim#KITS} is made for a big fish. */
    private static int kit(Giant giant) {
        return switch (giant) {
            case SUM_OLBRZYM, TUNCZYK -> 2;
            case MANTA, REKIN_MLOT -> 3;
            case NARWAL, ORKA -> 4;
            case MURENA, REKIN_ZAR, PLETWAL -> 5;
            case KALAMARNICA, MEGALODON, LEWIATAN -> 6;
        };
    }

    /** What the groundbait adds that calms them; only the last of them cannot be held without it. */
    private static int calm(Giant giant) {
        return giant == Giant.LEWIATAN ? Groundbait.MELISA.calm : 0;
    }

    /** Fiq, 2026-12-29: "żeby już taką zwykłą wędką się nie dało tak po prostu złapać tego". */
    @Test
    void theRightGearTiresThemOutAndAWeakOneNever() throws IOException {
        Files.createDirectories(Path.of("build/rozwoj"));
        Files.writeString(Path.of("build/rozwoj/wielkie.txt"), GiantSim.table(RUNS));
        for (Giant giant : Giant.values()) {
            GiantSim.Kit right = GiantSim.KITS.get(kit(giant));
            double usual = GiantSim.rates(giant, right, calm(giant), TussleSim.USUAL, RUNS)[0];
            assertTrue(usual > (giant == Giant.LEWIATAN ? 0.45 : 0.8), giant + " with the right gear: " + usual);
            double clumsy = GiantSim.rates(giant, right, calm(giant), TussleSim.CLUMSY, RUNS)[0];
            assertTrue(clumsy > (giant == Giant.LEWIATAN ? 0.01 : 0.2), giant + " for clumsy hands: " + clumsy);
            for (int less = 0; less <= kit(giant) - 2; less++) {
                double skilled =
                        GiantSim.rates(giant, GiantSim.KITS.get(less), calm(giant), TussleSim.SKILLED, RUNS)[0];
                assertTrue(skilled < 0.05, giant + " with " + GiantSim.KITS.get(less) + ": " + skilled);
            }
        }
    }

    /** The words before the fight are true: with far too little strength nobody wins, not even who reads every turn of its head. */
    @Test
    void withFarTooLittleStrengthNotEvenTheBestPlayerWins() {
        for (Giant giant : Giant.values()) {
            GiantSim.Kit kit = GiantSim.KITS.get(kit(giant));
            int enough = giant.needs - Might.of(kit.journal());
            assertTrue(GiantSim.rates(giant, kit, enough, TussleSim.MASTER, RUNS)[0] > 0.97, giant + " with enough");
            for (int lacks : new int[] {Giant.HOPELESS, 15, 25}) {
                assertEquals(Might.Odds.NONE, Might.odds(giant.needs, giant.needs - lacks));
                double[] rates = GiantSim.rates(giant, kit, enough - lacks, TussleSim.MASTER, RUNS);
                assertEquals(0, rates[0], giant + " lacks " + lacks);
                assertTrue(rates[1] < 60, giant + " lacks " + lacks + " and goes on for " + rates[1] + " s");
            }
        }
    }

    /** Fiq about it, 2026-12-29: "że to jest aż misja niemożliwa złapanie ich". */
    @Test
    void lewiatanNeedsTheBestOfEverything() {
        GiantSim.Kit best = GiantSim.KITS.getLast();
        assertTrue(GiantSim.rates(Giant.LEWIATAN, best, 0, TussleSim.SKILLED, RUNS)[0] < 0.1, "nobody calmed it");
        for (GiantSim.Kit less : GiantSim.KITS.subList(0, 5)) {
            double three = GiantSim.rates(
                    Giant.LEWIATAN, less, Groundbait.MELISA.calm + Might.FRIENDS, TussleSim.SKILLED, RUNS)[0];
            assertTrue(three < 0.02, less.label() + " even with friends: " + three);
        }
        int calm = Groundbait.MELISA.calm;
        double alone = GiantSim.rates(Giant.LEWIATAN, best, calm, TussleSim.USUAL, RUNS)[0];
        double two = GiantSim.rates(Giant.LEWIATAN, best, calm + Might.friends(2), TussleSim.USUAL, RUNS)[0];
        double many = GiantSim.rates(Giant.LEWIATAN, best, calm + Might.friends(9), TussleSim.USUAL, RUNS)[0];
        assertTrue(alone < two && two < many && many > 0.85, alone + " " + two + " " + many);
    }

    /** Whoever has no chance knows that soon, and nobody pulls at one of them for many minutes. */
    @Test
    void aFightWithoutHopeIsShort() {
        for (Giant giant : Giant.values()) {
            double hopeless = GiantSim.rates(giant, GiantSim.KITS.getFirst(), 0, TussleSim.USUAL, RUNS)[1];
            assertTrue(hopeless < 40, giant + " takes " + hopeless + " s");
            double fair = GiantSim.rates(giant, GiantSim.KITS.get(kit(giant)), calm(giant), TussleSim.USUAL, RUNS)[1];
            assertTrue(fair > 8 && fair < 150, giant + " takes " + fair + " s");
        }
    }

    @Test
    void everyPointOfStrengthMakesThemCalmer() {
        Grip usual = Grip.of(0.3);
        for (Giant giant : Giant.values()) {
            for (int might = 1; might <= giant.needs; might++) {
                Rarity.Fight weak = giant.fight(0, might - 1, false);
                Rarity.Fight strong = giant.fight(0, might, false);
                assertTrue(strong.speed() < weak.speed() && strong.gain() > weak.gain(), giant + " " + might);
                assertTrue(strong.restMin() >= weak.restMin() && strong.restMax() >= weak.restMax());
                assertTrue(giant.grip(usual, might).width()
                        >= giant.grip(usual, might - 1).width());
            }
            assertEquals(giant.fight(1, giant.needs, false), giant.fight(1, giant.needs + 30, false));
            assertTrue(giant.grip(usual, giant.needs + 10).width()
                    > giant.grip(usual, giant.needs).width());
            // It always rests long enough to show where it is going.
            assertTrue(giant.fight(20, 0, false).restMin() > 6);
        }
    }

    @Test
    void whatAPlayerReadsBeforeTheFight() {
        assertEquals(Might.Odds.GOOD, Might.odds(22, 22));
        assertEquals(Might.Odds.HARD, Might.odds(22, 16));
        assertEquals(Might.Odds.NONE, Might.odds(22, 15));
        assertEquals(
                List.of(0, 0, 6, 12, 18, 18),
                List.of(0, 1, 2, 3, 4, 12).stream().map(Might::friends).toList());
    }

    @Test
    void theFishOfTheOpenSeaPayLikeTheFarthestIslandOfThePlayer() {
        Journal journal = new Journal();
        assertEquals(Island.PORT, journal.farthest());
        long beginner = Giant.LEWIATAN.pays(journal);
        assertTrue(beginner > Boat.LODZ.price && beginner < Boat.KUTER.price, "a gift, but not the next island");
        long guest = Giant.MEGALODON.pays(journal);
        journal.sights.add(Island.FIORD.id());
        journal.sights.add(Island.ZATOKA.id());
        assertEquals(Island.FIORD, journal.farthest());
        assertEquals(beginner * Island.FIORD.worth / Island.PORT.worth, Giant.LEWIATAN.pays(journal));
        assertEquals(
                guest * Island.FIORD.worth / Island.PORT.worth,
                Giant.MEGALODON.pays(journal),
                1.0 * Island.FIORD.worth / Island.PORT.worth,
                "a guest in the boat of somebody else is paid like at home");
        journal.sights.add(Island.MIASTO.id());
        assertEquals(Giant.MEGALODON.shells, Giant.MEGALODON.pays(journal), "at home there");
        assertTrue(
                Giant.REKIN_ZAR.pays(journal) <= Giant.REKIN_ZAR.shells,
                "nobody is paid more for not having been to an island");
        long own = Giant.MANTA.pays(journal);
        journal.giants.put(Giant.MANTA, 600);
        assertEquals(own * Giant.AGAIN / 100, Giant.MANTA.pays(journal));
    }

    @Test
    void theHarpoonMakesItShorter() {
        assertEquals(
                1.5 * Giant.ORKA.fight(0, 60, false).gain(),
                Giant.ORKA.fight(0, 60, true).gain(),
                1e-9);
    }

    @Test
    void aLostRoundCostsOneRoundAndTheThirdSetsItFree() {
        Bout bout = new Bout(Giant.ORKA);
        assertEquals(Bout.Score.GOES_ON, bout.win());
        assertEquals(Bout.Score.GOES_ON, bout.win());
        assertEquals(Bout.Score.GOES_ON, bout.lose());
        assertEquals(1, bout.won());
        bout.win();
        assertEquals(Bout.Score.TIRED, bout.win());
        Bout unlucky = new Bout(Giant.SUM_OLBRZYM);
        unlucky.lose();
        unlucky.lose();
        assertEquals(0, unlucky.won());
        assertEquals(Bout.Score.AWAY, unlucky.lose());
    }

    @Test
    void moreAnglersMakeLewiatanStrongerForTheWholeFight() {
        Bout bout = new Bout(Giant.LEWIATAN);
        assertEquals(Giant.LEWIATAN.rounds, bout.needed());
        bout.anglers(3);
        assertEquals(Giant.LEWIATAN.rounds + 2 * Bout.MORE, bout.needed());
        bout.anglers(1);
        assertEquals(Giant.LEWIATAN.rounds + 2 * Bout.MORE, bout.needed());
    }

    @Test
    void theyStayInTheirWaters() {
        for (Giant giant : Giant.values()) {
            Swim swim = Swim.anywhere(giant, new Random(giant.ordinal()));
            assertTrue(Swim.free(giant, swim.x, swim.z), giant + " begins at a wrong place");
            int strange = 0;
            for (int tick = 0; tick < 24_000; tick++) {
                double x = swim.x;
                double z = swim.z;
                double heading = swim.heading;
                swim.glide(0.11);
                assertTrue(Math.hypot(swim.x - x, swim.z - z) < 0.12);
                assertTrue(Math.abs(swim.heading - heading) < 0.02, "it turns slowly");
                if (!Swim.free(giant, swim.x, swim.z)) strange++;
            }
            assertTrue(strange < 1200, giant + " was " + strange + " of 24000 ticks where it does not belong");
        }
    }

    @Test
    void theModelsAreInThePackAndTheNoseIsInFront() {
        for (Giant giant : Giant.values()) {
            GiantRig rig = GiantRig.of(giant);
            assertEquals(giant.length, rig.nose + rig.tail, 0.01, giant.label);
            for (String part : rig.names()) {
                for (String look : List.of("", "_cien")) {
                    Path file = ITEMS.resolve("wielka_" + giant.id() + "_" + part + look + ".json");
                    assertTrue(Files.exists(file), file.toString());
                }
            }
            // It looks to the east and lies still: the head is in the east, the tail in the west.
            List<Matrix4f> parts = rig.bend(new GiantRig.Pose(0, 0, 0, Math.PI / 2, 0, 0, 0, 0, 0), 0);
            Vector3f head = parts.getFirst().getTranslation(new Vector3f());
            Vector3f tail = parts.getLast().getTranslation(new Vector3f());
            assertTrue(head.x > tail.x || giant == Giant.MANTA, giant + " " + head + " " + tail);
            assertEquals(rig.scale, parts.getFirst().getScale(new Vector3f()).x, 1e-3);
        }
    }

    @Test
    void itsWeightIsAlwaysOneOfItsKind() {
        Random random = new Random(5);
        for (Giant giant : Giant.values()) {
            for (int i = 0; i < 200; i++) {
                int kilograms = giant.weigh(random);
                assertTrue(kilograms >= giant.lightest && kilograms <= giant.heaviest);
            }
        }
        assertEquals("420 kg", Photo.weight(420));
        assertEquals("4,2 t", Photo.weight(4_200));
        assertEquals("150 t", Photo.weight(150_000));
    }

    @Test
    void aFriendWhoOnlyWatchesCostsNothing() {
        assertTrue(Bout.counts(false, 1), "alone every round counts");
        assertTrue(Bout.counts(true, 3), "and so does it for those who help");
        assertFalse(Bout.counts(false, 2), "but not for somebody who has not helped yet");
    }
}
