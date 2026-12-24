package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Chronicle.points;
import static pl.mchosting.server.legendy.GuildCanvas.Align.CENTER;
import static pl.mchosting.server.legendy.GuildCanvas.Align.LEFT;
import static pl.mchosting.server.legendy.GuildCanvas.lower;
import static pl.mchosting.server.legendy.GuildCanvas.upper;
import static pl.mchosting.server.legendy.GuildMenu.GOLD;
import static pl.mchosting.server.legendy.GuildMenu.MUTED;
import static pl.mchosting.server.legendy.GuildMenu.TEXT;
import static pl.mchosting.server.legendy.GuildMenu.number;
import static pl.mchosting.server.legendy.Letters.Size.L;
import static pl.mchosting.server.legendy.Letters.Size.M;
import static pl.mchosting.server.legendy.Letters.Size.S;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import pl.mchosting.server.legendy.GuildArt.Sheet;

/** What the guild has done: its numbers, its bosses and the raid of the day. */
final class GuildRecordScreens {
    private GuildRecordScreens() {}

    // ------------------------------------------------------------------------------------------
    // Numbers

    static void stats(GuildMenu ui) {
        String g = ui.group();
        if (!ui.store.exists(g)) {
            ui.open();
            return;
        }
        var s = GuildLedger.stats(ui.store.data, g);
        GuildCanvas canvas = new GuildCanvas();
        sum(canvas, 0, 0, GuildMenu.coins(M, s.balance(), 50), GOLD);
        sum(canvas, 0, 1, GuildMenu.coins(M, s.spent(), 50), "#A5F7C4");
        sum(canvas, 0, 2, GuildMenu.coins(M, s.total(), 50), TEXT);
        sum(canvas, 1, 0, s.upgrades() + " z " + GuildTree.SIZE, TEXT);
        sum(canvas, 1, 1, number(s.bosses()), TEXT);
        sum(canvas, 1, 2, number(s.depositors()), TEXT);
        canvas.text(S, 88, upper(S, 4), "W rankingu wpłat jest " + points(s.registered()) + ".", TEXT, CENTER, 156);
        canvas.text(
                S,
                88,
                lower(4),
                s.unattributed() == 0 ? "To wszystkie wpłaty tej gildii." : "Reszta wpłynęła, zanim ranking powstał.",
                MUTED,
                CENTER,
                156);
        GuildScreen screen = new GuildScreen(GuildArt.title(
                ui.player, GuildArt.STATS, canvas, LegendStyle.text(LegendStyle.GOLD + "Statystyki gildii")));
        tile(ui, screen, 0, "W skarbcu: " + points(s.balance()), "Tyle można teraz wydać na ulepszenia.");
        tile(ui, screen, 3, "Wydane: " + points(s.spent()), "Tyle kosztowały wszystkie kupione ulepszenia.");
        tile(ui, screen, 6, "Razem: " + points(s.total()), "Tyle gildia zebrała od początku.");
        tile(ui, screen, 18, "Ulepszenia: " + s.upgrades() + " z " + GuildTree.SIZE, "Kupuje je lider w drzewku.");
        tile(ui, screen, 21, "Wygrane walki: " + number(s.bosses()), "Każda wygrana walka każdego z was.");
        tile(ui, screen, 24, "Osoby z wpłatą: " + number(s.depositors()), "Także te, których już z wami nie ma.");
        ui.button(
                screen,
                46,
                48,
                ui.item(Material.GOLD_INGOT)
                        .name(LegendStyle.GOLD + "Ranking wpłat")
                        .action("Kliknij", "zobacz, kto wpłaca najwięcej"),
                () -> GuildMoneyScreens.ranking(ui, 0));
        ui.button(
                screen,
                49,
                51,
                ui.item(Material.WRITABLE_BOOK)
                        .name(LegendStyle.GOLD + "Kronika")
                        .action("Kliknij", "otwórz kronikę"),
                () -> GuildChronicleScreen.open(ui, 0, Chronicle.Filter.ALL));
        ui.help(
                screen,
                "Skąd te liczby?",
                "Skarbiec i wydane razem to wszystko,",
                "co gildia zebrała od początku.",
                "Starsze wpłaty nie mają zapisanego gracza,",
                "dlatego w rankingu może być mniej.");
        ui.nav(screen, "gildia", ui::home);
        ui.show(screen);
    }

    private static void sum(GuildCanvas canvas, int row, int column, String value, String color) {
        canvas.text(M, 34 + 54 * column, upper(M, 2 * row + 1), value, color, CENTER, 50);
    }

    private static void tile(GuildMenu ui, GuildScreen screen, int first, String name, String line) {
        ui.words(
                screen,
                first,
                first + 11,
                ui.item(Material.PAPER).name(LegendStyle.TEXT + name).line(line));
    }

    // ------------------------------------------------------------------------------------------
    // Bosses

    /** How many of the best hunters there is a place for. */
    private static final int HUNTERS = 3;

