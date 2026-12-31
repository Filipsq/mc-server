package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** Every {@link Stat} of a player on one page; the words over a cell tell where it comes from and what brings more. */
final class StatWindow extends TabWindow {

    /** Cells side by side, and the slots of one. The slot in the middle belongs to none. */
    private static final int COLUMNS = 2;

    private static final int WIDE = 4;

    /** The upper edges of the rows, four above the buttons and three in the own inventory, and their first slots. */
    private static final int[] TOPS = {35, 53, 71, 89, 138, 156, 174};

    private static final int[] SLOTS = {9, 18, 27, 36, BELOW, BELOW + 9, BELOW + 18};

    /** What helps with fishing on the left, what the boat does and what one earns on the right; row by row. */
    static final List<Stat> ORDER = List.of(
            Stat.SZCZESCIE, Stat.PREDKOSC,
            Stat.BRANIE, Stat.ZWROTNOSC,
            Stat.WAGA, Stat.MIEJSCE,
            Stat.ODMIANY, Stat.ZALOGA,
            Stat.PARY, Stat.CENA,
            Stat.SILA, Stat.SKRZYNIE,
            Stat.ZYLKA, Stat.DOSWIADCZENIE);

    /** The most lines below the name of one, and the most sources that are told one by one. */
    static final int LORE = 8;

    private static final int SOURCES = 3;

    /** Pixels for a line of the words over a cell. */
    private static final double LINE = 150;

    private final List<Gains> gains;

    StatWindow(LowiskoPlugin game, Player player, Journal journal) {
        super(game, player, journal, Tab.STATYSTYKI);
        this.gains = ORDER.stream().map(stat -> Gains.of(journal, stat)).toList();
    }

    @Override
    void page(WindowArt art) {
        for (int i = 0; i < gains.size(); i++) {
            Gains one = gains.get(i);
            boolean some = one.total() > 0;
            int top = TOPS[i / COLUMNS];
            double x = 7.25 + i % COLUMNS * 82.25;
            art.picture(some ? "cecha" : "cecha_brak", top, x);
            art.picture("cecha_" + one.stat().id(), top + 2, x + 2);
            art.text(WindowArt.Size.S, top + 2, x + 19, one.stat().brief, some ? WindowArt.WHITE : WindowArt.SOFT);
            art.text(
                    WindowArt.Size.M,
                    top + 9,
                    x + 19,
                    one.stat().total(one.total()),
                    some ? WindowArt.GREEN : WindowArt.SOFT);
        }
        art.text(WindowArt.Size.S, 110, 30, "Po lewej łowienie, po prawej łódka.", WindowArt.SOFT);
        art.text(WindowArt.Size.S, 119, 30, "Najedź myszką: skąd to masz?", WindowArt.SOFT);
    }

    @Override
    void things() {
        for (int i = 0; i < gains.size(); i++) {
            Gains one = gains.get(i);
            int first = SLOTS[i / COLUMNS] + i % COLUMNS * (WIDE + 1);
            button(
                    first,
                    first + WIDE - 1,
                    Material.PAPER,
                    "<#8df07e><b>" + one.stat().label + " " + one.stat().total(one.total()),
                    lore(one),
                    null);
        }
    }

    /** What it means, where it comes from and what would give more; never more than fits beside the window. */
    private List<String> lore(Gains one) {
        List<String> lore = new ArrayList<>();
        lines(one.stat().words, "<gray>", lore);
        List<Gains.Source> sources = one.sources().stream()
                .sorted(Comparator.comparingInt(Gains.Source::value).reversed())
                .toList();
        // One more line for the rest would be no shorter than the last one itself.
        int told = sources.size() > SOURCES + 1 ? SOURCES : sources.size();
        for (Gains.Source source : sources.subList(0, told)) {
            lore.add("<white>" + source.label() + " <#8df07e>" + one.stat().shown(source.value()));
        }
        int rest = sources.size() - told;
        if (rest > 0) {
            lore.add("<white>i jeszcze " + rest + " " + Words.form(rest, "rzecz", "rzeczy", "rzeczy"));
        }
        List<String> more = new ArrayList<>();
        String names = String.join(", ", Gains.more(journal, one.stat()));
        if (!names.isEmpty()) {
            lines("Więcej dadzą: " + names, "<#ffc93c>", more);
        }
        int room = LORE - lore.size();
        lore.addAll(more.subList(0, Math.min(room, more.size())));
        if (more.size() > room) {
            lore.set(lore.size() - 1, lore.getLast() + "...");
        }
        return lore;
    }

    private static void lines(String words, String colour, List<String> lore) {
        WindowArt.lines(WindowArt.Size.S, words, LINE).forEach(line -> lore.add(colour + line));
    }
}
