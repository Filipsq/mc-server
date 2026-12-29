package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class CrewStoreTest {

    private static final long NOW = 1_798_500_000L;

    /** The server falls in the middle of writing. */
    private static final class Fallen extends RuntimeException {}

    /** A little server: journals and crews in memory, and both kinds of files, that may fall at any moment. */
    private static final class Server {

        private static final int PLAYERS = 5;
        private static final long PURSE = 40_000;

        final Random random;
        final Path folder;
        final List<UUID> players = new ArrayList<>();

        /** The journals on the disk, and those that wait to be written. */
        final Map<UUID, String> disk = new HashMap<>();

        final Map<UUID, String> waiting = new HashMap<>();
        Map<UUID, Journal> journals = new HashMap<>();
        CrewStore store;
        Roster roster;
        long now = NOW;

        Server(Path folder, long seed) {
            this.folder = folder;
            this.random = new Random(seed);
            for (int i = 0; i < PLAYERS; i++) {
                UUID player = new UUID(seed, i);
                players.add(player);
                Journal journal = new Journal();
                journal.purse = new Purse(PURSE);
                journal.boats.add(Boat.LODZ);
                disk.put(player, journal.write());
            }
            start();
        }

        boolean writes(Set<UUID> people) {
            if (random.nextInt(12) == 0) {
                return false; // the disk is full for a moment
            }
            for (UUID player : people) {
                String text = waiting.remove(player);
                if (text != null) {
                    disk.put(player, text);
                }
            }
            if (random.nextInt(8) == 0) {
                throw new Fallen();
            }
            return true;
        }

        void start() {
            waiting.clear();
            store = new CrewStore(folder, this::writes, Logger.getAnonymousLogger());
            CrewStore.Found found = store.read().orElseThrow();
            roster = new Roster(found.crews(), found.over(), now);
            roster.mended().forEach(store::put);
            journals = new HashMap<>();
            for (UUID player : players) {
                Journal journal = Journal.read(disk.get(player)).journal();
                journals.put(player, journal);
                Roster.Settled settled = roster.settle(player, journal);
                assertFalse(settled.older(), "a journal on the disk is older than its crew");
                Roster.Settled again = roster.settle(player, journal);
                assertTrue(again.crews().isEmpty() && again.refund() == 0, "the same is put right twice");
                save(player);
                settled.crews().forEach(store::put);
            }
        }

        void save(UUID player) {
            waiting.put(player, journals.get(player).write());
        }

        /** Everything there is, wherever it lies: nothing may be lost and nothing may come from nowhere. */
        long worth() {
            long all = journals.values().stream()
                    .mapToLong(journal -> journal.purse.shells())
                    .sum();
            return all + roster.all().stream().mapToLong(Server::worth).sum() + ended();
        }

        private static long worth(Crew crew) {
            long spent = 0;
            for (Perk perk : Perk.values()) {
                for (int level = 1; level <= crew.perks().level(perk); level++) {
                    spent += perk.step(level).price();
                }
            }
            return Crew.PRICE + crew.shells() + spent;
        }

        /** The crews that have ended took their shells with them. */
        private long ended() {
            Path over = folder.resolve("rozwiazane");
            long all = 0;
            if (Files.isDirectory(over)) {
                try (Stream<Path> files = Files.list(over)) {
                    for (Path file : files.toList()) {
                        all += worth(Crew.read(UUID.randomUUID(), Files.readString(file))
                                .orElseThrow()
                                .crew());
                    }
                } catch (IOException e) {
                    throw new AssertionError(e);
                }
            }
            return all;
        }

        void step() {
            now += random.nextInt(9_000);
            UUID player = players.get(random.nextInt(PLAYERS));
            Journal journal = journals.get(player);
            Optional<Crew> crew = roster.of(player);
            switch (random.nextInt(9)) {
                case 0 -> {
                    if (roster.hindersFounding(player, journal, now).isEmpty()) {
                        UUID id = new UUID(random.nextLong(), random.nextLong());
                        Crew mine = roster.found(
                                id, "Mewy" + id.hashCode() % 100, Banner.first(random), player, "a", journal, now);
                        save(player);
                        store.put(mine);
                    }
                }
                case 1 ->
                    roster.all().stream()
                            .filter(one ->
                                    roster.hindersJoining(player, one, now).isEmpty())
                            .findFirst()
                            .ifPresent(one -> {
                                roster.join(one, player, "b", journal, now);
                                save(player);
                                store.put(one);
                            });
                case 2, 3, 4 ->
                    crew.ifPresent(one -> {
                        long shells = Math.min(journal.purse.shells(), 1 + random.nextInt(4_000));
                        journal.purse = journal.purse.minus(shells).orElseThrow();
                        journal.dues.gives(one.id, shells);
                        one.give(player, shells);
                        save(player);
                        store.put(one);
                    });
                case 5 ->
                    crew.ifPresent(one -> {
                        one.earns(player, random.nextInt(300));
                        one.buy(player, Perk.values()[random.nextInt(Perk.values().length)], now);
                        store.put(one);
                    });
                case 6 ->
                    crew.ifPresent(one -> {
                        if (one.mayLeave(player)) {
                            roster.leave(one, player, now);
                            store.put(one);
                        } else if (one.alone(player)) {
                            roster.end(one, player);
                            store.end(one);
                        }
                    });
                case 7 ->
                    crew.ifPresent(one -> one.members().keySet().stream()
                            .filter(other -> one.mayDismiss(player, other))
                            .findFirst()
                            .ifPresent(other -> {
                                roster.dismiss(one, other, now);
                                store.put(one);
                            }));
                default -> {
                    // A journal is also written by itself.
                    String text = waiting.remove(player);
                    if (text != null) {
                        disk.put(player, text);
                    }
                }
            }
        }
    }

    /** Whenever the server falls, no shell is lost and none comes from nowhere. */
    @Test
    void shellsOutliveEveryFall(@TempDir Path folder) {
        int falls = 0;
        for (int seed = 0; seed < 150; seed++) {
            Server server = new Server(folder.resolve("" + seed), seed);
            long all = Server.PLAYERS * Server.PURSE;
            for (int step = 0; step < 60; step++) {
                server.step();
                try {
                    if (server.random.nextInt(3) == 0) {
                        server.store.write();
                    }
                    if (server.random.nextInt(25) == 0) {
                        throw new Fallen();
                    }
                } catch (Fallen e) {
                    server.start();
                    falls++;
                    assertEquals(all, server.worth(), "seed " + seed + ", step " + step);
                }
            }
        }
        assertTrue(falls > 500, "only " + falls + " falls");
    }

    @Test
    void aCrewComesBackAsItWasSaved(@TempDir Path folder) {
        UUID captain = UUID.randomUUID();
        UUID mate = UUID.randomUUID();
        Crew crew = Crew.found(
                UUID.randomUUID(),
                "Wesołe Mewy",
                new Banner(Dye.TURKUSOWY, Dye.ZOLTY, Emblem.STER),
                captain,
                "Fiq",
                NOW);
        crew.join(mate, "Mewka", NOW + 5);
        crew.join(UUID.randomUUID(), "Bobek", NOW + 6);
        crew.dismiss(crew.members().keySet().stream().skip(2).findFirst().orElseThrow(), NOW + 7);
        crew.give(mate, 9_000);
        crew.earns(mate, 260);
        assertEquals(Crew.Purchase.DONE, crew.buy(captain, Perk.KOJE, NOW + 8));
        crew.turn(Rank.MARYNARZ, Duty.FLAGA);
        crew.turn(Rank.BOSMAN, Duty.WYRZUCAC);
        CrewStore store = new CrewStore(folder, people -> true, Logger.getAnonymousLogger());
        store.put(crew);
        store.write();
        CrewStore.Found found = store.read().orElseThrow();
        assertEquals(1, found.crews().size());
        assertEquals(crew.write(), found.crews().getFirst().write());
        assertEquals(6, found.crews().getFirst().places());
        // Ended: the file is out of the way, but nobody gets anything back for it.
        store.end(crew);
        store.write();
        found = store.read().orElseThrow();
        assertTrue(found.crews().isEmpty());
        assertEquals(Set.of(crew.id), found.over());
    }

    @Test
    void aDamagedFileIsPutAsideAndTheCopyCounts(@TempDir Path folder) throws IOException {
        UUID captain = UUID.randomUUID();
        Crew crew = Crew.found(UUID.randomUUID(), "Kraby", Banner.first(new Random(1)), captain, "Fiq", NOW);
        CrewStore store = new CrewStore(folder, people -> true, Logger.getAnonymousLogger());
        store.put(crew);
        store.write();
        crew.give(captain, 700);
        store.put(crew);
        store.write();
        Files.writeString(folder.resolve(crew.id + ".json"), "{\"members\":");
        CrewStore.Found found = store.read().orElseThrow();
        assertEquals("Kraby", found.crews().getFirst().name());
        // The copy is the one before the last: what the journal still knows comes back into the chest.
        Journal journal = new Journal();
        journal.dues.founds(crew.id, Crew.PRICE);
        journal.dues.gives(crew.id, 700);
        Roster roster = new Roster(found.crews(), found.over(), NOW);
        assertEquals(1, roster.settle(captain, journal).crews().size());
        assertEquals(700, roster.of(captain).orElseThrow().shells());
        // Without a copy the crew is not there, but nobody gets shells back for one that may be repaired by hand.
        Files.writeString(folder.resolve(crew.id + ".bak"), "?");
        found = store.read().orElseThrow();
        assertTrue(found.crews().isEmpty());
        roster = new Roster(found.crews(), found.over(), NOW);
        assertEquals(0, roster.settle(captain, journal).refund());
    }
}
