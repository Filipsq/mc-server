package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import java.util.List;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.MenuArt.Align;
import pl.mchosting.server.legendy.SquadArt.Canvas;
import pl.mchosting.server.legendy.SquadArt.Digits;
import pl.mchosting.server.legendy.WeaponArt.Hits;
import pl.mchosting.server.legendy.WeaponArt.Sheet;
import pl.mchosting.server.legendy.combat.Loadout;
import pl.mchosting.server.legendy.combat.Move;
import pl.mchosting.server.legendy.combat.Perk;
import pl.mchosting.server.legendy.combat.WeaponSpec;

/**
 * The card of one weapon of the player: on the left its level and what the next one costs, in the middle the weapon and
 * how strong it is, on the right what it learns next. The strip shows its moves and their keys. For the weapon in hand
 * the last row leads to all weapons and to the effects, for another one it takes it into the hand.
 */
final class WeaponCard extends WeaponScreen {
    /** The slot in the middle of the window, where the weapon stands. */
    private static final int PORTRAIT = 13;
    /** The button with the price, under it the hits that do the same. */
    private static final int[] PRICE = rect(18, 20), HITS = rect(27, 29);

    private static final int[] CHANGE = rect(46, 51), EFFECTS = {52};
    /** The move over each slot of the strip: 0 is the combo, the others are {@link Perk}s. */
    private static final int[] MOVE_AT = {0, 0, 1, 2, 2, 3, 3, 4, 4};

    private final WeaponSpec weapon;
    /** Its place in the pictures. */
    private final int row;

    private int level, strength;

    WeaponCard(Menus menus, Member member, Way out, WeaponSpec weapon) {
        super(menus, member, out);
        this.weapon = weapon;
        this.row = WeaponArt.row(weapon);
    }

    @Override
    String name() {
        return inHand(weapon) ? "Twoja broń" : "Broń " + weapon.name();
    }

    @Override
    int window() {
        return WeaponArt.CARD;
    }

    private boolean top() {
        return level >= WeaponSpec.MAX_LEVEL;
    }

    @Override
    void read() {
        level = loadout.state(weapon.id()).level();
        strength = weapon.strength(level);
    }

    // ------------------------------------------------------------------------------------------ the picture

    @Override
    void draw(Canvas canvas) {
        canvas.draw(Sheet.NAME, row, WeaponArt.color(weapon.rarity()))
                .draw(Sheet.TITLE, row)
                .number(
                        Digits.TITLE,
                        String.valueOf(member.roster.gems),
                        WeaponArt.CRYSTALS_END,
                        Align.RIGHT,
                        SquadArt.GOLD);
        upgrade(canvas);
        TextColor light = TextColor.color(weapon.element().primary);
        Canvas middle = canvas.card(1);
        middle.draw(Sheet.LIGHT, 0, light)
                .labelled(
                        SquadArt.Sheet.POWER_WORD,
                        12,
                        SquadArt.LABEL,
                        Digits.POWER,
                        String.valueOf(strength),
                        SquadArt.GOLD);
        state(middle);
        next(canvas.card(2), light);
        canvas.draw(Sheet.MOVE, row);
        for (Perk perk : Perk.values())
            if (perk.slot != null)
                canvas.right(WeaponArt.MOVE_FIRST + WeaponArt.MOVE_STEP * perk.ordinal())
                        .draw(Sheet.MOVE, WeaponArt.move(weapon, perk, perk.open(level)));
        canvas.draw(Sheet.LAST, inHand(weapon) ? 0 : 1);
        if (Tutorial.free(member) && !top()) TutorialArt.over(canvas.title(), TutorialArt.Spot.LIT_FORGE, PRICE[0]);
    }

    private void upgrade(Canvas canvas) {
        int xp = loadout.state(weapon.id()).xp;
        canvas.draw(Sheet.LEVEL, level - 1).draw(Sheet.BAR, WeaponBook.filled(xp));
        if (top()) {
            canvas.draw(SquadArt.Sheet.TOPMOST, 0);
            return;
        }
        int cost = Smith.price(member, weapon);
        boolean enough = member.roster.gems >= cost;
        canvas.draw(SquadArt.Sheet.PRICE, enough ? 0 : 1);
        if (Tutorial.free(member)) {
            // In the tutorial there is only the button to look at.
            canvas.draw(Sheet.FREE, 0);
            return;
        }
        canvas.labelled(
                SquadArt.Sheet.GROWS,
                10,
                SquadArt.LABEL,
                Digits.GROWS,
                SquadArt.signed(weapon.strength(level + 1) - strength),
                SquadArt.GAIN);
        // The price and a crystal, together in the middle of the button.
        String price = String.valueOf(cost);
        int end = SquadArt.CARD_MIDDLE + (Digits.PRICE.width(price) - 9) / 2;
        canvas.number(Digits.PRICE, price, end, Align.RIGHT, enough ? NamedTextColor.WHITE : SquadArt.LOSS)
                .right(end + 1)
                .draw(SquadArt.Sheet.CRYSTAL, 0);
        int hits = WeaponBook.hits(xp);
        canvas.labelled(Sheet.HITS_OR, 12, SquadArt.LABEL, Digits.HITS, String.valueOf(hits), SquadArt.PALE)
                .draw(Sheet.HITS_WORD, Hits.of(hits), SquadArt.LABEL);
    }

