package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Chronicle.points;
import static pl.mchosting.server.legendy.GuildCanvas.Align.CENTER;
import static pl.mchosting.server.legendy.GuildCanvas.Align.LEFT;
import static pl.mchosting.server.legendy.GuildCanvas.Align.RIGHT;
import static pl.mchosting.server.legendy.GuildCanvas.lower;
import static pl.mchosting.server.legendy.GuildCanvas.only;
import static pl.mchosting.server.legendy.GuildCanvas.title;
import static pl.mchosting.server.legendy.GuildCanvas.upper;
import static pl.mchosting.server.legendy.GuildMenu.GOLD;
import static pl.mchosting.server.legendy.GuildMenu.LOCKED;
import static pl.mchosting.server.legendy.GuildMenu.MUTED;
import static pl.mchosting.server.legendy.GuildMenu.SUCCESS;
import static pl.mchosting.server.legendy.GuildMenu.TEXT;
import static pl.mchosting.server.legendy.GuildMenu.WARNING;
import static pl.mchosting.server.legendy.GuildMenu.number;
import static pl.mchosting.server.legendy.Letters.Sign.POINT;
import static pl.mchosting.server.legendy.Letters.Size.L;
import static pl.mchosting.server.legendy.Letters.Size.M;
import static pl.mchosting.server.legendy.Letters.Size.S;

import java.util.Objects;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.Particle;
import pl.mchosting.server.legendy.GuildArt.Sheet;

/** The upgrades of the guild: the tree, and one of them with what it gives, the purchase and the common goal. */
final class GuildTreeScreens {
    private GuildTreeScreens() {}

    static String stateColor(GuildTree.State state) {
        return switch (state) {
            case OWNED, MAXED -> SUCCESS;
            case AVAILABLE -> GOLD;
            case SHORT -> WARNING;
            case LOCKED -> LOCKED;
        };
    }

    private static String stateText(GuildTree.State state, long missing) {
        return switch (state) {
            case OWNED, MAXED -> "Kupione";
            case AVAILABLE -> "Można kupić";
            case SHORT -> "Skarbiec ma o " + number(missing) + " za mało";
            case LOCKED -> "Zablokowane";
        };
    }

    private static Material fallback(GuildTree.State state) {
        return switch (state) {
            case OWNED -> Material.EMERALD;
            case MAXED -> Material.NETHER_STAR;
            case AVAILABLE -> Material.GOLD_INGOT;
            case SHORT -> Material.ORANGE_DYE;
            case LOCKED -> Material.GRAY_DYE;
        };
    }

    private static TextColor color(String hex) {
        return Objects.requireNonNull(TextColor.fromHexString(hex));
    }

    // ------------------------------------------------------------------------------------------
    // The tree

