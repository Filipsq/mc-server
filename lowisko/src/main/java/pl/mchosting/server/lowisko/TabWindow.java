package pl.mchosting.server.lowisko;

import java.util.List;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** Everything about the boat of a player: what hangs on it, who sails along and how good all of it is. A tab for each. */
abstract class TabWindow extends Window {

    enum Tab {
        TROFEA("Trofea", Material.BONE),
        ZWIERZAKI("Zwierzaki", Material.CAT_SPAWN_EGG),
        STATYSTYKI("Bonusy", Material.PAPER),
        ZALOGA("Załoga", Material.CYAN_BANNER);

        final String label;
        private final Material plain;

        Tab(String label, Material plain) {
            this.label = label;
            this.plain = plain;
        }
    }

    /** The slots where the tabs begin, and where the last one ends. */
    private static final int[] BORDERS = {0, 2, 5, 7, 9};

    private final Tab tab;

    TabWindow(LowiskoPlugin game, Player player, Journal journal, Tab tab) {
        super(game, player, journal);
        this.tab = tab;
    }

    static TabWindow of(LowiskoPlugin game, Player player, Journal journal, Tab tab) {
        return switch (tab) {
            case TROFEA -> TrophyWindow.of(game, player, journal);
            case ZWIERZAKI -> AnimalWindow.of(game, player, journal);
            case STATYSTYKI -> new StatWindow(game, player, journal);
            case ZALOGA -> CrewWindow.of(game, player, journal);
        };
    }

    @Override
    final String name() {
        return "Moja łódka";
    }

    @Override
    final String under() {
        return "";
    }

    @Override
    final void paint(WindowArt art) {
        for (Tab one : Tab.values()) {
            int first = BORDERS[one.ordinal()];
            int wide = BORDERS[one.ordinal() + 1] - first;
            double x = 7.25 + first * 18;
            art.picture((wide > 2 ? "polka_szeroka_" : "polka_") + (one == tab ? "tak" : "nie"), 21, x);
            art.middle(WindowArt.Size.M, 24, x + wide * 9 - 0.25, one.label, WindowArt.WHITE);
        }
        page(art);
    }

    /** What is painted below the tabs. */
    abstract void page(WindowArt art);

    @Override
    final void fill() {
        for (Tab one : Tab.values()) {
            int first = BORDERS[one.ordinal()];
            int last = BORDERS[one.ordinal() + 1] - 1;
            button(first, last, one.plain, "<#8fe9ff><b>" + one.label, List.of(), () -> {
                sound(Sound.UI_BUTTON_CLICK, 1);
                of(game, player, journal, one).open();
            });
        }
        things();
    }

    /** What lies in the slots below the tabs. */
    abstract void things();
}
