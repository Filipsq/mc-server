package pl.mchosting.server.lowisko;

import java.util.List;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Everything one fishes with: rods, bait for the hook and groundbait for the water, a tab for each. On top one thing is shown big, and
 * in the rows below lie all of them, those that a player cannot have yet as well.
 */
abstract class TackleWindow extends Window {

    enum Tab {
        WEDKI("Wędki", Material.FISHING_ROD),
        PRZYNETA("Przynęta", Material.BREAD),
        ZANETA("Zanęta", Material.WHEAT);

        final String label;
        private final Material plain;

        Tab(String label, Material plain) {
            this.label = label;
            this.plain = plain;
        }
    }

    /** Slots of a tab, and pixels for the words in it. */
    private static final int WIDE = 3;

    /** From one edge of the window to the other, for the two lines under the plate. */
    static final double LINE = 158;

    /** The upper edges of these two lines. */
    private static final int[] LINES = {92, 99};

    static final String ELSEWHERE = "Kupisz u wędkarza";

    final Counter counter;
    private final Tab tab;

    TackleWindow(LowiskoPlugin game, Player player, Journal journal, Counter counter, Tab tab) {
        super(game, player, journal);
        this.counter = counter;
        this.tab = tab;
    }

    private TackleWindow to(Tab other) {
        return switch (other) {
            case WEDKI -> new RodWindow(game, player, journal, counter, null, false);
            case PRZYNETA -> new LureWindow(game, player, journal, counter, null);
            case ZANETA -> new GroundbaitWindow(game, player, journal, counter, null, null);
        };
    }

    @Override
    final Window back() {
        return counter.before();
    }

    @Override
    final String name() {
        return counter.sells() ? "Wędkarz" : "Mój sprzęt";
    }

    @Override
    final String under() {
        return "";
    }

    @Override
    final void paint(WindowArt art) {
        for (Tab one : Tab.values()) {
            double x = 7.25 + one.ordinal() * WIDE * 18;
            art.picture("polka_szeroka_" + (one == tab ? "tak" : "nie"), 21, x);
            art.middle(WindowArt.Size.M, 24, x + WIDE * 9 - 0.25, one.label, WindowArt.WHITE);
        }
        art.picture("notatka", 128, 7);
        page(art);
        buttons().forEach(button -> button.paint(art));
    }

    /** What is painted below the tabs. */
    abstract void page(WindowArt art);

    /** Those in the last row of the window. */
    abstract List<Button> buttons();

    /** What lies in the slots below the tabs. */
    abstract void things();

    @Override
    final void fill() {
        for (Tab one : Tab.values()) {
            int first = one.ordinal() * WIDE;
            button(first, first + WIDE - 1, one.plain, "<#8fe9ff><b>" + one.label, List.of(), () -> {
                sound(Sound.UI_BUTTON_CLICK, 1);
                to(one).open();
            });
        }
        things();
        buttons().forEach(button -> button.put(this));
    }

    /** One of the 27 places in the rows below. */
    final void low(int place, ItemStack item, Runnable action) {
        put(BELOW + place, item, action);
    }

    /** The plate beside the niche, with the name of what is shown there. */
    static void plate(WindowArt art, String name, int colour) {
        art.picture("nisza", 35, 7).picture("opis", 35, 63);
        art.text(WindowArt.Size.M, 39, 68, name, colour);
    }

    /** One of the four rows of this plate: 50, 59, 69 or 78. */
    static void row(WindowArt art, int top, String label, String value, int colour) {
        art.text(WindowArt.Size.S, top, 68, label, WindowArt.SOFT);
        art.right(WindowArt.Size.S, top, 165, value, colour);
    }

    /** Two lines under the plate; the first words of them are golden. */
    static void words(WindowArt art, String golden, String words) {
        Shelf.write(art, LINES, 9, Shelf.lines(golden, words, WindowArt.WHITE, LINE));
    }

    /** The line over the three rows. */
    static void header(WindowArt art, String left, String right) {
        art.text(WindowArt.Size.S, 132, 13, left, WindowArt.GOLD);
        art.right(WindowArt.Size.S, 132, 163, right, WindowArt.WHITE);
    }
}