    static void tree(GuildMenu ui) {
        String g = ui.group();
        if (!ui.store.exists(g)) {
            ui.open();
            return;
        }
        int mask = ui.store.mask(g), goal = ui.store.goal(g);
        long bank = ui.store.bank(g);

        GuildCanvas canvas = new GuildCanvas();
        for (int b = 0; b < GuildTree.BRANCHES; b++) {
            String gain = GuildTree.gain(b, GuildTree.rank(mask, b));
            canvas.text(S, 7 + 54 * b + 50, title(S), gain, GuildArt.BRANCH_COLORS[b], RIGHT, 18);
            for (int[] edge : GuildTree.EDGES)
                if (GuildTree.owned(mask, GuildTree.index(b, edge[0]))) {
                    boolean both = GuildTree.owned(mask, GuildTree.index(b, edge[1]));
                    GuildArt.edge(canvas, b, edge[0], edge[1], color(both ? GuildArt.BRANCH_COLORS[b] : GOLD));
                }
        }
        for (int i = 0; i < GuildTree.SIZE; i++) GuildArt.node(canvas, i, GuildTree.state(mask, i, bank));
        if (goal >= 0) GuildArt.goalFlag(canvas, goal);
        for (int b = 0; b < GuildTree.BRANCHES; b++)
            for (int row = 0; row < 5; row++) price(canvas, mask, bank, b, row);
        canvas.text(S, 43, only(S, 5), GuildMenu.coins(S, bank, 34), "#FFE9B0", LEFT, 34);
        canvas.text(S, 97, only(S, 5), goalText(goal, bank), goal < 0 ? MUTED : "#E3C8FF", LEFT, 34);

        GuildScreen screen = new GuildScreen(GuildArt.title(
                ui.player, GuildArt.TREE, canvas, LegendStyle.text(LegendStyle.GOLD + "Drzewko ulepszeń gildii")));
        for (int b = 0; b < GuildTree.BRANCHES; b++) branch(ui, screen, b, GuildTree.rank(mask, b));
        for (int i = 0; i < GuildTree.SIZE; i++) upgrade(ui, screen, i, mask, bank, goal == i);
        ui.button(
                screen,
                46,
                48,
                ui.item(Material.CHEST)
                        .name(LegendStyle.GOLD + "Skarbiec")
                        .line("W skarbcu: " + LegendStyle.GOLD + points(bank))
                        .line("Płaci za ulepszenia. Kupuje je lider.")
                        .action("Kliknij", "wpłać punkty"),
                () -> GuildMoneyScreens.treasury(ui));
        if (goal >= 0)
            ui.button(
                    screen,
                    49,
                    51,
                    ui.item(Material.RED_BANNER)
                            .name(LegendStyle.TEXT + "Wspólny cel")
                            .line(GuildTree.NAMES[goal] + " (" + GuildTree.BRANCH_NAMES[GuildTree.branch(goal)] + ")")
                            .line("Zebrane: " + LegendStyle.TEXT + number(Math.min(bank, GuildTree.cost(goal)))
                                    + LegendStyle.MUTED + " z " + number(GuildTree.cost(goal)))
                            .action("Kliknij", "pokaż ulepszenie"),
                    () -> node(ui, goal, false));
        else
            ui.words(
                    screen,
                    49,
                    51,
                    ui.item(Material.WHITE_BANNER)
                            .name(LegendStyle.TEXT + "Wspólny cel")
                            .line("Gildia nie ma jeszcze celu.")
                            .line("Lider albo zastępca klika ulepszenie,")
                            .line("a potem „Ustaw cel”."));
        ui.help(
                screen,
                "Jak czytać drzewko?",
                "Zaczynasz od dołu i kupujesz coraz wyżej.",
                LegendStyle.SUCCESS + "Jasne z haczykiem" + LegendStyle.MUTED + ": kupione",
                LegendStyle.GOLD + "W złotej ramce" + LegendStyle.MUTED + ": można kupić",
                LegendStyle.TEXT + "Szara ramka" + LegendStyle.MUTED + ": w skarbcu jest za mało",
                LegendStyle.TEXT + "Przygaszone" + LegendStyle.MUTED + ": najpierw kup to pod spodem",
                "Bonusy działają od następnej wyprawy.");
        ui.nav(screen, "gildia", ui::home);
        ui.show(screen);
    }

    /** "Cel: 43%" for the button of the common goal. */
    private static String goalText(int goal, long bank) {
        if (goal < 0) return "Brak celu";
        long cost = GuildTree.cost(goal);
        return bank >= cost ? "Zebrane" : "Cel: " + (int) (bank * 100 / cost) + "%";
    }

    /** What an upgrade of this row costs, in the free cell beside it; nothing once all of the row is bought. */
    private static void price(GuildCanvas canvas, int mask, long bank, int branch, int row) {
        long cost = 0;
        boolean left = false, buyable = false;
        for (int node = 0; node < GuildTree.NODES; node++) {
            int index = GuildTree.index(branch, node);
            if (GuildArt.row(index) != row) continue;
            cost = GuildTree.cost(index);
            left |= !GuildTree.owned(mask, index);
            buyable |= GuildTree.state(mask, index, bank) == GuildTree.State.AVAILABLE;
        }
        if (!left) return;
        int x = 16 + 18 * (3 * branch + (row % 2 == 0 ? 2 : 1));
        String color = buyable ? GOLD : "#8FA0C8";
        canvas.text(S, x, upper(S, row), number(cost / 1000), color, CENTER, 17);
        canvas.text(S, x, lower(row), "tys.", color, CENTER, 17);
    }

