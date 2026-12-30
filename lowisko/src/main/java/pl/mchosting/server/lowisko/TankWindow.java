package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** The aquarium: the net on the left, the water on the right, and a click moves a fish to the other side. */
final class TankWindow extends Window {

    private static final int FIRST = 9;
    private static final int ROWS = 4;
    private static final int WIDE = 4;
    private static final int SHOWN = ROWS * WIDE;

    /** Where the right half begins. */
    private static final int RIGHT = 5;

    private final int left;
    private final int right;
    private final List<Catch> net;
    private final List<Catch> tank;

    /**
     * @param left the page of the net
     * @param right the page of the aquarium
     */
    TankWindow(LowiskoPlugin game, Player player, Journal journal, int left, int right) {
        super(game, player, journal);
        this.net = sorted(journal.net);
        this.tank = sorted(journal.home.fish);
        this.left = Math.clamp(left, 0, last(net));
        this.right = Math.clamp(right, 0, last(tank));
    }

    private static List<Catch> sorted(List<Catch> fish) {
        List<Catch> sorted = new ArrayList<>(fish);
        sorted.sort(Aquarium.DEAREST);
        return sorted;
    }

    private static int last(List<Catch> fish) {
        return Math.max(0, (fish.size() - 1) / SHOWN);
    }

    @Override
    String name() {
        return "Akwarium";
    }

    @Override
    String under() {
        return "W plecaku: " + net.size() + " z " + journal.room();
    }

    @Override
    Window back() {
        return new HomeWindow(game, player, journal);
    }

    @Override
    void paint(WindowArt art) {
        art.right(WindowArt.Size.S, 23, 167, "W wodzie: " + tank.size() + " z " + journal.home.room(), 0x8FE9FF);
        cards(art, net, left, 0);
        cards(art, tank, right, RIGHT);
        art.turns(25, left > 0, left < last(net));
        boolean better = !net.isEmpty();
        art.picture(better ? "pol_zielony" : "pol_szary", 107, 61);
        art.middle(WindowArt.Size.M, 113, 87.5, "Najlepsze", WindowArt.WHITE);
        art.turns(133, right > 0, right < last(tank));
        art.picture("notatka", 128, 7);
        art.text(
                WindowArt.Size.M,
                133,
                13,
                "Bilety: " + Aquarium.shown(Aquarium.rate(journal.home)) + " muszelki na sekundę",
                WindowArt.GOLD);
        art.text(WindowArt.Size.S, 146, 13, "Kliknij rybę po lewej: wpływa do wody.", WindowArt.WHITE);
        art.text(WindowArt.Size.S, 156, 13, "Kliknij rybę po prawej: wraca do plecaka.", WindowArt.WHITE);
        art.text(WindowArt.Size.S, 166, 13, "Rzadkie ryby i mutacje to więcej gości.", WindowArt.WHITE);
        art.text(
                WindowArt.Size.S,
                176,
                13,
                "Bez Ciebie goście płacą do " + HomeWindow.hours(Stage.of(Math.max(1, journal.home.stage)).minutes)
                        + ".",
                WindowArt.SOFT);
    }

    private static void cards(WindowArt art, List<Catch> fish, int page, int column) {
        for (int i = 0; i < SHOWN; i++) {
            int at = page * SHOWN + i;
            String card =
                    at < fish.size() ? "karta_" + fish.get(at).rarity().name().toLowerCase(Locale.ROOT) : "pusta";
            art.picture(card, 35 + i / WIDE * 18, 7.25 + (column + i % WIDE) * 18);
        }
    }

    @Override
    void fill() {
        for (int i = 0; i < SHOWN; i++) {
            int row = FIRST + i / WIDE * 9 + i % WIDE;
            int at = left * SHOWN + i;
            if (at < net.size()) {
                put(row, fish(net.get(at), "<#6beb6b>Kliknij: wpuść do akwarium"), () -> move(net.get(at), true));
            }
            int other = right * SHOWN + i;
            if (other < tank.size()) {
                put(
                        row + RIGHT,
                        fish(tank.get(other), "<yellow>Kliknij: weź do plecaka"),
                        () -> move(tank.get(other), false));
            }
        }
        if (tank.isEmpty() && !net.isEmpty() && !journal.schooling.course().over()) {
            put(40, icon("legendy/samouczek/strzalka", Material.ARROW, "<#6beb6b><b>Wpuść najlepsze"), this::best);
        }
        String bag = "<gray>Strona " + (left + 1) + " z " + (last(net) + 1);
        String water = "<gray>Strona " + (right + 1) + " z " + (last(tank) + 1);
        page(46, "Plecak: wcześniejsze", bag, left - 1, right, left > 0);
        page(47, "Plecak: dalsze", bag, left + 1, right, left < last(net));
        page(52, "Akwarium: wcześniejsze", water, left, right - 1, right > 0);
        page(53, "Akwarium: dalsze", water, left, right + 1, right < last(tank));
        button(
                48,
                50,
                Material.PUFFERFISH_BUCKET,
                "<#6beb6b><b>Wpuść najlepsze",
                List.of("<gray>W wodzie zostają te ryby,", "<gray>które razem zarabiają najwięcej."),
                this::best);
    }

    private void best() {
        if (Aquarium.best(journal)) {
            sound(Sound.ITEM_BUCKET_EMPTY_FISH, 1);
            changed();
        } else {
            sound(Sound.UI_BUTTON_CLICK, 0.8f);
            player.sendActionBar(Texts.text("<yellow>Najlepsze ryby już pływają."));
        }
    }

    private void page(int slot, String name, String now, int left, int right, boolean there) {
        put(
                slot,
                icon("gui/blank", Material.ARROW, "<#8fe9ff><b>" + name, now),
                there
                        ? () -> {
                            sound(Sound.UI_BUTTON_CLICK, 1.2f);
                            new TankWindow(game, player, journal, left, right).open();
                        }
                        : null);
    }

    private ItemStack fish(Catch fish, String press) {
        return NetWindow.fish(
                journal,
                pictures,
                fish,
                "<gray>Zarabia: <#ffc93c>" + Aquarium.shown(Aquarium.rate(fish)) + " muszelki na sekundę",
                press);
    }

    private void move(Catch fish, boolean in) {
        if (in ? Aquarium.put(journal, fish) : Aquarium.take(journal, fish)) {
            sound(in ? Sound.ITEM_BUCKET_EMPTY_FISH : Sound.ITEM_BUCKET_FILL_FISH, 1.1f);
            changed();
            return;
        }
        sound(Sound.ENTITY_VILLAGER_NO, 1);
        player.sendActionBar(Texts.text(
                in ? "<yellow>Akwarium jest pełne. Rozbuduj dom." : "<yellow>Plecak jest pełny. Sprzedaj ryby."));
    }

    /** Several clicks may follow quickly: the same window again without the pause against double clicks. */
    private void changed() {
        game.save(player);
        new TankWindow(game, player, journal, left, right).follow(this);
    }
}
