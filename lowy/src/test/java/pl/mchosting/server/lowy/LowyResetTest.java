package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LowyResetTest {

    /** What the full reset takes away. Whoever adds a key to the save decides here or in {@link LowyReset}. */
    private static final Set<String> PROGRESS = Set.of(
            "money",
            "range",
            "caught",
            "weapon",
            "weaponUsed",
            "target",
            "slots",
            "penLook",
            "upgrades",
            "animals",
            "sections",
            "team",
            "rebirths",
            "rebirthPoints",
            "perks",
            "book",
            "tutorial",
            "nursery",
            "raceMonth",
            "raceEarned",
            "racePreviousMonth",
            "racePreviousEarned");

    @Test
    void everyKeyOfTheSaveIsEitherProgressOrStays() {
        Set<String> decided = new HashSet<>(PROGRESS);
        decided.addAll(LowyReset.BOUGHT);
        decided.addAll(LowyReset.HARMLESS);
        // These two are written by the store, not by the codec.
        Set<String> written = new HashSet<>(HunterCodec.encode(Hunter.fresh()).keySet());
        written.addAll(List.of("name", "skin", "skinSignature"));

        assertEquals(decided, written);
    }

    @Test
    void aHunterStartsOverWithEverythingBought() {
        Map<String, String> save = new HashMap<>(Map.ofEntries(
                Map.entry("version", "2"),
                Map.entry("name", "Ala"),
                Map.entry("skin", "abc=="),
                Map.entry("money", "123456789012345678901234567890"),
                Map.entry("range", "5000"),
                Map.entry("weapon", "SNAJPERKA"),
                Map.entry("animals", "KURCZAK/DUZY/ZLOTY/1"),
                Map.entry("rebirths", "7"),
                Map.entry("perks", "MONETY:3"),
                Map.entry("raceMonth", "2027-01"),
                Map.entry("raceEarned", "999"),
                Map.entry("tutorial", "100"),
                Map.entry("decor", "MUR"),
                Map.entry("bestFirst", "1"),
                Map.entry("classes", "BOGACZ:2"),
                Map.entry("class", "BOGACZ"),
                Map.entry("extras", "ISKIERKI:1"),
                Map.entry("trails", "SERDUSZKA"),
                Map.entry("keys", "zlota:2"),
                Map.entry("boosts", "PIENIADZE/200/600")));

        Map<String, String> after = LowyReset.fresh(save).orElseThrow();

        Hunter hunter = HunterCodec.decode(after);
        Hunter before = HunterCodec.decode(save);
        assertEquals(BigInteger.ZERO, hunter.money());
        Map<String, String> left = HunterCodec.encode(hunter);
        Map<String, String> fresh = HunterCodec.encode(Hunter.fresh());
        for (String key : PROGRESS) {
            assertEquals(fresh.get(key), left.get(key), key);
        }
        Map<String, String> had = HunterCodec.encode(before);
        for (String key : LowyReset.BOUGHT) {
            assertEquals(had.get(key), left.get(key), key);
        }
        assertEquals("BOGACZ:2", left.get("classes"));
        assertEquals("zlota:2", left.get("keys"));
        assertEquals("PIENIADZE/200/600", left.get("boosts"));
        assertEquals("1", left.get("bestFirst"));
        assertEquals("Ala", after.get("name"));
        assertEquals(Optional.of(after), LowyReset.fresh(after), "a second reset has nothing to do");
    }

    @Test
    void undoBringsProgressBackAndKeepsWhatWasBoughtSince() {
        Map<String, String> before = new HashMap<>(HunterCodec.encode(Hunter.fresh()));
        before.putAll(Map.of("money", "500", "weapon", "SNAJPERKA", "classes", "BOGACZ:2", "keys", "zlota:2"));
        Map<String, String> now = new HashMap<>(LowyReset.fresh(before).orElseThrow());
        now.putAll(Map.of("money", "7", "range", "9", "classes", "BOGACZ:2,KUPIEC:1", "class", "KUPIEC"));
        now.put("extras", "FINAL:1");

        Map<String, String> after = LowyReset.undone(before, now);

        assertEquals("500", after.get("money"));
        assertEquals("SNAJPERKA", after.get("weapon"));
        assertEquals(before.get("range"), after.get("range"));
        assertEquals("BOGACZ:2,KUPIEC:1", after.get("classes"));
        assertEquals("KUPIEC", after.get("class"));
        assertEquals("FINAL:1", after.get("extras"));
        assertEquals("zlota:2", after.get("keys"));
    }

    @Test
    void theContestHasToHaveItsWinnerFirst(@TempDir Path folder) throws IOException {
        Path winners = folder.resolve("zwyciezcy.txt");
        assertFalse(LowyReset.plan(folder).obstacles().isEmpty());

        UUID ala = new UUID(1, 2);
        Files.writeString(winners, "2026-11;" + ala + ";Ala;5;;\n");
        assertFalse(LowyReset.plan(folder).obstacles().isEmpty());

        // Written by the race itself, so the two cannot drift apart.
        Ranking.Entry entry = new Ranking.Entry(
                ala, "Ala", BigInteger.TEN, 1, new RaceScore("2026-12", BigInteger.TEN, "", BigInteger.ZERO));
        String line = RaceWinners.encode(
                RaceWinners.of(List.of(entry), YearMonth.of(2026, 12)).orElseThrow());
        Files.writeString(winners, line + System.lineSeparator(), StandardOpenOption.APPEND);
        assertEquals(List.of(), LowyReset.plan(folder).obstacles());
    }

    @Test
    void whoBoughtNothingIsNewAndUnknownKeysStopTheReset() {
        Map<String, String> save = new HashMap<>(HunterCodec.encode(Hunter.fresh()));
        save.put("money", "500");
        save.put("name", "Ala");
        assertEquals(Optional.empty(), LowyReset.fresh(save));

        save.put("nowe", "1");
        assertThrows(IllegalArgumentException.class, () -> LowyReset.fresh(save));
    }
}
