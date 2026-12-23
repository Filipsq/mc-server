package pl.mchosting.server.legendy.act;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

final class StrikesTest {
    /** Ticks between two rounds of plain blows (four room frames). */
    private static final int ROUND = 20;

    @ParameterizedTest
    @EnumSource(Strikes.Kind.class)
    void aBlowIsAtTheEnemyWhenItLandsAndOverBeforeTheNextOne(Strikes.Kind kind) {
        for (boolean other : new boolean[] {false, true}) {
            Act act = Strikes.of(kind, other);
            assertTrue(act.end() <= ROUND);
            assertEquals(kind.runs(), act.charges());
            assertEquals(kind.runs() ? 1 : 0, act.body().at(Track.Channel.WAY, kind.lands), 1e-9);
            for (Track.Channel channel : Track.Channel.values())
                assertEquals(0, Math.IEEEremainder(act.body().at(channel, act.end()) - channel.rest, 360), 1e-9);
        }
    }

    @Test
    void theHandsTakeTurns() {
        assertTrue(Strikes.of(Strikes.Kind.SWING, false).body().moves(Track.Channel.ARM));
        assertFalse(Strikes.of(Strikes.Kind.SWING, true).body().moves(Track.Channel.ARM));
        assertTrue(Strikes.of(Strikes.Kind.SWING, true).body().moves(Track.Channel.ARM2));
    }
}
