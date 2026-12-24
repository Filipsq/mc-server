package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.Sound;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.MenuArt.Align;

/**
 * Próby Mistrzów: the four trials after dungeon 50 in a list, and a big picture of the chosen one that shows what it is
 * about, with its prizes, the record and the button that starts it (legendy_gui_trials.py, a painted window for each).
 * The button is grey until the player has completed dungeon 50.
 */
final class TrialsScreen extends MenuScreen {
    static final int TRIALS = Challenge.TRIALS.size();
    /** The grey button over the green one, its left edge and its width. */
    static final char LOCKED = '\uEFFF';

    static final int LOCKED_X = 25, LOCKED_WIDTH = 108;
    private static final int[] SCENE = rect(3, 35), PRIZES = rect(36, 41), RECORD = rect(42, 44), START = rect(46, 51);
    private static final int HELP = 52;
    /** The right ends of the live numbers on the plate of the record and on the grey button. */
    private static final int RECORD_END = 164, COUNT_END = 128;

    private int selected;

    TrialsScreen(Menus menus, Member member, int selected) {
        super(menus, member);
        this.selected = Math.clamp(selected, 0, TRIALS - 1);
    }

    /** First character of the painted window of trial {@code index}. */
    static int window(int index) {
        return LegendStyle.COMMON + 4 * (BestiaryScreen.PAGES + index);
    }

    private boolean unlocked() {
        return member.completedDungeons() >= 50;
    }

    private Challenge trial() {
        return Challenge.TRIALS.get(selected);
    }

    @Override
    Component title() {
        var title = new MenuArt.Title(window(selected), true);
        String count = switch (trial()) {
            case TOWER -> floor() == 0 ? "-" : String.valueOf(floor());
            case RAID -> wins() + "/" + Challenge.GOAL;
            default -> "";
        };
        if (!count.isEmpty()) title.digits(count, MenuArt.ROW4, RECORD_END, Align.RIGHT, "#F6C453");
        if (!unlocked())
            title.overlay(LOCKED, LOCKED_WIDTH, LOCKED_X)
                    .digits(member.completedDungeons() + "/50", MenuArt.ROW5, COUNT_END, Align.RIGHT, "#FFB454");
        return title.build(player, "<dark_gray>Próby Mistrzów");
    }

    /** The highest floor of the tower the player has reached. */
    private int floor() {
        return Plaza.get(member, "tower");
    }

    /** Wins of the whole server over Nox today. */
    private int wins() {
        return (int) Math.min(Challenge.GOAL, menus.guilds.amount("raid." + Plaza.today()));
    }

    @Override
    void fill() {
        for (int i = 0; i < TRIALS; i++) {
            Challenge trial = Challenge.TRIALS.get(i);
            int index = i;
            large(
                    rect(9 * i, 9 * i + 2),
                    9 * i,
                    item(Material.PAPER)
                            .name((i == selected ? GOLD + "▶ " : GOLD) + trial.title)
                            .line(TEXT + trial.tagline())
                            .action("LPM", i == selected ? "już wybrana" : "pokaż tę próbę")
                            .hidden(player),
                    () -> {
                        selected = index;
                        ping();
                        open();
                    });
        }
        Challenge trial = trial();
        var rules = item(Material.BOOK)
                .name(TURQUOISE + "Zasady • " + trial.title)
                .line("Trudność: " + WARNING + trial.difficulty());
        for (String rule : trial.rules()) rules.line("• " + rule);
        large(SCENE, SCENE[0], rules.hidden(player), null);
        var prizes = item(Material.CHEST).name(GOLD + "Nagrody • " + trial.title);
        for (String prize : trial.rewards()) prizes.line(prize);
        for (String prize : UltimateEgg.rewards(trial)) prizes.line("<#C8B6FF>✦ " + prize);
        large(PRIZES, PRIZES[0], prizes.hidden(player), null);
        large(RECORD, RECORD[0], (counted(trial) ? record(trial) : prizes).hidden(player), null);
        start(trial);
        put(
                HELP,
                item(Material.NETHER_STAR)
                        .name(GOLD + "Co dalej w Legendach?")
                        .line("Co czeka na Ciebie po 50 lochach.")
                        .action("LPM", "pokaż")
                        .hidden(player)
                        .build(),
                () -> {
                    player.closeInventory();
                    Endgame.show(member);
                });
        back("menu Legend", () -> menus.home(member));
        close();
    }

    /** Whether the game keeps count of something in this trial. */
    private static boolean counted(Challenge trial) {
        return trial == Challenge.TOWER || trial == Challenge.RAID;
    }

    private Builder record(Challenge trial) {
        var item = item(Material.GOLDEN_HELMET);
        if (trial == Challenge.RAID)
            return item.name(GOLD + "Dzisiejszy cel serwera")
                    .line(TEXT + "Wygrane z Noxem: " + GOLD + wins() + "/" + Challenge.GOAL)
                    .line("Liczą się wygrane wszystkich drużyn.");
        return item.name(GOLD + "Twój rekord w Wieży")
                .line(TEXT + (floor() == 0 ? "Jeszcze bez rekordu." : "Najwyższe piętro: " + GOLD + floor()));
    }

    private void start(Challenge trial) {
        var button = item(unlocked() ? Material.LIME_DYE : Material.GRAY_DYE);
        boolean choose = trial == Challenge.NIGHTMARE;
        if (unlocked())
            button.name(SUCCESS + (choose ? "Wybierz loch" : "Rozpocznij") + " • " + trial.title)
                    .line(choose ? "Loch wybierzesz na mapie." : "Startuje cała drużyna.")
                    .action("LPM", choose ? "otwórz mapę" : "rozpocznij próbę");
        else
            button.name(WARNING + "Ukończ 50 lochów")
                    .line("Wtedy odblokujesz wszystkie próby.")
                    .line(TEXT + "Masz już: " + member.completedDungeons() + "/50")
                    .line("W duecie warunek dotyczy obojga graczy.")
                    .action("LPM", "otwórz mapę lochów");
        large(START, START[0], button.hidden(player), this::start);
    }

    private void start() {
        if (!unlocked()) {
            deny(WARNING + "Próby Mistrzów odblokujesz po ukończeniu 50. lochu.");
            menus.map(member);
            return;
        }
        Challenge trial = trial();
        player.playSound(player, Sound.ITEM_TRIDENT_THUNDER, .5f, 1.2f);
        switch (trial) {
            case NIGHTMARE -> menus.nightmare(member);
            case RUSH, TOWER -> {
                if (!menus.start(member, trial, 4) && menus.idle(member)) open();
            }
            case RAID -> {
                if (!menus.guilds.raidReady(member)) open();
                else if (!menus.start(member, trial, 49) && menus.idle(member)) open();
            }
            default -> open();
        }
    }
}
