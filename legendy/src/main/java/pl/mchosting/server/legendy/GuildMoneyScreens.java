package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.GuildCanvas.Align.CENTER;
import static pl.mchosting.server.legendy.GuildCanvas.Align.LEFT;
import static pl.mchosting.server.legendy.GuildCanvas.Align.RIGHT;
import static pl.mchosting.server.legendy.GuildCanvas.Size.L;
import static pl.mchosting.server.legendy.GuildCanvas.Size.M;
import static pl.mchosting.server.legendy.GuildCanvas.Size.S;
import static pl.mchosting.server.legendy.GuildMenu.GOLD;
import static pl.mchosting.server.legendy.GuildMenu.MUTED;
import static pl.mchosting.server.legendy.GuildMenu.SUCCESS;
import static pl.mchosting.server.legendy.GuildMenu.TEXT;
import static pl.mchosting.server.legendy.GuildMenu.TURQUOISE;
import static pl.mchosting.server.legendy.GuildMenu.WARNING;
import static pl.mchosting.server.legendy.GuildMenu.number;

import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.Particle;

/** Treasury (deposits with a confirmation) and the deposit ranking. */
final class GuildMoneyScreens {
    /** Fixed deposit buttons, fitted to rewards of 50–700 PG per victory and upgrades of 10 000–250 000 PG. */
    static final long[] AMOUNTS = {100, 500, 1000, 5000};

    static final int RANKING_ROWS = 5;

    private GuildMoneyScreens() {}

