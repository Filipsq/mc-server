package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.DungeonMap.Node;

final class MenuLogicTest {
    @Test
    void everyDungeonHasItsOwnPlaceOnTheMapOfItsRegion() {
        for (int region = 0; region < DungeonMap.REGIONS; region++) {
            Set<Integer> taken = new HashSet<>(Set.of(MapScreen.COUNTER));
            for (int i = 0; i < DungeonMap.PER_REGION; i++) {
                int dungeon = region * DungeonMap.PER_REGION + i;
                int[] area = DungeonMap.area(dungeon);
                assertEquals(DungeonMap.slotOf(dungeon), area[0]);
                assertTrue(area[0] >= 9 && area[0] < 36, "the ring is drawn for rows 1 to 3");
                for (int slot : area) {
                    assertTrue(slot < 45, "the last row is for buttons");
                    assertEquals(0, Math.abs(slot % 9 - area[0] % 9) / 2, "nothing goes over the edge of the window");
                    assertTrue(taken.add(slot), "dungeon " + dungeon + " shares slot " + slot);
                }
            }
        }
    }

    @Test
    void nodeStatesFollowProgressAndThePartner() {
        // Roster.unlocked = 7: dungeons 0..6 done, 7 is the next goal, 8+ locked.
        assertEquals(Node.DONE, DungeonMap.state(0, 7, 7, -1));
        assertEquals(Node.DONE, DungeonMap.state(6, 7, 7, -1));
        assertEquals(Node.NEXT, DungeonMap.state(7, 7, 7, -1));
        assertEquals(Node.LOCKED, DungeonMap.state(8, 7, 7, -1));
        // The partner has only unlocked dungeon 3.
        assertEquals(Node.DONE, DungeonMap.state(3, 7, 7, 3));
        assertEquals(Node.BLOCKED, DungeonMap.state(4, 7, 7, 3));
        assertEquals(Node.LOCKED, DungeonMap.state(9, 7, 7, 3));
        // After the last dungeon everything is done.
        assertEquals(Node.DONE, DungeonMap.state(49, 49, 50, -1));
        assertEquals(Node.NEXT, DungeonMap.state(49, 49, 49, -1));
        assertTrue(DungeonMap.startable(7, 7, -1));
        assertFalse(DungeonMap.startable(8, 7, -1));
        assertFalse(DungeonMap.startable(5, 7, 4));
        assertFalse(DungeonMap.startable(-1, 7, -1));
        assertTrue(DungeonMap.boss(4));
        assertFalse(DungeonMap.boss(5));
    }

    @Test
    void pagesOpenAtTheNextGoalAndStayOnTheMap() {
        assertEquals(0, DungeonMap.defaultPage(0));
        assertEquals(1, DungeonMap.defaultPage(5));
        assertEquals(9, DungeonMap.defaultPage(49));
        assertEquals(7, DungeonMap.defaultSelection(1, 7));
        assertEquals(4, DungeonMap.defaultSelection(0, 7));
        assertEquals(-1, DungeonMap.defaultSelection(2, 7));
        assertEquals(0, DungeonMap.turn(0, -1));
        assertEquals(9, DungeonMap.turn(9, 1));
        assertEquals(4, DungeonMap.turn(3, 1));
        assertArrayEquals(new int[] {2, 3}, DungeonMap.eggsUnlockedBy(0));
        assertArrayEquals(new int[] {98, 99}, DungeonMap.eggsUnlockedBy(48));
        assertEquals(0, DungeonMap.eggsUnlockedBy(49).length);
    }

    @Test
    void compassCooldownBlocksSpamPerPlayer() {
        TeleportCooldown cooldown = new TeleportCooldown(2000);
        UUID a = UUID.randomUUID(), b = UUID.randomUUID();
        assertTrue(cooldown.tryUse(a, 10_000));
        assertFalse(cooldown.tryUse(a, 11_000));
        assertEquals(1000, cooldown.remaining(a, 11_000));
        assertTrue(cooldown.tryUse(b, 11_000), "another player is not slowed down");
        assertTrue(cooldown.tryUse(a, 12_000));
        cooldown.forget(a);
        assertEquals(0, cooldown.remaining(a, 12_500));
        assertEquals(1, TeleportCooldown.seconds(1));
        assertEquals(2, TeleportCooldown.seconds(1001));
    }

