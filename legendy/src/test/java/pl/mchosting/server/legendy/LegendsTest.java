package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

final class LegendsTest {
    @Test
    void hudShowsCooldownSecondsRoundedUpUntilReady() {
        assertEquals(0, HudFace.seconds(0));
        assertEquals(1, HudFace.seconds(1));
        assertEquals(1, HudFace.seconds(20));
        assertEquals(2, HudFace.seconds(21));
        assertEquals(HudFace.MAX_SECONDS, HudFace.seconds(5000));
    }

    @Test
    void hudNeverShowsZeroHeartsAndFillsThemAtFullHealth() {
        assertEquals(1, HudFace.halfHearts(0, 100));
        assertEquals(1, HudFace.halfHearts(1, 100));
        assertEquals(7, HudFace.halfHearts(35, 100));
        assertEquals(20, HudFace.halfHearts(100, 100));
        assertEquals(10, HudFace.halfHearts(58, 116));
    }

    @Test
    void hudMarksSkillsAndHidesASingleHitCombo() {
        assertEquals(HudFace.Mark.COOLING, HudFace.mark(3, true));
        assertEquals(HudFace.Mark.DRY, HudFace.mark(0, false));
        assertEquals(HudFace.Mark.READY, HudFace.mark(0, true));
        assertEquals(0, HudFace.combo(1));
        assertEquals(4, HudFace.combo(4));
    }

    @Test
    void oddsAndProtection() {
        int[] counts = new int[7];
        IntStream.range(0, 100000).forEach(i -> counts[Roster.rarity(i)]++);
        assertArrayEquals(new int[] {50000, 30000, 14000, 5000, 900, 99, 1}, counts);
        Roster r = new Roster();
        Random rng = new Random(1);
        // The guarantee of an egg gives the next rarer companion still missing, then the one after it.
        int[] pool = Atlas.pool(0);
        for (int step = 0; step < 2; step++) {
            r.pity[0] = 29;
            int next = 1;
            while (r.owns(pool[next])) next++;
            assertEquals(next, r.target(0));
            assertEquals(pool[next], r.summon(rng));
            assertEquals(0, r.pity[0]);
        }
        // Other eggs keep their own counter.
        r.pity[5] = 7;
        r.pity[0] = 0;
        r.gems = 100;
        r.summon(rng);
        assertEquals(7, r.pity[5]);
        r.gems = 49;
        assertEquals(-1, r.summon(rng));
        assertEquals(49, r.gems);
    }

    @Test
    void teamAndEvolutionSurviveReconnect() {
        Roster r = new Roster();
        assertFalse(r.toggle(0));
        assertFalse(r.toggle(1));
        for (int i = 1; i <= 4; i++) {
            r.xp[i] = 1;
            assertEquals(i < Roster.TEAM_MAX, r.toggle(i));
        }
        assertTrue(r.toggle(1));
        assertTrue(r.toggle(4));
        r.gems = r.price(4);
        assertTrue(r.evolve(4));
        assertFalse(r.evolve(4));
        assertEquals(16, r.power(4));
        r.reward(0, true);
        r.pity[3] = 13;
        assertEquals(r.save(), Roster.load(r.save()).save());
    }

    @Test
    void campaignCanBeCompletedWithoutRareHeroes() {
        Roster r = new Roster();
        for (int i = 1; i <= 3; i++) {
            r.xp[i] = 1;
            r.toggle(i);
        }
        r.gems = 0;
        for (int zone = 0; zone < 3; zone++) {
            assertEquals(zone, r.unlocked);
            int runs = 0;
            while (!clear(r, zone)) {
                assertTrue(++runs <= 6, "Too many retries in " + zone);
                if (zone > 0) assertTrue(clear(r, zone - 1));
                for (int id : r.team) r.evolve(id);
            }
            for (int id : r.team) r.evolve(id);
        }
        assertEquals(3, r.unlocked);
    }

