package pl.mchosting.server.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static pl.mchosting.server.core.FullReset.Result.FAILED;
import static pl.mchosting.server.core.FullReset.Result.OK;
import static pl.mchosting.server.core.FullReset.Result.REFUSED;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;
import java.util.zip.GZIPOutputStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pl.mchosting.server.api.ResetPlan;

class FullResetTest {

    private static final String PLAYER = "11111111-2222-3333-4444-555555555555";
    private static final String PROFILE =
            "schema=1\nxp=900\ncoins=40\nmcoins=300\nfirst-join=2026-12-01T10\\:00\\:00Z\n"
                    + "tutorial-done=true\ndaily.last=2027-01-30\ndaily.streak=4\nstat.spleef.games=7\n"
                    + "cosmetics=aura.ogien,smecz.slad.ogien\nworn.aura=aura.ogien\n";
    private static final Instant RESET_DAY = Instant.parse("2027-01-31T07:00:00Z");

    @TempDir
    Path server;

    private Path plugins;
    private Path level;
    private Path core;
    private Path game;
    private Path playerFile;
    private Path worldFile;
    private ResetPlan plan;

    @BeforeEach
    void aServerWithOnePlayer() throws IOException {
        plugins = server.resolve("plugins");
        level = server.resolve("world");
        core = plugins.resolve("MchostingCore");
        game = plugins.resolve("MchostingGra");
        playerFile = level.resolve("players/data/" + PLAYER + ".dat");
        worldFile = level.resolve("dimensions/minecraft/las/data/paper/persistent_data_container.dat");
        write(core.resolve("config.yml"), "mcoins:\n  key: secret\n");
        write(core.resolve("profiles/" + PLAYER + ".properties"), PROFILE);
        write(game.resolve("wyniki.txt"), "Ala=10");
        write(game.resolve("mapa.yml"), "x: 1");
        nbt(playerFile, "BukkitValues", Map.of("gra:poziom", "7", "gra:stroj", "zloty", "inny:klucz", "a"));
        nbt(
                level.resolve("players/data/" + PLAYER + ".dat_old"),
                "BukkitValues",
                Map.of("gra:poziom", "6", "gra:stroj", "zloty"));
        nbt(worldFile, "data", Map.of("gra:najlepsi", "Ala", "gra:mapa", "v1"));
        plan = new ResetPlan("MchostingGra")
                .wipeFiles("wyniki.txt", "wyniki")
                .keepFiles("mapa.yml", "mapa")
                .editOnPlayers("gra:poziom", "poziom", old -> Optional.of("1"))
                .keepOnPlayers("gra:stroj", "stroje")
                .wipeOnWorlds("gra:najlepsi", "tablica")
                .keepOnWorlds("gra:mapa", "mapa");
    }

    @Test
    void resetsProgressAndKeepsTheRest() throws IOException {
        expect(OK, run("reset", "2027-01-31", RESET_DAY));

        assertFalse(Files.exists(game.resolve("wyniki.txt")));
        assertEquals("x: 1", Files.readString(game.resolve("mapa.yml")));
        assertEquals(
                Map.of("gra:poziom", "1", "gra:stroj", "zloty", "inny:klucz", "a"), values(playerFile, "BukkitValues"));
        assertEquals(
                Map.of("gra:poziom", "1", "gra:stroj", "zloty"),
                values(level.resolve("players/data/" + PLAYER + ".dat_old"), "BukkitValues"));
        assertEquals(Map.of("gra:mapa", "v1"), values(worldFile, "data"));
        assertEquals(
                Map.of(
                        "schema", "1",
                        "xp", "0",
                        "coins", "0",
                        "mcoins", "300",
                        "first-join", "2026-12-01T10:00:00Z",
                        "tutorial-done", "true",
                        "cosmetics", "aura.ogien,smecz.slad.ogien",
                        "worn.aura", "aura.ogien"),
                profile());
        assertFalse(FullReset.wanted(core));
    }

    @Test
    void trialChangesNothingOnAnyDay() throws IOException {
        Map<String, String> before = everything();

        FullReset.Outcome outcome = run("proba", "2026-12-29", Instant.parse("2026-12-29T12:00:00Z"));

        expect(OK, outcome);
        assertTrue(says(outcome, "wyniki: kasuję 1"), outcome.toString());
        assertEquals(before, everything());
    }

    @Test
    void doesNotStartBeforeTheDayNorOnAnotherOne() throws IOException {
        Map<String, String> before = everything();

        expect(REFUSED, run("reset", "2027-01-30", Instant.parse("2027-01-30T12:00:00Z")));
        expect(REFUSED, run("reset", "2027-01-31", Instant.parse("2027-02-14T12:00:00Z")));
        assertEquals(before, everything());
    }

