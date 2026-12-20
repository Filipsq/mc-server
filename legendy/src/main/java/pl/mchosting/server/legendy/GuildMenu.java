package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.GuildCanvas.Align.CENTER;
import static pl.mchosting.server.legendy.GuildCanvas.Align.LEFT;
import static pl.mchosting.server.legendy.GuildCanvas.Align.RIGHT;
import static pl.mchosting.server.legendy.GuildCanvas.Size.L;
import static pl.mchosting.server.legendy.GuildCanvas.Size.M;
import static pl.mchosting.server.legendy.GuildCanvas.Size.S;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import pl.mchosting.server.legendy.Expedition.Member;

/**
 * The guild menus of one player (brief section 5): the panel, the screen without a guild,
 * management, statistics, bosses and confirmations here; the tree, the money screens and the
 * people screens in {@link GuildTreeScreens}, {@link GuildMoneyScreens} and {@link
 * GuildPeopleScreens}. Every screen reads the data again when it opens, and every action checks
 * permissions and balances again when it runs (in {@link Guilds}).
 */
final class GuildMenu {
    static final String GOLD = "#F6C453",
            TEXT = "#F1F5FF",
            MUTED = "#9AA8C4",
            TURQUOISE = "#20D6C7",
            SUCCESS = "#64E99B",
            WARNING = "#FFB454",
            ERROR = "#FF6464",
            LOCKED = "#505A70",
            INFO = "#5AA9FF";

    final Guilds store;
    final Member member;
    final Player player;
    final UUID me;

    private GuildMenu(Guilds store, Member member) {
        this.store = store;
        this.member = member;
        this.player = member.player;
        this.me = player.getUniqueId();
    }

    static GuildMenu of(Guilds store, Member member) {
        return new GuildMenu(store, member);
    }

    String group() {
        return store.guild(me);
    }

    /** The entry point: the panel, or the screen for players without a guild. */
    void open() {
        if (store.exists(group())) home();
        else noGuild();
    }

    void show(GuildScreen screen) {
        Screens.show(member, screen);
    }

    // ------------------------------------------------------------------------------------------
    // Shared pieces

    LegendStyle.Builder item(Material fallback) {
        return LegendStyle.item(fallback);
    }

    /** An item that shows the painted window under it (fallback material without the pack). */
    ItemStack hidden(LegendStyle.Builder builder) {
        return builder.hidden(player).build();
    }

    ItemStack icon(LegendStyle.Builder builder, String name) {
        return builder.model(player, "guild", name).build();
    }

    /** A player head (no lookups: the profile carries the id and the saved nick). */
    ItemStack head(UUID id, LegendStyle.Builder builder) {
        ItemStack item = builder.build();
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        head.setItemMeta(item.getItemMeta());
        head.editMeta(SkullMeta.class, meta -> {
            Player online = Bukkit.getPlayer(id);
            meta.setPlayerProfile(
                    online != null ? online.getPlayerProfile() : Bukkit.createProfile(id, store.name(id)));
        });
        return head;
    }

    /** Bottom row: back, Legends menu, close. */
    void nav(GuildScreen screen, String where, Runnable back) {
        screen.button(LegendStyle.BACK, LegendStyle.back(player, where), () -> {
            click();
            back.run();
        });
        screen.button(LegendStyle.HOME, LegendStyle.home(player), () -> {
            click();
            store.legends.accept(member);
        });
        screen.button(LegendStyle.CLOSE, LegendStyle.close(player), () -> player.closeInventory());
    }

    void pages(GuildScreen screen, int page, int pages, java.util.function.IntConsumer render) {
        if (page > 0)
            screen.button(LegendStyle.PREVIOUS, LegendStyle.page(player, false, page - 1, pages), () -> {
                click();
                render.accept(page - 1);
            });
        if (page + 1 < pages)
            screen.button(LegendStyle.NEXT, LegendStyle.page(player, true, page + 1, pages), () -> {
                click();
                render.accept(page + 1);
            });
    }

    static String number(long value) {
        return Chronicle.number(value);
    }

    /** Short form for small tiles: full below 100 000, then "465 tys." / "1,2 mln". */
    static String shortNumber(long value) {
        if (value < 100_000) return number(value);
        if (value < 10_000_000) return number(value / 1000) + " tys.";
        return String.format(java.util.Locale.ROOT, "%.1f", value / 1_000_000.0).replace('.', ',') + " mln";
    }

    static Component plain(String miniMessage, String... values) {
        var resolvers = new net.kyori.adventure.text.minimessage.tag.resolver.TagResolver[values.length];
        for (int i = 0; i < values.length; i++) resolvers[i] = Placeholder.unparsed("v" + i, values[i]);
        return LegendStyle.text(miniMessage, resolvers);
    }

    void click() {
        sound("minecraft:ui.button.click", 0.4f, 1.2f);
    }

    void deny(String message) {
        sound("minecraft:block.note_block.bass", 0.7f, 0.7f);
        player.sendMessage(LegendStyle.text(LegendStyle.WARNING + message));
    }

