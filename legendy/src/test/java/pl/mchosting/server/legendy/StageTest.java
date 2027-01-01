package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** The hatching stage: it fits where the player stands, and all of its show can be drawn. */
final class StageTest {
    private static final Path PACK = Path.of("..", "resourcepack", "pack", "assets", "mchosting");
    private static final int[] COUNTS = {1, 4, 10};

    private static StageScript show(int egg, List<Hatchling> cast) {
        boolean ultimate = egg == UltimateEgg.ID;
        return new StageScript(
                egg,
                ultimate ? UltimateEgg.NAME : "Jajo Iskier",
                ultimate ? UltimateEgg.COLOURS : new int[] {0x2288AA, 0xFF7788, 0xFFFFFF},
                cast,
                3);
    }

    private static List<Hatchling> cast(int egg, int count, Random dice) {
        return IntStream.range(0, count)
                .mapToObj(i -> egg == UltimateEgg.ID && dice.nextBoolean()
                        ? Hatchling.crystals(UltimateEgg.GEMS)
                        : Hatchling.of(dice.nextInt(Roster.NAMES.length), dice.nextBoolean(), dice.nextInt(20)))
                .toList();
    }

    private static List<StageScript> shows() {
        Random dice = new Random(3);
        List<StageScript> shows = new ArrayList<>();
        for (int egg : new int[] {0, 34, 99, UltimateEgg.ID})
            for (int count : COUNTS) shows.add(show(egg, cast(egg, count, dice)));
        return shows;
    }

    // ---- the place ----

    @Test
    void whereThereIsRoomTheStageStandsOnTheGroundInFrontOfThePlayer() {
        for (int count : COUNTS) {
            StageLayout layout = StageLayout.of(count);
            var place = StageFit.find(layout, 1.62, (turn, x, y) -> 100);
            assertEquals(0, place.turn(), "no reason to turn away");
            assertTrue(place.share() * layout.floor() < 1.62, "over the ground");
            assertTrue(place.share() * layout.floor() > 1.62 * .85, "but not in the air");
        }
    }

    @Test
    void theStageNeverReachesIntoAWall() {
        // A wall across the look, straight or askew: free along a look until it meets the plane.
        for (int count : COUNTS)
            for (double far : new double[] {.5, 1, 2, 3.5, 6})
                for (double askew : new double[] {-1.2, -.5, 0, .4, 1.2}) {
                    StageLayout layout = StageLayout.of(count);
                    StageFit.Free wall = (turn, x, y) -> {
                        double angle = Math.toRadians(turn) + askew;
                        double toWall = Math.cos(angle) - x * Math.sin(angle);
                        return toWall <= 0 ? 100 : far / toWall;
                    };
                    var place = StageFit.find(layout, 1.62, wall);
                    if (place.share() <= StageFit.LEAST) continue;
                    for (float x = -1.4f; x <= 1.4f; x += .07f)
                        for (float y = -.75f; y <= .75f; y += .05f)
                            assertTrue(
                                    place.share() * layout.depth(x, y) <= wall.at(place.turn(), x, y),
                                    count + " eggs, wall at " + far + "/" + askew + ": " + place);
                }
    }

    @Test
    void withTheirNoseAtAWallThePlayerIsTurnedToWhereThereIsRoom() {
        StageLayout layout = StageLayout.of(10);
        var place = StageFit.find(layout, 1.62, (turn, x, y) -> Math.abs(turn) < 70 ? .3 : 30);
        assertTrue(Math.abs(place.turn()) > 70 && Math.abs(place.turn()) < 90, "the nearest free way: " + place);
        assertTrue(place.share() > .3);
        // In a hole there is no better way, so nobody is turned round for nothing.
        assertEquals(new StageFit.Place(StageFit.LEAST, 0), StageFit.find(layout, 1.62, (turn, x, y) -> .1));
    }

    @Test
    void aSmallerAndNearerStageLooksTheSame() {
        StageView view = new StageView(9);
        StagePose pose = view.card(.4f, -.3f, 4, 1.5f);
        StagePose near = pose.near(.2f);
        Vector3f corner = new Vector3f(.5f, .5f, 0);
        Vector3f here = corner(pose, corner), there = corner(near, corner);
        assertTrue(view.seen(here).equals(view.seen(there).mul(1, 1, 5), 1e-4f));
    }

