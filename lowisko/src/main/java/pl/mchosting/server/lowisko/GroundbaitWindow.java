package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** Groundbait of the fisherman on the left, sold in packs, and on the right what it is thrown with. */
final class GroundbaitWindow extends Window {

    private static final int FIRST = 9;

    /** The column of the first tool to buy; before it one stays empty. */
    private static final int TOOLS = 6;

    /** Slots of the big picture; it hangs in the middle one. */
    private static final int[] BIG = {18, 19, 20, 27, 28, 29, 36, 37, 38};

    private static final int MIDDLE = 28;

    /** Below everything that is told about a kind. */
    static final String HELPS = "Rzuć na morze. Pomaga też kolegom obok.";

    private final Window before;

    /** Either a kind or a tool is chosen; the other one is null. */
    private final Groundbait kind;

    private final Thrower tool;

    /** Without a kind and a tool to look at it is the kind that is thrown next. */
    GroundbaitWindow(LowiskoPlugin game, Player player, Journal journal, Groundbait kind, Thrower tool, Window before) {
        super(game, player, journal);
        this.before = before;
        this.kind = kind == null && tool == null ? journal.pantry.chosen : kind;
        this.tool = tool;
    }

    @Override
    Window back() {
        return before;
    }

    @Override
    String name() {
        return "Zanęta";
    }

    @Override
    String under() {
        return "Rzucasz: " + journal.pantry.thrower.label;
    }

    private static List<Thrower> tools() {
        return List.of(Thrower.PROCA, Thrower.RAKIETA, Thrower.LODKA);
    }

    @Override
    void paint(WindowArt art) {
        Pantry pantry = journal.pantry;
        for (int i = 0; i < 9; i++) {
            art.picture("pusta", 35, 7.25 + i * 18);
        }
        for (Groundbait one : Groundbait.values()) {
            boolean some = pantry.left(one) > 0;
            RodWindow.card(art, 7.25 + one.ordinal() * 18, one == kind, some && one == pantry.chosen, some);
        }
        for (Thrower one : tools()) {
            RodWindow.card(
                    art,
                    7.25 + (TOOLS + tools().indexOf(one)) * 18,
                    one == tool,
                    one == pantry.thrower,
                    pantry.throwers.contains(one));
        }
        art.picture("nisza", 54, 7).picture("opis", 54, 63).picture("notatka", 128, 7);
        if (kind != null) {
            kind(art);
        } else {
            tool(art);
        }
    }

    private void kind(WindowArt art) {
        Pantry pantry = journal.pantry;
        art.text(WindowArt.Size.M, 58, 68, kind.label, kind.colour);
        gives(art, 69, "Szczęście", kind.luck, Groundbait.HALIBUT.luck);
        gives(art, 78, "Szybkość", kind.speed, Groundbait.HALIBUT.speed);
        gives(art, 87, "Duże ryby", kind.heft, Groundbait.HALIBUT.heft);
        int left = pantry.left(kind);
        art.text(WindowArt.Size.S, 96, 68, "Masz", WindowArt.SOFT);
        art.right(
                WindowArt.Size.S,
                96,
                165,
                left + " " + Words.form(left, "porcję", "porcje", "porcji"),
                left > 0 ? WindowArt.GOLD : WindowArt.WHITE);
        boolean many = left + Pantry.PACK > Pantry.MOST;
        long price = Shop.pack(kind);
        boolean rich = journal.purse.minus(price).isPresent();
        art.picture(rich && !many ? "guzik_zielony" : "guzik_szary", 107, 79);
        if (many) {
            art.middle(WindowArt.Size.M, 113, 124, "Masz pełno", WindowArt.WHITE);
        } else {
            RodWindow.price(art, 124, Pantry.PACK + " za", price, rich);
        }
        if (left > 0 && kind != pantry.chosen) {
            art.picture("pol_niebieski", 107, 25);
            art.middle(WindowArt.Size.M, 113, 51.5, "Użyj", WindowArt.WHITE);
        }
        words(art, best(journal, kind), kind.words, HELPS);
    }

    private void tool(WindowArt art) {
        Pantry pantry = journal.pantry;
        art.text(WindowArt.Size.M, 58, 68, tool.label, WindowArt.WHITE);
        tells(art, 69, "Doleci na", tool.reach + " kratek");
        tells(art, 78, "Kółko ma", wide(tool) + " kratek");
        tells(art, 87, "Działa", Groundbaits.clock(tool.seconds) + " min");
        tells(art, 96, "Bierze", tool.portions + " " + Words.form(tool.portions, "porcję", "porcje", "porcji"));
        boolean mine = pantry.throwers.contains(tool);
        boolean next = !mine && pantry.throwers.contains(Thrower.values()[tool.ordinal() - 1]);
        boolean rich = journal.purse.minus(tool.price).isPresent();
        art.picture(
                mine
                        ? tool == pantry.thrower ? "guzik_szary" : "guzik_niebieski"
                        : next && rich ? "guzik_zielony" : "guzik_szary",
                107,
                79);
        if (next) {
            RodWindow.price(art, 124, "Kup", tool.price, rich);
        } else {
            art.middle(WindowArt.Size.M, 113, 124, word(), WindowArt.WHITE);
        }
        words(art, "Czym rzucasz?", tool.words, "Ręką rzucasz na 10 kratek, kółko ma 8.");
    }

