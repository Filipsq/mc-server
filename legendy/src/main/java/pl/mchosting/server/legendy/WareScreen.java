package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.Sound;
import pl.mchosting.server.legendy.Alchemy.Money;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.MenuArt.Align;

/**
 * The card of one ware of the alchemist: what it does, all five prices in the open and the buttons to pay. The first click
 * on a button only asks, and shows what would be left; the second one pays exactly the price that was shown.
 */
final class WareScreen extends MenuScreen {
    static final int[] ABOUT = rect(9, 26);
    /** The slots over the five prices do not match them one to one: every price is a little narrower than two slots. */
    static final int[] STEPS = rect(27, 44);

    static final int[] COINS = rect(46, 49), GEMS = rect(50, 52), WIDE = rect(46, 52);
    static final int STEPS_LEFT = 8;
    /** Left edges of the buttons and of the prices on them. */
    private static final int COINS_X = 25, GEMS_X = 97, COINS_PRICE = 44, GEMS_PRICE = 114, WIDE_PRICE = 74;
    /** Right edges of what would be left after the purchase, and the widths there are for it after the word before it. */
    private static final int COINS_REST = 92, GEMS_REST = 146, REST = 40;
    /** The same on the narrow button for crystals; a number too wide for that takes the place of the word as well. */
    static final int GEMS_ROOM = 20, GEMS_LONG_ROOM = 45;
    /** A second click sooner than this belongs to the first one and buys nothing. */
    private static final long DOUBLE_CLICK = 500;

    private final Ware ware;
    /** The money of the button that waits for its second click, the price it showed and since when; null for none. */
    private Money asked;

    private int askedPrice;
    private long askedAt;

    WareScreen(Menus menus, Member member, Ware ware) {
        super(menus, member);
        this.ware = ware;
    }

    /** The step whose price stands over a slot of {@link #STEPS}, by the middle of the slot. */
    static int stepAt(int slot) {
        int middle = 16 + slot % 9 * 18;
        return Math.clamp((middle - STEPS_LEFT) / MenuArt.STEP_WIDTH, 0, Ware.STEPS - 1);
    }

    private boolean affordable(Money money, int price) {
        return Alchemy.purse(member, money) >= price;
    }

    @Override
    Component title() {
        boolean both = WarePrices.forCrystals(ware);
        int step = member.satchel.step(ware, Plaza.today());
        var title = AlchemistScreen.purse(new MenuArt.Title(MenuArt.WARE + ware.ordinal()), member, true);
        for (int k = 0; k < Ware.STEPS; k++) {
            int x = STEPS_LEFT + MenuArt.STEP_WIDTH * k;
            if (k < step) {
                title.overlay(MenuArt.STEP_DONE, MenuArt.STEP_WIDTH, x);
                continue;
            }
            if (k == step) title.overlay(MenuArt.STEP_NEXT, MenuArt.STEP_WIDTH, x);
            title.small(
                    String.valueOf(Alchemy.price(ware, k, Money.MCOINS)),
                    both ? MenuArt.SMALL_STEP : MenuArt.SMALL_SHELF_BOTTOM,
                    x + 16,
                    Align.CENTER,
                    AlchemistScreen.PRICE);
            if (both)
                title.small(
                        String.valueOf(Alchemy.price(ware, k, Money.CRYSTALS)),
                        MenuArt.SMALL_ROW + 4,
                        x + 16,
                        Align.CENTER,
                        AlchemistScreen.ICE);
        }
        int left = Math.min(99, member.satchel.left(ware));
        if (left > 0 && !both)
            title.overlay(MenuArt.CARD_BADGE, MenuArt.CARD_BADGE_WIDTH, 9)
                    .small("x" + left, MenuArt.SMALL_ROW + 2, 18, Align.CENTER, AlchemistScreen.WHITE);
        if (step >= Ware.STEPS)
            title.overlay(both ? MenuArt.CARD_MAX : MenuArt.CARD_SOLD, MenuArt.BUY_WIDE_WIDTH, COINS_X);
        else if (both) {
            button(title, Money.MCOINS, MenuArt.BUY_COIN, MenuArt.BUY_COIN_WIDTH, COINS_X, COINS_PRICE, COINS_REST);
            button(title, Money.CRYSTALS, MenuArt.BUY_GEM, MenuArt.BUY_GEM_WIDTH, GEMS_X, GEMS_PRICE, GEMS_REST);
        } else button(title, Money.MCOINS, MenuArt.BUY_WIDE, MenuArt.BUY_WIDE_WIDTH, COINS_X, WIDE_PRICE, GEMS_REST);
        return title.build(player, "<dark_gray>" + ware.title);
    }

