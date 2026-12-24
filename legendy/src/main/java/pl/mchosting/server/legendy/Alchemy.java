package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import pl.mchosting.server.api.Mcoins;
import pl.mchosting.server.api.ProfileService;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.Satchel.Purchase;
import pl.mchosting.server.legendy.combat.ArmorStat;

/**
 * Buying from the alchemist and everything he says about it: what a ware does, what it costs, a receipt for every
 * purchase and the list of the last ones (Fiq 2026-12-23: "żeby wiedział, co wydaje, jak wydaje"). Prices stand in mcoins
 * only, never in złoty (Fiq 2026-12-23).
 */
final class Alchemy {
    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("d.MM HH:mm").withZone(ZoneId.of("Europe/Warsaw"));

    /** What a player pays with. */
    enum Money {
        MCOINS,
        CRYSTALS;

        /** "100 mcoinów" or "3000 ◆". */
        String amount(long price) {
            return this == CRYSTALS ? price + " ◆" : mcoins(price);
        }
    }

    /** "1 mcoin", "2 mcoiny", "20 mcoinów". */
    static String mcoins(long count) {
        long ten = count % 10, hundred = count % 100;
        boolean few = ten >= 2 && ten <= 4 && (hundred < 12 || hundred > 14);
        return count + (count == 1 ? " mcoin" : few ? " mcoiny" : " mcoinów");
    }

    /** The price that is next for a player, or -1 when nothing more can be bought (today). */
    static int price(Member m, Ware ware, Money money) {
        int step = m.satchel.step(ware, Plaza.today());
        if (step >= Ware.STEPS) return -1;
        return price(ware, step, money);
    }

    static int price(Ware ware, int step, Money money) {
        WarePrices prices = CombatData.prices();
        return money == Money.CRYSTALS ? prices.crystals(step) : prices.mcoins(ware, step);
    }

    /** What the player has of this money; -1 while the account is not loaded. */
    static long purse(Member m, Money money) {
        return money == Money.CRYSTALS ? m.roster.gems : Shells.mcoins(m);
    }

    /**
     * Buys one piece or level of a ware for exactly {@code price}, the price the player has seen. False when nothing was
     * bought; the player is told why.
     */
    static boolean buy(Member m, Ware ware, Money money, int price) {
        int today = Plaza.today(), step = m.satchel.step(ware, today);
        if (price != price(m, ware, money) || !pay(m, money, price)) return false;
        m.satchel.buy(ware, price, money == Money.CRYSTALS, System.currentTimeMillis() / 60_000, today);
        if (ware == Ware.ARMOR_TALISMAN) {
            m.wardrobe.improve(m.satchel.armor());
            m.armorChanged();
        }
        m.save();
        receipt(m, ware, step + 1, money, price);
        return true;
    }

    private static boolean pay(Member m, Money money, int price) {
        if (money == Money.CRYSTALS) {
            if (m.roster.gems < price) return poor(m, money, price);
            m.roster.gems -= price;
            return true;
        }
        ProfileService profiles = Bukkit.getServicesManager().load(ProfileService.class);
        UUID id = m.player.getUniqueId();
        if (profiles == null || profiles.profile(id).isEmpty()) {
            m.tell(ERROR + "Konto gracza nie jest wczytane. Spróbuj za chwilę.");
            return false;
        }
        try {
            profiles.changeMcoins(id, -price);
            return true;
        } catch (IllegalStateException poor) {
            return poor(m, money, price);
        }
    }

    private static boolean poor(Member m, Money money, int price) {
        long purse = purse(m, money);
        m.tell(WARNING + "Brakuje Ci " + money.amount(price - purse) + MUTED + " • cena " + money.amount(price)
                + ", masz " + money.amount(purse));
        if (money == Money.MCOINS)
            m.player.sendMessage(text(GOLD + "» Kliknij tutaj, aby doładować mcoiny")
                    .clickEvent(ClickEvent.openUrl(Mcoins.SHOP_URL)));
        return false;
    }

