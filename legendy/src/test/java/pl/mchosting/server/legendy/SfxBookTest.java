package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.SfxPlan.Cue;
import pl.mchosting.server.legendy.combat.Move;
import pl.mchosting.server.legendy.combat.WeaponSpec;
import pl.mchosting.server.legendy.combat.WeaponSpec.Slot;

class SfxBookTest {
    private static final WeaponSpec HAMMER = CombatData.armory().get("terron");
    private static final WeaponSpec SWORD = CombatData.armory().get("ignar");

    private static Map<String, Object> note(Object... pairs) {
        Map<String, Object> raw = new HashMap<>(Map.of("play", "terron.uderzenie"));
        for (int i = 0; i < pairs.length; i += 2) raw.put(pairs[i].toString(), pairs[i + 1]);
        return raw;
    }

    /** A book in which the given notes are the sounds of the hammer's heavy attack (two hits). */
    private static SfxBook book(Map<String, Object> note) {
        return SfxBook.parse(Map.of(HAMMER.heavy().sfx(), List.of(note)));
    }

    private static Set<String> keys(List<Cue> cues) {
        Set<String> keys = new HashSet<>();
        for (Cue cue : cues) keys.add(cue.key());
        return keys;
    }

    @Test
    void aWhooshStartsEarlySoThatItIsLoudestOnTheBlow() {
        Move move = HAMMER.heavy();
        List<Cue> cues = book(note("beat", "contact", "start", -5, "hit", 0)).start(move, Slot.HEAVY);
        assertEquals(1, cues.size());
        assertEquals(move.impactAt(0) - 5, cues.getFirst().delay());
        // It has no time to start early when the wind-up is shorter than that: then it starts with the attack.
        cues = book(note("beat", "contact", "start", -40, "hit", 0)).start(move, Slot.HEAVY);
        assertEquals(0, cues.getFirst().delay());
        cues = book(note("beat", "move", "start", -2)).start(move, Slot.HEAVY);
        assertEquals(move.windup() - 2, cues.getFirst().delay());
        cues = book(note("beat", "prepare", "start", 3)).start(move, Slot.HEAVY);
        assertEquals(3, cues.getFirst().delay());
    }

    @Test
    void contactNotesBelongToEveryHitToOneOrToTheLast() {
        Move move = HAMMER.heavy();
        assertEquals(2, move.hits());
        Map<Object, List<Integer>> expected =
                Map.of("each", List.of(1, 1), "last", List.of(0, 1), 0, List.of(1, 0), 1, List.of(0, 1));
        expected.forEach((which, times) -> {
            SfxBook book = book(note("beat", "contact", "hit", which));
            for (int hit = 0; hit < 2; hit++)
                assertEquals(times.get(hit), book.contact(move, Slot.HEAVY, hit).size(), which + " on hit " + hit);
            assertTrue(book.start(move, Slot.HEAVY).isEmpty());
            assertTrue(book.release(move, Slot.HEAVY).isEmpty());
        });
    }

    /** An attack that hits nobody may break the ground, but never sounds like a body being hit. */
    @Test
    void hitSoundsPlayOnlyWhenAnEnemyWasHit() {
        SfxBook book = CombatData.sounds();
        for (WeaponSpec weapon : List.of(HAMMER, SWORD))
            for (Slot slot : Slot.values())
                for (int step = 0; step < (slot == Slot.BASIC ? weapon.combo().size() : 1); step++) {
                    Move move = weapon.move(slot, step);
                    Set<String> hit = keys(book.hit(weapon, move, slot, false, 0));
                    assertFalse(hit.isEmpty(), move.sfx() + " is heard on an enemy");
                    Set<String> other = keys(book.start(move, slot));
                    other.addAll(keys(book.release(move, slot)));
                    other.addAll(keys(book.burst(move, slot)));
                    for (int i = 0; i < move.hits(); i++) other.addAll(keys(book.contact(move, slot, i)));
                    assertFalse(other.isEmpty(), move.sfx() + " is heard without an enemy too");
                    for (String key : hit) assertFalse(other.contains(key), move.sfx() + ": " + key);
                }
    }

    @Test
    void followingHitsAreQuieterCriticalOnesRingOutAndAnUltimateIsForEveryone() {
        SfxBook book = CombatData.sounds();
        Cue first = book.hit(HAMMER, HAMMER.ultimate(), Slot.ULTIMATE, false, 0).getFirst();
        Cue next = book.hit(HAMMER, HAMMER.ultimate(), Slot.ULTIMATE, false, 1).getFirst();
        assertTrue(next.volume() < first.volume());
        assertTrue(first.accent());
        List<Cue> plain = book.hit(SWORD, SWORD.heavy(), Slot.HEAVY, false, 0);
        List<Cue> critical = book.hit(SWORD, SWORD.heavy(), Slot.HEAVY, true, 0);
        assertFalse(plain.getFirst().accent());
        assertEquals(plain.size() + 1, critical.size());
        assertEquals(SfxPlan.key(SWORD, "crit"), critical.getLast().key());
    }

    @Test
    void theEndOfAProjectileIsHeardOnlyWhereItHappens() {
        Move move = HAMMER.heavy();
        SfxBook wall = book(note("beat", "stuck"));
        assertEquals(1, wall.end(move, Slot.HEAVY, true).size());
        assertTrue(wall.end(move, Slot.HEAVY, false).isEmpty());
        assertTrue(wall.burst(move, Slot.HEAVY).isEmpty());
        SfxBook air = book(note("beat", "spent"));
        assertEquals(1, air.end(move, Slot.HEAVY, false).size());
        assertTrue(air.end(move, Slot.HEAVY, true).isEmpty());
    }

    @Test
    void attacksWithoutAnEntryKeepTheSoundsOfTheirWeapon() {
        SfxBook empty = SfxBook.parse(Map.of());
        assertFalse(empty.has(HAMMER.heavy()));
        assertTrue(empty.start(HAMMER.heavy(), Slot.HEAVY).isEmpty());
    }

    @Test
    void aMistakeInTheFileIsFoundWhenItIsRead() {
        for (Map<String, Object> bad : List.of(
                note("beat", "hit", "start", -1),
                note("beat", "prepare", "start", -1),
                note("beat", "contact", "start", -3, "hit", 1),
                note("beat", "contact", "start", -3),
                note("beat", "later"),
                note("pitch", 3))) assertThrows(IllegalArgumentException.class, () -> book(bad), bad.toString());
        assertThrows(IllegalArgumentException.class, () -> SfxBook.parse(Map.of("x", List.of(Map.of("beat", "hit")))));
    }
}