    /** Whether {@code rest} crystals have no room after the word on the button that asks. */
    static boolean longRest(String rest) {
        return Letters.width(Letters.Size.S, rest) > GEMS_ROOM;
    }

    /** A button: grey with a red price when the player has too little, else green, or asking for the second click. */
    private void button(MenuArt.Title title, Money money, char glyph, int width, int x, int priceAt, int restAt) {
        int price = Alchemy.price(member, ware, money);
        if (asked == money) {
            String rest = String.valueOf(Math.max(0, Alchemy.purse(member, money) - price));
            boolean gems = money == Money.CRYSTALS, spread = gems && longRest(rest);
            title.overlay(spread ? MenuArt.BUY_GEM_LONG : (char) (glyph + 1), width, x)
                    .smallBalance(
                            rest,
                            MenuArt.SMALL_ROW5,
                            restAt - (spread ? GEMS_LONG_ROOM : gems ? GEMS_ROOM : REST),
                            restAt,
                            AlchemistScreen.WHITE);
            return;
        }
        boolean enough = affordable(money, price);
        if (enough) title.overlay(glyph, width, x);
        title.digits(
                String.valueOf(price),
                MenuArt.ROW5,
                priceAt,
                Align.LEFT,
                !enough
                        ? AlchemistScreen.POOR
                        : money == Money.CRYSTALS ? AlchemistScreen.WHITE : AlchemistScreen.PRICE);
    }

    @Override
    void fill() {
        int step = member.satchel.step(ware, Plaza.today());
        var about = item(AlchemistScreen.fallback(ware))
                .name(GOLD + ware.title)
                .line(TEXT + ware.effect + ".")
                .line(Alchemy.works(member, ware));
        details(about);
        area(ABOUT, about.hidden(player).build(), (Runnable) null);
        for (int slot : STEPS) put(slot, price(stepAt(slot), step), (Runnable) null);
        AlchemistScreen.wallet(this, () -> menus.ware(member, ware));
        if (step >= Ware.STEPS) {
            boolean talisman = Alchemy.talisman(ware);
            area(
                    WIDE,
                    item(Material.LIME_DYE)
                            .name(talisman ? SUCCESS + "Masz najwyższy poziom" : MUTED + "Na dziś to wszystko")
                            .line(
                                    talisman
                                            ? "Ten talizman jest już tak silny, jak się da."
                                            : "O północy (czas polski) kupisz znowu, od pierwszej ceny.")
                            .hidden(player)
                            .build(),
                    (Runnable) null);
        } else if (WarePrices.forCrystals(ware)) {
            pay(COINS, Money.MCOINS, step);
            pay(GEMS, Money.CRYSTALS, step);
        } else pay(WIDE, Money.MCOINS, step);
        back("Alchemik", () -> menus.alchemist(member));
        close();
    }

    private void details(LegendStyle.Builder about) {
        switch (ware) {
            case STRENGTH, POWER, WEALTH ->
                about.line("Liczy się każde wejście do lochu z mapy, także przegrane. Kupiona teraz działa od"
                                + " następnego wejścia.")
                        .line("W Próbach Mistrzów nie działa i nic z niej nie ubywa.");
            case LUCK ->
                about.line("Epickie i rzadsze postacie w każdym jajku. Dokładne szanse zobaczysz w oknie jajka.")
                        .line("Jajko objęte gwarancją nic z niej nie zabiera. Na Tęczowe jajko nie działa.");
            case LUCK_TALISMAN ->
                about.line("Epickie i rzadsze postacie w każdym jajku i broń epicka lub lepsza z bossów.")
                        .line("Na Tęczowe jajko nie działa.");
            case STRENGTH_TALISMAN, POWER_TALISMAN -> about.line("Działa we wszystkich lochach i w Próbach Mistrzów.");
            case ARMOR_TALISMAN ->
                about.line("Zwiększa wszystko, co daje zbroja na Tobie, na przykład +15% obrażeń przy poziomie 1 to"
                        + " +16,5%.");
            case EGGS ->
                about.line("Działa na każde jajko, które masz odblokowane. Otwierasz je zwykłym przyciskiem w oknie"
                        + " jajka, a darmowe idą pierwsze.");
        }
    }

