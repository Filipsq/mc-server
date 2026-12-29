package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

final class GiantTest {

    private static final Path ITEMS = Path.of("..", "resourcepack", "pack", "assets", "mchosting", "items", "lowisko");

    /** A child with a tenth of a second of the connection both ways, see {@link ReelTest}. */
    private static final int USUAL = 9;

    /** Plays the whole fight with one fish: rounds won and lost until it is tired or away. */
    private static double caught(Giant giant, Rod rod, int late) {
        int caught = 0;
        Journal journal = new Journal();
        journal.rod = rod;
        for (int i = 0; i < 300; i++) {
            Random random = new Random(i);
            Bout bout = new Bout(giant);
            Bout.Score score = Bout.Score.GOES_ON;
            while (score == Bout.Score.GOES_ON) {
                Reel reel = new Reel(
                        giant.fight(bout.won(), giant.tires(journal)),
                        FightLevel.SREDNI,
                        journal.grip(FightLevel.SREDNI),
                        false,
                        false,
                        rod.power,
                        random);
                score = ReelTest.wins(reel, late, random) ? bout.win() : bout.lose();
            }
            if (score == Bout.Score.TIRED) caught++;
        }
        return caught / 300.0;
    }

    @Test
    void everyBigFishCanBeTiredOut() {
        assertTrue(caught(Giant.SUM_OLBRZYM, Rod.PATYK, USUAL) > 0.97);
        assertTrue(caught(Giant.TUNCZYK, Rod.PATYK, USUAL + 3) > 0.9, "a slow connection");
        for (Giant giant : Giant.values()) {
            double caught = caught(giant, giant.strains(Rod.BAMBUSOWA) ? Rod.WIELORYBNIKA : Rod.BAMBUSOWA, USUAL);
            assertTrue(caught > 0.85, giant + " " + caught);
        }
        assertTrue(Giant.PLETWAL.strains(Rod.PERLOWA) && !Giant.PLETWAL.strains(Rod.LODOWA));
        assertTrue(caught(Giant.PLETWAL, Rod.PATYK, USUAL) > 0.5, "nobody is shut out");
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
    void theHarpoonAndTheWinchMakeItShorter() {
        Journal journal = new Journal();
        assertEquals(1, Giant.TUNCZYK.tires(journal));
        assertEquals(0.8, Giant.PLETWAL.tires(journal), 1e-9);
        assertEquals(0.75, Giant.LEWIATAN.tires(journal), 1e-9, "a small rod is no reason to lose after ten minutes");
        journal.upgrades.put(Upgrade.WYCIAGARKA, 4);
        journal.rod = Rod.WIELORYBNIKA;
        assertEquals(1.9, Giant.ORKA.tires(journal), 1e-9);
        assertTrue(Giant.ORKA.fight(0, 1.9).gain() > Giant.ORKA.fight(0, 1).gain() * 1.8);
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
