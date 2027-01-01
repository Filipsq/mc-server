package pl.mchosting.server.lowisko;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

/** Whoever was too weak for a fish reads one step that helps, and never one that is out of reach. */
final class AdviceTest {

    private static final List<Island> ALL = List.of(Island.values());

    private static Journal journal(Rod rod, Lure lure, Island... known) {
        Journal journal = new Journal();
        journal.rod = rod;
        journal.rods.add(rod);
        journal.lure = lure;
        for (Island island : known) {
            journal.sights.add(island.id());
        }
        return journal;
    }

    private static String read(Journal journal, int lacks, boolean calmed, boolean giant) {
        String words = Advice.of(journal, lacks, calmed, giant).orElse("");
        String plain = PlainTextComponentSerializer.plainText().serialize(Texts.text(words));
        assertFalse(plain.contains("<") || plain.contains(">"), plain);
        return plain;
    }

    @Test
    void theStrongestRodOfOnesOwnComesFirst() {
        Journal journal = journal(Rod.BAMBUSOWA, Lure.CHLEB);
        journal.rods.add(Rod.PORTOWA);
        journal.purse = new Purse(1_000_000);
        assertEquals(
                "Masz mocniejszą wędkę: Wędka Portowa (+12 Siły). Zmień ją w ekwipunku!",
                read(journal, 30, false, true));
    }

    @Test
    void theCheapestThingThatIsEnoughIsNamedWithItsPrice() {
        Journal journal = journal(Rod.BAMBUSOWA, Lure.CHLEB);
        assertEquals("Pomoże Robak Zbyszek (+2 Siły), u wędkarza za 350 muszelek.", read(journal, 2, false, true));
        assertEquals(
                "Pomoże Wędka Portowa (+12 Siły), u wędkarza za " + Words.shells(1_200) + ".",
                read(journal, 10, false, true));
        journal.lure = Lure.PACZEK;
        assertEquals(
                "Pomoże Wyciągarka (+2 Siły), u szkutnika za " + Words.shells(1_500) + ".",
                read(journal(Rod.PORTOWA, Lure.PACZEK), 1, false, true));
    }

    /** Nobody reads about a rod that is sold where they have not been: they read where to sail. */
    @Test
    void beforeTheNextIslandNothingElseIsWorthMore() {
        Journal journal = journal(Rod.PORTOWA, Lure.CHLEB);
        assertEquals("Mocniejsze wędki czekają dalej: " + Island.ZATOKA.label + ".", read(journal, 40, false, true));
        journal.pantry.add(Groundbait.MELISA, 5);
        assertEquals(
                "Masz zanętę Spokojna Melisa. Rzuć ją i łów w kółku: to +15 Siły!", read(journal, 40, false, true));
        // It lies there already.
        assertTrue(read(journal, 40, true, true).startsWith("Mocniejsze wędki"));
    }

    @Test
    void whoHasSeenEverythingHearsOfTheHerbsThenOfFriends() {
        Journal journal = journal(Rod.TROJZAB, Lure.PACZEK, ALL.toArray(Island[]::new));
        assertEquals(
                "Pomoże Spokojna Melisa (+15 Siły), zanęta u wędkarza za " + Words.shells(Shop.pack(Groundbait.MELISA))
                        + ".",
                read(journal, 16, false, true));
        assertEquals(
                "Pomoże Wyciągarka (+2 Siły), u szkutnika za " + Words.shells(1_500) + ".",
                read(journal, 16, true, true));
        journal.upgrades.put(Upgrade.WYCIAGARKA, Upgrade.WYCIAGARKA.most());
        assertEquals(
                "Zawołaj kolegów! Każdy przy tej samej rybie dodaje wszystkim +6 Siły.", read(journal, 8, true, true));
        // A better fish on the line of one angler has no room for friends.
        assertEquals(Optional.empty(), Advice.of(journal, 8, true, false));
    }

    /** A third line would lie on the words above the hotbar. */
    @Test
    void theWholeMessageTakesTwoLines() {
        for (Rod rod : Rod.values()) {
            for (Lure lure : Lure.values()) {
                for (int seen = 0; seen <= ALL.size(); seen++) {
                    Journal journal = journal(rod, lure, ALL.subList(0, seen).toArray(Island[]::new));
                    Journal rich = journal(rod, lure, ALL.subList(0, seen).toArray(Island[]::new));
                    rich.rods.addAll(List.of(Rod.values()));
                    rich.pantry.add(Groundbait.MELISA, 5);
                    for (Journal one : List.of(journal, rich)) {
                        for (int lacks : new int[] {1, 7, 40}) {
                            for (boolean calmed : new boolean[] {false, true}) {
                                Advice.of(one, lacks, calmed, false).ifPresent(words -> {
                                    String all = Advice.fish(58, 58 - lacks, words);
                                    assertTrue(ChatLines.of(all) <= 2, all);
                                });
                                String words =
                                        Advice.of(one, lacks, calmed, true).orElseThrow();
                                for (Giant giant : Giant.values()) {
                                    String all = Advice.giant(giant, Math.max(5, giant.needs - lacks), words);
                                    assertTrue(ChatLines.of(all) <= 2, all);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    /** With every rod and everywhere there is a word for whoever is too weak for a big fish. */
    @Test
    void thereIsAlwaysSomethingToTry() {
        for (Rod rod : Rod.values()) {
            for (Lure lure : Lure.values()) {
                for (int seen = 0; seen <= ALL.size(); seen++) {
                    Journal journal = journal(rod, lure, ALL.subList(0, seen).toArray(Island[]::new));
                    for (int lacks : new int[] {1, 7, 40}) {
                        assertFalse(read(journal, lacks, true, true).isEmpty(), rod + " " + lure + " " + seen);
                    }
                }
            }
        }
    }
}
