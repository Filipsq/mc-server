package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.HatchTimeline.Phase;

final class HatcheryTest {
    private static String plain(List<String> lines) {
        return String.join("\n", lines).replaceAll("<[^>]+>", "");
    }

    @Test
    void anUnlockedEggSaysItsNameRegionNumberPriceAndTheClick() {
        // Egg 12: the third egg of Kraina Lodu, opened by dungeon 12.
        var egg = HatcheryInfo.of(12, 1000, 12);
        assertTrue(egg.unlocked());
        assertTrue(egg.ready());
        String text = plain(HatcheryInfo.lines(egg, HatcheryInfo.HINT));
        assertTrue(text.contains("Jajo " + Atlas.SIGILS[2]), text);
        assertTrue(text.contains("Kraina Lodu • Jajko 3 z 5"), text);
        assertTrue(text.contains("◆ " + Atlas.cost(12)), text);
        assertTrue(text.contains("✓ Odblokowane"), text);
        assertTrue(text.contains("PPM: otwórz okno jajka"), text);
        assertFalse(text.contains("Brakuje"), text);
        assertFalse(text.contains("🔒"), text);
    }

    @Test
    void aLockedEggSaysExactlyWhichDungeonToComplete() {
        // Egg 12 needs 12 unlocked dungeons, so the 12th dungeon has to be completed.
        var egg = HatcheryInfo.of(12, 5000, 11);
        assertFalse(egg.unlocked());
        assertEquals("Ukończ loch 12 • Krypta • Kraina Lodu", egg.requirement());
        String text = plain(HatcheryInfo.lines(egg, null));
        assertTrue(text.contains("🔒 Zablokowane"), text);
        assertTrue(text.contains("Ukończ loch 12 • Krypta • Kraina Lodu"), text);
        assertFalse(text.contains("PPM"), text);
        assertTrue(HatcheryInfo.of(12, 5000, 12).unlocked());
        // The lock follows the rule of the hatch itself for every egg and every progress.
        for (int id = 0; id < HatcheryInfo.EGGS; id++)
            for (int unlocked = 0; unlocked < 50; unlocked++) {
                Roster r = new Roster();
                r.unlocked = unlocked;
                r.gems = 1_000_000;
                boolean hatches = r.hatch(id, new java.util.Random(1)) >= 0;
                assertEquals(hatches, HatcheryInfo.of(id, r.gems, unlocked).unlocked(), id + " at " + unlocked);
            }
        // The first egg is open from the start and needs no dungeon.
        assertEquals("", HatcheryInfo.of(0, 0, 0).requirement());
        // The dungeon named in the requirement is the one whose victory opens the egg.
        for (int id = 1; id < HatcheryInfo.EGGS; id++) {
            Roster r = new Roster();
            r.unlocked = HatcheryInfo.of(id, 0, 0).dungeon();
            assertFalse(HatcheryInfo.of(id, 0, r.unlocked).unlocked());
            r.reward(HatcheryInfo.of(id, 0, 0).dungeon(), true);
            assertTrue(HatcheryInfo.of(id, 0, r.unlocked).unlocked(), "egg " + id);
        }
    }

    @Test
    void aPlayerWhoIsTooPoorSeesHowMuchIsMissing() {
        int cost = Atlas.cost(40);
        var egg = HatcheryInfo.of(40, cost - 450, 49);
        assertEquals(450, egg.missing());
        assertFalse(egg.ready());
        assertTrue(plain(HatcheryInfo.lines(egg, HatcheryInfo.HINT)).contains("Brakuje Ci 450 kryształów"));
        assertEquals("Brakuje Ci 1 kryształu", HatcheryInfo.missing(1));
        assertEquals(0, HatcheryInfo.of(40, cost, 49).missing());
        // A locked egg talks about the dungeon first, not about crystals.
        assertFalse(plain(HatcheryInfo.lines(HatcheryInfo.of(40, 0, 0), null)).contains("Brakuje"));
    }

