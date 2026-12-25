package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.inventory.ItemStack;
import pl.mchosting.server.api.Outfits;
import pl.mchosting.server.legendy.ArmorArt.Sheet;
import pl.mchosting.server.legendy.ArmorArt.Strip;
import pl.mchosting.server.legendy.ArmorArt.Sum;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.Letters.Size;
import pl.mchosting.server.legendy.MenuArt.Align;
import pl.mchosting.server.legendy.SquadArt.Canvas;
import pl.mchosting.server.legendy.SquadArt.Digits;
import pl.mchosting.server.legendy.combat.ArmorPart;
import pl.mchosting.server.legendy.combat.ArmorSet;
import pl.mchosting.server.legendy.combat.ArmorStat;
import pl.mchosting.server.legendy.combat.Wardrobe;

/**
 * All armour sets, and the player's suit on a dummy. The strip says what the suit gives. Two buttons take off and put on
 * all that shows of the armour, and all that the player bought in the shop.
 */
final class ArmorSets extends ArmorScreen {
    static final int[] ARMOR = rect(46, 48), SHOP = rect(50, 52);
    /** Under the pointer when the window comes up: a click there must not take anything off. */
    static final int HELP = 49;
    /** The dummy stands over these slots; its item is in the one at {@code DUMMY_CENTRE}. */
    static final int[] DUMMY = rect(0, 29);

    private static final int DUMMY_CENTRE = 10;

    /** What one of the two buttons is about: worn and seen, taken off, or nothing to take off. */
    private enum Worn {
        ON,
        OFF,
        NOTHING
    }

    private Worn armor, bought;
    /** Whether the dummy shows its back. */
    private boolean turned;

    ArmorSets(Menus menus, Member member, Way out) {
        super(menus, member, out);
    }

    /** The slots of a set: two rows of three, each of them two slots wide and high. */
    static int[] slots(ArmorSet set) {
        int column = set.ordinal() % ArmorArt.COLUMNS, row = set.ordinal() / ArmorArt.COLUMNS;
        int first = 18 * row + 3 + 2 * column;
        return rect(first, first + 10);
    }

    @Override
    String name() {
        return "Zbroja";
    }

    @Override
    int window() {
        return ArmorArt.ALL;
    }

    // ------------------------------------------------------------------------------------------ the picture

    @Override
    void draw(Canvas canvas) {
        armor = armor();
        bought = bought();
        canvas.number(Digits.TITLE, String.valueOf(book.gems()), ArmorArt.CRYSTALS_END, Align.RIGHT, SquadArt.GOLD);
        for (ArmorSet set : ArmorSet.values()) {
            Canvas tile = canvas.right(ArmorArt.STEP * (set.ordinal() % ArmorArt.COLUMNS))
                    .lower(set.ordinal() / ArmorArt.COLUMNS);
            boolean forge = book.forge(set);
            if (book.owned(set) == 0 && !forge) tile.draw(Sheet.VEIL, 0);
            if (forge || book.worn(set) > 0) tile.draw(Sheet.FRAME, forge ? 1 : 0);
            tile.draw(Sheet.BADGE, ArmorArt.badge(book, set));
        }
        if (armor == Worn.NOTHING) canvas.draw(Sheet.WORDS, nothing() ? 0 : 1);
        else sums(canvas);
        if (armor != Worn.ON) {
            canvas.draw(Sheet.NOTE, armor == Worn.OFF ? 0 : 1);
            canvas.draw(Sheet.ARMOR, armor == Worn.OFF ? 0 : 1);
        }
        if (bought != Worn.ON) canvas.draw(Sheet.SHOP, bought == Worn.OFF ? 0 : 1);
    }

    /** What the armour gives together. */
    private void sums(Canvas canvas) {
        Strip strip = ArmorArt.strip(wardrobe.bonus());
        int x = strip.left();
        for (Sum sum : strip.sums()) {
            canvas.right(x).draw(Sheet.SIGN, sum.stat());
            int left = x + ArmorArt.SIGN;
            canvas.text(Size.M, sum.number(), left, strip.words() ? 91 : 94, Align.LEFT, ArmorArt.TEXT);
            if (strip.words()) canvas.text(Size.S, sum.stat().word(), left, 99, Align.LEFT, SquadArt.LABEL);
            x += sum.width() + strip.gap();
        }
    }

    /** Whether the player has no armour at all. */
    private boolean nothing() {
        for (ArmorSet set : ArmorSet.values()) if (book.owned(set) > 0) return false;
        return true;
    }

    private Worn armor() {
        for (ArmorPart part : ArmorPart.values())
            if (wardrobe.worn(part) != null) return wardrobe.hidden() ? Worn.OFF : Worn.ON;
        return Worn.NOTHING;
    }

    /** What the player bought in the shop and wears. */
    private Worn bought() {
        Outfits outfits = player.getServer().getServicesManager().load(Outfits.class);
        if (outfits == null || !outfits.wearsBought(player.getUniqueId())) return Worn.NOTHING;
        return wardrobe.bare() ? Worn.OFF : Worn.ON;
    }

    // ------------------------------------------------------------------------------------------ the slots

    @Override
    void fill() {
        for (ArmorSet set : ArmorSet.values())
            area(slots(set), about(set), click -> {
                if (click.right()) {
                    if (!again(set)) wearAll(set);
                    return;
                }
                ping();
                new ArmorCard(menus, member, here(), set).open();
            });
        dummy();
        help();
        armorButton();
        shopButton();
        doors();
    }