    private boolean clear(Roster r, int zone) {
        Battle b = new Battle(zone, 1);
        for (int t = 0; t < 120; t++) {
            if (t % 6 == 0) b.cast(0, r.power(0));
            if (b.atThreshold()) b.awakened = true;
            Battle.Result result = b.tick(List.of(r));
            if (result == Battle.Result.WIN) return true;
            if (result == Battle.Result.LOSS) return false;
        }
        throw new AssertionError("Battle timeout");
    }

    @Test
    void defeatDoesNotUnlockZone() {
        Roster r = new Roster();
        Battle b = new Battle(0, 1);
        Battle.Result result = null;
        for (int i = 0; i < 100; i++) {
            result = b.tick(List.of(r));
            if (result == Battle.Result.LOSS || result == Battle.Result.WIN) break;
        }
        assertEquals(Battle.Result.LOSS, result);
        assertEquals(0, r.unlocked);
    }

    @Test
    void duoEarnsSeparateRewards() {
        Roster r = new Roster(), friend = new Roster();
        Battle b = new Battle(0, 2);
        for (int i = 0; i < Battle.FINAL; i++) {
            b.enemy = 1;
            if (b.boss()) {
                assertEquals(Battle.Result.FIGHT, b.tick(List.of(r, friend)));
                b.awakened = true;
                b.enemy = 1;
            }
            b.tick(List.of(r, friend));
        }
        assertEquals(354, r.gems);
        assertEquals(1, friend.unlocked);
        assertEquals(r.save(), friend.save());
    }

    @Test
    void bossPatternsHaveSafeAreas() {
        Hazard axe = new Hazard(0, 0, 6, false);
        assertTrue(axe.hits(0, 8));
        assertFalse(axe.hits(3, 8));
        Hazard curse = new Hazard(1, 0, 0, true);
        assertTrue(curse.hits(4, 4));
        assertFalse(curse.hits(4, -4));
        Hazard frost = new Hazard(2, 0, 0, true);
        assertTrue(frost.hits(6, 0));
        assertFalse(frost.hits(4, 0));
    }

    @Test
    void phoenixAndMirrorProtectSharedHealth() {
        Battle b = new Battle(0, 1);
        b.cast(8, 10);
        b.hurt(20);
        assertEquals(100, b.health);
        b.cast(10, 10);
        b.hurt(110);
        assertEquals(35, b.health);
        b.hurt(40);
        assertTrue(b.health <= 0);
    }

    @Test
    void weaponSelectionSkipsLockedWeaponsAndKeepsExistingMastery() {
        var roster = new Roster();
        assertEquals(Arsenal.PHOENIX, Arsenal.PHOENIX.nextAvailable(roster));
        roster.mastery[Arsenal.STAR.ordinal()] = 1;
        assertEquals(Arsenal.STAR, Arsenal.PHOENIX.nextAvailable(roster));
        roster.unlocked = Arsenal.STORM.requiredDungeons();
        assertEquals(Arsenal.STORM, Arsenal.PHOENIX.nextAvailable(roster));
    }

    @Test
    void everyDungeonUnlocksOneEgg() {
        var pools = new java.util.HashSet<String>();
        Roster r = new Roster();
        assertEquals(50, Atlas.EGGS);
        for (int i = 0; i < Atlas.EGGS; i++) {
            assertEquals(i, HatcheryLayout.slot(i).egg());
            assertTrue(pools.add(java.util.Arrays.toString(Atlas.pool(i))));
            assertEquals(Atlas.ROLLS, java.util.Arrays.stream(Atlas.weights(i)).sum());
            assertEquals(
                    Atlas.RESULTS,
                    java.util.Arrays.stream(Atlas.pool(i)).distinct().count());
            assertEquals(i, r.unlocked);
            r.gems = Atlas.cost(i);
            if (i + 1 < Atlas.EGGS) assertEquals(-1, r.hatch(i + 1, new Random(i)), "the next one is still locked");
            assertTrue(r.hatch(i, new Random(i)) >= 0);
            assertEquals(0, r.gems);
            for (int wave = 1; wave <= 5; wave++) r.reward(i, wave == 5);
        }
        assertEquals(49, r.unlocked);
    }

