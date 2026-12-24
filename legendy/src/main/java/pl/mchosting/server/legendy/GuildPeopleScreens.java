package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Chronicle.points;
import static pl.mchosting.server.legendy.GuildCanvas.Align.CENTER;
import static pl.mchosting.server.legendy.GuildCanvas.Align.LEFT;
import static pl.mchosting.server.legendy.GuildCanvas.Align.RIGHT;
import static pl.mchosting.server.legendy.GuildCanvas.lower;
import static pl.mchosting.server.legendy.GuildCanvas.only;
import static pl.mchosting.server.legendy.GuildCanvas.upper;
import static pl.mchosting.server.legendy.GuildMenu.GOLD;
import static pl.mchosting.server.legendy.GuildMenu.MUTED;
import static pl.mchosting.server.legendy.GuildMenu.SUCCESS;
import static pl.mchosting.server.legendy.GuildMenu.TEXT;
import static pl.mchosting.server.legendy.GuildMenu.TURQUOISE;
import static pl.mchosting.server.legendy.Letters.Size.M;
import static pl.mchosting.server.legendy.Letters.Size.S;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import pl.mchosting.server.legendy.GuildArt.Act;
import pl.mchosting.server.legendy.GuildArt.Ask;
import pl.mchosting.server.legendy.GuildArt.Sheet;

/** The members, one of them with what can be done with them, and whom to invite. */
final class GuildPeopleScreens {
    static final int ROWS = 5;

    private GuildPeopleScreens() {}

    // ------------------------------------------------------------------------------------------
    // Rows of a list

    /** What lies under row {@code r} of {@code shown}: the line to the next one, the light of the player's own row. */
    static void ground(GuildCanvas canvas, int r, int shown, boolean me) {
        if (me) canvas.draw(Sheet.MINE, 0, r, 0);
        else if (r < shown - 1) canvas.draw(Sheet.LINE, 0, r, 0);
    }

    /** The head of a player in place of the item of one slot of their row; what a click does stays. */
    static void head(GuildMenu ui, GuildScreen screen, int slot, UUID id, LegendStyle.Builder item) {
        screen.set(slot, ui.head(id, item));
    }

    // ------------------------------------------------------------------------------------------
    // The members

    static void members(GuildMenu ui, int requested) {
        String g = ui.group();
        if (!ui.store.exists(g)) {
            ui.open();
            return;
        }
        List<UUID> ids = ui.store.roster(g);
        int pages = GuildLedger.pages(ids.size(), ROWS), page = GuildLedger.clampPage(requested, ids.size(), ROWS);
        List<UUID> shown = GuildLedger.page(ids, page, ROWS);
        long online = ids.stream().filter(ui::online).count();
        boolean leader = ui.store.owner(g, ui.me), inviter = ui.store.canInvite(g, ui.me);

        GuildCanvas canvas = new GuildCanvas();
        GuildMenu.aside(canvas, online + " z " + ids.size() + " online", TURQUOISE);
        for (int r = 0; r < shown.size(); r++) {
            UUID id = shown.get(r);
            boolean me = id.equals(ui.me);
            Guilds.Role role = ui.store.role(g, id);
            ground(canvas, r, shown.size(), me);
            GuildMenu.name(canvas, 28, r, ui.store.name(id), me ? TURQUOISE : TEXT, 84);
            String rank = GuildMenu.rank(role) + ", ";
            canvas.text(S, 28, lower(r), rank, GuildMenu.roleColor(role));
            canvas.text(S, 28 + Letters.width(S, rank), lower(r), ui.presence(id), ui.online(id) ? SUCCESS : MUTED);
            canvas.text(S, 166, upper(S, r), GuildMenu.coins(S, ui.store.given(g, id), 50), GOLD, RIGHT, 50);
            canvas.text(S, 166, lower(r), GuildMenu.wins(ui.wins(g, id)), MUTED, RIGHT, 50);
        }
        if (inviter) canvas.draw(Sheet.INVITE, 0);
        GuildMenu.page(canvas, page, pages);
        GuildScreen screen = new GuildScreen(
                GuildArt.title(ui.player, GuildArt.MEMBERS, canvas, GuildMenu.plain("<#F6C453>Członkowie • <v0>", g)));
        for (int r = 0; r < shown.size(); r++) {
            UUID id = shown.get(r);
            Guilds.Role role = ui.store.role(g, id);
            var item = ui.item(Material.PLAYER_HEAD)
                    .name("<" + GuildMenu.roleColor(role) + "><v0>", Placeholder.unparsed("v0", ui.store.name(id)))
                    .line("Ranga: " + LegendStyle.TEXT + role.label)
                    .line("Wpłaty: " + LegendStyle.GOLD + points(ui.store.given(g, id)))
                    .line("Wygrane walki: " + LegendStyle.TEXT + GuildMenu.number(ui.wins(g, id)))
                    .action("Kliknij", leader && !id.equals(ui.me) ? "profil, ranga, usunięcie" : "otwórz profil");
            ui.button(screen, 9 * r, 9 * r + 8, item, () -> profile(ui, id, () -> members(ui, page)));
            head(ui, screen, 9 * r, id, item);
        }
        ui.pages(screen, page, pages, p -> members(ui, p));
        if (inviter)
            ui.button(
                    screen,
                    49,
                    51,
                    ui.item(Material.EMERALD)
                            .name(LegendStyle.SUCCESS + "Zaproś gracza")
                            .action("Kliknij", "wybierz gracza"),
                    () -> invite(ui, 0));
        ui.help(
                screen,
                "Rangi w gildii",
                LegendStyle.GOLD + "Lider" + LegendStyle.MUTED + ": kupuje ulepszenia i nadaje rangi.",
                LegendStyle.TURQUOISE + "Zastępca" + LegendStyle.MUTED + ": zaprasza, usuwa członków, ustala cel.",
                LegendStyle.TEXT + "Członek" + LegendStyle.MUTED + ": wpłaca punkty i ma wszystkie bonusy.",
                "Rangę zmieniasz po kliknięciu gracza.");
        ui.nav(screen, "gildia", ui::home);
        ui.show(screen);
    }