    void sound(String key, float volume, float pitch) {
        player.playSound(player.getLocation(), key, SoundCategory.MASTER, volume, pitch);
    }

    /** "Dziś" / "Wczoraj" / date of an epoch day saved in {@code last.*}. */
    static String day(long epochDay) {
        if (epochDay <= 0) return "—";
        LocalDate date = LocalDate.ofEpochDay(epochDay), today = LocalDate.now(Chronicle.ZONE);
        if (date.equals(today)) return "Dziś";
        if (date.equals(today.minusDays(1))) return "Wczoraj";
        return date.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"));
    }

    String roleColor(Guilds.Role role) {
        return switch (role) {
            case LEADER -> GOLD;
            case OFFICER -> TURQUOISE;
            default -> MUTED;
        };
    }

    static String roleIcon(Guilds.Role role) {
        return switch (role) {
            case LEADER -> "role_leader";
            case OFFICER -> "role_officer";
            default -> "role_member";
        };
    }

    boolean online(UUID id) {
        return Bukkit.getPlayer(id) != null;
    }

    String presence(UUID id) {
        if (!online(id)) return "offline";
        return store.playing.test(id) ? "w Legendach" : "online";
    }

    /** Writes "Prefix • value" centred in the header (prefix in text colour, value in gold). */
    static void header(GuildCanvas canvas, String prefix, String value) {
        String v = GuildCanvas.fit(L, value, 150 - GuildCanvas.width(L, prefix));
        int w = GuildCanvas.width(L, prefix) + GuildCanvas.width(L, v);
        int x = 88 - w / 2;
        canvas.text(L, x, 4, prefix, TEXT);
        canvas.text(L, x + GuildCanvas.width(L, prefix), 4, v, GOLD);
    }

    // ------------------------------------------------------------------------------------------
    // Panel