    /** Fiq 2027-01-02: every egg has its star, so that an older one is still worth opening. */
    @Test
    void theStarOfAnEggIsInNoOtherAndTheRarestThere() {
        for (int egg = 0; egg < Atlas.EGGS; egg++) {
            int[] pool = Atlas.pool(egg);
            int star = Atlas.star(egg);
            assertEquals(star, pool[pool.length - 1]);
            for (int i = 1; i < pool.length; i++) assertTrue(Roster.rank(pool[i - 1]) <= Roster.rank(pool[i]));
            for (int i = 0; i < pool.length; i++)
                assertTrue(Atlas.weights(egg)[i] >= Atlas.weights(egg)[pool.length - 1], "egg " + egg);
            assertTrue(Roster.rank(star) >= 3, "an epic one at least");
            for (int other = 0; other < Atlas.EGGS; other++)
                if (other != egg)
                    assertTrue(java.util.Arrays.stream(Atlas.pool(other)).noneMatch(id -> id == star), star + "");
            // Dearer eggs are better ones.
            if (egg > 0) assertTrue(Atlas.cost(egg) > Atlas.cost(egg - 1));
        }
    }

    @Test
    void aWholeEggPaysOnceAndThatIsSaved() {
        Roster r = new Roster();
        for (int id : Atlas.pool(3)) r.xp[id] = Math.max(1, r.xp[id]);
        r.xp[Atlas.star(3)] = 0;
        r.gems = 0;
        assertEquals(java.util.List.of(), r.collect());
        r.receive(Atlas.star(3));
        assertEquals(java.util.List.of(3), r.collect());
        assertEquals(Atlas.prize(3), r.gems);
        assertEquals(java.util.List.of(), r.collect());
        Roster again = Roster.load(r.save());
        assertTrue(again.prized[3]);
        assertEquals(java.util.List.of(), again.collect());
        assertEquals(Atlas.prize(3), again.gems);
    }

    /** A save of 2027-01-01, with two eggs for every dungeon: nothing of it gets lost. */
    @Test
    void aSaveWithAHundredEggsKeepsEverything() {
        StringBuilder old = new StringBuilder("6,4321,17,0," + Roster.NAMES.length);
        for (int id = 0; id < Roster.NAMES.length; id++)
            old.append(',')
                    .append(id % 7)
                    .append(',')
                    .append(id % 5)
                    .append(',')
                    .append(id % 3);
        for (int k = 0; k < 8; k++) old.append(',').append(k).append(',').append(10 + k);
        for (int egg = 0; egg < 100; egg++) old.append(',').append(egg * 7 % 30);
        old.append(",14,3,2,8,9,10");
        Roster r = Roster.load(old.toString());
        for (int round = 0; round < 2; round++) {
            assertEquals(4321, r.gems);
            assertEquals(17, r.unlocked);
            for (int id = 0; id < Roster.NAMES.length; id++) {
                assertEquals(id % 7, r.xp[id]);
                assertEquals(id % 5, r.stars[id]);
                assertEquals(id % 3, r.copies[id]);
            }
            for (int k = 0; k < 8; k++) {
                assertEquals(k, r.mastery[k]);
                assertEquals(10 + k, r.path[k]);
            }
            for (int egg = 0; egg < Atlas.EGGS; egg++) {
                assertEquals(Math.max(egg * 2 * 7 % 30, (egg * 2 + 1) * 7 % 30), r.pity[egg]);
                assertFalse(r.prized[egg]);
            }
            assertEquals(14, r.shells);
            assertEquals(3, r.rainbow);
            assertEquals(2, r.clover);
            assertEquals(java.util.List.of(8, 9, 10), r.team);
            r = Roster.load(r.save());
        }
    }

    @Test
    void deployedRosterSurvivesUpgradeAndReentry() {
        Roster r = Roster.load("2,555,12,4,21,91,2" + ",0,0".repeat(19) + ",33,1,20,0");
        assertEquals(555, r.gems);
        assertEquals(12, r.unlocked);
        assertEquals(33, r.xp[20]);
        assertEquals(1, r.stars[20]);
        assertEquals(java.util.List.of(20, 0), r.team);
        assertTrue(r.save().startsWith("7,"));
        assertEquals(r.save(), Roster.load(r.save()).save());
    }

