package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.MenuArt.Align;

/**
 * Windows of the smaller Colosseum stations (index of {@link Plaza#NAMES}): bestiary (2), duo
 * trade (3), daily quest (5), hall of records (6) and the Eclipse gallery (7). Each has its own painted window
 * (legendy_gui_stations.py) with labels in place; the numbers and the state of the button are written over it.
 */
final class StationScreen extends MenuScreen {
    static final int BESTIARY = 2, TRADE = 3, DAILY = 5, RECORDS = 6, GALLERY = 7;
    static final int DAILY_REWARD = 150;
    /** Where the title starts in its bar, and the room it has there. */
    static final int LABEL_X = 8, LABEL_WIDTH = 163;

    private static final int[] BUTTON = {36, 37, 38, 39, 40, 41, 42, 43, 44};

    private final int station;
    private int page;

    StationScreen(Menus menus, Member member, int station) {
        super(menus, member);
        this.station = station;
        this.page = Math.clamp(member.roster.unlocked / 5 + (station == GALLERY ? 1 : 0), 0, pages() - 1);
    }

    private int pages() {
        return station == GALLERY ? 12 : 10;
    }

    private boolean paged() {
        return station == BESTIARY || station == RECORDS || station == GALLERY;
    }

    /** The title of a window over {@code page}; short enough for the bar with every region's name. */
    static String label(int station, int page) {
        return switch (station) {
            case BESTIARY -> "Bestiariusz • " + Atlas.REGIONS[page];
            case RECORDS -> "Rekordy • " + Atlas.REGIONS[page];
            case GALLERY ->
                "Galeria • "
                        + (page == 0
                                ? "Pierwsze Legendy"
                                : page > Atlas.REGIONS.length ? "Ultimate" : Atlas.REGIONS[page - 1]);
            default -> Plaza.NAMES[station];
        };
    }

    /** The painted window of a station. */
    private static int window(int station) {
        return switch (station) {
            case BESTIARY -> MenuArt.BESTIARY;
            case TRADE -> MenuArt.TRADE;
            case DAILY -> MenuArt.DAILY;
            case RECORDS -> MenuArt.RECORDS;
            default -> MenuArt.GALLERY;
        };
    }

    @Override
    Component title() {
        String name = label(station, page);
        var title = new MenuArt.Title(window(station));
        if (paged()) title.label(LegendStyle.text("<#F1F5FF>" + name), LABEL_X);
        switch (station) {
            case RECORDS -> {
                for (int i = 0; i < 5; i++) {
                    int level = 5 * page + i, time = Plaza.get(member, "time_" + level);
                    title.digits(String.valueOf(level + 1), 1 + i, 40, Align.RIGHT, "#F6C453")
                            .digits(
                                    time == 0 ? "-" : seconds(time),
                                    1 + i,
                                    162,
                                    Align.RIGHT,
                                    time == 0 ? "#9AA8C4" : "#64E99B");
                }
            }
            case DAILY -> {
                if (paid()) title.overlay(MenuArt.DAILY_DONE, MenuArt.WIDE_WIDTH, 8);
                else if (won()) title.overlay(MenuArt.DAILY_CLAIM, MenuArt.WIDE_WIDTH, 8);
                var left = remaining();
                title.digits(
                                "%d:%02d".formatted(left.toHours(), left.toMinutesPart()),
                                MenuArt.PEDESTAL,
                                133,
                                Align.CENTER,
                                "#F1F5FF")
                        .digits(
                                "◆" + DAILY_REWARD,
                                MenuArt.ROW4,
                                162,
                                Align.RIGHT,
                                won() && !paid() ? "#F1F5FF" : "#F6C453");
            }
            case GALLERY -> {
                for (int i = 0; i < Roster.GROUP; i++)
                    if (member.roster.owns(Roster.GROUP * page + i)) title.tick(gallerySlot(i));
            }
            default -> {}
        }
        return title.build(player, "<dark_gray>" + name);
    }

    /** A best time (in steps of a quarter of a second) for the live digits, for example "63.5s" or "112s". */
    static String seconds(int time) {
        return (time % 4 == 0 ? String.valueOf(time / 4) : String.valueOf(time / 4.0)) + "s";
    }

    private static int gallerySlot(int i) {
        return 11 + i % 5 + i / 5 * 9;
    }

    private boolean won() {
        return Plaza.get(member, "won") == Plaza.today();
    }

    private boolean paid() {
        return Plaza.get(member, "paid") == Plaza.today();
    }

    /** Time left to the next daily quest: midnight in Poland. */
    private static java.time.Duration remaining() {
        var now = java.time.ZonedDateTime.now(pl.mchosting.server.api.DailyReward.NETWORK_ZONE);
        return java.time.Duration.between(now, now.toLocalDate().plusDays(1).atStartOfDay(now.getZone()));
    }

    @Override
    void fill() {
        switch (station) {
            case BESTIARY -> bestiary();
            case TRADE -> trade();
            case DAILY -> daily();
            case RECORDS -> records();
            case GALLERY -> gallery();
            default -> {}
        }
        if (paged()) {
            if (page > 0) put(LegendStyle.PREVIOUS, LegendStyle.page(player, false, page, pages()), () -> turn(-1));
            if (page < pages() - 1) put(LegendStyle.NEXT, LegendStyle.page(player, true, page, pages()), () -> turn(1));
        }
        back("menu Legend", () -> menus.home(member));
        close();
    }

    private void turn(int step) {
        page = Math.clamp(page + step, 0, pages() - 1);
        ping();
        open();
    }