    void home() {
        String g = group();
        if (!store.exists(g)) {
            noGuild();
            return;
        }
        Guilds.Role role = store.role(g, me);
        boolean manager = role == Guilds.Role.LEADER || role == Guilds.Role.OFFICER;
        List<UUID> ids = store.members(g);
        long online = ids.stream().filter(this::online).count();
        int mask = store.mask(g);
        long bank = store.bank(g);
        var stats = GuildLedger.stats(store.data, g);
        UUID leader = store.leader(g);
        String leaderName = leader == null ? "?" : store.name(leader);

        GuildCanvas canvas = new GuildCanvas();
        header(canvas, "Gildia • ", g);
        canvas.text(M, 46, 20, "Lider: ", MUTED);
        canvas.text(
                M,
                46 + GuildCanvas.width(M, "Lider: "),
                20,
                leaderName,
                TEXT,
                LEFT,
                84 - GuildCanvas.width(M, "Lider: "));
        canvas.text(
                S,
                46,
                31,
                ids.size() + (ids.size() == 1 ? " członek" : " członków") + " • " + online + " online",
                MUTED);
        for (int b = 0; b < GuildTree.BRANCHES; b++)
            for (int i = 0; i < GuildTree.rank(mask, b); i++)
                canvas.glyph(48 + b * 25 + i * 3, GuildArt.SEG_HOME, GuildArt.SEG_ADVANCE, GuildArt.BRANCH_COLORS[b]);
        // Tile values.
        canvas.text(S, 26, 62, online + " online", online > 0 ? SUCCESS : MUTED, LEFT, 34);
        if (manager) canvas.text(S, 26, 80, "lista online", MUTED, LEFT, 34);
        else canvas.text(S, 26, 80, shortNumber(store.given(g, me)) + " PG", MUTED, LEFT, 34);
        var rows = GuildLedger.ranking(GuildLedger.deposits(store.data, g), names(g));
        int position = GuildLedger.position(rows, me);
        canvas.text(
                S,
                26,
                98,
                position < 0 ? "brak wpłat" : "Ty: #" + rows.get(position).place(),
                MUTED,
                LEFT,
                34);
        canvas.text(S, 134, 62, shortNumber(bank) + " PG", GOLD, LEFT, 34);
        canvas.text(S, 134, 80, "razem " + shortNumber(stats.total()), MUTED, LEFT, 34);
        canvas.text(S, 134, 98, shortNumber(stats.bosses()) + " wygr.", MUTED, LEFT, 34);
        canvas.text(M, 88, 95, GuildTree.bought(mask) + " / " + GuildTree.SIZE, GOLD, CENTER, 50);

        GuildScreen screen = new GuildScreen(GuildArt.title(
                player,
                manager ? GuildArt.HOME_MANAGER : GuildArt.HOME_MEMBER,
                canvas,
                plain("<#F6C453>Gildia • <v0>", g)));

        ItemStack summary = hidden(item(Material.WHITE_BANNER)
                .name(GOLD_TAG + "<v0>", Placeholder.unparsed("v0", g))
                .line("Lider: " + LegendStyle.TEXT + "<v0>", Placeholder.unparsed("v0", leaderName))
                .line("Twoja ranga: " + LegendStyle.TEXT + role.label)
                .line("Członkowie: " + LegendStyle.TEXT + ids.size() + LegendStyle.MUTED + " (online " + online + ")")
                .line("Rozwój: " + LegendStyle.TEXT + GuildTree.bought(mask) + "/" + GuildTree.SIZE + " ulepszeń")
                .line("Furia " + GuildTree.rank(mask, 0) + "/7 • Bastion " + GuildTree.rank(mask, 1) + "/7 • Więź "
                        + GuildTree.rank(mask, 2) + "/7")
                .line("Skarbiec: " + LegendStyle.GOLD + number(bank) + " PG")
                .line("Łączne wpłaty: " + LegendStyle.TEXT + number(stats.total()) + " PG")
                .line("Gildia nie ma limitu członków."));
        for (int slot : new int[] {0, 1, 2, 3, 4, 5, 6, 9, 10, 11, 12, 13, 14, 15}) screen.set(slot, summary.clone());

        // Chronicle (right side).
        var recent = store.chronicle(g);
        var chronicle = item(Material.WRITABLE_BOOK)
                .name(LegendStyle.TEXT + "Kronika")
                .line("Wpłaty, zakupy, zmiany w składzie i bossowie.");
        if (recent.isEmpty()) chronicle.line("Na razie pusto.");
        LocalDate today = LocalDate.now(Chronicle.ZONE);
        for (var e : recent.subList(0, Math.min(3, recent.size())))
            chronicle.line(
                    LegendStyle.TURQUOISE + Chronicle.day(e.time(), today) + " " + Chronicle.clock(e.time()) + " "
                            + LegendStyle.TEXT + "<v0>",
                    Placeholder.unparsed("v0", e.sentence()));
        screen.buttons(GuildScreen.rect(7, 17), hidden(chronicle.action("Kliknij", "otwórz kronikę")), () -> {
            click();
            GuildChronicleScreen.open(this, 0, Chronicle.Filter.ALL);
        });

        tile(
                screen,
                18,
                "members",
                item(Material.PLAYER_HEAD)
                        .name(LegendStyle.TEXT + "Członkowie")
                        .line(ids.size() + " w gildii • " + online + " online")
                        .line("Rangi, wpłaty i zwycięstwa każdego.")
                        .action("Kliknij", "pokaż listę"),
                () -> GuildPeopleScreens.members(this, 0));
        if (manager)
            tile(
                    screen,
                    27,
                    "invite",
                    item(Material.EMERALD)
                            .name(LegendStyle.TEXT + "Zaproś gracza")
                            .line("Lista graczy online bez gildii")
                            .line("albo wyszukanie po nicku.")
                            .action("Kliknij", "wybierz gracza"),
                    () -> GuildPeopleScreens.invite(this, 0));
        else
            tile(
                    screen,
                    27,
                    "profile",
                    item(Material.NAME_TAG)
                            .name(LegendStyle.TEXT + "Mój profil")
                            .line("Twoje wpłaty: " + LegendStyle.GOLD + number(store.given(g, me)) + " PG")
                            .line("Zapraszać mogą lider i zastępcy.")
                            .action("Kliknij", "otwórz profil"),
                    () -> GuildPeopleScreens.profile(this, me, this::home));
        tile(
                screen,
                36,
                "ranking",
                item(Material.GOLD_INGOT)
                        .name(LegendStyle.TEXT + "Ranking wpłat")
                        .line("Kto wpłacił najwięcej od aktualizacji.")
                        .line(
                                position < 0
                                        ? "Nie masz jeszcze wpłat."
                                        : "Twoje miejsce: #"
                                                + rows.get(position).place())
                        .action("Kliknij", "pokaż ranking"),
                () -> GuildMoneyScreens.ranking(this, 0));
        tile(
                screen,
                24,
                "treasury",
                item(Material.CHEST)
                        .name(LegendStyle.GOLD + "Skarbiec")
                        .line("Saldo: " + LegendStyle.GOLD + number(bank) + " PG")
                        .line("Twoje PG: " + LegendStyle.TEXT + number(store.wallet(me)))
                        .action("Kliknij", "wpłać punkty gildii"),
                () -> GuildMoneyScreens.treasury(this, null));
        tile(
                screen,
                33,
                "stats",
                item(Material.MAP)
                        .name(LegendStyle.TEXT + "Statystyki")
                        .line("Od aktualizacji i cała historia.")
                        .action("Kliknij", "pokaż statystyki"),
                this::stats);
        tile(
                screen,
                42,
                "bosses",
                item(Material.WITHER_SKELETON_SKULL)
                        .name(LegendStyle.TEXT + "Bossowie")
                        .line("Zwycięstwa członków: " + LegendStyle.TEXT + number(stats.bosses()))
                        .line("Rajd świata i najlepsi łowcy.")
                        .action("Kliknij", "pokaż bossów"),
                this::bosses);
        var tree = item(Material.OAK_SAPLING)
                .name(LegendStyle.GOLD + "Drzewko rozwoju")
                .line("Kupione: " + LegendStyle.TEXT + GuildTree.bought(mask) + "/" + GuildTree.SIZE)
                .line("Furia " + GuildTree.rank(mask, 0) + "/7 • Bastion " + GuildTree.rank(mask, 1) + "/7 • Więź "
                        + GuildTree.rank(mask, 2) + "/7");
        int goal = store.goal(g);
        if (goal >= 0) tree.line("Wspólny cel: " + LegendStyle.TEXT + GuildTree.label(goal));
        screen.buttons(GuildScreen.rect(21, 41), hidden(tree.action("Kliknij", "otwórz drzewko")), () -> {
            click();
            GuildTreeScreens.tree(this);
        });
        screen.set(21, icon(tree, "tree"));

        if (manager)
            screen.buttons(
                    new int[] {46, 47},
                    icon(
                            item(Material.COMPARATOR)
                                    .name(LegendStyle.GOLD + "Zarządzanie")
                                    .line("Twoja ranga: " + role.label)
                                    .action("Kliknij", "zaproszenia, rangi, cel, zakupy"),
                            "manage"),
                    () -> {
                        click();
                        manage();
                    });
        else
            screen.buttons(
                    new int[] {46, 47},
                    icon(
                            item(Material.OAK_DOOR)
                                    .name(LegendStyle.ERROR + "Opuść gildię")
                                    .line("Twoje wpłaty zostają w skarbcu")
                                    .line("i w rankingu tej gildii.")
                                    .action("Kliknij", "przejdź do potwierdzenia"),
                            "leave"),
                    this::confirmLeave);
        screen.buttons(new int[] {51, 52}, icon(help(), "help"), () -> {});
        nav(screen, "menu Legend", () -> store.legends.accept(member));
        show(screen);
    }

