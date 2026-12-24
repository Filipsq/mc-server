package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.MenuArt.Align;
import pl.mchosting.server.legendy.SquadArt.Canvas;
import pl.mchosting.server.legendy.SquadArt.Digits;
import pl.mchosting.server.legendy.SquadArt.Place;
import pl.mchosting.server.legendy.SquadArt.Sheet;
import pl.mchosting.server.legendy.SynergyView.Bond;

/**
 * Base of the windows of the player's companions (Fiq 2026-12-24: "zaprojektować od nowa"): the team, one companion, the
 * collection and what they lead to. The rules they share: a left click on a companion of the player opens its card, a
 * right one puts it on the team or takes it off, also on the hotbar under the window; the door goes one step back; a
 * change of the team ends in the window of the team.
 */
abstract class SquadScreen extends MenuScreen {
    /** Where the door leads and what it is called there. */
    record Way(String where, Runnable open) {}

    final Roster roster;
    final Squad squad;
    final Way out;

    SquadScreen(Menus menus, Member member, Way out) {
        super(menus, member);
        this.roster = member.roster;
        this.squad = menus.squad;
        this.out = out;
    }

    /** What the window is called: for players without the resource pack, and at the doors that lead back to it. */
    abstract String name();

    /** One of the windows of {@link SquadArt}. */
    abstract int window();

    /** Looks up what the window is about to show; the first thing whenever it opens. */
    void read() {}

    /** Draws names, numbers and lit buttons over the window. */
    abstract void draw(Canvas canvas);

    @Override
    final Component title() {
        read();
        Canvas canvas = new Canvas(window());
        draw(canvas);
        return canvas.build(player, name());
    }

    /** The way back to this window, as it was left. */
    final Way here() {
        return new Way(name(), this::open);
    }

    /** The door and the cross. */
    final void doors() {
        back(out.where(), out.open());
        close();
    }

    // ------------------------------------------------------------------------------------------ clicks

    /** The hotbar: slots 1..3 hold the team in its order (Member.helpers). */
    @Override
    final void below(Click click) {
        int place = click.slot() - 1;
        if (place >= 0 && place < Roster.TEAM_MAX && place < roster.team.size()) own(roster.team.get(place), click);
    }

    /** A click on a companion of the player: left for its card, right to put it on the team or take it off. */
    void own(int hero, Click click) {
        if (!click.right()) card(hero);
        else if (!roster.team.contains(hero)) join(hero);
        else if (squad.remove(member, hero)) changed();
    }

    /** The lines that say so. */
    final Builder clicks(Builder b, int hero) {
        b.action("LPM", "otwórz kartę");
        if (roster.team.contains(hero)) return b.action("PPM", "zdejmij z drużyny");
        return b.action("PPM", roster.team.size() < Roster.TEAM_MAX ? "weź do drużyny" : "weź do drużyny za kogoś");
    }

    void card(int hero) {
        ping();
        new CompanionCard(menus, member, here(), hero).open();
    }

    /** A companion comes onto the team: at once when there is a free place, else the player says for whom. */
    final void join(int hero) {
        if (roster.team.size() < Roster.TEAM_MAX) {
            if (squad.add(member, hero)) changed();
            return;
        }
        ping();
        new WhomScreen(menus, member, here(), hero).open();
    }

    /** The team is another one now. A window that was about the old one shows the new one. */
    void changed() {
        team();
    }

    final void team() {
        new TeamScreen(menus, member).open();
    }

    final void turned() {
        player.playSound(player, Sound.ITEM_BOOK_PAGE_TURN, .7f, 1);
        open();
    }

    // ------------------------------------------------------------------------------------------ cards

    /** The slots of the picture of card {@code column} (0..2) and those of its button. */
    static int[] figure(int column) {
        return rect(3 * column, 3 * column + 20);
    }

    static int[] button(int column) {
        return rect(27 + 3 * column, 29 + 3 * column);
    }

    /** A companion on a card: its light, elements and name. */
    static void companion(Canvas card, int hero) {
        List<Affinity> elements = Affinity.all(hero);
        card.draw(Sheet.PODIUM, elements.getFirst().ordinal());
        for (int k = 0; k < elements.size(); k++)
            card.lower(k).draw(Sheet.CARD_SIGN, elements.get(k).ordinal());
        card.draw(Sheet.CARD_NAME, SquadArt.nameRow(hero), SquadArt.rank(hero))
                .draw(Sheet.CARD_TITLE, SquadArt.titleRow(hero), SquadArt.SECOND);
    }

