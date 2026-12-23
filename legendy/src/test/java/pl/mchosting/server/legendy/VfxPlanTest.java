package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.combat.Fighter;
import pl.mchosting.server.legendy.combat.Loadout;
import pl.mchosting.server.legendy.combat.Move;
import pl.mchosting.server.legendy.combat.WeaponSpec;
import pl.mchosting.server.legendy.combat.WeaponSpec.Slot;
import pl.mchosting.server.legendy.vfx.Beat;
import pl.mchosting.server.legendy.vfx.Beats;
import pl.mchosting.server.legendy.vfx.Budget;
import pl.mchosting.server.legendy.vfx.Layer;
import pl.mchosting.server.legendy.vfx.Ledger;
import pl.mchosting.server.legendy.vfx.Motifs;
import pl.mchosting.server.legendy.vfx.Others;
import pl.mchosting.server.legendy.vfx.Quality;
import pl.mchosting.server.legendy.vfx.Timeline;

class VfxPlanTest {
    private static List<Move> moves(WeaponSpec weapon) {
        List<Move> moves = new ArrayList<>(weapon.combo());
        moves.addAll(List.of(weapon.heavy(), weapon.skill1(), weapon.skill2(), weapon.ultimate()));
        for (int i = 0; i < moves.size(); i++)
            if (moves.get(i).then() != null) moves.add(moves.get(i).then());
        return moves;
    }

    private static Layer layer(Map<String, Object> raw) {
        return Timeline.parseAll(Map.of("x", List.of(raw))).get("x").layers().getFirst();
    }

    private static Map<String, Object> raw(Object... pairs) {
        Map<String, Object> map = new HashMap<>();
        map.put("model", "ring");
        for (int i = 0; i < pairs.length; i += 2) map.put(pairs[i].toString(), pairs[i + 1]);
        return map;
    }

    /** Runs every button of every weapon through the real fighter and compares its events with the plan. */
    @Test
    void contactOfThePlanIsTheTickTheDamageIsAppliedForEveryMoveOfEveryWeapon() {
        int checked = 0;
        for (WeaponSpec weapon : CombatData.armory().all()) {
            List<Slot> presses = new ArrayList<>();
            for (int i = 0; i < weapon.combo().size(); i++) presses.add(Slot.BASIC);
            presses.addAll(List.of(Slot.HEAVY, Slot.SKILL1, Slot.SKILL2, Slot.ULTIMATE));
            Fighter fighter = new Fighter(weapon);
            int now = 0;
            List<Move> seen = new ArrayList<>();
            for (Slot press : presses) {
                // Skills cost energy, so wait until the fighter has it again; combo presses follow at once.
                if (press != Slot.BASIC) {
                    now += 400;
                    for (int t = now - 399; t <= now; t++) fighter.tick(t);
                }
                assertEquals(Fighter.Answer.STARTED, fighter.request(press, now, true), weapon.id() + " " + press);
                Move move = fighter.current();
                int started = now, hit = 0;
                boolean released = false;
                while (fighter.current() != null) {
                    now++;
                    for (Fighter.Event event : fighter.tick(now)) {
                        Beats plan = Beats.of(move);
                        String what = weapon.id() + ": " + move.name();
                        switch (event) {
                            case Fighter.Event.Release e -> {
                                assertEquals(plan.move(), now - started, what + " release");
                                released = true;
                            }
                            case Fighter.Event.Impact e -> {
                                assertTrue(released, what);
                                if (e.index() == 0) assertEquals(plan.contact(), now - started, what + " contact");
                                assertEquals(Beats.Phase.CONTACT, plan.at(plan.contact()), what);
                                if (e.index() == move.hits() - 1) {
                                    assertEquals(plan.lastHit(), now - started, what + " last hit");
                                    assertTrue(plan.fade() > now - started, what + " fades only after the last hit");
                                }
                                hit++;
                            }
                            case Fighter.Event.Start e -> {
                                // A follow-up attack: the plan starts over on this very tick.
                                assertEquals(move.hits(), hit, what);
                                seen.add(move);
                                move = e.move();
                                started = now;
                                hit = 0;
                                released = false;
                            }
                            case Fighter.Event.End e -> assertEquals(move.hits(), hit, what);
                        }
                    }
                }
                seen.add(move);
                checked++;
            }
            assertTrue(seen.containsAll(moves(weapon)), weapon.id() + ": every move was played");
        }
        assertEquals(
                20 * 4
                        + CombatData.armory().all().stream()
                                .mapToInt(w -> w.combo().size())
                                .sum(),
                checked);
    }

