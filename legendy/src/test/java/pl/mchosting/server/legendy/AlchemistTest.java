package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.Alchemy.Money;

/** The shop of the alchemist: its prices, what the wares do and that nothing a player paid for gets lost. */
final class AlchemistTest {
    private static final int TODAY = 20_000;

    private static Map<String, Object> prices(List<Integer> potions) {
        List<Integer> rest = List.of(1, 2, 3, 4, 5);
        return Map.of(
                "mikstury",
                potions,
                "jajka",
                rest,
                "odrodzenie",
                rest,
                "talizmany",
                Map.of("mcoiny", rest, "krysztaly", rest));
    }

    @Test
    void thePricesInTheFileAreCheapFirstAndSteepLater() {
        WarePrices prices = CombatData.prices();
        for (Ware ware : Ware.values()) {
            // Fiq: a potion about 20 mcoins, a talisman at least 100.
            assertTrue(prices.mcoins(ware, 0) >= (Alchemy.talisman(ware) ? 100 : 1), ware.id);
            for (int step = 1; step < Ware.STEPS; step++)
                assertTrue(prices.mcoins(ware, step) >= 2 * prices.mcoins(ware, step - 1), ware.id + " " + step);
        }
        for (int step = 1; step < Ware.STEPS; step++) assertTrue(prices.crystals(step) > prices.crystals(step - 1));
    }

    @Test
    void pricesThatDoNotFitTheWindowsOrFallAreRefused() {
        assertEquals(9999, new WarePrices(prices(List.of(1, 1, 5, 6, 9999))).mcoins(Ware.LUCK, 4));
        for (List<Integer> wrong : List.of(
                List.of(1, 2, 3, 4), List.of(0, 2, 3, 4, 5), List.of(1, 2, 3, 2, 5), List.of(1, 2, 3, 4, 10_000)))
            assertThrows(IllegalArgumentException.class, () -> new WarePrices(prices(wrong)), wrong.toString());
        assertThrows(IllegalArgumentException.class, () -> new WarePrices(Map.of()));
    }

    @Test
    void aPotionGetsDearerDuringTheDayAndStartsAgainAtMidnight() {
        Satchel satchel = new Satchel();
        for (int piece = 0; piece < Ware.STEPS; piece++) {
            assertEquals(piece, satchel.step(Ware.STRENGTH, TODAY));
            satchel.buy(Ware.STRENGTH, 20, false, 1, TODAY);
        }
        assertEquals(Ware.STEPS, satchel.step(Ware.STRENGTH, TODAY));
        assertThrows(IllegalStateException.class, () -> satchel.buy(Ware.STRENGTH, 20, false, 1, TODAY));
        assertEquals(0, satchel.step(Ware.POWER, TODAY), "every potion counts for itself");
        assertEquals(15, satchel.left(Ware.STRENGTH));
        assertEquals(0, satchel.step(Ware.STRENGTH, TODAY + 1));
        satchel.buy(Ware.POWER, 20, false, 1, TODAY + 1);
        assertEquals(0, satchel.step(Ware.STRENGTH, TODAY + 1), "yesterday's pieces are forgotten");
    }

    @Test
    void aTalismanGrowsForGood() {
        Satchel satchel = new Satchel();
        double before = 0;
        for (int level = 1; level <= Ware.STEPS; level++) {
            satchel.buy(Ware.POWER_TALISMAN, 100, level % 2 == 0, 1, TODAY + level);
            assertEquals(level, satchel.step(Ware.POWER_TALISMAN, TODAY + 50));
            assertTrue(satchel.companions() > before);
            before = satchel.companions();
        }
        assertEquals(.15, satchel.companions(), 1e-9);
        assertEquals(0, satchel.weapon());
        assertEquals(300, satchel.spentMcoins());
        assertEquals(200, satchel.spentCrystals());
    }

    @Test
    void potionsWorkOnTheirRunsOnly() {
        Satchel satchel = new Satchel();
        satchel.give(Ware.STRENGTH);
        satchel.give(Ware.WEALTH);
        assertEquals(0, satchel.weapon(), "not before the run");
        for (int run = 3; run > 0; run--) {
            assertEquals(Set.of(Ware.STRENGTH, Ware.WEALTH), satchel.begin());
            assertEquals(run - 1, satchel.left(Ware.STRENGTH));
            assertEquals(.2, satchel.weapon(), 1e-9);
            assertEquals(50, satchel.extra(100));
            satchel.end();
            assertEquals(0, satchel.weapon());
            assertEquals(0, satchel.extra(100));
        }
        assertEquals(Set.of(), satchel.begin());
        assertEquals(0, satchel.weapon());
    }

