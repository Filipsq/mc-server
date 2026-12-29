package pl.mchosting.server.lowisko;

import java.util.List;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** The six bags of the fisherman, bought one after another. */
final class BagWindow extends Window {

    private static final int FIRST = 9;

    /** The columns of the bags: three to the left and three to the right of the middle. */
    private static final int[] COLUMNS = {1, 2, 3, 5, 6, 7};

    /** Slots of the big picture; it hangs in the middle one. */
    private static final int[] BIG = {18, 19, 20, 27, 28, 29, 36, 37, 38};

    private static final int MIDDLE = 28;

    private final Window before;
    private final Bag chosen;

    /** @param wanted the bag to look at, or null for the one that can be bought next */
    BagWindow(LowiskoPlugin game, Player player, Journal journal, Bag wanted, Window before) {
        super(game, player, journal);
        this.before = before;
        this.chosen = wanted != null ? wanted : journal.bag.next().orElse(journal.bag);
    }

    @Override
    Window back() {
        return before;
    }

    @Override
    String name() {
        return "Plecak";
    }

    @Override
    String under() {
        return "Razem z łódką: " + journal.room() + " " + Words.form(journal.room(), "ryba", "ryby", "ryb");
    }

    @Override
    void paint(WindowArt art) {
        for (int i = 0; i < 9; i++) {
            art.picture("pusta", 35, 7.25 + i * 18);
        }
        for (Bag bag : Bag.values()) {
            double x = 7.25 + COLUMNS[bag.ordinal()] * 18;
            RodWindow.card(art, x, bag == chosen, bag == journal.bag, bag.compareTo(journal.bag) <= 0);
        }
        art.picture("nisza", 54, 7).picture("opis", 54, 63);
        art.text(WindowArt.Size.M, 58, 68, chosen.label, WindowArt.WHITE);
        int hold = journal.hold(journal.boat);
        int most = Bag.SKRZYNIA.fish + hold;
        room(art, 69, "W plecaku", chosen.fish, journal.bag.fish, Bag.SKRZYNIA.fish);
        room(art, 78, "Z łódką", chosen.fish + hold, journal.room(), most);
        art.text(WindowArt.Size.S, 96, 68, "Plecak", WindowArt.SOFT);
        art.right(
                WindowArt.Size.S,
                96,
                165,
                chosen.ordinal() + 1 + " z " + Bag.values().length,
                chosen == journal.bag ? WindowArt.GOLD : WindowArt.WHITE);
        boolean next = journal.bag.next().filter(chosen::equals).isPresent();
        boolean rich = journal.purse.minus(chosen.price).isPresent();
        art.picture(next && rich ? "guzik_zielony" : "guzik_szary", 107, 79);
        if (next) {
            RodWindow.price(art, 124, "Kup", chosen.price, rich);
        } else {
            art.middle(WindowArt.Size.M, 113, 124, word(), WindowArt.WHITE);
        }
        art.picture("notatka", 128, 7);
        art.text(WindowArt.Size.M, 133, 13, "Masz: " + journal.bag.label, WindowArt.GOLD);
        int[] tops = {146, 156, 166};
        List<String> lines = WindowArt.lines(WindowArt.Size.S, chosen.words, 150);
        for (int i = 0; i < Math.min(tops.length, lines.size()); i++) {
            art.text(WindowArt.Size.S, tops[i], 13, lines.get(i), WindowArt.WHITE);
        }
        if (next && lines.size() < tops.length) {
            missing(art, tops[2], chosen.price);
        }
        art.text(WindowArt.Size.S, 176, 13, "Ładownię łódki powiększysz u szkutnika.", WindowArt.SOFT);
    }

    /** A bar with how many fish fit in; green is what the player does not have yet. */
    private static void room(WindowArt art, int top, String label, int value, int now, int most) {
        art.text(WindowArt.Size.S, top, 68, label, WindowArt.SOFT);
        art.picture("tor", top, 107);
        int both = Math.min(value, now) * 40 / most;
        int more = Math.max(value, now) * 40 / most;
        art.bar("pasek", top + 1, 108, both, 0x4FC4F5);
        art.bar("pasek", top + 1, 108 + both, more - both, value > now ? 0x5FE06B : 0x8A3A34);
        art.right(
                WindowArt.Size.S,
                top,
                165,
                String.valueOf(value),
                value > now ? WindowArt.GREEN : value < now ? WindowArt.RED : WindowArt.WHITE);
    }

    /** On the button of a bag that is not the next one. */
    private String word() {
        return chosen == journal.bag
                ? "Ten nosisz"
                : chosen.compareTo(journal.bag) < 0 ? "Masz większy" : "Najpierw mniejszy";
    }

    @Override
    void fill() {
        for (Bag bag : Bag.values()) {
            put(
                    FIRST + COLUMNS[bag.ordinal()],
                    icon("lowisko/mala_plecak_" + bag.id(), Material.BUNDLE, "<#ffd36b><b>" + bag.label, lore(bag)),
                    () -> look(bag));
        }
        for (int slot : BIG) {
            if (slot == MIDDLE || pictures) {
                put(
                        slot,
                        icon(
                                slot == MIDDLE ? "lowisko/duza_plecak_" + chosen.id() : "gui/blank",
                                Material.BUNDLE,
                                "<#ffd36b><b>" + chosen.label,
                                lore(chosen)),
                        null);
            }
        }
        boolean next = journal.bag.next().filter(chosen::equals).isPresent();
        button(
                49,
                53,
                next ? Material.EMERALD : Material.GRAY_DYE,
                next ? "<#6beb6b><b>Kup za " + Words.shells(chosen.price) : "<gray><b>" + word(),
                List.of(),
                this::press);
    }

    private void look(Bag bag) {
        sound(Sound.UI_BUTTON_CLICK, 1.2f);
        new BagWindow(game, player, journal, bag, before).open();
    }

    private void press() {
        if (chosen.compareTo(journal.bag) > 0
                && journal.bag.next().filter(chosen::equals).isEmpty()) {
            // They come one after another: shows the one that can be bought.
            look(journal.bag.next().orElseThrow());
            return;
        }
        Shop.Answer answer = Shop.buy(journal, chosen);
        if (answer == Shop.Answer.DONE) {
            game.cheers()
                    .say(
                            player,
                            "<#ffd36b><b>" + chosen.label,
                            "<white>Zabierzesz teraz " + journal.room() + " "
                                    + Words.form(journal.room(), "rybę", "ryby", "ryb") + "!",
                            60,
                            Cheers.Size.BIG);
        }
        bought(answer, chosen.price);
    }

    private List<String> lore(Bag bag) {
        return List.of(
                "<gray>Mieści: <white>" + Words.fish(bag.fish),
                bag == journal.bag
                        ? "<#ffc93c>★ Ten nosisz"
                        : bag.compareTo(journal.bag) < 0
                                ? "<#6beb6b>✔ Już był"
                                : "<#ffc93c>" + Words.shells(bag.price));
    }
}