    // ------------------------------------------------------------------------------------------
    // One member

    /** Something that can be done with a member; {@code run} is null when it cannot be done now. */
    private record Tile(Act picture, String name, String why, Runnable run) {}

    /** A member's profile; {@code back} opens the list it came from. */
    static void profile(GuildMenu ui, UUID target, Runnable back) {
        String g = ui.group();
        if (!ui.store.exists(g) || !g.equals(ui.store.guild(target))) {
            if (ui.store.exists(g)) members(ui, 0);
            else ui.open();
            return;
        }
        Guilds.Role role = ui.store.role(g, target);
        String name = ui.store.name(target);
        boolean self = target.equals(ui.me);

        GuildCanvas canvas = new GuildCanvas();
        GuildMenu.heading(canvas, GuildMenu.BARE_TITLE_X, name, self ? TURQUOISE : TEXT, 104);
        GuildMenu.aside(canvas, ui.presence(target), ui.online(target) ? SUCCESS : MUTED);
        canvas.text(S, 34, lower(2), GuildMenu.rank(role), GuildMenu.roleColor(role), CENTER, 50);
        canvas.text(M, 164, only(M, 0), GuildMenu.coins(M, ui.store.given(g, target), 58), GOLD, RIGHT, 58);
        canvas.text(M, 164, only(M, 1), GuildMenu.number(ui.wins(g, target)), TEXT, RIGHT, 44);
        String last = ui.lastWin(g, target);
        canvas.text(M, 164, only(M, 2), last, TEXT, RIGHT, 48);
        List<Tile> tiles = self ? own(ui, role) : others(ui, g, target, role, back);
        for (int i = 0; i < tiles.size(); i++)
            canvas.draw(Sheet.ACT, tiles.get(i).picture().ordinal(), 0, 54 * i);
        canvas.text(S, 88, only(S, 5), GuildMenu.rights(role), MUTED, CENTER, 122);

        GuildScreen screen = new GuildScreen(
                GuildArt.title(ui.player, GuildArt.PROFILE, canvas, GuildMenu.plain("<#F6C453>Profil • <v0>", name)));
        var info = ui.item(Material.PLAYER_HEAD)
                .name("<" + GuildMenu.roleColor(role) + "><v0>", Placeholder.unparsed("v0", name))
                .line("Ranga: " + LegendStyle.TEXT + role.label)
                .line("Wpłaty: " + LegendStyle.GOLD + points(ui.store.given(g, target)))
                .line("Wygrane walki: " + LegendStyle.TEXT + GuildMenu.number(ui.wins(g, target)))
                .line("Ostatnia wygrana: " + LegendStyle.TEXT + last);
        ui.words(screen, 0, 26, info);
        head(ui, screen, 10, target, info.model(ui.player, "guild", "head"));
        for (int i = 0; i < tiles.size(); i++) {
            Tile tile = tiles.get(i);
            int first = 27 + 3 * i;
            var item = ui.item(tile.run() == null ? Material.GRAY_DYE : Material.LIME_DYE)
                    .name((tile.run() == null ? LegendStyle.MUTED : LegendStyle.TEXT) + tile.name())
                    .line(tile.why());
            if (tile.run() == null) ui.words(screen, first, first + 11, item);
            else ui.button(screen, first, first + 11, item.action("Kliknij", "dalej"), tile.run());
        }
        ui.nav(screen, "poprzednie okno", back);
        ui.show(screen);
    }

