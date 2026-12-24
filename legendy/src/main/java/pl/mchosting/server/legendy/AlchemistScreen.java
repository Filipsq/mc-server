package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import pl.mchosting.server.legendy.Alchemy.Money;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.MenuArt.Align;

/**
 * The shop of the alchemist ({@code resourcepack/legendy_gui_alchemist.py}): potions in the first row, talismans in the
 * second, ten eggs and the list of the player's purchases at the bottom, each with its next price. Nothing is bought here:
 * a click opens the card of the ware ({@link WareScreen}).
 */
final class AlchemistScreen extends MenuScreen {
    /** The tiles in the order of {@link Ware}: four potions, four talismans, the eggs. */
    static final int[][] TILES = {
        rect(9, 19),
        rect(11, 21),
        rect(13, 23),
        rect(15, 25),
        rect(27, 37),
        rect(29, 39),
        rect(31, 41),
        rect(33, 43),
        rect(46, 50)
    };

    static final int[] WHILE = rect(17, 26), ALWAYS = rect(35, 44), HISTORY = rect(51, 52);
    /** The slots over the mcoins in the header. There are none over its upper line, so the crystals stand there. */
    static final int[] MCOINS = {5, 6, 7, 8};
    /** Between the signs of the two balances and the ends of their numbers; the plus stands after the mcoins. */
    static final int PURSE_LEFT = 119, MCOINS_RIGHT = 154;

    static final String PRICE = "#FFE38A", ICE = "#8DE9FF", POOR = "#FF6464", WHITE = "#F1F5FF";
    /** Purchases in the description of the button; a click tells all that are remembered. */
    private static final int LISTED = 6;
    /** Right edge of the price of the eggs. */
    private static final int EGGS_PRICE = 100;

    private static final Material[] FALLBACK = {
        Material.RED_DYE,
        Material.PURPLE_DYE,
        Material.LIME_DYE,
        Material.YELLOW_DYE,
        Material.IRON_SWORD,
        Material.BONE,
        Material.RABBIT_FOOT,
        Material.SHIELD,
        Material.TURTLE_EGG
    };

    AlchemistScreen(Menus menus, Member member) {
        super(menus, member);
    }

    /** What stands for a ware without the resource pack. */
    static Material fallback(Ware ware) {
        return FALLBACK[ware.ordinal()];
    }

    /**
     * The two balances in the header of his windows, the mcoins before the {@code plus} that leads to more of them
     * ({@link #wallet}) where the window has one.
     */
    static MenuArt.Title purse(MenuArt.Title title, Member member, boolean plus) {
        long mcoins = Alchemy.purse(member, Money.MCOINS);
        return title.balance(String.valueOf(member.roster.gems), MenuArt.PILL_TOP, PURSE_LEFT, MenuArt.RIGHT, ICE)
                .balance(
                        mcoins < 0 ? "-" : String.valueOf(mcoins),
                        MenuArt.PILL_BOTTOM,
                        PURSE_LEFT,
                        plus ? MCOINS_RIGHT : MenuArt.RIGHT,
                        "#F6C453");
    }

    /** What the player has, over the mcoins in the header of his windows; a click leads to the shop with mcoins. */
    static void wallet(MenuScreen screen, Runnable back) {
        Member member = screen.member;
        screen.area(
                MCOINS,
                item(Material.GOLD_NUGGET)
                        .name(GOLD + "Twój portfel")
                        .line("Mcoiny: " + GOLD + Math.max(0, Alchemy.purse(member, Money.MCOINS)))
                        .line("Kryształy: " + TURQUOISE + "◆ " + member.roster.gems)
                        .line("Kryształy zdobywasz w lochach.")
                        .action("LPM", "doładuj mcoiny w sklepie internetowym")
                        .hidden(member.player)
                        .build(),
                () -> {
                    screen.ping();
                    TopUp.open(member, 0, back);
                });
    }

    /** Where a price of {@code digits} small digits begins in a tile, so that it and its coin stand in the middle. */
    static int priceLeft(int tile, String price) {
        int width = MenuArt.width(price, true) + 1 + MenuArt.SHOP_COIN_WIDTH;
        return tile + (MenuArt.PRICE_WIDTH - width) / 2;
    }

