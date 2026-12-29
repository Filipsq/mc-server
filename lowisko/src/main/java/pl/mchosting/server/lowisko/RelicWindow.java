package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** The cabinet with all twenty treasures: a column for every island, a shelf for each of its four. */
final class RelicWindow extends Window {

    /** The column of the first island, and the slot of its highest shelf. */
    private static final int LEFT = 2;

    private static final int FIRST = 9 + LEFT;

    /** The places under the cabinet with the sign of the island. */
    private static final int SIGNS = 45 + LEFT;

    private final Window before;

    /** @param before the window to go back to, or null */
    RelicWindow(LowiskoPlugin game, Player player, Journal journal, Window before) {
        super(game, player, journal);
        this.before = before;
    }

    @Override
    Window back() {
        return before;
    }

    @Override
    String name() {
        return "Skarby";
    }

    @Override
    String under() {
        return "Wykopane na wyspach";
    }

    @Override
    void paint(WindowArt art) {
        art.picture("gablota", 34, 7);
        for (Island island : Island.values()) {
            List<Relic> four = Relic.of(island);
            boolean complete = journal.hoard.complete(island);
            for (int i = 0; i < four.size(); i++) {
                if (journal.hoard.relics.contains(four.get(i))) {
                    art.picture(
                            complete ? "karta_legendarna" : "wybrana_polka",
                            35 + i * 18,
                            7.25 + (LEFT + island.ordinal()) * 18);
                }
            }
            if (complete) {
                art.picture("komplet", 107, 7.25 + (LEFT + island.ordinal()) * 18);
            }
        }
        int found = journal.hoard.relics.size();
        int all = Relic.values().length;
        art.picture("notatka", 128, 7);
        art.text(WindowArt.Size.M, 133, 13, "Znalezione " + found + " z " + all, WindowArt.WHITE);
        art.picture("tor_strony", 146, 13);
        art.bar("strona", 147, 14, 148 * found / all, 0xFFC93C);
        if (!journal.hoard.complete()) {
            art.text(WindowArt.Size.S, 156, 13, "Mapy skarbów sprzedaje pirat.", WindowArt.SOFT);
        }
        if (journal.hoard.complete()) {
            art.text(WindowArt.Size.S, 166, 13, "Cała kolekcja! Tytuł: " + Loot.TITLE, WindowArt.GREEN);
            art.text(WindowArt.Size.S, 176, 13, "W skrzyniach jest teraz więcej muszelek.", WindowArt.SOFT);
        } else {
            art.text(
                    WindowArt.Size.S,
                    166,
                    13,
                    "Cztery z jednej wyspy: " + Words.shells(Loot.worth(journal, Loot.FOUR)),
                    WindowArt.GOLD);
            art.text(
                    WindowArt.Size.S,
                    176,
                    13,
                    "Wszystkie: " + Market.number(Loot.worth(journal, Loot.ALL)) + " i " + Boat.PIRACKI.label,
                    WindowArt.GOLD);
        }
    }

    @Override
    void fill() {
        for (Island island : Island.values()) {
            String colour = String.format("<#%06x>", island.colour);
            List<Relic> four = Relic.of(island);
            for (int i = 0; i < four.size(); i++) {
                Relic relic = four.get(i);
                boolean mine = journal.hoard.relics.contains(relic);
                put(
                        FIRST + i * 9 + island.ordinal(),
                        icon(
                                "lowisko/" + (mine ? "ikona_skarb_" : "cien_skarb_") + relic.id(),
                                mine ? Material.GOLD_BLOCK : Material.GRAY_DYE,
                                mine ? "<#ffc93c><b>" + relic.label : "<gray><b>???",
                                mine
                                        ? List.of("<gray>Wykopany: " + colour + island.label, "<#6beb6b>✔ Twój skarb")
                                        : List.of(
                                                "<gray>Zakopany: " + colour + island.label,
                                                "<gray>Potrzebna mapa skarbu z tej wyspy.")),
                        null);
            }
            long found = four.stream().filter(journal.hoard.relics::contains).count();
            List<String> lore = new ArrayList<>();
            lore.add("<gray>Skarby: <white>" + found + " z " + four.size());
            lore.add(
                    journal.hoard.complete(island)
                            ? "<#6beb6b>✔ Komplet"
                            : "<gray>Za komplet: <#ffc93c>" + Words.shells(Loot.worth(journal, Loot.FOUR)));
            put(SIGNS + island.ordinal(), icon("gui/blank", Material.PAPER, colour + "<b>" + island.label, lore), null);
        }
    }
}