    /** A companion of the player on a card, with its upgrade and strength. */
    final Canvas owned(Canvas card, int hero) {
        companion(card, hero);
        return card.draw(Sheet.LEVEL, roster.stars[hero])
                .labelled(
                        Sheet.CARD_WORD,
                        11,
                        SquadArt.LABEL,
                        Digits.CARD,
                        String.valueOf(roster.power(hero)),
                        SquadArt.GOLD);
    }

    /** The whole card of a free place. */
    static Canvas empty(Canvas card, Place kind) {
        return card.draw(Sheet.EMPTY_TOP, kind).draw(Sheet.EMPTY_LOW, kind);
    }

    /** The green frame of a card. */
    static void framed(Canvas card) {
        card.draw(Sheet.FRAME_TOP, 0).draw(Sheet.FRAME_LOW, 0);
    }

    /** Puts a companion on a card: the portrait stands in the middle of the second row. */
    final void stand(int column, int hero, int stars, Builder item, Consumer<Click> action) {
        if (player.hasResourcePack()) item.model(CompanionItems.portrait("big", hero, stars));
        largeArea(figure(column), 3 * column + 10, item, action);
    }

    // ------------------------------------------------------------------------------------------ tiles

    /** The slots of the tile in row {@code row} of the window. */
    static int[] tile(int row, int column) {
        int first = 9 * row + 3 * column;
        return rect(first, first + 2);
    }

    /** The tile of a companion of the player: its name, its elements and its strength. */
    final Canvas tile(Canvas tile, int hero, boolean power) {
        tile.draw(Sheet.PLATE, roster.team.contains(hero) ? 1 : 0)
                .draw(Sheet.TILE_NAME, SquadArt.nameRow(hero), SquadArt.rank(hero));
        List<Affinity> elements = Affinity.all(hero);
        // Three of them stand closer together, so that the number behind them has room.
        int step = elements.size() > 2 ? 5 : 6;
        for (int k = 0; k < elements.size(); k++)
            tile.right(k * step).draw(Sheet.TILE_SIGN, elements.get(k).ordinal());
        if (!power) return tile;
        int x = 21 + (elements.size() + 1) * step;
        return tile.number(Digits.TILE, String.valueOf(roster.power(hero)), x, Align.LEFT, SquadArt.GOLD);
    }

    /** "3 / 12" between the arrows. */
    static void pages(Canvas canvas, int page, int pages) {
        canvas.number(Digits.PAGE, page + 1 + " / " + pages, 61, Align.CENTER, SquadArt.PALE);
    }

    /** The two arrows; pale where there is no further page. */
    final void pages(int page, int pages, IntConsumer turn) {
        arrow(46, "previous", "Poprzednia strona", page > 0 ? () -> turn.accept(page - 1) : null);
        arrow(49, "next", "Następna strona", page + 1 < pages ? () -> turn.accept(page + 1) : null);
    }

    private void arrow(int slot, String icon, String name, Runnable action) {
        if (action == null && !player.hasResourcePack()) return;
        put(
                slot,
                item(action != null ? Material.ARROW : Material.GRAY_DYE)
                        .name((action != null ? TURQUOISE : MUTED) + name)
                        .model(player, "common", action != null ? icon : icon + "_off")
                        .build(),
                action);
    }

    // ------------------------------------------------------------------------------------------ the title bar

    /** "Siła" and how strong the team is, at the end of the title bar. */
    static void strength(Canvas canvas, int strength) {
        String value = String.valueOf(strength);
        canvas.number(Digits.TITLE, value, SquadArt.TITLE_END, Align.RIGHT, SquadArt.GOLD)
                .right(SquadArt.TITLE_END - Digits.TITLE.width(value) - 14)
                .draw(Sheet.TITLE_WORD, 0, SquadArt.TITLE_LABEL);
    }