    @Test
    void legacySaveAndExchanges() {
        Roster r = Roster.load("1,150,2,6,1,0" + ",0,0".repeat(14) + ",0");
        assertEquals(2, r.unlocked);
        Roster other = new Roster();
        r.copies[0] = 3;
        other.xp[1] = 1;
        other.copies[1] = 1;
        assertTrue(r.trade(0, other, 1));
        assertFalse(r.trade(0, other, 1));
        assertTrue(r.merge(0));
        assertEquals(0, r.copies[0]);
        assertEquals(1, r.xp[1]);
        assertEquals(r.save(), Roster.load(r.save()).save());
    }

    @Test
    void completeCollectionIsReachableAndPersists() {
        var ids = new java.util.HashSet<Integer>();
        for (int egg = 0; egg < Atlas.EGGS; egg++) for (int id : Atlas.pool(egg)) ids.add(id);
        assertEquals(Roster.ULTIMATE, ids.size());
        assertEquals(Roster.NAMES.length, java.util.Set.of(Roster.NAMES).size());
        assertEquals(Roster.NAMES.length, java.util.Set.of(Roster.SKILLS).size());
        Roster roster = Roster.load("2,555,22,4,91,2,7" + ",0,0,0".repeat(14) + ",0");
        assertEquals(7, roster.copies[0]);
        assertEquals(91, roster.xp[0]);
        for (int id : ids) {
            roster.xp[id] = 10;
            new Battle(49, 1).cast(id, roster.power(id));
        }
        assertTrue(roster.toggle(164));
        assertEquals(roster.save(), Roster.load(roster.save()).save());
    }

    @Test
    void eachDistrictHasItsOwnBossAndDodge() {
        assertEquals(10, java.util.Set.of(Battle.BOSSES).size());
        for (int level = 0; level < 50; level++) {
            Battle battle = new Battle(level, 1);
            assertEquals(level / 5, battle.zone);
            Hazard attack = new Hazard(battle.zone, 0, 3, true);
            assertTrue(attack.hits(0, 3));
            boolean safe = false;
            for (int x = -5; x <= 5; x++) for (int z = -2; z <= 8; z++) safe |= !attack.hits(x, z);
            assertTrue(safe);
        }
    }

    @Test
    void onlyFinalBossUnlocksNextDungeon() {
        Roster roster = new Roster();
        Battle b = new Battle(0, 1);
        for (int wave = 1; wave <= 10; wave++) {
            assertEquals(0, roster.unlocked);
            assertEquals(wave == 3 || wave == 6 || wave == 9, b.mini());
            assertEquals(wave == 10, b.boss());
            b.enemy = 1;
            if (wave == 10) {
                assertEquals(Battle.Result.FIGHT, b.tick(List.of(roster)));
                b.awakened = true;
                b.enemy = 1;
            }
            assertEquals(wave == 10 ? Battle.Result.WIN : Battle.Result.CLEAR, b.tick(List.of(roster)));
        }
        assertEquals(1, roster.unlocked);
    }

    @Test
    void minibossRepeatsOneAttackAndFinalCyclesThree() {
        for (int wave : new int[] {3, 6, 9, 10}) {
            var moves = new java.util.HashSet<Integer>();
            for (int count = 0; count < 12; count++) moves.add(Hazard.attack(wave, count));
            assertEquals(wave == 10 ? 3 : 1, moves.size());
        }
    }

    @Test
    void eachBossHasThreeDifferentDodgeablePatterns() {
        for (int zone = 0; zone < 10; zone++) {
            for (boolean rage : new boolean[] {false, true}) {
                var shapes = new java.util.HashSet<String>();
                for (int move = 0; move < 6; move++) {
                    Hazard hazard = new Hazard(zone, 2, 4, rage, move);
                    StringBuilder mask = new StringBuilder();
                    for (int x = -10; x <= 10; x++)
                        for (int z = -10; z <= 10; z++) {
                            if (x * x + z * z < 110) mask.append(hazard.hits(x, z) ? 'X' : '.');
                        }
                    assertTrue(mask.indexOf("X") >= 0 && mask.indexOf(".") >= 0);
                    if (move < 3) assertTrue(shapes.add(mask.toString()));
                }
            }
        }
    }

