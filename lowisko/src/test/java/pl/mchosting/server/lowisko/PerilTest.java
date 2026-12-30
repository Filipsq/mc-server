package pl.mchosting.server.lowisko;

import static net.kyori.adventure.text.minimessage.MiniMessage.miniMessage;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.Set;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Waters that a boat is not built for: it is warned, and whoever sails on goes down there. */
class PerilTest {

    /** What a voyage straight into an island brought, in ticks; -1 for what never came. */
    private record Voyage(int warned, int cracked, int sank) {}

    private static final int LONG = 20 * 120;

    private static Hull before(Boat boat, Island island, double far, double off) {
        BoatLook size = BoatLook.of(boat);
        // From the side of the port, where there is only water.
        double way = Math.atan2(-island.x, -island.z);
        double x = island.x + Math.sin(way) * far;
        double z = island.z + Math.cos(way) * far;
        double yaw = Math.toDegrees(Math.atan2(-(island.x - x), island.z - z));
        return new Hull(size.length(), size.width(), (one, other) -> false, x, z, yaw + off);
    }

    /**
     * @param faster how many percent faster it is with everything its owner has bought and learned
     * @param patient ticks after the first crack in which they still hold the key
     */
    private static Voyage sail(Boat boat, Island island, int faster, double off, int patient) {
        return sail(boat, island, faster, off, patient, LONG);
    }

    private static Voyage sail(Boat boat, Island island, int faster, double off, int patient, int ticks) {
        Hull hull = before(boat, island, Edge.RIM + 140, off);
        double look = hull.yaw();
        Peril peril = new Peril();
        int warned = -1;
        int cracked = -1;
        for (int tick = 0; tick < ticks; tick++) {
            Hull.Helm helm =
                    cracked >= 0 && tick - cracked > patient ? Hull.Helm.ahead(look + 180) : Hull.Helm.ahead(look);
            switch (peril.tick(hull, helm, boat)) {
                case AHEAD -> warned = warned < 0 ? tick : warned;
                case CRACKS -> cracked = cracked < 0 ? tick : cracked;
                case SINKS -> {
                    return new Voyage(warned, cracked, tick);
                }
                case NOTHING -> {}
            }
            hull.sail(helm, boat.speed / 20 * (100 + faster) / 100, 4, false, Edge.at(hull.x(), hull.z(), boat));
        }
        return new Voyage(warned, cracked, -1);
    }

    /** Slow or fast, straight or not: everybody has time to turn round, and everybody who does not goes down. */
    @ParameterizedTest
    @EnumSource
    void whoeverSailsOnGoesDownAndIsWarnedBefore(Boat boat) {
        for (Island island : Island.values()) {
            for (int faster : new int[] {0, 40, 90}) {
                Voyage straight = sail(boat, island, faster, 0, LONG);
                if (boat.sails(island.water)) {
                    assertEquals(new Voyage(-1, -1, -1), straight, boat + " is at home there");
                    continue;
                }
                String where = boat + " +" + faster + "% " + island + ": " + straight;
                assertTrue(straight.warned >= 0, where + " nobody warns them");
                assertTrue(straight.cracked - straight.warned >= 20 * 4, where + " too late");
                assertTrue(straight.sank - straight.cracked <= 20 * 4, where + " takes too long");
                assertTrue(straight.sank - straight.cracked >= 20 * 2, where + " too sudden");
            }
        }
    }

    @ParameterizedTest
    @EnumSource
    void whoeverTurnsRoundInTimeStaysAfloat(Boat boat) {
        for (Island island : Island.values()) {
            if (boat.sails(island.water)) {
                continue;
            }
            Voyage voyage = sail(boat, island, 0, 0, 20);
            assertTrue(voyage.cracked >= 0, boat + " " + island);
            assertEquals(-1, voyage.sank, boat + " has turned round after a second and sinks all the same");
        }
    }

    /** On the way along the border there is no reason to be afraid. */
    @Test
    void whoeverSailsPastIsLeftAlone() {
        for (double off : new double[] {-60, -35, 35, 60}) {
            // Until the island lies behind them; farther on there are other hard waters.
            Voyage voyage = sail(Boat.ZAGLOWKA, Island.FIORD, 0, off, LONG, 450);
            assertEquals(new Voyage(-1, -1, -1), voyage, "at " + off);
        }
    }

    @Test
    void atTheEndOfTheMapNothingSinks() {
        BoatLook size = BoatLook.of(Boat.TRATWA);
        Hull hull = new Hull(size.length(), size.width(), (x, z) -> false, Sea.WEST + 40, 420, 90);
        Peril peril = new Peril();
        for (int tick = 0; tick < 20 * 40; tick++) {
            assertEquals(Peril.Turn.NOTHING, peril.tick(hull, Hull.Helm.ahead(90), Boat.TRATWA));
            hull.sail(Hull.Helm.ahead(90), 0.25, 4, false, Edge.at(hull.x(), hull.z(), Boat.TRATWA));
        }
        assertTrue(Edge.at(hull.x(), hull.z(), Boat.TRATWA).orElseThrow().ends(), "it is not at the end");
    }

