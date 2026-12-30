package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** All free plots of a settlement with their numbers, and the map of it; a click brings the player in front of one. */
final class PlotsWindow extends Window {

    private static final int FIRST = 9;
    private static final int WIDE = 4;
    private static final int SHOWN = 16;

    private final int settlement;
    private final int page;
    private final List<Plot> plots;
    private final Set<UUID> friends;

    /** Of the settlement where the player is, or else where they live. */
    static PlotsWindow of(LowiskoPlugin game, Player player, Journal journal) {
        int settlement = Lagoon.here(player.getX())
                ? Lagoon.number(player.getX())
                : game.homes().plot(player.getUniqueId()).map(Plot::settlement).orElse(0);
        return new PlotsWindow(game, player, journal, settlement, 0);
    }

    PlotsWindow(LowiskoPlugin game, Player player, Journal journal, int settlement, int page) {
        super(game, player, journal);
        this.settlement = settlement;
        this.plots = game.homes().free(settlement).stream()
                .sorted(Comparator.comparingInt(Plot::number))
                .toList();
        this.page = Math.clamp(page, 0, last());
        this.friends = game.homes().friends(player);
    }

    private int last() {
        return Math.max(0, (plots.size() - 1) / SHOWN);
    }

    @Override
    String name() {
        return "Wolne działki";
    }

    @Override
    String under() {
        return plots.isEmpty()
                ? "Ta osada jest już pełna"
                : "Czeka ich tu " + plots.size() + WindowArt.page(page, last());
    }

    @Override
    Window back() {
        return new VisitWindow(game, player, journal, 0);
    }

    @Override
    void paint(WindowArt art) {
        for (int i = 0; i < SHOWN; i++) {
            boolean there = page * SHOWN + i < plots.size();
            int top = 35 + i / WIDE * 18;
            double left = 7.25 + i % WIDE * 18;
            art.picture(there ? "karta_niezwykla" : "pusta", top, left);
            if (there) {
                String number = "" + plots.get(page * SHOWN + i).label();
                art.middle(WindowArt.Size.M, top + 4, left + 8.75, number, WindowArt.WHITE);
            }
        }
        PlotMap.paint(
                art,
                settlement,
                -1,
                plot -> PlotMap.look(game.homes().on(plot).map(host -> host.id), player.getUniqueId(), friends));
        art.turns(43, page > 0, page < last());
        art.picture("notatka", 128, 7);
        art.text(WindowArt.Size.M, 133, 13, "Kliknij numer działki", WindowArt.GOLD);
        art.text(WindowArt.Size.S, 146, 13, "Od razu staniesz przed nią.", WindowArt.WHITE);
        art.text(WindowArt.Size.S, 156, 13, "Podoba się? Kliknij tabliczkę.", WindowArt.WHITE);
        PlotMap.Look.FREE.explain(art, 13);
        art.text(WindowArt.Size.S, 176, 23, "wolna", WindowArt.SOFT);
        PlotMap.Look.TAKEN.explain(art, 49);
        art.text(WindowArt.Size.S, 176, 59, "zajęta", WindowArt.SOFT);
        PlotMap.Look.FRIEND.explain(art, 86);
        art.text(WindowArt.Size.S, 176, 96, "znajomy", WindowArt.SOFT);
        PlotMap.Look.OWN.explain(art, 133);
        art.text(WindowArt.Size.S, 176, 143, "Ty", WindowArt.SOFT);
    }

    @Override
    void fill() {
        for (int i = 0; i < SHOWN && page * SHOWN + i < plots.size(); i++) {
            Plot plot = plots.get(page * SHOWN + i);
            put(FIRST + i / WIDE * 9 + i % WIDE, sign(plot), () -> game.homes().view(player, plot));
        }
        turn(47, "Wcześniejsze", page - 1, page > 0);
        turn(48, "Dalsze", page + 1, page < last());
    }

    private void turn(int slot, String name, int to, boolean there) {
        put(
                slot,
                icon("gui/blank", Material.ARROW, "<#8fe9ff><b>" + name),
                there
                        ? () -> {
                            sound(Sound.UI_BUTTON_CLICK, 1.2f);
                            new PlotsWindow(game, player, journal, settlement, to).open();
                        }
                        : null);
    }

    /** Its number is in the picture of the window. */
    private ItemStack sign(Plot plot) {
        List<Component> lore = new ArrayList<>();
        for (Plot other : PlotWindow.neighbours(plot)) {
            game.homes()
                    .on(other)
                    .ifPresent(host ->
                            lore.add(Texts.item("<gray>Obok: <white><nick>", Placeholder.unparsed("nick", host.name))));
        }
        lore.add(Texts.item("<gray>" + PlotWindow.boat(plot)));
        lore.add(Texts.item("<gray>" + PlotWindow.market(plot)));
        lore.add(Texts.item("<#6beb6b>Kliknij, żeby tam stanąć"));
        return thing("gui/blank", Material.OAK_SIGN, Texts.item("<#6beb6b><b>Działka nr " + plot.label()), lore);
    }
}
