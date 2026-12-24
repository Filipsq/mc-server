package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.inventory.ItemStack;
import pl.mchosting.server.api.Outfits;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.MenuArt.Align;
import pl.mchosting.server.legendy.combat.ArmorBonus;
import pl.mchosting.server.legendy.combat.ArmorPart;
import pl.mchosting.server.legendy.combat.ArmorSet;
import pl.mchosting.server.legendy.combat.ArmorStat;
import pl.mchosting.server.legendy.combat.Wardrobe;

/**
 * The armour window (Fiq 2026-12-23): a column for each set, a row for each part, and the player's suit on a dummy. A
 * click puts a part on, takes it off or forges it out of fragments. Two buttons take off and put on all that shows of
 * the armour, and all that the player bought in the shop.
 */
final class ArmorScreen extends MenuScreen {
    static final int[] ARMOR = {46, 47, 48}, SHOP = {50, 51, 52};
    /** Under the pointer when the window comes up: a click there must not take anything off. */
    static final int HELP = 49;
    /** Ticks in which a double click on the Armourer, or on the armour in the main menu, is over. */
    private static final int CALM = 8;

    /** The dummy stands over these slots; its item is in the middle one. */
    static final int[] DUMMY = rect(6, 35);

    static final int DUMMY_CENTRE = 16, DUMMY_MIDDLE = 142;
    static final int[] TOTAL = {42, 43, 44};
    /** The box under the dummy: where its two lines of bonuses start and end. */
    static final int SUM_LEFT = 118, SUM_RIGHT = 167, SUM_LINES = 2;

    /** What one of the two buttons is about: worn and seen, taken off, or nothing to take off. */
    private enum Worn {
        ON,
        OFF,
        NOTHING
    }

    private final int since = Bukkit.getCurrentTick();
    /** Whether the dummy shows its back, and whether the armour was hidden when the window was drawn. */
    private boolean turned, hidden;

    ArmorScreen(Menus menus, Member member) {
        super(menus, member);
    }

    /** The slot of a part: the sets are columns, under a row with their signs. */
    static int slot(ArmorSet set, ArmorPart part) {
        return 9 * (1 + part.ordinal()) + set.ordinal();
    }

    @Override
    Component title() {
        Wardrobe wardrobe = member.wardrobe;
        int gems = member.roster.gems;
        var title = new MenuArt.Title(MenuArt.ARMOR)
                .balance(String.valueOf(gems), MenuArt.COMPACT_PILL, 125, MenuArt.RIGHT, "#F6C453");
        for (ArmorSet set : ArmorSet.values()) {
            int filled = Math.min(Wardrobe.FRAGMENTS, wardrobe.fragments(set));
            if (filled > 0)
                title.overlay(
                        (char) (MenuArt.FRAGMENTS + filled - 1),
                        MenuArt.FRAGMENTS_WIDTH,
                        9 + set.ordinal() * 18,
                        TextColor.color(filled == Wardrobe.FRAGMENTS ? 0xF6C453 : 0xF1F5FF));
            for (ArmorPart part : ArmorPart.values()) {
                int slot = slot(set, part), frame = frame(set, part);
                if (frame < 0) continue;
                title.overlay(
                        (char) (MenuArt.ARMOR_FRAME + part.ordinal()),
                        MenuArt.SLOT_WIDTH,
                        7 + slot % 9 * 18,
                        TextColor.color(frame));
                if (wardrobe.worn(part) == set) title.tick(slot);
            }
        }
        for (Sum sum : sums(wardrobe.bonus()))
            title.overlay((char) (MenuArt.STAT + 9 * sum.line + sum.stat.ordinal()), MenuArt.STAT_WIDTH, sum.x)
                    .small(
                            sum.number,
                            sum.line == 0 ? MenuArt.SMALL_SHELF_BOTTOM : MenuArt.SMALL_PRICE_BOTTOM,
                            sum.x + MenuArt.STAT_WIDTH + 1,
                            Align.LEFT,
                            "#F1F5FF");
        Worn armor = armor(), bought = bought();
        if (armor != Worn.ON)
            title.overlay(armor == Worn.OFF ? MenuArt.ARMOR_OFF : MenuArt.ARMOR_NONE, MenuArt.BUTTON_WIDTH, 26);
        if (bought != Worn.ON)
            title.overlay(bought == Worn.OFF ? MenuArt.SHOP_OFF : MenuArt.SHOP_NONE, MenuArt.BUTTON_WIDTH, 98);
        if (wardrobe.hidden())
            title.overlay(
                    MenuArt.ARMOR_HIDDEN, MenuArt.ARMOR_HIDDEN_WIDTH, DUMMY_MIDDLE - MenuArt.ARMOR_HIDDEN_WIDTH / 2);
        return title.build(player, "<dark_gray>Zbroja");
    }