    @Test
    void arsenalProgress() {
        Roster r = new Roster();
        r.mastery[7] = 30;
        r.path[7] = 1;
        Roster copy = Roster.load(r.save());
        assertEquals(30, copy.mastery[7]);
        assertEquals(1, copy.path[7]);
        String[] old = r.save().split(",");
        // Format 3 had neither the count of companions, nor weapon mastery, nor anything after it but the team.
        old[0] = "3";
        String v3 = String.join(",", java.util.Arrays.copyOf(old, 4)) + ","
                + String.join(",", java.util.Arrays.copyOfRange(old, 5, 5 + 3 * Roster.ULTIMATE)) + ","
                + String.join(",", java.util.Arrays.copyOfRange(old, old.length - r.team.size(), old.length));
        assertEquals(r.team, Roster.load(v3).team);
    }

    @Test
    void comboAndEnergy() {
        var c = new Arsenal.Chain();
        assertEquals(1, c.hit(0));
        assertEquals(2, c.hit(5));
        assertEquals(3, c.hit(10));
        assertEquals(34, c.energy);
        assertEquals(1, c.hit(20));
        assertFalse(c.spend());
        c.charge(100);
        assertEquals(100, c.energy);
        assertTrue(c.spend());
        assertFalse(c.spend());
    }

    @Test
    void uniqueSkills() {
        java.util.Set<String> outcomes = new java.util.HashSet<>();
        for (Arsenal w : Arsenal.values()) {
            Battle b = new Battle(0, 1);
            b.enemy = 1000;
            b.health = 70;
            w.apply(b, 1);
            outcomes.add(b.enemy + "," + b.fire + "," + b.freeze + "," + b.shield + "," + b.health + "," + b.marks);
        }
        assertEquals(8, outcomes.size());
    }

    @Test
    void evadeNormalWave() {
        Battle b = new Battle(0, 1);
        b.enemy = 1000;
        b.tick(List.of(new Roster()), true, true);
        assertEquals(100, b.health);
        assertTrue(b.enemy < 1000);
        b.tick(List.of(new Roster()), true, false);
        assertEquals(98, b.health);
    }

    @Test
    void distinctRoomsAndBalancedGroups() {
        java.util.Set<Integer> centers = new java.util.HashSet<>();
        for (int level = 0; level < 50; level++) {
            java.util.Set<Integer> roles = new java.util.HashSet<>();
            for (int wave = 1; wave <= 10; wave++) {
                int z = Route.z(level, wave);
                assertTrue(centers.add(z));
                for (int dz = -23; dz <= 23; dz++) assertEquals(10 * level + wave - 1, Route.index(z + dz));
                if (wave % 3 == 0 || wave == 10) continue;
                int solo = Route.size(level, wave, 1), duo = Route.size(level, wave, 2);
                assertTrue(solo >= 9 && duo >= solo && duo <= Route.CROWD);
                for (int i = 0; i < solo; i++) roles.add(Route.role(level, wave, i));
            }
            assertEquals(10, roles.size());
        }
        assertEquals(500, centers.size());
    }

    @Test
    void gradeAndShield() {
        Battle b = new Battle(0, 1);
        b.shield = 4;
        b.hurt(9);
        assertEquals(5, b.taken);
        assertEquals("SSS", Route.grade(400, b.taken));
        assertEquals("D", Route.grade(2400, 90));
    }

    @Test
    void transformationStopsBurstOnlyOnce() {
        for (int level = 0; level < 50; level++) {
            Battle b = new Battle(level, 2);
            b.enemy = -999;
            assertFalse(b.atThreshold());
            b.wave = 10;
            assertTrue(b.atThreshold());
            assertEquals(b.maxEnemy() * (level % 5 == 4 ? 7 : 5) / 10, b.enemy);
            b.awakened = true;
            b.enemy = 0;
            assertFalse(b.atThreshold());
            assertEquals(0, b.enemy);
        }
    }

