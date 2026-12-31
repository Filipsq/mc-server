package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Groundbait, sold in packs, and below it what it is thrown with: from the bare hand to a little boat. */
final class GroundbaitWindow extends TackleWindow {

    /** The place of the hand, below the first kind. */
    private static final int TOOLS = 9;

    /** Below everything that is told about a kind. */
    static final String HELPS = "Rzuć na morze. Pomaga też kolegom obok.";

    /** Either a kind or a tool is chosen; the other one is null. */
    private final Groundbait kind;

    private final Thrower tool;

    /** Without a kind and a tool to look at it is the kind that is thrown next. */
    GroundbaitWindow(
            LowiskoPlugin game, Player player, Journal journal, Counter counter, Groundbait kind, Thrower tool) {
        super(game, player, journal, counter, Tab.ZANETA);
        this.kind = kind == null && tool == null ? journal.pantry.chosen : kind;
        this.tool = tool;
    }

    @Override
    void page(WindowArt art) {
        Pantry pantry = journal.pantry;
        if (kind != null) {
            kind(art);
        } else {
            tool(art);
        }
        header(art, "Rzucasz: " + pantry.chosen.label, "");
        for (Groundbait one : Groundbait.values()) {
            boolean some = pantry.left(one) > 0;
            Shelf.counted(
                    art,
                    one.ordinal(),
                    one == kind,
                    some ? one == pantry.chosen ? Shelf.Mark.USED : Shelf.Mark.OWNED : Shelf.Mark.OFFERED);
        }
        for (Thrower one : Thrower.values()) {
            Shelf.low(art, TOOLS + one.ordinal(), one == tool, mark(one));
        }
        art.text(WindowArt.Size.S, 144, beside(Groundbait.values().length), "Co rzucasz", WindowArt.SOFT);
        art.text(WindowArt.Size.S, 162, beside(Thrower.values().length), "Czym rzucasz", WindowArt.SOFT);
        art.text(WindowArt.Size.S, 176, 13, kind != null ? HELPS : flies(pantry.thrower), WindowArt.WHITE);
        art.text(WindowArt.Size.S, 184, 13, farther(pantry), WindowArt.SOFT);
    }

    /** Where the words about a row of things begin, right behind the last of them. */
    private static int beside(int things) {
        return 11 + things * 18;
    }

    private Shelf.Mark mark(Thrower one) {
        Pantry pantry = journal.pantry;
        if (one == pantry.thrower) {
            return Shelf.Mark.USED;
        }
        return pantry.throwers.contains(one) ? Shelf.Mark.OWNED : next(one) ? Shelf.Mark.NEXT : Shelf.Mark.LOCKED;
    }

    /** Whether a tool can be bought now: every one comes after the one before it. */
    private boolean next(Thrower one) {
        return !journal.pantry.throwers.contains(one)
                && journal.pantry.throwers.contains(Thrower.values()[one.ordinal() - 1]);
    }

    /** What one can do with a tool. */
    static String flies(Thrower thrower) {
        return "Dolecisz na " + thrower.reach + " kratek, kółko ma " + wide(thrower) + ".";
    }

    /** What the next tool would do. */
    static String farther(Pantry pantry) {
        return Arrays.stream(Thrower.values())
                .filter(one -> !pantry.throwers.contains(one))
                .findFirst()
                .map(one -> one.label + " doleci na " + one.reach + " kratek.")
                .orElse("Dalej już się nie da.");
    }

    private void kind(WindowArt art) {
        plate(art, kind.label, kind.colour);
        if (kind.calms()) {
            gives(art, 50, "Siła", "+" + kind.calm, kind.calm, kind.calm);
            gives(art, 59, "Szczęście", kind.luck, Groundbait.HALIBUT.luck);
            gives(art, 69, "Szybkość", kind.speed, Groundbait.HALIBUT.speed);
        } else {
            gives(art, 50, "Szczęście", kind.luck, Groundbait.HALIBUT.luck);
            gives(art, 59, "Szybkość", kind.speed, Groundbait.HALIBUT.speed);
            gives(art, 69, "Duże ryby", kind.heft, Groundbait.HALIBUT.heft);
        }
        int left = journal.pantry.left(kind);
        row(art, 78, "Masz", portions(left), left > 0 ? WindowArt.GOLD : WindowArt.WHITE);
        words(art, best(journal, kind) + ".", kind.words);
    }