    private static List<Tile> own(GuildMenu ui, Guilds.Role role) {
        return List.of(
                new Tile(Act.RANKING, "Ranking wpłat", "Zobacz swoje miejsce.", () -> GuildMoneyScreens.ranking(ui, 0)),
                new Tile(Act.MEMBERS, "Członkowie", "Lista wszystkich w gildii.", () -> members(ui, 0)),
                role == Guilds.Role.LEADER
                        ? new Tile(Act.LEAVE_OFF, "Opuść gildię", "Lider najpierw przekazuje władzę.", null)
                        : new Tile(
                                Act.LEAVE,
                                "Opuść gildię",
                                "Najpierw zapytamy, czy na pewno.",
                                () -> ui.leave(() -> profile(ui, ui.me, ui::home))));
    }

    private static List<Tile> others(GuildMenu ui, String g, UUID target, Guilds.Role role, Runnable back) {
        boolean leader = ui.store.owner(g, ui.me);
        Tile rank = !leader
                ? new Tile(Act.RANK_OFF, "Ranga", "Rangi nadaje tylko lider.", null)
                : role == Guilds.Role.OFFICER
                        ? new Tile(
                                Act.DEMOTE,
                                "Odbierz rangę",
                                "Wróci do rangi członka.",
                                () -> promote(ui, target, false, back))
                        : new Tile(
                                Act.PROMOTE,
                                "Awansuj na zastępcę",
                                "Będzie zapraszać, usuwać członków i ustalać cel.",
                                () -> promote(ui, target, true, back));
        Tile power = leader
                ? new Tile(Act.LEADER, "Przekaż władzę", "Ty zostaniesz zastępcą.", () -> transfer(ui, target, back))
                : new Tile(Act.LEADER_OFF, "Przekaż władzę", "Może to zrobić tylko lider.", null);
        Tile kick = ui.store.canKick(g, ui.me, target)
                ? new Tile(Act.KICK, "Usuń z gildii", "Najpierw zapytamy, czy na pewno.", () -> kick(ui, target, back))
                : new Tile(Act.KICK_OFF, "Usuń z gildii", "Lider usuwa każdego, zastępca tylko członków.", null);
        return List.of(rank, power, kick);
    }

    private static void promote(GuildMenu ui, UUID target, boolean officer, Runnable back) {
        ui.confirm(
                officer ? Ask.OFFICER : Ask.DEMOTE,
                officer ? "Mianować zastępcą?" : "Odebrać rangę?",
                ui.store.name(target),
                officer ? "Zaprasza i usuwa członków." : "Zostanie w gildii jako członek.",
                officer ? "Ustala też wspólny cel." : "Rangę można nadać znowu.",
                () -> {
                    if (!ui.store.promote(ui.me, ui.group(), target, officer))
                        ui.deny("Ranga albo skład się zmieniły.");
                    else ui.sound("minecraft:entity.villager.yes", 0.6f, 1.1f);
                    profile(ui, target, back);
                },
                () -> profile(ui, target, back));
    }

    private static void transfer(GuildMenu ui, UUID target, Runnable back) {
        ui.confirm(
                Ask.LEADER,
                "Przekazać władzę?",
                ui.store.name(target),
                "Ty zostaniesz zastępcą.",
                "Sam tego nie cofniesz.",
                () -> {
                    if (!ui.store.manage(ui.me, ui.group(), target, true))
                        ui.deny("Skład albo uprawnienia się zmieniły.");
                    else ui.sound("minecraft:ui.toast.challenge_complete", 0.6f, 1f);
                    ui.home();
                },
                () -> profile(ui, target, back));
    }

    private static void kick(GuildMenu ui, UUID target, Runnable back) {
        ui.confirm(
                Ask.KICK,
                "Usunąć z gildii?",
                ui.store.name(target),
                "Wpłaty zostają w skarbcu.",
                "Wróci tylko z zaproszeniem.",
                () -> {
                    if (!ui.store.manage(ui.me, ui.group(), target, false))
                        ui.deny("Skład albo uprawnienia się zmieniły.");
                    else ui.sound("minecraft:block.wooden_door.close", 0.7f, 0.9f);
                    members(ui, 0);
                },
                () -> profile(ui, target, back));
    }