    @Test
    void thePlanFollowsTheSpeedOfTheWeapon() {
        Move light = CombatData.armory().get("umbra").combo().getFirst();
        Move heavy = CombatData.armory().get("terron").heavy();
        Beats fast = Beats.of(light), slow = Beats.of(heavy);
        assertEquals(light.windup(), fast.move());
        assertEquals(heavy.windup(), slow.move());
        assertTrue(slow.fadeLength() > fast.fadeLength());
        assertEquals(Beats.Phase.PREPARE, slow.at(0));
        assertEquals(Beats.Phase.MOVE, slow.at(slow.move()));
        assertEquals(Beats.Phase.IMPACT, slow.at(slow.contact() + 1));
        assertEquals(Beats.Phase.FADE, slow.at(slow.fade()));
        assertEquals(Beats.Phase.DONE, slow.at(slow.end()));
        assertTrue(Beats.of(CombatData.armory().get("astra").combo().getFirst()).flies());
        // A hit effect starts on the tick of the damage and fades for as long as the weapon recovers.
        assertEquals(0, Beats.onHit(heavy).contact());
        assertEquals(slow.fadeLength(), Beats.onHit(heavy).fadeLength());
    }

    @Test
    void layersMoveToTheirBeatAndStretchWithWindupAndFade() {
        Beats plan = new Beats(12, 13, 13, 15, 27, false);
        Layer prepare =
                layer(raw("beat", "prepare", "start", 1, "life", 5, "fade", 2)).on(plan);
        assertEquals(2, prepare.start());
        assertEquals(10, prepare.life());
        assertEquals(4, prepare.fade());
        assertTrue(prepare.end() <= plan.move(), "a wind-up layer is gone when the swing starts");
        assertEquals(12, layer(raw("start", 0)).on(plan).start());
        assertEquals(13, layer(raw("beat", "contact")).on(plan).start());
        Layer fade = layer(raw("beat", "fade", "life", 8, "fade", 6)).on(plan);
        assertEquals(15, fade.start());
        assertEquals(12, fade.life());
        assertEquals(9, fade.fade());
        // A lead-in ends exactly on contact, and is cut short when the wind-up is shorter than it.
        Layer falling = layer(raw("beat", "contact", "start", -26, "life", 26));
        assertEquals(13, falling.on(plan).end());
        assertEquals(0, falling.on(plan).start());
        assertEquals(27, falling.on(new Beats(26, 27, 27, 29, 41, false)).end());
        assertEquals(1, falling.on(new Beats(26, 27, 27, 29, 41, false)).start());
        // Too short a wind-up to be seen: the layer is left out, never squeezed into one tick.
        assertNull(layer(raw("beat", "prepare")).on(new Beats(1, 2, 2, 4, 8, false)));
        assertNotNull(layer(raw("beat", "prepare")).on(new Beats(2, 3, 3, 5, 9, false)));
    }

