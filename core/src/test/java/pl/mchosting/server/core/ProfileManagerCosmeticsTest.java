package pl.mchosting.server.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.api.CosmeticPurchase;
import pl.mchosting.server.api.PlayerProfile;

class ProfileManagerCosmeticsTest {

    private final UUID id = UUID.randomUUID();
    private final MemoryStore store = new MemoryStore();
    private final ProfileManager manager = new ProfileManager(
            store,
            Runnable::run,
            Clock.fixed(Instant.EPOCH, ZoneOffset.UTC),
            Logger.getAnonymousLogger(),
            (player, level) -> {});

    @Test
    void buyAndWear() throws IOException {
        manager.preload(id);
        assertTrue(manager.activate(id));
        manager.changeMcoins(id, 100);

        assertEquals(CosmeticPurchase.BOUGHT, manager.buyCosmetic(id, "aura.zielona", 40));
        assertEquals(60, manager.profile(id).orElseThrow().mcoins());
        assertEquals(CosmeticPurchase.ALREADY_OWNED, manager.buyCosmetic(id, "aura.zielona", 40));
        assertEquals(60, manager.profile(id).orElseThrow().mcoins());
        assertEquals(CosmeticPurchase.TOO_FEW_MCOINS, manager.buyCosmetic(id, "aura.ognista", 90));
        assertEquals(60, manager.profile(id).orElseThrow().mcoins());

        manager.wearCosmetic(id, "aura", Optional.of("aura.zielona"));
        assertEquals(
                Optional.of("aura.zielona"),
                manager.profile(id).orElseThrow().cosmetics().worn("aura"));
    }

    private static final class MemoryStore implements ProfileStore {
        final Map<UUID, PlayerProfile> saved = new HashMap<>();

        @Override
        public Optional<PlayerProfile> load(UUID playerId) {
            return Optional.ofNullable(saved.get(playerId));
        }

        @Override
        public void save(PlayerProfile profile) {
            saved.put(profile.playerId(), profile);
        }
    }
}
