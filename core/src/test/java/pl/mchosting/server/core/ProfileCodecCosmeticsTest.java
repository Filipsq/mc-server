package pl.mchosting.server.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import java.util.Optional;
import java.util.Properties;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.api.Cosmetics;
import pl.mchosting.server.api.PlayerProfile;

class ProfileCodecCosmeticsTest {

    private final UUID id = UUID.randomUUID();

    @Test
    void cosmeticsRoundTrip() {
        Cosmetics cosmetics = Cosmetics.NONE.withOwned("aura.zielona").withWorn("aura", Optional.of("aura.zielona"));
        PlayerProfile profile = PlayerProfile.fresh(id, Instant.EPOCH).withCosmetics(cosmetics);
        assertEquals(profile, ProfileCodec.decode(id, ProfileCodec.encode(profile)));
    }

    @Test
    void oldSaveHasNoCosmetics() {
        Properties properties = ProfileCodec.encode(PlayerProfile.fresh(id, Instant.EPOCH));
        properties.remove("cosmetics");
        assertEquals(Cosmetics.NONE, ProfileCodec.decode(id, properties).cosmetics());
    }

    @Test
    void wornButNotOwnedIsSkipped() {
        Properties properties = ProfileCodec.encode(PlayerProfile.fresh(id, Instant.EPOCH));
        properties.setProperty("worn.aura", "aura.zielona");
        assertEquals(Cosmetics.NONE, ProfileCodec.decode(id, properties).cosmetics());
    }
}
