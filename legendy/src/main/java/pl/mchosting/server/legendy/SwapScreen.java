package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import java.util.List;
import org.bukkit.Material;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.MenuArt.Align;
import pl.mchosting.server.legendy.SquadArt.Button;
import pl.mchosting.server.legendy.SquadArt.Canvas;
import pl.mchosting.server.legendy.SquadArt.Digits;
import pl.mchosting.server.legendy.SquadArt.Sheet;
import pl.mchosting.server.legendy.SquadArt.Title;
import pl.mchosting.server.legendy.SquadArt.Wide;

/** Who leaves the team, who comes, and what that changes. Nothing happens before the click on "Zamień". */
final class SwapScreen extends SquadScreen {
    /** Where the painted title ends. */
    private static final int TITLE = 67;

    private final int leaves, comes;
    private List<Integer> next;

    SwapScreen(Menus menus, Member member, Way out, int leaves, int comes) {
        super(menus, member, out);
        this.leaves = leaves;
        this.comes = comes;
    }

    @Override
    String name() {
        return "Zamiana";
    }

    @Override
    int window() {
        return SquadArt.TWO;
    }

    @Override
    void read() {
        next = SynergyView.after(roster.team, comes, leaves);
    }

    @Override
    void draw(Canvas canvas) {
        int now = roster.strength(roster.team), then = roster.strength(next);
        canvas.draw(Sheet.TITLE, Title.SWAP);
        strength(canvas, now, then, TITLE);
        owned(canvas.card(0), leaves).draw(Sheet.CARD_BUTTON, Button.LEAVES);
        framed(canvas.card(2));
        owned(canvas.card(2), comes).draw(Sheet.CARD_BUTTON, Button.COMES);
        canvas.draw(Sheet.MIDDLE, 0)
                .number(
                        Digits.CHANGE,
                        SquadArt.signed(then - now),
                        SquadArt.WINDOW_MIDDLE,
                        Align.CENTER,
                        SquadArt.sign(then - now))
                .draw(Sheet.CHANGE_WORD, 0);
        change(canvas, next);
        canvas.draw(Sheet.WIDE, Wide.SWAP);
    }

    @Override
    void fill() {
        side(0, leaves, MUTED + "Schodzi, zostaje w kolekcji");
        side(2, comes, SUCCESS + "Wchodzi do drużyny");
        change(next);
        wide(Material.LIME_DYE, SUCCESS + "Zamień", null, () -> {
            if (squad.replace(member, leaves, comes)) team();
        });
        doors();
    }

    private void side(int column, int hero, String what) {
        stand(
                column,
                hero,
                roster.stars[hero],
                CompanionItems.owned(roster, hero).line(what).action("LPM", "otwórz kartę"),
                click -> card(hero));
    }
}