    /** What a branch is good for, over the free cells between its upgrades. */
    private static void branch(GuildMenu ui, GuildScreen screen, int branch, int rank) {
        var item = ui.item(Material.PAPER)
                .name("<" + GuildArt.BRANCH_COLORS[branch] + ">" + GuildTree.BRANCH_NAMES[branch])
                .line("Kupione: " + LegendStyle.TEXT + rank + " z " + GuildTree.NODES)
                .line("Bonus teraz: " + LegendStyle.TEXT + GuildTree.bonus(branch, rank))
                .line("Każde ulepszenie daje " + GuildTree.bonus(branch, 1) + ".")
                .line("Ostatnie dodaje: " + GuildTree.CROWN_EFFECTS[branch] + ".");
        ui.words(screen, 3 * branch, 3 * branch + 38, item);
    }

    private static void upgrade(GuildMenu ui, GuildScreen screen, int index, int mask, long bank, boolean goal) {
        GuildTree.State state = GuildTree.state(mask, index, bank);
        int branch = GuildTree.branch(index);
        long missing = Math.max(0, GuildTree.cost(index) - bank);
        var item = ui.item(fallback(state))
                .name("<" + GuildArt.BRANCH_COLORS[branch] + ">" + GuildTree.NAMES[index])
                .line("Cała gildia: " + LegendStyle.TEXT + GuildTree.bonus(branch, 1));
        if (GuildTree.node(index) == GuildTree.CROWN)
            item.line("I jeszcze: " + LegendStyle.TEXT + GuildTree.CROWN_EFFECTS[branch]);
        if (!GuildTree.owned(mask, index)) item.line("Cena: " + LegendStyle.GOLD + points(GuildTree.cost(index)));
        item.line("<" + stateColor(state) + ">" + stateText(state, missing));
        if (state == GuildTree.State.LOCKED)
            item.line("Najpierw kup: " + LegendStyle.TEXT + GuildTree.missing(mask, index));
        if (goal) item.line("<#E3C8FF>To jest wspólny cel gildii");
        item.action("Kliknij", "zobacz z bliska");
        boolean ring = state == GuildTree.State.AVAILABLE && ui.player.hasResourcePack();
        screen.button(
                GuildArt.slot(index),
                ring ? item.model(ui.player, "guild", "ring").build() : ui.hidden(item),
                () -> {
                    ui.click();
                    node(ui, index, false);
                });
    }

    // ------------------------------------------------------------------------------------------
    // One upgrade

