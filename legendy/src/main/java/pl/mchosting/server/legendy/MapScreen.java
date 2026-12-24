package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.inventory.ItemStack;
import pl.mchosting.server.legendy.DungeonMap.Node;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.MapArt.Button;
import pl.mchosting.server.legendy.MenuArt.Align;
import pl.mchosting.server.legendy.SquadArt.Canvas;
import pl.mchosting.server.legendy.SquadArt.Digits;

/**
 * The adventure map of the 50 dungeons: a landscape for each region (resourcepack/legendy_gui_maps.py) with a sign on
 * every dungeon that says whether it is done, next or locked. A click on a dungeon chooses it, its building and its name
 * too; the button says which one that is and starts it for the whole group. In nightmare mode the same map picks the
 * dungeon of a Koszmar trial.
 */
final class MapScreen extends MenuScreen {
    static final int[] ENTER = {48, 49, 50};
    static final int COUNTER = 8, TALE = 46;

    private int region;
    private int selected;
    private final boolean nightmare;

    MapScreen(Menus menus, Member member, int region, boolean nightmare) {
        super(menus, member);
        this.nightmare = nightmare;
        // The tutorial has only its own short dungeon, the first on the map.
        int unlocked = Tutorial.active(member) ? 0 : member.roster.unlocked;
        this.region = region >= 0 ? region : DungeonMap.defaultPage(unlocked);
        this.selected = DungeonMap.defaultSelection(this.region, unlocked);
    }

    private int partner() {
        Expedition room = menus.room(member);
        if (room == null) return -1;
        for (Member other : room.party) if (other != member) return other.roster.unlocked;
        return -1;
    }

    @Override
    Component title() {
        var title = new MenuArt.Title(MenuArt.MAP_FIRST + region);
        var map = new Canvas(title);
        if (nightmare) map.draw(MapArt.Sheet.NIGHT, 0);
        else
            map.number(
                    Digits.TITLE,
                    member.completedDungeons() + "/" + DungeonMap.DUNGEONS,
                    SquadArt.TITLE_END,
                    Align.RIGHT,
                    SquadArt.GOLD);
        if (selected >= 0) {
            MapArt.choose(map, selected);
            boolean ready = ready();
            map.draw(MapArt.Sheet.ENTER, !ready ? Button.PARTNER : nightmare ? Button.NIGHTMARE : Button.START);
            if (ready) map.draw(MapArt.Sheet.PLACE, selected);
        }
        if (Tutorial.active(member)) TutorialArt.over(title, TutorialArt.Spot.LIT_ENTER, ENTER[0]);
        return title.build(
                player, "<dark_gray>" + (nightmare ? "Koszmar • " : "Mapa lochów • ") + Atlas.REGIONS[region]);
    }

    /** Whether the chosen dungeon can be started by everybody in the group. */
    private boolean ready() {
        return DungeonMap.startable(selected, member.roster.unlocked, partner());
    }

    @Override
    void fill() {
        Roster r = member.roster;
        int done = member.completedDungeons();
        int partner = partner();
        put(
                COUNTER,
                item(Material.FILLED_MAP)
                        .name(GOLD + "Postęp kampanii")
                        .line(TEXT + done + "/50" + MUTED + " ukończonych lochów")
                        .line("Kraina " + (region + 1) + "/10 • " + Atlas.REGIONS[region])
                        .line("Boss krainy: " + Battle.BOSSES[region])
                        .hidden(player)
                        .build(),
                (Runnable) null);
        for (int i = 0; i < DungeonMap.PER_REGION; i++) {
            int dungeon = region * DungeonMap.PER_REGION + i;
            Node state = DungeonMap.state(dungeon, r.unlocked, done, partner);
            large(
                    DungeonMap.area(dungeon),
                    DungeonMap.slotOf(dungeon),
                    node(dungeon, state),
                    () -> select(dungeon, state));
        }
        area(ENTER, enter(partner), () -> enter());
        if (!nightmare && Tale.of(region) != null && Theatre.seen(member, region))
            put(
                    TALE,
                    item(Material.WRITTEN_BOOK)
                            .name(GOLD + "Opowieść wędrowca")
                            .line("Kim był kiedyś " + Battle.BOSSES[region] + "?")
                            .action("LPM", "posłuchaj jeszcze raz")
                            .model(player, "menu", "tale")
                            .build(),
                    () -> menus.tale(member, region));
        if (Tutorial.active(member)) point(ENTER[1]);
        back(nightmare ? "Próby Mistrzów" : "menu Legend", () -> {
            if (nightmare) menus.trials(member);
            else menus.home(member);
        });
        if (region > 0) put(LegendStyle.PREVIOUS, neighbour(region - 1, "previous"), () -> turn(-1));
        if (region < DungeonMap.REGIONS - 1) put(LegendStyle.NEXT, neighbour(region + 1, "next"), () -> turn(1));
        close();
    }

    /** The arrow to the map of another region. */
    private ItemStack neighbour(int other, String arrow) {
        return item(Material.ARROW)
                .name(TURQUOISE + Atlas.REGIONS[other])
                .line("Kraina " + (other + 1) + " z " + DungeonMap.REGIONS)
                .action("LPM", "pokaż tę mapę")
                .model(player, "common", arrow)
                .build();
    }

