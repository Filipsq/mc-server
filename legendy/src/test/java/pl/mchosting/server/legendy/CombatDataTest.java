package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.combat.Damage;
import pl.mchosting.server.legendy.combat.Fighter;
import pl.mchosting.server.legendy.combat.Loadout;
import pl.mchosting.server.legendy.combat.Move;
import pl.mchosting.server.legendy.combat.Rarity;
import pl.mchosting.server.legendy.combat.Status;
import pl.mchosting.server.legendy.combat.Targeting;
import pl.mchosting.server.legendy.combat.Vec;
import pl.mchosting.server.legendy.combat.WeaponSpec;
import pl.mchosting.server.legendy.combat.WeaponSpec.Slot;
import pl.mchosting.server.legendy.vfx.Quality;
import pl.mchosting.server.legendy.vfx.Timeline;

class CombatDataTest {
    @Test
    void everyWeaponHasItsOwnSignatureForEachButton() {
        for (Slot slot : Slot.values()) {
            var styles = new java.util.HashSet<>();
            for (WeaponSpec weapon : CombatData.armory().all()) {
                // Weapons with attacks drawn for them alone have no signature laid over them, see OwnAttacksTest.
                if (CombatData.motifs().own(weapon.id())) continue;
                String key = "style_" + weapon.id() + "_" + slot.name().toLowerCase(java.util.Locale.ROOT);
                Timeline style = CombatData.effect(key);
                assertNotNull(style, key);
                assertTrue(styles.add(style.layers()), key);
                Move move = weapon.move(slot, 0);
                assertTrue(CombatData.attack(weapon, move).layers().containsAll(style.layers()), key);
            }
        }
    }

    @Test
    void assistanceIsLimitedAndDoesNotRedirectCleanShots() {
        Vec origin = new Vec(0, 1, 0);
        Vec look = new Vec(0, 0, 1);
        var near = new Targeting.Body(new Vec(1, 0, 10), .4, 2);
        var far = new Targeting.Body(new Vec(4, 0, 10), .4, 2);
        var direct = new Targeting.Body(new Vec(0, 0, 4), .4, 2);
        assertEquals(look, Targeting.assist(origin, look, 12, .3, List.of(near, direct)));
        assertEquals(look, Targeting.assist(origin, look, 12, .3, List.of(far)));
        assertEquals(look, Targeting.assist(origin, look, 6, .3, List.of(near)));
        Vec guided = Targeting.assist(origin, look, 12, .3, List.of(near));
        assertTrue(guided.x() > 0 && guided.x() < .062);
        assertEquals(List.of(0), Targeting.sweep(origin, origin.add(guided.mul(12)), .3, List.of(near)));
        var shoulder = new Targeting.Body(new Vec(3.2, 0, 3), .5, 2);
        assertEquals(List.of(0), Targeting.cone(origin, look, 5, 90, List.of(shoulder)));
    }

    @Test
    void ultimateWavesRespectReachAndDoNotChangeBasicAttacks() {
        for (WeaponSpec weapon : CombatData.armory().all()) {
            Move ult = weapon.ultimate();
            assertEquals(1.0, weapon.pulse(weapon.combo().getFirst(), 0));
            for (int i = 0; i < ult.hits(); i++) {
                double pulse = weapon.pulse(ult, i);
                assertTrue(pulse >= 0.6 && pulse <= 1, weapon.id());
            }
        }
        var hammer = CombatData.armory().get("terron");
        assertEquals(0.6, hammer.pulse(hammer.ultimate(), 0));
        assertEquals(1.0, hammer.pulse(hammer.ultimate(), 4));
    }

    private static List<Move> moves(WeaponSpec weapon) {
        List<Move> moves = new ArrayList<>(weapon.combo());
        moves.addAll(List.of(weapon.heavy(), weapon.skill1(), weapon.skill2(), weapon.ultimate()));
        for (int i = 0; i < moves.size(); i++)
            if (moves.get(i).then() != null) moves.add(moves.get(i).then());
        return moves;
    }