    private void tool(WindowArt art) {
        plate(art, tool.label, WindowArt.WHITE);
        row(art, 50, "Doleci na", tool.reach + " kratek", WindowArt.WHITE);
        row(art, 59, "Kółko ma", wide(tool) + " kratek", WindowArt.WHITE);
        row(art, 69, "Działa", Groundbaits.clock(tool.seconds) + " min", WindowArt.WHITE);
        row(art, 78, "Bierze", portions(tool.portions), WindowArt.WHITE);
        words(art, "", tool.words);
    }

    static String portions(int count) {
        return count + " " + Words.form(count, "porcję", "porcje", "porcji");
    }

    /** Where a kind pays best. An island that the player has never seen keeps its name for itself. */
    static String best(Journal journal, Groundbait one) {
        if (one.calms()) {
            return "Na duże i wielkie ryby";
        }
        return "Dobra koło " + (Voyage.knows(journal, one.island) ? one.island.of : "dalszej wyspy");
    }

    /** From one side of the circle to the other: "11" and not "11.0". */
    private static String wide(Thrower tool) {
        double wide = 2 * tool.radius;
        return wide == Math.rint(wide) ? String.valueOf((int) wide) : String.format(Locale.ROOT, "%.1f", wide);
    }

    private static void gives(WindowArt art, int top, String label, int value, int most) {
        gives(art, top, label, "+" + value + "%", value, most);
    }

    private static void gives(WindowArt art, int top, String label, String shown, int value, int most) {
        art.text(WindowArt.Size.S, top, 68, label, WindowArt.SOFT);
        art.picture("tor_krotki", top, 107);
        art.bar("pasek", top + 1, 108, value * 31 / most, 0x5FE06B);
        art.right(WindowArt.Size.S, top, 165, shown, value > 0 ? WindowArt.GREEN : WindowArt.SOFT);
    }

    @Override
    List<Button> buttons() {
        return kind != null ? packs() : tools();
    }

    private List<Button> packs() {
        List<Button> buttons = new ArrayList<>();
        int left = journal.pantry.left(kind);
        boolean other = left > 0 && kind != journal.pantry.chosen;
        if (other) {
            buttons.add(new Button(
                    Button.Place.LEFT,
                    Button.Look.NIEBIESKI,
                    "Użyj",
                    List.of("Tę rzucisz następnym razem."),
                    this::use));
        }
        Button.Place place = other ? Button.Place.RIGHT : Button.Place.ALL;
        long price = Shop.pack(kind);
        if (!counter.sells()) {
            buttons.add(Button.closed(
                    place,
                    left > 0 && !other ? "Tę rzucasz" : ELSEWHERE,
                    List.of("Cena: " + Words.shells(price) + " za " + portions(Pantry.PACK), "Ma ją też rybak.")));
        } else if (left + Pantry.PACK > Pantry.MOST) {
            buttons.add(Button.closed(place, "Masz pełno", List.of()));
        } else {
            buttons.add(buys(
                    place,
                    Pantry.PACK + " za",
                    price,
                    List.of("Dostaniesz " + portions(Pantry.PACK) + "."),
                    () -> bought(Shop.buy(journal, kind), price)));
        }
        return buttons;
    }

