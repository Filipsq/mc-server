package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Things of which some are in use on the boat: trophies, and animals. The chosen one stands big on top with what it does, below
 * it are the places of the boat, and all there are lie in the rows of the own inventory. A click at a place puts the chosen one
 * there.
 */
abstract class ShelfWindow<E extends Enum<E>> extends TabWindow {

    /** What makes something better, and by how much. */
    record Boon(Stat stat, int value) {}

    /** The first slot of the row with the places of the boat. */
    private static final int PLACES = 36;

    /** Things in the two rows below. */
    static final int ROW = 9;

    /** The upper edges of the pictures and words of these rows, and of the lines on the plate. */
    private static final int[] CARDS = {138, 156};

    private static final int[] LINES = {50, 59, 69, 78};

    private static final int[] BIG = {9, 10, 11, 18, 19, 20, 27, 28, 29};
    private static final int MIDDLE = 19;

    final E chosen;
    private final Choice<E> order;
    private final List<Mount> places;

    /** @param order in which the player wants them on the boat */
    ShelfWindow(
            LowiskoPlugin game,
            Player player,
            Journal journal,
            Tab tab,
            E chosen,
            Choice<E> order,
            List<Mount> places) {
        super(game, player, journal, tab);
        this.chosen = chosen;
        this.order = order;
        this.places = places;
    }

    /** What one sees first: something that has no place on the boat, else the first thing on it, else the first one there is. */
    static <E extends Enum<E>> E first(Choice<E> order, int room, E otherwise) {
        List<E> all = order.all();
        return all.isEmpty() ? otherwise : all.get(all.size() > room ? room : 0);
    }

    abstract ShelfWindow<E> with(E other);

    /** What lies at one of the places of the two rows below, or null. */
    abstract E at(int place);

    abstract boolean has(E one);

    abstract String label(E one);

    abstract int colour(E one);

    /** The name of the card behind one that the player has. */
    abstract String card(E one);

    abstract List<Boon> boons(E one);

    /** One thing in a slot, dark when the player does not have it. */
    abstract ItemStack picture(E one, boolean big, String name, List<String> lore);

    /** The headline over the two rows. */
    abstract String title();

    /** Words at the right end of the rows. */
    void remarks(WindowArt art) {}

    /** At most two lines about the chosen one, below the rows. */
    abstract List<BoatWindow.Line> about();

    /** What the button says for one that has a place on the boat, and for one that waits for a place. */
    abstract String aboard();

    abstract String take();

    /** The small button beside it. */
    abstract String side();

    abstract void onSide();

    /** The place of something on the boat, or empty. */
    private Optional<Mount> place(E one) {
        int at = order.first(places.size()).indexOf(one);
        return at < 0 ? Optional.empty() : Optional.of(places.get(at));
    }

    @Override
    final void page(WindowArt art) {
        art.picture("nisza", 35, 7).picture("opis", 35, 63);
        boolean mine = has(chosen);
        art.text(WindowArt.Size.M, 39, 68, label(chosen), mine ? colour(chosen) : WindowArt.SOFT);
        if (!mine) {
            art.picture("nisza_zamek", 68, 43);
        }
        List<Boon> boons = boons(chosen);
        for (int i = 0; i < boons.size(); i++) {
            Boon boon = boons.get(i);
            art.picture("mala_cecha_" + boon.stat.id(), LINES[i] - 2, 68);
            art.text(
                    WindowArt.Size.S,
                    LINES[i],
                    79,
                    boon.stat.briefly(boon.value),
                    mine ? WindowArt.GREEN : WindowArt.SOFT);
        }
        if (boons.size() == 1) {
            List<String> words = WindowArt.lines(WindowArt.Size.S, boons.getFirst().stat.words, 97);
            for (int i = 0; i < Math.min(words.size(), LINES.length - 1); i++) {
                art.text(WindowArt.Size.S, LINES[i + 1], 68, words.get(i), WindowArt.SOFT);
            }
        }
        boat(art);
        art.picture("pol_niebieski", 107, 25);
        art.middle(WindowArt.Size.M, 113, 51.5, side(), WindowArt.WHITE);
        Optional<Mount> hangs = place(chosen);
        art.picture(mine && hangs.isEmpty() ? "guzik_zielony" : "guzik_szary", 107, 79);
        art.middle(WindowArt.Size.M, 113, 124, action(), WindowArt.WHITE);
        art.picture("notatka", 128, 7);
        art.text(WindowArt.Size.S, 132, 13, title(), WindowArt.GOLD);
        shelf(art);
        remarks(art);
        List<BoatWindow.Line> about = about();
        int[] tops = {176, 184};
        for (int i = 0; i < about.size(); i++) {
            art.text(
                    WindowArt.Size.S,
                    tops[i],
                    13,
                    about.get(i).words(),
                    about.get(i).colour());
        }
    }