    static final String GOLD_TAG = LegendStyle.GOLD;

    private void tile(GuildScreen screen, int first, String icon, LegendStyle.Builder builder, Runnable action) {
        Runnable run = () -> {
            click();
            action.run();
        };
        screen.buttons(new int[] {first + 1, first + 2}, hidden(builder), run);
        screen.button(first, icon(builder, icon), run);
    }

    /** The "how it works" tooltip. */
    LegendStyle.Builder help() {
        return item(Material.BOOK)
                .name(LegendStyle.TURQUOISE + "Jak działa gildia?")
                .line("Za zwycięstwa w lochach i wyzwaniach")
                .line("dostajesz " + LegendStyle.GOLD + "punkty gildii (PG)" + LegendStyle.MUTED + " do portfela.")
                .line("Wpłacasz je do " + LegendStyle.TEXT + "Skarbca" + LegendStyle.MUTED + " gildii.")
                .line("Lider kupuje za nie " + LegendStyle.TEXT + "ulepszenia w drzewku" + LegendStyle.MUTED + ":")
                .line("premie działają w każdej wyprawie członków")
                .line("(od następnej wyprawy).")
                .blank()
                .line("Lider: wszystko. Zastępca: zaproszenia,")
                .line("usuwanie zwykłych członków, wspólny cel.")
                .line("Wpłat nie da się cofnąć.");
    }

    private void confirmLeave() {
        click();
        String g = group();
        if (store.owner(g, me)) {
            deny("Lider najpierw przekazuje przywództwo (Członkowie → profil).");
            return;
        }
        confirm(
                "Opuścić gildię " + g + "?",
                "Twoje wpłaty zostają w skarbcu i w rankingu.",
                "Zaproszenie do innej gildii przyjmiesz od razu.",
                "Opuść gildię",
                () -> {
                    if (store.leave(me)) {
                        sound("minecraft:block.wooden_door.close", 0.7f, 1f);
                        player.sendMessage(plain("<#9AA8C4>Opuszczono gildię <v0>.", g));
                    } else deny("Nie można opuścić gildii.");
                    open();
                },
                this::home);
    }

    // ------------------------------------------------------------------------------------------
    // No guild