    /** The treasury; {@code flash}: a message after a deposit (null: none). */
    static void treasury(GuildMenu ui, String flash) {
        String g = ui.group();
        if (!ui.store.exists(g)) {
            ui.open();
            return;
        }
        long bank = ui.store.bank(g), wallet = ui.store.wallet(ui.me), mine = ui.store.given(g, ui.me);
        int goal = ui.store.goal(g);
        int suggestion = goal >= 0 ? goal : GuildTree.suggestion(ui.store.mask(g));
        long target = suggestion >= 0 ? GuildTree.cost(suggestion) : 0;
        long missing = Math.max(0, target - bank);

        GuildCanvas canvas = new GuildCanvas();
        canvas.text(L, 66, 26, number(bank) + " PG", GOLD, LEFT, 100);
        canvas.text(S, 58, 45, number(wallet) + " PG", TEXT, LEFT, 52);
        canvas.text(S, 112, 45, number(mine) + " PG", TEXT, LEFT, 54);
        String goalText;
        String goalColor = TEXT;
        if (flash != null) {
            goalText = flash;
            goalColor = SUCCESS;
        } else if (suggestion < 0) goalText = "Całe drzewko kupione — skarbiec czeka na przyszłość";
        else if (missing == 0)
            goalText = (goal >= 0 ? "Cel: " : "Następne: ") + GuildTree.NAMES[suggestion] + " • zebrane ✓";
        else
            goalText = (goal >= 0 ? "Cel: " : "Następne: ") + GuildTree.NAMES[suggestion] + " • brakuje "
                    + number(missing) + " PG";
        if (missing == 0 && flash == null && suggestion >= 0) goalColor = SUCCESS;
        canvas.text(S, 17, 55, goalText, goalColor, LEFT, 150);
        if (target > 0) {
            int filled = (int) Math.min(50, bank * 50 / target);
            for (int i = 0; i < filled; i++)
                canvas.glyph(12 + 3 * i, GuildArt.SEG_GOAL, GuildArt.SEG_ADVANCE, missing == 0 ? SUCCESS : GOLD);
        }
        for (int i = 0; i < 6; i++) {
            int first = 27 + 9 * (i / 3) + 3 * (i % 3);
            int x = GuildArt.x(first) + 19, y = GuildArt.y(first);
            if (i < 4) {
                if (wallet < AMOUNTS[i]) canvas.text(S, x, y + 10, "za mało PG", WARNING, LEFT, 34);
            } else if (i == 4)
                canvas.text(S, x, y + 10, GuildMenu.shortNumber(wallet) + " PG", wallet > 0 ? GOLD : WARNING, LEFT, 34);
            else canvas.text(S, x, y + 10, "wpisz kwotę", MUTED, LEFT, 34);
        }
        GuildScreen screen = new GuildScreen(GuildArt.title(
                ui.player, GuildArt.TREASURY, canvas, GuildMenu.plain("<#F6C453>Skarbiec • <v0> PG", number(bank))));

        var summary = ui.hidden(ui.item(Material.CHEST)
                .name(LegendStyle.GOLD + "Skarbiec: " + number(bank) + " PG")
                .line("Twoje PG: " + LegendStyle.TEXT + number(wallet))
                .line("Twój wkład (od aktualizacji): " + LegendStyle.TEXT + number(mine) + " PG")
                .line("PG zdobywasz za zwycięstwa w lochach.")
                .line("Wpłat nie da się cofnąć."));
        for (int slot : GuildScreen.rect(0, 17)) screen.set(slot, summary.clone());
        if (flash != null)
            screen.set(1, ui.icon(ui.item(Material.GLOWSTONE_DUST).name(LegendStyle.SUCCESS + flash), "sparkle"));

        long toGoal = Math.min(wallet, missing);
        var goalItem = ui.item(Material.RED_BANNER)
                .name(LegendStyle.TEXT + (goal >= 0 ? "Wspólny cel" : "Najbliższe ulepszenie"))
                .line(suggestion < 0 ? "Całe drzewko jest kupione." : GuildTree.label(suggestion))
                .line(suggestion < 0 ? "" : "Koszt: " + LegendStyle.GOLD + number(target) + " PG")
                .line(suggestion < 0 ? "" : "Brakuje: " + LegendStyle.TEXT + number(missing) + " PG");
        if (goal < 0 && suggestion >= 0) goalItem.line("Lider lub zastępca może ustawić cel w drzewku.");
        if (toGoal > 0) goalItem.action("Kliknij", "wpłać " + number(toGoal) + " PG na cel");
        screen.buttons(GuildScreen.rect(18, 26), ui.hidden(goalItem), () -> {
            if (toGoal > 0) {
                ui.click();
                deposit(ui, toGoal);
            }
        });

        String[] icons = {"coins_1", "coins_2", "coins_3", "coins_4", "sack", "quill"};
        for (int i = 0; i < 6; i++) {
            int first = 27 + 9 * (i / 3) + 3 * (i % 3);
            long value = i < 4 ? AMOUNTS[i] : i == 4 ? wallet : -1;
            LegendStyle.Builder item;
            Runnable action;
            boolean can = value > 0 && value <= wallet;
            if (i == 5) {
                item = ui.item(Material.FEATHER)
                        .name(LegendStyle.TEXT + "Inna kwota")
                        .line("Wpisz na czacie: /legendy gildia wplac KWOTA")
                        .line("(np. 2500 albo 2,5k). Potem potwierdzisz.")
                        .action("Kliknij", "wpisz kwotę na czacie");
                action = () -> {
                    ui.click();
                    ui.player.closeInventory();
                    ui.player.sendMessage(LegendStyle.text(LegendStyle.GOLD
                            + "<click:suggest_command:'/legendy gildia wplac '>[Kliknij i dopisz kwotę]</click>"
                            + LegendStyle.MUTED + " • masz " + number(wallet) + " PG"));
                };
            } else {
                item = ui.item(can ? Material.GOLD_NUGGET : Material.GRAY_DYE)
                        .name((can ? LegendStyle.GOLD : LegendStyle.LOCKED) + (i == 4 ? "Całe saldo: " : "Wpłać ")
                                + number(Math.max(0, value)) + " PG")
                        .line(can ? "Przejdziesz do potwierdzenia." : "Masz tylko " + number(wallet) + " PG.");
                if (can) item.action("Kliknij", "wpłać do skarbca");
                action = can
                        ? () -> {
                            ui.click();
                            deposit(ui, value);
                        }
                        : () -> ui.deny("Masz za mało punktów gildii.");
            }
            screen.button(first, ui.icon(item, can || i == 5 ? icons[i] : "coins_off"), action);
            screen.button(first + 1, ui.hidden(item), action);
            screen.button(first + 2, ui.hidden(item), action);
        }
        screen.buttons(
                new int[] {46, 47},
                ui.icon(
                        ui.item(Material.GOLD_INGOT)
                                .name(LegendStyle.TEXT + "Ranking wpłat")
                                .action("Kliknij", "kto wpłacił najwięcej"),
                        "ranking"),
                () -> {
                    ui.click();
                    ranking(ui, 0);
                });
        screen.buttons(
                new int[] {51, 52},
                ui.icon(
                        ui.item(Material.WRITABLE_BOOK)
                                .name(LegendStyle.TEXT + "Kronika: wpłaty")
                                .action("Kliknij", "pokaż historię wpłat"),
                        "chronicle"),
                () -> {
                    ui.click();
                    GuildChronicleScreen.open(ui, 0, Chronicle.Filter.MONEY);
                });
        ui.nav(screen, "panel gildii", ui::home);
        ui.show(screen);
    }