    private Worn armor() {
        if (member.wardrobe.hidden()) return Worn.OFF;
        for (ArmorPart part : ArmorPart.values()) if (member.wardrobe.worn(part) != null) return Worn.ON;
        return Worn.NOTHING;
    }

    /** What the player bought in the shop and wears. */
    private Worn bought() {
        Outfits outfits = player.getServer().getServicesManager().load(Outfits.class);
        if (outfits == null || !outfits.wearsBought(player.getUniqueId())) return Worn.NOTHING;
        return member.wardrobe.bare() ? Worn.OFF : Worn.ON;
    }

    /** A bonus in the box under the dummy: its sign at {@code x}, then its number. */
    record Sum(ArmorStat stat, String number, int x, int line) {
        int end() {
            return x + MenuArt.STAT_WIDTH + 1 + MenuArt.width(number, true);
        }
    }

    /** As many bonuses as the box takes, one after another; all of them are in the description of the dummy. */
    static List<Sum> sums(ArmorBonus bonus) {
        List<Sum> sums = new ArrayList<>();
        int x = SUM_LEFT, line = 0;
        for (ArmorStat stat : ArmorStat.values()) {
            if (bonus.get(stat) <= 0) continue;
            Sum sum = new Sum(stat, stat.shorthand(bonus.get(stat)), x, line);
            if (sum.end() > SUM_RIGHT) sum = new Sum(stat, sum.number, SUM_LEFT, ++line);
            if (line == SUM_LINES) break;
            sums.add(sum);
            x = sum.end() + 3;
        }
        return sums;
    }

    /** Colour of the frame around a part, or -1 for none: worn bright, owned dim, gold when it can be forged. */
    private int frame(ArmorSet set, ArmorPart part) {
        Wardrobe wardrobe = member.wardrobe;
        if (wardrobe.worn(part) == set) return set.color;
        if (wardrobe.has(set, part)) return dim(set.color);
        if (!wardrobe.ready(set, part)) return -1;
        return member.roster.gems >= set.price() ? 0xF6C453 : dim(0xF6C453);
    }

    private static int dim(int color) {
        return (color >> 1 & 0x7F7F7F) + 0x101828;
    }

    @Override
    boolean early() {
        return Bukkit.getCurrentTick() - since < CALM;
    }

    @Override
    void fill() {
        hidden = member.wardrobe.hidden();
        for (ArmorSet set : ArmorSet.values()) {
            put(set.ordinal(), sign(set), () -> wearAll(set));
            for (ArmorPart part : ArmorPart.values())
                put(slot(set, part), icon(set, part), click -> choose(set, part, click));
        }
        dummy();
        put(
                HELP,
                item(Material.BOOK)
                        .name(GOLD + "Skąd mieć zbroję?")
                        .line(TEXT + "1. " + MUTED + "Pierwszy loch daje całą " + TEXT + ArmorSet.GOBLIN.title + MUTED
                                + ".")
                        .line(TEXT + "2. " + MUTED
                                + "Pozostałe składasz z fragmentów. Wygrany loch w krainie zestawu daje " + TEXT + "1"
                                + MUTED + ", a ostatni " + TEXT + "2" + MUTED + ".")
                        .line(TEXT + "3. " + MUTED + "Za " + TEXT + Wardrobe.FRAGMENTS + MUTED
                                + " fragmenty i kryształy wykujesz tu wybraną część.")
                        .line("Części z różnych zestawów możesz mieszać, a komplet daje coś ekstra.")
                        .model(player, "menu", "help")
                        .build(),
                (Runnable) null);
        armorButton(armor());
        shopButton(bought());
        back("menu Legend", () -> menus.home(member));
        close();
    }

    private void armorButton(Worn worn) {
        boolean off = worn == Worn.OFF;
        var item = item(Material.IRON_CHESTPLATE)
                .name((worn == Worn.NOTHING ? MUTED : GOLD) + (off ? "Załóż zbroję" : "Zdejmij zbroję"));
        if (worn == Worn.NOTHING) {
            String nothing = "Nie masz na sobie zbroi.";
            area(ARMOR, item.line(nothing).hidden(player).build(), () -> deny(WARNING + nothing));
            return;
        }
        String shown = "Widać wtedy Twój skin" + (bought() == Worn.ON ? " i rzeczy ze sklepu." : ".");
        item.line(off ? "Teraz nikt nie widzi Twojej zbroi." : shown)
                .line(SUCCESS + "Bonusy zbroi działają cały czas.")
                .action("LPM", off ? "załóż zbroję" : "zdejmij zbroję");
        area(ARMOR, item.hidden(player).build(), () -> {
            member.wardrobe.hide(!off);
            changed(Sound.ITEM_ARMOR_EQUIP_ELYTRA, off ? 1.2f : .8f);
        });
    }

