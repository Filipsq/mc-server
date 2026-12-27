package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.StreamSupport;
import java.util.zip.CRC32;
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
        for (String picture : List.of("mala_lodz_", "duza_lodz_")) {
            assertTrue(Files.exists(PACK.resolve("items/lowisko/" + picture + boat.id() + ".json")), picture + boat);
        }
        if (Deed.of(boat).isPresent()) {
            for (String picture : List.of("cien_lodz_", "duzy_cien_lodz_")) {
                assertTrue(
                        Files.exists(PACK.resolve("items/lowisko/" + picture + boat.id() + ".json")), picture + boat);
                assertTrue(
                        Files.exists(PACK.resolve("models/item/lowisko/" + picture + boat.id() + ".json")),
                        picture + boat);
            }
        }
        look.seats().forEach(seat -> {
            assertTrue(Math.abs(seat.z) < look.length() / 2 && Math.abs(seat.x) < look.width() / 2, boat + " " + seat);
            // The eyes are 1.02 above the seat.
            assertTrue(seat.y > 0.6 && seat.y < 2.6, boat + " " + seat);
        });
    }

    /** The places come out of the models: whoever changes a boat has to let lowisko_boats_stands.py look at it again. */
    @ParameterizedTest
    @EnumSource(Boat.class)
    void thePlacesForAFightBelongToTheseModels(Boat boat) throws IOException {
        JsonObject places = BoatLook.table("/miejsca.json").getAsJsonObject(boat.id());
        CRC32 models = new CRC32();
        try (var files =
                Files.newDirectoryStream(PACK.resolve("models/item/lowisko"), "lodka_" + boat.id() + "_*.json")) {
            for (Path file : sorted(files)) {
                models.update(Files.readAllBytes(file));
            }
        }
        assertEquals(
                models.getValue(), places.get("print").getAsLong(), "run resourcepack/lowisko_boats_stands.py again");
    }

    /**
     * Whoever casts to any side fights at the nearest place, and that must not be on the other side of the boat. Only on the
     * dragon boat nobody can stand at the bow: there the fish is brought to the side.
     */
    @ParameterizedTest
    @EnumSource(Boat.class)
    void onEveryBoatThereIsAPlaceToFightOnEverySide(Boat boat) {
        BoatLook look = BoatLook.of(boat);
        for (int degrees = 0; degrees < 360; degrees += 15) {
            double angle = Math.toRadians(degrees);
            double best = look.places().stream()
                    .mapToDouble(place -> place.way().x * Math.sin(angle) + place.way().z * Math.cos(angle))
                    .max()
                    .orElseThrow();
            assertTrue(best > (boat == Boat.SMOCZA ? -0.01 : 0.4), boat + " to " + degrees + ": " + best);
        }
        for (BoatLook.Place place : look.places()) {
            assertEquals(1, place.way().length(), 0.01, boat + " " + place);
            assertTrue(Math.abs(place.at().z) <= look.length() / 2 + 0.7, boat + " " + place);
            assertTrue(Math.abs(place.at().x) <= look.width() / 2, boat + " " + place);
            assertTrue(place.at().y > 0 && place.at().y < 3.6, boat + " " + place);
            assertTrue(place.eyes().behind() > 2 && place.eyes().above() > 2, boat + " " + place);
        }
    }

    private static List<Path> sorted(Iterable<Path> files) {
        return StreamSupport.stream(files.spliterator(), false).sorted().toList();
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