    @Test
    void everyAttackOfEveryWeaponKeepsItsLayersOnTheRightSideOfTheHit() {
        for (WeaponSpec weapon : CombatData.armory().all()) {
            assertNotNull(CombatData.motifs().of(weapon.id()), weapon.id() + " has a motif");
            for (Move move : moves(weapon)) {
                Timeline attack = CombatData.attack(weapon, move);
                assertNotNull(attack, weapon.id() + ": " + move.name());
                Beats plan = Beats.of(move);
                Timeline timed = attack.planned(plan);
                assertFalse(timed.flies());
                for (Layer layer : timed.layers()) {
                    String what = weapon.id() + ": " + move.name() + " " + layer.model();
                    assertTrue(layer.start() >= 0 && layer.life() >= 1, what);
                    if (layer.on() == Beat.PREPARE) assertTrue(layer.end() <= plan.move(), what);
                    if (layer.on() == Beat.FADE) assertTrue(layer.start() >= plan.fade(), what);
                }
                for (Layer layer : attack.layers()) {
                    Layer on = layer.on(plan);
                    if (on == null || layer.start() < 0 || layer.anchor() == Layer.Anchor.PATH) continue;
                    String what = weapon.id() + ": " + move.name() + " " + layer.model();
                    if (layer.on() == Beat.MOVE) assertEquals(plan.move() + layer.start(), on.start(), what);
                    if (layer.on() == Beat.CONTACT) assertEquals(plan.contact() + layer.start(), on.start(), what);
                }
                assertTrue(timed.displays(Quality.ULTRA) <= Quality.ULTRA.displays, weapon.id() + ": " + move.name());
            }
        }
    }

    @Test
    void everyMotifHasItsThreeEffectsAndAHitFlashThatIsNeverHidden() {
        Motifs motifs = CombatData.motifs();
        List<String> own = motifs.owners().stream().map(motifs::of).toList();
        List<String> shared = CombatData.armory().all().stream()
                .filter(weapon -> !motifs.own(weapon.id()))
                .map(weapon -> motifs.of(weapon.id()))
                .toList();
        assertEquals(own.size(), Set.copyOf(own).size(), "a weapon of its own has a motif of its own");
        assertTrue(Collections.disjoint(own, shared), "and nobody else wears it");
        for (String motif : motifs.all()) {
            Timeline prepare = CombatData.effect(Motifs.prepare(motif));
            Timeline trail = CombatData.effect(Motifs.trail(motif));
            Timeline hit = CombatData.effect(Motifs.hit(motif));
            assertNotNull(prepare, motif);
            // Attacks drawn for one weapon have their trail in them.
            assertEquals(own.contains(motif), trail == null, motif);
            assertNotNull(hit, motif);
            for (Layer layer : prepare.layers()) assertEquals(Beat.PREPARE, layer.on(), motif);
            assertTrue(hit.layers().stream().anyMatch(Layer::key), motif + ": hit flash");
            assertTrue(hit.layers().stream().anyMatch(l -> l.on() == Beat.FADE), motif + ": leftover energy");
            // Model shapes carry the effect; particles are an accent at most.
            assertTrue(hit.particles() <= Budget.PER_PUFF, motif);
            assertTrue(hit.displays(Quality.LOW) <= 16, motif);
            // Attacks that reach many enemies mark the others with something smaller, in the same style.
            Timeline glance = CombatData.effect(Motifs.glance(motif));
            assertEquals(own.contains(motif), glance != null, motif);
            if (glance == null) continue;
            assertTrue(glance.layers().stream().anyMatch(Layer::key), motif + ": flash on the others");
            assertTrue(glance.displays(Quality.LOW) <= 4 && glance.displays(Quality.ULTRA) <= 8, motif);
        }
        for (String name : List.of("hit", "hit_crit", "miss", "kill")) assertNotNull(CombatData.effect(name), name);
        assertTrue(CombatData.effect("hit").layers().getFirst().key());
        assertFalse(CombatData.effect("miss").layers().stream().anyMatch(Layer::key), "a miss shows no hit flash");
    }

