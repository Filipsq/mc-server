package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.SfxPlan.Cue;
import pl.mchosting.server.legendy.SfxPlan.Layer;
import pl.mchosting.server.legendy.SfxPlan.Source;
import pl.mchosting.server.legendy.combat.Element;
import pl.mchosting.server.legendy.combat.Move;
import pl.mchosting.server.legendy.combat.WeaponSpec;
import pl.mchosting.server.legendy.combat.WeaponSpec.Slot;

class SfxPlanTest {
    private static WeaponSpec weapon(String id) {
        return CombatData.armory().get(id);
    }

    private static boolean has(List<Cue> cues, String ending) {
        return cues.stream().anyMatch(c -> c.key().endsWith(ending));
    }

    private static Cue cue(List<Cue> cues, String ending) {
        return cues.stream().filter(c -> c.key().endsWith(ending)).findFirst().orElseThrow();
    }

    @Test
    void aMissNeverPlaysAHitSound() {
        for (WeaponSpec weapon : CombatData.armory().all()) {
            for (Slot slot : Slot.values()) {
                Move move = weapon.move(slot, 0);
                List<Cue> cues = SfxPlan.miss(weapon, move, 0);
                for (Cue cue : cues) {
                    assertTrue(cue.key().endsWith(".miss"), weapon.id() + " " + slot + ": " + cue.key());
                    assertEquals(Layer.TAIL, cue.layer());
                    assertFalse(cue.accent());
                }
                boolean silent = move.shape() == Move.Shape.SHOT || move.shape() == Move.Shape.GUARD;
                assertEquals(silent ? 0 : 1, cues.size(), weapon.id() + " " + slot);
                assertTrue(SfxPlan.miss(weapon, move, 1).isEmpty(), "only the first empty hit of a move is heard");
            }
        }
    }

    @Test
    void aHitAlwaysHasItsContactLayerInTheSameTick() {
        for (WeaponSpec weapon : CombatData.armory().all())
            for (Slot slot : Slot.values())
                for (int repeat = 0; repeat < 4; repeat++) {
                    List<Cue> cues = SfxPlan.hit(weapon, weapon.move(slot, 0), slot, false, repeat);
                    Cue contact = cues.stream()
                            .filter(c -> c.layer() == Layer.CONTACT)
                            .findFirst()
                            .orElseThrow();
                    assertEquals(0, contact.delay(), "contact plays when the damage lands");
                    assertFalse(has(cues, ".miss"));
                }
    }

    @Test
    void theEventsOfAnAttackSoundDifferent() {
        WeaponSpec kazen = weapon("kazen");
        Move first = kazen.combo().getFirst();
        List<Cue> normal = SfxPlan.hit(kazen, first, Slot.BASIC, false, 0);
        List<Cue> critical = SfxPlan.hit(kazen, first, Slot.BASIC, true, 0);
        List<Cue> finisher = SfxPlan.hit(kazen, kazen.combo().getLast(), Slot.BASIC, false, 0);
        List<Cue> skill = SfxPlan.hit(kazen, kazen.skill1(), Slot.SKILL1, false, 0);
        List<Cue> ultimate = SfxPlan.hit(kazen, kazen.ultimate(), Slot.ULTIMATE, false, 0);

        assertTrue(has(normal, ".hit") && has(normal, ".element") && !has(normal, ".crit") && !has(normal, ".tail"));
        assertTrue(
                has(critical, ".hit") && has(critical, ".crit"), "a critical hit adds an accent, it replaces nothing");
        assertTrue(cue(critical, ".crit").accent());
        assertTrue(has(finisher, ".hit_heavy") && has(finisher, ".tail"));
        assertTrue(has(skill, ".hit") && has(skill, ".tail"));
        assertTrue(skill.stream().anyMatch(c -> c.key().startsWith("minecraft:")), "skills layer a vanilla sound");
        assertTrue(cue(skill, ".element").volume() > cue(normal, ".element").volume());
        assertTrue(has(ultimate, ".ultimate_impact") && has(ultimate, ".hit_heavy"));
        assertTrue(cue(skill, ".tail").delay() > 0, "the ring-out comes after the hit");

        assertTrue(has(SfxPlan.release(kazen, first, Slot.BASIC, 0), ".swing"));
        assertTrue(has(SfxPlan.release(kazen, kazen.heavy(), Slot.HEAVY, 0), ".swing_heavy"));
        assertTrue(has(SfxPlan.release(kazen, kazen.skill1(), Slot.SKILL1, 0), ".skill_1"));
        assertTrue(has(SfxPlan.release(kazen, kazen.ultimate(), Slot.ULTIMATE, 0), ".ultimate_release"));
        assertTrue(SfxPlan.kill().accent());
    }