    private void shopButton(Worn worn) {
        boolean off = worn == Worn.OFF;
        var item = item(Material.EMERALD)
                .name((worn == Worn.NOTHING ? MUTED : GOLD)
                        + (off ? "Załóż rzeczy ze sklepu" : "Zdejmij rzeczy ze sklepu"));
        if (worn == Worn.NOTHING) {
            String nothing = "Nie masz na sobie nic ze sklepu.";
            item.line(nothing).line("Sklep otwiera szmaragd na slocie " + (Menus.SHOP_SLOT + 1) + ".");
            area(SHOP, item.hidden(player).build(), () -> deny(WARNING + nothing));
            return;
        }
        item.line(
                        off
                                ? "Teraz nikt tu nie widzi Twoich rzeczy ze sklepu."
                                : "Znika wszystko, co nosisz za mcoiny: czapka, peleryna, aura, pety i reszta.")
                .line("Dotyczy tylko Legend. W hubie i innych grach masz je na sobie dalej.")
                .action("LPM", off ? "załóż rzeczy ze sklepu" : "zdejmij rzeczy ze sklepu");
        area(SHOP, item.hidden(player).build(), () -> {
            member.wardrobe.strip(!off);
            member.tell(
                    off
                            ? SUCCESS + "Rzeczy ze sklepu założone" + MUTED + " • znowu je widać."
                            : WARNING + "Rzeczy ze sklepu zdjęte" + MUTED
                                    + " • tylko w Legendach. Założysz je tym samym przyciskiem.");
            changed(Sound.ITEM_ARMOR_EQUIP_LEATHER, off ? 1.2f : .8f);
        });
    }

    /** The head of a column: what the set gives, where it comes from, how far the player is. */
    private ItemStack sign(ArmorSet set) {
        Wardrobe wardrobe = member.wardrobe;
        var item = item(Material.NAME_TAG).name(ArmorItems.tag(set) + set.title);
        item.line("Każda część: " + SUCCESS + String.join(", ", set.part.lines()));
        item.line("Cały komplet dodatkowo: " + SUCCESS + String.join(", ", set.full.lines()));
        item.blank();
        if (wardrobe.complete(set)) item.line(SUCCESS + "✓ Masz cały zestaw");
        else if (set == ArmorSet.GOBLIN) item.line("Wygraj pierwszy loch, a dostaniesz go w całości.");
        else
            item.line("Fragmenty: " + TEXT + wardrobe.fragments(set) + MUTED + " • część kosztuje "
                            + Wardrobe.FRAGMENTS)
                    .line("Skąd: " + TEXT + ArmorItems.source(set));
        if (owned(set) > 0 && !dressed(set))
            item.action("LPM", owned(set) == 4 ? "załóż cały komplet" : "załóż wszystkie części, które masz");
        return item.hidden(player).build();
    }

    /** Whether the player has on all they own of a set, for everybody to see. */
    private boolean dressed(ArmorSet set) {
        return !member.wardrobe.hidden() && member.wardrobe.worn(set) == owned(set);
    }

    private int owned(ArmorSet set) {
        int owned = 0;
        for (ArmorPart part : ArmorPart.values()) if (member.wardrobe.has(set, part)) owned++;
        return owned;
    }

    private ItemStack icon(ArmorSet set, ArmorPart part) {
        Wardrobe wardrobe = member.wardrobe;
        boolean has = wardrobe.has(set, part), worn = wardrobe.worn(part) == set;
        var item = item(switch (part) {
                    case HEAD -> has ? Material.IRON_HELMET : Material.GRAY_DYE;
                    case CHEST -> has ? Material.IRON_CHESTPLATE : Material.GRAY_DYE;
                    case LEGS -> has ? Material.IRON_LEGGINGS : Material.GRAY_DYE;
                    case FEET -> has ? Material.IRON_BOOTS : Material.GRAY_DYE;
                })
                .name((worn ? SUCCESS + "✓ " : "") + ArmorItems.tag(set) + set.name(part))
                .line(set.title)
                .line(SUCCESS + String.join(", ", set.part.lines()));
        item.line("Komplet " + TEXT + wardrobe.worn(set) + "/4" + MUTED + ": "
                + (wardrobe.worn(set) == 4 ? SUCCESS : MUTED) + String.join(", ", set.full.lines()));
        item.blank();
        if (worn && wardrobe.hidden()) item.line(ArmorItems.UNSEEN).action("LPM", "załóż zbroję z powrotem");
        else if (worn) item.line(SUCCESS + "Masz to na sobie.").action("LPM", "zdejmij");
        else if (has) item.action("LPM", "załóż");
        else forging(item, set, part);
        if (owned(set) > 1 && !dressed(set)) item.action("Shift+klik", "załóż wszystko z tego zestawu");
        return item.model(ArmorItems.icon(set, part, !has)).build();
    }

