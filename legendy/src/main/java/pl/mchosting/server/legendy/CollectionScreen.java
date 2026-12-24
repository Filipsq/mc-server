package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import java.util.List;
import org.bukkit.Material;
import pl.mchosting.server.legendy.CompanionBook.Choice;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.MenuArt.Align;
import pl.mchosting.server.legendy.SquadArt.Canvas;
import pl.mchosting.server.legendy.SquadArt.Digits;
import pl.mchosting.server.legendy.SquadArt.Sheet;
import pl.mchosting.server.legendy.SquadArt.Title;

/**
 * The companions the player has, twelve on a page, all or those of one element. The same window asks whom to take into
 * the team, with what every one of them changes in its strength, and which copy to give to the partner of a duo.
 */
final class CollectionScreen extends SquadScreen {
    private enum Purpose {
        LOOK,
        PICK,
        GIVE
    }

    private static final int COLUMNS = Roster.TEAM_MAX;
    private static final int[] ALL = rect(0, 2), ALBUM = rect(50, 52);
    private static final int FIRST_ELEMENT = 3;

    private final Purpose purpose;
    /** Whose place in the team it is about, or -1. */
    private final int instead;

    /** Only companions with this element, or null. */
    private Affinity element;

    private int page;
    private List<Choice> found;

    private CollectionScreen(Menus menus, Member member, Way out, Purpose purpose, int instead) {
        super(menus, member, out);
        this.purpose = purpose;
        this.instead = instead;
    }

    /** The whole collection, to look at. */
    static CollectionScreen all(Menus menus, Member member, Way out) {
        return new CollectionScreen(menus, member, out, Purpose.LOOK, -1);
    }

    /** Who comes into the team in place of a companion (-1: onto a free place). */
    static CollectionScreen instead(Menus menus, Member member, Way out, int hero) {
        return new CollectionScreen(menus, member, out, Purpose.PICK, hero);
    }

    /** Which copy the partner of a duo gets; {@code out} is the window of the trade. */
    static CollectionScreen copy(Menus menus, Member member, Way out) {
        return new CollectionScreen(menus, member, out, Purpose.GIVE, -1);
    }

    @Override
    String name() {
        return switch (purpose) {
            case LOOK -> "Kolekcja";
            case PICK -> "Kogo bierzesz?";
            case GIVE -> "Którą kopię dajesz?";
        };
    }

    @Override
    int window() {
        return SquadArt.COLLECTION;
    }

    @Override
    void read() {
        found = switch (purpose) {
            case LOOK -> plain(CompanionBook.mine(roster, element));
            case PICK -> CompanionBook.choices(roster, instead, element);
            case GIVE -> plain(CompanionBook.spare(roster, element));
        };
        page = Math.clamp(page, 0, pages() - 1);
    }

    private static List<Choice> plain(List<Integer> heroes) {
        return heroes.stream().map(hero -> new Choice(hero, 0)).toList();
    }

    private int pages() {
        return CompanionBook.pages(found.size(), CompanionBook.PAGE);
    }

    private List<Choice> shown() {
        return CompanionBook.page(found, page, CompanionBook.PAGE);
    }

    @Override
    void draw(Canvas canvas) {
        switch (purpose) {
            case LOOK -> {
                int all = CompanionBook.owned(roster, null).size();
                canvas.draw(Sheet.TITLE, Title.COLLECTION)
                        .number(
                                Digits.TITLE,
                                all + " / " + Roster.NAMES.length,
                                SquadArt.TITLE_END,
                                Align.RIGHT,
                                SquadArt.GOLD)
                        .draw(Sheet.GO, 0);
            }
            case PICK -> {
                canvas.draw(Sheet.TITLE, Title.WHO);
                // "zamiast: Lis"
                if (instead >= 0) {
                    canvas.right(107).draw(Sheet.TITLE_WORD, 1, SquadArt.TITLE_LABEL);
                    canvas.right(105).lower(5).draw(Sheet.TILE_NAME, SquadArt.nameRow(instead), SquadArt.rank(instead));
                }
            }
            case GIVE -> canvas.draw(Sheet.TITLE, Title.COPY);
        }
        if (element == null) canvas.draw(Sheet.TAB_ALL, 0);
        else canvas.right(18 * element.ordinal()).draw(Sheet.TAB, element.ordinal());
        List<Choice> shown = shown();
        for (int k = 0; k < shown.size(); k++) draw(canvas.tile(1 + k / COLUMNS, k % COLUMNS), shown.get(k));
        if (shown.isEmpty()) canvas.draw(Sheet.NOBODY, 0);
        pages(canvas, page, pages());
    }

