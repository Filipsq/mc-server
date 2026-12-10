package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class BoostsTest {

    @Test
    void strongestWorksAndWeakerWaits() {
        Boosts boosts = new Boosts();
        boosts.add(Boosts.Kind.PIENIADZE, 150, 2);
        boosts.add(Boosts.Kind.PIENIADZE, 400, 5);
        assertEquals(400, boosts.multiplier(Boosts.Kind.PIENIADZE));
        boosts.tickSecond();
        boosts.tickSecond();
        assertEquals(400, boosts.multiplier(Boosts.Kind.PIENIADZE));
        assertEquals(3, boosts.secondsLeft(Boosts.Kind.PIENIADZE));
        assertEquals(2, boosts.all(Boosts.Kind.PIENIADZE).get(150));
    }

    @Test
    void tickShortensOnlyTheWorkingBoost() {
        Boosts boosts = new Boosts();
        boosts.add(Boosts.Kind.PIENIADZE, 200, 1);
        boosts.add(Boosts.Kind.PIENIADZE, 150, 4);
        boosts.tickSecond();
        assertEquals(150, boosts.multiplier(Boosts.Kind.PIENIADZE));
        assertEquals(4, boosts.secondsLeft(Boosts.Kind.PIENIADZE));
    }

    @Test
    void applyAndFormat() {
        Boosts boosts = new Boosts();
        boosts.add(Boosts.Kind.ZASIEG, 150, 10);
        assertEquals(15, boosts.apply(Boosts.Kind.ZASIEG, 10));
        assertEquals("×1,1", Boosts.format(110));
        assertEquals("×4", Boosts.format(400));
    }
}
