package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigInteger;
import java.util.Map;
import org.junit.jupiter.api.Test;

class LargeBalanceTest {
    @Test
    void oldSaveCrossesLimitAndRetainsEveryCoin() {
        var hunter = HunterCodec.decode(Map.of("money", Long.toString(Long.MAX_VALUE)));
        hunter.earn(1);
        assertEquals(BigInteger.ONE.shiftLeft(63), hunter.money());
        var price = BigInteger.TEN.pow(42);
        hunter.addMoney(price);
        hunter = HunterCodec.decode(HunterCodec.encode(hunter));
        assertEquals(Hunter.Purchase.TOO_POOR, hunter.buyJump(hunter.money().add(BigInteger.ONE)));
        assertEquals(Hunter.Purchase.BOUGHT, hunter.buyJump(price));
        assertEquals(BigInteger.ONE.shiftLeft(63), hunter.money());
    }

    @Test
    void rewardsAndTravelScaleBeyondLong() {
        var rate = BigInteger.TEN.pow(30);
        assertEquals(rate.multiply(BigInteger.valueOf(1800)), new CrateReward.Purse(30).coins(rate));
        assertEquals(rate.multiply(BigInteger.valueOf(30)), Travel.jumpPrice(rate));
        var prize = new CrateReward.Coins(rate);
        assertEquals(prize, CrateReward.parse(prize.id(), 60).orElseThrow());
        assertEquals("1 kwintylion", Money.format(rate));
    }
}
