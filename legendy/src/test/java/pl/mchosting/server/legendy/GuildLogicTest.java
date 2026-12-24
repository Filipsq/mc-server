package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GuildLogicTest {
    static final UUID A = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    static final UUID B = UUID.fromString("00000000-0000-0000-0000-00000000000b");
    static final UUID C = UUID.fromString("00000000-0000-0000-0000-00000000000c");

    /** A guilds.properties written by the code before the rebuild (keys and chronicle text as it made them). */
    static final String OLD_FILE = """
            #Legendy
            owner.kox=%1$s
            member.%1$s=kox
            member.%2$s=kox
            member.%3$s=
            name.%1$s=Fiq
            name.%2$s=Nika
            name.%3$s=Miro
            points.%1$s=1200
            points.%2$s=300
            bank.kox=40000
            tree.kox=3
            given.kox.%2$s=8000
            given.kox.%3$s=1500
            bosses.kox.%1$s=12
            bosses.kox.%2$s=3
            last.kox.%1$s=20800
            seq.kox=5
            event.kox.1=16.12.2026 18:00 \\u2022 Fiq \\u2022 Za\\u0142o\\u017Cenie gildii
            event.kox.2=16.12.2026 18:05 \\u2022 Nika \\u2022 Do\\u0142\\u0105czenie
            event.kox.3=17.12.2026 09:12 \\u2022 Nika \\u2022 +8000 PG
            event.kox.4=17.12.2026 21:35 \\u2022 Fiq \\u2022 \\u221210000 PG \\u2022 Furia / Iskra
            event.kox.5=18.12.2026 10:00 \\u2022 Fiq \\u2022 Usuni\\u0119cie \\u2022 Miro
            raid.20800=7
            """.formatted(A, B, C);

    static Guilds oldGuilds(Path dir) throws IOException {
        Path file = dir.resolve("guilds.properties");
        Files.writeString(file, OLD_FILE);
        return new Guilds(file);
    }

    @Test
    void oldFileLoadsUnchanged(@TempDir Path dir) throws IOException {
        Guilds g = oldGuilds(dir);
        assertEquals("kox", g.guild(A));
        assertEquals("", g.guild(C));
        assertEquals(Guilds.Role.LEADER, g.role("kox", A));
        assertEquals(Guilds.Role.MEMBER, g.role("kox", B));
        assertEquals(Guilds.Role.NONE, g.role("kox", C));
        assertEquals(40000, g.bank("kox"));
        assertEquals(2, g.rank(A, 0));
        assertEquals(2, g.rank(B, 0));
        assertEquals(0, g.rank(A, 1));
        assertEquals(35000, g.spent("kox"));
        assertEquals(-1, g.goal("kox"));
        assertEquals(List.of(B, A), g.members("kox"));
        assertEquals(List.of(A, B), g.roster("kox"));
    }

    @Test
    void statisticsSplitRecordedFromHistory(@TempDir Path dir) throws IOException {
        var s = GuildLedger.stats(oldGuilds(dir).data, "kox");
        assertEquals(9500, s.registered(), "deposits with an author, a former member's too");
        assertEquals(2, s.depositors());
        assertEquals(15, s.bosses());
        assertEquals(40000, s.balance());
        assertEquals(35000, s.spent());
        assertEquals(2, s.upgrades());
        assertEquals(75000, s.total(), "balance + bought upgrades, nothing counted twice");
        assertEquals(65500, s.unattributed(), "older money stays without an author");
        var empty = GuildLedger.stats(new Properties(), "none");
        assertEquals(0, empty.total());
        assertEquals(0, empty.unattributed());
    }

    @Test
    void unattributedNeverNegative() {
        var p = new Properties();
        p.setProperty("bank.x", "100");
        p.setProperty("given.x." + A, "500");
        assertEquals(0, GuildLedger.stats(p, "x").unattributed());
    }

    @Test
    void rankingOrderPlacesAndPages() {
        Map<UUID, Long> amounts = new HashMap<>(Map.of(A, 500L, B, 900L, C, 500L));
        UUID d = UUID.randomUUID();
        amounts.put(d, 0L);
        var rows = GuildLedger.ranking(amounts, Map.of(A, "Zed", B, "Nika", C, "adam"));
        assertEquals(List.of(B, C, A), rows.stream().map(GuildLedger.Row::id).toList(), "ties by name");
        assertEquals(List.of(1, 2, 2), rows.stream().map(GuildLedger.Row::place).toList());
        assertEquals(2, GuildLedger.position(rows, A));
        assertEquals(-1, GuildLedger.position(rows, d), "zero deposits are not ranked");
        assertEquals(1, GuildLedger.pages(0, 5));
        assertEquals(1, GuildLedger.pages(5, 5));
        assertEquals(2, GuildLedger.pages(6, 5));
        assertEquals(List.of(6), GuildLedger.page(List.of(1, 2, 3, 4, 5, 6), 1, 5));
        assertEquals(List.of(6), GuildLedger.page(List.of(1, 2, 3, 4, 5, 6), 9, 5), "page clamped");
        assertEquals(List.of(), GuildLedger.page(List.of(), 0, 5));
    }

    @Test
    void chronicleReadsOldEntries(@TempDir Path dir) throws IOException {
        var entries = oldGuilds(dir).chronicle("kox");
        assertEquals(5, entries.size());
        assertEquals(Chronicle.Type.KICK, entries.get(0).type());
        assertEquals("Miro", entries.get(0).detail());
        assertEquals(Chronicle.Type.UPGRADE, entries.get(1).type());
        assertEquals(10000, entries.get(1).amount());
        assertEquals("Furia • Iskra gniewu", entries.get(1).detail());
        assertEquals(Chronicle.Type.DEPOSIT, entries.get(2).type());
        assertEquals(8000, entries.get(2).amount());
        assertEquals("Nika", entries.get(2).player());
        assertEquals(Chronicle.Type.JOIN, entries.get(3).type());
        assertEquals(Chronicle.Type.FOUNDED, entries.get(4).type());
        assertEquals(LocalDateTime.of(2026, 12, 16, 18, 0), entries.get(4).time());
        var odd = Chronicle.parseOld(7, "coś dziwnego");
        assertEquals(Chronicle.Type.OTHER, odd.type());
        assertNull(odd.time());
        assertEquals("coś dziwnego", odd.sentence());
        assertEquals(
                Chronicle.Type.OTHER,
                Chronicle.parseOld(8, "17.12.2026 09:12 • Nika • Nowa akcja").type());
    }

    @Test
    void chronicleNewFormatContinuesAfterOld(@TempDir Path dir) throws IOException {
        Guilds g = oldGuilds(dir);
        assertTrue(g.donate(A, 200));
        var entries = g.chronicle("kox");
        assertEquals(6, entries.size());
        assertEquals(Chronicle.Type.DEPOSIT, entries.get(0).type());
        assertEquals(200, entries.get(0).amount());
        assertEquals("Fiq", entries.get(0).player());
        assertEquals(A, entries.get(0).id());
        assertEquals(6, g.amount("logFrom.kox"));
        assertEquals(Chronicle.Type.KICK, entries.get(1).type(), "old entries stay");
        String text = Chronicle.format(12, 1_800_000_000L, Chronicle.Type.BOSS, null, "Fiq i Nika", 0, "loch 1 • a|b");
        var e = Chronicle.parse(12, text);
        assertEquals("loch 1 • a|b", e.detail());
        assertNull(e.id());
        assertNull(Chronicle.parse(13, text), "a slot holding another number is ignored");
        assertNull(Chronicle.parse(1, "broken"));
    }

    @Test
    void chronicleRingsAndDays() {
        assertEquals(List.of(3L, 2L, 1L), Chronicle.readable(3, 0));
        assertEquals(90, Chronicle.readable(200, 0).size());
        var mixed = Chronicle.readable(300, 101);
        assertEquals(300L, mixed.getFirst());
        assertEquals(200 + 90, mixed.size());
        assertEquals(100L, mixed.get(200));
        LocalDate today = LocalDate.of(2026, 12, 20);
        assertEquals("dziś", Chronicle.day(today, today));
        assertEquals("wczoraj", Chronicle.day(LocalDate.of(2026, 12, 19), today));
        assertEquals("01.12.2026", Chronicle.day(LocalDate.of(2026, 12, 1), today));
        assertEquals("dziś 1:00", Chronicle.when(LocalDateTime.of(2026, 12, 20, 1, 0), today));
        assertEquals("wczoraj 23:59", Chronicle.when(LocalDateTime.of(2026, 12, 19, 23, 59), today));
        assertEquals("01.12 9:05", Chronicle.when(LocalDateTime.of(2026, 12, 1, 9, 5), today));
        assertEquals("24.12.2025", Chronicle.when(LocalDateTime.of(2025, 12, 24, 18, 0), today));
        assertEquals("bez daty", Chronicle.when(null, today));
    }

    @Test
    void everyEntryIsInOneTabBesideAll() {
        for (var type : Chronicle.Type.values()) {
            assertTrue(Chronicle.Filter.ALL.accepts(type));
            long tabs = Arrays.stream(Chronicle.Filter.values())
                    .filter(tab -> tab.accepts(type))
                    .count();
            assertEquals(type == Chronicle.Type.OTHER ? 1 : 2, tabs, type.label);
        }
        assertTrue(Chronicle.Filter.MONEY.accepts(Chronicle.Type.DEPOSIT));
        assertFalse(Chronicle.Filter.MONEY.accepts(Chronicle.Type.JOIN));
    }

    @Test
    void numbersAndTheirWords() {
        assertEquals("12\u202F450", Chronicle.number(12450));
        assertEquals("0", Chronicle.number(0));
        assertEquals("1 punkt gildii", Chronicle.points(1));
        assertEquals("3 punkty gildii", Chronicle.points(3));
        assertEquals("12 punktów gildii", Chronicle.points(12));
        assertEquals("22 punkty gildii", Chronicle.points(22));
        assertEquals("21 punktów gildii", Chronicle.points(21));
        assertEquals("0 wygranych", GuildMenu.wins(0));
        assertEquals("63 wygrane", GuildMenu.wins(63));
        assertEquals("999", GuildMenu.shortNumber(999));
        assertEquals("317 tys.", GuildMenu.shortNumber(317_900));
        assertEquals("1,2 mln", GuildMenu.shortNumber(1_290_000));
        assertEquals("4 mld", GuildMenu.shortNumber(4_500_000_000L));
    }

    @Test
    void anEntryIsASentence() {
        assertEquals(
                "Nika wpłaca 500 punktów gildii",
                entry(Chronicle.Type.DEPOSIT, "Nika", 500, "").sentence());
        var bought = entry(Chronicle.Type.UPGRADE, "Fiq", 60000, "Furia • Splot ostrzy");
        assertEquals("Fiq", bought.who());
        assertEquals("kupuje: Splot ostrzy", bought.what());
        assertEquals(
                "Skarbiec ma już dość na: Splot ostrzy",
                entry(Chronicle.Type.GOAL_FUNDED, "Nika", 0, "Furia • Splot ostrzy")
                        .sentence());
        assertEquals("Ktoś", entry(Chronicle.Type.JOIN, "", 0, "").who());
        assertEquals(
                "Fiq pokonuje bossa", entry(Chronicle.Type.BOSS, "Fiq", 0, "").sentence());
    }

    @Test
    void everyWonFightFitsOnItsLine() {
        for (int level = 0; level < 50; level++)
            for (String mode : new String[] {"loch ", "Koszmar, loch "}) {
                var won = entry(Chronicle.Type.BOSS, "Fiq", 0, mode + Atlas.dungeon(level));
                assertTrue(won.sentence().endsWith(Atlas.dungeon(level)));
                assertTrue(Letters.width(Letters.Size.S, won.line()) <= GuildChronicleScreen.WORDS, won.line());
            }
        assertEquals(
                "wygrywa: Koszmar, loch 50 • Astralne Ruiny",
                entry(Chronicle.Type.BOSS, "Fiq", 0, "Koszmar, loch " + Atlas.dungeon(49))
                        .line());
        for (int upgrade = 0; upgrade < GuildTree.SIZE; upgrade++) {
            String line = entry(Chronicle.Type.GOAL_FUNDED, "Fiq", 0, GuildTree.label(upgrade))
                    .line();
            assertTrue(Letters.width(Letters.Size.S, line) <= GuildChronicleScreen.WORDS, line);
        }
    }

    private static Chronicle.Entry entry(Chronicle.Type type, String player, long amount, String detail) {
        return new Chronicle.Entry(1, null, type, null, player, amount, detail, detail);
    }

    @Test
    void treeStates() {
        assertEquals(GuildTree.State.AVAILABLE, GuildTree.state(0, 0, 10000));
        assertEquals(GuildTree.State.SHORT, GuildTree.state(0, 0, 9999));
        assertEquals(GuildTree.State.LOCKED, GuildTree.state(0, 1, 1_000_000));
        int mask = 0b1 | 0b10;
        assertEquals(GuildTree.State.OWNED, GuildTree.state(mask, 1, 0));
        assertEquals(GuildTree.State.AVAILABLE, GuildTree.state(mask, 3, 60000), "the Knot needs either path");
        assertEquals(
                GuildTree.State.LOCKED, GuildTree.state(mask | 1 << 3 | 1 << 4, 6, 1_000_000), "crown: both pillars");
        int full = 127;
        assertEquals(GuildTree.State.MAXED, GuildTree.state(full, 6, 0));
        assertEquals(7, GuildTree.rank(full << 7, 1));
        assertEquals(550000, GuildTree.spent(full));
        assertEquals("Ostrze zwiadowcy lub Topór łowcy", GuildTree.missing(1, 3));
        assertEquals("Płonący miecz i Młot wojenny", GuildTree.missing(0b1111, 6));
        assertEquals("Iskra osłony", GuildTree.missing(1, 8), "of its own branch");
        assertEquals(10, GuildTree.fromLegacy("Bastion / Splot"));
        assertEquals(-1, GuildTree.fromLegacy("Nic / Nic"));
        assertEquals(7, GuildTree.suggestion(1), "cheapest available (Bastion spark, 10 000)");
        assertEquals(-1, GuildTree.suggestion((1 << 21) - 1));
        // The rule matches the old one bit for bit.
        for (int m = 0; m < 128; m++)
            for (int i = 0; i < 7; i++) assertEquals(oldAvailable(m, i), GuildTree.available(m, i), m + "/" + i);
        assertEquals("+9% obrażeń broni", GuildTree.bonus(0, 3));
        assertEquals("+9%", GuildTree.gain(0, 3));
        assertEquals("+21", GuildTree.gain(1, 7));
        assertEquals("+35%", GuildTree.gain(2, 7));
    }

    /** The rule of Guilds.available before the rebuild. */
    private static boolean oldAvailable(int mask, int index) {
        int local = index % 7, branch = mask >> (index / 7 * 7);
        if ((mask & (1 << index)) != 0) return false;
        return switch (local) {
            case 0 -> true;
            case 1, 2 -> (branch & 1) != 0;
            case 3 -> (branch & 6) != 0;
            case 4, 5 -> (branch & 8) != 0;
            default -> (branch & 48) == 48;
        };
    }

    @Test
    void depositChecks() {
        assertEquals(GuildLedger.Check.OK, GuildLedger.deposit(true, 100, 100, 0, 0));
        assertEquals(GuildLedger.Check.NO_GUILD, GuildLedger.deposit(false, 100, 100, 0, 0));
        assertEquals(GuildLedger.Check.NOT_POSITIVE, GuildLedger.deposit(true, 0, 100, 0, 0));
        assertEquals(GuildLedger.Check.NOT_POSITIVE, GuildLedger.deposit(true, -5, 100, 0, 0));
        assertEquals(GuildLedger.Check.NOT_ENOUGH, GuildLedger.deposit(true, 101, 100, 0, 0));
        assertEquals(GuildLedger.Check.TOO_LARGE, GuildLedger.deposit(true, Long.MAX_VALUE, Long.MAX_VALUE, 0, 0));
        assertEquals(GuildLedger.Check.OVERFLOW, GuildLedger.deposit(true, 10, 10, Long.MAX_VALUE - 5, 0));
        assertEquals(1500, GuildLedger.parseAmount("1500"));
        assertEquals(1500, GuildLedger.parseAmount("1 500"));
        assertEquals(2500, GuildLedger.parseAmount("2,5k"));
        assertEquals(-1, GuildLedger.parseAmount("-5"));
        assertEquals(-1, GuildLedger.parseAmount("abc"));
        assertEquals(-1, GuildLedger.parseAmount("1.2345k"));
        assertEquals(-1, GuildLedger.parseAmount("99999999999999999999"));
    }

    @Test
    void depositMovesMoneyInOneStep(@TempDir Path dir) throws IOException {
        Guilds g = oldGuilds(dir);
        assertFalse(g.donate(B, 301), "more than the wallet");
        assertFalse(g.donate(C, 1), "not in a guild");
        assertTrue(g.donate(B, 300));
        assertEquals(0, g.wallet(B));
        assertEquals(40300, g.bank("kox"));
        assertEquals(8300, g.given("kox", B));
        assertFalse(g.donate(B, 1), "double click: the second one has nothing to pay with");
    }

    @Test
    void rolesGoalsAndInvites(@TempDir Path dir) throws IOException {
        Guilds g = oldGuilds(dir);
        assertFalse(g.canInvite("kox", B));
        assertFalse(g.promote(B, "kox", A, true));
        assertTrue(g.promote(A, "kox", B, true));
        assertEquals(Guilds.Role.OFFICER, g.role("kox", B));
        assertTrue(g.canInvite("kox", B));
        assertFalse(g.canKick("kox", B, A), "a deputy cannot remove the leader");
        assertTrue(g.setGoal(B, 3));
        assertEquals(3, g.goal("kox"));
        assertFalse(g.setGoal(B, 0), "already bought");
        g.addPoints(A, 20000);
        assertTrue(g.donate(A, 21200));
        assertFalse(g.buy(B, 3), "only the leader buys");
        assertTrue(g.buy(A, 3));
        assertEquals(-1, g.goal("kox"), "goal cleared when bought");
        assertTrue(g.manage(A, "kox", B, true));
        assertEquals(Guilds.Role.LEADER, g.role("kox", B));
        assertEquals(Guilds.Role.OFFICER, g.role("kox", A), "the old leader becomes a deputy");
        assertTrue(g.leave(A));
        assertEquals("", g.data.getProperty("officer.kox." + A));
        assertEquals(Guilds.Role.NONE, g.role("kox", A));
        assertTrue(g.create(A, "nowa_gildia"));
        assertFalse(g.create(C, "nowa_gildia"), "taken");
        assertFalse(g.create(C, "Zła Nazwa"));
        assertEquals(Guilds.Role.LEADER, g.role("nowa_gildia", A));
    }

    @Test
    void anInvitationWaitsForAnAnswer(@TempDir Path dir) throws IOException {
        Guilds g = oldGuilds(dir);
        long now = System.currentTimeMillis();
        g.pending.put(C, new HashMap<>(Map.of("kox", new Guilds.Invite("kox", A, now + 60_000))));
        assertTrue(g.invited(C, "kox"));
        assertFalse(g.invited(C, "inna"));
        assertFalse(g.invited(B, "kox"));
        g.pending.put(C, new HashMap<>(Map.of("kox", new Guilds.Invite("kox", A, now - 1))));
        assertFalse(g.invited(C, "kox"), "too late");
    }

    @Test
    void goalFundedIsLogged(@TempDir Path dir) throws IOException {
        Guilds g = oldGuilds(dir);
        assertTrue(g.setGoal(A, 3));
        g.addPoints(A, 30000);
        assertTrue(g.donate(A, 25000));
        var types = g.chronicle("kox").stream().map(Chronicle.Entry::type).toList();
        assertEquals(Chronicle.Type.GOAL_FUNDED, types.get(0));
        assertEquals(Chronicle.Type.DEPOSIT, types.get(1));
    }

    @Test
    void savingOnAWriterThread(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("guilds.properties");
        Files.writeString(file, OLD_FILE);
        Guilds g = new Guilds(file, Executors.newSingleThreadExecutor());
        for (int i = 0; i < 50; i++) g.addPoints(A, 1);
        assertTrue(g.donate(A, 1250));
        g.close();
        Guilds loaded = new Guilds(file);
        assertEquals(0, loaded.wallet(A));
        assertEquals(41250, loaded.bank("kox"));
        assertEquals(1250, loaded.given("kox", A));
        assertEquals("kox", loaded.guild(B), "untouched keys survive");
        assertEquals(5, loaded.chronicle("kox").size() - 1);
    }
}
