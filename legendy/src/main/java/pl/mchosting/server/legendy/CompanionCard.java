package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import java.util.List;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.MenuArt.Align;
import pl.mchosting.server.legendy.SquadArt.Canvas;
import pl.mchosting.server.legendy.SquadArt.Digits;
import pl.mchosting.server.legendy.SquadArt.Sheet;
import pl.mchosting.server.legendy.SquadArt.Wide;

/**
 * The card of one companion of the player: on the left its upgrade and what the next one costs, in the middle its
 * portrait and strength, on the right its element and the bonus that belongs to it. The strip says what it can do, the
 * large button puts it on the team or takes it off.
 */
final class CompanionCard extends SquadScreen {
    /** Steps of one turn of the portrait (resourcepack/legendy_portraits.py). */
    static final int SPIN = 12;
    /** The player's choice to keep portraits still, saved with their other settings (0: they turn). */
    private static final String STILL = "portrait_still";
    /** The slot in the middle of the window, where the portrait stands. */
    private static final int PORTRAIT = 13;

    /** What each upgrade adds besides strength ({@link Affinity#enhance}, {@link Affinity#cooldown}). */
    private static final String[] PREMIUM = {
        "",
        "+4 energii ultimate",
        "odnowienie krótsze o 1 s",
        "dodatkowy znak podwójnego trafienia",
        "+8 osłony (do 35)",
        "dodatkowe obrażenia równe sile"
    };

    private final int hero;
    /** The portrait, and how far it has turned. */
    private ItemStack portrait;

    private int turn;

    CompanionCard(Menus menus, Member member, Way out, int hero) {
        super(menus, member, out);
        this.hero = hero;
    }

    @Override
    String name() {
        return "Karta kompana";
    }

    @Override
    int window() {
        return SquadArt.CARD;
    }

    private boolean member() {
        return roster.team.contains(hero);
    }

    /** Whether the tutorial waits for this companion to join the team. */
    private boolean pointed() {
        return Tutorial.at(member, TutorialStep.TEAM) && hero == Tutorial.hero(member) && !member();
    }

    // ------------------------------------------------------------------------------------------ the picture

    @Override
    void draw(Canvas canvas) {
        canvas.draw(Sheet.FULL_NAME, hero, SquadArt.rank(hero)).draw(Sheet.RANK, Roster.rank(hero), SquadArt.PALE);
        upgrade(canvas);
        Canvas middle = canvas.card(1);
        List<Affinity> elements = Affinity.all(hero);
        middle.draw(Sheet.STAGE, elements.getFirst().ordinal())
                .draw(Sheet.PAUSE, still() ? 1 : 0)
                .labelled(
                        Sheet.POWER_WORD,
                        12,
                        SquadArt.LABEL,
                        Digits.POWER,
                        String.valueOf(roster.power(hero)),
                        SquadArt.GOLD)
                .draw(Sheet.RISES, roster.level(hero) - 1, SquadArt.SECOND);
        Canvas right = canvas.card(2);
        if (elements.size() == 1) right.draw(Sheet.ELEMENT, elements.getFirst().ordinal());
        else {
            // Two of them stand further apart than three.
            int[] heights = elements.size() == 2 ? new int[] {0, 3} : new int[] {1, 2, 4};
            for (int k = 0; k < heights.length; k++)
                right.lower(heights[k]).draw(Sheet.ELEMENT_LINE, elements.get(k).ordinal());
        }
        SynergyView.Trio trio = SynergyView.trio(roster, hero);
        int element = trio.element().ordinal();
        right.draw(Sheet.TRIO, element)
                .draw(
                        Sheet.COUNT,
                        4 * element + Math.min(SynergyView.TRIO, trio.members().size()));
        skills(canvas);
        canvas.draw(Sheet.WIDE, !member() ? Wide.TAKE : roster.team.size() > 1 ? Wide.DISMISS : Wide.ONLY);
        if (pointed()) TutorialArt.over(canvas.title(), TutorialArt.Spot.LIT_CARD, WIDE[0]);
    }