    /** Where a kind pays best. An island that the player has never seen keeps its name for itself. */
    static String best(Journal journal, Groundbait one) {
        return "Dobra koło " + (Voyage.knows(journal, one.island()) ? one.island().of : "dalszej wyspy");
    }

    /** From one side of the circle to the other: "11" and not "11.0". */
    private static String wide(Thrower tool) {
        double wide = 2 * tool.radius;
        return wide == Math.rint(wide) ? String.valueOf((int) wide) : String.format(Locale.ROOT, "%.1f", wide);
    }

    private static void gives(WindowArt art, int top, String label, int value, int most) {
        art.text(WindowArt.Size.S, top, 68, label, WindowArt.SOFT);
        art.picture("tor_krotki", top, 107);
        art.bar("pasek", top + 1, 108, value * 31 / most, 0x5FE06B);
        art.right(WindowArt.Size.S, top, 165, "+" + value + "%", value > 0 ? WindowArt.GREEN : WindowArt.SOFT);
    }

    private static void tells(WindowArt art, int top, String label, String value) {
        art.text(WindowArt.Size.S, top, 68, label, WindowArt.SOFT);
        art.right(WindowArt.Size.S, top, 165, value, WindowArt.WHITE);
    }

    private static void words(WindowArt art, String above, String words, String below) {
        art.text(WindowArt.Size.M, 133, 13, above, WindowArt.GOLD);
        int[] tops = {146, 156, 166};
        List<String> lines = WindowArt.lines(WindowArt.Size.S, words, 150);
        for (int i = 0; i < Math.min(tops.length, lines.size()); i++) {
            art.text(WindowArt.Size.S, tops[i], 13, lines.get(i), WindowArt.WHITE);
        }
        art.text(WindowArt.Size.S, 176, 13, below, WindowArt.SOFT);
    }

    /** On the button of a tool that cannot be bought now. */
    private String word() {
        return tool == journal.pantry.thrower
                ? "Tym rzucasz"
                : journal.pantry.throwers.contains(tool) ? "Wybierz" : "Najpierw tańsza";
    }

    @Override
    void fill() {
        for (Groundbait one : Groundbait.values()) {
            put(
                    FIRST + one.ordinal(),
                    icon("lowisko/mala_zaneta_" + one.id(), Groundbaits.material(one), one.coloured(), lore(one)),
                    () -> look(one, null));
        }
        for (Thrower one : tools()) {
            put(
                    FIRST + TOOLS + tools().indexOf(one),
                    icon("lowisko/mala_rzut_" + one.id(), plain(one), "<#ffd36b><b>" + one.label, lore(one)),
                    () -> look(null, one));
        }
        for (int slot : BIG) {
            if (slot == MIDDLE || pictures) {
                String big = kind != null ? "lowisko/duza_zaneta_" + kind.id() : "lowisko/duza_rzut_" + tool.id();
                put(
                        slot,
                        icon(
                                slot == MIDDLE ? big : "gui/blank",
                                kind != null ? Groundbaits.material(kind) : plain(tool),
                                kind != null ? kind.coloured() : "<#ffd36b><b>" + tool.label,
                                kind != null ? lore(kind) : lore(tool)),
                        null);
            }
        }
        if (kind != null && journal.pantry.left(kind) > 0 && kind != journal.pantry.chosen) {
            button(46, 48, Material.LIME_DYE, "<#8fe9ff><b>Tej używaj", List.of(), () -> {
                journal.pantry.chosen = kind;
                game.save(player);
                sound(Sound.ITEM_ARMOR_EQUIP_LEATHER, 1.2f);
                open();
            });
        }
        button(
                49,
                53,
                Material.EMERALD,
                kind != null
                        ? "<#6beb6b><b>Kup " + Pantry.PACK + " porcji za " + Words.shells(Shop.pack(kind))
                        : "<#6beb6b><b>" + (tool.price > 0 ? Words.shells(tool.price) : tool.label),
                List.of(),
                this::press);
    }

    private static Material plain(Thrower tool) {
        return switch (tool) {
            case REKA -> Material.WHEAT;
            case PROCA -> Material.BOW;
            case RAKIETA -> Material.FIREWORK_ROCKET;
            case LODKA -> Material.OAK_BOAT;
        };
    }

    private void look(Groundbait one, Thrower other) {
        sound(Sound.UI_BUTTON_CLICK, 1.2f);
        new GroundbaitWindow(game, player, journal, one, other, before).open();
    }

    private void press() {
        if (kind != null) {
            bought(Shop.buy(journal, kind), Shop.pack(kind));
            return;
        }
        Pantry pantry = journal.pantry;
        if (pantry.throwers.contains(tool)) {
            // A click at the tool in use puts it away: the hand is there again for a small circle.
            pantry.thrower = tool == pantry.thrower ? Thrower.REKA : tool;
            game.save(player);
            sound(Sound.ITEM_ARMOR_EQUIP_LEATHER, 1.2f);
            open();
            return;
        }
        Shop.Answer answer = Shop.buy(journal, tool);
        if (answer == Shop.Answer.NOT_SOLD) {
            look(
                    null,
                    tools().stream()
                            .filter(one -> !pantry.throwers.contains(one))
                            .findFirst()
                            .orElseThrow());
            return;
        }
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
            lore.add("<#6beb6b>✔ Masz " + left + " " + Words.form(left, "porcję", "porcje", "porcji"));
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
