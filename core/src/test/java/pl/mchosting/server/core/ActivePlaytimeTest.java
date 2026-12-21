package pl.mchosting.server.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.api.AccountXp;

class ActivePlaytimeTest {

    @Test
    void tenActiveMinutesGiveXp() {
        ActivePlaytime playtime = new ActivePlaytime();
        UUID id = UUID.randomUUID();
        long total = playtime.minute(id, 0);
        for (int i = 1; i <= AccountXp.PLAYTIME_MINUTES; i++) {
            total += playtime.minute(id, i);
        }
        assertEquals(AccountXp.PLAYTIME, total);
    }

    @Test
    void standingStillGivesNothing() {
        ActivePlaytime playtime = new ActivePlaytime();
        UUID id = UUID.randomUUID();
        long total = 0;
        for (int i = 0; i < 100; i++) {
            total += playtime.minute(id, 7);
        }
        assertEquals(0, total);
    }
}