    /** What a set gives, how far the player is with it and what a click does. */
    private ItemStack about(ArmorSet set) {
        Builder about = item(Material.NAME_TAG)
                .name(ArmorItems.tag(set) + set.title)
                .line("Każda część: " + SUCCESS + String.join(", ", set.part.lines()))
                .line("Cały komplet dodatkowo: " + SUCCESS + String.join(", ", set.full.lines()))
                .blank();
        progress(about, set);
        if (book.worn(set) > 0)
            about.line("Masz na sobie: " + SUCCESS + book.worn(set) + " z " + ArmorPart.values().length);
        if (book.forge(set)) about.line(GOLD + "Możesz teraz wykuć część za " + set.price() + " ◆.");
        about.action("LPM", "zobacz części zestawu");
        if (book.spare(set) > 0)
            about.action("PPM", wardrobe.complete(set) ? "załóż cały komplet" : "załóż wszystkie części, które masz");
        return about.hidden(player).build();
    }

    private void dummy() {
        Builder about = item(Material.ARMOR_STAND).name(GOLD + "Twoja zbroja");
        for (String line : ArmorItems.lines(wardrobe)) about.line(SUCCESS + line);
        if (member.satchel.armor() > 0)
            about.line("W tym +" + ArmorStat.percent(member.satchel.armor()) + " z Talizmanu zbroi.");
        if (armor == Worn.OFF) about.line(ArmorItems.UNSEEN);
        area(STRIP, about.copy().hidden(player).build(), (Runnable) null);
        if (!player.hasResourcePack()) {
            put(DUMMY_CENTRE, about.build(), (Runnable) null);
            return;
        }
        List<String> looks = new ArrayList<>();
        for (ArmorPart part : ArmorPart.values()) {
            ArmorSet set = wardrobe.seen(part);
            looks.add(set == null ? "" : set.id());
        }
        looks.add(turned ? "tyl" : "przod");
        about.model(new NamespacedKey("mchosting", "legendy/zbroja/manekin"))
                .looks(looks)
                .action("LPM", turned ? "pokaż przód" : "pokaż tył");
        large(DUMMY, DUMMY_CENTRE, about, () -> {
            turned = !turned;
            ping();
            open();
        });
    }

    private void help() {
        put(
                HELP,
                item(Material.BOOK)
                        .name(GOLD + "Skąd mieć zbroję?")
                        .line(TEXT + "1. " + MUTED + "Pierwszy loch daje cały zestaw: " + TEXT + ArmorSet.GOBLIN.title
                                + MUTED + ".")
                        .line(TEXT + "2. " + MUTED
                                + "Pozostałe składasz z fragmentów. Wygrany loch w krainie zestawu daje " + TEXT + "1"
                                + MUTED + ", a ostatni " + TEXT + "2" + MUTED + ".")
                        .line(TEXT + "3. " + MUTED + "Za " + TEXT + Wardrobe.FRAGMENTS + MUTED
                                + " fragmenty i kryształy wykujesz wybraną część.")
                        .line("Części z różnych zestawów możesz mieszać, a komplet daje coś ekstra.")
                        .hidden(player)
                        .build(),
                (Runnable) null);
    }

    private void armorButton() {
        boolean off = armor == Worn.OFF;
        Builder about = item(Material.IRON_CHESTPLATE)
                .name((armor == Worn.NOTHING ? MUTED : GOLD) + (off ? "Załóż zbroję" : "Zdejmij zbroję"));
        if (armor == Worn.NOTHING) {
            String nothing = "Nie masz na sobie zbroi.";
            area(ARMOR, about.line(nothing).hidden(player).build(), () -> deny(WARNING + nothing));
            return;
        }
        String shown = "Widać wtedy Twój skin" + (bought == Worn.ON ? " i rzeczy ze sklepu." : ".");
        about.line(off ? "Teraz nikt nie widzi Twojej zbroi." : shown)
                .line(SUCCESS + "Bonusy zbroi działają cały czas.")
                .action("LPM", off ? "załóż zbroję" : "zdejmij zbroję");
        area(ARMOR, about.hidden(player).build(), () -> {
            if (again(ARMOR)) return;
            wardrobe.hide(!off);
            changed(Sound.ITEM_ARMOR_EQUIP_ELYTRA, off ? 1.2f : .8f);
        });
    }

    private void shopButton() {
        boolean off = bought == Worn.OFF;
        Builder about = item(Material.EMERALD)
                .name((bought == Worn.NOTHING ? MUTED : GOLD)
                        + (off ? "Załóż rzeczy ze sklepu" : "Zdejmij rzeczy ze sklepu"));
        if (bought == Worn.NOTHING) {
            String nothing = "Nie masz na sobie nic ze sklepu.";
            about.line(nothing).line("Sklep otwiera szmaragd na slocie " + (Menus.SHOP_SLOT + 1) + ".");
            area(SHOP, about.hidden(player).build(), () -> deny(WARNING + nothing));
            return;
        }
        about.line(
                        off
                                ? "Teraz nikt tu nie widzi Twoich rzeczy ze sklepu."
                                : "Znika wszystko, co nosisz za mcoiny: czapka, peleryna, aura, pety i reszta.")
                .line("Dotyczy tylko Legend. W hubie i innych grach masz je na sobie dalej.")
                .action("LPM", off ? "załóż rzeczy ze sklepu" : "zdejmij rzeczy ze sklepu");
        area(SHOP, about.hidden(player).build(), () -> {
            if (again(SHOP)) return;
            wardrobe.strip(!off);
            member.tell(
                    off
                            ? SUCCESS + "Rzeczy ze sklepu założone" + MUTED + " • znowu je widać."
                            : WARNING + "Rzeczy ze sklepu zdjęte" + MUTED
                                    + " • tylko w Legendach. Założysz je tym samym przyciskiem.");
            changed(Sound.ITEM_ARMOR_EQUIP_LEATHER, off ? 1.2f : .8f);
        });
    }
}