    @Test
    void anythingUnknownStopsEverything() throws IOException {
        write(game.resolve("nowe.yml"), "a: 1");
        nbt(playerFile, "BukkitValues", Map.of("gra:nowy", "1"));
        write(core.resolve("profiles/" + PLAYER + ".properties"), "schema=1\nxp=zle\n");
        Map<String, String> before = everything();

        FullReset.Outcome outcome = run("reset", "2027-01-31", RESET_DAY);

        expect(REFUSED, outcome);
        assertTrue(says(outcome, "nowe.yml"), outcome.toString());
        assertTrue(says(outcome, "gra:nowy"), outcome.toString());
        assertTrue(says(outcome, "profiles/1111….properties: nie da się odczytać"), outcome.toString());
        assertFalse(says(outcome, PLAYER), "the console must not say who the players are");
        assertEquals(before, everything());
    }

    @Test
    void aPluginWithoutAPlanStopsEverything() throws IOException {
        Map<String, String> before = everything();
        write(core.resolve("reset.txt"), "co=reset\ndzien=2027-01-31\n");

        FullReset.Outcome outcome = reset(RESET_DAY, Set.of("MchostingCore", "MchostingGra", "MchostingInna"), Set.of())
                .run();

        expect(REFUSED, outcome);
        assertTrue(says(outcome, "MchostingInna"), outcome.toString());
        assertEquals(before, everything());
    }

    @Test
    void aSecondResetOnTheSameDayDoesNothing() throws IOException {
        run("reset", "2027-01-31", RESET_DAY);
        write(game.resolve("wyniki.txt"), "nowe=1");

        expect(REFUSED, run("reset", "2027-01-31", RESET_DAY.plusSeconds(60)));
        assertEquals("nowe=1", Files.readString(game.resolve("wyniki.txt")));
    }

    @Test
    void undoBringsEverythingBackAndKeepsWhatWasBoughtSince() throws IOException {
        Map<String, String> before = everything();
        run("reset", "2027-01-31", RESET_DAY);
        write(
                core.resolve("profiles/" + PLAYER + ".properties"),
                "schema=1\nxp=5\ncoins=1\nmcoins=800\nfirst-join=2026-12-01T10\\:00\\:00Z\ncosmetics=aura.ogien,pet.kot\n");
        write(game.resolve("wyniki.txt"), "nowe=1");

        expect(OK, run("cofnij", "2027-02-01", RESET_DAY.plusSeconds(86_400)));

        Map<String, String> after = everything();
        String profile = "plugins/MchostingCore/profiles/" + PLAYER + ".properties";
        after.remove(profile);
        before.remove(profile);
        assertEquals(before, after);
        assertEquals("900", profile().get("xp"));
        assertEquals("7", profile().get("stat.spleef.games"));
        assertEquals("800", profile().get("mcoins"));
        assertEquals("aura.ogien,pet.kot,smecz.slad.ogien", profile().get("cosmetics"));
        // There is nothing left to undo, but it can be reset again.
        expect(REFUSED, run("cofnij", "2027-02-01", RESET_DAY.plusSeconds(86_460)));
        expect(OK, run("reset", "2027-02-01", RESET_DAY.plusSeconds(86_520)));
    }

    @Test
    void undoIsTooLateAfterAWeek() throws IOException {
        run("reset", "2027-01-31", RESET_DAY);

        expect(REFUSED, run("cofnij", "2027-02-10", Instant.parse("2027-02-10T07:00:00Z")));
    }

    @Test
    void whateverBreaksHalfWayIsPutBack() throws IOException {
        // Works while the changes are counted and fails in the check after everything was replaced.
        int[] asked = {0};
        plan.editFiles("psuje.txt", "psuje się", old -> {
            if (asked[0]++ > 1) {
                throw new IOException("disk");
            }
            return Optional.of(old);
        });
        write(game.resolve("psuje.txt"), "a");
        Map<String, String> before = everything();

        expect(FAILED, run("reset", "2027-01-31", RESET_DAY));

        assertEquals(before, everything());
        // A reset that did not happen cannot be undone.
        expect(REFUSED, run("cofnij", "2027-01-31", RESET_DAY.plusSeconds(60)));
    }

