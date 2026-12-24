package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Chronicle.points;
import static pl.mchosting.server.legendy.GuildCanvas.Align.CENTER;
import static pl.mchosting.server.legendy.GuildCanvas.Align.LEFT;
import static pl.mchosting.server.legendy.GuildCanvas.Align.RIGHT;
import static pl.mchosting.server.legendy.GuildCanvas.lower;
import static pl.mchosting.server.legendy.GuildCanvas.only;
import static pl.mchosting.server.legendy.GuildCanvas.upper;
import static pl.mchosting.server.legendy.GuildMenu.GOLD;
import static pl.mchosting.server.legendy.GuildMenu.MUTED;
import static pl.mchosting.server.legendy.GuildMenu.SUCCESS;
import static pl.mchosting.server.legendy.GuildMenu.TEXT;
import static pl.mchosting.server.legendy.GuildMenu.TURQUOISE;
import static pl.mchosting.server.legendy.GuildMenu.number;
import static pl.mchosting.server.legendy.Letters.Size.L;
import static pl.mchosting.server.legendy.Letters.Size.M;
import static pl.mchosting.server.legendy.Letters.Size.S;

import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.Particle;
import pl.mchosting.server.legendy.GuildArt.Sheet;

/** The treasury, a deposit before it is paid, and who has given how much. */
final class GuildMoneyScreens {
    /** Sums for one click, for rewards of 50 to 700 points and upgrades of 10 000 to 250 000. */
    static final long[] AMOUNTS = {100, 500, 1000, 5000};

    static final int ROWS = 5;

    /** The colour of points in the treasury and of the purse of the player. */
    private static final String VAULT = "#FFE9B0", PURSE = "#BFE9FF";

    private static final TextColor FILLING = TextColor.color(0xFFC94A), FULL = TextColor.color(0x5EE08F);

    private GuildMoneyScreens() {}

    static void treasury(GuildMenu ui) {
        treasury(ui, 0);
    }

