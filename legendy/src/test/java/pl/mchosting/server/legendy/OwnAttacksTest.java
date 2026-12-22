package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.combat.Move;
import pl.mchosting.server.legendy.combat.WeaponSpec;
import pl.mchosting.server.legendy.vfx.Beats;
import pl.mchosting.server.legendy.vfx.Layer;
import pl.mchosting.server.legendy.vfx.Motifs;
import pl.mchosting.server.legendy.vfx.Quality;
import pl.mchosting.server.legendy.vfx.Timeline;

/** The weapons whose attacks are drawn and recorded for them alone ({@code _wlasne} in {@code efekty.yml}). */
class OwnAttacksTest {
    private static List<WeaponSpec> owners() {
        return CombatData.armory().all().stream()
                .filter(w -> CombatData.motifs().own(w.id()))
                .toList();
    }

    private static List<Move> moves(WeaponSpec weapon) {
        List<Move> moves = new ArrayList<>(weapon.combo());
        moves.addAll(List.of(weapon.heavy(), weapon.skill1(), weapon.skill2(), weapon.ultimate()));
        for (int i = 0; i < moves.size(); i++)
            if (moves.get(i).then() != null) moves.add(moves.get(i).then());
        return moves;
    }

    /** Most models of an attack at a time, together with what flies out of it on contact. */
    private static int busiest(WeaponSpec weapon, Move move, Quality quality) {
        Timeline attack = CombatData.attack(weapon, move);
        Beats plan = Beats.of(move);
        Timeline timed = attack.planned(plan);
        int most = timed.displays(quality);
        if (move.shape() == Move.Shape.CHAIN) return most + leaps(move, quality);
        if (move.shape() != Move.Shape.SHOT) return most;
        int flown = (int) Math.ceil(move.range() / move.speed());
        int flying = 0;
        for (int lane = 0; lane < move.count(); lane++)
            flying += attack.flight(lane).displays(quality, flown);
        int landed = plan.contact() + flown;
        for (int tick = plan.contact(); tick < landed; tick++) {
            int alive = flying;
            for (Layer layer : timed.layers())
                if (!layer.isParticle() && quality.shows(layer.lod()) && tick >= layer.start() && tick < layer.end())
                    alive += layer.copies();
            most = Math.max(most, alive);
        }
        // What is left of the projectiles in the wall or in the air joins what the attack still shows.
        for (boolean wall : new boolean[] {true, false}) {
            Timeline end = CombatData.end(weapon, wall);
            if (end == null || move.explode() > 0 || move.flight().returns()) continue;
            int left = end.displays(quality) * move.count();
            for (Layer layer : timed.layers())
                if (!layer.isParticle()
                        && quality.shows(layer.lod())
                        && landed >= layer.start()
                        && landed < layer.end()) left += layer.copies();
            most = Math.max(most, left);
        }
        return most;
    }

    /** Most models an attack stretches between its enemies: one leap to the first and one for each of the others. */
    private static int leaps(Move move, Quality quality) {
        int pieces = 0;
        for (int leap = 0; leap <= move.pierce(); leap++)
            for (Layer layer : CombatData.leap(move).flight(leap).layers()) if (quality.shows(layer.lod())) pieces++;
        return pieces;
    }

    @Test
    void theirEffectsAndSoundsBelongToNobodyElse() {
        assertFalse(owners().isEmpty());
        Set<String> effects = new HashSet<>(), sounds = new HashSet<>();
        for (WeaponSpec weapon : CombatData.armory().all()) {
            boolean own = CombatData.motifs().own(weapon.id());
            for (Move move : moves(weapon)) {
                assertEquals(own, CombatData.sounds().has(move), weapon.id() + ": " + move.name() + " sounds");
                if (!own) continue;
                assertTrue(effects.add(move.vfx()), move.vfx() + " is drawn for one attack");
                assertTrue(sounds.add(move.sfx()), move.sfx() + " is recorded for one attack");
            }
        }
        for (WeaponSpec weapon : CombatData.armory().all())
            if (!CombatData.motifs().own(weapon.id()))
                for (Move move : moves(weapon)) assertFalse(effects.contains(move.vfx()), weapon.id());
        assertEquals(sounds, CombatData.sounds().names(), "every entry of dzwieki.yml belongs to an attack");
        for (String weapon : CombatData.motifs().owners())
            assertNotNull(CombatData.armory().get(weapon), weapon);
    }

