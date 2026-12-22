package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.combat.Move;
import pl.mchosting.server.legendy.combat.WeaponSpec;
import pl.mchosting.server.legendy.vfx.Beat;
import pl.mchosting.server.legendy.vfx.Beats;
import pl.mchosting.server.legendy.vfx.Layer;
import pl.mchosting.server.legendy.vfx.Motifs;
import pl.mchosting.server.legendy.vfx.Pose;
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
        if (move.shape() != Move.Shape.SHOT) return most;
        int flying = attack.flight().displays(quality) * move.count();
        int landed = plan.contact() + (int) Math.ceil(move.range() / move.speed());
        for (int tick = plan.contact(); tick < landed; tick++) {
            int alive = flying;
            for (Layer layer : timed.layers())
                if (!layer.isParticle() && quality.shows(layer.lod()) && tick >= layer.start() && tick < layer.end())
                    alive += layer.copies();
            most = Math.max(most, alive);
        }
        return most;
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

    /**
     * A glowing double of the weapon is really down when the damage lands: in the last pose before contact it is in
     * front of the attacker. Weapons that strike themselves are checked in {@link WeaponInHandsTest}.
     */
    @Test
    void theDoubleArrivesOnTheTickOfTheDamage() {
        for (WeaponSpec weapon : owners()) {
            if (Hands.swings(weapon)) continue;
            int checked = 0;
            for (Move move : moves(weapon)) {
                Beats plan = Beats.of(move);
                for (Layer layer : CombatData.effect(move.vfx()).layers()) {
                    boolean blow = !layer.isParticle() && layer.on() == Beat.CONTACT && layer.swing() != 0;
                    if (!blow || !layer.model().startsWith("bron_") || layer.start() >= 0) continue;
                    String what = move.vfx();
                    Layer timed = layer.on(plan);
                    assertEquals(plan.contact() - 1, timed.end(), what + ": the client needs a tick to finish it");
                    Vector3f head =
                            Pose.of(timed, 0, 1, timed.life(), 1, 0, 1).transformPosition(new Vector3f(0, .8f, 0));
                    assertTrue(-head.z > 1, what + ": in front of the attacker, " + head);
                    assertTrue(head.y < 1.6 && head.y > -.8, what + ": down from the shoulder, " + head);
                    checked++;
                }
            }
            assertTrue(checked > 0, weapon.id() + " swings");
        }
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