    private void bestiary() {
        for (int i = 0; i < 10; i++)
            put(
                    11 + i % 5 + i / 5 * 9,
                    item(Material.ZOMBIE_HEAD)
                            .name(SUCCESS + Pack.NAMES[i])
                            .line(Plaza.ROLES[i])
                            .model(new NamespacedKey("mchosting", "legendy/foe" + (10 * page + i)))
                            .build(),
                    (Runnable) null);
        put(
                31,
                item(Material.DRAGON_HEAD)
                        .name(GOLD + Battle.BOSSES[page])
                        .line(Hazard.FORMS[page])
                        .line(MUTED + Hazard.advice(page))
                        .model(new NamespacedKey("mchosting", "legendy/phase" + page + "_head"))
                        .build(),
                (Runnable) null);
    }

    private void trade() {
        area(
                rect(9, 17),
                item(Material.NAME_TAG)
                        .name(GOLD + "1. Zaproś partnera do duetu")
                        .line("Znajomego albo gracza z serwera.")
                        .action("LPM", "otwórz okno Duet")
                        .hidden(player)
                        .build(),
                () -> menus.duo(member));
        step(18, "2. Każdy wybiera kopię do oddania", "Kliknij lewą kartę w oknie wymiany.");
        step(27, "3. Sprawdźcie oferty i potwierdźcie", "Wymiana działa, gdy oboje klikniecie.");
        area(
                BUTTON,
                item(Material.EMERALD)
                        .name(GOLD + "Otwórz wymianę")
                        .line("Tu wybierasz kopię i widzisz, co daje partner.")
                        .action("LPM", "otwórz")
                        .hidden(player)
                        .build(),
                () -> {
                    if (menus.squad.partner(member) == null)
                        deny(WARNING + "Najpierw zaproś kogoś do duetu, to krok 1.");
                    else menus.trade(member, new PaintedScreen.Way("Targ duetu", this::open));
                });
    }

    private void step(int first, String what, String how) {
        area(
                rect(first, first + 8),
                item(Material.PAPER).name(GOLD + what).line(how).hidden(player).build(),
                (Runnable) null);
    }

    private void daily() {
        boolean paid = paid(), won = won();
        area(
                rect(9, 31),
                item(Material.WITHER_SKELETON_SKULL)
                        .name(GOLD + "Dzisiejsze zadanie")
                        .line("Pokonaj bossa: ostatnia sala dowolnego lochu.")
                        .line(won ? SUCCESS + "✓ Wykonane" : WARNING + "○ Jeszcze niewykonane")
                        .hidden(player)
                        .build(),
                (Runnable) null);
        var left = remaining();
        area(
                rect(14, 35),
                item(Material.CLOCK)
                        .name(TURQUOISE + "Nowe zadanie")
                        .line(TEXT + "za %d godz. %02d min".formatted(left.toHours(), left.toMinutesPart()))
                        .line("Codziennie o północy, czas polski.")
                        .hidden(player)
                        .build(),
                (Runnable) null);
        Ware potion = Ware.daily(Plaza.today());
        var reward = item(Material.CHEST)
                .name(GOLD + "Nagroda • ◆ " + DAILY_REWARD + " i " + potion.title)
                .line(TEXT + potion.title + ": " + SUCCESS + Alchemy.offer(potion, 0))
                .line("Każdego dnia inna mikstura od Alchemika.");
        if (paid) reward.line(SUCCESS + "✓ Dziś już odebrano. Wróć jutro.");
        else if (won) reward.line(SUCCESS + "✓ Zadanie wykonane").action("LPM", "odbierz ◆ " + DAILY_REWARD);
        else reward.line("Najpierw pokonaj bossa dowolnego lochu.").action("LPM", "otwórz mapę lochów");
        area(BUTTON, reward.hidden(player).build(), () -> {
            if (!won()) {
                menus.map(member);
                return;
            }
            if (!paid()) {
                Plaza.set(member, "paid", Plaza.today());
                member.roster.gems += DAILY_REWARD;
                Ware gift = Ware.daily(Plaza.today());
                member.satchel.give(gift);
                member.save();
                member.tell(GOLD + "Zlecenie dnia • +" + DAILY_REWARD + " ◆ i " + gift.title);
                member.tell("   " + Alchemy.works(member, gift));
                player.playSound(player, Sound.ENTITY_PLAYER_LEVELUP, .7f, 1.4f);
            }
            open();
        });
    }

    private void records() {
        for (int i = 0; i < 5; i++) {
            int level = 5 * page + i, time = Plaza.get(member, "time_" + level);
            area(
                    rect(9 * i, 9 * i + 8),
                    item(time == 0 ? Material.PAPER : Material.GOLD_INGOT)
                            .name(GOLD + Atlas.dungeon(level))
                            .line(
                                    time == 0
                                            ? "Jeszcze bez wyniku."
                                            : "Twój najlepszy czas: " + TEXT
                                                    + seconds(time).replace("s", " s"))
                            .action("LPM", "pokaż ten loch na mapie")
                            .hidden(player)
                            .build(),
                    () -> menus.map(member, level / 5));
        }
    }

    private void gallery() {
        // The last page holds only the ten ultimate companions.
        for (int i = 0; i < Roster.GROUP && Roster.GROUP * page + i < Roster.NAMES.length; i++) {
            int id = Roster.GROUP * page + i;
            put(
                    gallerySlot(i),
                    item(Material.AMETHYST_SHARD)
                            .name("<light_purple>" + Roster.NAMES[id])
                            .skills(id)
                            .line(
                                    !member.roster.owns(id)
                                            ? MUTED + "○ Jeszcze go nie masz"
                                            : SUCCESS + "✓ Masz go" + TEXT + " • Twoje ulepszenie • poziom "
                                                    + (member.roster.stars[id] + 1))
                            .model(new NamespacedKey("mchosting", "legendy/h" + id + "_s5"))
                            .build(),
                    (Runnable) null);
        }
    }
}