    // ------------------------------------------------------------------------------------------
    // Invitations

    static void invite(GuildMenu ui, int requested) {
        String g = ui.group();
        if (!ui.store.canInvite(g, ui.me)) {
            ui.deny("Zapraszać mogą lider i zastępcy.");
            ui.open();
            return;
        }
        List<Player> players = Bukkit.getOnlinePlayers().stream()
                .filter(p -> !p.getUniqueId().equals(ui.me)
                        && ui.player.canSee(p)
                        && ui.store.guild(p.getUniqueId()).isEmpty())
                .map(p -> (Player) p)
                .sorted(Comparator.comparing((Player p) -> !ui.store.playing.test(p.getUniqueId()))
                        .thenComparing(p -> p.getName().toLowerCase(Locale.ROOT)))
                .toList();
        int pages = GuildLedger.pages(players.size(), ROWS),
                page = GuildLedger.clampPage(requested, players.size(), ROWS);
        List<Player> shown = GuildLedger.page(players, page, ROWS);

        GuildCanvas canvas = new GuildCanvas();
        if (!players.isEmpty())
            GuildMenu.aside(
                    canvas, Chronicle.count(players.size(), "osoba", "osoby", "osób") + " bez gildii", TURQUOISE);
        for (int r = 0; r < shown.size(); r++) {
            Player p = shown.get(r);
            boolean here = ui.store.playing.test(p.getUniqueId());
            ground(canvas, r, shown.size(), false);
            GuildMenu.name(canvas, 28, r, p.getName(), TEXT, 86);
            canvas.text(S, 28, lower(r), here ? "w Legendach" : "w innym trybie", here ? SUCCESS : MUTED, LEFT, 86);
            var button = ui.store.invited(p.getUniqueId(), g) ? GuildArt.RowButton.SENT : GuildArt.RowButton.INVITE;
            canvas.draw(Sheet.BUTTON, button.ordinal(), r, 0);
        }
        if (players.isEmpty())
            GuildMenu.nobody(
                    canvas, GuildArt.Nobody.PLAYERS, 0, "Nie ma kogo zaprosić", "Wszyscy na serwerze mają już gildię.");
        GuildMenu.page(canvas, page, pages);
        GuildScreen screen = new GuildScreen(GuildArt.title(
                ui.player, GuildArt.INVITE, canvas, LegendStyle.text(LegendStyle.GOLD + "Zaproś gracza")));
        for (int r = 0; r < shown.size(); r++) {
            Player p = shown.get(r);
            UUID id = p.getUniqueId();
            boolean sent = ui.store.invited(id, g);
            var item = ui.item(Material.PLAYER_HEAD)
                    .name(LegendStyle.TEXT + "<v0>", Placeholder.unparsed("v0", p.getName()))
                    .line(sent ? LegendStyle.SUCCESS + "Zaproszenie już wysłane." : "Nie ma jeszcze gildii.")
                    .action("Kliknij", sent ? "wyślij jeszcze raz" : "wyślij zaproszenie");
            ui.button(screen, 9 * r, 9 * r + 8, item, () -> {
                Player now = Bukkit.getPlayer(id);
                String reason = ui.store.invite(ui.me, now);
                if (reason != null) ui.deny(reason);
                else {
                    ui.sound("minecraft:entity.experience_orb.pickup", 0.5f, 1.5f);
                    ui.player.sendMessage(
                            GuildMenu.plain("<#64E99B>Zaproszenie dostaje <#F1F5FF><v0></#F1F5FF>.", now.getName()));
                }
                invite(ui, page);
            });
            head(ui, screen, 9 * r, id, item);
        }
        ui.pages(screen, page, pages, p -> invite(ui, p));
        ui.button(
                screen,
                49,
                51,
                ui.item(Material.SPYGLASS)
                        .name(LegendStyle.TURQUOISE + "Wpisz nick")
                        .line("Ta osoba musi być na serwerze i bez gildii.")
                        .action("Kliknij", "wpisz nick na czacie"),
                () -> {
                    ui.player.closeInventory();
                    ui.player.sendMessage(
                            LegendStyle.text(
                                    LegendStyle.GOLD
                                            + "<click:suggest_command:'/legendy gildia zapros '>[Kliknij tutaj i dopisz nick]</click>"));
                });
        ui.help(
                screen,
                "Jak działa zaproszenie?",
                "Jest ważne 5 minut. Zaproszona osoba klika",
                "wiadomość na czacie albo otwiera okno Gildia.");
        ui.nav(screen, "gildia", ui::home);
        ui.show(screen);
    }
}
