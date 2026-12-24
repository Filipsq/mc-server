package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.inventory.ItemStack;
import pl.mchosting.server.legendy.Alchemy.Money;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.MenuArt.Align;

/**
 * The window of a fallen party ({@code resourcepack/legendy_gui_revival.py}): end the run on the left, rise for mcoins on
 * the right, and all five prices of the day in the open. The crosshair of a player who was still fighting lands on the
 * clock between the two buttons, the window is deaf at first, and only a second click pays.
 */
final class RevivalScreen extends MenuScreen {
    static final int[] ABOUT = rect(9, 26), STEPS = rect(27, 44), LEAVE = rect(45, 48), RISE = rect(50, 53);
    /** The slot in the very middle of the screen, where the mouse pointer is when a window opens. */
    static final int CLOCK = 49;
    /** Left edge of the button that pays, of the price on it, and the right edge of what would be left. */
    private static final int RISE_X = 97, PRICE_X = 140, REST_X = 164;
    /** A second click sooner than this belongs to the first one and buys nothing. */
    private static final long DOUBLE_CLICK = 500;
    /** Seconds before the end from which the clock can be heard. */
    private static final int LAST = 5;

    private static final Ware WARE = Ware.REVIVAL;

    private final Expedition room;
    private final Revival revival;
    /** The price the first click showed, or 0, and when that was. */
    private int asked;

    private long askedAt;

    RevivalScreen(Menus menus, Member member, Expedition room, Revival revival) {
        super(menus, member);
        this.room = room;
        this.revival = revival;
    }

    /** The one window that opens in the middle of a fight: as long as the party has not decided. */
    @Override
    boolean allowed() {
        return room.party.contains(member) && room.waits(revival);
    }

    private int price() {
        return Alchemy.price(member, WARE, Money.MCOINS);
    }

    private boolean enough() {
        int price = price();
        return price >= 0 && Alchemy.purse(member, Money.MCOINS) >= price;
    }

    @Override
    Component title() {
        int step = member.satchel.step(WARE, Plaza.today()), price = price();
        // No way to the shop from here: mcoins need up to a minute to arrive, the party has 20 seconds.
        var title = AlchemistScreen.purse(new MenuArt.Title(MenuArt.REVIVAL), member, false);
        for (int k = 0; k < Ware.STEPS; k++) {
            int x = WareScreen.STEPS_LEFT + MenuArt.STEP_WIDTH * k;
            if (k < step) {
                title.overlay(MenuArt.STEP_DONE, MenuArt.STEP_WIDTH, x);
                continue;
            }
            if (k == step) title.overlay(MenuArt.STEP_NEXT, MenuArt.STEP_WIDTH, x);
            title.small(
                    String.valueOf(Alchemy.price(WARE, k, Money.MCOINS)),
                    MenuArt.SMALL_SHELF_BOTTOM,
                    x + 16,
                    Align.CENTER,
                    AlchemistScreen.PRICE);
        }
        if (price < 0) title.overlay(MenuArt.RISE_SOLD, MenuArt.RISE_WIDTH, RISE_X);
        else if (asked != 0)
            title.overlay(MenuArt.RISE_ASK, MenuArt.RISE_WIDTH, RISE_X)
                    .small(
                            String.valueOf(Math.max(0, Alchemy.purse(member, Money.MCOINS) - price)),
                            MenuArt.SMALL_ROW5,
                            REST_X,
                            Align.RIGHT,
                            AlchemistScreen.WHITE);
        else {
            if (enough()) title.overlay(MenuArt.RISE_ON, MenuArt.RISE_WIDTH, RISE_X);
            title.digits(
                    String.valueOf(price),
                    MenuArt.ROW5,
                    PRICE_X,
                    Align.LEFT,
                    enough() ? AlchemistScreen.PRICE : AlchemistScreen.POOR);
        }
        return title.build(player, "<dark_red>Drużyna padła");
    }