    /** The treasury; {@code thanks}: what was just paid in (0: nothing). */
    private static void treasury(GuildMenu ui, long thanks) {
        String g = ui.group();
        if (!ui.store.exists(g)) {
            ui.open();
            return;
        }
        long bank = ui.store.bank(g), wallet = ui.store.wallet(ui.me), mine = ui.store.given(g, ui.me);
        int goal = ui.store.goal(g), next = goal >= 0 ? goal : GuildTree.suggestion(ui.store.mask(g));
        long cost = next < 0 ? 0 : GuildTree.cost(next), missing = Math.max(0, cost - bank);

        GuildCanvas canvas = new GuildCanvas();
        GuildMenu.aside(canvas, "Masz " + GuildMenu.coins(S, wallet, 56), PURSE);
        balance(canvas, bank);
        if (next < 0) {
            canvas.text(M, 124, upper(M, 0), "Całe drzewko", TEXT, CENTER, 86);
            canvas.text(S, 124, lower(0), "jest już kupione", SUCCESS, CENTER, 86);
            GuildArt.Bar.GOAL.fill(canvas, 1, 1, FULL);
        } else {
            canvas.draw(Sheet.TARGET, next);
            canvas.text(S, 104, upper(S, 0), goal >= 0 ? "Wspólny cel:" : "Następne:", MUTED, LEFT, 62);
            canvas.text(S, 104, lower(0), GuildTree.NAMES[next], TEXT, LEFT, 62);
            GuildArt.Bar.GOAL.fill(canvas, bank, cost, missing == 0 ? FULL : FILLING);
            String rest = missing == 0 ? "zebrane, czas kupić" : "brakuje " + GuildMenu.coins(S, missing, 34);
            canvas.text(S, 104, lower(1), rest, missing == 0 ? SUCCESS : VAULT, LEFT, 62);
        }
        for (int i = 0; i <= AMOUNTS.length; i++)
            if (wallet < (i < AMOUNTS.length ? AMOUNTS[i] : 1)) canvas.draw(Sheet.AMOUNT_OFF, i, i / 3, 54 * (i % 3));
        if (wallet == 0) canvas.draw(Sheet.AMOUNT_OFF, 5, 1, 54 * 2);
        if (thanks > 0)
            canvas.text(S, 88, upper(S, 4), "Wpłacono " + points(thanks) + ". Dzięki!", SUCCESS, CENTER, 156);
        else canvas.text(S, 88, upper(S, 4), "Punkty dostajesz za każdą wygraną walkę.", TEXT, CENTER, 156);
        canvas.text(
                S,
                88,
                lower(4),
                mine == 0 ? "Nie masz jeszcze wpłat." : "Twoje wpłaty razem: " + points(mine),
                MUTED,
                CENTER,
                156);

        GuildScreen screen = new GuildScreen(GuildArt.title(
                ui.player, GuildArt.TREASURY, canvas, GuildMenu.plain("<#F6C453>Skarbiec • <v0>", points(bank))));
        ui.words(
                screen,
                0,
                12,
                ui.item(Material.CHEST)
                        .name(LegendStyle.GOLD + "W skarbcu: " + points(bank))
                        .line("Za te punkty lider kupuje ulepszenia,")
                        .line("które wzmacniają całą gildię."));
        goalTile(ui, screen, goal, next, cost, missing, wallet);
        for (int i = 0; i <= AMOUNTS.length; i++) amount(ui, screen, i, wallet);
        otherAmount(ui, screen, wallet);
        ui.words(
                screen,
                36,
                44,
                ui.item(Material.GOLD_NUGGET)
                        .name(LegendStyle.TURQUOISE + "Twoje punkty gildii")
                        .line("Masz: " + LegendStyle.TEXT + points(wallet))
                        .line("Wpłacone: " + LegendStyle.TEXT + points(mine)));
        ui.button(
                screen,
                46,
                48,
                ui.item(Material.GOLD_INGOT)
                        .name(LegendStyle.GOLD + "Ranking wpłat")
                        .action("Kliknij", "zobacz, kto wpłaca najwięcej"),
                () -> ranking(ui, 0));
        ui.button(
                screen,
                49,
                51,
                ui.item(Material.WRITABLE_BOOK)
                        .name(LegendStyle.GOLD + "Wpłaty i zakupy")
                        .action("Kliknij", "otwórz kronikę skarbca"),
                () -> GuildChronicleScreen.open(ui, 0, Chronicle.Filter.MONEY));
        ui.help(
                screen,
                "Jak działa skarbiec?",
                "Punkty gildii dostajesz za wygrane walki.",
                "Wpłacasz je tutaj, a lider kupuje za nie",
                "ulepszenia dla wszystkich.",
                LegendStyle.WARNING + "Wpłaty nie da się cofnąć.");
        ui.nav(screen, "gildia", ui::home);
        ui.show(screen);
    }

    /** What the treasury holds, as large as there is room on its card. */
    private static void balance(GuildCanvas canvas, long bank) {
        String all = number(bank);
        if (Letters.width(L, all) <= 36) canvas.text(L, 42, 36, all, GOLD, LEFT, 36);
        else {
            String fitting = Letters.width(M, all) <= 36 ? all : GuildMenu.shortNumber(bank);
            canvas.text(M, 42, upper(M, 1), fitting, GOLD, LEFT, 36);
        }
    }

    /** The upgrade everybody saves for: a click pays what is missing, as far as the purse goes. */
    private static void goalTile(
            GuildMenu ui, GuildScreen screen, int goal, int next, long cost, long missing, long wallet) {
        var item = ui.item(Material.RED_BANNER);
        if (next < 0) {
            ui.words(
                    screen,
                    4,
                    17,
                    item.name(LegendStyle.SUCCESS + "Całe drzewko kupione").line("Nie ma już na co zbierać."));
            return;
        }
        item.name(LegendStyle.TEXT + (goal >= 0 ? "Wspólny cel: " : "Następne ulepszenie: ") + GuildTree.NAMES[next])
                .line("Cała gildia: " + LegendStyle.TEXT + GuildTree.bonus(GuildTree.branch(next), 1))
                .line("Cena: " + LegendStyle.GOLD + points(cost));
        if (goal < 0) item.line("Cel ustawia lider albo zastępca w drzewku.");
        long part = Math.min(wallet, missing);
        if (part > 0) {
            item.line("Brakuje: " + LegendStyle.TEXT + points(missing));
            ui.button(
                    screen,
                    4,
                    17,
                    item.action("Kliknij", part == missing ? "dopłać resztę" : "wpłać wszystko, co masz"),
                    () -> deposit(ui, part));
        } else
            ui.button(
                    screen,
                    4,
                    17,
                    item.line(
                                    missing == 0
                                            ? LegendStyle.SUCCESS + "Zebrane! Kupuje lider."
                                            : "Brakuje: " + points(missing))
                            .action("Kliknij", "zobacz ulepszenie"),
                    () -> GuildTreeScreens.node(ui, next, false));
    }

