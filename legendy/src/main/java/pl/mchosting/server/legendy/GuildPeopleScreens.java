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
import static pl.mchosting.server.legendy.GuildMenu.TURQUOISE;
import static pl.mchosting.server.legendy.GuildMenu.number;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** Members, a member's profile (ranks, removal, leadership) and inviting players. */
final class GuildPeopleScreens {
    static final int MEMBER_ROWS = 5, INVITE_SLOTS = 36;

    private GuildPeopleScreens() {}

    static void members(GuildMenu ui, int requested) {
        String g = ui.group();
        if (!ui.store.exists(g)) {
            ui.open();
            return;
        }
        List<UUID> ids = ui.store.roster(g);
        int pages = GuildLedger.pages(ids.size(), MEMBER_ROWS);
        int page = GuildLedger.clampPage(requested, ids.size(), MEMBER_ROWS);
        List<UUID> shown = GuildLedger.page(ids, page, MEMBER_ROWS);
        long online = ids.stream().filter(ui::online).count();

        GuildCanvas canvas = new GuildCanvas();
        for (int r = 0; r < shown.size(); r++) {
            UUID id = shown.get(r);
            int y = 17 + 18 * r;
            Guilds.Role role = ui.store.role(g, id);
            canvas.text(M, 26, y + 1, ui.store.name(id), id.equals(ui.me) ? TURQUOISE : TEXT, LEFT, 80);
            canvas.text(
                    S,
                    26,
                    y + 10,
                    role.label + " • " + ui.presence(id),
                    ui.online(id) ? SUCCESS : ui.roleColor(role),
                    LEFT,
                    80);
            canvas.text(S, 166, y + 2, number(ui.store.given(g, id)) + " PG", GOLD, RIGHT, 56);
            canvas.text(S, 166, y + 10, number(ui.store.amount("bosses." + g + "." + id)) + " wygr.", MUTED, RIGHT, 56);
        }
        canvas.text(
                S,
                88,
                128,
                ids.size() + " w gildii • " + online + " online • " + (page + 1) + "/" + pages,
                MUTED,
                CENTER,
                116);
        GuildScreen screen = new GuildScreen(
                GuildArt.title(ui.player, GuildArt.MEMBERS, canvas, GuildMenu.plain("<#F6C453>Członkowie • <v0>", g)));
        boolean leader = ui.store.owner(g, ui.me);
        for (int r = 0; r < shown.size(); r++) {
            UUID id = shown.get(r);
            Guilds.Role role = ui.store.role(g, id);
            var item = ui.item(Material.PLAYER_HEAD)
                    .name("<" + ui.roleColor(role) + "><v0>", Placeholder.unparsed("v0", ui.store.name(id)))
                    .line("Ranga: " + LegendStyle.TEXT + role.label)
                    .line("Status: " + LegendStyle.TEXT + ui.presence(id))
                    .line("Wpłaty (od aktualizacji): " + LegendStyle.GOLD + number(ui.store.given(g, id)) + " PG")
                    .line("Zwycięstwa: " + number(ui.store.amount("bosses." + g + "." + id)) + " • ostatnio "
                            + GuildMenu.day(ui.store.amount("last." + g + "." + id)))
                    .action("Kliknij", leader && !id.equals(ui.me) ? "profil, ranga, usunięcie" : "otwórz profil");
            int back = page;
            Runnable open = () -> {
                ui.click();
                profile(ui, id, () -> members(ui, back));
            };
            screen.button(9 * r, ui.head(id, item), open);
            for (int c = 1; c < 9; c++) screen.button(9 * r + c, ui.hidden(item), open);
        }
        if (ui.store.canInvite(g, ui.me))
            screen.button(
                    46,
                    ui.icon(
                            ui.item(Material.EMERALD)
                                    .name(LegendStyle.SUCCESS + "Zaproś gracza")
                                    .action("Kliknij", "lista graczy online"),
                            "invite"),
                    () -> {
                        ui.click();
                        invite(ui, 0);
                    });
        ui.pages(screen, page, pages, p -> members(ui, p));
        ui.nav(screen, "panel gildii", ui::home);
        ui.show(screen);
    }