    /** One upgrade; {@code confirming}: the button waits for the second click of the purchase. */
    static void node(GuildMenu ui, int index, boolean confirming) {
        String g = ui.group();
        if (!ui.store.exists(g)) {
            ui.open();
            return;
        }
        int mask = ui.store.mask(g), branch = GuildTree.branch(index), node = GuildTree.node(index);
        long bank = ui.store.bank(g), cost = GuildTree.cost(index), missing = Math.max(0, cost - bank);
        GuildTree.State state = GuildTree.state(mask, index, bank);
        int rank = GuildTree.rank(mask, branch);
        boolean leader = ui.store.owner(g, ui.me), owned = GuildTree.owned(mask, index);
        boolean goal = ui.store.goal(g) == index, planner = ui.store.canInvite(g, ui.me);
        String color = GuildArt.BRANCH_COLORS[branch];

        GuildCanvas canvas = new GuildCanvas();
        canvas.draw(Sheet.BRANCH, branch);
        GuildMenu.heading(canvas, GuildMenu.TITLE_X, GuildTree.NAMES[index], TEXT, 98);
        GuildMenu.aside(canvas, GuildTree.BRANCH_NAMES[branch] + " " + rank + " z " + GuildTree.NODES, color);
        canvas.draw(Sheet.UPGRADE, index);
        canvas.text(L, 34, BIG, GuildTree.gain(branch, rank), owned ? SUCCESS : TEXT, CENTER, 50);
        canvas.draw(Sheet.BONUS, branch);
        if (owned) canvas.draw(Sheet.BOUGHT, 0);
        else
            canvas.text(L, 142, BIG, GuildTree.gain(branch, rank + 1), SUCCESS, CENTER, 50)
                    .draw(Sheet.BONUS, branch, 0, 108);

        boolean crown = node == GuildTree.CROWN;
        String first, second, firstColor = stateColor(state);
        if (state == GuildTree.State.LOCKED) {
            first = "Najpierw kup: " + GuildTree.missing(mask, index);
            firstColor = WARNING;
            second = "Drzewko kupuje się od dołu do góry.";
        } else if (crown) {
            first = "I jeszcze: " + GuildTree.CROWN_EFFECTS[branch];
            firstColor = GOLD;
            second = owned ? "Cała gałąź jest wasza!" : "Ostatnie ulepszenie tej gałęzi.";
        } else {
            first = owned ? "Bonus działa dla całej gildii." : "Bonus dostanie cała gildia, na zawsze.";
            firstColor = owned ? SUCCESS : TEXT;
            second = owned ? "Kupujcie dalej w górę drzewka." : "Działa od następnej wyprawy.";
        }
        canvas.text(S, 88, upper(S, 3), first, firstColor, CENTER, 156);
        canvas.text(S, 88, lower(3), second, MUTED, CENTER, 156);

        GuildArt.Goal flag =
                owned || !planner && !goal ? GuildArt.Goal.OFF : goal ? GuildArt.Goal.IS_SET : GuildArt.Goal.SET;
        canvas.draw(Sheet.GOAL, flag.ordinal());
        GuildArt.Buy buy;
        String label, labelColor = TEXT;
        if (owned) {
            buy = GuildArt.Buy.OFF;
            label = Letters.Sign.TICK + " Kupione";
            labelColor = SUCCESS;
        } else if (state == GuildTree.State.LOCKED) {
            buy = GuildArt.Buy.OFF;
            label = "Zablokowane";
            labelColor = MUTED;
        } else if (state == GuildTree.State.SHORT) {
            buy = GuildArt.Buy.SHORT;
            label = "Brakuje " + number(missing) + " " + POINT;
            labelColor = "#FFC2A8";
        } else if (!leader) {
            buy = GuildArt.Buy.OFF;
            label = "Kupuje tylko lider";
            labelColor = MUTED;
        } else {
            buy = confirming ? GuildArt.Buy.CONFIRM : GuildArt.Buy.BUY;
            label = confirming ? "Na pewno? Kliknij" : "Kup za " + number(cost) + " " + POINT;
        }
        canvas.draw(Sheet.BUY, buy.ordinal()).text(M, 115, only(M, 4), label, labelColor, CENTER, 102);
        canvas.text(S, 149, only(S, 5), number(bank) + " " + POINT, "#FFE9B0", RIGHT, 66);

        GuildScreen screen = new GuildScreen(GuildArt.title(
                ui.player,
                GuildArt.NODE,
                canvas,
                GuildMenu.plain("<#F6C453>Ulepszenie • <v0>", GuildTree.NAMES[index])));
        ui.words(
                screen,
                0,
                35,
                ui.item(fallback(state))
                        .name("<" + color + ">" + GuildTree.NAMES[index])
                        .line("Teraz: " + LegendStyle.TEXT + GuildTree.bonus(branch, rank))
                        .line(
                                owned
                                        ? LegendStyle.SUCCESS + "Kupione, działa dla całej gildii."
                                        : "Po zakupie: " + LegendStyle.SUCCESS + GuildTree.bonus(branch, rank + 1)));
        goalButton(ui, screen, index, flag, owned);
        buyButton(ui, screen, index, buy, label, cost, leader);
        ui.button(
                screen,
                46,
                52,
                ui.item(Material.CHEST)
                        .name(LegendStyle.GOLD + "Skarbiec")
                        .line("W skarbcu: " + LegendStyle.GOLD + points(bank))
                        .action("Kliknij", "wpłać punkty"),
                () -> GuildMoneyScreens.treasury(ui));
        ui.nav(screen, "drzewko", () -> tree(ui));
        ui.show(screen);
    }

    /** The upper edge of the large numbers on the two cards. */
    private static final int BIG = 36;