    private static void amount(GuildMenu ui, GuildScreen screen, int i, long wallet) {
        int first = 18 + 9 * (i / 3) + 3 * (i % 3);
        long value = i < AMOUNTS.length ? AMOUNTS[i] : wallet;
        if (value <= 0 || value > wallet) {
            ui.words(
                    screen,
                    first,
                    first + 2,
                    ui.item(Material.GRAY_DYE)
                            .name(LegendStyle.MUTED
                                    + (i < AMOUNTS.length ? "Wpłać " + points(value) : "Wpłać wszystko"))
                            .line(wallet == 0 ? "Nie masz teraz punktów gildii." : "Masz tylko " + points(wallet) + ".")
                            .line("Dostajesz je za wygrane walki."));
            return;
        }
        ui.button(
                screen,
                first,
                first + 2,
                ui.item(Material.GOLD_NUGGET)
                        .name(LegendStyle.GOLD + "Wpłać " + points(value))
                        .line("Najpierw zobaczysz, ile ci zostanie.")
                        .action("Kliknij", "dalej"),
                () -> deposit(ui, value));
    }

    /** The button that asks for a sum in the chat. */
    private static void otherAmount(GuildMenu ui, GuildScreen screen, long wallet) {
        if (wallet == 0) {
            ui.words(
                    screen,
                    33,
                    35,
                    ui.item(Material.GRAY_DYE)
                            .name(LegendStyle.MUTED + "Inna kwota")
                            .line("Nie masz teraz punktów gildii.")
                            .line("Dostajesz je za wygrane walki."));
            return;
        }
        ui.button(
                screen,
                33,
                35,
                ui.item(Material.FEATHER)
                        .name(LegendStyle.TURQUOISE + "Inna kwota")
                        .line("Wpiszesz ją na czacie, na przykład 2500.")
                        .line("Potem jeszcze raz zapytamy.")
                        .action("Kliknij", "wpisz kwotę"),
                () -> {
                    ui.player.closeInventory();
                    ui.player.sendMessage(LegendStyle.text(LegendStyle.GOLD
                            + "<click:suggest_command:'/legendy gildia wplac '>[Kliknij tutaj i dopisz kwotę]</click>"
                            + LegendStyle.MUTED + " Masz " + points(wallet) + "."));
                });
    }

    // ------------------------------------------------------------------------------------------
    // A deposit

