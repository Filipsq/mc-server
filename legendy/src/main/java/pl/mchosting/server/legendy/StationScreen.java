package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import pl.mchosting.server.legendy.Expedition.Member;

/**
 * Windows of the smaller Colosseum stations (index of {@link Plaza#NAMES}): bestiary (2), duo
 * trade (3), daily quest (5), hall of records (6) and the Eclipse gallery (7), on the plain board.
 */
final class StationScreen extends MenuScreen {
    static final int BESTIARY = 2, TRADE = 3, DAILY = 5, RECORDS = 6, GALLERY = 7;
    static final int DAILY_REWARD = 150;

    private final int station;
    private int page;

    StationScreen(Menus menus, Member member, int station) {
        super(menus, member);
        this.station = station;
        this.page = Math.clamp(member.roster.unlocked / 5 + (station == GALLERY ? 1 : 0), 0, pages() - 1);
    }

    private int pages() {
        return station == GALLERY ? 11 : 10;
    }

    private boolean paged() {
        return station == BESTIARY || station == RECORDS || station == GALLERY;
    }

    private String pageName() {
        return station == GALLERY && page == 0
                ? "Pierwsze Legendy"
                : Atlas.REGIONS[page - (station == GALLERY ? 1 : 0)];
    }

    @Override
    Component title() {
        String name = Plaza.NAMES[station] + (paged() ? " • " + pageName() : "");
        return new MenuArt.Title(MenuArt.BOARD)
                .label(LegendStyle.text("<#F1F5FF>" + name), 10)
                .build(player, "<dark_gray>" + name);
    }

    @Override
    void fill() {
        put(
                4,
                item(Material.BOOK)
                        .name(GOLD + Plaza.NAMES[station])
                        .line(Plaza.INFO[station])
                        .hidden(player)
                        .build(),
                (Runnable) null);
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
                        .line(MUTED + new Hazard(page, 0, 0, true, Hazard.SIGNATURE).cue())
                        .model(new NamespacedKey("mchosting", "legendy/phase" + page + "_head"))
                        .build(),
                (Runnable) null);
    }

    private void trade() {
        put(
                22,
                item(Material.EMERALD)
                        .name(GOLD + "Wymiana w duecie")
                        .line("Każdy z graczy wybiera jednego duplikata:")
                        .line("Shift+PPM na pomocniku w kolekcji.")
                        .line("Potwierdź wymianę po sprawdzeniu obu ofert.")
                        .line(MUTED + "Duet: /legendy zapros NICK")
                        .action("LPM", "otwórz kolekcję pomocników")
                        .build(),
                () -> menus.companions(member));
    }

    private void daily() {
        var now = java.time.ZonedDateTime.now(pl.mchosting.server.api.DailyReward.NETWORK_ZONE);
        var remaining =
                java.time.Duration.between(now, now.toLocalDate().plusDays(1).atStartOfDay(now.getZone()));
        int day = (int) now.toLocalDate().toEpochDay();
        boolean paid = Plaza.get(member, "paid") == day;
        boolean won = Plaza.get(member, "won") == day;
        put(
                20,
                item(Material.CLOCK)
                        .name(TURQUOISE + "Odnowienie zlecenia")
                        .line(TEXT + "%d godz. %02d min".formatted(remaining.toHours(), remaining.toMinutesPart()))
                        .line("Codziennie o północy • czas polski")
                        .build(),
                (Runnable) null);
        var chest = item(Material.CHEST)
                .name(GOLD + "Pokonaj dowolnego bossa • ◆ " + DAILY_REWARD)
                .line(
                        paid
                                ? SUCCESS + "✓ Dziś już odebrano"
                                : won ? SUCCESS + "✓ Zlecenie wykonane" : "Ukończ 10. salę dowolnego lochu.");
        if (won && !paid) chest.action("LPM", "odbierz ◆ " + DAILY_REWARD);
        put(24, chest.glow(won && !paid).build(), () -> {
            int today = Plaza.today();
            if (Plaza.get(member, "won") == today && Plaza.get(member, "paid") != today) {
                Plaza.set(member, "paid", today);
                member.roster.gems += DAILY_REWARD;
                member.save();
                member.tell(GOLD + "Zlecenie dnia • +" + DAILY_REWARD + " ◆");
                player.playSound(player, Sound.ENTITY_PLAYER_LEVELUP, .7f, 1.4f);
            }
            open();
        });
    }

    private void records() {
        for (int i = 0; i < 5; i++) {
            int level = 5 * page + i, time = Plaza.get(member, "time_" + level);
            put(
                    20 + i,
                    item(time == 0 ? Material.PAPER : Material.GOLD_INGOT)
                            .name(GOLD + Atlas.dungeon(level))
                            .line(time == 0 ? MUTED + "Brak wyniku" : TEXT + "Rekord • " + time / 4.0 + " s")
                            .build(),
                    (Runnable) null);
        }
    }

    private void gallery() {
        for (int i = 0; i < 15; i++) {
            int id = 15 * page + i;
            put(
                    11 + i % 5 + i / 5 * 9,
                    item(Material.AMETHYST_SHARD)
                            .name("<light_purple>" + Roster.NAMES[id])
                            .line(Roster.SKILLS[id])
                            .line(
                                    member.roster.xp[id] == 0
                                            ? MUTED + "Nieodkryty"
                                            : TEXT + "Twoje ulepszenie • poziom " + (member.roster.stars[id] + 1))
                            .model(new NamespacedKey("mchosting", "legendy/h" + id + "_s5"))
                            .build(),
                    (Runnable) null);
        }
    }
}