    /** Fiq 2027-01-02: "animacja skrzynek i jajek ma takie czarne nie zajmuje pełnego ekranu". */
    @Test
    void theDarkReachesBeyondTheWidestScreen() throws java.io.IOException {
        // FOV 110 on a screen of 21:9 sees 3.4 to each side and 1.43 up, for one block ahead.
        var model = com.google.gson.JsonParser.parseString(Files.readString(
                Path.of("../resourcepack/pack/assets/mchosting/models/item/legendy/scena/rama3.json")));
        float left = 0, top = 0;
        for (var element : model.getAsJsonObject().getAsJsonArray("elements")) {
            var from = element.getAsJsonObject().getAsJsonArray("from");
            var to = element.getAsJsonObject().getAsJsonArray("to");
            left = Math.min(left, (from.get(0).getAsFloat() - 8) / 16);
            top = Math.max(top, (to.get(1).getAsFloat() - 8) / 16);
        }
        for (StageScript show : shows()) {
            StageProp frame = show.props().stream()
                    .filter(prop -> prop.looks().at(prop.from()) instanceof StageProp.Model look
                            && look.name().startsWith(StageScript.FRAME_NAME))
                    .findFirst()
                    .orElseThrow();
            Vector3f seen = show.layout.view().seen(corner(frame.motion().at(10), new Vector3f(left, top, 0)));
            assertTrue(seen.x < -3.5f && seen.y > 1.5f, "the corner of the dark is at " + seen);
            assertTrue(frame.from() == 0 && frame.to() >= show.end, "dark all the time");
        }
    }

    private static Vector3f corner(StagePose pose, Vector3f corner) {
        return new Matrix4f()
                .translate(pose.at())
                .rotate(pose.turn())
                .scale(pose.size())
                .rotate(pose.before())
                .transformPosition(new Vector3f(corner));
    }

    @Test
    void aLookMeetsABallInFrontOfItAndNoOther() {
        Vector3f way = new Vector3f(0, 0, -2);
        assertEquals(2, StageFit.meets(way, new Vector3f(0, 0, -5), 1), 1e-6);
        assertEquals(Double.POSITIVE_INFINITY, StageFit.meets(way, new Vector3f(0, 0, 5), 1));
        assertEquals(Double.POSITIVE_INFINITY, StageFit.meets(way, new Vector3f(1.1f, 0, -5), 1));
        assertEquals(0, StageFit.meets(way, new Vector3f(0, 0, -.5f), 1), 1e-6);
    }

    // ---- the show ----

    @Test
    void everyPoseOfEveryDisplayCanBeDrawn() {
        for (StageScript show : shows())
            for (StageProp prop : show.props()) {
                assertTrue(prop.from() >= 0 && prop.from() < prop.to(), "is there for a while");
                for (int t = prop.from(); t <= prop.to() + StageScript.STEP; t++) {
                    StagePose pose = prop.motion().at(t);
                    String what = prop.looks().at(Math.min(t, prop.to() - 1)) + " at " + t;
                    assertTrue(pose.at().isFinite() && pose.size().isFinite(), what);
                    for (Quaternionf q : List.of(pose.turn(), pose.before()))
                        assertTrue(q.isFinite() && Math.abs(q.lengthSquared() - 1) < .01, what + " turns " + q);
                    // The game cannot light a model that is flat to nothing.
                    for (int axis = 0; axis < 3; axis++) assertTrue(pose.size().get(axis) != 0, what);
                    assertTrue(pose.at().length() < 40, what + " stays on the stage");
                }
            }
    }

    @Test
    void theShowIsShortAndNotTooMuchForAClient() {
        for (StageScript show : shows()) {
            assertTrue(show.end <= 150, "a player waits " + show.end + " ticks");
            for (int t = 0; t <= show.end; t++) {
                int now = t;
                long there = show.props().stream()
                        .filter(prop -> prop.from() <= now && now < prop.to())
                        .count();
                assertTrue(there <= 360, there + " displays at " + t);
            }
        }
    }

