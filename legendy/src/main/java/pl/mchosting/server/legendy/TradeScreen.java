package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.SquadArt.Button;
import pl.mchosting.server.legendy.SquadArt.Canvas;
import pl.mchosting.server.legendy.SquadArt.Place;
import pl.mchosting.server.legendy.SquadArt.Sheet;
import pl.mchosting.server.legendy.SquadArt.Strip;
import pl.mchosting.server.legendy.SquadArt.Title;
import pl.mchosting.server.legendy.SquadArt.Wide;

/**
 * Two players of a duo trade a copy each: what the player gives on the left, what they get on the right. The copies
 * change hands once both have said yes. It shows whatever the partner does at once ({@link Squad}).
 */
final class TradeScreen extends SquadScreen {
    /** The other player, or null when the duo is over. */
    private Member partner;

    private int given, taken;

    TradeScreen(Menus menus, Member member, Way out) {
        super(menus, member, out);
    }

    @Override
    String name() {
        return "Wymiana w duecie";
    }

    @Override
    int window() {
        return SquadArt.TWO;
    }

    @Override
    void read() {
        partner = squad.partner(member);
        given = member.offer;
        taken = partner == null ? -1 : partner.offer;
    }

    private boolean tradable() {
        return partner != null && Roster.tradable(given, taken);
    }

    private boolean spare() {
        return !CompanionBook.spare(roster, null).isEmpty();
    }

    @Override
    void draw(Canvas canvas) {
        canvas.draw(Sheet.TITLE, Title.TRADE).draw(Sheet.MIDDLE, 1);
        if (given < 0) empty(canvas.card(0), Place.COPY);
        else {
            companion(canvas.card(0), given);
            canvas.card(0).draw(Sheet.CARD_BUTTON, Button.GIVEN);
        }
        if (taken < 0) empty(canvas.card(2), Place.PARTNER);
        else {
            companion(canvas.card(2), taken);
            canvas.card(2).draw(Sheet.CARD_BUTTON, Button.TAKEN);
        }
        canvas.strip(state());
        canvas.draw(Sheet.WIDE, !tradable() ? Wide.AGREE_OFF : member.accepted ? Wide.DISAGREE : Wide.AGREE);
    }

    private Strip state() {
        if (given < 0) return spare() ? Strip.CHOOSE : Strip.NO_COPY;
        if (taken < 0) return Strip.PARTNER_CHOOSES;
        if (!Roster.fair(given, taken)) return Strip.UNFAIR;
        if (!tradable()) return Strip.CHOOSE;
        return member.accepted ? Strip.AGREED : partner.accepted ? Strip.PARTNER_AGREED : Strip.AGREE;
    }

    @Override
    void fill() {
        if (given < 0)
            area(
                    rect(0, 29),
                    item(spare() ? Material.LIME_STAINED_GLASS_PANE : Material.GRAY_STAINED_GLASS_PANE)
                            .name(TURQUOISE + "Twoja kopia")
                            .line("Oddajesz zapasową kopię. Kompan zostaje u Ciebie.")
                            .action("LPM", "wybierz, co dajesz")
                            .hidden(player)
                            .build(),
                    this::choose);
        else
            stand(
                    0,
                    given,
                    0,
                    about(given)
                            .line("Oddajesz jedną z " + roster.copies[given] + " zapasowych kopii.")
                            .action("LPM", "wybierz inną")
                            .action("PPM", "zabierz z wymiany"),
                    click -> {
                        if (click.right()) {
                            squad.withdraw(member);
                            open();
                        } else choose();
                    });
        if (taken >= 0)
            stand(
                    2,
                    taken,
                    0,
                    about(taken)
                            .line(
                                    roster.owns(taken)
                                            ? "Masz już tego kompana, dostaniesz jego kopię."
                                            : SUCCESS + "✦ Tego kompana jeszcze nie masz."),
                    null);
        else if (partner != null)
            area(
                    rect(6, 35),
                    item(Material.PLAYER_HEAD)
                            .name(TEXT + "<nick>", Placeholder.unparsed("nick", partner.player.getName()))
                            .line("Jeszcze nie wybrał, co daje.")
                            .hidden(player)
                            .build(),
                    (Runnable) null);
        if (!tradable()) wide(Material.GRAY_DYE, MUTED + "Zgadzam się", "Najpierw oboje wybierzcie kopię.", null);
        else if (member.accepted)
            wide(
                    Material.ORANGE_DYE,
                    WARNING + "Cofnij zgodę",
                    "Czekamy, aż zgodzi się też partner.",
                    () -> agree(false));
        else
            wide(
                    Material.LIME_DYE,
                    SUCCESS + "Zgadzam się",
                    partner.accepted
                            ? "Partner już się zgodził. Wymienicie się od razu."
                            : "Wymiana ruszy, gdy zgodzi się też partner.",
                    () -> agree(true));
        doors();
    }

    private static Builder about(int hero) {
        return item(Material.AMETHYST_SHARD)
                .name(CompanionItems.name(hero))
                .line(CompanionItems.element(hero) + MUTED + " • " + CompanionItems.rank(hero))
                .skills(hero)
                .model(CompanionItems.portrait("big", hero, 0));
    }

    private void choose() {
        if (!spare()) {
            deny(WARNING + "Nie masz zapasowej kopii. Dostaniesz ją, gdy wykluje się ktoś, kogo już masz.");
            return;
        }
        ping();
        CollectionScreen.copy(menus, member, here()).open();
    }

    private void agree(boolean yes) {
        ping();
        squad.agree(member, yes);
        open();
    }
}