    /** Confirmation of a deposit of {@code value} PG. */
    static void deposit(GuildMenu ui, long value) {
        String g = ui.group();
        var check = ui.store.checkDeposit(ui.me, value);
        if (check != GuildLedger.Check.OK) {
            ui.deny(check.message + ".");
            if (ui.store.exists(g)) treasury(ui, null);
            else ui.open();
            return;
        }
        long bank = ui.store.bank(g), wallet = ui.store.wallet(ui.me);
        GuildCanvas canvas = new GuildCanvas();
        canvas.text(L, 88, 50, number(value) + " PG", GOLD, CENTER, 150);
        canvas.text(S, 88, 64, "Twoje PG: " + number(wallet) + " → " + number(wallet - value), TEXT, CENTER, 156);
        canvas.text(S, 88, 73, "Skarbiec: " + number(bank) + " → " + number(bank + value), MUTED, CENTER, 156);
        GuildScreen screen = new GuildScreen(GuildArt.title(
                ui.player, GuildArt.DEPOSIT, canvas, GuildMenu.plain("<#F6C453>Wpłacić <v0> PG?", number(value))));
        var info = ui.hidden(ui.item(Material.GOLD_INGOT)
                .name(LegendStyle.GOLD + "Wpłata: " + number(value) + " PG")
                .line("Do skarbca gildii <v0>.", Placeholder.unparsed("v0", g))
                .line("Wpłaty nie da się cofnąć."));
        for (int slot : GuildScreen.rect(0, 35)) screen.set(slot, info.clone());
        Runnable pay = screen.once(() -> pay(ui, value));
        var yes = ui.item(Material.LIME_CONCRETE)
                .name(LegendStyle.SUCCESS + "Wpłać " + number(value) + " PG")
                .line("Saldo sprawdzimy jeszcze raz.")
                .action("Kliknij", "potwierdź wpłatę");
        screen.button(36, ui.icon(yes, "check"), pay);
        screen.buttons(new int[] {37, 38, 39}, ui.hidden(yes), pay);
        var no = ui.item(Material.RED_CONCRETE)
                .name(LegendStyle.ERROR + "Anuluj")
                .action("Kliknij", "wróć do skarbca");
        Runnable cancel = () -> {
            ui.click();
            treasury(ui, null);
        };
        screen.button(41, ui.icon(no, "cross"), cancel);
        screen.buttons(new int[] {42, 43, 44}, ui.hidden(no), cancel);
        screen.button(LegendStyle.BACK, LegendStyle.back(ui.player, "skarbiec"), cancel);
        screen.button(LegendStyle.CLOSE, LegendStyle.close(ui.player), () -> ui.player.closeInventory());
        ui.show(screen);
    }