    /** What the player and the treasury have before and after a deposit of {@code value}, and the button that pays. */
    static void deposit(GuildMenu ui, long value) {
        String g = ui.group();
        var check = ui.store.checkDeposit(ui.me, value);
        if (check != GuildLedger.Check.OK) {
            ui.deny(check.message + ".");
            if (ui.store.exists(g)) treasury(ui);
            else ui.open();
            return;
        }
        long bank = ui.store.bank(g), wallet = ui.store.wallet(ui.me);
        int goal = ui.store.goal(g), next = goal >= 0 ? goal : GuildTree.suggestion(ui.store.mask(g));
        GuildCanvas canvas = new GuildCanvas();
        beforeAndAfter(canvas, 34, wallet, wallet - value, PURSE);
        beforeAndAfter(canvas, 142, bank, bank + value, GOLD);
        canvas.text(M, 88, upper(M, 2), GuildMenu.coins(M, value, 50), SUCCESS, CENTER, 52);
        if (next >= 0) {
            long missing = Math.max(0, GuildTree.cost(next) - bank - value);
            canvas.text(
                    S,
                    88,
                    upper(S, 3),
                    (goal >= 0 ? "Wspólny cel: " : "Następne: ") + GuildTree.NAMES[next],
                    TEXT,
                    CENTER,
                    156);
            canvas.text(
                    S,
                    88,
                    lower(3),
                    missing == 0
                            ? "Tyle wystarczy, lider może kupić!"
                            : "Po wpłacie zabraknie " + points(missing) + ".",
                    missing == 0 ? SUCCESS : MUTED,
                    CENTER,
                    156);
        } else canvas.text(S, 88, only(S, 3), "Całe drzewko jest już kupione.", MUTED, CENTER, 156);
        canvas.text(M, 88, only(M, 4), "Wpłać " + GuildMenu.coins(M, value, 80), TEXT, CENTER, 156);

        GuildScreen screen = new GuildScreen(GuildArt.title(
                ui.player, GuildArt.DEPOSIT, canvas, GuildMenu.plain("<#F6C453>Wpłacić <v0>?", points(value))));
        ui.words(
                screen,
                0,
                35,
                ui.item(Material.GOLD_INGOT)
                        .name(LegendStyle.GOLD + "Wpłata: " + points(value))
                        .line("Tobie zostanie " + LegendStyle.TEXT + points(wallet - value) + LegendStyle.MUTED + ".")
                        .line("W skarbcu będzie " + LegendStyle.TEXT + points(bank + value) + LegendStyle.MUTED + ".")
                        .line(LegendStyle.WARNING + "Wpłaty nie da się cofnąć."));
        screen.buttons(
                GuildScreen.rect(36, 44),
                ui.hidden(ui.item(Material.LIME_CONCRETE)
                        .name(LegendStyle.SUCCESS + "Wpłać " + points(value))
                        .line("Do skarbca gildii <v0>.", Placeholder.unparsed("v0", g))
                        .action("Kliknij", "wpłać")),
                screen.sure(() -> pay(ui, value)));
        ui.nav(screen, "skarbiec", () -> treasury(ui));
        ui.show(screen);
    }

    private static void beforeAndAfter(GuildCanvas canvas, int x, long before, long after, String color) {
        canvas.text(S, x, lower(1), "teraz " + GuildMenu.fitting(S, before, 28), MUTED, CENTER, 50);
        canvas.text(S, x, upper(S, 2), "potem " + GuildMenu.fitting(S, after, 28), color, CENTER, 50);
    }

    /** The transfer itself (main thread, one step in {@link Guilds#donate}). */
    private static void pay(GuildMenu ui, long value) {
        var check = ui.store.checkDeposit(ui.me, value);
        if (check != GuildLedger.Check.OK || !ui.store.donate(ui.me, value)) {
            ui.deny((check == GuildLedger.Check.OK ? "Wpłata nie przeszła" : check.message) + ".");
            if (ui.store.exists(ui.group())) treasury(ui);
            else ui.open();
            return;
        }
        ui.sound("minecraft:entity.experience_orb.pickup", 0.8f, 0.9f);
        ui.sound("minecraft:block.amethyst_block.chime", 1f, 1.4f);
        ui.sound("minecraft:entity.item.pickup", 0.7f, 0.6f);
        ui.player
                .getWorld()
                .spawnParticle(Particle.WAX_ON, ui.player.getLocation().add(0, 1.2, 0), 18, .35, .5, .35, 0);
        ui.player.sendMessage(
                LegendStyle.text(LegendStyle.SUCCESS + "Do skarbca gildii trafia " + points(value) + "."));
        ui.store.notifyOthers(
                ui.group(), "<#F6C453>Gildia • <#F1F5FF><who></#F1F5FF> wpłaca do skarbca " + points(value), ui.me);
        treasury(ui, value);
    }

    // ------------------------------------------------------------------------------------------
    // Ranking

