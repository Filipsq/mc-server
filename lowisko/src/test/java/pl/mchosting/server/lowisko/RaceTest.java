package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** What is remembered of a race and what it pays; the way along the gates is in {@link TrackTest}. */
class RaceTest {

    private static final long DAY = 20_000;

    /** A race that took so long, with gates at equal times. */
    private static List<Integer> splits(Track track, int time) {
        List<Integer> splits = new ArrayList<>();
        for (int gate = 1; gate <= track.gates.size(); gate++) {
            splits.add((int) ((long) time * gate / track.gates.size()));
        }
        return splits;
    }

    private static RaceLog.Result finish(Journal journal, Track track, int time, long day) {
        return RaceLog.finish(journal, track, splits(track, time), new RaceGhost(track), day);
    }

    @ParameterizedTest
    @EnumSource
    void theGhostSailsTheSameWay(Track track) {
        TrackTest.Sailed sailed = TrackTest.sail(track);
        String text = sailed.ghost().write();
        assertTrue(text.length() < 1_200, "letters: " + text.length());
        assertEquals("\"" + text + "\"", new JsonPrimitive(text).toString(), "JSON changes a letter");
        RaceGhost again = RaceGhost.read(track, text).orElseThrow();
        assertEquals(track.startX(), again.at(0).orElseThrow().x(), 0.01);
        RaceGhost.Pose last =
                again.at(sailed.run().ticks() - 2 * RaceGhost.BEAT).orElseThrow();
        Track.Gate finish = track.gates.getLast();
        assertEquals(0, Math.hypot(last.x() - finish.x(), last.z() - finish.z()), 9);
        assertTrue(again.at(sailed.run().ticks() + RaceGhost.BEAT).isEmpty(), "it is gone behind the finish");
    }

    @Test
    void aGhostKeepsItsPlaceForever() {
        RaceGhost ghost = new RaceGhost(Track.PORT);
        double x = Track.PORT.startX();
        for (int tick = 1; tick <= 5_000; tick++) {
            x += 0.6137;
            ghost.tick(x, Track.PORT.startZ(), 271.3);
        }
        RaceGhost again = RaceGhost.read(Track.PORT, ghost.write()).orElseThrow();
        RaceGhost.Pose pose = again.at(4_003).orElseThrow();
        assertEquals(Track.PORT.startX() + 4_003 * 0.6137, pose.x(), 0.15);
        assertEquals(271.3, pose.yaw(), 2.1);
        assertEquals(Optional.empty(), RaceGhost.read(Track.PORT, "ab"));
        assertEquals(Optional.empty(), RaceGhost.read(Track.PORT, "ab\\"));
        assertEquals(Optional.empty(), RaceGhost.read(Track.PORT, "###".repeat(RaceGhost.MOST)));
    }

    /** Somebody with a raft got more in the second race than for a day in the port, before they had raced there once. */
    @Test
    void theTracksOpenOneAfterTheOther() {
        Journal journal = new Journal();
        assertEquals(Optional.empty(), RaceLock.of(journal, Track.PORT));
        assertEquals(Optional.of(RaceLock.PLACE), RaceLock.of(journal, Track.ZATOKA));
        assertEquals(Optional.of(RaceLock.BOAT), RaceLock.of(journal, Track.FIORD));
        journal.sights.add(Island.ZATOKA.id());
        assertEquals(Optional.of(RaceLock.BEFORE), RaceLock.of(journal, Track.ZATOKA));
        RaceLog.Result slow = finish(journal, Track.PORT, RaceMedal.BRAZ.limit(Track.PORT) + 60_000, DAY);
        assertEquals(Optional.empty(), slow.medal());
        assertEquals(Optional.empty(), RaceLock.of(journal, Track.ZATOKA), "the finish is enough");
        journal.boats.add(Edge.helps(Island.FIORD.water));
        journal.sights.add(Island.FIORD.id());
        assertEquals(Optional.of(RaceLock.BEFORE), RaceLock.of(journal, Track.FIORD));
    }

    /** Nobody loses a track they have raced on before the tracks were locked. */
    @Test
    void whoeverHasATimeKeepsTheTrack() {
        Journal journal = new Journal();
        finish(journal, Track.ZATOKA, RaceMedal.ZLOTO.limit(Track.ZATOKA), DAY);
        assertEquals(Optional.empty(), RaceLock.of(journal, Track.ZATOKA));
        Journal again = Journal.read(journal.write()).journal();
        assertEquals(Optional.empty(), RaceLock.of(again, Track.ZATOKA));
    }