    @Test
    void chancesAreTheRealOnesAndSumToAHundred() {
        for (int egg = 0; egg < HatcheryInfo.EGGS; egg++) {
            for (int pity : new int[] {0, 12, 28, 29}) {
                double sum = 0;
                for (int i = 0; i < Atlas.RESULTS; i++) sum += HatcheryInfo.chance(egg, i, pity, 2);
                assertEquals(100, sum, 1e-9, "egg " + egg + " pity " + pity);
            }
            // The numbers match what Atlas.pick does with every possible roll.
            int[] hits = new int[Atlas.RESULTS];
            for (int roll = 0; roll < Atlas.ROLLS; roll += 700) hits[Atlas.pick(egg, roll, 0)]++;
            for (int i = 0; i < Atlas.RESULTS; i++)
                assertEquals(
                        HatcheryInfo.chance(egg, i, 0, 4),
                        hits[i] * 70000.0 / Atlas.ROLLS,
                        .02,
                        "egg " + egg + " #" + i);
            assertEquals(100, HatcheryInfo.chance(egg, 4, 29, 4));
            assertEquals(100, HatcheryInfo.chance(egg, 1, 29, 1));
        }
        assertEquals("0.001%", HatcheryInfo.exact(0.001));
        assertEquals("30%", HatcheryInfo.exact(30));
    }

    @Test
    void previousAndNextWalkThroughAllEggsAcrossRegions() {
        Set<Integer> seen = new HashSet<>();
        int egg = 0;
        for (int i = 0; i < HatcheryInfo.EGGS; i++) {
            assertTrue(seen.add(egg));
            assertEquals(egg, HatcheryInfo.previous(HatcheryInfo.next(egg)));
            egg = HatcheryInfo.next(egg);
        }
        assertEquals(0, egg);
        assertEquals(5, HatcheryInfo.next(4));
        assertEquals(4, HatcheryInfo.previous(5));
        assertEquals(HatcheryInfo.EGGS - 1, HatcheryInfo.previous(0));
    }

    @Test
    void theCurrentRegionAndTheNewEggsFollowTheProgress() {
        assertEquals(0, HatcheryInfo.currentRegion(0));
        assertEquals(0, HatcheryInfo.currentRegion(4));
        assertEquals(1, HatcheryInfo.currentRegion(5));
        assertEquals(9, HatcheryInfo.currentRegion(49));
        assertEquals(9, HatcheryInfo.currentRegion(50));
        assertEquals(49, HatcheryInfo.newest(49));
        assertEquals(List.of(12), HatcheryInfo.fresh(11, 12));
        assertEquals(List.of(), HatcheryInfo.fresh(12, 12));
        assertEquals(List.of(1, 2), HatcheryInfo.fresh(0, 2));
        for (int unlocked = 0; unlocked < 50; unlocked++)
            assertTrue(
                    HatcheryInfo.of(HatcheryInfo.newest(unlocked), 0, unlocked).unlocked());
    }

    @Test
    void theLastEggSurvivesStoringAndOldPlayersHaveNone() {
        for (int egg = 0; egg < HatcheryInfo.EGGS; egg++)
            assertEquals(egg, HatcheryInfo.decode(HatcheryInfo.encode(egg)));
        // A player who never had the value stored reads 0: no last egg, and nothing breaks.
        assertEquals(-1, HatcheryInfo.decode(0));
        assertEquals(-1, HatcheryInfo.decode(-5));
        assertEquals(-1, HatcheryInfo.decode(HatcheryInfo.encode(HatcheryInfo.EGGS - 1) + 1));
        // What was stored while every dungeon had two eggs (1..100) leads to the egg of the same dungeon.
        for (int old = 0; old < 100; old++) assertEquals(old / 2, HatcheryInfo.decode(old + 1));
        assertEquals(0, HatcheryInfo.encode(-1));
        assertEquals(0, HatcheryInfo.encode(HatcheryInfo.EGGS));
    }