    private String action() {
        return !has(chosen)
                ? "Jeszcze nie masz"
                : place(chosen).isPresent()
                        ? aboard() + ": " + place(chosen).get().label().toLowerCase(Texts.POLISH)
                        : take();
    }

    /** The places of the boat, at the right end of their row. */
    private void boat(WindowArt art) {
        art.text(WindowArt.Size.S, 92, 9, "Na Twojej łódce:", WindowArt.SOFT);
        art.text(WindowArt.Size.S, 99, 9, journal.boat.label, WindowArt.WHITE);
        List<E> used = order.first(places.size());
        for (int i = 0; i < places.size(); i++) {
            double x = 7.25 + (ROW - places.size() + i) * 18;
            if (i >= used.size()) {
                art.picture("miejsce", 89, x);
            } else {
                art.picture(used.get(i) == chosen ? "wybrana" : "tlo_" + card(used.get(i)), 89, x);
            }
        }
    }

    private void shelf(WindowArt art) {
        for (int i = 0; i < CARDS.length * ROW; i++) {
            E one = at(i);
            if (one != null) {
                int top = CARDS[i / ROW];
                double x = 7.25 + i % ROW * 18;
                art.picture(one == chosen ? "nizej_wybrana" : has(one) ? "tlo_" + card(one) : "nizej_karta", top, x);
                if (place(one).isPresent()) {
                    art.picture("na_lodce", top + 10, x + 9.5);
                }
            }
        }
    }

    @Override
    final void things() {
        for (int slot : BIG) {
            if (slot == MIDDLE) {
                put(slot, picture(chosen, true, name(chosen), lore(chosen)), null);
            } else if (pictures) {
                put(slot, icon("gui/blank", Material.PAPER, name(chosen), lore(chosen)), null);
            }
        }
        List<E> used = order.first(places.size());
        for (int i = 0; i < places.size(); i++) {
            int place = i;
            int slot = PLACES + ROW - places.size() + i;
            String label = "<#d9a066><b>" + places.get(i).label();
            put(
                    slot,
                    i < used.size()
                            ? picture(used.get(i), false, name(used.get(i)), hanging(label, used.get(i)))
                            : icon("gui/blank", Material.OAK_SIGN, label, "<gray>Wolne miejsce na łódce."),
                    () -> move(place));
        }
        for (int i = 0; i < CARDS.length * ROW; i++) {
            E one = at(i);
            if (one != null) {
                put(BELOW + i, picture(one, false, name(one), lore(one)), () -> {
                    sound(Sound.UI_BUTTON_CLICK, 1.2f);
                    with(one).open();
                });
            }
        }
        button(46, 48, Material.BOOK, "<#8fe9ff><b>" + side(), List.of(), this::onSide);
        button(49, 53, Material.EMERALD, "<#6beb6b><b>" + action(), List.of(), () -> move(places.size() - 1));
    }

    private List<String> hanging(String place, E one) {
        List<String> lore = new ArrayList<>();
        lore.add(place);
        lore.addAll(lore(one));
        if (one != chosen && has(chosen)) {
            lore.add("<#ffc93c>Kliknij, a będzie tu: <white>" + label(chosen));
        }
        return lore;
    }

    /** Puts the chosen one to a place of the boat; what was there goes where the chosen one has been. */
    private void move(int place) {
        List<E> used = order.first(places.size());
        if (place >= used.size() || used.get(place) == chosen) {
            sound(Sound.UI_BUTTON_CLICK, 0.8f);
        } else if (!has(chosen)) {
            sound(Sound.UI_BUTTON_CLICK, 1.2f);
            with(used.get(place)).open();
        } else {
            order.put(chosen, place);
            sound(Sound.ENTITY_ITEM_FRAME_ADD_ITEM, 1);
            game.save(player);
            open();
        }
    }

    private String name(E one) {
        return String.format("<#%06x><b>%s", has(one) ? colour(one) : 0xBFD8E8, label(one));
    }

    /** The lines below the name of one, wherever it lies. */
    abstract List<String> lore(E one);

    /** What it does, for the lines below a name. */
    final List<String> does(E one) {
        return boons(one).stream()
                .map(boon -> "<#8df07e>" + boon.stat.line(boon.value))
                .toList();
    }

    static <E> int count(E[] all, Predicate<E> has) {
        int count = 0;
        for (E one : all) {
            if (has.test(one)) {
                count++;
            }
        }
        return count;
    }
}
