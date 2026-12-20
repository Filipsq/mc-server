package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PodiumSkinTest {

    @Test
    void skinOfABestPlayerStaysAfterTheyLeaveAndRejoin(@TempDir java.nio.file.Path dir) throws Exception {
        var store = new HunterStore(dir, Logger.getAnonymousLogger());
        try {
            UUID best = UUID.randomUUID();
            store.load(best, "Best");
            store.get(best).orElseThrow().addMoney(1_000);
            store.rememberSkin(best, "textures-value", "signature");
            assertEquals(Optional.of(new HunterStore.Skin("textures-value", "signature")), store.skin(best));
            store.unload(best);
            // Gone with the player until the leaderboards read the saves again.
            assertTrue(store.skin(best).isEmpty());
            store.ranking().get();
            assertEquals(Optional.of(new HunterStore.Skin("textures-value", "signature")), store.skin(best));

            // Back without a skin on the profile (the skin plugin was slow): the save keeps the old one.
            store.load(best, "Best");
            store.unload(best);
            store.ranking().get();
            assertEquals("textures-value", store.skin(best).orElseThrow().value());
        } finally {
            store.close();
        }
    }

    @Test
    void onlyThePodiumKeepsSkinsInMemoryAndUnsignedSkinsWork(@TempDir java.nio.file.Path dir) throws Exception {
        var store = new HunterStore(dir, Logger.getAnonymousLogger());
        try {
            UUID[] players = new UUID[Ranking.PODIUM_PLACES + 1];
            for (int i = 0; i < players.length; i++) {
                players[i] = UUID.randomUUID();
                store.load(players[i], "P" + i);
                store.get(players[i]).orElseThrow().addMoney(1_000 * (i + 1));
                store.rememberSkin(players[i], "skin" + i, i == 1 ? " " : "sig" + i);
                store.unload(players[i]);
            }
            store.ranking().get();
            assertTrue(store.skin(players[0]).isEmpty(), "the poorest is off the podium");
            assertEquals(
                    new HunterStore.Skin("skin1", null), store.skin(players[1]).orElseThrow());
            assertEquals(
                    new HunterStore.Skin("skin3", "sig3"),
                    store.skin(players[3]).orElseThrow());
        } finally {
            store.close();
        }
    }
}