    @Test
    void eggChancesMatchTheHatchAndFitUnderTheirSlot() {
        for (int egg = 0; egg < Atlas.EGGS; egg++) {
            double sum = 0;
            for (int i = 0; i < Atlas.RESULTS; i++) {
                double chance = EggScreen.chance(egg, i, 0, 4);
                sum += chance;
                String text = EggScreen.percent(chance);
                assertTrue(MenuArt.width(text.replace("%", ""), false) <= 17, text);
                for (char c : text.toCharArray()) assertTrue(MenuArt.CHARSET.indexOf(c) >= 0, text);
            }
            assertEquals(100, sum, 1e-9);
            assertEquals(100, EggScreen.chance(egg, 2, 29, 2));
            assertEquals(0, EggScreen.chance(egg, 4, 29, 2));
        }
        assertEquals("53%", EggScreen.percent(53.23));
        assertEquals("4.4%", EggScreen.percent(4.42));
        assertEquals("0.1%", EggScreen.percent(0.001));
        assertEquals("1%", EggScreen.percent(1.0));
        assertEquals(0, EggScreen.pips(0));
        assertEquals(5, EggScreen.pips(15));
        assertEquals(9, EggScreen.pips(29));
    }

    @Test
    void trialTextsUseTheRealRewards() {
        assertEquals(200, Challenge.NIGHTMARE.guildPoints(0));
        assertEquals(690, Challenge.NIGHTMARE.guildPoints(49));
        assertEquals(250, Challenge.RAID.guildPoints(49));
        assertEquals(92, Challenge.RUSH.guildPoints(4));
        assertEquals(4, Challenge.TRIALS.size());
        for (Challenge trial : Challenge.TRIALS) {
            assertFalse(trial.rules().isEmpty());
            assertFalse(trial.rewards().isEmpty());
        }
        assertTrue(String.join(" ", Challenge.NIGHTMARE.rules()).contains("200%"));
    }

    @Test
    void statisticsCountOnlySavedData() {
        Roster roster = new Roster();
        roster.xp[3] = 10;
        roster.stars[3] = Roster.MAX_STARS;
        roster.gems = 777;
        LegendStats stats = LegendStats.of(roster, 12, level -> level < 3 ? 400 : 0, 2, 20, 0, 50);
        assertEquals(12, stats.completed());
        assertEquals(3, stats.records());
        assertEquals(2, stats.owned(), "the starter guard and one more");
        assertEquals(1, stats.eclipse());
        assertEquals(777, stats.gems());
    }

    /** The title bar has room for a line of text; no region's name may run past its frame. */
    @Test
    void stationTitlesFitTheirBar() {
        for (int page = 0; page < 11; page++) {
            for (int station : new int[] {StationScreen.RECORDS, StationScreen.GALLERY}) {
                if (page == 10 && station != StationScreen.GALLERY) continue;
                String label = StationScreen.label(station, page);
                assertTrue(Tooltip.width(label) <= StationScreen.LABEL_WIDTH, label);
            }
        }
        assertEquals("112s", StationScreen.seconds(448));
        assertEquals("63.5s", StationScreen.seconds(254));
    }

    @Test
    void digitWidthsMatchThePack() {
        assertEquals(29, MenuArt.width("12/50", false));
        assertEquals(17, MenuArt.width("4.4%", true));
        assertEquals(24, MenuArt.width("20/20", true));
        assertEquals(0, MenuArt.width("", false));
        assertArrayEquals(new int[] {9, 10, 18, 19, 27, 28}, MenuScreen.rect(9, 28));
    }
}