    @Test
    void whatWasBoughtIsStillThereAfterASave() {
        Satchel satchel = new Satchel();
        for (int i = 0; i < 5; i++) satchel.buy(Ware.LUCK_TALISMAN, 100 + i, i == 1, 29_000_000L + i, TODAY);
        for (int i = 0; i < 4; i++)
            for (Ware ware : List.of(Ware.EGGS, Ware.LUCK, Ware.WEALTH, Ware.STRENGTH))
                satchel.buy(ware, 20, false, 29_000_100L + i, TODAY);
        satchel.begin();
        Satchel loaded = Satchel.load(satchel.save());
        assertEquals(satchel.save(), loaded.save());
        for (Ware ware : Ware.values()) {
            assertEquals(satchel.left(ware), loaded.left(ware), ware.id);
            assertEquals(satchel.step(ware, TODAY), loaded.step(ware, TODAY), ware.id);
        }
        assertEquals(satchel.purchases(), loaded.purchases());
        assertEquals(Satchel.REMEMBERED, loaded.purchases().size());
        assertEquals(satchel.spentMcoins(), loaded.spentMcoins());
        assertEquals(0, loaded.weapon(), "a run does not go on after a visit");
    }

    @Test
    void aNewPlayerHasNothingAndABrokenSaveIsNotTakenForOne() {
        assertEquals(new Satchel().save(), Satchel.load(null).save());
        assertEquals(new Satchel().save(), Satchel.load("").save());
        for (String broken : List.of("2;0;0;0", "1;0", "1;0;0;0;sila:3", "1;x;0;0"))
            assertThrows(IllegalArgumentException.class, () -> Satchel.load(broken), broken);
        // A ware that is no longer sold is left out, and the sums stay.
        Satchel old = Satchel.load("1;7;120;0;dawna:3:1;sila:2:1;dawna:5:1:100:m");
        assertEquals(2, old.left(Ware.STRENGTH));
        assertEquals(120, old.spentMcoins());
        assertEquals(List.of(), old.purchases());
    }

    @Test
    void luckOnlyMovesChancesFromTheCommonToTheEpicAndRarer() {
        for (int egg = 0; egg < HatcheryInfo.EGGS; egg++) {
            int[] plain = Atlas.odds(egg, 0), lucky = Atlas.odds(egg, .8);
            int sum = 0;
            for (int chance : lucky) sum += chance;
            assertEquals(Atlas.ROLLS, sum);
            assertTrue(lucky[0] > 0 && lucky[0] <= plain[0], "egg " + egg);
            for (int i = 0; i < plain.length; i++) {
                int rank = Roster.rank(Atlas.pool(egg)[i]);
                if (rank == 0) assertTrue(lucky[i] > 0 && lucky[i] < plain[i], "egg " + egg);
                else assertEquals(plain[i] * (rank < 3 ? 1 : 1.8), lucky[i], 1, "egg " + egg);
            }
        }
    }

    @Test
    void freeEggsGoFirstAndTheGuaranteeTakesNoLuck() {
        Roster roster = new Roster();
        Satchel satchel = new Satchel();
        roster.gems = Atlas.cost(0);
        satchel.give(Ware.EGGS);
        satchel.give(Ware.LUCK);
        assertEquals(.5, satchel.eggs());
        assertEquals(0, HatcheryInfo.of(0, roster, satchel).price(10));
        assertEquals(Atlas.cost(0), HatcheryInfo.of(0, roster, satchel).price(11));
        roster.pity[0] = HatcheryInfo.PITY - 1;
        Random random = new Random(1);
        assertTrue(roster.hatch(0, random, satchel) >= 0);
        assertEquals(9, satchel.left(Ware.EGGS));
        assertEquals(10, satchel.left(Ware.LUCK), "this one was sure anyway");
        for (int i = 0; i < 9; i++) assertTrue(roster.hatch(0, random, satchel) >= 0);
        assertEquals(0, satchel.left(Ware.EGGS));
        assertEquals(1, satchel.left(Ware.LUCK));
        assertEquals(Atlas.cost(0), roster.gems, "nothing was paid yet");
        assertTrue(roster.hatch(0, random, satchel) >= 0);
        assertEquals(0, roster.gems);
        assertEquals(0, satchel.eggs());
        assertEquals(-1, roster.hatch(0, random, satchel));
    }

    @Test
    void freeEggsDoNotOpenWhatIsLocked() {
        Satchel satchel = new Satchel();
        satchel.give(Ware.EGGS);
        assertEquals(-1, new Roster().hatch(4, new Random(1), satchel));
        assertEquals(10, satchel.left(Ware.EGGS));
    }

    @Test
    void smallBlowsGainTheirShareToo() {
        Carry carry = new Carry();
        int sum = 0;
        for (int i = 0; i < 1000; i++) sum += carry.add(3, .05);
        assertEquals(3150, sum, 1);
        assertEquals(7, new Carry().add(7, 0));
    }

    @Test
    void theDailyQuestGivesEveryPotionInTurn() {
        Set<Ware> given = new HashSet<>();
        for (int day = TODAY; day < TODAY + 4; day++) given.add(Ware.daily(day));
        assertEquals(Set.of(Ware.STRENGTH, Ware.POWER, Ware.LUCK, Ware.WEALTH), given);
    }

