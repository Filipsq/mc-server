package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.GuildCanvas.Align.CENTER;
import static pl.mchosting.server.legendy.GuildCanvas.Align.LEFT;
import static pl.mchosting.server.legendy.GuildCanvas.Align.RIGHT;
import static pl.mchosting.server.legendy.GuildCanvas.Size.L;
import static pl.mchosting.server.legendy.GuildCanvas.Size.M;
import static pl.mchosting.server.legendy.GuildCanvas.Size.S;
import static pl.mchosting.server.legendy.GuildMenu.GOLD;
import static pl.mchosting.server.legendy.GuildMenu.LOCKED;
import static pl.mchosting.server.legendy.GuildMenu.MUTED;
import static pl.mchosting.server.legendy.GuildMenu.SUCCESS;
import static pl.mchosting.server.legendy.GuildMenu.TEXT;
import static pl.mchosting.server.legendy.GuildMenu.WARNING;
import static pl.mchosting.server.legendy.GuildMenu.number;

import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.inventory.ItemStack;

/** The upgrade tree and the details of one upgrade (with the purchase and the shared goal). */
final class GuildTreeScreens {
    private GuildTreeScreens() {}

    static String stateIcon(int index, GuildTree.State state) {
        String name = switch (state) {
            case OWNED -> "owned";
            case MAXED -> "maxed";
            case AVAILABLE -> "available";
            case SHORT -> "short";
            case LOCKED -> "locked";
        };
        return "node_" + index + "_" + name;
    }

    static String stateColor(GuildTree.State state) {
        return switch (state) {
            case OWNED -> SUCCESS;
            case MAXED, AVAILABLE -> GOLD;
            case SHORT -> WARNING;
            case LOCKED -> LOCKED;
        };
    }

    static String stateText(GuildTree.State state, long missing) {
        return switch (state) {
            case OWNED -> "✓ Kupione";
            case MAXED -> "★ Gałąź ukończona";
            case AVAILABLE -> "Dostępne do kupienia";
            case SHORT -> "Brakuje " + number(missing) + " PG";
            case LOCKED -> "Zablokowane";
        };
    }

