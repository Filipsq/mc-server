package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import org.bukkit.Material;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.MenuArt.Align;
import pl.mchosting.server.legendy.SquadArt.Button;
import pl.mchosting.server.legendy.SquadArt.Canvas;
import pl.mchosting.server.legendy.SquadArt.Digits;
import pl.mchosting.server.legendy.SquadArt.Sheet;
import pl.mchosting.server.legendy.SquadArt.Strip;
import pl.mchosting.server.legendy.SquadArt.Title;

/** The team is full: for whom does the new companion come? Every card says what the change does to the strength. */
final class WhomScreen extends SquadScreen {
    private final int comes;

    WhomScreen(Menus menus, Member member, Way out, int comes) {
        super(menus, member, out);
        this.comes = comes;
    }

    @Override
    String name() {
        return "Za kogo?";
    }

    @Override
    int window() {
        return SquadArt.THREE;
    }

    @Override
    void draw(Canvas canvas) {
        canvas.draw(Sheet.TITLE, Title.WHOM);
        strength(canvas, roster.strength(roster.team));
        for (int column = 0; column < roster.team.size(); column++) {
            int hero = roster.team.get(column), gain = roster.gain(comes, hero);
            owned(canvas.card(column), hero)
                    .draw(Sheet.CARD_BUTTON, Button.SWAP)
                    .number(Digits.BUTTON, SquadArt.signed(gain), 55, Align.RIGHT, SquadArt.sign(gain));
        }
        canvas.strip(Strip.COMING).right(18).lower(1).draw(Sheet.FULL_NAME, comes, SquadArt.rank(comes));
    }

    @Override
    void fill() {
        for (int column = 0; column < roster.team.size(); column++) {
            int hero = roster.team.get(column), gain = roster.gain(comes, hero);
            stand(
                    column,
                    hero,
                    roster.stars[hero],
                    CompanionItems.owned(roster, hero)
                            .action("LPM", "zamień z nim")
                            .action("PPM", "otwórz kartę"),
                    click -> own(hero, click));
            area(
                    button(column),
                    item(Material.LIME_DYE)
                            .name(TURQUOISE + "Zamień")
                            .line("Drużyna: " + (gain < 0 ? ERROR : SUCCESS) + SquadArt.signed(gain) + MUTED + " siły")
                            .action("LPM", "porównaj")
                            .hidden(player)
                            .build(),
                    () -> swap(hero));
        }
        largeArea(
                STRIP,
                STRIP[0],
                CompanionItems.owned(roster, comes).action("LPM", "otwórz kartę"),
                click -> card(comes));
        doors();
    }

    private void swap(int leaves) {
        ping();
        new SwapScreen(menus, member, here(), leaves, comes).open();
    }

    /** Here a click on somebody of the team is the answer. */
    @Override
    void own(int hero, Click click) {
        if (click.right()) card(hero);
        else swap(hero);
    }
}