    @Test
    void amountsAreInGoodPolish() {
        assertEquals("1 mcoin", Alchemy.mcoins(1));
        assertEquals("2 mcoiny", Alchemy.mcoins(2));
        assertEquals("12 mcoinów", Alchemy.mcoins(12));
        assertEquals("20 mcoinów", Money.MCOINS.amount(20));
        assertEquals("102 mcoiny", Alchemy.mcoins(102));
        assertEquals("3000 ◆", Money.CRYSTALS.amount(3000));
        assertEquals("1 wyprawę", Ware.STRENGTH.amount(1));
        assertEquals("3 wyprawy", Ware.STRENGTH.amount(3));
        assertEquals("15 wypraw", Ware.STRENGTH.amount(15));
        assertEquals("+20% na 3 wyprawy", Alchemy.offer(Ware.STRENGTH, 0));
        assertEquals("+5% na stałe", Alchemy.offer(Ware.STRENGTH_TALISMAN, 0));
    }

    @Test
    void noShopMentionsZloty() {
        // Fiq 2026-12-23: "złotówek nie pokazujemy, tylko te coiny".
        for (Ware ware : Ware.values())
            for (int step = 0; step < Ware.STEPS; step++)
                assertFalse((ware.title + ware.effect + Alchemy.offer(ware, step)).matches(".*(zł|PLN).*"), ware.title);
    }

    @Test
    void theWindowThatLeadsToTheShopSaysWhatIsMissing() {
        // A nick is never read as tags.
        var enough = plain(TopUp.words("<red>Kupiec", 59628, 0));
        assertTrue(enough.contains("Masz 59628 mcoinów."), enough);
        assertTrue(enough.contains("Wpisz tam swój nick: <red>Kupiec."), enough);
        assertTrue(plain(TopUp.words("Kupiec", 7, 93)).contains("Masz 7 mcoinów, brakuje Ci 93 mcoiny."));
        assertEquals("mchosting.pl/mcoiny", TopUp.ADDRESS);
        assertFalse(enough.matches("(?s).*(zł\\b|PLN).*"), enough);
    }

    private static String plain(java.util.List<net.kyori.adventure.text.Component> lines) {
        return lines.stream()
                .map(net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()::serialize)
                .collect(java.util.stream.Collectors.joining("\n"));
    }

    @Test
    void longBalancesStayBesideTheirSigns() {
        // Fiq 2026-12-24: 1000493386 crystals ran over the crystal. This many is the most there can be.
        String most = String.valueOf(Integer.MAX_VALUE);
        int width = Letters.width(Letters.Size.S, most);
        assertTrue(width <= MenuArt.RIGHT - AlchemistScreen.PURSE_LEFT);
        assertTrue(width <= WareScreen.GEMS_LONG_ROOM);
        assertTrue(
                Letters.width(Letters.Size.S, "12345678") <= AlchemistScreen.MCOINS_RIGHT - AlchemistScreen.PURSE_LEFT);
        assertFalse(WareScreen.longRest("99999"));
        assertTrue(WareScreen.longRest("120456"));
    }

    @Test
    void theButtonsOfTheWindowsDoNotOverlap() {
        distinct(
                AlchemistScreen.WHILE,
                AlchemistScreen.ALWAYS,
                AlchemistScreen.HISTORY,
                AlchemistScreen.MCOINS,
                flat(AlchemistScreen.TILES));
        distinct(WareScreen.ABOUT, WareScreen.STEPS, WareScreen.WIDE, AlchemistScreen.MCOINS);
        distinct(WareScreen.COINS, WareScreen.GEMS);
        assertEquals(AlchemistScreen.TILES.length, Ware.STALL.size(), "a tile for every ware on the stall");
        distinct(
                HomeScreen.MAP,
                HomeScreen.WEAPONS,
                HomeScreen.ARMOR,
                HomeScreen.ALCHEMIST,
                HomeScreen.TRIALS,
                HomeScreen.HELPERS,
                HomeScreen.HATCHERY,
                HomeScreen.GUILD,
                HomeScreen.COMPASS,
                HomeScreen.STATS,
                HomeScreen.DUO,
                HomeScreen.COUNTERS,
                new int[] {HomeScreen.HELP});
        assertEquals(0, WareScreen.stepAt(27));
        assertEquals(2, WareScreen.stepAt(31));
        assertEquals(4, WareScreen.stepAt(44));
    }

    private static int[] flat(int[][] slots) {
        return java.util.Arrays.stream(slots)
                .flatMapToInt(java.util.Arrays::stream)
                .toArray();
    }

    private static void distinct(int[]... areas) {
        Set<Integer> taken = new HashSet<>(Set.of(LegendStyle.BACK, LegendStyle.CLOSE));
        for (int slot : flat(areas)) assertTrue(taken.add(slot), "slot " + slot);
    }
}