    @Test
    void nobodyLearnsWhatHatchesBeforeTheBurst() {
        for (StageScript show : shows())
            for (StageProp prop : show.props())
                if (prop.looks().at(prop.from()) instanceof StageProp.Model(String name, int color)
                        && !name.contains("egg")
                        && (name.startsWith("legendy/split/") || name.startsWith("legendy/h")))
                    assertTrue(prop.from() >= show.burst, name + " from " + prop.from());
    }

    @Test
    void skippingLeadsToTheBurstFirstAndThenToTheEnd() {
        StageScript show = show(34, cast(34, 4, new Random(1)));
        assertEquals(show.burst - 2, show.skip(5));
        assertEquals(show.burst, show.skip(show.burst), "the burst itself is not to be missed");
        assertEquals(show.burst + 10, show.skip(show.burst + 10));
        assertEquals(show.end, show.skip(show.burst + 30));
    }

    @Test
    void everyModelAndLetterOfTheShowIsInThePack() throws Exception {
        assumeTrue(Files.isDirectory(PACK), "resource pack not found next to the module");
        Set<String> missing = new TreeSet<>();
        for (StageScript show : shows())
            for (StageProp prop : show.props())
                for (int t = prop.from(); t < prop.to(); t++)
                    switch (prop.looks().at(t)) {
                        case StageProp.Model model -> {
                            if (!Files.isRegularFile(PACK.resolve("items/" + model.name() + ".json")))
                                missing.add(model.name());
                        }
                        case StageProp.Words words -> {
                            if (!Files.isRegularFile(PACK.resolve("font/" + words.font() + ".json")))
                                missing.add(words.font());
                            assertFalse(words.text().isEmpty());
                        }
                    }
        // Both halves of every egg, and a whole companion for everybody who can hatch.
        for (int egg = 0; egg < HatcheryInfo.EGGS; egg++)
            for (int half = 0; half < 2; half++) {
                String name = "items/legendy/scena/" + (half == 0 ? "gora/" : "dol/") + egg + ".json";
                if (!Files.isRegularFile(PACK.resolve(name))) missing.add(name);
            }
        assertEquals(Set.of(), missing);
    }

    @Test
    void everyNameCanBeWrittenAndFitsItsPlate() {
        Set<String> bad = new TreeSet<>();
        for (int hero = 0; hero < Roster.NAMES.length; hero++) {
            Hatchling guest = Hatchling.of(hero, false, 12);
            check(bad, StageText.LARGE, guest.name());
            check(bad, StageText.MIDDLE, guest.call());
            check(bad, StageText.SMALL, guest.title());
            check(bad, StageText.SMALL, guest.about());
            check(bad, StageText.SMALL, Hatchling.of(hero, true, 0).about());
        }
        check(bad, StageText.MIDDLE, Hatchling.crystals(UltimateEgg.GEMS).call());
        check(bad, StageText.SMALL, Hatchling.crystals(UltimateEgg.GEMS).title());
        for (int egg = 0; egg < HatcheryInfo.EGGS; egg++)
            check(bad, StageText.MIDDLE, HatcheryInfo.of(egg, 0, 50).name());
        check(bad, StageText.MIDDLE, UltimateEgg.NAME);
        for (int count : COUNTS) check(bad, StageText.NUMBERS, "×" + count);
        assertEquals(Set.of(), bad, "letters without a picture");
    }

    private static void check(Set<String> bad, String font, String text) {
        for (char c : text.toCharArray())
            if (StageText.width(font, String.valueOf(c)) <= 0) bad.add(font + " " + c + " of " + text);
    }

    @Test
    void ranksAreWrittenInTheGenderOfTheName() {
        assertEquals("ZWYKŁA", Hatchling.rank(0, true));
        assertEquals("ZWYKŁY", Hatchling.rank(0, false));
        assertTrue(Stream.of("Pszczoła", "Łowczyni", "Sowa").allMatch(Hatchling::she));
        assertTrue(Stream.of("Łowca", "Żółw", "Mnich").noneMatch(Hatchling::she));
    }
}