    private void turn(int step) {
        region = DungeonMap.turn(region, step);
        selected = DungeonMap.defaultSelection(region, member.roster.unlocked);
        ping();
        open();
    }

    private void select(int dungeon, Node state) {
        if (state == Node.LOCKED) {
            deny(WARNING + "Loch " + (dungeon + 1) + " jest zablokowany. Najpierw ukończ loch " + dungeon + ".");
            return;
        }
        selected = dungeon;
        ping();
        open();
    }

    private void enter() {
        if (selected < 0) {
            deny(WARNING + "Ta kraina jest zamknięta. Najpierw ukończ loch " + region * DungeonMap.PER_REGION + ".");
            return;
        }
        if (!ready()) {
            deny(WARNING + "Każdy gracz w duecie musi najpierw ukończyć loch " + selected + ".");
            return;
        }
        player.playSound(player, Sound.BLOCK_END_PORTAL_FRAME_FILL, .8f, 1f);
        if (!menus.start(member, nightmare ? Challenge.NIGHTMARE : Challenge.NORMAL, selected) && menus.idle(member))
            open();
    }

    private Builder node(int dungeon, Node state) {
        boolean chosen = dungeon == selected;
        String icon = switch (state) {
            case DONE -> "node_done";
            case NEXT -> "node_next";
            case BLOCKED -> "node_blocked";
            case LOCKED -> "node_locked";
        };
        Material fallback = switch (state) {
            case DONE -> Material.LIME_CONCRETE;
            case NEXT -> Material.GOLD_BLOCK;
            case BLOCKED -> Material.ORANGE_CONCRETE;
            case LOCKED -> Material.GRAY_CONCRETE;
        };
        String color = state == Node.LOCKED ? MUTED : DungeonMap.boss(dungeon) ? ERROR : GOLD;
        var item = item(fallback)
                .name(color + (DungeonMap.boss(dungeon) ? "☠ " : "") + Atlas.dungeon(dungeon))
                .line(
                        switch (state) {
                            case DONE -> SUCCESS + "✓ Ukończony" + MUTED + " • możesz zagrać ponownie";
                            case NEXT -> GOLD + "★ Następny cel" + MUTED + " • odblokowany";
                            case BLOCKED -> WARNING + "! Partner nie ukończył jeszcze lochu " + dungeon;
                            case LOCKED -> LOCKED + "🔒 Zablokowany" + MUTED + " • ukończ loch " + dungeon;
                        })
                .line(MUTED + "Zasada sali: " + TEXT + Atlas.RULES[dungeon % 5]);
        if (DungeonMap.boss(dungeon)) item.line(ERROR + "Boss krainy: " + TEXT + Battle.BOSSES[dungeon / 5]);
        int record = Plaza.get(member, "time_" + dungeon);
        item.line(MUTED + "Rekord: " + TEXT + (record == 0 ? "brak" : record / 4.0 + " s"));
        if (state == Node.NEXT && !nightmare) {
            int[] eggs = DungeonMap.eggsUnlockedBy(dungeon);
            item.blank().line(GOLD + "Nagroda za pierwsze przejście:");
            if (eggs.length > 0)
                item.line(TEXT + "• loch " + (dungeon + 2) + " i jajka " + (eggs[0] + 1) + "–" + (eggs[1] + 1));
            item.line(TEXT + "• ◆ " + Roster.prize(dungeon, true) + " za bossa");
        }
        if (nightmare && state != Node.LOCKED) item.line(ERROR + "Koszmar: wrogowie mają 2× więcej zdrowia");
        if (state != Node.LOCKED)
            item.action(
                    "LPM",
                    !chosen ? "wybierz ten loch" : state == Node.BLOCKED ? "już wybrany" : "wybrany • kliknij Wejdź");
        if (player.hasResourcePack()) item.model(player, "menu", icon);
        else item.amount(dungeon + 1);
        return item.glow(chosen && !player.hasResourcePack());
    }

    private ItemStack enter(int partner) {
        var item = item(nightmare ? Material.WITHER_SKELETON_SKULL : Material.ENDER_EYE);
        if (selected < 0)
            return item.name(MUTED + "Ta kraina jest zamknięta")
                    .line("Najpierw ukończ loch " + region * DungeonMap.PER_REGION + ".")
                    .hidden(player)
                    .build();
        boolean ok = ready();
        item.name((ok ? SUCCESS : WARNING) + (nightmare ? "Rozpocznij Koszmar" : "Wejdź") + TEXT + " • "
                        + Atlas.dungeon(selected))
                .line(partner >= 0 ? "Wchodzi cały duet." : "Wchodzisz sam. Kogoś zaprosisz w menu: Duet.");
        if (!ok) item.line(WARNING + "Partner musi najpierw ukończyć loch " + selected + ".");
        if (nightmare) item.line(ERROR + "Wrogowie: 2× zdrowia • pełny loch");
        if (ok) item.action("LPM", nightmare ? "rozpocznij Koszmar" : "rozpocznij loch");
        return item.hidden(player).build();
    }
}