    @Test
    void eachSignatureHasReachableSafeTiles() {
        java.util.Set<String> patterns = new java.util.HashSet<>();
        for (int zone = 0; zone < 10; zone++) {
            Hazard h = new Hazard(zone, 0, 0, true, Hazard.SIGNATURE);
            StringBuilder pattern = new StringBuilder();
            int safe = 0, hits = 0;
            for (int x = -10; x <= 10; x++)
                for (int z = -10; z <= 10; z++)
                    if (x * x + z * z <= 100) {
                        boolean hit = h.hits(x, z);
                        pattern.append(hit ? 'x' : '.');
                        if (hit) hits++;
                        else safe++;
                    }
            assertTrue(safe >= 30 && hits >= 30, "zone " + zone);
            assertTrue(patterns.add(pattern.toString()));
        }
        assertArrayEquals(
                new int[] {6, 0, 1, 2, 6},
                IntStream.range(0, 5).map(Hazard::secondMove).toArray());
    }

    @Test
    void sixFormsForEveryCompanion() {
        Roster r = new Roster();
        r.gems = 0;
        for (int id = 0; id < Roster.NAMES.length; id++)
            for (int n = 1; n <= 5; n++) r.gems += Roster.EVOLVE_PRICE[Roster.rank(id)] * n;
        for (int id = 0; id < Roster.NAMES.length; id++) {
            r.xp[id] = 1;
            for (int n = 1; n <= 5; n++) {
                int before = r.power(id);
                assertTrue(r.evolve(id));
                assertTrue(r.power(id) > before);
            }
            r.copies[id] = 2;
            assertFalse(r.merge(id));
            assertEquals(2, r.copies[id]);
        }
        assertEquals(0, r.gems);
        assertArrayEquals(r.stars, Roster.load(r.save()).stars);
        r.stars[0] = 4;
        assertTrue(r.merge(0));
        assertEquals(5, r.stars[0]);
        r.gems = r.price(0) - 1;
        assertFalse(r.evolve(0));
        assertEquals(r.price(0) - 1, r.gems);
    }

    @Test
    void pairsWorkEitherWayAndExpire() {
        for (var p : Affinity.Pair.values()) {
            var link = new Affinity.Link();
            int a = companion(p.a), b = companion(p.b);
            assertNull(link.trigger(a, 0));
            assertEquals(p, link.trigger(b, 16));
            assertNull(link.trigger(b, 17));
            assertEquals(p, link.trigger(a, 18));
            assertNull(link.trigger(a, 19));
            assertNull(link.trigger(b, 36));
        }
    }

    /** The first companion of an element. */
    private static int companion(Affinity element) {
        return IntStream.range(0, Roster.GROUP).filter(element::in).findFirst().orElseThrow();
    }

    @Test
    void eclipseAndIceTrio() {
        var r = new Roster();
        r.team.addAll(List.of(2, 14));
        r.stars[0] = 5;
        assertTrue(Affinity.ICE.trio(r));
        var chain = new Arsenal.Chain();
        var battle = new Battle(0, 1);
        int hp = battle.enemy;
        Affinity.enhance(battle, r, 0, chain, Affinity.Pair.ECLIPSE);
        assertEquals(hp - r.power(0), battle.enemy);
        assertEquals(3, battle.freeze);
        assertEquals(21, battle.shield);
        assertEquals(1, battle.marks);
        assertEquals(4, chain.energy);
        assertEquals(20, Affinity.cooldown(r, 0));
    }