    @Test
    void followingHitsOfOneMoveGetQuieterAndLoseTheirExtras() {
        WeaponSpec umbra = weapon("umbra");
        Move flurry = umbra.ultimate();
        List<Cue> first = SfxPlan.hit(umbra, flurry, Slot.ULTIMATE, false, 0);
        List<Cue> third = SfxPlan.hit(umbra, flurry, Slot.ULTIMATE, false, 2);
        assertTrue(third.size() <= first.size());
        assertTrue(cue(third, ".hit_heavy").volume() < cue(first, ".hit_heavy").volume());
        assertFalse(cue(third, ".ultimate_impact").accent());

        Move skill = weapon("arcanum").skill2();
        assertTrue(has(SfxPlan.hit(weapon("arcanum"), skill, Slot.SKILL2, false, 0), ".tail"));
        List<Cue> second = SfxPlan.hit(weapon("arcanum"), skill, Slot.SKILL2, false, 1);
        assertFalse(has(second, ".tail") || has(second, ".element"));

        assertEquals(0, SfxPlan.repeat(-1, 0, flurry));
        assertEquals(1, SfxPlan.repeat(0, flurry.every(), flurry));
        assertEquals(5, SfxPlan.repeat(4, flurry.every() + 2, flurry));
        assertEquals(0, SfxPlan.repeat(4, flurry.every() + 3, flurry), "a pause starts a new attack");
    }

    @Test
    void theWindUpSoundEndsAtTheRelease() {
        for (WeaponSpec weapon : CombatData.armory().all()) {
            for (Slot slot : Slot.values()) {
                Move move = weapon.move(slot, 0);
                List<Cue> cues = SfxPlan.start(weapon, move, slot);
                if (cues.isEmpty()) continue;
                Cue cue = cues.getFirst();
                assertEquals(Layer.PREP, cue.layer());
                assertTrue(cue.pitch() >= 0.5 && cue.pitch() <= 2, "the client cannot play " + cue.pitch());
                int ticks = cue.key().endsWith("_s")
                        ? 10
                        : cue.key().endsWith("_m") ? 16 : cue.key().endsWith("_l") ? 25 : 6;
                double ends = cue.delay() + ticks / (cue.pitch() * weapon.pitch());
                assertEquals(move.windup(), ends, 1.01, weapon.id() + " " + slot + " windup " + move.windup());
            }
            assertTrue(has(SfxPlan.start(weapon, weapon.ultimate(), Slot.ULTIMATE), "ultimate_charge_s")
                    || has(SfxPlan.start(weapon, weapon.ultimate(), Slot.ULTIMATE), "ultimate_charge_m")
                    || has(SfxPlan.start(weapon, weapon.ultimate(), Slot.ULTIMATE), "ultimate_charge_l"));
        }
        // A quick katana cut has no wind-up to speak of; a bow creaks even on a short draw.
        assertTrue(SfxPlan.start(weapon("kazen"), weapon("kazen").combo().getFirst(), Slot.BASIC)
                .isEmpty());
        assertFalse(SfxPlan.start(weapon("astra"), weapon("astra").combo().getFirst(), Slot.BASIC)
                .isEmpty());
        assertEquals(new SfxPlan.Fit(1, 0), SfxPlan.fit(6, 6, 1));
        assertEquals(new SfxPlan.Fit(0.6, 0), SfxPlan.fit(6, 10, 1));
        assertEquals(new SfxPlan.Fit(0.6, 10), SfxPlan.fit(6, 20, 1));
    }