    private void upgrade(Canvas canvas) {
        int stars = roster.stars[hero];
        canvas.draw(Sheet.UPGRADE, stars);
        if (stars == Roster.MAX_STARS) {
            canvas.draw(Sheet.TOPMOST, 0);
            return;
        }
        boolean enough = roster.gems >= roster.price(hero);
        String price = String.valueOf(roster.price(hero));
        // The price and a crystal, together in the middle of the button.
        int end = SquadArt.CARD_MIDDLE + (Digits.PRICE.width(price) - 9) / 2;
        canvas.labelled(
                        Sheet.GROWS,
                        10,
                        SquadArt.LABEL,
                        Digits.GROWS,
                        SquadArt.signed(roster.upgraded(hero) - roster.power(hero)),
                        SquadArt.GAIN)
                .draw(Sheet.PRICE, enough ? 0 : 1)
                .number(Digits.PRICE, price, end, Align.RIGHT, enough ? NamedTextColor.WHITE : SquadArt.LOSS)
                .draw(Sheet.COPIES, Math.min(2, roster.copies[hero]))
                .right(end + 1)
                .draw(Sheet.CRYSTAL, 0);
    }

    /** What it can do: of most companions what their kind does and what their region adds. */
    private void skills(Canvas canvas) {
        int kinds = Roster.GROUP, regions = Atlas.REGIONS.length;
        if (hero < kinds) canvas.lower(2).draw(Sheet.SKILL, hero);
        else if (hero < Roster.ULTIMATE)
            canvas.draw(Sheet.SKILL, hero % kinds).lower(1).draw(Sheet.SKILL, kinds + hero / kinds - 1);
        else {
            int first = kinds + regions + hero - Roster.ULTIMATE;
            canvas.draw(Sheet.SKILL, first).lower(1).draw(Sheet.SKILL, first + Ultimate.COUNT);
        }
    }

    // ------------------------------------------------------------------------------------------ the slots

    @Override
    void fill() {
        upgrade();
        Builder about = CompanionItems.owned(roster, hero);
        if (player.hasResourcePack())
            about.action("LPM", still() ? "obracaj dalej" : "zatrzymaj obracanie")
                    .action("PPM", "obróć o kawałek")
                    .model(CompanionItems.portrait("spin", hero, roster.stars[hero]));
        portrait = about.build();
        largeArea(rect(3, 23), PORTRAIT, about, this::portrait);
        turn(0);
        area(
                rect(30, 32),
                item(Material.IRON_SWORD)
                        .name(GOLD + "Siła " + TEXT + roster.power(hero))
                        .line("Rośnie z poziomem i z ulepszeniami.")
                        .line("Poziomy zdobywa w lochach, gdy jest w Twojej drużynie.")
                        .hidden(player)
                        .build(),
                (Runnable) null);
        elements();
        area(
                STRIP,
                item(Material.BLAZE_POWDER)
                        .name(GOLD + Technique.of(hero).name())
                        .line(Technique.of(hero).description(roster.stars[hero]))
                        .skills(hero)
                        .line("Znów gotowe po " + Affinity.cooldown(roster, hero) / 4 + " s.")
                        .hidden(player)
                        .build(),
                (Runnable) null);
        button();
        doors();
    }