    /** A member's profile; {@code back} opens the list it came from. */
    static void profile(GuildMenu ui, UUID target, Runnable back) {
        String g = ui.group();
        if (!ui.store.exists(g) || !g.equals(ui.store.guild(target))) {
            if (ui.store.exists(g)) members(ui, 0);
            else ui.open();
            return;
        }
        Guilds.Role role = ui.store.role(g, target), mine = ui.store.role(g, ui.me);
        String name = ui.store.name(target);
        boolean self = target.equals(ui.me), leader = mine == Guilds.Role.LEADER;

        record Action(String label, String sub, String icon, boolean enabled, Runnable run) {}
        Action[] actions = new Action[3];
        if (self) {
            actions[0] = new Action("Ranga: " + role.label, rights(role), GuildMenu.roleIcon(role), false, () -> {});
            actions[1] = new Action(
                    "Ranking wpłat", "twoje miejsce", "ranking", true, () -> GuildMoneyScreens.ranking(ui, 0));
            actions[2] = role == Guilds.Role.LEADER
                    ? new Action("Opuść gildię", "najpierw przekaż władzę", "lock", false, () -> {})
                    : new Action("Opuść gildię", "wpłaty zostają", "leave", true, () -> leave(ui));
        } else {
            if (leader && role == Guilds.Role.MEMBER)
                actions[0] = new Action(
                        "Mianuj zastępcą",
                        "zaproszenia i cel",
                        "role_officer",
                        true,
                        () -> promote(ui, target, true, back));
            else if (leader && role == Guilds.Role.OFFICER)
                actions[0] = new Action(
                        "Odbierz rangę", "wróci do członków", "demote", true, () -> promote(ui, target, false, back));
            else
                actions[0] = new Action(
                        "Ranga: " + role.label,
                        leader ? "" : "rangi zmienia lider",
                        GuildMenu.roleIcon(role),
                        false,
                        () -> {});
            actions[1] = leader
                    ? new Action(
                            "Przekaż przywództwo",
                            "zostaniesz zastępcą",
                            "role_leader",
                            true,
                            () -> transfer(ui, target, back))
                    : new Action("Przekaż przywództwo", "tylko lider", "lock", false, () -> {});
            actions[2] = ui.store.canKick(g, ui.me, target)
                    ? new Action(
                            "Usuń z gildii",
                            "wpłaty zostają w skarbcu",
                            "event_kick",
                            true,
                            () -> kick(ui, target, back))
                    : new Action("Usuń z gildii", leader ? "" : "lider; zastępca: członków", "lock", false, () -> {});
        }

        GuildCanvas canvas = new GuildCanvas();
        canvas.text(L, 50, 20, name, self ? TURQUOISE : TEXT, LEFT, 116);
        canvas.text(S, 50, 33, role.label + (self ? " • to ty" : ""), ui.roleColor(role), LEFT, 116);
        canvas.text(S, 50, 42, ui.presence(target), ui.online(target) ? SUCCESS : MUTED, LEFT, 116);
        canvas.text(M, 34, 61, number(ui.store.given(g, target)) + " PG", GOLD, CENTER, 50);
        canvas.text(M, 88, 61, number(ui.store.amount("bosses." + g + "." + target)), TEXT, CENTER, 50);
        canvas.text(M, 142, 61, GuildMenu.day(ui.store.amount("last." + g + "." + target)), TEXT, CENTER, 50);
        for (int i = 0; i < 3; i++) {
            int cx = 34 + 54 * i;
            canvas.text(M, cx, 91, actions[i].label(), actions[i].enabled() ? TEXT : LOCKED, CENTER, 52);
            canvas.text(S, cx, 100, actions[i].sub(), MUTED, CENTER, 52);
        }
        GuildScreen screen = new GuildScreen(
                GuildArt.title(ui.player, GuildArt.PROFILE, canvas, GuildMenu.plain("<#F6C453>Profil • <v0>", name)));
        var info = ui.item(Material.PLAYER_HEAD)
                .name("<" + ui.roleColor(role) + "><v0>", Placeholder.unparsed("v0", name))
                .line("Ranga: " + LegendStyle.TEXT + role.label)
                .line("Status: " + LegendStyle.TEXT + ui.presence(target))
                .line("Wpłaty od aktualizacji: " + LegendStyle.GOLD + number(ui.store.given(g, target)) + " PG")
                .line("Zwycięstwa: " + number(ui.store.amount("bosses." + g + "." + target)));
        screen.set(1, ui.head(target, info));
        screen.set(
                10,
                ui.icon(
                        ui.item(Material.NAME_TAG)
                                .name("<" + ui.roleColor(role) + ">" + role.label)
                                .line(rights(role)),
                        GuildMenu.roleIcon(role)));
        for (int slot : GuildScreen.rect(0, 26)) if (slot != 1 && slot != 10) screen.set(slot, ui.hidden(info));
        for (int i = 0; i < 3; i++) {
            Action a = actions[i];
            var item = ui.item(a.enabled() ? Material.LIME_DYE : Material.GRAY_DYE)
                    .name((a.enabled() ? LegendStyle.TEXT : LegendStyle.LOCKED) + a.label())
                    .line(a.sub());
            if (a.enabled()) item.action("Kliknij", "dalej (z potwierdzeniem)");
            Runnable run = a.enabled()
                    ? () -> {
                        ui.click();
                        a.run().run();
                    }
                    : () -> {};
            int first = 27 + 3 * i;
            screen.button(first, ui.icon(item, a.icon()), run);
            for (int slot : GuildScreen.rect(first, first + 11))
                if (slot != first) screen.button(slot, ui.hidden(item), run);
        }
        ui.nav(screen, "lista", back);
        ui.show(screen);
    }