    /** What was bought, what it does now, what was paid and what is left; for the owner of the server in the log too. */
    private static void receipt(Member m, Ware ware, int step, Money money, int price) {
        m.tell(SUCCESS + "✔ Kupiono: " + TEXT + ware.title + (talisman(ware) ? ", poziom " + step : ""));
        m.tell(MUTED + "   " + works(m, ware));
        m.tell(MUTED + "   Zapłacono " + TEXT + money.amount(price) + MUTED + " • zostało " + TEXT
                + money.amount(purse(m, money)));
        Logger log = JavaPlugin.getProvidingPlugin(Alchemy.class).getLogger();
        log.info("Alchemik: " + m.player.getName() + " kupuje " + ware.id + " (" + step + ") za " + price + " "
                + money.name().toLowerCase(java.util.Locale.ROOT));
    }

    static boolean talisman(Ware ware) {
        return ware.kind == Ware.Kind.TALISMAN;
    }

    /** What a ware gives the player at this moment, for example "Działa: +5%, na stałe". */
    static String works(Member m, Ware ware) {
        int amount = m.satchel.left(ware);
        if (amount == 0 && ware.kind != Ware.Kind.REVIVAL)
            return talisman(ware) ? "Jeszcze go nie masz." : "Teraz nic z tego nie masz.";
        return switch (ware.kind) {
            case TALISMAN -> "Działa: " + SUCCESS + "+" + ArmorStat.percent(ware.share(amount)) + MUTED + ", na stałe";
            case POTION ->
                "Masz: " + SUCCESS + "+" + ArmorStat.percent(ware.share(0)) + " na " + ware.amount(amount) + MUTED
                        + (ware == Ware.LUCK ? "" : ", od następnego lochu");
            case EGGS -> "Masz: " + SUCCESS + ware.amount(amount) + " za darmo" + MUTED + ", otworzysz je w Wylęgarni";
            case REVIVAL -> ware.effect + ".";
        };
    }

    /** What one more piece or level does, for example "+20% na 3 wyprawy". */
    static String offer(Ware ware, int step) {
        return switch (ware.kind) {
            case TALISMAN -> "+" + ArmorStat.percent(ware.share(step + 1)) + " na stałe";
            case POTION -> "+" + ArmorStat.percent(ware.share(0)) + " na " + ware.amount(ware.uses);
            case EGGS -> ware.amount(ware.uses) + " do otwarcia";
            case REVIVAL -> ware.effect;
        };
    }

    /** One line of the list of purchases: "23.12 15:20 • Talizman siły, poziom 1 • 100 mcoinów". */
    static String line(Purchase p) {
        Money money = p.crystals() ? Money.CRYSTALS : Money.MCOINS;
        return MUTED + TIME.format(Instant.ofEpochSecond(p.minute() * 60)) + " • " + TEXT + p.ware().title
                + (talisman(p.ware()) ? ", poziom " + p.step() : "") + MUTED + " • " + GOLD + money.amount(p.price());
    }

    /** Everything ever paid here: "Razem wydane: 120 mcoinów i 3000 ◆". */
    static String total(Satchel satchel) {
        return TEXT + "Razem wydane: " + GOLD + Money.MCOINS.amount(satchel.spentMcoins()) + MUTED + " i " + GOLD
                + Money.CRYSTALS.amount(satchel.spentCrystals());
    }

    /** The whole list of the last purchases in the chat. */
    static void history(Member m) {
        List<Purchase> all = m.satchel.purchases();
        if (all.isEmpty()) {
            m.tell(MUTED + "Nic tu jeszcze nie kupiłeś.");
            return;
        }
        m.tell(GOLD + "Twoje zakupy u Alchemika " + MUTED + "(ostatnie " + all.size() + ")");
        for (Purchase p : all) m.tell(line(p));
        m.tell(total(m.satchel));
    }

    private Alchemy() {}
}
