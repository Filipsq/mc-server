package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class BoatLookTest {

    private static final Path PACK = Path.of("../resourcepack/pack/assets/mchosting");

    @ParameterizedTest
    @EnumSource(Boat.class)
    void everyBoatHasItsSeatsAndModels(Boat boat) {
        BoatLook look = BoatLook.of(boat);
        assertEquals(boat.seats, look.seats().size(), boat + " has a seat for everybody");
        assertEquals(BoatLook.Motion.STILL, look.pieces().getFirst().motion(), "the captain rides the hull");
        for (BoatLook.Piece piece : look.pieces()) {
            assertTrue(Files.exists(PACK.resolve("models/item/lowisko/" + piece.model() + ".json")), piece.model());
            assertTrue(Files.exists(PACK.resolve("items/lowisko/" + piece.model() + ".json")), piece.model());
        }
        assertTrue(Files.exists(PACK.resolve("items/lowisko/lodka_" + boat.id() + ".json")), "a picture of " + boat);
        look.seats().forEach(seat -> {
            assertTrue(Math.abs(seat.z) < look.length() / 2 && Math.abs(seat.x) < look.width() / 2, boat + " " + seat);
            // The eyes are 1.02 above the seat.
            assertTrue(seat.y > 0.6 && seat.y < 2.6, boat + " " + seat);
        });
    }

    @Test
    void onTheWayThroughTheGameEveryBoatIsBigger() {
        double before = 0;
        for (Boat boat : List.of(Boat.TRATWA, Boat.LODZ, Boat.KUTER, Boat.PAROWIEC, Boat.FREGATA)) {
            assertTrue(BoatLook.of(boat).length() > before, boat.label);
            before = BoatLook.of(boat).length();
        }
    }

    /** Which boat helps is told to players, so it has to be one they can buy. */
    @Test
    void theShipwrightSellsABoatForEveryWater() {
        for (Water water : Water.values()) {
            Boat helps = Edge.helps(water);
            assertTrue(helps.sails(water) && (helps.price > 0 || helps == Boat.TRATWA), water + ": " + helps);
        }
    }
}
