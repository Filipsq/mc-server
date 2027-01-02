package pl.mchosting.server.rangi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.rangi.ChatGuard.Answer;

class ChatGuardTest {

    private static final long HOUR = 3_600_000;
    private static final long FRESH = 2 * 60_000;
    private static final String INSULT = "ten admin to bardzo zły człowiek";

    private final ChatGuard guard = new ChatGuard();

    private static UUID player(int number) {
        return new UUID(0, number);
    }

    private Answer say(int player, long played, String text, long now) {
        return guard.message(player(player), played, text, now).answer();
    }

    @Test
    void ordinaryTalkGoesThrough() {
        assertEquals(Answer.OK, say(1, HOUR, "siema", 0));
        assertEquals(Answer.OK, say(2, HOUR, "siema", 100));
        assertEquals(Answer.OK, say(3, HOUR, "Siema!", 200));
        assertEquals(Answer.OK, say(4, HOUR, "siemaaa", 300));
        assertEquals(Answer.OK, say(1, HOUR, "kto gra w łowców?", 1_500));
        assertEquals(Answer.OK, say(1, HOUR, "gg", 3_000));
        assertEquals(Answer.OK, say(1, HOUR, "gg", 4_000));
    }

    @Test
    void anAttackOfNewAccountsNeverReachesTheChat() {
        int alarms = 0;
        for (int i = 1; i <= 9; i++) {
            ChatGuard.Verdict verdict = guard.message(player(i), 5_000, INSULT, i);
            assertEquals(Answer.NEWCOMER, verdict.answer());
            assertEquals(55_000, verdict.waitMs());
            alarms += verdict.attackers() > 0 ? 1 : 0;
        }
        assertEquals(1, alarms);
        assertEquals(9, guard.takeSuspects(1_000).size());
        assertEquals(Set.of(), guard.takeSuspects(1_000));
    }

    @Test
    void onlyTwoOfManyCopiesGoThrough() {
        assertEquals(Answer.OK, say(1, FRESH, INSULT, 0));
        assertEquals(Answer.OK, say(2, FRESH, INSULT + "!!", 10));
        assertEquals(Answer.CROWD, say(3, HOUR, INSULT.toUpperCase(java.util.Locale.ROOT), 20));
        assertEquals(Answer.CROWD, say(4, FRESH, INSULT + " 8123", 30));
        // The third has played for long, so it can't be a fresh bot.
        assertEquals(Set.of(player(1), player(2), player(4)), guard.takeSuspects(100));
        assertEquals(Answer.OK, say(5, HOUR, INSULT, 30 + ChatGuard.CROWD_MS));
    }

    @Test
    void floodAndRepeatsWait() {
        for (int i = 0; i < ChatGuard.BURST; i++) {
            assertEquals(Answer.OK, say(1, HOUR, "wiadomość " + (char) ('a' + i), i * 100));
        }
        assertEquals(Answer.TOO_FAST, say(1, HOUR, "jeszcze jedna", 500));
        assertEquals(Answer.OK, say(1, HOUR, "jeszcze jedna", ChatGuard.BURST_MS));

        assertEquals(Answer.OK, say(2, HOUR, "kup", 0));
        assertEquals(Answer.OK, say(2, HOUR, "KUP", 3_000));
        assertEquals(Answer.REPEATED, say(2, HOUR, "kup!", 6_000));
        assertEquals(Answer.OK, say(2, HOUR, "kup", ChatGuard.REPEAT_MS + 1));
    }

    @Test
    void aSeriesOfNicksIsCaughtBeforeItWrites() {
        for (int i = 1; i <= 5; i++) {
            guard.joined(player(i), "spamer" + i * 17, 0, i);
        }
        guard.joined(player(6), "Kuba2014", 0, 10);
        guard.joined(player(7), "spamer9", HOUR, 10);
        assertEquals(Answer.SERIES, say(5, FRESH, "hej", 100));
        assertEquals(Answer.OK, say(6, FRESH, "hej", 100));
        assertEquals(Answer.OK, say(7, HOUR, "hej", 100));
        assertEquals(5, guard.takeSuspects(1_000).size());
    }

    @Test
    void sameNamesSpreadOverTimeAreNotASeries() {
        for (int i = 1; i <= 6; i++) {
            guard.joined(player(i), "Gracz_" + i, 0, i * 2 * 60_000L);
        }
        assertEquals(Set.of(), guard.takeSuspects(12 * 60_000L));
    }

    @Test
    void freshAccountsSendNoLinks() {
        assertEquals(Answer.LINK, say(1, FRESH, "wejdź na dc.gg/cos", 0));
        assertEquals(Answer.OK, say(1, HOUR, "mój kanał youtube.com/abc", 0));
        for (String link : new String[] {"https://a.b", "discord . gg / x", "play.serwer.PL", "zajebisty.eu"}) {
            assertTrue(ChatGuard.hasLink(link), link);
        }
        for (String plain :
                new String[] {"wejdź na mchosting.pl", "ok.ale super", "gram... me too", "siema,co tam", "3.5 monety"
                }) {
            assertTrue(!ChatGuard.hasLink(plain), plain);
        }
    }

    @Test
    void closedChatTakesNothing() {
        guard.setClosed(true);
        assertEquals(Answer.CLOSED, say(1, HOUR, "halo", 0));
        guard.setClosed(false);
        assertEquals(Answer.OK, say(1, HOUR, "halo", 1));
    }

    @Test
    void forgettingKeepsRecentSuspects() {
        for (int i = 1; i <= 3; i++) {
            say(i, FRESH, INSULT, 0);
        }
        guard.forgetOld(ChatGuard.REPEAT_MS);
        assertEquals(3, guard.takeSuspects(ChatGuard.REPEAT_MS).size());
        for (int i = 1; i <= 3; i++) {
            say(i, FRESH, INSULT, 0);
        }
        guard.forgetOld(ChatGuard.SUSPECT_MS);
        assertTrue(guard.takeSuspects(0).isEmpty());
    }

    @Test
    void plainKeepsSomethingToCompare() {
        assertEquals("zlowilemlewiatana", ChatGuard.plain("Złowiłem   lewiatana!!! 77"));
        assertEquals("?", ChatGuard.plain("?"));
        assertEquals("123", ChatGuard.plain("123"));
    }
}