    void noGuild() {
        List<Guilds.Invite> invites = store.invites(me);
        GuildCanvas canvas = new GuildCanvas();
        canvas.text(
                S,
                122,
                35,
                invites.isEmpty()
                        ? "Brak zaproszeń"
                        : invites.size() + (invites.size() == 1 ? " aktywne" : " aktywnych"),
                invites.isEmpty() ? MUTED : SUCCESS,
                LEFT,
                46);
        canvas.text(S, 103, 43, "ważne 5 minut", MUTED, LEFT, 64);
        for (int i = 0; i < Math.min(3, invites.size()); i++) {
            int y = 53 + 18 * i;
            canvas.text(S, 98, y + 2, invites.get(i).guild(), GOLD, LEFT, 34);
            canvas.text(S, 98, y + 10, "od " + store.name(invites.get(i).leader()), MUTED, LEFT, 34);
        }
        if (invites.isEmpty()) {
            canvas.text(S, 98, 57, "Poproś lidera gildii", MUTED, LEFT, 70);
            canvas.text(S, 98, 65, "o zaproszenie.", MUTED, LEFT, 70);
        }
        canvas.text(S, 26, 90, "Twoje punkty gildii", MUTED, LEFT, 50);
        canvas.text(M, 26, 97, number(store.wallet(me)) + " PG", GOLD, LEFT, 50);
        GuildScreen screen = new GuildScreen(GuildArt.title(
                player, GuildArt.NO_GUILD, canvas, LegendStyle.text(LegendStyle.GOLD + "Gildie Legend")));
        var benefits = hidden(item(Material.WHITE_BANNER)
                .name(LegendStyle.GOLD + "Co daje gildia?")
                .line(LegendStyle.TEXT + "Premie w walce" + LegendStyle.MUTED + " dla wszystkich członków:")
                .line("Furia +3% obrażeń, Bastion +3 osłony,")
                .line("Więź +5% mocy pomocnika za każdy węzeł.")
                .line(LegendStyle.TEXT + "Wspólny skarbiec" + LegendStyle.MUTED + " z punktów gildii (PG),")
                .line("które dostajesz za zwycięstwa.")
                .line(LegendStyle.TEXT + "Ranking, kronika i wspólne cele."));
        for (int slot : GuildScreen.rect(0, 13)) screen.set(slot, benefits.clone());
        var inbox = hidden(item(Material.PAPER)
                .name(LegendStyle.TEXT + "Zaproszenia")
                .line("Lider lub zastępca gildii zaprasza cię")
                .line("z menu gildii albo komendą.")
                .line("Zaproszenie jest ważne 5 minut."));
        for (int slot : GuildScreen.rect(5, 17)) screen.set(slot, inbox.clone());
        var create = item(Material.WRITABLE_BOOK)
                .name(LegendStyle.SUCCESS + "Załóż gildię")
                .line("Nazwa: 3–16 znaków, małe litery a–z,")
                .line("cyfry lub _ (np. " + LegendStyle.TEXT + "smocza_straz" + LegendStyle.MUTED + ").")
                .line("Założenie jest darmowe.")
                .action("Kliknij", "wpisz nazwę na czacie");
        screen.buttons(GuildScreen.rect(18, 30), hidden(create), () -> {
            click();
            player.closeInventory();
            player.sendMessage(LegendStyle.text(LegendStyle.GOLD
                    + "<click:suggest_command:'/legendy gildia stworz '>[Kliknij tutaj i dopisz nazwę gildii]</click>"
                    + LegendStyle.MUTED + " • 3–16 znaków: a–z, 0–9, _"));
        });
        var wallet = item(Material.GOLD_NUGGET)
                .name(LegendStyle.GOLD + "Twoje punkty gildii")
                .line("Saldo: " + LegendStyle.GOLD + number(store.wallet(me)) + " PG")
                .line("Zdobywasz je za zwycięstwa w lochach.");
        screen.set(36, icon(wallet, "coins_2"));
        for (int slot : new int[] {37, 38, 39}) screen.set(slot, hidden(wallet));
        for (int i = 0; i < Math.min(3, invites.size()); i++) {
            int first = 22 + 9 * i;
            Guilds.Invite invite = invites.get(i);
            String g = invite.guild();
            long minutes = Math.max(1, (invite.until() - System.currentTimeMillis() + 59_999) / 60_000);
            var info = item(Material.WHITE_BANNER)
                    .name(LegendStyle.GOLD + "<v0>", Placeholder.unparsed("v0", g))
                    .line(
                            "Zaprasza: " + LegendStyle.TEXT + "<v0>",
                            Placeholder.unparsed("v0", store.name(invite.leader())))
                    .line("Członkowie: " + store.members(g).size())
                    .line("Wygasa za " + minutes + " min");
            screen.set(first, icon(info, "banner"));
            screen.set(first + 1, hidden(info));
            screen.set(first + 2, hidden(info));
            screen.button(
                    first + 3,
                    icon(
                            item(Material.LIME_DYE)
                                    .name(LegendStyle.SUCCESS + "Dołącz do <v0>", Placeholder.unparsed("v0", g))
                                    .action("Kliknij", "przyjmij zaproszenie"),
                            "check"),
                    screen.once(() -> {
                        if (store.join(me, g)) {
                            sound("minecraft:entity.player.levelup", 0.6f, 1.2f);
                            player.sendMessage(plain("<#64E99B>Witaj w gildii <#F1F5FF><v0></#F1F5FF>!", g));
                        } else deny("Zaproszenie wygasło albo masz już gildię.");
                        open();
                    }));
            screen.button(
                    first + 4,
                    icon(
                            item(Material.RED_DYE)
                                    .name(LegendStyle.ERROR + "Odrzuć zaproszenie")
                                    .action("Kliknij", "usuń zaproszenie"),
                            "cross"),
                    () -> {
                        click();
                        store.decline(me, g);
                        noGuild();
                    });
        }
        screen.buttons(new int[] {51, 52}, icon(help(), "help"), () -> {});
        nav(screen, "menu Legend", () -> store.legends.accept(member));
        show(screen);
    }

    // ------------------------------------------------------------------------------------------
    // Management

