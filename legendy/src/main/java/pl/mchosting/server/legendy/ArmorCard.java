package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.inventory.ItemStack;
import pl.mchosting.server.legendy.ArmorArt.Sheet;
import pl.mchosting.server.legendy.ArmorBook.State;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.Letters.Size;
import pl.mchosting.server.legendy.MenuArt.Align;
import pl.mchosting.server.legendy.SquadArt.Canvas;
import pl.mchosting.server.legendy.SquadArt.Digits;
import pl.mchosting.server.legendy.combat.ArmorBonus;
import pl.mchosting.server.legendy.combat.ArmorPart;
import pl.mchosting.server.legendy.combat.ArmorSet;
import pl.mchosting.server.legendy.combat.Wardrobe;

/**
 * One armour set: on the left the whole suit and the fragments of it, on the right its four parts, each with a button that
 * puts it on or forges it. The strip says what one part and what all of them give. The large button puts on what the
 * player has, else it leads to the dungeons that give the rest.
 */
final class ArmorCard extends ArmorScreen {
    /** The picture of the suit; under it the fragments. */
    private static final int[] SUIT = rect(0, 29);

    private static final int PARTS = ArmorPart.values().length;
    /** The upper edges of the two lines in the strip, of the words under the suit and of the price in the first row. */
    private static final int PART_LINE = 92, FULL_LINE = 99, FRAGMENTS_LINE = 81, PRICE_LINE = 27;

    private final ArmorSet set;

    ArmorCard(Menus menus, Member member, Way out, ArmorSet set) {
        super(menus, member, out);
        this.set = set;
    }

    /** The slots of a part. */
    static int[] slots(ArmorPart part) {
        int row = 9 * part.ordinal();
        return rect(row + 3, row + 8);
    }

    @Override
    String name() {
        return set.title;
    }

    @Override
    int window() {
        return ArmorArt.CARD + set.ordinal();
    }

    // ------------------------------------------------------------------------------------------ the picture

    @Override
    void draw(Canvas canvas) {
        canvas.number(Digits.TITLE, String.valueOf(book.gems()), ArmorArt.CRYSTALS_END, Align.RIGHT, SquadArt.GOLD);
        for (ArmorPart part : ArmorPart.values()) draw(canvas.lower(part.ordinal()), part);
        fragments(canvas);
        line(canvas, PART_LINE, "Każda część: ", set.part, ArmorArt.TEXT);
        line(
                canvas,
                FULL_LINE,
                "Cały komplet: ",
                set.full,
                wardrobe.worn(set) == PARTS ? ArmorArt.WORN : SquadArt.PALE);
        canvas.draw(Sheet.WIDE, ArmorArt.wide(book, set));
    }

    private void draw(Canvas row, ArmorPart part) {
        State state = book.state(set, part);
        if (state == State.WORN) row.draw(Sheet.ROW, 0);
        else if (state != State.OWNED) row.draw(Sheet.ICON_VEIL, 0);
        row.draw(Sheet.STATE, state);
        if (state != State.FORGE && state != State.SHUT) return;
        row.text(
                Size.S,
                String.valueOf(set.price()),
                ArmorArt.CRYSTALS_END,
                PRICE_LINE + 18 * part.ordinal(),
                Align.RIGHT,
                book.gems() < set.price() ? SquadArt.LOSS : state == State.FORGE ? ArmorArt.TEXT : SquadArt.PALE);
    }

