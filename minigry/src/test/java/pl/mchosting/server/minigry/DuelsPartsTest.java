package pl.mchosting.server.minigry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.api.PlayerProfile;
import pl.mchosting.server.api.StatKey;

class DuelsPartsTest {

    @Test
    void duelRankThresholds() {
        assertEquals(DuelRank.BRAZ, DuelRank.of(0));
        assertEquals(DuelRank.BRAZ, DuelRank.of(899));
        assertEquals(DuelRank.SREBRO, DuelRank.of(900));
        assertEquals(DuelRank.SREBRO, DuelRank.of(1000));
        assertEquals(DuelRank.ZLOTO, DuelRank.of(1100));
        assertEquals(DuelRank.DIAMENT, DuelRank.of(1300));
        assertEquals(DuelRank.MISTRZ, DuelRank.of(1500));
        assertEquals(DuelRank.MISTRZ, DuelRank.of(5000));
    }

    @Test
    void duelStatsAreIndependentPerKitAndHaveValidUniqueIds() {
        PlayerProfile fresh = PlayerProfile.fresh(UUID.randomUUID(), Instant.parse("2026-11-27T12:00:00Z"));
        for (DuelKit kit : DuelKit.values()) {
            assertEquals(1000, DuelStats.rating(fresh, kit));
        }

        PlayerProfile updated =
                fresh.withStat(DuelStats.pointsGained(DuelKit.UHC), 40).withStat(DuelStats.pointsLost(DuelKit.UHC), 15);
        assertEquals(1025, DuelStats.rating(updated, DuelKit.UHC));
        for (DuelKit kit : DuelKit.values()) {
            if (kit != DuelKit.UHC) {
                assertEquals(1000, DuelStats.rating(updated, kit));
            }
        }

        Set<String> statIds = new HashSet<>();
        for (DuelKit kit : DuelKit.values()) {
            for (StatKey key : new StatKey[] {
                DuelStats.pointsGained(kit),
                DuelStats.pointsLost(kit),
                DuelStats.rankedGames(kit),
                DuelStats.rankedWins(kit)
            }) {
                assertTrue(StatKey.isValidId(key.id()), key.id());
                assertTrue(statIds.add(key.id()), "duplicate stat id: " + key.id());
            }
        }
    }

    @Test
    void queueIdsCoverAllModesAndValidateArguments() {
        assertEquals(12, QueueId.ALL.size());
        assertEquals(12, Set.copyOf(QueueId.ALL).size());

        assertEquals("/graj duels uhc ranking", QueueId.duel(DuelKit.UHC, true).command());
        assertEquals("/graj spleef", QueueId.of(GameType.SPLEEF).command());

        assertEquals(Duration.ofMinutes(10), QueueId.duel(DuelKit.UHC, true).timeLimit());
        assertEquals(Duration.ofMinutes(5), QueueId.of(GameType.SPLEEF).timeLimit());

        assertThrows(IllegalArgumentException.class, () -> new QueueId(GameType.DUELS, null, false));
        assertThrows(IllegalArgumentException.class, () -> new QueueId(GameType.SPLEEF, DuelKit.MIECZ, false));
        assertThrows(IllegalArgumentException.class, () -> new QueueId(GameType.SPLEEF, null, true));
    }

    @Test
    void duelKitsLookupAndRules() {
        assertEquals(Optional.of(DuelKit.NETHERYT), DuelKit.byId("netheryt"));
        assertEquals(Optional.empty(), DuelKit.byId("NETHERYT"));

        for (DuelKit kit : DuelKit.values()) {
            assertFalse(kit.description().isEmpty(), kit.name());
            if (kit == DuelKit.UHC) {
                assertTrue(kit.allowsBuilding());
                assertFalse(kit.naturalRegeneration());
            } else {
                assertFalse(kit.allowsBuilding());
                assertTrue(kit.naturalRegeneration());
            }
        }
    }
}