    @Test
    void theComboClimbsAndItsLastSwingIsTheLowest() {
        WeaponSpec ignar = weapon("ignar");
        double first = cue(SfxPlan.release(ignar, ignar.combo().get(0), Slot.BASIC, 0), ".swing")
                .pitch();
        double second = cue(SfxPlan.release(ignar, ignar.combo().get(1), Slot.BASIC, 1), ".swing")
                .pitch();
        double last = cue(SfxPlan.release(ignar, ignar.combo().get(2), Slot.BASIC, 2), ".swing")
                .pitch();
        assertTrue(second > first && last < first);
        assertTrue(cue(SfxPlan.release(ignar, ignar.combo().get(0), Slot.BASIC, 0), ".swing")
                        .spread()
                > 0);
    }

    @Test
    void ownAttacksComeFirstAndOthersLoseTheirSoftLayers() {
        WeaponSpec kazen = weapon("kazen");
        Cue swing = cue(SfxPlan.release(kazen, kazen.combo().getFirst(), Slot.BASIC, 0), ".swing");
        Cue tail = cue(SfxPlan.hit(kazen, kazen.skill1(), Slot.SKILL1, false, 0), ".tail");
        assertEquals(new SfxPlan.Heard(SfxLimiter.Priority.OWN, 1), SfxPlan.heard(swing, Source.OWN));
        assertEquals(
                SfxLimiter.Priority.OTHER, SfxPlan.heard(swing, Source.OTHER).priority());
        assertTrue(SfxPlan.heard(swing, Source.OTHER).gain() < 1);
        assertEquals(
                SfxLimiter.Priority.ACCENT,
                SfxPlan.heard(SfxPlan.kill(), Source.OTHER).priority());
        assertEquals(
                SfxLimiter.Priority.COMPANION, SfxPlan.heard(tail, Source.OTHER).priority());
        assertEquals(
                SfxLimiter.Priority.COMPANION,
                SfxPlan.heard(SfxPlan.companion(Element.FIRE), Source.COMPANION).priority());
        assertEquals(SfxLimiter.Priority.OWN, SfxPlan.heard(tail, Source.OWN).priority());
    }

    @Test
    void sevenRanksShareFiveRevealStingers() {
        int[] tiers = {0, 1, 1, 2, 3, 4, 4};
        for (int rank = 0; rank < tiers.length; rank++) {
            assertEquals(tiers[rank], SfxPlan.eggTier(rank));
            assertEquals("mchosting:legendy.jajko.odslona." + tiers[rank], SfxPlan.eggReveal(rank));
        }
        assertEquals(4, SfxPlan.eggTier(99));
        assertEquals(0, SfxPlan.eggTier(-1));
        assertTrue(SfxPlan.eggPitch(2) > SfxPlan.eggPitch(1) && SfxPlan.eggPitch(6) > SfxPlan.eggPitch(5));
        assertTrue(SfxPlan.eggWobblePitch(1) > SfxPlan.eggWobblePitch(0));
        assertEquals(SfxPlan.eggWobblePitch(1), SfxPlan.eggWobblePitch(7));
    }

    /** The client is silent beyond 16 blocks, and nothing a player shoots may land without being heard. */
    @Test
    void playersHearTheirOwnAttacksHoweverFarTheyLand() {
        assertEquals(4, SfxPlan.ownDistance(4));
        double before = 0;
        for (double distance = 0; distance <= 40; distance += 0.5) {
            double heard = SfxPlan.ownDistance(distance);
            assertTrue(heard <= distance && heard >= before, "further is never louder: " + distance);
            before = heard;
        }
        for (WeaponSpec weapon : CombatData.armory().all())
            for (Slot slot : Slot.values()) {
                double range = weapon.move(slot, 0).range();
                assertTrue(SfxPlan.ownDistance(range) <= 12, weapon.id() + " " + slot + " lands " + range + " away");
            }
    }
}
