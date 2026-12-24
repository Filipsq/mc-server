package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import java.util.List;
import java.util.Set;
import org.bukkit.Material;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.SquadArt.Canvas;
import pl.mchosting.server.legendy.SquadArt.Sheet;
import pl.mchosting.server.legendy.SynergyView.Bond;

/** All nine bonuses of a team: which work now and which the player has the companions for. A click shows such a team. */
final class BonusScreen extends SquadScreen {
    /** The first slot of every tile, in the order of {@link Bond#ALL}. */
    private static final int[] SLOTS = {9, 12, 15, 18, 21, 24, 36, 39, 42};

    /** The bonuses that work now, and those of all companions the player has. */
    private Set<Bond> active, reach;

    BonusScreen(Menus menus, Member member, Way out) {
        super(menus, member, out);
    }

    @Override
    String name() {
        return "Bonusy drużyny";
    }

    @Override
    int window() {
        return SquadArt.BONUSES;
    }

    @Override
    void read() {
        active = SynergyView.active(roster.team);
        reach = SynergyView.active(CompanionBook.owned(roster, null));
    }

    @Override
    void draw(Canvas canvas) {
        for (Bond bond : Bond.ALL) {
            // What is out of reach is painted on the window.
            if (!reach.contains(bond)) continue;
            int slot = SLOTS[bond.number()], row = slot / 9;
            canvas.tile(row == 4 ? 2 : row - 1, slot % 9 / 3)
                    .draw(Sheet.BOND, bond.number() + (active.contains(bond) ? Bond.ALL.size() : 0));
        }
    }

    @Override
    void fill() {
        for (Bond bond : Bond.ALL) {
            int slot = SLOTS[bond.number()];
            boolean works = active.contains(bond), possible = reach.contains(bond);
            List<Integer> team = possible ? roster.best(bond) : List.of();
            Builder b = item(possible ? Material.NETHER_STAR : Material.GRAY_DYE)
                    .name((works ? SUCCESS + "✓ " : possible ? GOLD : MUTED) + "Bonus " + CompanionItems.title(bond))
                    .line(CompanionItems.needs(bond));
            if (possible)
                b.line("Daje: " + CompanionItems.effect(roster, team, bond))
                        .action("LPM", works ? "pokaż najlepszy skład z nim" : "pokaż skład, który go ma");
            else b.line(WARNING + "○ " + missing(bond));
            area(rect(slot, slot + 2), b.hidden(player).build(), possible ? () -> plan(bond) : null);
        }
        doors();
    }

    private String missing(Bond bond) {
        if (bond.pair() == null)
            return "Masz takich " + CompanionBook.owned(roster, bond.element()).size() + ", potrzeba 3.";
        boolean first = CompanionBook.owned(roster, bond.pair().a).isEmpty(),
                second = CompanionBook.owned(roster, bond.pair().b).isEmpty();
        return "Brakuje Ci kompana z żywiołem "
                + (first && second
                        ? bond.pair().a.label + " i " + bond.pair().b.label
                        : first ? bond.pair().a.label : bond.pair().b.label)
                + ".";
    }

    private void plan(Bond bond) {
        ping();
        new PlanScreen(menus, member, here(), bond).open();
    }
}
