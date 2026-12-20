package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.GuildCanvas.Align.CENTER;
import static pl.mchosting.server.legendy.GuildCanvas.Align.LEFT;
import static pl.mchosting.server.legendy.GuildCanvas.Align.RIGHT;
import static pl.mchosting.server.legendy.GuildCanvas.Size.M;
import static pl.mchosting.server.legendy.GuildCanvas.Size.S;
import static pl.mchosting.server.legendy.GuildMenu.MUTED;
import static pl.mchosting.server.legendy.GuildMenu.TEXT;
import static pl.mchosting.server.legendy.GuildMenu.TURQUOISE;

import java.time.LocalDate;
import java.util.List;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;

/** The chronicle: one readable row per event, newest first, with a type filter and pages. */
final class GuildChronicleScreen {
    static final int ROWS = 5;

    private GuildChronicleScreen() {}

    static String color(Chronicle.Type type) {
        return switch (type) {
            case DEPOSIT, GOAL_FUNDED -> GuildMenu.GOLD;
            case JOIN, OFFICER, FOUNDED -> GuildMenu.SUCCESS;
            case LEAVE, KICK, DEMOTE -> GuildMenu.WARNING;
            case LEADER -> GuildMenu.GOLD;
            case UPGRADE, GOAL_SET -> TURQUOISE;
            case BOSS -> GuildMenu.ERROR;
            case OTHER -> MUTED;
        };
    }

    static void open(GuildMenu ui, int requested, Chronicle.Filter filter) {
        String g = ui.group();
        if (!ui.store.exists(g)) {
            ui.open();
            return;
        }
        List<Chronicle.Entry> all = ui.store.chronicle(g);
        List<Chronicle.Entry> entries = Chronicle.filter(all, filter);
        int pages = GuildLedger.pages(entries.size(), ROWS);
        int page = GuildLedger.clampPage(requested, entries.size(), ROWS);
        List<Chronicle.Entry> shown = GuildLedger.page(entries, page, ROWS);
        LocalDate today = LocalDate.now(Chronicle.ZONE);

        GuildCanvas canvas = new GuildCanvas();
        for (int r = 0; r < shown.size(); r++) {
            var e = shown.get(r);
            int y = 17 + 18 * r;
            canvas.text(M, 26, y + 1, e.sentence(), TEXT, LEFT, 140);
            String when = e.time() == null
                    ? "data nieznana"
                    : Chronicle.day(e.time(), today) + " • " + Chronicle.clock(e.time());
            canvas.text(S, 26, y + 10, when, MUTED, LEFT, 80);
            canvas.text(S, 166, y + 10, e.type().label, color(e.type()), RIGHT, 60);
        }
        if (entries.isEmpty()) {
            canvas.text(
                    M,
                    88,
                    42,
                    all.isEmpty() ? "Kronika jest jeszcze pusta" : "Brak wpisów tego rodzaju",
                    TEXT,
                    CENTER,
                    156);
            canvas.text(S, 88, 54, "Zmień filtr przyciskiem z lejkiem.", MUTED, CENTER, 156);
        }
        canvas.text(S, 88, 128, filter.label + " • strona " + (page + 1) + "/" + pages, MUTED, CENTER, 116);
        GuildScreen screen = new GuildScreen(GuildArt.title(
                ui.player,
                GuildArt.CHRONICLE,
                canvas,
                LegendStyle.text(LegendStyle.GOLD + "Kronika gildii • " + filter.label)));
        for (int r = 0; r < shown.size(); r++) {
            var e = shown.get(r);
            var item = ui.item(Material.PAPER)
                    .name("<" + color(e.type()) + ">" + e.type().label)
                    .line(LegendStyle.TEXT + "<v0>", Placeholder.unparsed("v0", e.sentence()))
                    .line(
                            e.time() == null
                                    ? "Data nieznana (stary wpis)"
                                    : Chronicle.day(e.time(), today) + ", " + Chronicle.clock(e.time())
                                            + " (czas polski)")
                    .line("Wpis nr " + e.seq());
            if (!e.player().isEmpty()) item.line("Gracz: <v0>", Placeholder.unparsed("v0", e.player()));
            screen.set(9 * r, ui.icon(item, "event_" + e.type().icon));
            for (int c = 1; c < 9; c++) screen.set(9 * r + c, ui.hidden(item));
        }
        var filterItem = ui.item(Material.HOPPER).name(LegendStyle.TURQUOISE + "Filtr: " + filter.label);
        for (Chronicle.Filter f : Chronicle.Filter.values())
            filterItem.line((f == filter ? LegendStyle.TURQUOISE + "▸ " : "  ") + f.label);
        filterItem.action("LPM", "następny filtr").action("PPM", "poprzedni filtr");
        screen.button(46, ui.icon(filterItem, "filter"), click -> {
            ui.click();
            Chronicle.Filter next = filter;
            int n = Chronicle.Filter.values().length;
            next = click.right() ? Chronicle.Filter.values()[(filter.ordinal() + n - 1) % n] : filter.next();
            open(ui, 0, next);
        });
        ui.pages(screen, page, pages, p -> open(ui, p, filter));
        ui.nav(screen, "panel gildii", ui::home);
        ui.show(screen);
    }
}