    @Test
    void aServerThatDiedHalfWayIsPutBackAtTheNextStart() throws IOException {
        Map<String, String> before = everything();
        run("reset", "2027-01-31", RESET_DAY);
        Path copies = core.resolve("kopie-resetu");
        // As if it had died while writing: the mark is there, and so is a file that was being written.
        write(copies.resolve("w-toku.txt"), "2027-01-31_070000_przed-resetem.zip");
        write(playerFile.resolveSibling(playerFile.getFileName() + ".reset-tmp"), "half");

        assertTrue(FullReset.wanted(core));
        expect(FAILED, reset(RESET_DAY.plusSeconds(300)).run());

        assertEquals(before, everything());
        assertFalse(FullReset.wanted(core));
    }

    @Test
    void aCopyThatCannotBePutBackStopsTheServerAndIsTriedAgain() throws IOException {
        run("reset", "2027-01-31", RESET_DAY);
        Path copies = core.resolve("kopie-resetu");
        write(copies.resolve("2027-01-31_070000_przed-resetem.zip"), "not a zip");
        write(copies.resolve("w-toku.txt"), "2027-01-31_070000_przed-resetem.zip");

        expect(FullReset.Result.BROKEN, reset(RESET_DAY.plusSeconds(300)).run());

        assertTrue(FullReset.wanted(core));
    }

    @Test
    void aWorldInMemoryIsNotChangedInItsFile() throws IOException {
        Map<String, String> before = everything();
        write(core.resolve("reset.txt"), "co=reset\ndzien=2027-01-31\n");

        expect(
                REFUSED,
                reset(
                                RESET_DAY,
                                Set.of("MchostingCore", "MchostingGra"),
                                Set.of(level.resolve("dimensions/minecraft/las")))
                        .run());

        assertEquals(before, everything());
    }

    private static void expect(FullReset.Result result, FullReset.Outcome outcome) {
        assertEquals(result, outcome.result(), outcome.toString());
    }

    private static boolean says(FullReset.Outcome outcome, String text) {
        return outcome.lines().stream().anyMatch(line -> line.contains(text));
    }

    private FullReset.Outcome run(String order, String day, Instant now) throws IOException {
        write(core.resolve("reset.txt"), "co=" + order + "\ndzien=" + day + "\n");
        return reset(now).run();
    }

    private FullReset reset(Instant now) {
        return reset(now, Set.of("MchostingCore", "MchostingGra"), Set.of());
    }

    private FullReset reset(Instant now, Set<String> jars, Set<Path> worlds) {
        return new FullReset(
                new ResetPlaces(plugins, level),
                core,
                List.of(CoreReset.plan(), plan),
                jars,
                worlds,
                Clock.fixed(now, ZoneOffset.UTC));
    }

    private Map<String, String> profile() throws IOException {
        return ResetPlan.readProperties(Files.readAllBytes(core.resolve("profiles/" + PLAYER + ".properties")));
    }

    /** Every file of the server except for the copies and reports, as text. */
    private Map<String, String> everything() throws IOException {
        Map<String, String> files = new TreeMap<>();
        try (Stream<Path> all = Files.walk(server)) {
            for (Path file : all.filter(Files::isRegularFile).toList()) {
                String name = server.relativize(file).toString().replace('\\', '/');
                if (!name.contains("kopie-resetu")) {
                    files.put(name, new String(Files.readAllBytes(file), StandardCharsets.ISO_8859_1));
                }
            }
        }
        return files;
    }

    private static Map<String, String> values(Path file, String compound) throws IOException {
        Map<String, String> values = new TreeMap<>();
        NbtFile.read(Files.readAllBytes(file))
                .root()
                .get(compound)
                .compound()
                .forEach((key, tag) -> values.put(key, (String) tag.value()));
        return values;
    }

    /** A file of the game with a number, a list and a compound of texts. */
    private static void nbt(Path file, String compound, Map<String, String> values) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(bytes))) {
            out.writeByte(NbtFile.COMPOUND);
            out.writeUTF("");
            out.writeByte(NbtFile.DOUBLE);
            out.writeUTF("Health");
            out.writeDouble(20);
            out.writeByte(NbtFile.LIST);
            out.writeUTF("Pos");
            out.writeByte(NbtFile.INT);
            out.writeInt(2);
            out.writeInt(5);
            out.writeInt(-7);
            out.writeByte(NbtFile.COMPOUND);
            out.writeUTF(compound);
            for (Map.Entry<String, String> value : new TreeMap<>(values).entrySet()) {
                out.writeByte(NbtFile.TEXT);
                out.writeUTF(value.getKey());
                out.writeUTF(value.getValue());
            }
            out.writeByte(0);
            out.writeByte(0);
        }
        Files.createDirectories(file.getParent());
        Files.write(file, bytes.toByteArray());
    }

    private static void write(Path file, String text) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }
}