    /** Under the suit: the fragments, or that the set is whole. */
    private void fragments(Canvas canvas) {
        if (wardrobe.complete(set)) {
            canvas.draw(Sheet.SHARDS, Wardrobe.FRAGMENTS + 1);
            under(canvas, "cały komplet", ArmorArt.WORN);
        } else if (set == ArmorSet.GOBLIN) under(canvas, "za pierwszy loch", SquadArt.PALE);
        else {
            int fragments = wardrobe.fragments(set);
            boolean enough = fragments >= Wardrobe.FRAGMENTS;
            canvas.draw(Sheet.SHARDS, 0);
            if (fragments > 0)
                canvas.draw(
                        Sheet.SHARDS,
                        Math.min(fragments, Wardrobe.FRAGMENTS),
                        enough ? SquadArt.GOLD : TextColor.color(set.color));
            under(canvas, ArmorArt.fragments(fragments), enough ? SquadArt.GOLD : SquadArt.PALE);
        }
    }

    private static void under(Canvas canvas, String words, TextColor color) {
        canvas.text(Size.S, words, SquadArt.CARD_MIDDLE, FRAGMENTS_LINE, Align.CENTER, color);
    }

    private static void line(Canvas canvas, int top, String label, ArmorBonus bonus, TextColor color) {
        int left = ArmorArt.STRIP_LEFT + 2;
        canvas.text(Size.S, label, left, top, Align.LEFT, SquadArt.GOLD)
                .text(
                        Size.S,
                        String.join(", ", bonus.lines()),
                        left + Letters.width(Size.S, label),
                        top,
                        Align.LEFT,
                        color);
    }

    // ------------------------------------------------------------------------------------------ the slots

    @Override
    void fill() {
        Builder suit = item(Material.NAME_TAG).name(ArmorItems.tag(set) + set.title);
        progress(suit, set);
        boolean search = !wardrobe.complete(set);
        if (search && book.open(set)) suit.action("LPM", "pokaż te lochy na mapie");
        area(SUIT, suit.hidden(player).build(), search ? () -> search(set) : (Runnable) null);
        for (ArmorPart part : ArmorPart.values()) area(slots(part), about(part), () -> choose(part));
        area(
                STRIP,
                item(Material.NETHER_STAR)
                        .name(GOLD + "Co daje ten zestaw?")
                        .line("Każda część: " + SUCCESS + String.join(", ", set.part.lines()))
                        .line("Cały komplet dodatkowo: " + SUCCESS + String.join(", ", set.full.lines()))
                        .line("Masz na sobie: " + TEXT + wardrobe.worn(set) + " z " + PARTS)
                        .hidden(player)
                        .build(),
                (Runnable) null);
        wide();
        doors();
    }

    private ItemStack about(ArmorPart part) {
        State state = book.state(set, part);
        boolean mine = state == State.WORN || state == State.OWNED;
        Builder about = item(switch (part) {
                    case HEAD -> mine ? Material.IRON_HELMET : Material.GRAY_DYE;
                    case CHEST -> mine ? Material.IRON_CHESTPLATE : Material.GRAY_DYE;
                    case LEGS -> mine ? Material.IRON_LEGGINGS : Material.GRAY_DYE;
                    case FEET -> mine ? Material.IRON_BOOTS : Material.GRAY_DYE;
                })
                .name((state == State.WORN ? SUCCESS + "✓ " : "") + ArmorItems.tag(set) + set.name(part))
                .line(SUCCESS + String.join(", ", set.part.lines()))
                .blank();
        switch (state) {
            case WORN -> about.line(SUCCESS + "Masz to na sobie.").action("LPM", "zdejmij");
            case OWNED -> {
                if (wardrobe.worn(part) == set) about.line(ArmorItems.UNSEEN);
                about.action("LPM", "załóż");
            }
            case FORGE, SHUT -> forging(about, part);
            case GIFT -> about.line("Wygraj pierwszy loch, a dostaniesz cały zestaw za darmo.");
        }
        return about.hidden(player).build();
    }

