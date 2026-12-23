package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.Sound;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.MenuArt.Align;

/**
 * Próby Mistrzów: the four trials after dungeon 50 as big cards. Click a card to select it; the row
 * under the cards shows its rules, rewards and record, and starts it. Locked (with the reason)
 * until the player has completed dungeon 50.
 */
final class TrialsScreen extends MenuScreen {
    /** Top-left slot of each card (2 columns x 3 rows), in the order of {@link Challenge#TRIALS}. */
    static final int[] CARDS = {9, 11, 14, 16};

    static final int[] RULES = {36, 37}, REWARDS = {38, 39}, START = {41, 42, 43, 44};
    static final int RECORD = 40, COUNTER = 8;

    private int selected;

    TrialsScreen(Menus menus, Member member, int selected) {
        super(menus, member);
        this.selected = Math.clamp(selected, 0, CARDS.length - 1);
    }

    private boolean unlocked() {
        return member.completedDungeons() >= 50;
    }

    @Override
    Component title() {
        int done = member.completedDungeons();
        var title = new MenuArt.Title(MenuArt.CHALLENGES)
                .digits(
                        done + "/50",
                        MenuArt.HEADER_PILL,
                        MenuArt.RIGHT,
                        Align.RIGHT,
                        done >= 50 ? "#F6C453" : "#FFB454");
        if (unlocked()) title.overlay(MenuArt.CARD, MenuArt.CARD_WIDTH, 7 + CARDS[selected] % 9 * 18 - 1);
        else title.overlay(MenuArt.SEALED, MenuArt.SEALED_WIDTH, 13);
        return title.build(player, "<dark_gray>Próby Mistrzów");
    }

    private String record(Challenge trial) {
        return switch (trial) {
            case TOWER -> {
                int floor = Plaza.get(member, "tower");
                yield floor == 0 ? "brak" : "piętro " + floor;
            }
            case RAID ->
                "dziś serwer: " + Math.min(Challenge.GOAL, menus.guilds.amount("raid." + Plaza.today())) + "/"
                        + Challenge.GOAL;
            default -> "brak zapisu (tryb nie zapisuje rekordu)";
        };
    }

    @Override
    void fill() {
        int done = member.completedDungeons();
        put(
                COUNTER,
                item(Material.NETHER_STAR)
                        .name(GOLD + "Warunek prób")
                        .line(TEXT + "Ukończone lochy: " + (done >= 50 ? SUCCESS : WARNING) + done + "/50")
                        .line("W duecie warunek dotyczy obojga graczy.")
                        .action("LPM", "co czeka po 50 lochach")
                        .hidden(player)
                        .build(),
                () -> {
                    player.closeInventory();
                    Endgame.show(member);
                });
        for (int i = 0; i < CARDS.length; i++) {
            Challenge trial = Challenge.TRIALS.get(i);
            int index = i;
            var card = item(Material.PAPER)
                    .name((i == selected ? GOLD + "▶ " : GOLD) + trial.title)
                    .line(TEXT + trial.tagline())
                    .line(MUTED + "Trudność: " + WARNING + trial.difficulty());
            for (String rule : trial.rules()) card.line("• " + rule);
            card.line(MUTED + "Rekord: " + TEXT + record(trial));
            card.action("LPM", i == selected ? "wybrana • kliknij Rozpocznij" : "wybierz tę próbę");
            area(rect(CARDS[i], CARDS[i] + 19), card.hidden(player).build(), () -> {
                selected = index;
                ping();
                open();
            });
        }
        Challenge trial = Challenge.TRIALS.get(selected);
        var rules = item(Material.BOOK).name(TURQUOISE + "Zasady • " + trial.title);
        for (String rule : trial.rules()) rules.line("• " + rule);
        area(RULES, rules.hidden(player).build(), (Runnable) null);
        var rewards = item(Material.CHEST).name(GOLD + "Nagrody • " + trial.title);
        for (String reward : trial.rewards()) rewards.line(reward);
        for (String reward : UltimateEgg.rewards(trial)) rewards.line("<#C8B6FF>✦ " + reward);
        area(REWARDS, rewards.hidden(player).build(), (Runnable) null);
        put(
                RECORD,
                item(Material.GOLDEN_HELMET)
                        .name(GOLD + "Twój rekord • " + trial.title)
                        .line(TEXT + record(trial))
                        .hidden(player)
                        .build(),
                (Runnable) null);
        var start = item(unlocked() ? Material.LIME_DYE : Material.GRAY_DYE);
        if (unlocked())
            start.name(SUCCESS + "Rozpocznij • " + trial.title)
                    .line(
                            trial == Challenge.NIGHTMARE
                                    ? "Najpierw wybierzesz loch na mapie."
                                    : "Startuje cała drużyna.")
                    .action("LPM", trial == Challenge.NIGHTMARE ? "wybierz loch" : "rozpocznij próbę");
        else
            start.name(LOCKED + "🔒 Rozpocznij")
                    .line(WARNING + "Ukończ 50. loch, aby odblokować próby.")
                    .line(TEXT + "Postęp: " + done + "/50")
                    .action("LPM", "otwórz mapę lochów");
        area(START, start.hidden(player).build(), this::start);
        back("menu Legend", () -> menus.home(member));
        home();
        close();
    }

    private void start() {
        if (!unlocked()) {
            deny(WARNING + "Próby Mistrzów odblokujesz po ukończeniu 50. lochu.");
            menus.map(member);
            return;
        }
        Challenge trial = Challenge.TRIALS.get(selected);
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