    /** How strong the team is and would be, beside a title that ends at {@code from}. */
    static void strength(Canvas canvas, int now, int then, int from) {
        if (now == then) {
            strength(canvas, now);
            return;
        }
        String before = String.valueOf(now), after = String.valueOf(then);
        TextColor color = SquadArt.sign(then - now);
        int arrow = SquadArt.TITLE_END - Digits.TITLE.width(after) - 9;
        canvas.number(Digits.TITLE, after, SquadArt.TITLE_END, Align.RIGHT, color)
                .number(Digits.TITLE, before, arrow - 3, Align.RIGHT, color)
                .right(arrow)
                .draw(Sheet.TITLE_ARROW, 0, color);
        // The word only where the numbers leave room for it.
        int start = arrow - 3 - Digits.TITLE.width(before) - 14;
        if (start > from + 3) canvas.right(start).draw(Sheet.TITLE_WORD, 0, SquadArt.TITLE_LABEL);
    }

    // ------------------------------------------------------------------------------------------ bonuses

    static final int[] STRIP = rect(36, 44);

    /** The strip with the bonuses of a team and what they are worth; false when it has none. */
    final boolean bonuses(Canvas canvas, List<Integer> team) {
        List<Bond> bonds = List.copyOf(SynergyView.active(team));
        if (bonds.isEmpty()) return false;
        strip(canvas, rows(bonds, team, 0), worth(bonds, team));
        return true;
    }

    /** The strip with what another team changes in the bonuses, or with those it keeps. */
    final void change(Canvas canvas, List<Integer> next) {
        SynergyView.Change change = SynergyView.change(roster.team, next);
        if (change.none()) {
            if (!bonuses(canvas, next)) canvas.strip(SquadArt.Strip.STILL_NO_BONUS);
            return;
        }
        List<Integer> rows = rows(change.gained(), next, SquadArt.Strip.NEW),
                lost = rows(change.lost(), roster.team, SquadArt.Strip.LOST);
        // There is room for two: with a new and a lost one both are seen, whatever else there is.
        rows.addAll(Math.min(1, rows.size()), lost);
        strip(canvas, rows, worth(change.gained(), next) - worth(change.lost(), roster.team));
    }

    private int worth(List<Bond> bonds, List<Integer> team) {
        return bonds.stream().mapToInt(bond -> roster.worth(team, bond)).sum();
    }

    /** The pictures of the bonuses, the one that is worth the most first. */
    private List<Integer> rows(List<Bond> bonds, List<Integer> team, int first) {
        return bonds.stream()
                .sorted(Comparator.comparingInt((Bond bond) -> -roster.worth(team, bond)))
                .map(bond -> first + bond.number())
                .collect(Collectors.toCollection(ArrayList::new));
    }

    /** One bonus in words, or two of several side by side; at the end what all of them are worth. */
    private static void strip(Canvas canvas, List<Integer> rows, int worth) {
        if (rows.size() == 1) canvas.draw(Sheet.STRIP, rows.getFirst());
        else canvas.draw(Sheet.CHIP, rows.getFirst()).right(66).draw(Sheet.CHIP, rows.get(1));
        canvas.number(Digits.STRIP, SquadArt.signed(worth), SquadArt.STRIP_END, Align.RIGHT, SquadArt.sign(worth));
    }

    /** The words of the strip about another team. */
    final void change(List<Integer> next) {
        Builder b = item(Material.NETHER_STAR).name(GOLD + "Bonusy po zmianie");
        for (Bond bond : SynergyView.change(roster.team, next).lost())
            b.line(ERROR + "✗ Stracisz bonus " + CompanionItems.title(bond) + " −" + roster.worth(roster.team, bond));
        CompanionItems.bonuses(b, roster, next);
        if (SynergyView.active(next).isEmpty()) b.line("Ta drużyna nie ma bonusu, liczy się sama siła.");
        area(STRIP, b.hidden(player).build(), (Runnable) null);
    }

    // ------------------------------------------------------------------------------------------ the last row

    /** The large button in the middle of the last row. */
    static final int[] WIDE = rect(46, 52);

    final void wide(Material material, String name, String line, Runnable action) {
        Builder b = item(material).name(name);
        if (line != null) b.line(line);
        if (action != null) b.action("Kliknij", "potwierdź");
        area(WIDE, b.hidden(player).build(), action);
    }
}