    @Test
    void theWindowSaysWhatARaceBringsAtOnce() {
        for (Track track : Track.values()) {
            Journal journal = new Journal();
            long all = journal.races.due(track, RaceMedal.ZLOTO);
            assertTrue(all <= track.prize * 60 / 100, "about five minutes of fishing: " + all);
            assertEquals(RaceMedal.BRAZ.shells(track), journal.races.due(track, RaceMedal.BRAZ));
            finish(journal, track, RaceMedal.BRAZ.limit(track), DAY);
            long rest = journal.races.due(track, RaceMedal.ZLOTO);
            assertEquals(all - RaceMedal.BRAZ.shells(track), rest);
            assertEquals(0, journal.races.due(track, RaceMedal.BRAZ));
            assertEquals(
                    rest,
                    finish(journal, track, RaceMedal.ZLOTO.limit(track), DAY).shells());
        }
    }

    @Test
    void everyMedalIsPaidOnce() {
        Journal journal = new Journal();
        Track track = Track.FIORD;
        RaceLog.Result first = finish(journal, track, RaceMedal.SREBRO.limit(track), DAY);
        assertEquals(List.of(RaceMedal.BRAZ, RaceMedal.SREBRO), first.fresh());
        long due = RaceMedal.BRAZ.shells(track) + RaceMedal.SREBRO.shells(track);
        assertEquals(due, first.shells());
        assertEquals(RaceLog.daily(track), first.daily());
        assertTrue(first.record());
        assertEquals(due + first.daily(), journal.purse.shells());

        RaceLog.Result slower = finish(journal, track, RaceMedal.SREBRO.limit(track) + 1, DAY);
        assertEquals(Optional.of(RaceMedal.BRAZ), slower.medal());
        assertEquals(0, slower.shells() + slower.daily());
        assertFalse(slower.record());
        assertEquals(Optional.of(RaceMedal.SREBRO), journal.races.medal(track));
        assertEquals(
                RaceMedal.SREBRO.limit(track),
                journal.races.best(track).orElseThrow().time());

        RaceLog.Result gold = finish(journal, track, RaceMedal.ZLOTO.limit(track), DAY + 1);
        assertEquals(List.of(RaceMedal.ZLOTO), gold.fresh());
        assertTrue(gold.daily() > 0, "a new day");
        assertEquals(
                0, finish(journal, track, 1_000 * track.gates.size(), DAY - 5).daily(), "the clock went back");
    }

    @Test
    void theLastGoldMedalBringsTheBoat() {
        Journal journal = new Journal();
        for (Track track : Track.values()) {
            assertFalse(journal.boats.contains(Boat.SCIGACZ));
            assertEquals(
                    track == Track.MIASTO,
                    finish(journal, track, track.par, DAY).boat());
        }
        assertTrue(journal.boats.contains(Boat.SCIGACZ));
        assertEquals(Boat.TRATWA, journal.boat, "with fish on board nobody wants to find another boat");
        assertFalse(finish(journal, Track.PORT, 40_000, DAY).boat());
    }

    @Test
    void aJournalKeepsTheRaces() {
        Journal journal = new Journal();
        finish(journal, Track.PORT, 51_230, DAY);
        TrackTest.Sailed sailed = TrackTest.sail(Track.WULKAN);
        RaceLog.finish(journal, Track.WULKAN, sailed.run().splits(), sailed.ghost(), DAY);
        journal.races.ghosts = false;
        Journal.Read read = Journal.read(journal.write());
        assertFalse(read.damaged());
        RaceLog races = read.journal().races;
        assertEquals(51_230, races.best(Track.PORT).orElseThrow().time());
        assertEquals(
                sailed.ghost().write(), races.best(Track.WULKAN).orElseThrow().ghost());
        assertEquals(
                sailed.run().splits(), races.best(Track.WULKAN).orElseThrow().splits());
        assertEquals(2, races.golds());
        assertFalse(races.ghosts || races.daily(DAY));
        assertTrue(races.daily(DAY + 1));
        assertFalse(Journal.read("{\"version\":2}").damaged(), "before the races");
    }