    void manage() {
        String g = group();
        Guilds.Role role = store.role(g, me);
        if (role != Guilds.Role.LEADER && role != Guilds.Role.OFFICER) {
            home();
            return;
        }
        boolean leader = role == Guilds.Role.LEADER;
        GuildCanvas canvas = new GuildCanvas();
        canvas.text(S, 10, 82, "Ranga: " + role.label, roleColor(role), LEFT, 156);
        canvas.text(S, 10, 90, "✓ zapraszanie  ✓ usuwanie członków  ✓ wspólny cel", SUCCESS, LEFT, 156);
        canvas.text(
                S,
                10,
                98,
                leader
                        ? "✓ rangi  ✓ przekazanie władzy  ✓ zakup ulepszeń"
                        : "✗ rangi, przekazanie władzy i zakupy: lider",
                leader ? SUCCESS : MUTED,
                LEFT,
                156);
        GuildScreen screen = new GuildScreen(GuildArt.title(
                player, GuildArt.MANAGE, canvas, LegendStyle.text(LegendStyle.GOLD + "Zarządzanie gildią")));
        manageTile(
                screen,
                0,
                "invite",
                item(Material.EMERALD)
                        .name(LegendStyle.TEXT + "Zaproś gracza")
                        .line("Gracze online bez gildii albo nick.")
                        .action("Kliknij", "otwórz listę"),
                () -> GuildPeopleScreens.invite(this, 0));
        manageTile(
                screen,
                5,
                "members",
                item(Material.PLAYER_HEAD)
                        .name(LegendStyle.TEXT + "Członkowie i rangi")
                        .line("Kliknij gracza: zastępca, usunięcie,")
                        .line("przekazanie przywództwa.")
                        .action("Kliknij", "otwórz listę"),
                () -> GuildPeopleScreens.members(this, 0));
        int goal = store.goal(g);
        manageTile(
                screen,
                9,
                "flag",
                item(Material.RED_BANNER)
                        .name(LegendStyle.TEXT + "Wspólny cel")
                        .line(goal < 0 ? "Brak celu." : "Cel: " + LegendStyle.TEXT + GuildTree.label(goal))
                        .line("Wybierz węzeł w drzewku → „Ustaw cel”.")
                        .line("Skarbiec pokazuje, ile brakuje.")
                        .action("Kliknij", "otwórz drzewko"),
                () -> GuildTreeScreens.tree(this));
        manageTile(
                screen,
                14,
                leader ? "upgrade" : "lock",
                item(Material.ANVIL)
                        .name((leader ? LegendStyle.TEXT : LegendStyle.LOCKED) + "Kup ulepszenia")
                        .line(leader ? "Wybierz węzeł w drzewku i potwierdź." : "Kupować może tylko lider.")
                        .action("Kliknij", "otwórz drzewko"),
                () -> GuildTreeScreens.tree(this));
        manageTile(
                screen,
                18,
                "chronicle",
                item(Material.WRITABLE_BOOK)
                        .name(LegendStyle.TEXT + "Zmiany w składzie")
                        .line("Dołączenia, odejścia, rangi.")
                        .action("Kliknij", "otwórz kronikę"),
                () -> GuildChronicleScreen.open(this, 0, Chronicle.Filter.PEOPLE));
        manageTile(
                screen,
                23,
                leader ? "lock" : "leave",
                item(Material.OAK_DOOR)
                        .name((leader ? LegendStyle.LOCKED : LegendStyle.ERROR) + "Opuść gildię")
                        .line(leader ? "Lider najpierw przekazuje przywództwo" : "Twoje wpłaty zostają w skarbcu.")
                        .line(leader ? "(Członkowie → profil → Przekaż)." : "")
                        .action("Kliknij", leader ? "otwórz członków" : "przejdź do potwierdzenia"),
                () -> {
                    if (leader) GuildPeopleScreens.members(this, 0);
                    else confirmLeave();
                });
        nav(screen, "panel gildii", this::home);
        show(screen);
    }

    private void manageTile(GuildScreen screen, int first, String icon, LegendStyle.Builder builder, Runnable action) {
        Runnable run = () -> {
            click();
            action.run();
        };
        screen.buttons(new int[] {first + 1, first + 2, first + 3}, hidden(builder), run);
        screen.button(first, icon(builder, icon), run);
    }

    // ------------------------------------------------------------------------------------------
    // Statistics