    @Test
    void oldRosterSavesStillLoadBecauseTheLastEggLivesBesideThem() {
        // Saves of the formats 1, 2 (deployed) and 4 from before the hatchery rebuild; the roster format is untouched.
        Roster v1 = Roster.load("1,150,2,6,1,0" + ",0,0".repeat(14) + ",0");
        assertEquals(150, v1.gems);
        assertEquals(2, v1.unlocked);
        Roster v2 = Roster.load("2,555,12,4,21,91,2" + ",0,0".repeat(19) + ",33,1,20,0");
        assertEquals(555, v2.gems);
        assertEquals(12, v2.unlocked);
        Roster made = new Roster();
        made.gems = 4321;
        made.unlocked = 17;
        made.pity[7] = 9;
        String v5 = "5,4321,17,0,1,0,0," + "0,0,0,".repeat(Roster.ULTIMATE - 1) + "0,0,".repeat(8) + "0,".repeat(7)
                + "9," + "0,".repeat(92) + "0";
        assertEquals(9, Roster.load(v5).pity[3]);
        // The current format counts the companions, so new ones need no new format.
        made.shells = 14;
        made.rainbow = 3;
        made.clover = 2;
        String v7 = made.save();
        assertTrue(v7.startsWith("7,4321,17,0," + Roster.NAMES.length + ","));
        assertEquals(5 + 3 * Roster.NAMES.length + 16 + 2 * Atlas.EGGS + 3 + made.team.size(), v7.split(",").length);
        assertEquals(v7, Roster.load(v7).save());
        assertEquals(14, Roster.load(v7).shells);
        assertEquals(3, Roster.load(v7).rainbow);
        assertEquals(2, Roster.load(v7).clover);
        // A format 4 save had one counter for all eggs: every egg keeps it.
        String v4 = "4,4321,17,12,1,0,0," + "0,0,0,".repeat(Roster.ULTIMATE - 1) + "0,0,".repeat(8) + "0";
        Roster old = Roster.load(v4);
        assertEquals(12, old.pity[0]);
        assertEquals(12, old.pity[49]);
    }

    @Test
    void aClickOnAColumnBoxOpensTheEggUnderTheCrosshairOrTheNearestOfThatColumn() {
        assertEquals(HatcheryInfo.EGGS, HatcheryInfo.COLUMN_COUNT);
        for (int column = 0; column < HatcheryInfo.COLUMN_COUNT; column++) {
            int[] eggs = HatcheryInfo.column(column);
            assertArrayEquals(new int[] {column}, eggs);
            for (int egg : eggs) {
                var stand = HatcheryLayout.stand(eggs[0]);
                var slot = HatcheryLayout.slot(egg);
                double ex = stand.x(), ey = 1.62, ez = stand.z();
                double dx = slot.x() - ex, dy = slot.y() + HatcheryLayout.EGG_HEIGHT / 2 - ey, dz = slot.z() - ez;
                assertEquals(egg, HatcheryInfo.aimed(column, ex, ey, ez, dx, dy, dz, 6), "egg " + egg);
                // Slightly beside the shell: still this column's egg, never a neighbour's.
                int beside = HatcheryInfo.aimed(column, ex, ey, ez, dx, dy + 2, dz, 6);
                assertEquals(column, beside, "egg " + egg);
            }
        }
        assertEquals(-1, HatcheryInfo.aimed(-1, 0, 1.6, 0, 0, 0, 1, 6));
    }

    @Test
    void shardColoursComeFromTheFileOrFromTheRegion() {
        assertArrayEquals(
                new int[] {0xAABBCC, 0xDDEEFF, 0x112233}, HatcheryColors.parse("#aabbcc, ddeeff;#112233 #445566"));
        assertArrayEquals(new int[] {0x123456}, HatcheryColors.parse("123456"));
        assertEquals(0, HatcheryColors.parse("zielony").length);
        assertEquals(0, HatcheryColors.parse(null).length);
        assertEquals(23, HatcheryColors.id("egg23"));
        assertEquals(7, HatcheryColors.id("7"));
        assertEquals(-1, HatcheryColors.id("kolor"));
        for (int egg = 0; egg < HatcheryInfo.EGGS; egg++) {
            int[] colors = HatcheryColors.of(egg);
            assertTrue(colors.length >= 1 && colors.length <= 3);
            for (int color : colors) assertTrue(color >= 0 && color <= 0xFFFFFF);
        }
        assertEquals(0x808080, HatcheryColors.mix(0x000000, 0xFFFFFF, .5));
    }