    @Test
    void particlesAreCappedPerPuffPerEffectAndPerSecond() {
        Budget budget = new Budget(Budget.PER_SECOND);
        assertEquals(Budget.PER_PUFF, budget.allow(500, 0));
        assertEquals(4, budget.allow(500, Budget.PER_EFFECT - 4));
        assertEquals(0, budget.allow(500, Budget.PER_EFFECT));
        int sent = 0;
        for (int tick = 0; tick < 20; tick++) {
            budget.tick();
            for (int effect = 0; effect < 10; effect++) {
                int count = budget.allow(12, 0);
                budget.spend(count);
                sent += count;
            }
        }
        // A saved-up second plus what one second refills, never more.
        assertTrue(sent <= 2 * Budget.PER_SECOND, "sent " + sent);
        assertEquals(0, budget.allow(12, 0));
        for (WeaponSpec weapon : CombatData.armory().all())
            for (Move move : moves(weapon))
                for (Layer layer : CombatData.attack(weapon, move).layers())
                    if (layer.isParticle()) assertTrue(layer.count() <= Budget.PER_PUFF);
    }

    @Test
    void theLedgerDropsTheLeastImportantAndOldestLayersFirst() {
        Ledger ledger = new Ledger(30);
        String ann = "ann", bob = "bob";
        assertEquals(List.of(), ledger.admit(1, ann, 8, 1, 0, 20));
        assertEquals(List.of(), ledger.admit(2, ann, 8, 2, 1, 20));
        // Ann is at 16 of 20: four more make room by dropping her decorative layer, not the important one.
        assertEquals(List.of(1L), ledger.admit(3, ann, 8, 2, 2, 20));
        assertEquals(16, ledger.live(ann));
        // An equally important newer layer replaces the oldest of its rank.
        assertEquals(List.of(2L), ledger.admit(4, ann, 8, 2, 3, 20));
        // A decorative layer cannot push out important ones: it is refused and nothing changes.
        assertNull(ledger.admit(5, ann, 8, 1, 4, 20));
        assertEquals(16, ledger.live(ann));
        // The room limit counts everybody: Bob's essential layer evicts Ann's oldest one.
        assertEquals(List.of(), ledger.admit(6, bob, 12, 3, 5, 20));
        assertEquals(List.of(3L), ledger.admit(7, bob, 8, 3, 6, 20));
        assertEquals(28, ledger.live());
        assertNull(ledger.admit(8, bob, 40, 3, 7, 20));
        ledger.release(6);
        assertEquals(8, ledger.live(bob));
        ledger.clear();
        assertEquals(0, ledger.live());
    }

    @Test
    void aCrowdNeverTakesApartThePictureOfTheAttackThatHitsIt() {
        Layer plain = layer(raw()), fancy = layer(raw("lod", "medium")), flash = layer(raw("key", true));
        Ledger ledger = new Ledger();
        assertEquals(List.of(), ledger.admit(1, "ann", 12, Ledger.rank(plain, true), 0, 24));
        assertEquals(List.of(), ledger.admit(2, "ann", 10, Ledger.rank(plain, false), 9, 24));
        // The next enemy's shapes replace those of the last one, never the attack's own.
        assertEquals(List.of(2L), ledger.admit(3, "ann", 10, Ledger.rank(plain, false), 10, 24));
        assertNull(ledger.admit(4, "ann", 14, Ledger.rank(plain, false), 11, 24));
        assertNull(ledger.admit(5, "ann", 6, Ledger.rank(fancy, true), 11, 24));
        // The rest of the attack takes their room, also on the very tick they appeared.
        assertEquals(List.of(3L), ledger.admit(6, "ann", 12, Ledger.rank(plain, true), 10, 24));
        // The flash that says "you hit it" always finds a place, and takes none away.
        for (int enemy = 0; enemy < 8; enemy++)
            assertEquals(List.of(), ledger.admit(7 + enemy, "ann", 1, Ledger.rank(flash, false), 11, 24));
        assertEquals(24 + 8, ledger.live("ann"));
        assertEquals(List.of(1L), ledger.admit(20, "ann", 5, Ledger.rank(plain, true), 12, 24));
    }

