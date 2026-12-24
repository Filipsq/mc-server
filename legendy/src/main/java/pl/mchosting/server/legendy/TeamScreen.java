package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import java.util.List;
import org.bukkit.Material;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.SquadArt.Button;
import pl.mchosting.server.legendy.SquadArt.Canvas;
import pl.mchosting.server.legendy.SquadArt.Place;
import pl.mchosting.server.legendy.SquadArt.Sheet;
import pl.mchosting.server.legendy.SquadArt.Strip;

/**
 * The team of the player, the first window of the companions: three cards with a button each, the bonus of the team in
 * words, and below them the collection, the strongest team and the settings.
 */
final class TeamScreen extends SquadScreen {
    private static final int[] COLLECTION = rect(46, 48), BEST = rect(49, 51);
    private static final int SETTINGS = 52;

    /** Whether somebody waits in the collection. */
    private boolean others;
    /** The strongest team; the one of now when nobody makes it stronger. */
    private List<Integer> best;

    TeamScreen(Menus menus, Member member) {
        super(menus, member, new Way("menu Legend", () -> menus.home(member)));
    }

    @Override
    String name() {
        return "Twoja drużyna";
    }

    @Override
    int window() {
        return SquadArt.TEAM;
    }

    @Override
    void read() {
        others = CompanionBook.owned(roster, null).size() > roster.team.size();
        best = roster.best(null);
    }

    @Override
    void draw(Canvas canvas) {
        strength(canvas, roster.strength(roster.team));
        for (int column = 0; column < Roster.TEAM_MAX; column++) {
            Canvas card = canvas.card(column);
            if (column < roster.team.size())
                owned(card, roster.team.get(column))
                        .draw(Sheet.CARD_BUTTON, others ? Button.CHANGE : Button.CHANGE_OFF);
            else if (others) empty(card, Place.FREE).draw(Sheet.CARD_BUTTON, Button.ADD);
            else empty(card, Place.EGG);
        }
        if (!bonuses(canvas, roster.team)) canvas.strip(alone() ? Strip.FEW : Strip.NO_BONUS);
        if (best.equals(roster.team)) canvas.draw(Sheet.BEST_OFF, 0);
    }

    /** A new player: free places, and nobody to put there. */
    private boolean alone() {
        return !others && roster.team.size() < Roster.TEAM_MAX;
    }

    @Override
    void fill() {
        for (int column = 0; column < Roster.TEAM_MAX; column++) {
            if (column < roster.team.size()) card(column, roster.team.get(column));
            else free(column);
        }
        strip();
        area(
                COLLECTION,
                item(Material.BOOK)
                        .name(GOLD + "Kolekcja")
                        .line("Wszyscy Twoi kompani: " + TEXT
                                + CompanionBook.owned(roster, null).size() + MUTED + " z " + Roster.NAMES.length + ".")
                        .action("LPM", "otwórz")
                        .hidden(player)
                        .build(),
                () -> {
                    ping();
                    CollectionScreen.all(menus, member, here()).open();
                });
        best();
        put(
                SETTINGS,
                item(Material.COMPARATOR)
                        .name(GOLD + "Ustawienia kompanów")
                        .line("Rozmiar, przezroczystość, efekty i animacje.")
                        .action("LPM", "otwórz")
                        .hidden(player)
                        .build(),
                () -> menus.companionSettings(member, here()));
        doors();
    }

    private void card(int column, int hero) {
        stand(
                column,
                hero,
                roster.stars[hero],
                clicks(CompanionItems.owned(roster, hero), hero),
                click -> own(hero, click));
        Builder change = item(others ? Material.LIME_DYE : Material.GRAY_DYE);
        if (others)
            change.name(TURQUOISE + "Zmień")
                    .line("Wybierzesz, kto wejdzie za: " + CompanionItems.name(hero))
                    .action("LPM", "pokaż, kogo mogę wziąć");
        else change.name(MUTED + "Zmień").line("Nie masz jeszcze innego kompana. Nowi wykluwają się z jajek.");
        area(button(column), change.hidden(player).build(), others ? () -> pick(hero) : null);
    }

    private void pick(int instead) {
        ping();
        CollectionScreen.instead(menus, member, here(), instead).open();
    }

    private void free(int column) {
        int[] all = rect(3 * column, 3 * column + 29);
        if (others)
            area(
                    all,
                    item(Material.LIME_STAINED_GLASS_PANE)
                            .name(SUCCESS + "Wolne miejsce")
                            .line("W drużynie walczy trzech kompanów naraz.")
                            .action("LPM", "dodaj kompana")
                            .hidden(player)
                            .build(),
                    () -> pick(-1));
        else
            area(
                    all,
                    item(Material.TURTLE_EGG)
                            .name(TURQUOISE + "Wolne miejsce")
                            .line("Kompana na to miejsce wyklujesz z jajka.")
                            .action("LPM", "otwórz Wylęgarnię")
                            .hidden(player)
                            .build(),
                    () -> menus.hatchery(member));
    }

    private void strip() {
        if (alone()) {
            area(
                    STRIP,
                    item(Material.BOOK)
                            .name(TURQUOISE + "Trzech kompanów walczy razem z Tobą")
                            .line("Nowi wykluwają się z jajek. W albumie zobaczysz, kto w którym siedzi.")
                            .action("LPM", "otwórz album")
                            .hidden(player)
                            .build(),
                    () -> {
                        ping();
                        new AlbumScreen(menus, member, here()).open();
                    });
            return;
        }
        Builder b = item(Material.NETHER_STAR).name(GOLD + "Bonusy drużyny");
        if (SynergyView.active(roster.team).isEmpty())
            b.line("Teraz drużyna nie ma bonusu.")
                    .line("Dają go trzej kompani z jednym żywiołem albo dwaj z pasującymi do siebie.");
        else CompanionItems.bonuses(b, roster, roster.team);
        area(STRIP, b.action("LPM", "zobacz wszystkie bonusy").hidden(player).build(), () -> {
            ping();
            new BonusScreen(menus, member, here()).open();
        });
    }

    private void best() {
        if (best.equals(roster.team)) {
            area(
                    BEST,
                    item(Material.GRAY_DYE)
                            .name(MUTED + "To już najlepszy skład")
                            .line("Nikt z Twojej kolekcji nie zrobi z niego silniejszej drużyny.")
                            .hidden(player)
                            .build(),
                    (Runnable) null);
            return;
        }
        area(
                BEST,
                item(Material.GOLDEN_HELMET)
                        .name(GOLD + "Najlepszy skład")
                        .line("Ułożę najsilniejszą drużynę z Twoich kompanów.")
                        .line("Siła " + TEXT + roster.strength(roster.team) + MUTED + " → " + SUCCESS
                                + roster.strength(best))
                        .action("LPM", "zobacz, kogo proponuję")
                        .hidden(player)
                        .build(),
                () -> {
                    ping();
                    new PlanScreen(menus, member, here(), null).open();
                });
    }

    @Override
    void changed() {
        open();
    }
}