    @Test
    void theWeaponFileHoldsTwentyCompleteWeaponsWithKnownEffects() {
        List<WeaponSpec> weapons = CombatData.armory().all();
        assertEquals(20, weapons.size());
        assertEquals("kazen", CombatData.armory().starter().id());
        for (WeaponSpec weapon : weapons) {
            assertTrue(weapon.combo().size() >= 3, weapon.id());
            for (Move move : moves(weapon)) {
                // Lightning chains are drawn between the enemies they strike, not from the effect book.
                if (move.shape() == Move.Shape.CHAIN) continue;
                Timeline effect = CombatData.effect(move.vfx());
                assertNotNull(effect, weapon.id() + ": effect " + move.vfx());
                assertEquals(move.shape() == Move.Shape.SHOT, effect.flies(), weapon.id() + ": " + move.name());
            }
        }
    }

    @Test
    void theEffectsTheCodeAsksForExistAndStayWithinTheLowQualityBudget() {
        for (String name : List.of(
                "step",
                "equip",
                "ult_charge",
                "hit",
                "hit_crit",
                "kill",
                "burst",
                "react_shatter",
                "react_chain_shock",
                "react_fire_tornado",
                "react_abyss",
                "reveal_circle",
                "reveal_burst",
                "reveal_grand")) {
            Timeline effect = CombatData.effect(name);
            assertNotNull(effect, name);
            assertTrue(effect.displays(Quality.LOW) <= Quality.LOW.displays, name);
        }
    }

    @Test
    void aComboRunsThroughWindupHitAndRecoveryAndBuffersTheNextPress() {
        WeaponSpec weapon = CombatData.armory().get("kazen");
        Fighter fighter = new Fighter(weapon);
        Move first = weapon.combo().getFirst();
        assertEquals(Fighter.Answer.STARTED, fighter.request(Slot.BASIC, 0, false));
        int impact = -1, end = -1;
        boolean queued = false;
        for (int now = 1; now <= 40 && end < 0; now++) {
            if (!queued && now >= first.end() - 2) {
                assertEquals(Fighter.Answer.QUEUED, fighter.request(Slot.BASIC, now, false));
                queued = true;
            }
            for (Fighter.Event event : fighter.tick(now)) {
                if (event instanceof Fighter.Event.Impact && impact < 0) impact = now;
                if (event instanceof Fighter.Event.End) end = now;
            }
        }
        assertEquals(first.impactAt(0), impact);
        assertEquals(first.end(), end);
        // The buffered press became the second attack of the combo without another click.
        assertEquals(weapon.combo().get(1), fighter.current());
        assertEquals(Fighter.Answer.NOT_CHARGED, fighter.request(Slot.ULTIMATE, end, false));
    }

    @Test
    void onlyAFastSeriesOfHitsSharesOneNumber() {
        WeaponSpec wind = CombatData.armory().get("kazen"),
                hammer = CombatData.armory().get("terron");
        assertTrue(wind.ultimate().flurry());
        assertFalse(wind.combo().get(2).flurry());
        // Five slow blows of the hammer are five separate events.
        assertEquals(5, hammer.ultimate().hits());
        assertFalse(hammer.ultimate().flurry());
    }

    @Test
    void aDodgeTakesBackOnlyASwingThatHasJustBegun() {
        WeaponSpec weapon = CombatData.armory().get("terron");
        for (Slot slot : Slot.values()) {
            Fighter fighter = new Fighter(weapon);
            assertFalse(fighter.stray(0), "nothing to take back");
            assertEquals(Fighter.Answer.STARTED, fighter.request(slot, 0, true));
            boolean swing = slot == Slot.BASIC || slot == Slot.HEAVY;
            assertEquals(swing, fighter.stray(0), slot + " on its first tick");
            assertEquals(swing, fighter.stray(1), slot + " one tick later");
            assertFalse(fighter.stray(2), slot + " is a real attack by now");
        }
    }

    @Test
    void aSwingHitsWhatStandsInFrontAndNotBehind() {
        List<Targeting.Body> bodies =
                List.of(new Targeting.Body(new Vec(0, 0, 3), 0.5, 2), new Targeting.Body(new Vec(0, 0, -3), 0.5, 2));
        assertEquals(List.of(0), Targeting.cone(new Vec(0, 0, 0), new Vec(0, 0, 1), 4, 110, bodies));
    }

    @Test
    void theLoadoutSurvivesSavingAndDuplicatesTurnIntoExperience() {
        var armory = CombatData.armory();
        Loadout loadout = new Loadout(armory.starter());
        assertTrue(loadout.grant(armory.get("hyora")).fresh());
        assertEquals(Loadout.DUPLICATE_XP, loadoutXp(loadout, armory.get("hyora")));
        loadout.equip("hyora");
        loadout.quality = 0;
        Loadout loaded = Loadout.load(loadout.save(), armory);
        assertEquals("hyora", loaded.equipped());
        assertEquals(0, loaded.quality);
        assertEquals(Loadout.DUPLICATE_XP, loaded.state("hyora").xp);
        assertEquals("kazen", Loadout.load("garbage", armory).equipped());
    }