    /** What a part that the player does not have still needs. */
    private void forging(Builder about, ArmorPart part) {
        int price = set.price(), gems = book.gems();
        boolean ready = wardrobe.ready(set, part), enough = gems >= price;
        about.line("Potrzeba fragmentów: " + (ready ? SUCCESS : WARNING) + Wardrobe.FRAGMENTS + MUTED + " (masz "
                        + wardrobe.fragments(set) + ")")
                .line("Koszt wykucia: " + (enough ? GOLD : ERROR) + price + " ◆" + MUTED + " (masz " + gems + ")");
        if (!ready) about.line("Fragmenty dają: " + TEXT + ArmorItems.source(set));
        else if (enough) about.action("LPM", "wykuj i załóż za " + price + " ◆");
        else about.line(ERROR + "✗ Brakuje " + (price - gems) + " ◆");
    }

    private void choose(ArmorPart part) {
        if (again(part)) return;
        // Crystals may have come or gone since the window was drawn.
        read();
        switch (book.state(set, part)) {
            case WORN -> {
                wardrobe.takeOff(part);
                changed(Sound.ITEM_ARMOR_EQUIP_GENERIC, .8f);
            }
            case OWNED -> {
                wardrobe.wear(set, part);
                changed(Sound.ITEM_ARMOR_EQUIP_NETHERITE, 1.1f);
            }
            case FORGE -> forge(part);
            case SHUT ->
                deny(
                        wardrobe.ready(set, part)
                                ? WARNING + "Brakuje " + (set.price() - book.gems()) + " ◆ na wykucie."
                                : WARNING + "Brakuje fragmentów • dają je " + ArmorItems.source(set) + ".");
            case GIFT -> deny(WARNING + "Ten zestaw dostaniesz po wygraniu pierwszego lochu.");
        }
    }

    private void forge(ArmorPart part) {
        if (!wardrobe.forge(set, part)) return;
        member.roster.gems -= set.price();
        member.tell(ArmorItems.tag(set) + "Wykuto • " + set.name(part) + MUTED + " • "
                + String.join(", ", set.part.lines()));
        if (wardrobe.worn(set) == PARTS)
            member.tell(GOLD + "✦ Cały komplet • " + ArmorItems.tag(set) + set.title + MUTED + " • "
                    + String.join(", ", set.full.lines()));
        changed(Sound.BLOCK_ANVIL_USE, 1.1f);
    }

    /** The large button. */
    private void wide() {
        Builder about = switch (book.step(set)) {
            case WEAR ->
                item(Material.LIME_DYE)
                        .name(SUCCESS
                                + (wardrobe.complete(set)
                                        ? "Załóż cały komplet"
                                        : "Załóż wszystko, co masz z tego zestawu"))
                        .action("LPM", "załóż");
            case COMPLETE ->
                item(Material.LIME_DYE)
                        .name(SUCCESS + "Masz na sobie cały komplet")
                        .line("Działa bonus kompletu: " + SUCCESS + String.join(", ", set.full.lines()));
            case FORGE ->
                item(Material.ANVIL)
                        .name(GOLD + "Masz dość fragmentów na resztę")
                        .line("Wykuj brakujące części przyciskami wyżej. Każda kosztuje " + GOLD + set.price() + " ◆"
                                + MUTED + ".");
            case SEARCH ->
                item(Material.FILLED_MAP)
                        .name(GOLD + "Skąd wziąć ten zestaw?")
                        .line(ArmorItems.source(set) + ".")
                        .action("LPM", "pokaż te lochy na mapie");
            case LOCKED ->
                item(Material.GRAY_DYE)
                        .name(MUTED + "Te lochy są jeszcze zamknięte")
                        .line("Fragmenty dają: " + TEXT + ArmorItems.source(set))
                        .line("Teraz czeka na Ciebie loch " + TEXT + (book.unlocked() + 1) + MUTED + ".");
        };
        Runnable action = switch (book.step(set)) {
            case WEAR ->
                () -> {
                    if (!again(WIDE)) wearAll(set);
                };
            case SEARCH, LOCKED -> () -> search(set);
            case COMPLETE, FORGE -> null;
        };
        area(WIDE, about.hidden(player).build(), action);
    }
}