    static void bosses(GuildMenu ui) {
        String g = ui.group();
        if (!ui.store.exists(g)) {
            ui.open();
            return;
        }
        long wins = GuildLedger.stats(ui.store.data, g).bosses();
        List<UUID> hunters = ui.store.members(g).stream()
                .filter(id -> ui.wins(g, id) > 0)
                .sorted(Comparator.comparingLong((UUID id) -> -ui.wins(g, id)).thenComparing(ui.store::name))
                .limit(HUNTERS)
                .toList();
        var last = ui.store.chronicle(g).stream()
                .filter(e -> e.type() == Chronicle.Type.BOSS)
                .findFirst()
                .orElse(null);
        int day = Plaza.today();
        long raid = Math.min(Challenge.GOAL, ui.store.amount("raid." + day));
        boolean took = ui.store.amount("raidPlayer." + ui.me) == day,
                claimed = ui.store.amount("claimed." + ui.me) == day,
                done = raid >= Challenge.GOAL;
        GuildArt.Raid state = claimed
                ? GuildArt.Raid.TAKEN
                : done
                        ? took ? GuildArt.Raid.REWARD : GuildArt.Raid.OVER
                        : took ? GuildArt.Raid.JOINED : GuildArt.Raid.JOIN;

        GuildCanvas canvas = new GuildCanvas();
        canvas.text(L, 12, 36, number(wins), TEXT, LEFT, 70);
        if (last != null)
            canvas.text(
                    S, 12, lower(1), "ostatnia " + Chronicle.when(last.time(), GuildMenu.today()), "#FFC2C8", LEFT, 66);
        else canvas.text(S, 12, lower(1), "czas na pierwszą", "#FFC2C8", LEFT, 66);
        GuildArt.Bar.RAID.fill(canvas, raid, Challenge.GOAL, TextColor.color(done ? 0x5EE08F : 0xC79BFF));
        canvas.text(S, 88, lower(2), raid + " z " + Challenge.GOAL, TEXT, LEFT, 27);
        canvas.draw(Sheet.RAID, state.ordinal());
        for (int i = 0; i < HUNTERS; i++) {
            int x = 34 + 54 * i;
            if (i < hunters.size()) {
                UUID id = hunters.get(i);
                canvas.text(S, x, upper(S, 4), ui.store.name(id), GuildArt.MEDALS[i], CENTER, 50);
                canvas.text(S, x, lower(4), GuildMenu.wins(ui.wins(g, id)), MUTED, CENTER, 50);
            } else canvas.text(S, x, upper(S, 4), "wolne miejsce", GuildMenu.LOCKED, CENTER, 52);
        }
        GuildScreen screen = new GuildScreen(
                GuildArt.title(ui.player, GuildArt.BOSSES, canvas, LegendStyle.text(LegendStyle.GOLD + "Bossowie")));
        ui.words(
                screen,
                0,
                17,
                ui.item(Material.WITHER_SKELETON_SKULL)
                        .name(LegendStyle.TEXT + "Wygrane walki: " + number(wins))
                        .line("Każda wygrana w lochu albo w Próbach")
                        .line("Mistrzów liczy się dla całej gildii.")
                        .line("Dostajesz za nią też punkty gildii."));
        var raidItem = ui.item(Material.END_CRYSTAL)
                .name("<#D9B8FF>Rajd świata: Nox")
                .line("Cały serwer razem pokonuje Noxa.")
                .line("Dziś: " + LegendStyle.TEXT + raid + " z " + Challenge.GOAL)
                .line("Gdy się uda, każdy z rajdu odbiera")
                .line(LegendStyle.GOLD + points(1000) + LegendStyle.MUTED + ", raz dziennie.");
        ui.button(
                screen,
                18,
                26,
                raidItem.action(
                        "Kliknij",
                        state == GuildArt.Raid.REWARD ? "odbierz w Próbach Mistrzów" : "otwórz Próby Mistrzów"),
                () -> Challenge.open(ui.member, ui.store));
        for (int i = 0; i < HUNTERS; i++) hunter(ui, screen, g, i, i < hunters.size() ? hunters.get(i) : null);
        ui.button(
                screen,
                46,
                51,
                ui.item(Material.NETHERITE_SWORD)
                        .name(LegendStyle.ERROR + "Próby Mistrzów")
                        .line("Koszmar, Boss Rush, Wieża i Rajd świata.")
                        .action("Kliknij", "wybierz próbę"),
                () -> Challenge.open(ui.member, ui.store));
        ui.help(
                screen,
                "Co się tu liczy?",
                "Wygrane walki wszystkich członków,",
                "od wejścia do gildii.",
                "Trójka na dole ma ich najwięcej.");
        ui.nav(screen, "gildia", ui::home);
        ui.show(screen);
    }

    /** One of the three best hunters: the head stands in the middle of the upper row of the tile. */
    private static void hunter(GuildMenu ui, GuildScreen screen, String g, int place, UUID id) {
        int first = 27 + 3 * place;
        if (id == null) {
            ui.words(
                    screen,
                    first,
                    first + 11,
                    ui.item(Material.GRAY_DYE)
                            .name(LegendStyle.MUTED + (place + 1) + ". miejsce")
                            .line("Czeka na kogoś z waszej gildii."));
            return;
        }
        var item = ui.item(Material.PLAYER_HEAD)
                .name(
                        "<" + GuildArt.MEDALS[place] + ">" + (place + 1) + ". <v0>",
                        Placeholder.unparsed("v0", ui.store.name(id)))
                .line("Wygrane walki: " + LegendStyle.TEXT + number(ui.wins(g, id)))
                .line("Ostatnia: " + LegendStyle.TEXT + ui.lastWin(g, id))
                .action("Kliknij", "otwórz profil");
        ui.button(screen, first, first + 11, item, () -> GuildPeopleScreens.profile(ui, id, () -> bosses(ui)));
        GuildPeopleScreens.head(ui, screen, first + 1, id, item);
    }
}