    @Test
    void nothingGenericIsLaidOverThem() {
        for (WeaponSpec weapon : owners()) {
            String motif = CombatData.motifs().of(weapon.id());
            Timeline prepare = CombatData.effect(Motifs.prepare(motif));
            for (Move move : moves(weapon)) {
                List<Layer> layers =
                        new ArrayList<>(CombatData.effect(move.vfx()).layers());
                layers.addAll(prepare.layers());
                assertEquals(
                        new HashSet<>(layers),
                        new HashSet<>(CombatData.attack(weapon, move).layers()),
                        weapon.id() + ": " + move.name());
            }
            if (moves(weapon).stream().anyMatch(m -> m.explode() > 0))
                assertEquals(CombatData.effect(Motifs.burst(motif)), CombatData.burst(weapon), weapon.id());
        }
    }

    /** What an attack leaves on its enemies is there once for each of them, small enough for a crowd. */
    @Test
    void whatStaysOnAnEnemyIsLeftThereOnce() {
        List<Move> attacks = owners().stream().flatMap(w -> moves(w).stream()).toList();
        for (Timeline effect : CombatData.effects()) {
            if (!effect.name().endsWith(Motifs.ON_ENEMY)) continue;
            String attack = effect.name().substring(0, effect.name().length() - Motifs.ON_ENEMY.length());
            Move move = attacks.stream()
                    .filter(m -> m.vfx().equals(attack))
                    .findAny()
                    .orElseThrow(() -> new AssertionError(effect.name() + " belongs to no attack"));
            assertEquals(1, move.hits(), effect.name() + " would pile up");
            assertTrue(effect.displays(Quality.LOW) <= 4 && effect.displays(Quality.ULTRA) <= 8, effect.name());
            assertTrue(effect.length() <= 60, effect.name() + " outlives the attack");
        }
    }

    /** Lightning that leaps from enemy to enemy is drawn from one to the next, and nothing else is. */
    @Test
    void aChainIsStretchedFromEnemyToEnemy() {
        for (WeaponSpec weapon : owners())
            for (Move move : moves(weapon)) {
                Timeline leap = CombatData.leap(move);
                assertEquals(move.shape() == Move.Shape.CHAIN, leap != null, move.vfx());
                if (leap == null) continue;
                for (Layer layer : leap.layers())
                    assertEquals(Layer.Anchor.LINE, layer.anchor(), leap.name() + ": " + layer.model());
                assertTrue(leap.flight(0).length() <= 12, leap.name() + " hangs in the air");
            }
    }

    /** On low quality the attack still reads: its shapes fit the limit, so none of them is dropped half-way. */
    @Test
    void theyFitTheLimitOfModelsOnLowAndStandardQuality() {
        for (WeaponSpec weapon : owners())
            for (Move move : moves(weapon))
                for (Quality quality : List.of(Quality.LOW, Quality.HIGH)) {
                    int most = busiest(weapon, move, quality);
                    assertTrue(most <= quality.displays, move.vfx() + " on " + quality + ": " + most);
                }
    }

    /** There is one weapon on the screen: the one in the hands strikes ({@link WeaponInHandsTest} checks how). */
    @Test
    void theirLayersBelongToHitsTheAttackHas() {
        int later = 0;
        for (WeaponSpec weapon : owners())
            for (Move move : moves(weapon))
                for (Layer layer : CombatData.attack(weapon, move).layers()) {
                    assertTrue(layer.hit() < move.hits(), move.vfx() + ": hit " + layer.hit() + " of " + move.hits());
                    if (layer.hit() > 0) later++;
                }
        assertTrue(later > 50, later + " layers of later hits");
    }

    @Test
    void theWeaponInTheHandsStrikes() {
        for (WeaponSpec weapon : owners()) assertTrue(Hands.swings(weapon), weapon.id() + " has swings of its own");
    }

    /** Boulders, slabs and flames must not hide the enemy for longer than the attack itself. */
    @Test
    void nothingStaysForMoreThanThreeSeconds() {
        for (WeaponSpec weapon : owners())
            for (Move move : moves(weapon)) {
                Beats plan = Beats.of(move);
                int end = CombatData.attack(weapon, move).planned(plan).length();
                assertTrue(end <= plan.lastHit() + 60, move.vfx() + " lasts " + end);
            }
    }
}
