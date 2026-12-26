package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** The fisherman buys fish: one big button for all ordinary ones, below it everything that is in the net. */
final class NetWindow extends Window {

    private static final int FIRST = 27;
    private static final int SHOWN = 18;

    /** Whether the player has just asked to sell the special fish; the next click does it. */
    private final boolean sure;

    NetWindow(LowiskoPlugin game, Player player, Journal journal, boolean sure) {
        super(game, player, journal);
        this.sure = sure;
    }

    @Override
    String name() {
        return "Skup ryb";
    }

    @Override
    String under() {
        return "Siatka: " + journal.net.size() + " z " + journal.room();
    }

    @Override
    void paint(WindowArt art) {
        long all = Shop.ordinary(journal);
        int count = ordinary();
        art.picture(count > 0 ? "wielki_zielony" : "wielki_szary", 35, 7);
        art.middle(WindowArt.Size.L, 40, 88, count > 0 ? "Sprzedaj wszystko" : "Nic do sprzedania", WindowArt.WHITE);
        if (count > 0) {
            String brings = "+" + Market.number(all);
            double width = WindowArt.width(WindowArt.Size.L, brings) + 13;
            art.picture("muszelka", 55, 88 - width / 2);
            art.text(WindowArt.Size.L, 56, 88 - width / 2 + 13, brings, 0xFFF3B0);
        } else {
            art.middle(WindowArt.Size.L, 56, 88, "Złów coś!", 0xBFCBD6);
        }
        List<Catch> net = sorted();
        for (int i = 0; i < SHOWN; i++) {
            int top = 71 + i / 9 * 18;
            String card =
                    i < net.size() ? "karta_" + net.get(i).rarity().name().toLowerCase(java.util.Locale.ROOT) : "pusta";
            art.picture(card, top, 7.25 + i % 9 * 18);
            if (i < net.size() && net.get(i).kept()) {
                art.picture("w_rece", top + 10, 16 + i % 9 * 18);
            }
        }
        int special = journal.net.size() - count;
        art.picture(special == 0 ? "szeroki_szary" : sure ? "szeroki_czerwony" : "szeroki_niebieski", 107, 25);
        String words = special == 0
                ? "Brak wyjątkowych ryb"
                : sure
                        ? "Na pewno? Tak, sprzedaj"
                        : "Wyjątkowe: " + special + " za " + Market.number(Shop.special(journal));
        art.middle(WindowArt.Size.M, 113, 97, words, WindowArt.WHITE);
        art.picture("notatka", 128, 7);
        art.text(WindowArt.Size.M, 133, 13, "Z gwiazdką: wyjątkowe ryby", WindowArt.GOLD);
        art.text(WindowArt.Size.S, 146, 13, "Nowe gatunki, rekordy i mutacje", WindowArt.WHITE);
        art.text(WindowArt.Size.S, 156, 13, "zostają w siatce, aż zdecydujesz.", WindowArt.WHITE);
        if (net.size() > SHOWN) {
            art.text(
                    WindowArt.Size.S,
                    166,
                    13,
                    "W siatce jest jeszcze " + Words.fish(net.size() - SHOWN) + ".",
                    WindowArt.SOFT);
        }
        int hold = journal.level(Upgrade.LADOWNIA);
        art.text(
                WindowArt.Size.S,
                176,
                13,
                hold == 0 ? "Ładownia z lodem: lepsze ceny." : "Ładownia: ceny wyższe o " + hold * Shop.ICE + "%.",
                hold == 0 ? WindowArt.SOFT : WindowArt.GREEN);
    }

    @Override
    void fill() {
        int count = ordinary();
        List<String> lore = count == 0
                ? List.of("<gray>Zarzuć wędkę i wróć z rybami.")
                : List.of(
                        "<white>" + Words.fish(count) + " <#ffc93c>za " + Words.shells(Shop.ordinary(journal)),
                        "<gray>Wyjątkowe ryby zostają w siatce.");
        button(9, 26, Material.EMERALD, "<#6beb6b><b>Sprzedaj wszystko", lore, count == 0 ? null : () -> sell(false));
        List<Catch> net = sorted();
        for (int i = 0; i < Math.min(SHOWN, net.size()); i++) {
            put(FIRST + i, fish(this, net.get(i)), null);
        }
        int special = journal.net.size() - count;
        button(
                46,
                53,
                special == 0 ? Material.GRAY_DYE : Material.LAPIS_LAZULI,
                sure ? "<#ff9a8a><b>Na pewno? Kliknij jeszcze raz" : "<#8fe9ff><b>Sprzedaj wyjątkowe ryby",
                special == 0
                        ? List.of("<gray>Nowe gatunki, rekordy i mutacje.")
                        : List.of(
                                "<white>" + Words.fish(special) + " <#ffc93c>za " + Words.shells(Shop.special(journal)),
                                "<gray>W albumie zostają na zawsze."),
                special == 0
                        ? null
                        : sure
                                ? () -> sell(true)
                                : () -> {
                                    sound(Sound.UI_BUTTON_CLICK, 1);
                                    new NetWindow(game, player, journal, true).open();
                                });
    }

    private void sell(boolean special) {
        Shop.Receipt receipt = special ? Shop.sellSpecialToo(journal) : Shop.sellAll(journal);
        if (receipt.sold() > 0) {
            sound(Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f);
            sound(Sound.ENTITY_PLAYER_LEVELUP, 1.6f);
            game.cheers()
                    .say(
                            player,
                            "<#ffc93c><b>+" + Words.shells(receipt.shells()),
                            "<white>Sprzedane: " + Words.fish(receipt.sold()),
                            44,
                            Cheers.Size.SMALL);
            Tasks.settle(journal).forEach(prize -> game.cheers().prize(player, prize));
            game.save(player);
        }
        new NetWindow(game, player, journal, false).open();
    }

    private int ordinary() {
        return (int) journal.net.stream().filter(fish -> !fish.kept()).count();
    }

    /** The best fish first. */
    private List<Catch> sorted() {
        List<Catch> net = new ArrayList<>(journal.net);
        net.sort(Comparator.comparingLong(Catch::value).reversed());
        return net;
    }

    /** A fish as a thing in a slot, with its weight and what it brings. */
    static org.bukkit.inventory.ItemStack fish(Window window, Catch fish) {
        Optional<Species> species = java.util.Arrays.stream(Species.values())
                .filter(kind -> kind.id().equals(fish.species()))
                .findFirst();
        String label = species.map(kind -> kind.label).orElse("Dawna ryba");
        List<String> lore = new ArrayList<>();
        lore.add(String.format("<#%06x>%s ryba", fish.rarity().colour, fish.rarity().label));
        lore.add("<gray>Waga: <white>" + Fish.weight(fish.grams() / 1000.0));
        fish.mutation().ifPresent(kind -> lore.add(String.format("<gray>Mutacja: <#%06x>%s", kind.colour, kind.label)));
        lore.add("<gray>Cena: <#ffc93c>" + Words.shells(Shop.pays(window.journal, fish)));
        if (fish.kept()) {
            lore.add("<#ffc93c>★ "
                    + (fish.mutation().isPresent() ? "Mutacja" : fish.first() ? "Pierwsza taka" : "Rekord wagi"));
        }
        return window.icon(
                "lowisko/ikona_" + species.orElse(Species.PLOTKA).id(),
                Material.COD,
                String.format("<#%06x><b>%s", fish.rarity().colour, label),
                lore);
    }
}