    void stats() {
        String g = group();
        if (!store.exists(g)) {
            open();
            return;
        }
        var s = GuildLedger.stats(store.data, g);
        GuildCanvas canvas = new GuildCanvas();
        int[] now = {27, 37, 47}, all = {67, 77, 87, 97};
        canvas.text(S, 165, now[0] + 1, number(s.registered()) + " PG", GOLD, RIGHT, 70);
        canvas.text(S, 165, now[1] + 1, "" + s.depositors(), TEXT, RIGHT, 70);
        canvas.text(S, 165, now[2] + 1, number(s.bosses()), TEXT, RIGHT, 70);
        canvas.text(S, 165, all[0] + 1, number(s.balance()) + " PG", TEXT, RIGHT, 70);
        canvas.text(S, 165, all[1] + 1, s.upgrades() + "/21 • " + number(s.spent()) + " PG", TEXT, RIGHT, 80);
        canvas.text(S, 165, all[2] + 1, number(s.total()) + " PG", GOLD, RIGHT, 70);
        canvas.text(S, 165, all[3] + 1, number(s.unattributed()) + " PG", MUTED, RIGHT, 70);
        canvas.text(S, 88, 128, "Ranking liczy tylko wpłaty od aktualizacji", MUTED, CENTER, 116);
        GuildScreen screen = new GuildScreen(GuildArt.title(
                player, GuildArt.STATS, canvas, LegendStyle.text(LegendStyle.GOLD + "Statystyki gildii")));
        var explain = item(Material.BOOK)
                .name(LegendStyle.TURQUOISE + "Skąd te liczby?")
                .line(LegendStyle.TEXT + "Od aktualizacji" + LegendStyle.MUTED + ": wpłaty i zwycięstwa zapisane")
                .line("z nazwiskiem gracza (od aktualizacji panelu).")
                .line("Ranking wpłat liczy tylko te wpłaty.")
                .blank()
                .line(LegendStyle.TEXT + "Cała historia" + LegendStyle.MUTED + ": saldo + koszt kupionych")
                .line("ulepszeń = łączne wpłaty od założenia.")
                .line("Obejmuje też wcześniejsze środki gildii,")
                .line("których serwer nie przypisał graczom")
                .line("(" + number(s.unattributed()) + " PG). Koszty nie są liczone dwa razy.");
        screen.set(47, icon(explain, "help"));
        nav(screen, "panel gildii", this::home);
        show(screen);
    }

    // ------------------------------------------------------------------------------------------
    // Bosses

    void bosses() {
        String g = group();
        if (!store.exists(g)) {
            open();
            return;
        }
        var s = GuildLedger.stats(store.data, g);
        List<UUID> hunters = store.members(g).stream()
                .filter(id -> store.amount("bosses." + g + "." + id) > 0)
                .sorted(java.util.Comparator.comparingLong((UUID id) -> -store.amount("bosses." + g + "." + id))
                        .thenComparing(store::name))
                .limit(6)
                .toList();
        var lastBoss = store.chronicle(g).stream()
                .filter(e -> e.type() == Chronicle.Type.BOSS)
                .findFirst()
                .orElse(null);
        int day = Plaza.today();
        long raid = store.amount("raid." + day);
        boolean took = store.amount("raidPlayer." + me) == day, claimed = store.amount("claimed." + me) == day;
        boolean done = raid >= Challenge.GOAL;
        String raidState = claimed
                ? "Premia odebrana ✓"
                : done && took
                        ? "Premia 1000 PG czeka!"
                        : done ? "Cel osiągnięty" : took ? "Bierzesz udział ✓" : "Dołącz do rajdu";
        String raidColor = claimed || took ? SUCCESS : done ? WARNING : MUTED;

        GuildCanvas canvas = new GuildCanvas();
        canvas.text(M, 50, 20, "Zwycięstwa: " + number(s.bosses()), TEXT, LEFT, 116);
        canvas.text(S, 50, 31, "członków gildii, od aktualizacji panelu", MUTED, LEFT, 116);
        canvas.text(
                S,
                50,
                40,
                lastBoss == null
                        ? "Brak zwycięstw w kronice"
                        : "Ostatnio: " + Chronicle.day(lastBoss.time(), LocalDate.now(Chronicle.ZONE)) + " • "
                                + lastBoss.player(),
                MUTED,
                LEFT,
                116);
        canvas.text(
                S,
                10,
                54,
                "Rajd świata (Nox) • dziś " + Math.min(raid, Challenge.GOAL) + "/" + Challenge.GOAL,
                TEXT,
                LEFT,
                94);
        int filled = (int) Math.min(30, raid * 30 / Math.max(1, Challenge.GOAL));
        for (int i = 0; i < filled; i++) canvas.glyph(12 + 3 * i, GuildArt.SEG_RAID, GuildArt.SEG_ADVANCE, "#B48CFF");
        canvas.text(S, 108, 58, raidState, raidColor, LEFT, 60);
        for (int i = 0; i < hunters.size(); i++) {
            int first = 27 + 9 * (i / 3) + 3 * (i % 3);
            int x = GuildArt.x(first) + 19, y = GuildArt.y(first);
            UUID id = hunters.get(i);
            canvas.text(S, x, y + 2, store.name(id), i == 0 ? GOLD : TEXT, LEFT, 34);
            canvas.text(S, x, y + 10, shortNumber(store.amount("bosses." + g + "." + id)) + " wygr.", MUTED, LEFT, 34);
        }
        if (hunters.isEmpty()) canvas.text(S, 88, 87, "Pokonajcie pierwszego bossa jako gildia!", MUTED, CENTER, 156);
        GuildScreen screen = new GuildScreen(GuildArt.title(
                player, GuildArt.BOSSES, canvas, LegendStyle.text(LegendStyle.GOLD + "Bossowie gildii")));
        var info = hidden(item(Material.WITHER_SKELETON_SKULL)
                .name(LegendStyle.TEXT + "Zwycięstwa gildii")
                .line("Każda wygrana w lochu lub wyzwaniu")
                .line("członka gildii (od aktualizacji panelu).")
                .line("Każdy uczestnik dostaje też PG do portfela."));
        for (int slot : GuildScreen.rect(0, 17)) screen.set(slot, info.clone());
        var raidItem = hidden(item(Material.END_CRYSTAL)
                .name(LegendStyle.TEXT + "Rajd świata • Nox")
                .line("Cały serwer pokonuje dziś wcielenia Noxa.")
                .line("Dziś: " + Math.min(raid, Challenge.GOAL) + "/" + Challenge.GOAL)
                .line("Po osiągnięciu celu uczestnik zwycięskiej")
                .line("walki odbiera 1000 PG raz dziennie.")
                .line(raidState));
        for (int slot : GuildScreen.rect(18, 26)) screen.set(slot, raidItem.clone());
        for (int i = 0; i < hunters.size(); i++) {
            int first = 27 + 9 * (i / 3) + 3 * (i % 3);
            UUID id = hunters.get(i);
            var who = item(Material.PLAYER_HEAD)
                    .name(
                            (i == 0 ? LegendStyle.GOLD : LegendStyle.TEXT) + "#" + (i + 1) + " <v0>",
                            Placeholder.unparsed("v0", store.name(id)))
                    .line("Zwycięstwa: " + number(store.amount("bosses." + g + "." + id)))
                    .line("Ostatnia wygrana: " + day(store.amount("last." + g + "." + id)));
            screen.set(first, head(id, who));
            screen.set(first + 1, hidden(who));
            screen.set(first + 2, hidden(who));
        }
        screen.buttons(
                new int[] {46, 47, 48},
                hidden(item(Material.NETHERITE_SWORD)
                        .name(LegendStyle.TEXT + "Próby mistrzów")
                        .line("Koszmar, Boss Rush, Wieża, Rajd świata.")
                        .action("Kliknij", "otwórz wyzwania")),
                () -> {
                    click();
                    Challenge.open(member, store);
                });
        nav(screen, "panel gildii", this::home);
        show(screen);
    }