    static String rights(Guilds.Role role) {
        return switch (role) {
            case LEADER -> "wszystkie uprawnienia";
            case OFFICER -> "zaprasza, usuwa członków, cel";
            default -> "wpłaty i udział w premiach";
        };
    }

    private static void promote(GuildMenu ui, UUID target, boolean officer, Runnable back) {
        String name = ui.store.name(target);
        ui.confirm(
                officer ? "Mianować " + name + " zastępcą?" : "Odebrać rangę zastępcy?",
                officer ? "Zastępca zaprasza, usuwa członków i ustawia cel." : name + " zostanie zwykłym członkiem.",
                "Zmiana trafi do kroniki.",
                officer ? "Mianuj zastępcą" : "Odbierz rangę",
                () -> {
                    if (!ui.store.promote(ui.me, ui.group(), target, officer)) ui.deny("Ranga lub skład zmieniły się.");
                    else ui.sound("minecraft:entity.villager.yes", 0.6f, 1.1f);
                    profile(ui, target, back);
                },
                () -> profile(ui, target, back));
    }

    private static void transfer(GuildMenu ui, UUID target, Runnable back) {
        String name = ui.store.name(target);
        ui.confirm(
                "Przekazać przywództwo: " + name + "?",
                "Ty zostaniesz zastępcą. Tego nie cofniesz sam.",
                "Nowy lider kupuje ulepszenia i zmienia rangi.",
                "Przekaż przywództwo",
                () -> {
                    if (!ui.store.manage(ui.me, ui.group(), target, true))
                        ui.deny("Skład lub uprawnienia zmieniły się.");
                    else ui.sound("minecraft:ui.toast.challenge_complete", 0.6f, 1f);
                    ui.home();
                },
                () -> profile(ui, target, back));
    }

    private static void kick(GuildMenu ui, UUID target, Runnable back) {
        String name = ui.store.name(target);
        ui.confirm(
                "Usunąć " + name + " z gildii?",
                "Wpłaty gracza zostają w skarbcu i w rankingu.",
                "Zmiana trafi do kroniki.",
                "Usuń z gildii",
                () -> {
                    if (!ui.store.manage(ui.me, ui.group(), target, false))
                        ui.deny("Skład lub uprawnienia zmieniły się.");
                    else ui.sound("minecraft:block.wooden_door.close", 0.7f, 0.9f);
                    members(ui, 0);
                },
                () -> profile(ui, target, back));
    }