    static void tree(GuildMenu ui) {
        String g = ui.group();
        if (!ui.store.exists(g)) {
            ui.open();
            return;
        }
        int mask = ui.store.mask(g);
        long bank = ui.store.bank(g);
        int goal = ui.store.goal(g);
        boolean leader = ui.store.owner(g, ui.me);

        GuildCanvas canvas = new GuildCanvas();
        for (int b = 0; b < GuildTree.BRANCHES; b++)
            canvas.text(S, 7 + 54 * b + 51, 5, GuildTree.rank(mask, b) + "/7", GuildArt.BRANCH_COLORS[b], RIGHT, 16);
        for (int b = 0; b < GuildTree.BRANCHES; b++)
            for (int[] e : GuildTree.EDGES) {
                boolean parent = GuildTree.owned(mask, GuildTree.index(b, e[0]));
                if (!parent) continue;
                boolean child = GuildTree.owned(mask, GuildTree.index(b, e[1]));
                int[] glyph = GuildArt.edge(b, e[0], e[1]);
                canvas.glyph(glyph[0], (char) glyph[1], GuildArt.EDGE_ADVANCE, child ? SUCCESS : GOLD);
            }
        canvas.text(M, 29, 115, number(bank) + " PG", GOLD, LEFT, 48);
        canvas.text(S, 102, 116, goal < 0 ? "brak" : GuildTree.NAMES[goal], goal < 0 ? MUTED : TEXT, LEFT, 48);
        GuildScreen screen = new GuildScreen(GuildArt.title(
                ui.player, GuildArt.TREE, canvas, LegendStyle.text(LegendStyle.GOLD + "Drzewko rozwoju gildii")));

        for (int i = 0; i < GuildTree.SIZE; i++) {
            GuildTree.State state = GuildTree.state(mask, i, bank);
            long missing = Math.max(0, GuildTree.cost(i) - bank);
            int index = i;
            var item = ui.item(fallback(state))
                    .name("<" + stateColor(state) + ">" + GuildTree.NAMES[i])
                    .line(GuildTree.BRANCH_NAMES[GuildTree.branch(i)] + " • " + GuildTree.TITLES[GuildTree.node(i)])
                    .line("<" + stateColor(state) + ">" + stateText(state, missing));
            if (state != GuildTree.State.OWNED && state != GuildTree.State.MAXED)
                item.line("Koszt: " + LegendStyle.GOLD + number(GuildTree.cost(i)) + " PG");
            if (state == GuildTree.State.LOCKED) item.line("Brakuje: " + LegendStyle.TEXT + GuildTree.missing(mask, i));
            if (GuildTree.node(i) == GuildTree.CROWN)
                item.line(LegendStyle.GOLD + GuildTree.CROWN_NAMES[GuildTree.branch(i)] + ": "
                        + GuildTree.CROWN_EFFECTS[GuildTree.branch(i)]);
            if (goal == i) item.line(LegendStyle.TURQUOISE + "⚑ Wspólny cel gildii");
            item.action("Kliknij", state == GuildTree.State.AVAILABLE && leader ? "szczegóły i zakup" : "szczegóły");
            screen.button(GuildArt.slot(i), ui.icon(item.glow(goal == i), stateIcon(i, state)), () -> {
                ui.click();
                node(ui, index, false);
            });
        }
        for (int b = 0; b < GuildTree.BRANCHES; b++) {
            int rank = GuildTree.rank(mask, b);
            var info = ui.hidden(ui.item(Material.PAPER)
                    .name("<" + GuildArt.BRANCH_COLORS[b] + ">" + GuildTree.BRANCH_NAMES[b] + " • " + rank + "/7")
                    .line("Premia teraz: " + LegendStyle.TEXT + GuildTree.bonus(b, rank))
                    .line("Za każdy węzeł: " + GuildTree.bonus(b, 1))
                    .line("Korona: " + GuildTree.CROWN_NAMES[b] + " – " + GuildTree.CROWN_EFFECTS[b])
                    .line("Czytaj od dołu: Iskra → szlaki → Splot → filary → Korona."));
            for (int slot : new int[] {
                10 + 3 * b, 28 + 3 * b, 0 + 3 * b, 2 + 3 * b, 18 + 3 * b, 20 + 3 * b, 36 + 3 * b, 38 + 3 * b
            }) screen.set(slot, info.clone());
        }
        var bankItem = ui.hidden(ui.item(Material.GOLD_INGOT)
                .name(LegendStyle.GOLD + "Skarbiec: " + number(bank) + " PG")
                .line("Ulepszenia kupuje lider ze skarbca.")
                .action("Kliknij", "otwórz skarbiec"));
        screen.buttons(new int[] {46, 47, 48}, bankItem, () -> {
            ui.click();
            GuildMoneyScreens.treasury(ui, null);
        });
        var goalItem = ui.hidden(ui.item(Material.RED_BANNER)
                .name(LegendStyle.TEXT + "Wspólny cel")
                .line(goal < 0 ? "Lider lub zastępca wybiera węzeł" : GuildTree.label(goal))
                .line(goal < 0 ? "i klika „Ustaw jako wspólny cel”." : "Koszt: " + number(GuildTree.cost(goal)) + " PG")
                .action("Kliknij", goal < 0 ? "nic" : "pokaż cel"));
        screen.buttons(new int[] {50, 51, 52}, goalItem, () -> {
            if (goal >= 0) {
                ui.click();
                node(ui, goal, false);
            }
        });
        screen.set(
                49,
                ui.icon(
                        ui.item(Material.BOOK)
                                .name(LegendStyle.TURQUOISE + "Jak czytać drzewko?")
                                .line("Każda kolumna to gałąź, czytaj od dołu.")
                                .line(LegendStyle.SUCCESS + "Zielona ramka ✓" + LegendStyle.MUTED + " – kupione")
                                .line(LegendStyle.GOLD + "Złota, pulsująca" + LegendStyle.MUTED + " – można kupić")
                                .line(LegendStyle.WARNING + "Pomarańczowa" + LegendStyle.MUTED
                                        + " – za mało PG w skarbcu")
                                .line(LegendStyle.LOCKED + "Szara z kłódką" + LegendStyle.MUTED
                                        + " – najpierw poprzedni węzeł")
                                .line(LegendStyle.GOLD + "Złota z gwiazdkami" + LegendStyle.MUTED
                                        + " – Korona, gałąź pełna")
                                .line("Premie działają od następnej wyprawy."),
                        "help"));
        ui.nav(screen, "panel gildii", ui::home);
        ui.show(screen);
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

    /** Details of one upgrade; {@code confirming}: the second step of a purchase. */
    static void node(GuildMenu ui, int index, boolean confirming) {
        String g = ui.group();
        if (!ui.store.exists(g)) {
            ui.open();
            return;
        }
        int mask = ui.store.mask(g);
        long bank = ui.store.bank(g);
        int branch = GuildTree.branch(index), node = GuildTree.node(index);
        GuildTree.State state = GuildTree.state(mask, index, bank);
        long cost = GuildTree.cost(index), missing = Math.max(0, cost - bank);
        int rank = GuildTree.rank(mask, branch);
        boolean leader = ui.store.owner(g, ui.me);
        boolean planner = ui.store.canInvite(g, ui.me);
        boolean owned = GuildTree.owned(mask, index);
        int goal = ui.store.goal(g);
        boolean buyable = state == GuildTree.State.AVAILABLE && leader;
        String color = GuildArt.BRANCH_COLORS[branch];

        GuildCanvas canvas = new GuildCanvas();
        canvas.text(L, 66, 19, GuildTree.NAMES[index], color, LEFT, 102);
        canvas.text(
                S,
                66,
                31,
                GuildTree.BRANCH_NAMES[branch] + " • " + GuildTree.TITLES[node] + " • gałąź " + rank + "/7",
                MUTED,
                LEFT,
                102);
        canvas.text(S, 66, 40, "Teraz: " + GuildTree.bonus(branch, rank), TEXT, LEFT, 102);
        canvas.text(
                S,
                66,
                49,
                owned ? "Ten węzeł jest już kupiony ✓" : "Po zakupie: " + GuildTree.bonus(branch, rank + 1),
                SUCCESS,
                LEFT,
                102);
        if (node == GuildTree.CROWN)
            canvas.text(
                    S,
                    66,
                    58,
                    "+ " + GuildTree.CROWN_NAMES[branch] + ": " + GuildTree.CROWN_EFFECTS[branch],
                    GOLD,
                    LEFT,
                    102);
        else canvas.text(S, 66, 58, "Premia działa od następnej wyprawy", MUTED, LEFT, 102);
        canvas.text(M, 34, 79, owned ? "—" : number(cost) + " PG", GOLD, CENTER, 50);
        canvas.text(M, 88, 79, number(bank) + " PG", TEXT, CENTER, 50);
        canvas.text(
                M,
                142,
                79,
                owned ? "—" : missing > 0 ? number(missing) + " PG" : "0 ✓",
                owned || missing == 0 ? SUCCESS : WARNING,
                CENTER,
                50);
        String line1 = switch (state) {
            case OWNED, MAXED -> "Kupione. Premia działa w każdej wyprawie członków.";
            case LOCKED -> "Najpierw kup: " + GuildTree.missing(mask, index);
            case SHORT -> "Skarbcowi brakuje " + number(missing) + " PG.";
            case AVAILABLE ->
                confirming ? "Skarbiec po zakupie: " + number(bank - cost) + " PG" : "Wymagania spełnione ✓";
        };
        String line2 = owned
                ? ""
                : !leader
                        ? "Kupuje tylko lider gildii."
                        : node == 0 ? "Pierwszy węzeł gałęzi." : GuildTree.requirement(node);
        canvas.text(
                S,
                12,
                91,
                line1,
                stateColor(state == GuildTree.State.AVAILABLE ? GuildTree.State.OWNED : state),
                LEFT,
                152);
        canvas.text(S, 12, 98, line2, MUTED, LEFT, 152);
        String button;
        String buttonColor;
        if (owned) {
            button = state == GuildTree.State.MAXED ? "★ Korona zdobyta" : "✓ Kupione";
            buttonColor = SUCCESS;
        } else if (buyable) {
            button = confirming ? "Potwierdź zakup za " + number(cost) + " PG" : "Kup za " + number(cost) + " PG";
            buttonColor = confirming ? SUCCESS : GOLD;
        } else if (state == GuildTree.State.LOCKED) {
            button = "Zablokowane";
            buttonColor = LOCKED;
        } else if (state == GuildTree.State.SHORT) {
            button = "Brakuje " + number(missing) + " PG";
            buttonColor = WARNING;
        } else {
            button = "Kupuje lider";
            buttonColor = MUTED;
        }
        canvas.text(M, 88, 112, button, buttonColor, CENTER, 86);

        GuildScreen screen = new GuildScreen(GuildArt.title(
                ui.player,
                GuildArt.NODE,
                canvas,
                GuildMenu.plain("<#F6C453>Ulepszenie • <v0>", GuildTree.NAMES[index])));
        var summary = ui.item(fallback(state))
                .name("<" + color + ">" + GuildTree.NAMES[index])
                .line(GuildTree.BRANCH_NAMES[branch] + " • " + GuildTree.TITLES[node])
                .line("<" + stateColor(state) + ">" + stateText(state, missing))
                .line("Teraz: " + LegendStyle.TEXT + GuildTree.bonus(branch, rank))
                .line(owned ? "" : "Po zakupie: " + LegendStyle.SUCCESS + GuildTree.bonus(branch, rank + 1))
                .line(owned ? "" : "Koszt: " + LegendStyle.GOLD + number(cost) + " PG");
        screen.set(10, ui.icon(summary, stateIcon(index, state)));
        ItemStack info = ui.hidden(summary);
        for (int slot : GuildScreen.rect(0, 26)) if (slot != 10) screen.set(slot, info.clone());

        var action = ui.item(buyable ? Material.LIME_CONCRETE : Material.GRAY_CONCRETE)
                .name("<" + buttonColor + ">" + button);
        if (buyable && !confirming) action.line("Ulepszenie jest stałe.").action("Kliknij", "przejdź do potwierdzenia");
        else if (buyable) action.line("Zapłaci skarbiec gildii.").action("Kliknij", "kup teraz");
        else if (!owned && !leader) action.line("Tylko lider może kupować ulepszenia.");
        Runnable run;
        if (buyable && !confirming)
            run = () -> {
                ui.click();
                node(ui, index, true);
            };
        else if (buyable) run = screen.once(() -> purchase(ui, index));
        else run = () -> {};
        ui.nav(screen, "drzewko", () -> tree(ui));
        screen.buttons(GuildScreen.rect(47, 51), ui.hidden(action), run);

        if (planner && !owned) {
            boolean isGoal = goal == index;
            var flag = ui.item(Material.RED_BANNER)
                    .name(LegendStyle.TURQUOISE + (isGoal ? "Wspólny cel ✓" : "Ustaw jako wspólny cel"))
                    .line(isGoal ? "Ten węzeł jest celem gildii." : "Skarbiec pokaże, ile brakuje.")
                    .line("Zmiana trafi do kroniki.")
                    .action("Kliknij", isGoal ? "usuń cel" : "ustaw cel");
            screen.button(46, ui.icon(flag.glow(isGoal), isGoal ? "flag_done" : "flag"), screen.once(() -> {
                if (ui.store.setGoal(ui.me, isGoal ? -1 : index)) ui.sound("minecraft:item.book.page_turn", 0.8f, 1f);
                else ui.deny("Cel ustawia lider lub zastępca.");
                node(ui, index, false);
            }));
        } else
            screen.set(
                    46,
                    ui.icon(
                            ui.item(Material.GRAY_DYE)
                                    .name(LegendStyle.LOCKED + "Wspólny cel")
                                    .line(owned ? "Ten węzeł jest już kupiony." : "Cel ustawia lider lub zastępca."),
                            "lock"));
        ui.show(screen);
    }

    /** The purchase, checked again now: leader, requirements and balance. */
    private static void purchase(GuildMenu ui, int index) {
        String g = ui.group();
        if (!ui.store.owner(g, ui.me)) {
            ui.deny("Kupować może tylko lider.");
        } else if (!ui.store.buy(ui.me, index)) {
            ui.deny("Nie udało się: skarbiec lub drzewko zmieniły się w międzyczasie.");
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