    @Override
    Component title() {
        var title = purse(new MenuArt.Title(MenuArt.ALCHEMIST), member, true);
        for (Ware ware : Ware.STALL) {
            int price = Alchemy.price(member, ware, Money.MCOINS);
            if (ware == Ware.EGGS) {
                if (price < 0) title.overlay(MenuArt.EGGS_SOLD, MenuArt.EGGS_SOLD_WIDTH, 81);
                else
                    title.digits(String.valueOf(price), MenuArt.ROW5, EGGS_PRICE, Align.RIGHT, PRICE)
                            .overlay(MenuArt.EGGS_COIN, MenuArt.EGGS_COIN_WIDTH, EGGS_PRICE + 2);
                continue;
            }
            int row = ware.ordinal() / 4, x = 7 + ware.ordinal() % 4 * MenuArt.PRICE_WIDTH;
            int amount = Math.min(99, member.satchel.left(ware));
            if (amount > 0)
                title.overlay((char) (MenuArt.SHOP_BADGE + row), MenuArt.SHOP_BADGE_WIDTH, x + 22)
                        .small(String.valueOf(amount), MenuArt.SMALL_ROW + 1 + 2 * row, x + 29, Align.CENTER, WHITE);
            if (price < 0) {
                title.overlay(row == 0 ? MenuArt.POTION_SOLD : MenuArt.TALISMAN_MAX, MenuArt.PRICE_WIDTH, x);
                continue;
            }
            String text = String.valueOf(price);
            int left = priceLeft(x, text);
            title.small(text, MenuArt.SMALL_ROW + 2 + 2 * row, left, Align.LEFT, PRICE)
                    .overlay(
                            (char) (MenuArt.SHOP_COIN + row),
                            MenuArt.SHOP_COIN_WIDTH,
                            left + MenuArt.width(text, true) + 1);
        }
        return title.build(player, "<dark_gray>Alchemik");
    }

    @Override
    void fill() {
        for (Ware ware : Ware.STALL)
            area(TILES[ware.ordinal()], tile(ware).hidden(player).build(), () -> menus.ware(member, ware));
        wallet(this, () -> menus.alchemist(member));
        Ware gift = Ware.daily(Plaza.today());
        area(
                WHILE,
                item(Material.CLOCK)
                        .name(INFO + "Mikstury • na chwilę")
                        .line("Mikstura siły, mocy i bogactwa działa w 3 kolejnych lochach, a mikstura szczęścia na 10"
                                + " jajek.")
                        .line("Każda następna tego samego dnia jest droższa. O północy cena wraca do pierwszej.")
                        .line("W Próbach Mistrzów mikstury nie działają i nic z nich nie ubywa.")
                        .blank()
                        .line(SUCCESS + "Za darmo: " + TEXT + gift.title + MUTED + " za dzisiejsze zlecenie dnia.")
                        .action("LPM", "otwórz zlecenie dnia")
                        .hidden(player)
                        .build(),
                () -> menus.station(member, StationScreen.DAILY));
        area(
                ALWAYS,
                item(Material.NETHER_STAR)
                        .name(GOLD + "Talizmany • na stałe")
                        .line("Kupujesz raz i masz zawsze, w każdym lochu i w Próbach Mistrzów.")
                        .line("Mają 5 poziomów. Nowy poziom zastępuje poprzedni.")
                        .line(TEXT + "Każdy poziom kupisz za mcoiny albo za kryształy z lochów.")
                        .hidden(player)
                        .build(),
                (Runnable) null);
        history();
        back("menu Legend", () -> menus.home(member));
        close();
    }

    private LegendStyle.Builder tile(Ware ware) {
        int step = member.satchel.step(ware, Plaza.today());
        var item = item(fallback(ware)).name(GOLD + ware.title).line(TEXT + ware.effect + ".");
        item.line(Alchemy.works(member, ware)).blank();
        if (step >= Ware.STEPS)
            item.line(Alchemy.talisman(ware) ? SUCCESS + "✓ Masz najwyższy poziom." : WARNING + "Dziś już wykupione.");
        else {
            String price = GOLD + Money.MCOINS.amount(Alchemy.price(ware, step, Money.MCOINS));
            if (WarePrices.forCrystals(ware))
                price +=
                        MUTED + " albo " + TURQUOISE + Money.CRYSTALS.amount(Alchemy.price(ware, step, Money.CRYSTALS));
            item.line((Alchemy.talisman(ware) ? "Poziom " + (step + 1) + ": " : "Następna sztuka: ")
                            + SUCCESS
                            + Alchemy.offer(ware, step))
                    .line("Cena: " + price);
        }
        return item.action("LPM", "zobacz wszystkie ceny i kup");
    }

    private void history() {
        List<Satchel.Purchase> all = member.satchel.purchases();
        var item = item(Material.BOOK).name(GOLD + "Twoje zakupy");
        if (all.isEmpty()) item.line("Nic tu jeszcze nie kupiłeś.");
        else {
            for (var purchase : all.subList(0, Math.min(LISTED, all.size()))) item.line(Alchemy.line(purchase));
            item.blank().line(Alchemy.total(member.satchel));
            item.action("LPM", "wypisz całą listę na czacie");
        }
        area(
                HISTORY,
                item.hidden(player).build(),
                all.isEmpty()
                        ? null
                        : () -> {
                            ping();
                            Alchemy.history(member);
                        });
    }
}