    static void ranking(GuildMenu ui, int requested) {
        String g = ui.group();
        if (!ui.store.exists(g)) {
            ui.open();
            return;
        }
        List<GuildLedger.Row> rows = GuildLedger.ranking(GuildLedger.deposits(ui.store.data, g), ui.names(g));
        int pages = GuildLedger.pages(rows.size(), ROWS), page = GuildLedger.clampPage(requested, rows.size(), ROWS);
        List<GuildLedger.Row> shown = GuildLedger.page(rows, page, ROWS);
        int mine = GuildLedger.position(rows, ui.me);

        GuildCanvas canvas = new GuildCanvas();
        GuildMenu.aside(
                canvas, mine < 0 ? "Ty: brak wpłat" : "Ty: " + rows.get(mine).place() + ". miejsce", TURQUOISE);
        for (int r = 0; r < shown.size(); r++) {
            var row = shown.get(r);
            boolean me = row.id().equals(ui.me);
            GuildPeopleScreens.ground(canvas, r, shown.size(), me);
            int place = row.place();
            if (place <= 3 && r < 3) canvas.draw(Sheet.MEDAL, place - 1, r, 0);
            else
                canvas.text(
                        M, 16, only(M, r), place + ".", place <= 3 ? GuildArt.MEDALS[place - 1] : MUTED, CENTER, 17);
            GuildMenu.name(canvas, 46, r, row.name(), me ? TURQUOISE : TEXT, 72);
            canvas.text(S, 46, lower(r), belongs(ui, g, row.id()), MUTED, LEFT, 72);
            canvas.text(M, 166, only(M, r), GuildMenu.coins(M, row.amount(), 48), place == 1 ? GOLD : TEXT, RIGHT, 48);
        }
        if (rows.isEmpty())
            GuildMenu.nobody(
                    canvas,
                    GuildArt.Nobody.RANKING,
                    0,
                    "Nikt jeszcze nic nie wpłacił",
                    "Wpłać punkty i zajmij pierwsze miejsce.");
        GuildMenu.page(canvas, page, pages);
        GuildScreen screen = new GuildScreen(GuildArt.title(
                ui.player, GuildArt.RANKING, canvas, LegendStyle.text(LegendStyle.GOLD + "Ranking wpłat")));
        for (int r = 0; r < shown.size(); r++) {
            var row = shown.get(r);
            UUID id = row.id();
            boolean member = g.equals(ui.store.guild(id));
            var item = ui.item(Material.PLAYER_HEAD)
                    .name(
                            LegendStyle.GOLD + row.place() + ". miejsce: " + LegendStyle.TEXT + "<v0>",
                            Placeholder.unparsed("v0", row.name()))
                    .line("Wpłaty: " + LegendStyle.GOLD + points(row.amount()));
            if (!member) {
                item.line("Nie należy już do gildii.");
                ui.words(screen, 9 * r, 9 * r + 8, item);
            } else
                ui.button(
                        screen,
                        9 * r,
                        9 * r + 8,
                        item.action("Kliknij", "otwórz profil"),
                        () -> GuildPeopleScreens.profile(ui, id, () -> ranking(ui, page)));
            GuildPeopleScreens.head(ui, screen, 9 * r + 1, id, item);
        }
        ui.pages(screen, page, pages, p -> ranking(ui, p));
        ui.button(
                screen,
                49,
                51,
                ui.item(Material.CHEST)
                        .name(LegendStyle.GOLD + "Wpłać punkty")
                        .line("Masz " + points(ui.store.wallet(ui.me)) + ".")
                        .action("Kliknij", "otwórz skarbiec"),
                () -> treasury(ui));
        ui.help(
                screen,
                "Jak liczymy ranking?",
                "Liczy się wszystko, co gracz kiedykolwiek",
                "wpłacił do skarbca tej gildii.",
                "Najechanie na gracza pokaże szczegóły.");
        ui.nav(screen, "gildia", ui::home);
        ui.show(screen);
    }

    private static String belongs(GuildMenu ui, String g, UUID id) {
        return g.equals(ui.store.guild(id)) ? GuildMenu.rank(ui.store.role(g, id)) : "już poza gildią";
    }
}
