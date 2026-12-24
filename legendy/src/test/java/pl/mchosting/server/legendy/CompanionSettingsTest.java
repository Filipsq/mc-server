package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.CompanionSettings.Around;
import pl.mchosting.server.legendy.CompanionSettings.Bulk;
import pl.mchosting.server.legendy.CompanionSettings.Own;
import pl.mchosting.server.legendy.vfx.Quality;

class CompanionSettingsTest {
    private static final CompanionSettings USUAL = CompanionSettings.USUAL;

    @Test
    void nothingSavedIsTheUsual() {
        assertEquals(USUAL, CompanionSettings.read(0));
        assertEquals(0, USUAL.save());
    }

    @Test
    void everyChoiceIsSavedAndReadAgain() {
        for (CompanionChoice first : CompanionChoice.values())
            for (CompanionChoice second : CompanionChoice.values()) {
                CompanionSettings settings = second.press(first.press(USUAL));
                assertEquals(settings, CompanionSettings.read(settings.save()), first + " and " + second);
            }
    }

    @Test
    void aClickLightsItsButtonAndOnlyOneOfARow() {
        for (CompanionChoice choice : CompanionChoice.values()) {
            CompanionSettings settings = choice.press(USUAL);
            assertEquals(!choice.switches(), choice.on(settings, Quality.HIGH), choice.toString());
            int lit = 0;
            for (CompanionChoice other : CompanionChoice.values())
                if (other.slots()[0] / 9 == choice.slots()[0] / 9 && other.on(settings, Quality.HIGH)) lit++;
            assertEquals(choice.switches() ? 3 : 1, lit, choice.toString());
        }
    }

    @Test
    void theButtonsDoNotShareASlot() {
        Set<Integer> slots = new HashSet<>();
        for (CompanionChoice choice : CompanionChoice.values())
            for (int slot : choice.slots()) assertTrue(slot < 45 && slots.add(slot), choice + " " + slot);
    }

    @Test
    void effectsFollowTheOthersUntilChosenAndAreFewerWithABoss() {
        assertEquals(Quality.ULTRA, USUAL.effects(Quality.ULTRA, false));
        assertEquals(Quality.HIGH, USUAL.effects(Quality.ULTRA, true));
        assertEquals(Quality.ULTRA, USUAL.gentle(false).effects(Quality.ULTRA, true));
        assertEquals(Quality.LOW, USUAL.with(Quality.LOW).effects(Quality.ULTRA, true));
    }

    @Test
    void ownCompanionsAreShownAsTheirPlayerWants() {
        assertTrue(USUAL.shows(true, false, 5, false));
        assertFalse(USUAL.with(Own.CASTING).shows(true, false, 5, true));
        assertTrue(USUAL.with(Own.CASTING).shows(true, true, 5, true));
        assertFalse(USUAL.with(Own.NEVER).shows(true, true, 5, false));
        assertTrue(USUAL.with(Own.NEVER).shows(false, false, 5, false), "those of others stay");
    }

    @Test
    void companionsOfOthersGoWhenTheyAreFarAway() {
        assertTrue(USUAL.shows(false, false, 47, false));
        assertFalse(USUAL.shows(false, false, 49, false));
        assertFalse(USUAL.shows(false, false, 44, true), "not back and forth at the edge");
        assertTrue(USUAL.shows(false, false, 39, true));
        assertFalse(USUAL.with(Around.PLAYERS).shows(false, true, 3, false));
        assertFalse(USUAL.with(Around.NOBODY).shows(false, true, 3, false));
        assertTrue(USUAL.with(Around.NOBODY).shows(true, false, 3, false), "their own stay");
    }

    @Test
    void whoHidTheCompanionsOfOthersBeforeStillSeesPlayersOnly() {
        assertEquals(USUAL.with(Around.PLAYERS), CompanionSettings.read(1 << 4));
    }

    @Test
    void theEyeGoesThroughAllThreeChoices() {
        assertEquals(Around.PLAYERS, Around.ALL.next());
        assertEquals(Around.NOBODY, Around.PLAYERS.next());
        assertEquals(Around.ALL, Around.NOBODY.next());
    }

    @Test
    void solidOnesDoNotYieldToTheirOwnPlayerOnly() {
        assertTrue(USUAL.yields(true));
        assertFalse(USUAL.with(Own.SOLID).yields(true));
        assertTrue(USUAL.with(Own.SOLID).yields(false));
        assertFalse(USUAL.camera(false).yields(false));
    }

    @Test
    void aWishChangesTheSizeAndTheFightStillLimitsIt() {
        for (int hero = 0; hero < Roster.NAMES.length; hero++) {
            double usual = CompanionScale.size(hero, 5, false).height(),
                    small =
                            CompanionScale.size(hero, 5, false, Bulk.SMALL.share)
                                    .height(),
                    large =
                            CompanionScale.size(hero, 5, false, Bulk.LARGE.share)
                                    .height();
            assertEquals(usual * .75, small, 1e-6);
            assertEquals(usual * 1.15, large, 1e-6);
            assertTrue(CompanionScale.of(hero, 5, true, Bulk.LARGE.share) <= Bulk.LARGE.share);
            assertTrue(CompanionScale.of(hero, 5, true, Bulk.SMALL.share) <= CompanionScale.of(hero, 5, true));
        }
    }
}
