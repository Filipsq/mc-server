package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The fisherman buys fish: one big button for all without a star, below it everything that is on board. A click gives a fish a
 * star or takes it away. He also sells bags and groundbait. On the way ({@link Counter#BAG}) one sees the same fish, and nobody
 * is there who buys them.
 */
final class NetWindow extends Window {

    private static final int FIRST = 27;
    private static final int SHOWN = 18;

    /** About the fish with a pot on them. */
    static final String COOK = "Te z garnkiem czekają na karczmarza.";

    private static final int COOKS = 0xFFB35C;

    final Counter counter;
    private final int page;
    private final List<Catch> fish;

    NetWindow(LowiskoPlugin game, Player player, Journal journal, Counter counter, int page) {
        super(game, player, journal);
        this.counter = counter;
        this.fish = dearest(journal);
        this.page = Math.clamp(page, 0, last());
    }

    /** All fish on board, the best first. */
    static List<Catch> dearest(Journal journal) {
        List<Catch> fish = new ArrayList<>(journal.net);
        fish.sort(Comparator.comparingLong(Catch::value).reversed());
        return fish;
    }

    /** The page on which one of these fish is. */
    static int page(int fish) {
        return fish / SHOWN;
    }

    private int last() {
        return page(Math.max(0, fish.size() - 1));
    }

    @Override
    Window back() {
        return counter.before();
    }

    @Override
    String name() {
        return counter.sells() ? "Rybak" : "Moje ryby";
    }

    @Override
    String under() {
        return "Ryby: " + fish.size() + " z " + journal.room() + WindowArt.page(page, last());
    }

    /** How many the fisherman does not get. */
    private int stay() {
        return (int) fish.stream().filter(Catch::stays).count();
    }

    /** Some of them wait for the cook of the tavern. */
    private boolean ordered() {
        return fish.stream().anyMatch(one -> one.ordered());
    }

    @Override
    void paint(WindowArt art) {
        int count = fish.size() - stay();
        art.picture(count > 0 && counter.sells() ? "wielki_zielony" : "wielki_szary", 35, 7);
        art.middle(WindowArt.Size.L, 40, 88, headline(count), WindowArt.WHITE);
        if (count > 0) {
            String brings = "+" + Market.number(Shop.worth(journal));
            double width = WindowArt.width(WindowArt.Size.L, brings) + 13;
            art.picture("muszelka", 55, 88 - width / 2);
            art.text(WindowArt.Size.L, 56, 88 - width / 2 + 13, brings, 0xFFF3B0);
        } else {
            art.middle(
                    WindowArt.Size.L,
                    56,
                    88,
                    fish.isEmpty() ? "Złów coś!" : ordered() ? "Reszta czeka" : "Same z gwiazdką",
                    0xBFCBD6);
        }
        for (int i = 0; i < SHOWN; i++) {
            int at = page * SHOWN + i;
            int top = 71 + i / 9 * 18;
            double x = 7.25 + i % 9 * 18;
            if (at >= fish.size()) {
                art.picture("pusta", top, x);
                continue;
            }
            Catch one = fish.get(at);
            art.picture("karta_" + one.rarity().name().toLowerCase(Locale.ROOT), top, x);
            if (one.stays()) {
                art.picture(one.ordered() ? "dla_kucharza" : "w_rece", top + 10, x + 8.75);
            }
        }
        if (counter.sells()) {
            art.picture(journal.bag.next().filter(this::rich).isPresent() ? "pol_zloty" : "pol_niebieski", 107, 25);
            art.middle(WindowArt.Size.M, 113, 51.5, "Plecak", WindowArt.WHITE);
            art.picture(
                    journal.pantry.empty()
                                    && journal.purse
                                            .minus(Shop.pack(Groundbait.OKRUSZKI))
                                            .isPresent()
                            ? "pol_zloty"
                            : "pol_niebieski",
                    107,
                    79);
            art.middle(WindowArt.Size.M, 113, 105.5, "Zanęta", WindowArt.WHITE);
        }
        if (last() > 0) {
            art.turns(133, page > 0, page < last());
        }
        art.picture("notatka", 128, 7);
        art.text(WindowArt.Size.M, 133, 13, "Kliknij rybę, by ją zatrzymać", WindowArt.GOLD);
        art.text(WindowArt.Size.S, 146, 13, "Ryb z gwiazdką rybak nie weźmie.", WindowArt.WHITE);
        art.text(WindowArt.Size.S, 156, 13, "Zostaną z Tobą, na przykład do akwarium.", WindowArt.WHITE);
        art.text(
                WindowArt.Size.S,
                166,
                13,
                ordered() ? COOK : "Im rzadsza i cięższa, tym lepsza cena.",
                ordered() ? COOKS : WindowArt.SOFT);
        int extra = Shop.extra(journal);
        art.text(
                WindowArt.Size.S,
                176,
                13,
                extra == 0 ? "Ładownia z lodem: lepsze ceny." : "Tobie płaci zawsze o " + extra + "% więcej.",
                extra == 0 ? WindowArt.SOFT : WindowArt.GREEN);
    }

    /** What the big button does, or what the fish are worth where nobody buys them. */
    private String headline(int count) {
        if (count == 0) {
            return "Nic do sprzedania";
        }
        return counter.sells()
                ? "Sprzedaj " + count + " " + Words.form(count, "rybę", "ryby", "ryb")
                : "Rybak da za " + count + " " + Words.form(count, "rybę", "ryby", "ryb");
    }

    private boolean rich(Bag bag) {
        return enough(bag.price);
    }

    @Override
    void fill() {
        int count = fish.size() - stay();
        List<String> lore = count == 0
                ? List.of("<gray>Zarzuć wędkę i wróć z rybami.")
                : List.of(
                        "<white>" + Words.fish(count) + " <#ffc93c>za " + Words.shells(Shop.worth(journal)),
                        "<gray>Ryby z gwiazdką zostają z Tobą",
                        "<gray>i nikt Ci ich nie wyrwie.");
        if (counter.sells()) {
            button(9, 26, Material.EMERALD, "<#6beb6b><b>Sprzedaj ryby", lore, count == 0 ? null : this::sell);
        }
        if (counter.sells()
                && count > 0
                && (game.lessons().teaches(player) || game.lessons().guides(player) && journal.full())) {
            put(4, icon("legendy/samouczek/strzalka", Material.ARROW, "<#6beb6b><b>Sprzedaj ryby"), this::sell);
        }
        for (int i = 0; i < SHOWN && page * SHOWN + i < fish.size(); i++) {
            Catch one = fish.get(page * SHOWN + i);
            put(FIRST + i, fish(journal, pictures, one, star(one)), () -> toggle(one));
        }
        if (counter.sells()) {
            button(
                    46,
                    48,
                    Material.CHEST,
                    "<#ffd36b><b>Plecak",
                    List.of("<gray>Masz: <white>" + journal.bag.label, "<gray>W większym zmieści się więcej ryb."),
                    () -> go(new BagWindow(game, player, journal, null, this)));
            button(
                    49,
                    51,
                    Material.WHEAT,
                    "<#ffd36b><b>Zanęta",
                    List.of("<gray>Rzuć ją na wodę, a wezmą lepsze ryby."),
                    () -> go(new GroundbaitWindow(game, player, journal, new Counter(true, this), null, null)));
        }
        if (last() > 0) {
            turn(52, "Droższe ryby", page - 1);
            turn(53, "Tańsze ryby", page + 1);
        }
    }

    private static String star(Catch fish) {
        return fish.ordered()
                ? "<yellow>Kliknij: sprzedasz ją z innymi"
                : fish.star() ? "<yellow>Kliknij: zdejmij gwiazdkę" : "<yellow>Kliknij: daj gwiazdkę, zostanie z Tobą";
    }

    private void turn(int slot, String name, int to) {
        put(
                slot,
                icon("gui/blank", Material.ARROW, "<#8fe9ff><b>" + name),
                to < 0 || to > last() ? null : () -> go(new NetWindow(game, player, journal, counter, to)));
    }

    private void go(Window next) {
        sound(Sound.UI_BUTTON_CLICK, 1.2f);
        next.open();
    }

    /** Several clicks may follow quickly. */
    private void toggle(Catch one) {
        Shop.star(journal, one);
        sound(one.stays() ? Sound.UI_BUTTON_CLICK : Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.4f);
        game.save(player);
        new NetWindow(game, player, journal, counter, page).follow(this);
    }

    private void sell() {
        String best = journal.net.stream()
                .filter(fish -> !fish.stays())
                .max(Comparator.comparingLong(Catch::value))
                .map(fish -> Species.label(fish.species()))
                .orElse("");
        Shop.Receipt receipt = Shop.sellAll(journal);
        if (receipt.sold() > 0) {
            sound(Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f);
            game.cheers()
                    .sale(
                            player,
                            receipt,
                            "<white>Sprzedane: " + Words.fish(receipt.sold()),
                            receipt.sold() > 2
                                    ? "<white>Najcenniejsza: <#ffd36b>" + best
                                    : "<white>Sprzedane: " + Words.fish(receipt.sold()));
            Tasks.settle(journal).forEach(prize -> game.cheers().prize(player, prize));
            game.save(player);
        }
        if (game.lessons().teaches(player)) {
            // There is nothing else to do here yet.
            game.getServer().getScheduler().runTaskLater(game, () -> player.closeInventory(), 12);
        }
        new NetWindow(game, player, journal, counter, 0).open();
    }

    /**
     * A fish as a thing in a slot, with its weight and what it brings.
     *
     * @param more lines below it, for what a click does
     */
    static ItemStack fish(Journal journal, boolean pictures, Catch fish, String... more) {
        Optional<Species> species = Species.of(fish.species());
        List<String> lore = new ArrayList<>();
        lore.add(String.format("<#%06x>%s ryba", fish.rarity().colour, fish.rarity().label));
        Weight weight = fish.weight();
        lore.add(String.format(
                "<gray>Waga: <white>%s <#%06x>%s <gray>×%s",
                Fish.weight(fish.grams() / 1000.0),
                weight.colour,
                weight.label,
                Texts.times(Prices.times(fish.share()))));
        fish.mutation()
                .ifPresent(kind -> lore.add(
                        String.format("<gray>Mutacja: <#%06x>%s <gray>×%d", kind.colour, kind.label, kind.worth)));
        if (fish.pays() != Catch.PLAIN) {
            lore.add(
                    fish.pays() < Catch.PLAIN
                            ? "<#ff9e4a>Kradziona: połowa ceny"
                            : "<gray>Dobry hol: <#8fe9ff>×" + Texts.times(fish.pays()));
        }
        lore.add("<gray>Cena: <#ffc93c>" + Words.shells(Shop.pays(journal, fish)));
        species.ifPresent(kind -> Quips.of(kind).forEach(row -> lore.add("<#8fa3b8><i>" + row)));
        if (fish.first() || fish.best()) {
            lore.add("<#8fe9ff>" + (fish.first() ? "Pierwsza taka w albumie" : "Rekord wagi"));
        }
        if (fish.star()) {
            lore.add("<#ffc93c>★ Zostaje z Tobą");
        } else if (fish.ordered()) {
            lore.add("<#ffb35c>◆ Czeka na karczmarza w tawernie");
        }
        lore.addAll(List.of(more));
        return icon(
                pictures,
                Version.of(fish.mutation()).icon(species.orElse(Species.PLOTKA), false),
                Material.COD,
                String.format("<#%06x><b>%s", fish.rarity().colour, Species.label(fish.species())),
                lore);
    }
}
