package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.UltimateEgg.Prize;

/** The opening of the rainbow egg as numbers, what stands at its altar and the layout of its window. */
final class RainbowTest {
    private static final Vector3f HAND = new Vector3f(1, .1f, 6);
    /** Where the place of every prize ends: PRIZE_EDGES in resourcepack/legendy_gui_rainbow.py. */
    private static final int[] PRIZE_ENDS = {48, 78, 108, 132, 168};

    @Test
    void theEggComesDownFliesApartAndReturns() {
        for (Prize prize : Prize.values()) {
            var line = new RainbowTimeline(prize);
            assertTrue(RainbowTimeline.burst() < line.reveal() && line.reveal() < line.leave());
            assertTrue(line.end() > line.leave() && line.end() <= 280, "nobody waits longer than 14 s");
            assertEquals(RainbowTimeline.FLOAT, line.egg(0).lift(), 1e-5);
            assertEquals(0, line.egg(RainbowTimeline.GATHER).lift(), 1e-5, "it lies on the altar while it is fed");
            assertEquals(RainbowTimeline.FLOAT, line.egg(line.end()).lift(), 1e-4);
            for (int t = 0; t < line.end(); t++) {
                var egg = line.egg(t);
                assertTrue(egg.lift() >= 0 && egg.open() >= 0 && egg.size() >= 1 && egg.size() < 1.2, "tick " + t);
                if (t >= line.reveal() && t < line.leave())
                    assertTrue(egg.lift() > 3.2, "the prize has room under the egg at tick " + t);
                if (t < RainbowTimeline.burst() - 1 || t > RainbowTimeline.burst())
                    assertEquals(egg.lift(), line.egg(t + 1).lift(), 1.1, "no jump at tick " + t);
            }
            assertEquals(0, line.egg(line.leave()).open(), 1e-5, "it is whole again before it returns");
        }
    }

    @Test
    void tenShellsFlyFromTheHandIntoTheEgg() {
        var line = new RainbowTimeline(Prize.GEMS);
        int next = 0;
        for (int t = 0; t < RainbowTimeline.burst(); t++) {
            int swallowed = RainbowTimeline.swallowed(t);
            if (swallowed < 0) continue;
            assertEquals(next++, swallowed, "one after another");
            assertTrue(t <= RainbowTimeline.GATHER + RainbowTimeline.FEED, "all are in before the egg shakes");
            assertEquals(0, line.shell(swallowed, t, HAND).size(), "a swallowed shell is gone");
            var last = line.shell(swallowed, t - 1, HAND);
            float middle = line.egg(t - 1).lift() + RainbowTimeline.MIDDLE;
            assertTrue(Math.hypot(last.x(), last.z()) < 1 && Math.abs(last.y() - middle) < .5, "it ends in the egg");
        }
        assertEquals(UltimateEgg.SHELLS, next);
        for (int k = 0; k < UltimateEgg.SHELLS; k++) {
            RainbowTimeline.Shell before = null;
            for (int t = 0; t < RainbowTimeline.burst(); t++) {
                var shell = line.shell(k, t, HAND);
                if (shell.size() == 0) {
                    before = null;
                    continue;
                }
                if (before == null) assertTrue(HAND.distance(shell.x(), shell.y(), shell.z()) < .3, "from the hand");
                else {
                    float step =
                            new Vector3f(before.x(), before.y(), before.z()).distance(shell.x(), shell.y(), shell.z());
                    assertTrue(step < 1.1, "shell " + k + " jumps " + step + " at tick " + t);
                }
                before = shell;
            }
        }
    }

    @Test
    void theLightClimbsToThePrizeAndNeverBeyondIt() {
        for (Prize prize : Prize.values()) {
            var line = new RainbowTimeline(prize);
            int colour = 0;
            for (int t = RainbowTimeline.burst(); t < line.end(); t++) {
                int now = line.colour(t);
                assertTrue(now >= colour && now <= prize.ordinal());
                assertTrue(now - colour <= 1, "one colour after the other");
                colour = now;
                if (t == line.reveal()) assertEquals(prize.ordinal(), now);
                if (t < line.reveal()) assertEquals(0, line.grow(t));
            }
            assertEquals(1, line.grow(line.reveal() + 20), 1e-4);
            assertEquals(0, line.grow(line.end()), 1e-4);
            assertEquals(0, line.light(RainbowTimeline.burst() - 1));
            assertEquals(0, line.halo(line.reveal() - 1));
            for (int t = line.reveal(); t < line.leave(); t++)
                assertEquals(0, line.beam(t), "no light column may hide the prize at tick " + t);
            assertTrue(line.light(line.leave()) > 1 && line.halo(line.leave()) > .9, "it stands in its light");
            assertEquals(0, line.light(line.end()) + line.halo(line.end()), 1e-4);
            assertEquals(RainbowTimeline.BEAM, line.beam(line.end()), 1e-4, "the column carries the egg again");
        }
        for (int t = 0; t < 300; t++) assertTrue(RainbowTimeline.skip(t) >= t);
        assertTrue(RainbowTimeline.skip(0) < RainbowTimeline.burst(), "a skip still shows the egg fly apart");
    }