    private void upgrade() {
        int stars = roster.stars[hero];
        Builder about =
                item(Material.NETHER_STAR).name(GOLD + "Ulepszenie " + (stars + 1) + " z " + (Roster.MAX_STARS + 1));
        if (stars == Roster.MAX_STARS) {
            area(
                    rect(0, 29),
                    about.line("Wyżej się nie da, to najsilniejsza postać.")
                            .hidden(player)
                            .build(),
                    (Runnable) null);
            return;
        }
        about.line("Następne: siła " + TEXT + roster.power(hero) + MUTED + " → " + SUCCESS + roster.upgraded(hero))
                .line("i premia: " + TEXT + PREMIUM[stars + 1]);
        area(rect(0, 11), about.hidden(player).build(), (Runnable) null);
        int price = roster.price(hero), copies = roster.copies[hero];
        boolean enough = roster.gems >= price;
        Builder pay = item(enough ? Material.DIAMOND : Material.GRAY_DYE)
                .name((enough ? SUCCESS : MUTED) + "Ulepsz za " + price + " ◆")
                .line("Masz " + (enough ? TEXT : ERROR) + roster.gems + " ◆" + MUTED + ".");
        if (enough) pay.action("LPM", "ulepsz");
        else pay.line("Kryształy dostajesz za wygrane sale i bossów.");
        area(rect(18, 20), pay.hidden(player).build(), () -> {
            squad.evolve(member, hero);
            open();
        });
        Builder merge = item(copies >= 2 ? Material.LIME_DYE : Material.GRAY_DYE)
                .name((copies >= 2 ? SUCCESS : MUTED) + "Ulepsz za 2 kopie")
                .line("Masz: " + TEXT + copies + MUTED + ". Kopia to taki sam kompan, który wykluł się jeszcze raz.");
        if (copies >= 2) merge.action("LPM", "ulepsz");
        area(rect(27, 29), merge.hidden(player).build(), () -> {
            squad.merge(member, hero);
            open();
        });
    }

    private void elements() {
        SynergyView.Trio trio = SynergyView.trio(roster, hero);
        SynergyView.Combo combo = SynergyView.combo(roster, hero);
        Affinity element = trio.element();
        int power = roster.power(hero);
        area(
                rect(6, 35),
                item(Material.NETHER_STAR)
                        .name(CompanionItems.element(hero))
                        .line(TEXT + "Bonus " + element.trio + MUTED + ": trzech z żywiołem "
                                + CompanionItems.element(element) + MUTED + ", masz w drużynie "
                                + trio.members().size() + ".")
                        .line("Daje: " + SynergyView.trioEffect(element, power))
                        .blank()
                        .line(TEXT + "Bonus " + combo.pair().name + MUTED + ": razem z żywiołem "
                                + CompanionItems.element(combo.partner()) + MUTED + ".")
                        .line("Daje: " + SynergyView.pairEffect(combo.pair(), power))
                        .hidden(player)
                        .build(),
                (Runnable) null);
    }

    private void button() {
        if (!member()) {
            boolean room = roster.team.size() < Roster.TEAM_MAX;
            wide(
                    Material.LIME_DYE,
                    SUCCESS + "Weź do drużyny",
                    room ? "Pójdzie z Tobą i będzie walczyć." : "Drużyna jest pełna, wybierzesz, za kogo wchodzi.",
                    () -> join(hero));
            // The middle of the button.
            if (pointed()) point(WIDE[3]);
        } else if (roster.team.size() > 1)
            wide(Material.RED_DYE, ERROR + "Zdejmij z drużyny", "Zostanie w Twojej kolekcji.", () -> {
                if (squad.remove(member, hero)) changed();
            });
        else
            wide(
                    Material.GRAY_DYE,
                    MUTED + "To Twój jedyny kompan w drużynie",
                    "Zdejmiesz go, gdy dodasz innego.",
                    null);
    }

    /** The card of another companion takes the place of this one, so the door leads out of both. */
    @Override
    void card(int other) {
        ping();
        new CompanionCard(menus, member, out, other).open();
    }

    // ------------------------------------------------------------------------------------------ the portrait

    /** Whether the player stopped the portraits (Fiq 2026-12-23: "nie mogę go zatrzymać"). */
    private boolean still() {
        return Plaza.get(member, STILL) != 0;
    }

    /** Turns the portrait one step; the plugin calls it every 5 ticks while the window is open. */
    void spin() {
        if (!still()) turn(1);
    }

    private void turn(int steps) {
        turn = (turn + steps) % SPIN;
        if (player.hasResourcePack()) inventory().setItem(PORTRAIT, CompanionItems.turned(portrait, turn));
    }

    /** Left stops the portrait or lets it go on, right turns it by hand. */
    private void portrait(Click click) {
        if (!player.hasResourcePack()) return;
        ping();
        if (click.right()) turn(1);
        else {
            Plaza.set(member, STILL, still() ? 0 : 1);
            open();
        }
    }
}
