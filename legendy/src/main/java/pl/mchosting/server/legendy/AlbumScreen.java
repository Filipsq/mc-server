package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import java.util.List;
import org.bukkit.Material;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.MenuArt.Align;
import pl.mchosting.server.legendy.SquadArt.Canvas;
import pl.mchosting.server.legendy.SquadArt.Digits;
import pl.mchosting.server.legendy.SquadArt.Sheet;
import pl.mchosting.server.legendy.SquadArt.Title;

/** All companions of the game, a page for every region: those the player has, and the egg the others hatch from. */
final class AlbumScreen extends SquadScreen {
    private static final int COLUMNS = Roster.TEAM_MAX;
    private static final int[] MINE = rect(50, 52);

    private int page;

    AlbumScreen(Menus menus, Member member, Way out) {
        super(menus, member, out);
    }

    @Override
    String name() {
        return "Album";
    }

    @Override
    int window() {
        return SquadArt.ALBUM;
    }

    @Override
    void draw(Canvas canvas) {
        List<Integer> heroes = CompanionBook.album(page);
        canvas.draw(Sheet.TITLE, Title.values().length + page)
                .number(
                        Digits.TITLE,
                        CompanionBook.found(roster, heroes) + " / " + heroes.size(),
                        SquadArt.TITLE_END,
                        Align.RIGHT,
                        SquadArt.GOLD)
                .draw(Sheet.GO, 1);
        for (int k = 0; k < heroes.size(); k++) {
            Canvas tile = canvas.tile(k / COLUMNS, k % COLUMNS);
            int hero = heroes.get(k);
            if (roster.owns(hero)) tile(tile, hero, true);
            else unknown(tile, hero);
        }
        pages(canvas, page, CompanionBook.ALBUM_PAGES);
    }

    private static void unknown(Canvas tile, int hero) {
        tile.draw(Sheet.PLATE, 2).draw(Sheet.TILE_NAME, SquadArt.nameRow(hero), SquadArt.UNKNOWN);
        CompanionBook.Source source = CompanionBook.source(hero);
        if (source == null) tile.draw(Sheet.TILE_WORD, 2, SquadArt.LABEL);
        else
            tile.draw(Sheet.TILE_WORD, 0, SquadArt.LABEL)
                    .number(Digits.TILE, String.valueOf(source.egg() + 1), 41, Align.LEFT, SquadArt.LABEL);
    }

    @Override
    void fill() {
        List<Integer> heroes = CompanionBook.album(page);
        for (int k = 0; k < heroes.size(); k++) {
            int[] slots = tile(k / COLUMNS, k % COLUMNS);
            int hero = heroes.get(k);
            if (roster.owns(hero))
                largeArea(slots, slots[0], clicks(CompanionItems.owned(roster, hero), hero), click -> own(hero, click));
            else large(slots, slots[0], CompanionItems.unknown(hero).action("LPM", "pokaż to jajko"), () -> egg(hero));
        }
        pages(page, CompanionBook.ALBUM_PAGES, to -> {
            page = to;
            turned();
        });
        area(
                MINE,
                item(Material.AMETHYST_SHARD)
                        .name(GOLD + "Moi")
                        .line("Tylko kompani, których masz.")
                        .action("LPM", "otwórz")
                        .hidden(player)
                        .build(),
                () -> {
                    ping();
                    CollectionScreen.all(menus, member, new Way("Twoja drużyna", this::team))
                            .open();
                });
        doors();
    }

    private void egg(int hero) {
        CompanionBook.Source source = CompanionBook.source(hero);
        if (source == null) menus.rainbow(member);
        else menus.egg(member, source.egg(), false);
    }

    @Override
    void changed() {
        open();
    }
}