    /** The real file the egg generator wrote: every egg has its own three colours, read exactly as written. */
    @Test
    void theRealColoursFileGivesEveryEggItsShardColours() throws java.io.IOException {
        java.util.Properties file = new java.util.Properties();
        try (var in = HatcheryColors.class.getResourceAsStream(HatcheryColors.RESOURCE)) {
            assertNotNull(in, HatcheryColors.RESOURCE + " is in the plugin jar");
            file.load(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
        }
        assertEquals(UltimateEgg.ID, file.size(), "one line per model");
        HatcheryColors.load();
        for (int egg = 0; egg < HatcheryInfo.EGGS; egg++) {
            String line = file.getProperty(String.valueOf(Atlas.look(egg)));
            assertNotNull(line, "egg " + egg + " has a line");
            assertTrue(line.matches("#[0-9A-Fa-f]{6},#[0-9A-Fa-f]{6},#[0-9A-Fa-f]{6}"), "egg " + egg + ": " + line);
            int[] colors = HatcheryColors.of(egg);
            assertEquals(3, colors.length, "egg " + egg);
            String[] written = line.split(",");
            for (int i = 0; i < 3; i++)
                assertEquals(Integer.parseInt(written[i].substring(1), 16), colors[i], "egg " + egg + " colour " + i);
        }
        assertEquals(HatcheryLayout.REGIONS, HatcheryInfo.REGION_COLOR.length);
    }

    @Test
    void theHatchRunsThroughFourPhasesInOrder() {
        var one = new HatchTimeline(1);
        int end = one.end();
        assertTrue(end >= 100 && end <= 120, "5 to 6 seconds, was " + end + " ticks");
        Phase last = Phase.ACTIVATION;
        Set<Phase> seen = new HashSet<>();
        for (int tick = 0; tick <= end; tick += HatchTimeline.STEP) {
            var pose = one.pose(tick, 0);
            assertTrue(pose.phase().ordinal() >= last.ordinal(), "phases never go back");
            last = pose.phase();
            seen.add(last);
            assertFalse(pose.shell() && pose.companion(), "never the egg and the companion together");
            assertTrue(pose.light() >= 0 && pose.light() <= 15);
            assertEquals(pose.phase() == Phase.ACTIVATION || pose.phase() == Phase.TENSION, pose.shell());
            assertEquals(pose.phase() == Phase.PRESENTATION || pose.phase() == Phase.DONE, pose.companion());
        }
        assertEquals(Set.of(Phase.values()), seen);
        assertEquals(Phase.DONE, one.phase(end, 0));
        // Every moment the animation acts on falls on a sample.
        for (int t : new int[] {HatchTimeline.ACTIVATION, one.crackAt(0), one.revealAt(0), end, HatchTimeline.STAGGER})
            assertEquals(0, t % HatchTimeline.STEP);
    }

    @Test
    void theEggRisesThenRocksHarderAndCracksBeforeItBursts() {
        var one = new HatchTimeline(1);
        assertEquals(0, one.pose(0, 0).lift(), 1e-9);
        assertEquals(0, one.pose(10, 0).roll(), 1e-9);
        assertEquals(HatchTimeline.LIFT, one.pose(HatchTimeline.ACTIVATION, 0).lift(), 1e-9);
        double previous = 0;
        int cracks = 0, sounds = 0;
        boolean left = false, right = false;
        for (int tick = HatchTimeline.ACTIVATION; tick < one.crackAt(0); tick += HatchTimeline.STEP) {
            var pose = one.pose(tick, 0);
            assertTrue(Math.abs(pose.roll()) > previous, "the rocking grows");
            previous = Math.abs(pose.roll());
            left |= pose.roll() > 0;
            right |= pose.roll() < 0;
            assertTrue(pose.cracks() >= cracks, "cracks only appear");
            cracks = pose.cracks();
            if (one.cracks(tick, 0)) sounds++;
        }
        assertTrue(left && right, "rocks to both sides");
        assertEquals(HatchTimeline.CRACKS, cracks);
        assertEquals(HatchTimeline.CRACKS, sounds);
        assertTrue(Math.toDegrees(previous) <= HatchTimeline.ROCK_TO);
    }

    @Test
    void severalEggsBurstOneAfterAnotherAndSkippingNeverGoesBack() {
        var ten = new HatchTimeline(10);
        for (int i = 1; i < 10; i++) {
            assertEquals(ten.crackAt(i - 1) + HatchTimeline.STAGGER, ten.crackAt(i));
            assertEquals(Phase.TENSION, ten.phase(ten.crackAt(i) - HatchTimeline.STEP, i));
            assertEquals(Phase.PRESENTATION, ten.phase(ten.revealAt(i), i));
        }
        assertEquals(ten.revealAt(9) + HatchTimeline.PRESENTATION, ten.end());
        assertEquals(Phase.PRESENTATION, ten.phase(ten.end() - 1, 0));
        assertEquals(ten.crackAt(0) - HatchTimeline.STEP, ten.skip(0));
        assertEquals(ten.crackAt(3), ten.skip(ten.crackAt(3)));
        assertEquals(1, new HatchTimeline(0).count);
    }

    @Test
    void theResultComparesTheCompanionWithTheTeam() {
        Roster r = new Roster();
        r.gems = 100000;
        r.unlocked = 49;
        // A second owned companion, not on the team: xp set by hand, far stronger than the starter.
        int strong = 14;
        r.xp[strong] = 200;
        var c = HatcheryResult.compare(r, strong);
        assertEquals(r.power(strong), c.power());
        assertEquals(0, c.weakest());
        assertEquals(1, c.beaten());
        assertFalse(c.inTeam());
        assertTrue(c.room());
        assertTrue(c.upgrade());
        String text = plain(HatcheryResult.teamLines(r, strong));
        assertTrue(text.contains("Siła: " + r.power(strong)), text);
        assertTrue(text.contains("Silniejszy od 1 z 1"), text);
        assertTrue(text.contains("wolne miejsce"), text);
        assertEquals(Roster.TeamChange.DONE, r.equip(strong));
        assertTrue(plain(HatcheryResult.teamLines(r, strong)).contains("Jest w Twojej drużynie"));
        assertTrue(HatcheryResult.compare(r, strong).inTeam());
        // A full team: the weakest member is the one to replace.
        r.xp[1] = 1;
        r.xp[2] = 1;
        r.xp[3] = 1;
        r.equip(1);
        r.equip(2);
        assertFalse(HatcheryResult.compare(r, 3).room());
        assertFalse(plain(HatcheryResult.synergyLines(r, 3)).isEmpty());
        assertTrue(plain(HatcheryResult.synergyLines(r, 3)).contains("Trio"));
    }

    @Test
    void theDropsOfAHatchAreCountedRarestFirst() {
        var drops = HatcheryResult.drops(List.of(15, 18, 15, 29, 15), List.of(true, false, false, true, false));
        assertEquals(3, drops.size());
        assertEquals(29, drops.get(0).hero());
        assertTrue(drops.get(0).fresh());
        int total = 0;
        for (var drop : drops) total += drop.amount();
        assertEquals(5, total);
        for (int i = 1; i < drops.size(); i++)
            assertTrue(Roster.rank(drops.get(i - 1).hero())
                    >= Roster.rank(drops.get(i).hero()));
        var fifteen = drops.stream().filter(d -> d.hero() == 15).findFirst().orElseThrow();
        assertEquals(3, fifteen.amount());
        assertTrue(fifteen.fresh());
    }
}