    /** One of the five prices. */
    private org.bukkit.inventory.ItemStack price(int k, int step) {
        boolean talisman = Alchemy.talisman(ware);
        var item = item(k < step ? Material.LIME_DYE : Material.PAPER)
                .name(GOLD + (talisman ? "Poziom " + (k + 1) : "Sztuka nr " + (k + 1) + " dzisiaj"))
                .line(SUCCESS + Alchemy.offer(ware, k));
        String price = GOLD + Money.MCOINS.amount(Alchemy.price(ware, k, Money.MCOINS));
        if (talisman)
            price += MUTED + " albo " + TURQUOISE + Money.CRYSTALS.amount(Alchemy.price(ware, k, Money.CRYSTALS));
        item.line("Cena: " + price);
        if (k < step) item.line(SUCCESS + (talisman ? "✓ Masz ten poziom" : "✓ Kupiona dzisiaj"));
        else if (k > step) item.line(talisman ? "Najpierw kup poziom " + (step + 1) + "." : "Najpierw kup poprzednią.");
        if (!talisman) item.line("O północy liczenie zaczyna się od nowa.");
        return item.hidden(player).build();
    }

    private void pay(int[] slots, Money money, int step) {
        int price = Alchemy.price(ware, step, money);
        long purse = Alchemy.purse(member, money);
        boolean enough = affordable(money, price), asking = asked == money;
        var item = item(asking ? Material.YELLOW_DYE : enough ? Material.EMERALD : Material.GRAY_DYE)
                .name((asking ? WARNING + "Na pewno za " : enough ? SUCCESS + "Kup za " : MUTED + "Kup za ")
                        + money.amount(price)
                        + (asking ? "?" : ""))
                .line(TEXT + ware.title + (Alchemy.talisman(ware) ? ", poziom " + (step + 1) : "") + ": " + SUCCESS
                        + Alchemy.offer(ware, step))
                .line("Masz: " + TEXT + money.amount(Math.max(0, purse)));
        if (enough) item.line("Po zakupie zostanie: " + TEXT + money.amount(purse - price));
        else item.line(WARNING + "Brakuje Ci " + money.amount(price - Math.max(0, purse)) + ".");
        if (enough) item.action("LPM", asking ? "tak, kup" : "kup (okno zapyta jeszcze raz)");
        else
            item.action(
                    "LPM",
                    money == Money.MCOINS
                            ? "doładuj mcoiny w sklepie internetowym"
                            : "otwórz mapę lochów po kryształy");
        area(slots, item.hidden(player).build(), () -> choose(money, price));
    }

    private void choose(Money money, int price) {
        long now = System.currentTimeMillis();
        boolean enough = affordable(money, price);
        if (!enough && money == Money.CRYSTALS) {
            menus.map(member);
            return;
        }
        long purse = Alchemy.purse(member, money);
        // Without a loaded account (below 0) nobody knows what is missing: buying says so.
        if (!enough && purse >= 0) {
            ping();
            TopUp.open(member, price - purse, () -> menus.ware(member, ware));
            return;
        }
        // At midnight the price of a potion changes: the player has to see the new one first.
        boolean stale = price != Alchemy.price(member, ware, money);
        if (enough && (asked != money || askedPrice != price || stale)) {
            asked = stale ? null : money;
            askedPrice = price;
            askedAt = now;
            ping();
        } else {
            if (enough && now - askedAt < DOUBLE_CLICK) return;
            asked = null;
            if (Alchemy.buy(member, ware, money, price))
                player.playSound(player, Sound.BLOCK_BREWING_STAND_BREW, 1, 1.2f);
            else player.playSound(player, Sound.ENTITY_VILLAGER_NO, .6f, 1f);
        }
        open();
    }
}