    @Test
    void threeQualityLevelsReadOldSavesAndOthersCanBeReducedButHitsStayVisible() {
        assertEquals(Quality.LOW, Quality.stored(0));
        assertEquals(Quality.HIGH, Quality.stored(1), "the old medium is standard now");
        assertEquals(Quality.HIGH, Quality.stored(2));
        assertEquals(Quality.ULTRA, Quality.stored(3));
        assertEquals(Quality.HIGH, Quality.stored(77));
        assertEquals("NISKIE", Quality.LOW.label);
        assertEquals("STANDARDOWE", Quality.HIGH.label);
        assertEquals("WYSOKIE", Quality.ULTRA.label);
        Quality level = Quality.LOW;
        for (int tier = 1; tier <= 3; tier++) {
            assertEquals(tier, level.tier());
            assertEquals(level, Quality.stored(level.stored()));
            level = level.next();
        }
        assertEquals(Quality.LOW, level);

        Layer flash = layer(raw("key", true, "lod", "high"));
        Layer plain = layer(raw());
        Layer fancy = layer(raw("lod", "high"));
        assertTrue(Others.NORMAL.shows(Quality.HIGH, true, fancy));
        assertFalse(Others.NORMAL.shows(Quality.HIGH, false, fancy), "others are drawn one step simpler");
        assertTrue(Others.NORMAL.shows(Quality.ULTRA, false, fancy));
        assertTrue(Others.SIMPLE.shows(Quality.ULTRA, false, plain));
        assertFalse(Others.SIMPLE.shows(Quality.ULTRA, false, fancy));
        assertFalse(Others.HIDDEN.shows(Quality.ULTRA, false, plain));
        for (Others mode : Others.values()) {
            assertTrue(mode.shows(Quality.LOW, false, flash), "the hit flash is combat information");
            assertTrue(mode.shows(Quality.HIGH, true, plain), "a player's own effects are not reduced");
            assertEquals(Quality.HIGH.particles, mode.particles(Quality.HIGH, true));
        }
        assertEquals(0, Others.HIDDEN.particles(Quality.ULTRA, false));
        assertEquals(Others.NORMAL, Others.stored(9));

        Loadout loadout = Loadout.load("", CombatData.armory());
        assertEquals(0, loadout.others);
        String before = loadout.save();
        loadout.others = 2;
        loadout.quality = Quality.ULTRA.stored();
        Loadout again = Loadout.load(loadout.save(), CombatData.armory());
        assertEquals(2, again.others);
        assertEquals(3, again.quality);
        assertEquals(again.equipped(), loadout.equipped());
        // A save written before the setting existed reads as before.
        assertEquals(0, Loadout.load(before, CombatData.armory()).others);
        assertEquals(before, Loadout.load(before, CombatData.armory()).save());
    }

    @Test
    void aLayerMayBelongToALaterHit() {
        assertEquals(0, layer(raw("beat", "contact")).hit());
        Timeline pulses = Timeline.parseAll(Map.of(
                        "x",
                        List.of(raw("beat", "contact", "hit", 1, "repeat", Map.of("times", 3, "start", 8, "hit", 2)))))
                .get("x");
        assertEquals(List.of(1, 3, 5), pulses.layers().stream().map(Layer::hit).toList());
        assertEquals(
                1,
                pulses.planned(new Beats(4, 5, 45, 47, 55, false))
                        .layers()
                        .getFirst()
                        .hit(),
                "kept on the clock");
        // Only what stands at the attacker can go with them until a later hit.
        assertThrows(IllegalArgumentException.class, () -> layer(raw("beat", "move", "hit", 1)));
        assertThrows(IllegalArgumentException.class, () -> layer(raw("beat", "contact", "at", "target", "hit", 1)));
    }
}