    @Test
    void aThingThatIsNotThereYetHasAPoseTheGameCanDraw() {
        for (float size : new float[] {0, .0005f, 1}) {
            var pose = Expedition.Walk.pose(
                    new Matrix4f().translate(1, 2, 3).rotateY(2).rotateX(.4f).scale(size));
            assertTrue(pose.getLeftRotation().isFinite() && pose.getScale().isFinite(), "size " + size);
            assertEquals(2, pose.getTranslation().y, 1e-5);
        }
    }

    @Test
    void theLabelSaysWhatIsMissing() {
        List<String> closed = RainbowStand.lines(0, 41, false);
        assertTrue(closed.stream().anyMatch(l -> l.contains("Ukończ loch 50") && l.contains("41")));
        assertTrue(RainbowStand.lines(7, 50, true).stream().anyMatch(l -> l.contains("7<#9AA8C4>/10")));
        assertTrue(closed.getLast().contains("otwórz okno jajka"));
    }

    @Test
    void theEggIsClickedFromUpCloseOnly() {
        // Eyes 1,62 over the paving, seen from the top of the altar.
        double eye = 1.62 - Colosseum.RAINBOW_TOP;
        assertTrue(RainbowStand.aimed(0, eye, 4, 0, .5, -.86), "at the egg");
        assertTrue(RainbowStand.aimed(0, eye, 4, 0, -.2, -.98), "at the altar");
        assertFalse(RainbowStand.aimed(0, eye, 4, 0, 0, 1), "looking away");
        assertFalse(RainbowStand.aimed(0, eye, 9, 0, 0, -1), "too far");
        assertFalse(RainbowStand.aimed(3, eye, 4, 0, 0, -1), "past it");
    }

    @Test
    void theNumbersOfTheWindowFitTheirPlaces() {
        Roster r = new Roster();
        for (int state = 0; state < 3; state++) {
            r.clover = state == 1 ? 3 : 0;
            r.rainbow = state == 2 ? UltimateEgg.PITY - 1 : 12;
            int sum = 0;
            for (Prize prize : Prize.values()) {
                sum += UltimateEgg.chance(r, prize);
                String text =
                        CompanionBook.percent(UltimateEgg.chance(r, prize)).replace(',', '.');
                for (char c : text.toCharArray()) assertTrue(MenuArt.CHARSET.indexOf(c) >= 0, text);
                int room = PRIZE_ENDS[prize.ordinal()] - RainbowScreen.CHANCES[prize.ordinal()];
                assertTrue(MenuArt.width(text, false) <= room, text + " runs into the next prize");
            }
            assertEquals(100_000, sum);
        }
        assertEquals("7/10", RainbowScreen.shells(7));
        assertEquals("99+", RainbowScreen.shells(140));
        assertTrue(MenuArt.width(RainbowScreen.shells(99), false) <= 163 - 133, "beside the shell of the header");
        assertEquals(0, RainbowScreen.pips(0));
        assertEquals(4, RainbowScreen.pips(12));
        assertEquals(10, RainbowScreen.pips(UltimateEgg.PITY - 1));
        assertEquals(Ultimate.COUNT, RainbowScreen.COMPANIONS.length);
    }

    @Test
    void amountsHaveTheRightEndings() {
        assertEquals("1 jajko", UltimateEgg.eggs(1));
        assertEquals("3 jajka", UltimateEgg.eggs(3));
        assertEquals("5 jajek", UltimateEgg.eggs(5));
        assertEquals("12 jajek", UltimateEgg.eggs(12));
        assertEquals("23 jajka", UltimateEgg.eggs(23));
        assertEquals("30 jajek", UltimateEgg.eggs(30));
        assertEquals("Brakuje Ci 1 skorupki", UltimateEgg.missing(9));
        assertEquals("Brakuje Ci 10 skorupek", UltimateEgg.missing(0));
    }
}