    private void draw(Canvas tile, Choice choice) {
        int hero = choice.hero();
        switch (purpose) {
            case LOOK -> tile(tile, hero, true);
            // Beside the signs of several elements there is no room for two numbers; what it changes says more.
            case PICK ->
                tile(tile, hero, Affinity.all(hero).size() == 1)
                        .number(
                                Digits.TILE_CHANGE,
                                SquadArt.signed(choice.gain()),
                                58,
                                Align.RIGHT,
                                SquadArt.sign(choice.gain()));
            case GIVE ->
                tile.draw(Sheet.PLATE, 0)
                        .draw(Sheet.TILE_NAME, SquadArt.nameRow(hero), SquadArt.rank(hero))
                        .draw(Sheet.TILE_WORD, 1, SquadArt.LABEL)
                        .number(Digits.TILE, String.valueOf(roster.copies[hero]), 43, Align.LEFT, SquadArt.GOLD);
        }
    }

    @Override
    void fill() {
        tab(ALL, null, item(Material.AMETHYST_SHARD).name(GOLD + "Wszyscy").line("Kompani z każdym żywiołem."));
        for (Affinity e : Affinity.values())
            tab(
                    new int[] {FIRST_ELEMENT + e.ordinal()},
                    e,
                    item(Material.NETHER_STAR).name(CompanionItems.element(e)).line("Tylko kompani z tym żywiołem."));
        List<Choice> shown = shown();
        for (int k = 0; k < shown.size(); k++) {
            int hero = shown.get(k).hero();
            int[] slots = tile(1 + k / COLUMNS, k % COLUMNS);
            largeArea(slots, slots[0], about(shown.get(k)), click -> click(hero, click));
        }
        pages(page, pages(), to -> {
            page = to;
            turned();
        });
        if (purpose == Purpose.LOOK)
            area(
                    ALBUM,
                    item(Material.BOOK)
                            .name(GOLD + "Album")
                            .line("Wszyscy kompani gry i to, z którego jajka się wykluwają.")
                            .action("LPM", "otwórz")
                            .hidden(player)
                            .build(),
                    () -> {
                        ping();
                        new AlbumScreen(menus, member, here()).open();
                    });
        doors();
    }

    private void tab(int[] slots, Affinity only, Builder item) {
        if (only != element) item.action("LPM", "pokaż");
        area(slots, item.hidden(player).build(), () -> {
            element = only;
            page = 0;
            ping();
            open();
        });
    }

    private Builder about(Choice choice) {
        int hero = choice.hero();
        Builder b = CompanionItems.owned(roster, hero);
        return switch (purpose) {
            case LOOK -> clicks(b, hero);
            case PICK ->
                b.line(TEXT + "Drużyna: " + (choice.gain() < 0 ? ERROR : SUCCESS) + SquadArt.signed(choice.gain())
                                + TEXT + " siły")
                        .action("LPM", instead < 0 ? "weź do drużyny" : "porównaj i zamień")
                        .action("PPM", "otwórz kartę");
            case GIVE ->
                b.line(TEXT + "Kopie do oddania: " + roster.copies[hero])
                        .action("LPM", "daj kopię na wymianę")
                        .action("PPM", "otwórz kartę");
        };
    }

    private void click(int hero, Click click) {
        if (purpose == Purpose.LOOK) own(hero, click);
        else if (click.right()) card(hero);
        else if (purpose == Purpose.GIVE) {
            squad.offer(member, hero);
            out.open().run();
        } else if (instead < 0) {
            if (squad.add(member, hero)) team();
        } else {
            ping();
            new SwapScreen(menus, member, here(), instead, hero).open();
        }
    }

    @Override
    void changed() {
        if (purpose == Purpose.PICK) team();
        else open();
    }
}