    // ------------------------------------------------------------------------------------------
    // Confirmation

    /** A yes/no screen; {@code yes} runs once and only from this screen. Texts are plain (no tags). */
    void confirm(String question, String line1, String line2, String yesLabel, Runnable yes, Runnable no) {
        GuildCanvas canvas = new GuildCanvas();
        canvas.text(M, 88, 52, question, TEXT, CENTER, 156);
        canvas.text(S, 88, 64, line1, MUTED, CENTER, 156);
        canvas.text(S, 88, 73, line2, MUTED, CENTER, 156);
        GuildScreen screen =
                new GuildScreen(GuildArt.title(player, GuildArt.CONFIRM, canvas, plain("<#FFB454><v0>", question)));
        var info = hidden(item(Material.PAPER)
                .name(LegendStyle.TEXT + "<v0>", Placeholder.unparsed("v0", question))
                .line("<v0>", Placeholder.unparsed("v0", line1))
                .line("<v0>", Placeholder.unparsed("v0", line2)));
        for (int slot : GuildScreen.rect(0, 35)) screen.set(slot, info.clone());
        Runnable ok = screen.once(yes);
        var yesItem = item(Material.LIME_CONCRETE)
                .name(LegendStyle.SUCCESS + "<v0>", Placeholder.unparsed("v0", yesLabel))
                .line("<v0>", Placeholder.unparsed("v0", question))
                .action("Kliknij", "potwierdź");
        screen.buttons(new int[] {37, 38, 39}, hidden(yesItem), ok);
        screen.button(36, icon(yesItem, "check"), ok);
        var noItem =
                item(Material.RED_CONCRETE).name(LegendStyle.ERROR + "Anuluj").action("Kliknij", "nic nie zmieniaj");
        Runnable cancel = () -> {
            click();
            no.run();
        };
        screen.buttons(new int[] {42, 43, 44}, hidden(noItem), cancel);
        screen.button(41, icon(noItem, "cross"), cancel);
        screen.button(LegendStyle.BACK, LegendStyle.back(player, "bez zmian"), cancel);
        screen.button(LegendStyle.CLOSE, LegendStyle.close(player), () -> player.closeInventory());
        show(screen);
    }

    /** The deposit confirmation (also for an amount typed with /legendy gildia wplac). */
    void confirmDeposit(long value, boolean typed) {
        if (typed) click();
        GuildMoneyScreens.deposit(this, value);
    }

    Guilds.Role myRole() {
        return store.role(group(), me);
    }

    /** Nicks of everyone who ever deposited to {@code g} (for the ranking). */
    java.util.Map<UUID, String> names(String g) {
        var out = new java.util.HashMap<UUID, String>();
        for (UUID id : GuildLedger.deposits(store.data, g).keySet()) out.put(id, store.name(id));
        return out;
    }
}
