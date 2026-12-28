package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** The {@link Trophies} of a player and where they hang on the boat. */
final class TrophyWindow extends ShelfWindow<Trophy> {

    /** The skulls lie in a group of their own at the right end of the second row. */
    private static final int SKULLS = 2 * ROW - Island.values().length;

    private TrophyWindow(LowiskoPlugin game, Player player, Journal journal, Trophy chosen) {
        super(game, player, journal, Tab.TROFEA, chosen, journal.trophies.order, Mount.of(journal.boat));
    }

    static TrophyWindow of(LowiskoPlugin game, Player player, Journal journal) {
        return new TrophyWindow(
                game,
                player,
                journal,
                first(journal.trophies.order, Mount.of(journal.boat).size(), Trophy.SUM_OLBRZYM));
    }

    static TrophyWindow of(LowiskoPlugin game, Player player, Journal journal, Trophy chosen) {
        return new TrophyWindow(game, player, journal, chosen);
    }

    @Override
    ShelfWindow<Trophy> with(Trophy other) {
        return new TrophyWindow(game, player, journal, other);
    }

    @Override
    Trophy at(int place) {
        int giants = Giant.values().length;
        return place < giants
                ? Trophy.of(Giant.values()[place])
                : place >= SKULLS ? Trophy.of(Island.values()[place - SKULLS]) : null;
    }

    @Override
    boolean has(Trophy one) {
        return journal.trophies.grade(one).isPresent();
    }

    /** One the player does not have is shown as it would be at first. */
    private Grade grade(Trophy one) {
        return journal.trophies.grade(one).orElse(Grade.ZWYKLE);
    }

    @Override
    String label(Trophy one) {
        return one.label;
    }

    @Override
    int colour(Trophy one) {
        return grade(one).colour;
    }

    @Override
    String card(Trophy one) {
        return grade(one).id();
    }

    @Override
    List<Boon> boons(Trophy one) {
        return one.boons.stream()
                .map(boon -> new Boon(boon.stat(), boon.value(grade(one))))
                .toList();
    }

    @Override
    ItemStack picture(Trophy one, boolean big, String name, List<String> lore) {
        String look = has(one) ? big ? "duza_" : "mala_" : big ? "duzy_cien_" : "cien_";
        ItemStack item = icon("lowisko/" + look + "trofeum_" + one.id(), Material.BONE, name, lore);
        Vessel.colour(item, List.of(grade(one).rim, grade(one).board));
        return item;
    }

    @Override
    String title() {
        return "Twoje trofea: " + count(Trophy.values(), this::has) + " z " + Trophy.values().length;
    }

    @Override
    List<BoatWindow.Line> about() {
        if (!has(chosen)) {
            return List.of(
                    new BoatWindow.Line(chosen.source(), WindowArt.WHITE),
                    new BoatWindow.Line(chosen.waters(), WindowArt.SOFT));
        }
        int times = journal.trophies.times(chosen);
        Grade grade = grade(chosen);
        List<BoatWindow.Line> lines = new ArrayList<>();
        lines.add(new BoatWindow.Line(
                grade.label + " trofeum. " + (chosen.giant == null ? "Wyłowione: " : "Wygrane: ") + times,
                WindowArt.WHITE));
        Optional<Grade> next = grade.next();
        lines.add(
                next.isEmpty()
                        ? new BoatWindow.Line("Lepszego już nie ma!", WindowArt.GOLD)
                        : new BoatWindow.Line(
                                "Jeszcze " + (next.get().needs(chosen) - times) + ", a będzie "
                                        + next.get().label.toLowerCase(Texts.POLISH) + ": "
                                        + chosen.boons
                                                .getFirst()
                                                .stat()
                                                .shown(chosen.boons.getFirst().value(next.get())),
                                next.get().colour));
        return lines;
    }

    @Override
    List<String> lore(Trophy one) {
        List<String> lore = new ArrayList<>(does(one));
        if (has(one)) {
            lore.add("<gray>" + grade(one).label + ", " + (one.giant == null ? "wyłowione: " : "wygrane: ") + "<white>"
                    + journal.trophies.times(one));
        } else {
            lore.add("<#ffc93c>" + one.source());
        }
        return lore;
    }

    @Override
    String aboard() {
        return "Wisi";
    }

    @Override
    String take() {
        return "Powieś na łódce";
    }

    @Override
    String side() {
        return "Album";
    }

    @Override
    void onSide() {
        sound(Sound.ITEM_BOOK_PAGE_TURN, 1.1f);
        new GiantsWindow(game, player, journal).open();
    }
}
