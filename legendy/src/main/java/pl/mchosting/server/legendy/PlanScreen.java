package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import java.util.List;
import org.bukkit.Material;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.SquadArt.Button;
import pl.mchosting.server.legendy.SquadArt.Canvas;
import pl.mchosting.server.legendy.SquadArt.Place;
import pl.mchosting.server.legendy.SquadArt.Sheet;
import pl.mchosting.server.legendy.SquadArt.Title;
import pl.mchosting.server.legendy.SquadArt.Wide;
import pl.mchosting.server.legendy.SynergyView.Bond;

/** The strongest team the player can have, or the strongest with a bonus, beside the one of now. */
final class PlanScreen extends SquadScreen {
    /** Where the longer of the two painted titles ends. */
    private static final int TITLE = 103;

    /** The bonus the team has to have, or null. */
    private final Bond with;

    private List<Integer> next;

    PlanScreen(Menus menus, Member member, Way out, Bond with) {
        super(menus, member, out);
        this.with = with;
    }

    @Override
    String name() {
        return with == null ? "Najlepszy skład" : "Skład z bonusem";
    }

    @Override
    int window() {
        return SquadArt.THREE;
    }

    @Override
    void read() {
        next = roster.best(with);
    }

    @Override
    void draw(Canvas canvas) {
        canvas.draw(Sheet.TITLE, with == null ? Title.BEST : Title.WITH_BONUS);
        strength(canvas, roster.strength(roster.team), roster.strength(next), TITLE);
        for (int column = 0; column < Roster.TEAM_MAX; column++) {
            Canvas card = canvas.card(column);
            if (column >= next.size()) {
                empty(card, Place.EGG);
                continue;
            }
            int hero = next.get(column);
            boolean stays = roster.team.contains(hero);
            if (!stays) framed(card);
            owned(card, hero).draw(Sheet.CARD_BUTTON, stays ? Button.STAYS : Button.NEW);
        }
        change(canvas, next);
        canvas.draw(Sheet.WIDE, !same() ? Wide.SET : with == null ? Wide.BEST : Wide.SAME);
    }

    private boolean same() {
        return next.equals(roster.team);
    }

    @Override
    void fill() {
        for (int column = 0; column < next.size(); column++) {
            int hero = next.get(column);
            stand(
                    column,
                    hero,
                    roster.stars[hero],
                    CompanionItems.owned(roster, hero)
                            .line(
                                    roster.team.contains(hero)
                                            ? MUTED + "Zostaje w drużynie"
                                            : SUCCESS + "Nowy w drużynie")
                            .action("LPM", "otwórz kartę"),
                    click -> card(hero));
        }
        change(next);
        if (same())
            wide(
                    Material.GRAY_DYE,
                    MUTED + (with == null ? "To już najlepszy skład" : "Ten skład już masz"),
                    null,
                    null);
        else
            wide(Material.LIME_DYE, SUCCESS + "Ustaw ten skład", null, () -> {
                if (squad.assign(member, next)) team();
            });
        doors();
    }
}