    /** Everybody aboard has water over their eyes in the end, and nothing jumps on the way there. */
    @ParameterizedTest
    @EnumSource
    void everybodyAboardGoesUnder(Boat boat) {
        BoatLook look = BoatLook.of(boat);
        for (boolean right : new boolean[] {false, true}) {
            Sinking sinking = Sinking.of(look, right);
            assertTrue(sinking.on());
            double height = sinking.height();
            double side = sinking.side();
            double nose = sinking.nose();
            while (sinking.age() < Sinking.GONE + 40) {
                sinking.tick();
                assertTrue(Math.abs(sinking.height() - height) < 0.35, boat + " jumps in tick " + sinking.age());
                assertTrue(Math.abs(sinking.side() - side) < 3.5, boat + " rolls too fast in tick " + sinking.age());
                assertTrue(Math.abs(sinking.nose() - nose) < 2.5, boat + " rears up in tick " + sinking.age());
                height = sinking.height();
                side = sinking.side();
                nose = sinking.nose();
                if (sinking.age() < Sinking.CRASH) {
                    assertEquals(0, height, 1e-9);
                }
            }
            Quaternionf lies = Sinking.turned(new Quaternionf(), nose, side);
            for (Vector3f seat : look.seats()) {
                double eyes = lies.transform(new Vector3f(seat)).y + Sinking.EYES + height;
                assertTrue(eyes < -1 && eyes > -4.5, boat + ": the eyes are at " + eyes);
            }
            assertEquals(right, side > 0);
        }
    }

    @Test
    void aBoatThatFloatsLiesStill() {
        Sinking none = Sinking.none();
        assertFalse(none.on());
        assertEquals(0, none.height());
        assertEquals(0, none.side());
        assertEquals(0, none.nose());
    }

    /** Nobody has time to read much there. */
    @Test
    void theWordsFitOnTheScreen() {
        for (Water water : EnumSet.complementOf(EnumSet.of(Water.CALM))) {
            for (String title : new String[] {water.hard + "!", water.cracks}) {
                assertTrue(Texts.fits(title, false), title);
            }
            for (String line :
                    new String[] {Drowning.helps(water, true), Drowning.helps(water, false), Drowning.TURN}) {
                String words = miniMessage().stripTags(line);
                assertTrue(Texts.width(words, false) * 2 <= Texts.SCREEN, words);
            }
        }
        assertTrue(Texts.fits(miniMessage().stripTags(Drowning.PHEW), false));
    }

    private static double top(Giant giant, GiantRig.Pose pose) {
        // The middles of its parts are enough: how thick it is comes on top.
        return pose.y()
                + GiantRig.of(giant).bend(pose, 0).stream()
                        .map(part -> part.getTranslation(new Vector3f()))
                        .mapToDouble(Vector3f::y)
                        .max()
                        .orElseThrow();
    }

    /** It comes out of nowhere, flies before the eyes of everybody and touches no plank. */
    @Test
    void theBeastLeapsAcrossTheBowAndNotThroughTheBoat() {
        Set<Water> waters = EnumSet.complementOf(EnumSet.of(Water.CALM));
        for (Water water : waters) {
            Giant beast = Ambush.beast(water);
            for (Boat boat : Boat.values()) {
                if (boat.sails(water)) {
                    continue;
                }
                BoatLook look = BoatLook.of(boat);
                for (int side : new int[] {-1, 1}) {
                    for (double yaw = 0; yaw < 360; yaw += 72) {
                        Hull hull = new Hull(look.length(), look.width(), (x, z) -> false, -200, -90, yaw);
                        Ambush ambush = Ambush.of(hull, look.length(), water, side);
                        String where = beast + " and " + boat + " at " + yaw;
                        assertTrue(
                                top(beast, ambush.leaps(0, 0)) < Beast.SURFACE, where + " looks out before it leaps");
                        assertTrue(
                                top(beast, ambush.leaps(Ambush.END, 0)) < Beast.SURFACE,
                                where + " looks out at the end");
                        double highest = 0;
                        for (int tick = 0; tick <= Ambush.END; tick++) {
                            GiantRig.Pose pose = ambush.leaps(tick, tick * 0.3);
                            highest = Math.max(highest, pose.y() - Beast.SURFACE);
                            for (Matrix4f part : GiantRig.of(beast).bend(pose, 0)) {
                                Vector3f at = part.getTranslation(new Vector3f());
                                assertFalse(
                                        hull.over(pose.x() + at.x, pose.z() + at.z, 0.8),
                                        where + " leaps through the boat in tick " + tick);
                            }
                        }
                        assertTrue(highest > 3 && highest < 9, where + " leaps " + highest + " blocks high");
                        // From the side it was said to come from, and out of the shadow that has come there.
                        double[] from = ambush.from();
                        double right = (from[0] - hull.x()) * hull.rightX() + (from[1] - hull.z()) * hull.rightZ();
                        assertEquals(side, Math.signum(right), where);
                        GiantRig.Pose last = ambush.comes(1, 0);
                        assertEquals(from[0], last.x(), 1e-6, where);
                        assertEquals(from[1], last.z(), 1e-6, where);
                        assertEquals(
                                0, Math.IEEEremainder(last.heading() - ambush.heading(), Math.PI * 2), 1e-6, where);
                        GiantRig.Pose first = ambush.comes(0, 0);
                        assertTrue(Math.hypot(first.x() - hull.x(), first.z() - hull.z()) > 25, where);
                    }
                }
            }
        }
    }
}