    /** Whether it is in hand, or how strong it is beside the one that is. */
    private void state(Canvas middle) {
        int change = strength - WeaponBook.strength(loadout, held());
        if (inHand(weapon)) middle.draw(Sheet.STATE, 0);
        else if (change == 0) middle.draw(Sheet.STATE, 1, SquadArt.LABEL);
        else {
            TextColor color = SquadArt.sign(change);
            String number = String.valueOf(Math.abs(change));
            int word = change > 0 ? 30 : 25;
            int x = SquadArt.CARD_MIDDLE - (word + 2 + Digits.STATE.width(number)) / 2;
            middle.right(x).draw(Sheet.STATE_WORD, change > 0 ? 0 : 1, color);
            middle.number(Digits.STATE, number, x + word + 2, Align.LEFT, color);
        }
    }

    private void next(Canvas right, TextColor light) {
        Perk perk = Perk.next(level).orElse(null);
        int picture = WeaponArt.next(weapon, perk);
        right.draw(Sheet.NEXT_HEAD, perk == null ? 2 : perk.slot == null ? 1 : 0, SquadArt.PALE)
                .draw(Sheet.LIGHT, 1, light)
                .draw(Sheet.NEXT_ICON, picture)
                .draw(Sheet.NEXT_NAME, picture);
        if (perk != null) right.draw(Sheet.NEXT_LEVEL, perk.ordinal(), SquadArt.GOLD);
    }

    // ------------------------------------------------------------------------------------------ the slots

    @Override
    void fill() {
        upgrade();
        Builder about = WeaponItems.owned(loadout, weapon);
        if (player.hasResourcePack()) about.model(WeaponArt.portrait(weapon));
        largeArea(rect(3, 23), PORTRAIT, about, null);
        strength();
        next();
        for (int k = 0; k < STRIP.length; k++) put(STRIP[k], move(MOVE_AT[k]).build(), (Runnable) null);
        last();
        doors();
    }

    private void upgrade() {
        boolean lesson = Tutorial.free(member);
        int xp = loadout.state(weapon.id()).xp;
        Builder about = item(Material.EXPERIENCE_BOTTLE)
                .name(GOLD + "Ulepszenie: poziom " + level + " z " + WeaponSpec.MAX_LEVEL);
        if (top()) {
            about.line("Ta broń jest w pełni ulepszona.");
            // The tutorial has nothing to teach about such a weapon; the click ends it.
            area(rect(0, 29), about.hidden(player).build(), lesson ? this::forge : (Runnable) null);
            if (lesson) point(PRICE[1]);
            return;
        }
        int from = Loadout.needed(level), to = Loadout.needed(level + 1);
        about.line("Do następnego: " + TEXT + (xp - from) + " z " + (to - from) + MUTED + " punktów.")
                .line("Każdy poziom to 4% obrażeń więcej.");
        area(rect(0, 11), about.hidden(player).build(), (Runnable) null);
        int cost = Smith.price(member, weapon), gems = member.roster.gems;
        boolean enough = gems >= cost;
        Builder pay = item(enough ? Material.ANVIL : Material.GRAY_DYE)
                .name((enough ? SUCCESS : MUTED) + "Ulepsz " + (cost == 0 ? "za darmo" : "za " + cost + " ◆"))
                .line("Siła " + TEXT + strength + MUTED + " → " + SUCCESS + weapon.strength(level + 1));
        for (Perk perk : Perk.between(level, level + 1))
            pay.line(GOLD + "✦ " + (perk.slot == null ? "" : "Nowy ruch: ") + TEXT + perk.line(weapon));
        if (cost > 0) pay.line("Masz " + (enough ? TEXT : ERROR) + gems + " ◆" + MUTED + ".");
        if (enough) pay.action("LPM", "ulepsz");
        else pay.line("Kryształy dostajesz za wygrane sale i bossów.");
        area(PRICE, pay.hidden(player).build(), this::forge);
        // The middle of the button.
        if (lesson) point(PRICE[1]);
        int hits = WeaponBook.hits(xp);
        area(
                HITS,
                item(Material.IRON_SWORD)
                        .name(TEXT + "Poziom rośnie też sam")
                        .line("Trafienie w lochu: " + TEXT + "1 punkt" + MUTED + ".")
                        .line("Taka sama broń z bossa: " + TEXT + Loadout.DUPLICATE_XP + " punktów" + MUTED + ".")
                        .line("Do następnego poziomu: " + TEXT + hits + " " + Hits.of(hits).word + MUTED + ".")
                        .hidden(player)
                        .build(),
                (Runnable) null);
    }

