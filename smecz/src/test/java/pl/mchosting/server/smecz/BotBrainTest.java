package pl.mchosting.server.smecz;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Random;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;

class BotBrainTest {

    @Test
    void walkNieRobiKrokuDluzszegoNizSpeedIDochodziDoCelu() {
        Vec3 from = new Vec3(0, 0, 0);
        Vec3 to = new Vec3(5, 0, 0);
        Vec3 step = BotBrain.walk(from, to);

        assertEquals(BotBrain.SPEED, step.minus(from).horizontalLength(), 1e-9);
        assertEquals(0, step.y(), 1e-9);

        Vec3 pos = from;
        for (int i = 0; i < 100 && pos.horizontalDistance(to) > 1e-9; i++) {
            Vec3 next = BotBrain.walk(pos, to);
            assertTrue(next.minus(pos).horizontalLength() <= BotBrain.SPEED + 1e-9);
            pos = next;
        }
        assertEquals(to.x(), pos.x(), 1e-9);
        assertEquals(to.z(), pos.z(), 1e-9);
    }

    @Test
    void thinkIdzieDoHomeGdyPilkaSpadaNaDrugaStrone() {
        BotBrain bot = new BotBrain(Court.BLUE, new Random(0));
        Vec3 botPos = new Vec3(1, 0, -5);
        Vec3 ball = new Vec3(0, 2, 4);
        Vec3 landingOnRed = new Vec3(0, Court.BALL_RADIUS, 4);

        BotBrain.Decision decision = bot.think(botPos, ball, landingOnRed, 1, 0);

        assertEquals(bot.home().x(), decision.moveTo().x(), 1e-9);
        assertEquals(bot.home().z(), decision.moveTo().z(), 1e-9);
        assertNull(decision.shot());
    }

    @Test
    void nieGraPilkiPrzyTrzecimOdbiciu() {
        BotBrain bot = new BotBrain(Court.BLUE, new Random(0));
        Vec3 botPos = new Vec3(0, 0, -4);
        Vec3 ball = new Vec3(0, BotBrain.CHEST, -4);
        Vec3 landing = new Vec3(0, Court.BALL_RADIUS, -3);

        BotBrain.Decision decision = bot.think(botPos, ball, landing, 1, MatchRules.MAX_TOUCHES);

        assertNull(decision.shot());
    }

    @Test
    void zeStalymZiarnemDajeCzasemSetIuderzeniaLadujaNaPolowieRywala() {
        boolean sawSet = false;
        for (int seed = 0; seed < 200; seed++) {
            RandomGenerator random = new Random(seed);
            BotBrain bot = new BotBrain(Court.BLUE, random);
            Vec3 botPos = new Vec3(0, 0, -3);
            Vec3 ball = new Vec3(0, 2.0, -3);
            Vec3 landing = new Vec3(0, Court.BALL_RADIUS, -3);
            BotBrain.Decision decision = bot.think(botPos, ball, landing, seed + 1, 0);
            if (decision.shot() == null) {
                continue;
            }
            Vec3 land = BallPhysics.landing(ball, decision.shot().velocity(), decision.shot().gravity()).orElse(null);
            if (land == null) {
                continue;
            }
            if (decision.shot().kind() == ShotKind.SET) {
                sawSet = true;
                assertEquals(Court.BLUE, Court.sideOf(land.z()), "set seed=" + seed);
            } else {
                assertEquals(Court.RED, Court.sideOf(land.z()), "hit seed=" + seed);
            }
        }
        assertTrue(sawSet, "powinien czasem wystawiac");
    }
}