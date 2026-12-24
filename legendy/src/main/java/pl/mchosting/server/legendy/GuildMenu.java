package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.Chronicle.points;
import static pl.mchosting.server.legendy.GuildCanvas.Align.CENTER;
import static pl.mchosting.server.legendy.GuildCanvas.Align.LEFT;
import static pl.mchosting.server.legendy.GuildCanvas.Align.RIGHT;
import static pl.mchosting.server.legendy.GuildCanvas.lower;
import static pl.mchosting.server.legendy.GuildCanvas.only;
import static pl.mchosting.server.legendy.GuildCanvas.title;
import static pl.mchosting.server.legendy.GuildCanvas.upper;
import static pl.mchosting.server.legendy.Letters.Sign.POINT;
import static pl.mchosting.server.legendy.Letters.Size.L;
import static pl.mchosting.server.legendy.Letters.Size.M;
import static pl.mchosting.server.legendy.Letters.Size.S;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.function.IntConsumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.GuildArt.Sheet;

/**
 * The guild windows of one player: here the guild itself, the window without a guild, the duties of its leaders and the
 * questions; the others are in {@link GuildTreeScreens}, {@link GuildMoneyScreens}, {@link GuildPeopleScreens}, {@link
 * GuildRecordScreens} and {@link GuildChronicleScreen}. Every window reads the data again when it opens, and every action
 * checks permissions and balances again when it runs (in {@link Guilds}).
 *
 * <p>A window opens with the pointer on slot 49, so nothing that spends, removes or leaves may lie there.
 */
final class GuildMenu {
    static final String GOLD = "#FFD873",
            TEXT = "#F1F5FF",
            MUTED = "#A9B9DD",
            TURQUOISE = "#7FE3FF",
            SUCCESS = "#64E99B",
            WARNING = "#FFB454",
            ERROR = "#FF8C94",
            LOCKED = "#7F8DB0";

    /** Where a title begins beside a sign and without one, and the right end of what stands beside it. */
    static final int TITLE_X = 29, BARE_TITLE_X = 12, TITLE_END = 167;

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