    /** The transfer itself (main thread, one step in {@link Guilds#donate}). */
    private static void pay(GuildMenu ui, long value) {
        var check = ui.store.checkDeposit(ui.me, value);
        if (check != GuildLedger.Check.OK || !ui.store.donate(ui.me, value)) {
            ui.deny((check == GuildLedger.Check.OK ? "Wpłata nie przeszła" : check.message) + ".");
            if (ui.store.exists(ui.group())) treasury(ui, null);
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
                LegendStyle.text(LegendStyle.SUCCESS + "Wpłacono " + number(value) + " PG do skarbca gildii."));
        ui.store.notifyOthers(
                ui.group(),
                "<#F6C453>Gildia • <#F1F5FF><who></#F1F5FF> wpłaca " + number(value) + " PG do skarbca",
                ui.me);
        treasury(ui, "✓ Wpłacono " + number(value) + " PG — dziękujemy!");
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
        int pages = GuildLedger.pages(rows.size(), RANKING_ROWS);
        int page = GuildLedger.clampPage(requested, rows.size(), RANKING_ROWS);
        List<GuildLedger.Row> shown = GuildLedger.page(rows, page, RANKING_ROWS);
        int mine = GuildLedger.position(rows, ui.me);

        GuildCanvas canvas = new GuildCanvas();
        for (int r = 0; r < shown.size(); r++) {
            var row = shown.get(r);
            int y = 17 + 18 * r;
            boolean me = row.id().equals(ui.me), member = g.equals(ui.store.guild(row.id()));
            if (row.place() > 3) canvas.text(M, 34, y + 5, "#" + row.place(), MUTED, CENTER, 18);
            canvas.text(M, 46, y + 1, row.name(), me ? TURQUOISE : TEXT, LEFT, 70);
            canvas.text(
                    S,
                    46,
                    y + 10,
                    (me ? "to ty • " : "") + (member ? roleText(ui, g, row.id()) : "poza gildią"),
                    MUTED,
                    LEFT,
                    70);
            canvas.text(M, 166, y + 5, number(row.amount()) + " PG", row.place() == 1 ? GOLD : TEXT, RIGHT, 52);
        }
        if (rows.isEmpty()) {
            canvas.text(M, 88, 42, "Nikt jeszcze nie wpłacił", TEXT, CENTER, 156);
            canvas.text(S, 88, 54, "Wpłać punkty w skarbcu i zostań pierwszy!", MUTED, CENTER, 156);
        } else if (rows.size() == 1) canvas.text(S, 88, 40, "Na razie jedyna osoba w rankingu.", MUTED, CENTER, 156);
        canvas.text(
                S,
                88,
                128,
                (mine < 0 ? "Ty: brak wpłat" : "Ty: #" + rows.get(mine).place()) + " • strona " + (page + 1) + "/"
                        + pages,
                MUTED,
                CENTER,
                116);
        GuildScreen screen = new GuildScreen(GuildArt.title(
                ui.player,
                GuildArt.RANKING,
                canvas,
                LegendStyle.text(LegendStyle.GOLD + "Ranking wpłat (od aktualizacji)")));
        for (int r = 0; r < shown.size(); r++) {
            var row = shown.get(r);
            boolean member = g.equals(ui.store.guild(row.id()));
            var item = ui.item(Material.PLAYER_HEAD)
                    .name(
                            (row.place() == 1 ? LegendStyle.GOLD : LegendStyle.TEXT) + "#" + row.place() + " <v0>",
                            Placeholder.unparsed("v0", row.name()))
                    .line("Wpłaty od aktualizacji: " + LegendStyle.GOLD + number(row.amount()) + " PG")
                    .line(
                            member
                                    ? roleText(ui, g, row.id()) + " • " + ui.presence(row.id())
                                    : "Już nie należy do gildii");
            if (member) item.action("Kliknij", "otwórz profil");
            UUID id = row.id();
            int back = page;
            Runnable open = member
                    ? () -> {
                        ui.click();
                        GuildPeopleScreens.profile(ui, id, () -> ranking(ui, back));
                    }
                    : () -> {};
            screen.button(9 * r, ui.head(id, item), open);
            if (row.place() <= 3) screen.button(9 * r + 1, ui.icon(item, "medal_" + row.place()), open);
            else screen.button(9 * r + 1, ui.hidden(item), open);
            for (int c = 2; c < 9; c++) screen.button(9 * r + c, ui.hidden(item), open);
        }
        ui.pages(screen, page, pages, p -> ranking(ui, p));
        ui.nav(screen, "panel gildii", ui::home);
        ui.show(screen);
    }

    static String roleText(GuildMenu ui, String g, UUID id) {
        return ui.store.role(g, id).label;
    }
}