    private static void leave(GuildMenu ui) {
        String g = ui.group();
        ui.confirm(
                "Opuścić gildię " + g + "?",
                "Twoje wpłaty zostają w skarbcu i w rankingu.",
                "Do innej gildii dołączysz z zaproszenia.",
                "Opuść gildię",
                () -> {
                    if (ui.store.leave(ui.me)) ui.sound("minecraft:block.wooden_door.close", 0.7f, 1f);
                    else ui.deny("Lider najpierw przekazuje przywództwo.");
                    ui.open();
                },
                () -> profile(ui, ui.me, ui::home));
    }

    // ------------------------------------------------------------------------------------------
    // Invite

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
                        .thenComparing(p -> p.getName().toLowerCase(java.util.Locale.ROOT)))
                .toList();
        int pages = GuildLedger.pages(players.size(), INVITE_SLOTS);
        int page = GuildLedger.clampPage(requested, players.size(), INVITE_SLOTS);
        List<Player> shown = GuildLedger.page(players, page, INVITE_SLOTS);

        GuildCanvas canvas = new GuildCanvas();
        canvas.text(S, 83, 91, "Online bez gildii: " + players.size(), TEXT, LEFT, 84);
        canvas.text(S, 83, 98, "Zaproszenie ważne 5 minut", MUTED, LEFT, 84);
        if (players.isEmpty()) {
            canvas.text(M, 88, 40, "Nikt online nie czeka na gildię", TEXT, CENTER, 156);
            canvas.text(S, 88, 52, "Wyszukaj nick, gdy znajomy wejdzie na serwer.", MUTED, CENTER, 156);
        }
        canvas.text(S, 88, 128, "Strona " + (page + 1) + "/" + pages, MUTED, CENTER, 116);
        GuildScreen screen = new GuildScreen(GuildArt.title(
                ui.player, GuildArt.INVITE, canvas, LegendStyle.text(LegendStyle.GOLD + "Zaproś gracza do gildii")));
        for (int i = 0; i < shown.size(); i++) {
            Player p = shown.get(i);
            UUID id = p.getUniqueId();
            var map = ui.store.pending.get(id);
            boolean sent = map != null && map.containsKey(g) && map.get(g).until() > System.currentTimeMillis();
            var item = ui.item(Material.PLAYER_HEAD)
                    .name(
                            (sent ? LegendStyle.SUCCESS : LegendStyle.TEXT) + "<v0>",
                            Placeholder.unparsed("v0", p.getName()))
                    .line(ui.store.playing.test(id) ? "Jest w Legendach" : "Jest w innym trybie")
                    .line(sent ? LegendStyle.SUCCESS + "✓ Zaproszenie wysłane" : "Bez gildii")
                    .action("Kliknij", sent ? "wyślij ponownie" : "wyślij zaproszenie");
            int back = page;
            screen.button(i, ui.head(id, item.glow(sent)), () -> {
                Player now = Bukkit.getPlayer(id);
                String reason = ui.store.invite(ui.me, now);
                if (reason != null) ui.deny(reason);
                else {
                    ui.sound("minecraft:entity.experience_orb.pickup", 0.5f, 1.5f);
                    ui.player.sendMessage(
                            GuildMenu.plain("<#64E99B>Wysłano zaproszenie do <#F1F5FF><v0></#F1F5FF>.", now.getName()));
                }
                invite(ui, back);
            });
        }
        var search = ui.item(Material.SPYGLASS)
                .name(LegendStyle.TURQUOISE + "Szukaj po nicku")
                .line("Gracz musi być online i bez gildii.")
                .action("Kliknij", "wpisz nick na czacie");
        Runnable ask = () -> {
            ui.click();
            ui.player.closeInventory();
            ui.player.sendMessage(LegendStyle.text(LegendStyle.GOLD
                    + "<click:suggest_command:'/legendy gildia zapros '>[Kliknij i dopisz nick gracza]</click>"));
        };
        screen.button(36, ui.icon(search, "search"), ask);
        screen.buttons(new int[] {37, 38, 39}, ui.hidden(search), ask);
        ui.pages(screen, page, pages, p -> invite(ui, p));
        ui.nav(screen, "panel gildii", ui::home);
        ui.show(screen);
    }
}