    /** The entry point: the guild, or the window for players without one. */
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
        return builder.copy().hidden(player).build();
    }

    /** A painted button from slot {@code first} (top left) to {@code last} (bottom right). */
    void button(GuildScreen screen, int first, int last, LegendStyle.Builder builder, Runnable action) {
        screen.buttons(GuildScreen.rect(first, last), hidden(builder), () -> {
            click();
            action.run();
        });
    }

    /** What the pointer says over a part of the window that does nothing. */
    void words(GuildScreen screen, int first, int last, LegendStyle.Builder builder) {
        ItemStack item = hidden(builder);
        for (int slot : GuildScreen.rect(first, last)) screen.set(slot, item.clone());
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

    /** The two ends of the last row: one step back, and out. */
    void nav(GuildScreen screen, String where, Runnable back) {
        screen.button(LegendStyle.BACK, LegendStyle.back(player, where), () -> {
            click();
            back.run();
        });
        screen.button(LegendStyle.CLOSE, LegendStyle.close(player), () -> player.closeInventory());
    }

    /** The question mark in the last but one slot. */
    void help(GuildScreen screen, String title, String... lines) {
        var item = item(Material.BOOK).name(LegendStyle.TURQUOISE + title);
        for (String line : lines) item.line(line);
        screen.set(52, hidden(item));
    }

    /** The number of the page of a list, between its two arrows ({@link #pages}). */
    static void page(GuildCanvas canvas, int page, int pages) {
        canvas.text(S, 52, only(S, 5), (page + 1) + "/" + pages, pages > 1 ? TEXT : LOCKED, CENTER, 17);
    }

    /** The arrows to the other pages of a list, slots 46 and 48. */
    void pages(GuildScreen screen, int page, int pages, IntConsumer render) {
        arrow(screen, 46, false, page > 0, page - 1, pages, render);
        arrow(screen, 48, true, page + 1 < pages, page + 1, pages, render);
    }

    private void arrow(
            GuildScreen screen, int slot, boolean next, boolean there, int page, int pages, IntConsumer render) {
        if (there)
            screen.button(slot, LegendStyle.page(player, next, page, pages), () -> {
                click();
                render.accept(page);
            });
        else
            screen.set(
                    slot,
                    item(Material.GRAY_DYE)
                            .name(LegendStyle.MUTED + (next ? "To ostatnia strona" : "To pierwsza strona"))
                            .model(player, "common", next ? "next_off" : "previous_off")
                            .build());
    }

    /** A name of up to {@code max} pixels in the upper line of row {@code row}, in the size that shows all of it. */
    static void name(GuildCanvas canvas, int x, int row, String name, String color, int max) {
        var size = Letters.width(M, name) <= max ? M : S;
        canvas.text(size, x, upper(size, row), name, color, LEFT, max);
    }

    /** The words in the bar at the top, from {@code x} on, as large as they fit. */
    static void heading(GuildCanvas canvas, int x, String words, String color, int max) {
        var size = Letters.width(L, words) <= max ? L : Letters.width(M, words) <= max ? M : S;
        canvas.text(size, x, title(size), words, color, LEFT, max);
    }

    /** What stands at the right end of the bar. */
    static void aside(GuildCanvas canvas, String words, String color) {
        canvas.text(S, TITLE_END, title(S), words, color, RIGHT, 80);
    }

    static String number(long value) {
        return Chronicle.number(value);
    }

    /** A number, rounded when there is no room for all its digits. */
    static String fitting(Letters.Size size, long value, int max) {
        String all = number(value);
        return Letters.width(size, all) <= max ? all : shortNumber(value);
    }

    /** Points of the guild with their sign, at most {@code max} pixels wide. */
    static String coins(Letters.Size size, long value, int max) {
        String sign = " " + POINT;
        return fitting(size, value, max - Letters.width(size, sign)) + sign;
    }

    /** "317 tys." or "1,2 mln" for a number that is too long. */
    static String shortNumber(long value) {
        if (value < 1000) return number(value);
        if (value < 1_000_000) return number(value / 1000) + " tys.";
        if (value < 1_000_000_000)
            return String.format(java.util.Locale.ROOT, "%.1f", Math.floor(value / 100_000.0) / 10)
                            .replace('.', ',')
                    + " mln";
        return number(value / 1_000_000_000) + " mld";
    }

    static Component plain(String miniMessage, String... values) {
        var resolvers = new TagResolver[values.length];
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

    static LocalDate today() {
        return LocalDate.now(Chronicle.ZONE);
    }

    static String roleColor(Guilds.Role role) {
        return switch (role) {
            case LEADER -> GOLD;
            case OFFICER -> TURQUOISE;
            default -> MUTED;
        };
    }

    /** The rank with its sign: a crown, a star, nothing. */
    static String rank(Guilds.Role role) {
        return switch (role) {
            case LEADER -> Letters.Sign.CROWN + " " + role.label;
            case OFFICER -> Letters.Sign.STAR + " " + role.label;
            default -> role.label;
        };
    }

    boolean online(UUID id) {
        return Bukkit.getPlayer(id) != null;
    }

    String presence(UUID id) {
        if (!online(id)) return "offline";
        return store.playing.test(id) ? "w Legendach" : "online";
    }

    long wins(String g, UUID id) {
        return store.amount("bosses." + g + "." + id);
    }

    /** The day of the last won fight, as it is saved in {@code last.*}. */
    String lastWin(String g, UUID id) {
        long day = store.amount("last." + g + "." + id);
        return day <= 0 ? "jeszcze nie" : Chronicle.day(LocalDate.ofEpochDay(day), today());
    }

    static String wins(long count) {
        return Chronicle.count(count, "wygrana", "wygrane", "wygranych");
    }

    // ------------------------------------------------------------------------------------------
    // The guild

    void home() {
        String g = group();
        if (!store.exists(g)) {
            noGuild();
            return;
        }
        Guilds.Role role = store.role(g, me);
        boolean manager = role == Guilds.Role.LEADER || role == Guilds.Role.OFFICER;
        List<UUID> ids = store.members(g);
        long online = ids.stream().filter(this::online).count(), bank = store.bank(g);
        int mask = store.mask(g), bought = GuildTree.bought(mask), goal = store.goal(g);
        var stats = GuildLedger.stats(store.data, g);
        var rows = GuildLedger.ranking(GuildLedger.deposits(store.data, g), names(g));
        int position = GuildLedger.position(rows, me);
        String place = position < 0 ? null : rows.get(position).place() + ". miejsce";
        var recent = store.chronicle(g);
        LocalDate today = today();

        GuildCanvas canvas = new GuildCanvas();
        heading(canvas, TITLE_X, g, TEXT, 92);
        aside(canvas, rank(role), roleColor(role));
        value(
                canvas,
                0,
                0,
                bought == GuildTree.SIZE ? "całe kupione" : bought + " z " + GuildTree.SIZE + " ulepszeń",
                SUCCESS);
        value(canvas, 0, 1, coins(S, bank, 50), GOLD);
        value(canvas, 0, 2, online + " z " + ids.size() + " online", TURQUOISE);
        value(canvas, 1, 0, place == null ? "Ty: brak wpłat" : "Ty: " + place, "#E3C8FF");
        value(canvas, 1, 1, wins(stats.bosses()), "#FFC2C8");
        value(
                canvas,
                1,
                2,
                recent.isEmpty() ? "pusta" : Chronicle.when(recent.getFirst().time(), today),
                "#FFD9A8");
        for (int b = 0; b < GuildTree.BRANCHES; b++) {
            int rank = GuildTree.rank(mask, b);
            canvas.text(
                    M, BONUS_X[b], only(M, 5), GuildTree.gain(b, rank), rank == 0 ? LOCKED : GuildArt.BRANCH_COLORS[b]);
        }

        GuildScreen screen = new GuildScreen(GuildArt.title(
                player,
                manager ? GuildArt.HOME_MANAGER : GuildArt.HOME_MEMBER,
                canvas,
                plain("<#F6C453>Gildia • <v0>", g)));
        var tree = item(Material.OAK_SAPLING)
                .name(LegendStyle.SUCCESS + "Drzewko ulepszeń")
                .line("Ulepszenia wzmacniają całą gildię w walce.")
                .line("Kupione: " + LegendStyle.TEXT + bought + " z " + GuildTree.SIZE);
        if (goal >= 0) tree.line("Wspólny cel: " + LegendStyle.TEXT + GuildTree.NAMES[goal]);
        button(screen, 0, 11, tree.action("Kliknij", "otwórz drzewko"), () -> GuildTreeScreens.tree(this));
        button(
                screen,
                3,
                14,
                item(Material.CHEST)
                        .name(LegendStyle.GOLD + "Skarbiec")
                        .line("W skarbcu: " + LegendStyle.GOLD + points(bank))
                        .line("Ty masz: " + LegendStyle.TEXT + points(store.wallet(me)))
                        .action("Kliknij", "wpłać punkty"),
                () -> GuildMoneyScreens.treasury(this));
        button(
                screen,
                6,
                17,
                item(Material.PLAYER_HEAD)
                        .name(LegendStyle.TURQUOISE + "Członkowie")
                        .line("W gildii: " + LegendStyle.TEXT + ids.size() + LegendStyle.MUTED + ", online: "
                                + LegendStyle.TEXT + online)
                        .line("Rangi, wpłaty i wygrane każdego z was.")
                        .action("Kliknij", "pokaż listę"),
                () -> GuildPeopleScreens.members(this, 0));
        button(
                screen,
                18,
                29,
                item(Material.GOLD_INGOT)
                        .name(LegendStyle.GOLD + "Ranking wpłat")
                        .line("Kto najbardziej pomaga skarbcowi.")
                        .line(place == null ? "Nie masz jeszcze wpłat." : "Twoje miejsce: " + LegendStyle.TEXT + place)
                        .action("Kliknij", "pokaż ranking"),
                () -> GuildMoneyScreens.ranking(this, 0));
        button(
                screen,
                21,
                32,
                item(Material.WITHER_SKELETON_SKULL)
                        .name(LegendStyle.ERROR + "Bossowie")
                        .line("Wygrane walki gildii: " + LegendStyle.TEXT + number(stats.bosses()))
                        .line("Rajd świata i najlepsi łowcy.")
                        .action("Kliknij", "pokaż bossów"),
                () -> GuildRecordScreens.bosses(this));
        var chronicle = item(Material.WRITABLE_BOOK).name(LegendStyle.GOLD + "Kronika");
        if (recent.isEmpty()) chronicle.line("Tu zapisze się wszystko, co zrobicie.");
        for (var e : recent.subList(0, Math.min(3, recent.size())))
            chronicle.line(
                    LegendStyle.MUTED + Chronicle.when(e.time(), today) + ": " + LegendStyle.TEXT + "<v0>",
                    Placeholder.unparsed("v0", e.sentence()));
        button(
                screen,
                24,
                35,
                chronicle.action("Kliknij", "otwórz kronikę"),
                () -> GuildChronicleScreen.open(this, 0, Chronicle.Filter.ALL));

        if (manager)
            button(
                    screen,
                    36,
                    38,
                    item(Material.EMERALD)
                            .name(LegendStyle.SUCCESS + "Zaproś gracza")
                            .line("Wybierz kogoś z serwera albo wpisz nick.")
                            .action("Kliknij", "wybierz gracza"),
                    () -> GuildPeopleScreens.invite(this, 0));
        else
            button(
                    screen,
                    36,
                    38,
                    item(Material.NAME_TAG)
                            .name(LegendStyle.TURQUOISE + "Mój profil")
                            .line("Twoje wpłaty: " + LegendStyle.GOLD + points(store.given(g, me)))
                            .action("Kliknij", "otwórz profil"),
                    () -> GuildPeopleScreens.profile(this, me, this::home));
        button(
                screen,
                39,
                41,
                item(Material.MAP)
                        .name(LegendStyle.TEXT + "Statystyki")
                        .line("Ile zebraliście i na co poszło.")
                        .action("Kliknij", "pokaż statystyki"),
                () -> GuildRecordScreens.stats(this));
        if (manager)
            button(
                    screen,
                    42,
                    44,
                    item(Material.COMPARATOR)
                            .name(LegendStyle.GOLD + "Zarządzaj")
                            .line("Zaproszenia, rangi, wspólny cel.")
                            .action("Kliknij", "otwórz"),
                    this::manage);
        else
            button(
                    screen,
                    42,
                    44,
                    item(Material.OAK_DOOR)
                            .name(LegendStyle.ERROR + "Opuść gildię")
                            .line("Twoje wpłaty zostają w skarbcu.")
                            .line("Najpierw zapytamy, czy na pewno.")
                            .action("Kliknij", "dalej"),
                    () -> leave(this::home));
        var bonuses = item(Material.NETHERITE_SWORD).name(LegendStyle.GOLD + "Bonusy całej gildii");
        for (int b = 0; b < GuildTree.BRANCHES; b++)
            bonuses.line("<" + GuildArt.BRANCH_COLORS[b] + ">" + GuildTree.BRANCH_NAMES[b] + ": " + LegendStyle.TEXT
                    + GuildTree.bonus(b, GuildTree.rank(mask, b)));
        button(
                screen,
                46,
                51,
                bonuses.line("Działają w każdej wyprawie.").action("Kliknij", "otwórz drzewko"),
                () -> GuildTreeScreens.tree(this));
        howItWorks(screen);
        nav(screen, "menu Legend", () -> store.legends.accept(member));
        show(screen);
    }

    /** Where the numbers of the three bonuses begin. */
    private static final int[] BONUS_X = {41, 77, 112};

    /** The live line of one of the six large tiles. */
    private static void value(GuildCanvas canvas, int row, int column, String value, String color) {
        canvas.text(S, 34 + 54 * column, lower(2 * row + 1), value, color, CENTER, 50);
    }

    private void howItWorks(GuildScreen screen) {
        help(
                screen,
                "Jak działa gildia?",
                "Za każdą wygraną walkę dostajesz " + LegendStyle.GOLD + "punkty gildii" + LegendStyle.MUTED + ".",
                "Wpłacasz je do wspólnego skarbca.",
                "Lider kupuje za nie ulepszenia w drzewku,",
                "a te wzmacniają każdego członka.",
                "Zastępca zaprasza, usuwa członków i ustala cel.");
    }

    // ------------------------------------------------------------------------------------------
    // Without a guild

    void noGuild() {
        List<Guilds.Invite> invites = store.invites(me);
        invites = invites.subList(0, Math.min(3, invites.size()));
        GuildCanvas canvas = new GuildCanvas();
        aside(canvas, "Masz " + coins(S, store.wallet(me), 56), GOLD);
        for (int i = 0; i < invites.size(); i++) {
            Guilds.Invite invite = invites.get(i);
            int row = 2 + i;
            if (i > 0) canvas.draw(Sheet.LINE, 0, row - 1, 0);
            name(canvas, 12, row, invite.guild(), TEXT, 84);
            canvas.text(S, 12, lower(row), "zaprasza " + store.name(invite.leader()), MUTED, LEFT, 84);
            canvas.draw(Sheet.REFUSE, 0, i, 0).draw(Sheet.BUTTON, GuildArt.RowButton.JOIN.ordinal(), row, 0);
        }
        if (invites.isEmpty())
            nobody(
                    canvas,
                    GuildArt.Nobody.INVITATIONS,
                    2,
                    "Nie masz zaproszeń",
                    "Poproś lidera gildii albo załóż własną.");
        GuildScreen screen = new GuildScreen(
                GuildArt.title(player, GuildArt.NO_GUILD, canvas, LegendStyle.text(LegendStyle.GOLD + "Gildie")));
        words(
                screen,
                0,
                11,
                item(Material.NETHERITE_SWORD)
                        .name(LegendStyle.GOLD + "Bonusy w walce")
                        .line("Dla każdego członka gildii:")
                        .line("do " + LegendStyle.TEXT + GuildTree.bonus(0, GuildTree.NODES))
                        .line("do " + LegendStyle.TEXT + GuildTree.bonus(1, GuildTree.NODES))
                        .line("do " + LegendStyle.TEXT + GuildTree.bonus(2, GuildTree.NODES)));
        words(
                screen,
                3,
                14,
                item(Material.CHEST)
                        .name(LegendStyle.GOLD + "Wspólny skarbiec")
                        .line("Za wygrane walki dostajesz punkty gildii.")
                        .line("Razem kupujecie za nie ulepszenia."));
        words(
                screen,
                6,
                17,
                item(Material.WITHER_SKELETON_SKULL)
                        .name(LegendStyle.GOLD + "Razem na bossów")
                        .line("Rajd świata, ranking wpłat")
                        .line("i kronika tego, co zrobiliście."));
        for (int i = 0; i < invites.size(); i++) invitation(screen, invites.get(i), 18 + 9 * i);
        button(
                screen,
                46,
                51,
                item(Material.WRITABLE_BOOK)
                        .name(LegendStyle.SUCCESS + "Załóż gildię")
                        .line("Za darmo. Nazwa: od 3 do 16 znaków,")
                        .line("małe litery a–z, cyfry i znak _")
                        .action("Kliknij", "wpisz nazwę na czacie"),
                () -> {
                    player.closeInventory();
                    player.sendMessage(LegendStyle.text(LegendStyle.GOLD
                            + "<click:suggest_command:'/legendy gildia stworz '>[Kliknij tutaj i dopisz nazwę gildii]</click>"
                            + LegendStyle.MUTED + " Nazwa: od 3 do 16 znaków, a–z, 0–9 i _"));
                });
        howItWorks(screen);
        nav(screen, "menu Legend", () -> store.legends.accept(member));
        show(screen);
    }

    private void invitation(GuildScreen screen, Guilds.Invite invite, int first) {
        String g = invite.guild();
        long minutes = Math.max(1, (invite.until() - System.currentTimeMillis() + 59_999) / 60_000);
        words(
                screen,
                first,
                first + 4,
                item(Material.WHITE_BANNER)
                        .name(LegendStyle.GOLD + "<v0>", Placeholder.unparsed("v0", g))
                        .line(
                                "Zaprasza: " + LegendStyle.TEXT + "<v0>",
                                Placeholder.unparsed("v0", store.name(invite.leader())))
                        .line("W gildii: " + LegendStyle.TEXT + store.members(g).size())
                        .line("Ważne jeszcze " + Chronicle.count(minutes, "minutę", "minuty", "minut") + "."));
        button(
                screen,
                first + 5,
                first + 5,
                item(Material.RED_DYE).name(LegendStyle.ERROR + "Odrzuć").action("Kliknij", "usuń zaproszenie"),
                () -> {
                    store.decline(me, g);
                    noGuild();
                });
        button(
                screen,
                first + 6,
                first + 8,
                item(Material.LIME_DYE)
                        .name(LegendStyle.SUCCESS + "Dołącz do <v0>", Placeholder.unparsed("v0", g))
                        .action("Kliknij", "wejdź do gildii"),
                screen.once(() -> {
                    if (store.join(me, g)) {
                        sound("minecraft:entity.player.levelup", 0.6f, 1.2f);
                        player.sendMessage(plain("<#64E99B>Witaj w gildii <#F1F5FF><v0></#F1F5FF>!", g));
                    } else deny("Zaproszenie wygasło albo masz już gildię.");
                    open();
                }));
    }

    /** What an empty list shows, {@code lower} rows further down than in a list of all five rows (2: from row 2 on). */
    static void nobody(GuildCanvas canvas, GuildArt.Nobody picture, int lower, String words, String under) {
        int row = 2 + Math.min(1, lower);
        canvas.draw(Sheet.NOBODY, picture.ordinal(), lower, 0)
                .text(M, 88, only(M, row), words, TEXT, CENTER, 156)
                .text(S, 88, upper(S, row + 1), under, MUTED, CENTER, 156);
    }

    // ------------------------------------------------------------------------------------------
    // Duties

    void manage() {
        String g = group();
        Guilds.Role role = store.role(g, me);
        if (role != Guilds.Role.LEADER && role != Guilds.Role.OFFICER) {
            home();
            return;
        }
        boolean leader = role == Guilds.Role.LEADER;
        int goal = store.goal(g);
        GuildCanvas canvas = new GuildCanvas();
        aside(canvas, rank(role), roleColor(role));
        canvas.draw(Sheet.DUTY_OFF, leader ? 1 : 0, 0, leader ? 108 : 0);
        canvas.text(S, 88, upper(S, 4), "Twoja ranga: " + rank(role), roleColor(role), CENTER, 156);
        canvas.text(S, 88, lower(4), rights(role), MUTED, CENTER, 156);
        GuildScreen screen = new GuildScreen(GuildArt.title(
                player, GuildArt.MANAGE, canvas, LegendStyle.text(LegendStyle.GOLD + "Zarządzanie gildią")));
        button(
                screen,
                0,
                11,
                item(Material.EMERALD)
                        .name(LegendStyle.SUCCESS + "Zaproś gracza")
                        .line("Wybierz kogoś z serwera albo wpisz nick.")
                        .action("Kliknij", "wybierz gracza"),
                () -> GuildPeopleScreens.invite(this, 0));
        button(
                screen,
                3,
                14,
                item(Material.PLAYER_HEAD)
                        .name(LegendStyle.TURQUOISE + "Członkowie")
                        .line("Kliknij gracza na liście, a potem wybierz:")
                        .line("awans, odebranie rangi, usunięcie")
                        .line("albo przekazanie władzy.")
                        .action("Kliknij", "otwórz listę"),
                () -> GuildPeopleScreens.members(this, 0));
        button(
                screen,
                6,
                17,
                item(Material.RED_BANNER)
                        .name(LegendStyle.TEXT + "Wspólny cel")
                        .line(
                                goal < 0
                                        ? "Gildia nie ma jeszcze celu."
                                        : "Teraz: " + LegendStyle.TEXT + GuildTree.NAMES[goal])
                        .line("Kliknij ulepszenie w drzewku, a potem „Ustaw cel”.")
                        .action("Kliknij", "otwórz drzewko"),
                () -> GuildTreeScreens.tree(this));
        button(
                screen,
                18,
                29,
                item(Material.ANVIL)
                        .name((leader ? LegendStyle.SUCCESS : LegendStyle.MUTED) + "Ulepszenia")
                        .line(leader ? "Kupujesz je w drzewku za punkty ze skarbca." : "Kupuje je tylko lider.")
                        .action("Kliknij", "otwórz drzewko"),
                () -> GuildTreeScreens.tree(this));
        button(
                screen,
                21,
                32,
                item(Material.WRITABLE_BOOK)
                        .name(LegendStyle.GOLD + "Zmiany w składzie")
                        .line("Kto dołączył, kto odszedł i kto zmienił rangę.")
                        .action("Kliknij", "otwórz kronikę"),
                () -> GuildChronicleScreen.open(this, 0, Chronicle.Filter.PEOPLE));
        if (leader)
            button(
                    screen,
                    24,
                    35,
                    item(Material.OAK_DOOR)
                            .name(LegendStyle.MUTED + "Opuść gildię")
                            .line("Lider nie może odejść.")
                            .line("Najpierw przekaż władzę komuś z listy.")
                            .action("Kliknij", "otwórz listę"),
                    () -> GuildPeopleScreens.members(this, 0));
        else
            button(
                    screen,
                    24,
                    35,
                    item(Material.OAK_DOOR)
                            .name(LegendStyle.ERROR + "Opuść gildię")
                            .line("Twoje wpłaty zostają w skarbcu.")
                            .line("Najpierw zapytamy, czy na pewno.")
                            .action("Kliknij", "dalej"),
                    () -> leave(this::manage));
        nav(screen, "gildia", this::home);
        show(screen);
    }

    /** What a rank may do, in one line. */
    static String rights(Guilds.Role role) {
        return switch (role) {
            case LEADER -> "kupuje ulepszenia i nadaje rangi";
            case OFFICER -> "zaprasza, usuwa członków, ustala cel";
            default -> "wpłaca punkty i ma wszystkie bonusy";
        };
    }

    // ------------------------------------------------------------------------------------------
    // Questions

    /** The question before somebody leaves the guild. */
    void leave(Runnable no) {
        String g = group();
        if (store.owner(g, me)) {
            deny("Lider nie może odejść. Najpierw przekaż władzę: Członkowie, a potem wybierz gracza.");
            return;
        }
        confirm(
                GuildArt.Ask.LEAVE,
                "Opuścić gildię?",
                g,
                "Twoje wpłaty zostają w skarbcu.",
                "Wrócisz tylko z zaproszeniem.",
                () -> {
                    if (store.leave(me)) {
                        sound("minecraft:block.wooden_door.close", 0.7f, 1f);
                        player.sendMessage(plain("<#A9B9DD>Opuszczasz gildię <v0>.", g));
                    } else deny("Nie udało się. Lider najpierw przekazuje władzę.");
                    open();
                },
                no);
    }

    /** A question; {@code yes} runs once and only from this window. The words are plain text (no tags). */
    void confirm(GuildArt.Ask ask, String question, String who, String line1, String line2, Runnable yes, Runnable no) {
        GuildCanvas canvas = new GuildCanvas();
        heading(canvas, BARE_TITLE_X, question, TEXT, 156);
        canvas.draw(Sheet.QUESTION, ask.ordinal()).draw(Sheet.YES, ask.ordinal());
        canvas.text(M, 63, only(M, 0), who, GOLD, LEFT, 102);
        canvas.text(S, 63, only(S, 1), line1, TEXT, LEFT, 102);
        canvas.text(S, 63, upper(S, 2), line2, MUTED, LEFT, 102);
        GuildScreen screen =
                new GuildScreen(GuildArt.title(player, GuildArt.CONFIRM, canvas, plain("<#FFB454><v0>", question)));
        words(
                screen,
                0,
                26,
                item(Material.PAPER)
                        .name(LegendStyle.TEXT + "<v0>", Placeholder.unparsed("v0", question))
                        .line("<v0>", Placeholder.unparsed("v0", who))
                        .line("<v0>", Placeholder.unparsed("v0", line1))
                        .line("<v0>", Placeholder.unparsed("v0", line2)));
        Runnable back = () -> {
            click();
            no.run();
        };
        screen.buttons(
                GuildScreen.rect(27, 39),
                hidden(item(Material.RED_CONCRETE)
                        .name(LegendStyle.TEXT + "Nie, wróć")
                        .line("Nic się nie zmieni.")),
                back);
        screen.buttons(
                GuildScreen.rect(32, 44),
                hidden(item(Material.LIME_CONCRETE)
                        .name(LegendStyle.SUCCESS + "Tak")
                        .line("<v0>", Placeholder.unparsed("v0", question + " " + who))
                        .action("Kliknij", "potwierdź")),
                screen.once(yes));
        nav(screen, "bez zmian", no);
        show(screen);
    }

    /** The question before a deposit (also for an amount typed with /legendy gildia wplac). */
    void confirmDeposit(long value, boolean typed) {
        if (typed) click();
        GuildMoneyScreens.deposit(this, value);
    }

    /** Nicks of everyone who ever deposited to {@code g} (for the ranking). */
    java.util.Map<UUID, String> names(String g) {
        var out = new java.util.HashMap<UUID, String>();
        for (UUID id : GuildLedger.deposits(store.data, g).keySet()) out.put(id, store.name(id));
        return out;
    }
}
