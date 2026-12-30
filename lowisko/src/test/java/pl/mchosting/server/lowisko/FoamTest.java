package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.stream.DoubleStream;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.lowisko.Foam.Step;

class FoamTest {

    private static List<Step> beats(Foam foam, double... ahead) {
        return DoubleStream.of(ahead).mapToObj(way -> foam.beat(true, way)).toList();
    }

    @Test
    void aBoatThatLiesStillSendsNothingMore() {
        Foam foam = new Foam();
        assertEquals(List.of(Step.LAST, Step.HIDDEN, Step.NOTHING, Step.NOTHING), beats(foam, 0, 0, 0, 0.01));
        assertEquals(List.of(Step.NOTHING, Step.NOTHING), beats(foam, -0.2, 0.045), "backwards and too slowly");
    }

    @Test
    void itComesBackWithTheFirstWay() {
        Foam foam = new Foam();
        beats(foam, 0, 0, 0);
        assertEquals(
                List.of(Step.DRAWN, Step.DRAWN, Step.LAST, Step.HIDDEN, Step.NOTHING), beats(foam, 0.1, 0.4, 0, 0, 0));
        assertEquals(List.of(Step.DRAWN, Step.LAST, Step.DRAWN), beats(foam, 0.06, 0.02, 0.06), "it is never cut off");
    }

    @Test
    void itDoesNotFlickerAtOneSpeed() {
        Foam foam = new Foam();
        beats(foam, 0.2);
        assertEquals(List.of(Step.DRAWN, Step.DRAWN, Step.DRAWN), beats(foam, 0.049, 0.036, 0.049));
        beats(foam, 0, 0);
        assertEquals(List.of(Step.NOTHING, Step.NOTHING, Step.DRAWN), beats(foam, 0.036, 0.049, 0.051));
    }

    @Test
    void thereIsNoneInTheAirOrBelowTheWater() {
        Foam foam = new Foam();
        beats(foam, 0.4);
        assertEquals(Step.LAST, foam.beat(false, 0.4));
        assertEquals(Step.HIDDEN, foam.beat(false, 0.4));
        assertEquals(Step.DRAWN, foam.beat(true, 0.4));
    }
}
