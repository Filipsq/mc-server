package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigInteger;
import java.util.*;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LiveRankingTest {
    @Test
    void onlineBalanceOvertakesOfflineLeaderBetweenSaves(@TempDir java.nio.file.Path dir) throws Exception {
        var store = new HunterStore(dir, Logger.getAnonymousLogger());
        try {
            var a = UUID.randomUUID();
            var b = UUID.randomUUID();
            var top = new HashMap<UUID, Ranking.Entry>();
            store.load(a, "A");
            store.get(a).orElseThrow().addMoney(BigInteger.valueOf(Long.MAX_VALUE));
            store.unload(a);
            store.load(b, "B");
            for (var entry : store.ranking().get()) top.put(entry.playerId(), entry);
            assertEquals(a, Ranking.byMoney(top.values()).getFirst().playerId());
            var player = store.get(b).orElseThrow();
            player.addMoney(BigInteger.TEN.pow(24));
            store.overlayOnline(top);
            assertEquals(2, top.size());
            assertEquals(b, Ranking.byMoney(top.values()).getFirst().playerId());
            player.addMoney(player.money().negate());
            store.overlayOnline(top);
            assertEquals(a, Ranking.byMoney(top.values()).getFirst().playerId());
        } finally {
            store.close();
        }
    }
}