    /** A loadout written before the "effects of others" setting existed reads as before, and the new field adds on. */
    @Test
    void loadoutsSavedBeforeTheOthersSettingStillLoad() {
        var armory = CombatData.armory();
        String old = "1;hyora;kazen;1;80;kazen:0:0:;hyora:240:1:";
        Loadout loaded = Loadout.load(old, armory);
        assertEquals("hyora", loaded.equipped());
        assertEquals(1, loaded.quality);
        assertEquals(80, loaded.volume);
        assertEquals(240, loaded.state("hyora").xp);
        assertEquals(1, loaded.state("hyora").path);
        assertEquals(0, loaded.others, "no setting saved: effects of others are shown in full");
        assertEquals(
                "1;hyora;;1;80;kazen:0:0:;hyora:240:1:",
                loaded.save(),
                "an old save is written back unchanged, without the second weapon (removed 2026-12-21)");
        Loadout with = Loadout.load("1;hyora;kazen;1;80;@inni:2;kazen:0:0:;hyora:240:1:", armory);
        assertEquals(2, with.others);
        assertEquals("hyora", with.equipped());
        assertEquals(240, with.state("hyora").xp);
    }

    private static int loadoutXp(Loadout loadout, WeaponSpec weapon) {
        loadout.grant(weapon);
        return loadout.state(weapon.id()).xp;
    }

    @Test
    void rarerWeaponsAreStrongerAndTheRollTableAddsUp() {
        int total = 0;
        for (Rarity rarity : Rarity.values()) total += rarity.weight;
        assertEquals(Rarity.TOTAL, total);
        assertEquals(Rarity.COMMON, Rarity.roll(0, 0));
        assertEquals(Rarity.DIVINE, Rarity.roll(Rarity.TOTAL - 1, 0));
        assertTrue(Rarity.MYTHIC.power > Rarity.EPIC.power);
    }

    /** Counted by hand: the hits of the combo with every critical one at its average, and what it leaves on the enemy. */
    @Test
    void theStrengthOfAWeaponIsWhatItsComboDoesInASecond() {
        for (WeaponSpec weapon : CombatData.armory().all()) {
            double hits = 0;
            int ticks = 0;
            Set<Status> left = EnumSet.noneOf(Status.class);
            for (int step = 0; step < weapon.combo().size(); step++) {
                Move attack = weapon.combo().get(step);
                double chance = weapon.crit() + (step == weapon.combo().size() - 1 ? Damage.FINISHER_CRIT : 0);
                hits += attack.total() * (1 + chance * (weapon.critMult() - 1));
                ticks += attack.duration() + attack.hits() * attack.hitstop();
                if (attack.status() != null) left.add(attack.status());
            }
            double weakness = left.stream().mapToDouble(Status::vulnerability).sum();
            double plain = weapon.damage() * weapon.rarity().power * hits / ticks * 20;
            int strength = weapon.strength(1);
            // Burning, bleeding and freezing come and go in their own time.
            if (left.contains(Status.CHILL) || left.stream().anyMatch(status -> status.pulse > 0))
                assertTrue(strength > plain && strength < plain * 1.25, weapon.id() + " " + strength + " " + plain);
            else assertEquals(plain * (1 + weakness), strength, .8, weapon.id());
            for (int level = 1; level < WeaponSpec.MAX_LEVEL; level++)
                assertTrue(weapon.strength(level + 1) > weapon.strength(level), weapon.id() + " " + level);
        }
    }

    @Test
    void theAnvilForgesOneLevelAtATimeUpToTheTop() {
        var armory = CombatData.armory();
        Loadout loadout = new Loadout(armory.starter());
        String id = loadout.equipped();
        for (int level = 1; level < WeaponSpec.MAX_LEVEL; level++) {
            assertEquals(level, loadout.state(id).level());
            assertTrue(loadout.forge(id));
        }
        assertEquals(WeaponSpec.MAX_LEVEL, loadout.state(id).level());
        assertEquals(false, loadout.forge(id));
        assertTrue(Loadout.forgePrice(19) > Loadout.forgePrice(1));
    }
}