    private static void goalButton(GuildMenu ui, GuildScreen screen, int index, GuildArt.Goal flag, boolean owned) {
        if (flag == GuildArt.Goal.OFF || !ui.store.canInvite(ui.group(), ui.me)) {
            ui.words(
                    screen,
                    36,
                    38,
                    ui.item(Material.WHITE_BANNER)
                            .name(LegendStyle.MUTED + "Wspólny cel")
                            .line(owned ? "To ulepszenie jest już kupione." : "Cel ustawia lider albo zastępca."));
            return;
        }
        boolean set = flag == GuildArt.Goal.IS_SET;
        screen.buttons(
                GuildScreen.rect(36, 38),
                ui.hidden(ui.item(Material.RED_BANNER)
                        .name(LegendStyle.TEXT + (set ? "To jest wspólny cel" : "Ustaw wspólny cel"))
                        .line("Skarbiec pokaże wszystkim, ile brakuje.")
                        .action("Kliknij", set ? "usuń cel" : "ustaw cel")),
                screen.once(() -> {
                    if (ui.store.setGoal(ui.me, set ? -1 : index)) ui.sound("minecraft:item.book.page_turn", 0.8f, 1f);
                    else ui.deny("Cel ustawia lider albo zastępca.");
                    node(ui, index, false);
                }));
    }

    private static void buyButton(
            GuildMenu ui, GuildScreen screen, int index, GuildArt.Buy buy, String label, long cost, boolean leader) {
        String plain = switch (buy) {
            case BUY -> "Kup za " + points(cost);
            case CONFIRM -> "Na pewno kupić?";
            case SHORT -> "Za mało w skarbcu";
            case OFF -> label.replace(Letters.Sign.TICK.toString(), "").trim();
        };
        var item = ui.item(
                        buy == GuildArt.Buy.BUY || buy == GuildArt.Buy.CONFIRM
                                ? Material.LIME_CONCRETE
                                : Material.GRAY_CONCRETE)
                .name((buy == GuildArt.Buy.BUY || buy == GuildArt.Buy.CONFIRM ? LegendStyle.SUCCESS : LegendStyle.MUTED)
                        + plain);
        switch (buy) {
            case BUY -> {
                item.line("Płaci skarbiec. Zakupu nie da się cofnąć.");
                item.action("Kliknij", "dalej");
                ui.button(screen, 39, 44, item, () -> node(ui, index, true));
            }
            case CONFIRM -> {
                item.line("Skarbiec zapłaci " + LegendStyle.GOLD + points(cost) + LegendStyle.MUTED + ".");
                item.action("Kliknij", "kup teraz");
                screen.buttons(GuildScreen.rect(39, 44), ui.hidden(item), screen.sure(() -> purchase(ui, index)));
            }
            case SHORT -> {
                item.line(leader ? "Wpłaćcie razem resztę." : "Wpłaćcie razem resztę, a lider kupi.");
                item.action("Kliknij", "otwórz skarbiec");
                ui.button(screen, 39, 44, item, () -> GuildMoneyScreens.treasury(ui));
            }
            case OFF -> ui.words(screen, 39, 44, item);
        }
    }

    /** The purchase, checked again now: leader, requirements and balance. */
    private static void purchase(GuildMenu ui, int index) {
        String g = ui.group();
        if (!ui.store.owner(g, ui.me)) {
            ui.deny("Kupować może tylko lider.");
        } else if (!ui.store.buy(ui.me, index)) {
            ui.deny("Nie udało się: skarbiec albo drzewko zmieniły się w międzyczasie.");
        } else {
            ui.sound("minecraft:block.anvil.use", 0.5f, 1.3f);
            ui.sound("minecraft:ui.toast.challenge_complete", 0.6f, 1.2f);
            ui.player
                    .getWorld()
                    .spawnParticle(
                            Particle.TOTEM_OF_UNDYING, ui.player.getLocation().add(0, 1, 0), 40, .4, .6, .4, .3);
            ui.player.sendMessage(
                    GuildMenu.plain("<#64E99B>Kupiono: <#F1F5FF><v0></#F1F5FF>!", GuildTree.label(index)));
        }
        tree(ui);
    }
}