    @Override
    void fill() {
        int step = member.satchel.step(WARE, Plaza.today());
        area(
                ABOUT,
                item(Material.TOTEM_OF_UNDYING)
                        .name(GOLD + "Odrodzenie")
                        .line(TEXT + WARE.effect + ".")
                        .line("Walka trwa w tym samym miejscu, a wrogowie stoją zamrożeni przez " + Revival.CALM
                                + " s.")
                        .line("W duecie płaci jedna osoba, a wstają obie.")
                        .line("Za darmo wstaniesz z Piórem feniksa. Znajdziesz je przy ognisku.")
                        .hidden(player)
                        .build(),
                (Runnable) null);
        for (int slot : STEPS) put(slot, price(WareScreen.stepAt(slot), step), (Runnable) null);
        area(LEAVE, leave(), this::giveUp);
        area(RISE, rise(), this::pay);
        clock();
    }

    /** One of the five prices of the day. */
    private ItemStack price(int k, int step) {
        var item = item(k < step ? Material.LIME_DYE : Material.PAPER)
                .name(GOLD + "Odrodzenie nr " + (k + 1) + " dzisiaj")
                .line("Cena: " + GOLD + Money.MCOINS.amount(Alchemy.price(WARE, k, Money.MCOINS)));
        if (k < step) item.line(SUCCESS + "✓ Kupione dzisiaj");
        return item.line("O północy liczenie zaczyna się od nowa.")
                .hidden(player)
                .build();
    }

    private ItemStack leave() {
        var item = item(Material.OAK_DOOR)
                .name(TEXT + "Zakończ wyprawę")
                .line("Wracasz na plac. To, co już zdobyte, zostaje.");
        if (revival.left(player.getUniqueId())) item.line(WARNING + "Czekamy na decyzję partnera.");
        return item.action("LPM", "zakończ").hidden(player).build();
    }

    private ItemStack rise() {
        int price = price();
        if (price < 0)
            return item(Material.GRAY_DYE)
                    .name(MUTED + "Na dziś to wszystko")
                    .line("O północy (czas polski) kupisz znowu, od pierwszej ceny.")
                    .hidden(player)
                    .build();
        long purse = Alchemy.purse(member, Money.MCOINS);
        boolean enough = enough(), asking = asked != 0;
        var item = item(asking ? Material.YELLOW_DYE : enough ? Material.EMERALD : Material.GRAY_DYE)
                .name((asking ? WARNING + "Na pewno za " : (enough ? SUCCESS : MUTED) + "Wstań za ")
                        + Money.MCOINS.amount(price)
                        + (asking ? "?" : ""))
                .line("Masz: " + TEXT + Money.MCOINS.amount(Math.max(0, purse)));
        if (enough)
            item.line("Po zakupie zostanie: " + TEXT + Money.MCOINS.amount(purse - price))
                    .action("LPM", asking ? "tak, kup" : "kup (okno zapyta jeszcze raz)");
        else item.line(WARNING + "Brakuje Ci " + Money.MCOINS.amount(price - Math.max(0, purse)) + ".");
        return item.hidden(player).build();
    }

    /** The seconds that are left, as the number on the clock. */
    private void clock() {
        int seconds = Math.max(1, revival.seconds());
        ItemStack clock = item(Material.CLOCK)
                .name(GOLD + "Zostało " + seconds + " s")
                .line("Potem wyprawa się kończy. Nic nie kupuje się samo.")
                .build();
        clock.setAmount(seconds);
        put(CLOCK, clock, (Runnable) null);
    }

    /** Every second while the window is open. */
    void second() {
        clock();
        if (revival.seconds() <= LAST) player.playSound(player, Sound.BLOCK_NOTE_BLOCK_HAT, .8f, 1);
    }

    private void giveUp() {
        if (!revival.hears()) return;
        ping();
        room.giveUp(member);
    }

    private void pay() {
        if (!revival.hears() || price() < 0) return;
        long now = System.currentTimeMillis();
        int price = price();
        // At midnight the price changes: the player has to see the new one first.
        if (enough() && asked != price) {
            asked = price;
            askedAt = now;
            ping();
        } else {
            if (enough() && now - askedAt < DOUBLE_CLICK) return;
            asked = 0;
            // Too few mcoins: nothing is bought, the chat says what is missing.
            if (room.revive(member, price)) return;
            player.playSound(player, Sound.ENTITY_VILLAGER_NO, .6f, 1f);
        }
        open();
    }
}
