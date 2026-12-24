package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.GuildCanvas.Align.LEFT;
import static pl.mchosting.server.legendy.GuildCanvas.Align.RIGHT;
import static pl.mchosting.server.legendy.GuildCanvas.lower;
import static pl.mchosting.server.legendy.GuildCanvas.upper;
import static pl.mchosting.server.legendy.Letters.Size.S;

import java.time.LocalDate;
import java.util.List;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import pl.mchosting.server.legendy.GuildArt.Sheet;

/** The chronicle: who did what and when, the newest first, in one of four tabs. */
final class GuildChronicleScreen {
    static final int ROWS = 4;

    /** How wide the line may be that says what somebody did. */
    static final int WORDS = 138;

    /** The first slot of the tab of a {@link Chronicle.Filter} and, after the last one, the end of the row. */
    private static final int[] TABS = {0, 3, 5, 7, 9};

    private static final String[] NAMES = {"Wszystko", "Skarbiec", "Skład", "Bossowie"};

    private GuildChronicleScreen() {}

    static String color(Chronicle.Type type) {
        return switch (type) {
            case DEPOSIT, GOAL_FUNDED, LEADER -> GuildMenu.GOLD;
            case JOIN, OFFICER, FOUNDED, UPGRADE -> GuildMenu.SUCCESS;
            case LEAVE, KICK, DEMOTE -> GuildMenu.WARNING;
            case GOAL_SET -> "#E3C8FF";
            case BOSS -> GuildMenu.ERROR;
            case OTHER -> GuildMenu.MUTED;
        };
    }

    static void open(GuildMenu ui, int requested, Chronicle.Filter filter) {
        String g = ui.group();
        if (!ui.store.exists(g)) {
            ui.open();
            return;
        }
        List<Chronicle.Entry> entries = Chronicle.filter(ui.store.chronicle(g), filter);
        int pages = GuildLedger.pages(entries.size(), ROWS),
                page = GuildLedger.clampPage(requested, entries.size(), ROWS);
        List<Chronicle.Entry> shown = GuildLedger.page(entries, page, ROWS);
        LocalDate today = GuildMenu.today();
        int tab = filter.ordinal();

        GuildCanvas canvas = new GuildCanvas();
        canvas.draw(Sheet.TAB, tab, 0, 18 * TABS[tab]);
        for (int i = 0; i < shown.size(); i++) {
            var entry = shown.get(i);
            int row = i + 1;
            if (i < shown.size() - 1) canvas.draw(Sheet.LINE, 0, row, 0);
            canvas.draw(Sheet.EVENT, entry.type().ordinal(), i, 0);
            String when = Chronicle.when(entry.time(), today);
            GuildMenu.name(canvas, 28, row, entry.who(), GuildMenu.TEXT, 134 - Letters.width(S, when));
            canvas.text(S, 166, upper(S, row), when, GuildMenu.MUTED, RIGHT, 60);
            canvas.text(S, 28, lower(row), entry.line(), color(entry.type()), LEFT, WORDS);
        }
        if (entries.isEmpty())
            GuildMenu.nobody(
                    canvas,
                    GuildArt.Nobody.CHRONICLE,
                    1,
                    "Nic tu jeszcze nie ma",
                    "Zapisujemy tu wszystko, co robi gildia.");
        GuildMenu.page(canvas, page, pages);
        GuildScreen screen = new GuildScreen(GuildArt.title(
                ui.player, GuildArt.CHRONICLE, canvas, LegendStyle.text(LegendStyle.GOLD + "Kronika gildii")));
        for (Chronicle.Filter one : Chronicle.Filter.values()) {
            int first = TABS[one.ordinal()], last = TABS[one.ordinal() + 1] - 1;
            var item = ui.item(Material.PAPER)
                    .name((one == filter ? LegendStyle.GOLD : LegendStyle.TEXT) + NAMES[one.ordinal()])
                    .line(what(one));
            if (one == filter) ui.words(screen, first, last, item);
            else ui.button(screen, first, last, item.action("Kliknij", "pokaż"), () -> open(ui, 0, one));
        }
        for (int i = 0; i < shown.size(); i++) {
            var entry = shown.get(i);
            ui.words(
                    screen,
                    9 * i + 9,
                    9 * i + 17,
                    ui.item(Material.PAPER)
                            .name("<" + color(entry.type()) + ">" + entry.type().label)
                            .line(LegendStyle.TEXT + "<v0>", Placeholder.unparsed("v0", entry.sentence()))
                            .line(Chronicle.when(entry.time(), today)));
        }
        ui.pages(screen, page, pages, p -> open(ui, p, filter));
        ui.nav(screen, "gildia", ui::home);
        ui.show(screen);
    }

    private static String what(Chronicle.Filter filter) {
        return switch (filter) {
            case ALL -> "Wszystko, co zrobiła gildia.";
            case MONEY -> "Wpłaty, ulepszenia i wspólne cele.";
            case PEOPLE -> "Kto dołącza, odchodzi i zmienia rangę.";
            case BOSSES -> "Wygrane walki.";
        };
    }
}