    private void strength() {
        Builder about = item(Material.IRON_SWORD)
                .name(GOLD + "Siła " + TEXT + strength)
                .line("Łączy obrażenia, szybkość, krytyki i efekty, np. podpalenie.")
                .line("Im większa, tym mocniej bijesz samym LPM.")
                .line("Zbroja i mikstury dodają do tego swoje.");
        WeaponSpec held = held();
        if (!inHand(weapon))
            about.line("W ręce masz: " + WeaponItems.name(held) + MUTED + ", siła " + TEXT
                    + WeaponBook.strength(loadout, held) + MUTED + ".");
        area(rect(30, 32), about.hidden(player).build(), (Runnable) null);
    }

    /** What the weapon learns, the next thing first. */
    private void next() {
        Perk next = Perk.next(level).orElse(null);
        Builder about = item(Material.NETHER_STAR)
                .name(GOLD + (next == null ? "Mistrz broni" : next.slot == null ? "Następny bonus" : "Następny ruch"));
        if (next == null) about.line("Ta broń umie już wszystko.");
        for (Perk perk : Perk.values()) {
            if (!perk.open(level))
                about.line((perk == next ? TEXT : MUTED) + "Poziom " + perk.level + " • " + perk.line(weapon));
        }
        area(rect(6, 35), about.hidden(player).build(), (Runnable) null);
    }

    /** The tooltip of a move in the strip. */
    private Builder move(int number) {
        Builder about;
        if (number == 0)
            about = item(Material.IRON_SWORD)
                    .name(TEXT + "LPM • combo")
                    .line("Trzymaj albo klikaj, ciosów w combo: " + TEXT
                            + weapon.combo().size() + MUTED + ".")
                    .line("Unik: Q albo dwa szybkie A, S lub D.");
        else {
            Perk perk = Perk.values()[number - 1];
            Move move = weapon.move(perk.slot, 0);
            boolean open = perk.open(level);
            about = item(open ? Material.BLAZE_POWDER : Material.GRAY_DYE)
                    .name((open ? TEXT : LOCKED + "🔒 " + MUTED) + perk.key + " • " + move.name());
            if (!open) about.line(WARNING + "Odblokuje się na poziomie " + perk.level + ".");
            if (perk == Perk.HEAVY) about.line("Mocny atak, nie zużywa energii.");
            else if (perk == Perk.ULTIMATE) about.line("Działa, gdy pasek ultimate ma 100%.");
            else if (move.cooldown() > 0)
                about.line("Znów gotowe po " + move.cooldown() / 20 + " s, zużywa " + move.cost() + " energii.");
            if (!open) about.line("W Koloseum możesz go już wypróbować na manekinie.");
        }
        return about.hidden(player);
    }

    private void last() {
        if (!inHand(weapon)) {
            wide(
                    Material.LIME_DYE,
                    SUCCESS + "Weź do ręki",
                    "Zamiast: " + WeaponItems.name(held()) + MUTED + ".",
                    () -> take(weapon));
            return;
        }
        List<WeaponSpec> all = CombatData.armory().all();
        area(
                CHANGE,
                item(Material.CHEST)
                        .name(GOLD + "Zmień broń")
                        .line("Masz " + TEXT + loadout.owned().size() + " z " + all.size() + MUTED + " broni.")
                        .action("LPM", "zobacz wszystkie bronie")
                        .hidden(player)
                        .build(),
                () -> {
                    ping();
                    new WeaponRack(menus, member, here()).open();
                });
        area(
                EFFECTS,
                item(Material.COMPARATOR)
                        .name(GOLD + "Efekty i dźwięk")
                        .line("Ile efektów widać w walce i jak głośno je słychać.")
                        .action("LPM", "otwórz")
                        .hidden(player)
                        .build(),
                () -> {
                    ping();
                    new EffectsScreen(menus, member, here()).open();
                });
    }

    private void forge() {
        boolean lesson = Tutorial.free(member);
        if (!menus.smith.forge(member, weapon) && !lesson) return;
        if (!lesson) {
            open();
            return;
        }
        // The last step of the tutorial; without the window the player sees what the weapon has learned.
        member.tutorial.forged();
        player.closeInventory();
    }
}