    private List<Button> tools() {
        Button.Place place = Button.Place.ALL;
        Pantry pantry = journal.pantry;
        if (tool == pantry.thrower) {
            return List.of(Button.closed(place, "Tym rzucasz", List.of()));
        }
        if (pantry.throwers.contains(tool)) {
            return List.of(new Button(place, Button.Look.NIEBIESKI, "Rzucaj tym", List.of(), this::use));
        }
        if (!next(tool)) {
            Thrower first = Arrays.stream(Thrower.values())
                    .filter(this::next)
                    .findFirst()
                    .orElseThrow();
            return List.of(new Button(
                    place,
                    Button.Look.SZARY,
                    "Najpierw: " + first.label,
                    List.of("Cena tego: " + Words.shells(tool.price)),
                    () -> look(null, first)));
        }
        if (!counter.sells()) {
            return List.of(Button.closed(place, ELSEWHERE, List.of("Cena: " + Words.shells(tool.price))));
        }
        return List.of(buys(place, "Kup", tool.price, List.of(), this::buy));
    }

    @Override
    void things() {
        for (Groundbait one : Groundbait.values()) {
            low(one.ordinal(), counted(one), () -> look(one, null));
        }
        for (Thrower one : Thrower.values()) {
            low(TOOLS + one.ordinal(), picture("mala_", one), () -> look(null, one));
        }
        niche(
                kind != null
                        ? icon(
                                "lowisko/duza_zaneta_" + kind.id(),
                                Groundbaits.material(kind),
                                kind.coloured(),
                                lore(kind))
                        : picture("duza_", tool),
                null);
    }

    /** A kind with the number of portions on it. */
    private ItemStack counted(Groundbait one) {
        ItemStack item = icon("lowisko/mala_zaneta_" + one.id(), Groundbaits.material(one), one.coloured(), lore(one));
        item.editMeta(meta -> meta.setMaxStackSize(Pantry.MOST));
        item.setAmount(Math.clamp(journal.pantry.left(one), 1, Pantry.MOST));
        return item;
    }

    private ItemStack picture(String size, Thrower one) {
        return icon("lowisko/" + size + "rzut_" + one.id(), plain(one), "<#ffd36b><b>" + one.label, lore(one));
    }

    private static Material plain(Thrower tool) {
        return switch (tool) {
            case REKA -> Material.WHEAT_SEEDS;
            case PROCA -> Material.BOW;
            case RAKIETA -> Material.FIREWORK_ROCKET;
            case LODKA -> Material.OAK_BOAT;
        };
    }

    private void look(Groundbait one, Thrower other) {
        sound(Sound.UI_BUTTON_CLICK, 1.2f);
        new GroundbaitWindow(game, player, journal, counter, one, other).open();
    }

    /** From now on this one is thrown, or this is thrown with. */
    private void use() {
        if (kind != null) {
            journal.pantry.chosen = kind;
        } else {
            journal.pantry.thrower = tool;
        }
        game.save(player);
        sound(Sound.ITEM_ARMOR_EQUIP_LEATHER, 1.2f);
        open();
    }

    private void buy() {
        Shop.Answer answer = Shop.buy(journal, tool);
        if (answer == Shop.Answer.DONE) {
            game.cheers()
                    .say(
                            player,
                            "<#ffd36b><b>" + tool.label,
                            "<white>Teraz rzucisz zanętę na <yellow>" + tool.reach + " kratek<white>!",
                            60,
                            Cheers.Size.BIG);
        }
        bought(answer, tool.price);
    }

    private List<String> lore(Groundbait one) {
        List<String> lore = new ArrayList<>();
        lore.add(Groundbaits.works(one));
        lore.add("<gray>" + best(journal, one));
        int left = journal.pantry.left(one);
        if (left > 0) {
            lore.add("<#6beb6b>✔ Masz " + portions(left));
        }
        lore.add("<#ffc93c>" + Pantry.PACK + " porcji za " + Words.shells(Shop.pack(one)));
        return lore;
    }

    private List<String> lore(Thrower one) {
        return List.of(
                "<gray>Doleci na <white>" + one.reach + "</white> kratek, kółko ma <white>" + wide(one),
                "<gray>Zanęta działa <white>" + Groundbaits.clock(one.seconds) + " min",
                journal.pantry.throwers.contains(one)
                        ? one == journal.pantry.thrower ? "<#ffc93c>★ Tym rzucasz" : "<#6beb6b>✔ Masz"
                        : "<#ffc93c>" + Words.shells(one.price));
    }
}