    @Test
    void theTableKeepsTheTenFastest() {
        RaceRecords records = new RaceRecords();
        for (int i = 0; i < 12; i++) {
            Optional<Integer> place = records.put(Track.PORT, new UUID(1, i), "Gracz" + i, 60_000 + i * 100);
            assertEquals(i < 10 ? Optional.of(i + 1) : Optional.empty(), place);
        }
        assertEquals(Optional.empty(), records.put(Track.PORT, new UUID(1, 3), "Gracz3", 60_300));
        assertEquals(Optional.of(1), records.put(Track.PORT, new UUID(1, 3), "Nowy_Nick", 59_000));
        assertEquals(Optional.of(2), records.put(Track.PORT, new UUID(2, 0), "Szybki", 59_000), "the first one stays");
        RaceRecords again = new RaceRecords();
        again.restore(records.write().orElseThrow());
        assertEquals(records.of(Track.PORT), again.of(Track.PORT));
        assertEquals(10, again.of(Track.PORT).size());
        assertEquals("Nowy_Nick", again.of(Track.PORT).getFirst().name());
        assertEquals(Optional.empty(), records.write(), "nothing is new");
        assertEquals(List.of(), again.of(Track.FIORD));
    }

    @Test
    void whoeverComesBackThroughAMissedGateGoesOn() {
        Track track = Track.PORT;
        RaceRun run = new RaceRun(track);
        Track.Gate gate = track.gates.getFirst();
        double besideX = -gate.aheadZ() * 9;
        double besideZ = gate.aheadX() * 9;
        run.step(gate.x() - gate.aheadX() + besideX, gate.z() - gate.aheadZ() + besideZ);
        assertEquals(
                RaceRun.Event.MISSED, run.step(gate.x() + gate.aheadX() + besideX, gate.z() + gate.aheadZ() + besideZ));
        assertTrue(run.missed());
        run.step(gate.x() + gate.aheadX(), gate.z() + gate.aheadZ());
        assertEquals(RaceRun.Event.GATE, run.step(gate.x() - gate.aheadX(), gate.z() - gate.aheadZ()));
        assertFalse(run.missed());
        assertEquals(1, run.passed());
        assertEquals(List.of(175), run.splits(), "in the middle of the fourth tick");
    }

    @Test
    void theGhostNeverLiesInTheOwnBoat() {
        assertFalse(RaceShow.clear(0, 0, 5), "right before the bow, to the south");
        assertFalse(RaceShow.clear(0, 1, -6), "right behind");
        assertTrue(RaceShow.clear(0, 0, 9), "a boat ahead");
        assertTrue(RaceShow.clear(0, 3, 0), "side by side");
        assertFalse(RaceShow.clear(90, -5, 1), "before the bow, to the west");
        assertTrue(RaceShow.clear(90, -5, 3), "ahead and beside");
        assertFalse(RaceShow.clear(90, -200, 0), "too far to be seen");
    }

    @Test
    void theFinishTellsWhatIsMissing() {
        Journal journal = new Journal();
        Track track = Track.PORT;
        int gold = RaceMedal.ZLOTO.limit(track);
        assertEquals(
                "<white><b>0:55,81</b> <gray>Do <#ffc93c>złota</#ffc93c> brakuje 1,25 s",
                Races.under(finish(journal, track, gold + 1_250, DAY)));
        assertEquals(
                "<white><b>0:55,06</b> <#6beb6b>Nowy rekord! <gray>Do <#ffc93c>złota</#ffc93c> 0,50 s",
                Races.under(finish(journal, track, gold + 500, DAY)));
        assertEquals(
                "<white><b>0:52,56</b> <#6beb6b>Nowy rekord!", Races.under(finish(journal, track, gold - 2_000, DAY)));
        assertEquals(
                "<white><b>0:53,56</b> <gray>Do rekordu brakuje 1,00 s",
                Races.under(finish(journal, track, gold - 1_000, DAY)));
    }

    @Test
    void timesAreEasyToRead() {
        assertEquals("0:48,35", RaceRun.clock(48_359));
        assertEquals("1:05,02", RaceRun.clock(65_020));
        assertEquals("-0,31", RaceRun.difference(-310));
        assertEquals("+12,04", RaceRun.difference(12_040));
        assertEquals(Optional.empty(), RaceMedal.of(Track.PORT, 300_000));
        assertEquals(Optional.empty(), RaceMedal.after(Optional.of(RaceMedal.ZLOTO)));
    }
}