    @Test
    void guildBankAndPrerequisites(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) {
        var file = dir.resolve("guilds.properties");
        var g = new Guilds(file);
        var leader = java.util.UUID.randomUUID();
        var other = java.util.UUID.randomUUID();
        g.commit(java.util.Map.of(
                "member." + leader,
                "test",
                "owner.test",
                leader.toString(),
                "member." + other,
                "test",
                "points." + other,
                "600000"));
        assertFalse(g.donate(other, -1));
        assertTrue(g.donate(other, 600000));
        assertFalse(g.donate(other, 1));
        assertFalse(g.buy(other, 0));
        assertFalse(g.buy(leader, 6));
        for (int i = 0; i < 5; i++) assertTrue(g.buy(leader, i));
        assertFalse(g.buy(leader, 6));
        assertTrue(g.buy(leader, 5));
        assertTrue(g.buy(leader, 6));
        var loaded = new Guilds(file);
        assertEquals(7, loaded.rank(other, 0));
        assertTrue(loaded.crown(other, 0));
        assertFalse(loaded.crown(other, 1));
        assertEquals(0, loaded.rank(other, 1));
        assertEquals(50000, loaded.amount("bank.test"));
        assertFalse(loaded.buy(leader, 0));
    }

    @Test
    void endgameScaling() {
        var normal = new Battle(49, 2);
        assertEquals(normal.maxEnemy() * 2, new Battle(49, 2, Challenge.NIGHTMARE, 1).maxEnemy());
        assertTrue(new Battle(49, 2, Challenge.RAID, 1).boss());
        assertFalse(Challenge.RUSH.continues(10));
        assertEquals(49, Challenge.RUSH.level(10));
        assertTrue(new Battle(49, 2, Challenge.TOWER, 5000).maxEnemy() > 0);
    }

    @Test
    void rescueOnlyAfterPhoenixAndOnce() {
        Battle b = new Battle(0, 2);
        b.phoenix = true;
        b.hurt(110);
        assertFalse(b.rescue(2));
        b.hurt(50);
        assertFalse(b.rescue(1));
        assertTrue(b.rescue(2));
        assertEquals(35, b.health);
        b.hurt(40);
        assertFalse(b.rescue(2));
        assertTrue(b.health <= 0);
    }

    @Test
    void guildHistoryAndPermissions(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) {
        var path = dir.resolve("guilds.properties");
        var guilds = new Guilds(path);
        var a = java.util.UUID.randomUUID();
        var b = java.util.UUID.randomUUID();
        guilds.commit(java.util.Map.of(
                "member." + a,
                "test",
                "owner.test",
                a.toString(),
                "member." + b,
                "test",
                "points." + b,
                "15000",
                "bank.test",
                "5000",
                "name." + b,
                "Gracz"));
        assertTrue(guilds.donate(b, 12000));
        assertFalse(guilds.donate(b, 4000));
        assertTrue(guilds.buy(a, 0));
        assertEquals(17000, guilds.amount("bank.test") + guilds.spent("test"));
        assertEquals(12000, guilds.given("test", b));
        assertEquals(0, guilds.given("other", b));
        assertEquals(List.of(b, a), guilds.members("test"));
        assertFalse(guilds.manage(b, "test", a, false));
        assertTrue(guilds.manage(a, "test", b, true));
        assertFalse(guilds.manage(a, "test", b, false));
        assertTrue(guilds.manage(b, "test", a, false));
        var loaded = new Guilds(path);
        assertEquals(List.of(b), loaded.members("test"));
        assertEquals(12000, loaded.given("test", b));
        assertEquals(4, loaded.amount("seq.test"));
        assertTrue(loaded.data.getProperty("log.test.1").contains("Gracz"));
        assertEquals(7000, loaded.amount("bank.test"));
    }

    @Test
    void goblinKingAttacksFollowItsMovingOrigin() {
        var swing = new Hazard(0, 0, 0, false, 1, 5, 2);
        assertTrue(swing.hits(5, 2));
        assertFalse(swing.hits(0, -4));
        var charge = new Hazard(0, 5, 7, false, 0, 5, 2);
        assertTrue(charge.hits(5, 6));
        assertFalse(charge.hits(0, 6));
        assertFalse(charge.hits(5, -4));
    }

    @Test
    void ultimateFillsInTheLobbyInFifteenSeconds() {
        var chain = new Arsenal.Chain();
        int ready = 0;
        for (int tick = 1; tick <= 300; tick++) {
            assertTrue(chain.energy < 100);
            if (chain.rest(tick)) ready = tick;
        }
        assertEquals(300, ready);
        assertFalse(chain.rest(303));
        assertTrue(chain.spend());
        assertEquals(0, chain.energy);
    }
}