    /** What a part that the player does not have still needs. */
    private void forging(LegendStyle.Builder item, ArmorSet set, ArmorPart part) {
        if (set == ArmorSet.GOBLIN) {
            item.line("Wygraj pierwszy loch, a dostaniesz cały zestaw za darmo.");
            return;
        }
        int fragments = member.wardrobe.fragments(set), gems = member.roster.gems, price = set.price();
        boolean ready = member.wardrobe.ready(set, part);
        item.line("Potrzeba fragmentów: " + (ready ? SUCCESS : WARNING) + Wardrobe.FRAGMENTS + MUTED + " (masz "
                        + fragments + ")")
                .line("Koszt wykucia: " + (gems >= price ? GOLD : ERROR) + price + " ◆" + MUTED + " (masz " + gems
                        + ")");
        if (!ready) item.line("Fragmenty dają: " + TEXT + ArmorItems.source(set));
        else if (gems >= price) item.action("LPM", "wykuj i załóż za " + price + " ◆");
        else item.line(ERROR + "✗ Brakuje " + (price - gems) + " ◆");
    }

    private void dummy() {
        List<String> total = ArmorItems.lines(member.wardrobe);
        var item = item(Material.ARMOR_STAND).name(GOLD + "Twoja zbroja");
        for (String line : total) item.line(SUCCESS + line);
        if (member.satchel.armor() > 0)
            item.line("W tym +" + ArmorStat.percent(member.satchel.armor()) + " z Talizmanu zbroi.");
        if (member.wardrobe.hidden()) item.line(ArmorItems.UNSEEN);
        List<String> looks = new ArrayList<>();
        for (ArmorPart part : ArmorPart.values()) {
            ArmorSet set = member.wardrobe.worn(part);
            looks.add(set == null ? "" : set.id());
        }
        looks.add(turned ? "tyl" : "przod");
        item.model(new NamespacedKey("mchosting", "legendy/zbroja/manekin")).looks(looks);
        area(TOTAL, item.copy().hidden(player).build(), (Runnable) null);
        item.action("LPM", turned ? "pokaż przód" : "pokaż tył");
        large(DUMMY, DUMMY_CENTRE, item, () -> {
            turned = !turned;
            ping();
            open();
        });
    }

    private void choose(ArmorSet set, ArmorPart part, Click click) {
        Wardrobe wardrobe = member.wardrobe;
        if (click.shift() && owned(set) > 0) {
            wearAll(set);
            return;
        }
        if (wardrobe.worn(part) == set && !wardrobe.hidden()) {
            wardrobe.takeOff(part);
            changed(Sound.ITEM_ARMOR_EQUIP_GENERIC, .8f);
        } else if (wardrobe.wear(set, part)) changed(Sound.ITEM_ARMOR_EQUIP_NETHERITE, 1.1f);
        else forge(set, part);
    }

    private void wearAll(ArmorSet set) {
        if (dressed(set)) return;
        if (member.wardrobe.wearAll(set)) changed(Sound.ITEM_ARMOR_EQUIP_NETHERITE, 1);
    }

    private void forge(ArmorSet set, ArmorPart part) {
        Wardrobe wardrobe = member.wardrobe;
        if (!wardrobe.ready(set, part)) {
            deny(
                    set == ArmorSet.GOBLIN
                            ? WARNING + "Ten zestaw dostaniesz po wygraniu pierwszego lochu."
                            : WARNING + "Brakuje fragmentów • dają je " + ArmorItems.source(set) + ".");
            return;
        }
        int price = set.price();
        if (member.roster.gems < price) {
            deny(WARNING + "Brakuje " + (price - member.roster.gems) + " ◆ na wykucie.");
            return;
        }
        if (!wardrobe.forge(set, part)) return;
        member.roster.gems -= price;
        member.tell(ArmorItems.tag(set) + "Wykuto • " + set.name(part) + MUTED + " • "
                + String.join(", ", set.part.lines()));
        if (wardrobe.worn(set) == 4)
            member.tell(GOLD + "✦ Cały komplet • " + ArmorItems.tag(set) + set.title + MUTED + " • "
                    + String.join(", ", set.full.lines()));
        changed(Sound.BLOCK_ANVIL_USE, 1.1f);
    }

    /** The armour is different: it counts, shows on the player and is saved at once. */
    private void changed(Sound sound, float pitch) {
        if (member.wardrobe.hidden() != hidden)
            member.tell(
                    hidden
                            ? SUCCESS + "Zbroja założona" + MUTED + " • znowu ją widać."
                            : WARNING + "Zbroja zdjęta" + MUTED
                                    + " • nikt jej nie widzi, a bonusy działają. Założysz ją tym samym przyciskiem.");
        member.armorChanged();
        member.save();
        player.playSound(player.getLocation(), sound, .8f, pitch);
        open();
    }
}
