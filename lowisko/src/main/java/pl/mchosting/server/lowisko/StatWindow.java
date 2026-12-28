package pl.mchosting.server.lowisko;

import java.util.ArrayList;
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

    /** Pixels for a line of the words over a cell. */
    private static final double LINE = 150;

    private final List<Gains> gains;

    StatWindow(LowiskoPlugin game, Player player, Journal journal) {
        super(game, player, journal, Tab.STATYSTYKI);
        this.gains = List.of(Stat.values()).stream()
                .map(stat -> Gains.of(journal, stat))
                .toList();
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
            art.text(WindowArt.Size.S, top + 3, x + 19, one.stat().brief, some ? WindowArt.WHITE : WindowArt.SOFT);
            art.text(
                    WindowArt.Size.M,
                    top + 10,
                    x + 19,
                    one.stat().shown(one.total()),
                    some ? WindowArt.GREEN : WindowArt.SOFT);
        }
        art.text(WindowArt.Size.S, 110, 30, "Najedź myszką na statystykę,", WindowArt.SOFT);
        art.text(WindowArt.Size.S, 119, 30, "a zobaczysz, skąd ją masz.", WindowArt.SOFT);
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
                    "<#8df07e><b>" + one.stat().line(one.total()),
                    lore(one),
                    null);
        }
    }

    private List<String> lore(Gains one) {
        List<String> lore = new ArrayList<>();
        lines(one.stat().words, "<gray>", lore);
        if (!one.sources().isEmpty()) {
            lore.add("");
        }
        for (Gains.Source source : one.sources()) {
            lore.add("<white>" + source.label() + " <#8df07e>" + one.stat().shown(source.value()));
        }
        if (one.bent()) {
            lines(
                    one.stat() == Stat.SZCZESCIE
                            ? "Bez trofeów i zwierzaków najwyżej +" + Luck.MOST + "%."
                            : "Każda z tych rzeczy skraca to, co zostało po innych.",
                    "<gray>",
                    lore);
        }
        List<String> more = Gains.more(journal, one.stat());
        if (!more.isEmpty()) {
            lore.add("");
            lore.add("<#ffc93c>Więcej dadzą na łódce:");
            lines(String.join(", ", more), "<white>", lore);
        }
        return lore;
    }

    private static void lines(String words, String colour, List<String> lore) {
        WindowArt.lines(WindowArt.Size.S, words, LINE).forEach(line -> lore.add(colour + line));
    }
}
