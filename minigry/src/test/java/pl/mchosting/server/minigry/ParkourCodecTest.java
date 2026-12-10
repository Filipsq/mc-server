package pl.mchosting.server.minigry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ParkourCodecTest {

    @Test
    void roundTripFullAndEmptyCourse() {
        ParkourCourse full = ParkourCourse.create("trasa_3", "Górska", 6, "parkour")
                .withStart(new Checkpoint(new SpawnPoint(0.5, 101.0, 0.5, -90.0f, 0.0f), 95))
                .withCheckpointAdded(new Checkpoint(new SpawnPoint(12.25, 103.0, -2.5, 45.5f, 10.0f), 97))
                .withCheckpointAdded(new Checkpoint(new SpawnPoint(25.0, 105.0, 3.75, 0.0f, -5.5f), 99))
                .withFinish(new BlockPos(40, 104, 0))
                .withEnabled(true);
        assertEquals(full, ParkourCodec.decode("trasa_3", ParkourCodec.encode(full)));

        ParkourCourse empty = ParkourCourse.create("szkic", "Szkic", 1, "parkour");
        assertEquals(empty, ParkourCodec.decode("szkic", ParkourCodec.encode(empty)));
    }

    @Test
    void rejectsMissingOrBrokenCourseFields() {
        assertThrows(
                IllegalArgumentException.class,
                () -> ParkourCodec.decode("t1", Map.of("name", "Trasa", "world", "parkour")));
        assertThrows(
                IllegalArgumentException.class,
                () -> ParkourCodec.decode("t1", Map.of("difficulty", 2, "world", "parkour")));
        assertThrows(
                IllegalArgumentException.class,
                () -> ParkourCodec.decode(
                        "t1",
                        Map.of(
                                "name",
                                "Trasa",
                                "difficulty",
                                2,
                                "world",
                                "parkour",
                                "start",
                                "0.5 101 0.5 -90 0",
                                "checkpoints",
                                List.of())));
    }

    @Test
    void roundTripRecordWithUnderscoreAndRejectBrokenRecord() {
        Leaderboard.Entry entry = new Leaderboard.Entry(UUID.randomUUID(), "Gracz_Test_01", 42_125, 1_700_000_000_000L);
        assertEquals(entry, ParkourCodec.decodeRecord(ParkourCodec.encodeRecord(entry)));
        assertThrows(IllegalArgumentException.class, () -> ParkourCodec.decodeRecord("abc"));
    }
}
