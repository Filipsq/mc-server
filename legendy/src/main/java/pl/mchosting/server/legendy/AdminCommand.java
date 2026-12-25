package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.text;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import org.bukkit.entity.Player;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.combat.ArmorSet;
import pl.mchosting.server.legendy.combat.WeaponSpec;

/**
 * {@code /legendyadmin}: the owner's tools for testing Legendy without playing for hours. Currencies, dungeons,
 * companions and weapons for the admin's own save, and a test arena where enemies and bosses come on command.
 */
final class AdminCommand {
    static final String PERMISSION = "mchosting.legendy.admin";
    private static final String AMOUNT = "ilosc";
    private static final String ALL = "wszystko", NOTHING = "zero";

    private final Map<UUID, Expedition> rooms;
    private final Map<UUID, Member> members;
    private final Guilds guilds;
    private final Consumer<Member> sidebar;

    AdminCommand(Map<UUID, Expedition> rooms, Map<UUID, Member> members, Guilds guilds, Consumer<Member> sidebar) {
        this.rooms = rooms;
        this.members = members;
        this.guilds = guilds;
        this.sidebar = sidebar;
    }

    LiteralCommandNode<CommandSourceStack> node() {
        return Commands.literal("legendyadmin")
                .requires(source ->
                        source.getSender().hasPermission(PERMISSION) && source.getExecutor() instanceof Player)
                .executes(this::help)
                .then(Commands.literal("pomoc").executes(this::help))
                .then(Commands.literal("krysztaly")
                        .then(Commands.argument(AMOUNT, IntegerArgumentType.integer(-1_000_000_000, 1_000_000_000))
                                .executes(this::gems)))
                .then(Commands.literal("skorupki")
                        .then(Commands.argument(AMOUNT, IntegerArgumentType.integer(-1_000_000, 1_000_000))
                                .executes(this::shells)))
                .then(Commands.literal("ultimate").executes(this::sureEgg))
                .then(Commands.literal("punkty")
                        .then(Commands.argument(AMOUNT, IntegerArgumentType.integer(-1_000_000_000, 1_000_000_000))
                                .executes(this::points)))
                .then(Commands.literal("lochy")
                        .then(Commands.argument("numer", IntegerArgumentType.integer(1, AdminTools.DUNGEONS))
                                .executes(c -> dungeons(c, IntegerArgumentType.getInteger(c, "numer")))))
                .then(Commands.literal("pomocnicy")
                        .executes(c -> companions(c, 10))
                        .then(Commands.argument("kopie", IntegerArgumentType.integer(0, 1000))
                                .executes(c -> companions(c, IntegerArgumentType.getInteger(c, "kopie")))))
                .then(Commands.literal("bronie").executes(this::weapons))
                .then(Commands.literal("zbroja")
                        .then(Commands.argument("zestaw", StringArgumentType.word())
                                .suggests((c, builder) -> {
                                    builder.suggest(ALL);
                                    for (ArmorSet set : ArmorSet.values()) builder.suggest(set.id());
                                    return builder.buildFuture();
                                })
                                .executes(this::armor)))
                .then(Commands.literal("alchemik")
                        .then(Commands.argument("towar", StringArgumentType.word())
                                .suggests((c, builder) -> {
                                    builder.suggest(NOTHING);
                                    for (Ware ware : Ware.STALL) builder.suggest(ware.id);
                                    return builder.buildFuture();
                                })
                                .executes(this::ware)))
                .then(Commands.literal("poziom")
                        .then(Commands.argument("poziom", IntegerArgumentType.integer(1, WeaponSpec.MAX_LEVEL))
                                .executes(this::level)))
                .then(Commands.literal("samouczek")
                        .executes(this::tutorial)
                        .then(Commands.literal("koniec").executes(this::endTutorial)))
                .then(Commands.literal("scenka")
                        .executes(c -> tale(c, 1))
                        .then(Commands.literal("zapomnij").executes(this::forgetTales))
                        .then(Commands.argument("kraina", IntegerArgumentType.integer(1, 10))
                                .executes(c -> tale(c, IntegerArgumentType.getInteger(c, "kraina")))))
                .then(Commands.literal(ALL).executes(this::everything))
                .then(Commands.literal("arena")
                        .executes(c -> arena(c, 1))
                        .then(Commands.argument("loch", IntegerArgumentType.integer(1, AdminTools.DUNGEONS))
                                .executes(c -> arena(c, IntegerArgumentType.getInteger(c, "loch")))))
                .then(Commands.literal("krysztal")
                        .executes(c -> siege(c, 0))
                        .then(Commands.argument("loch", IntegerArgumentType.integer(1, AdminTools.DUNGEONS))
                                .executes(c -> siege(c, IntegerArgumentType.getInteger(c, "loch")))))
                .then(duel(Lair.CAMP))
                .then(duel(Lair.COURT))
                .then(duel(Lair.REEF))
                .then(duel(Lair.GLADE))
                .then(duel(Lair.SHRINE))
                .then(duel(Lair.CAVERN))
                .then(duel(Lair.RUINS))
                .then(duel(Lair.SHELF))
                .then(duel(Lair.CRATER))
                .then(duel(Lair.SUMMIT))
                .then(Commands.literal("moby")
                        .then(Commands.argument("rodzaj", StringArgumentType.word())
                                .suggests((c, builder) -> {
                                    builder.suggest("wszystkie");
                                    for (String name : Pack.NAMES) builder.suggest(AdminTools.key(name));
                                    return builder.buildFuture();
                                })
                                .executes(c -> summon(c, 1, 0))
                                .then(Commands.argument("ile", IntegerArgumentType.integer(1, 20))
                                        .executes(c -> summon(c, IntegerArgumentType.getInteger(c, "ile"), 0))
                                        .then(Commands.argument("kraina", IntegerArgumentType.integer(1, 10))
                                                .executes(c -> summon(
                                                        c,
                                                        IntegerArgumentType.getInteger(c, "ile"),
                                                        IntegerArgumentType.getInteger(c, "kraina")))))))
                .then(Commands.literal("boss").executes(c -> boss(c, false)))
                .then(Commands.literal("miniboss").executes(c -> boss(c, true)))
                .then(Commands.literal("kompani").executes(this::solo))
                .then(Commands.literal("wyczysc").executes(this::clear))
                .then(Commands.literal("koniec").executes(this::end))
                .build();
    }

    private static Player player(CommandContext<CommandSourceStack> c) {
        return (Player) c.getSource().getExecutor();
    }

    private int help(CommandContext<CommandSourceStack> c) {
        Player p = player(c);
        p.sendMessage(
                text("<gold><bold>Legendy • narzędzia testowe</bold> <gray>(działają na placu Legend i na arenie)"));
        p.sendMessage(text("<yellow>/legendyadmin krysztaly <ilość> <gray>• dodaje kryształy ◆ (minus odejmuje)"));
        p.sendMessage(text("<yellow>/legendyadmin skorupki <ilość> <gray>• dodaje tęczowe skorupki (10 = 1 jajko)"));
        p.sendMessage(
                text("<yellow>/legendyadmin ultimate <gray>• następne tęczowe jajko na pewno da postać Ultimate"));
        p.sendMessage(text("<yellow>/legendyadmin punkty <ilość> <gray>• dodaje punkty gildii ⚑"));
        p.sendMessage(text("<yellow>/legendyadmin lochy <1–50> <gray>• odblokowuje lochy do tego numeru"));
        p.sendMessage(text("<yellow>/legendyadmin pomocnicy [kopie] <gray>• wszyscy pomocnicy + kopie do łączenia"));
        p.sendMessage(text("<yellow>/legendyadmin bronie <gray>• wszystkie 20 broni"));
        p.sendMessage(
                text("<yellow>/legendyadmin zbroja <zestaw|wszystko> <gray>• daje i zakłada zestaw albo daje każdy"));
        p.sendMessage(
                text(
                        "<yellow>/legendyadmin alchemik <towar|zero> <gray>• daje towar Alchemika za darmo albo zabiera wszystkie"));
        p.sendMessage(text("<yellow>/legendyadmin poziom <1–20> <gray>• poziom broni w ręce (ruchy: 2, 4, 8, 12)"));
        p.sendMessage(
                text(
                        "<yellow>/legendyadmin samouczek <gray>• zaczyna go od nowa   <yellow>samouczek koniec <gray>• kończy"));
        p.sendMessage(
                text(
                        "<yellow>/legendyadmin scenka <gray>• opowieść o bossie   <yellow>scenka zapomnij <gray>• znowu przy wejściu"));
        p.sendMessage(text("<yellow>/legendyadmin wszystko <gray>• wszystko naraz"));
        p.sendMessage(text("<gold>Arena testowa: <yellow>/legendyadmin arena [loch] <gray>• wejście (z placu Legend)"));
        p.sendMessage(
                text("<yellow>/legendyadmin moby <rodzaj|wszystkie> [ile] [kraina 1–10] <gray>• przyzywa wrogów"));
        p.sendMessage(
                text("<yellow>/legendyadmin krysztal [loch] <gray>• sama obrona kryształu (z placu albo z areny)"));
        for (Lair lair : Lair.values())
            p.sendMessage(text("<yellow>/legendyadmin " + lair.word + " [loch " + (5 * lair.region + 1) + "–"
                    + (5 * lair.region + 5) + "] [" + String.join("|", Duel.feats(lair)) + "] <gray>• "
                    + Battle.BOSSES[lair.region] + " w swoim legowisku (z placu albo z areny)"));
        p.sendMessage(text("<yellow>/legendyadmin boss <gray>| <yellow>miniboss <gray>• przyzywa bossa lochu"));
        p.sendMessage(text("<yellow>/legendyadmin kompani <gray>• chowa lub przywraca pomocników"));
        p.sendMessage(
                text("<yellow>/legendyadmin wyczysc <gray>• usuwa wrogów   <yellow>koniec <gray>• powrót na plac"));
        return Command.SINGLE_SUCCESS;
    }

    /** The admin as a Legendy player on the plaza or in the test arena, where the save may be changed safely. */
    private Member editable(Player p) {
        Member m = members.get(p.getUniqueId());
        Expedition room = rooms.get(p.getUniqueId());
        if (m == null || room.battle != null && !room.practising()) {
            p.sendMessage(text("<yellow>Użyj na placu Legend (/legendy) albo na arenie testowej."));
            return null;
        }
        return m;
    }

    /** Saves the admin's changes and shows them at once. */
    private void store(Member m) {
        m.save();
        sidebar.accept(m);
        Expedition room = rooms.get(m.player.getUniqueId());
        if (room.battle == null) room.refresh();
        else m.equip();
    }

    private int gems(CommandContext<CommandSourceStack> c) {
        Member m = editable(player(c));
        if (m == null) return 0;
        int total = AdminTools.addGems(m.roster, IntegerArgumentType.getInteger(c, AMOUNT));
        store(m);
        m.tell("<aqua>Kryształy • teraz " + total + " ◆");
        return Command.SINGLE_SUCCESS;
    }

    private int shells(CommandContext<CommandSourceStack> c) {
        Member m = editable(player(c));
        if (m == null) return 0;
        int total = AdminTools.addShells(m.roster, IntegerArgumentType.getInteger(c, AMOUNT));
        store(m);
        m.tell("<light_purple>Tęczowe skorupki • teraz " + total + " <gray>(jajko otwiera się po lochu 50)");
        return Command.SINGLE_SUCCESS;
    }

    private int sureEgg(CommandContext<CommandSourceStack> c) {
        Member m = editable(player(c));
        if (m == null) return 0;
        AdminTools.sureEgg(m.roster);
        store(m);
        m.tell("<light_purple>Następne tęczowe jajko na pewno da postać Ultimate <gray>(otwiera się po lochu 50)");
        return Command.SINGLE_SUCCESS;
    }

    private int points(CommandContext<CommandSourceStack> c) {
        Member m = editable(player(c));
        if (m == null) return 0;
        try {
            long total = guilds.addPoints(m.player.getUniqueId(), IntegerArgumentType.getInteger(c, AMOUNT));
            sidebar.accept(m);
            m.tell("<green>Punkty gildii • teraz " + total + " ⚑ <gray>(wpłać je w gildii, by kupować ulepszenia)");
            return Command.SINGLE_SUCCESS;
        } catch (java.io.UncheckedIOException error) {
            m.tell("<red>Nie udało się zapisać punktów gildii.");
            return 0;
        }
    }

    private int dungeons(CommandContext<CommandSourceStack> c, int dungeon) {
        Member m = editable(player(c));
        if (m == null) return 0;
        int open = AdminTools.unlockUpTo(m.roster, dungeon);
        // The challenges behind the 50th dungeon look for its record time.
        if (open == AdminTools.DUNGEONS && Plaza.get(m, "time_49") == 0) Plaza.set(m, "time_49", 2400);
        m.page = m.roster.unlocked / 5;
        store(m);
        m.tell("<gold>Lochy 1–" + open + " odblokowane • jajka 1–" + Math.min(100, m.roster.unlocked * 2 + 2));
        return Command.SINGLE_SUCCESS;
    }

    private int companions(CommandContext<CommandSourceStack> c, int copies) {
        Member m = editable(player(c));
        if (m == null) return 0;
        int fresh = AdminTools.allCompanions(m.roster, copies);
        store(m);
        m.tell("<light_purple>Pomocnicy • " + fresh + " nowych, każdy +" + copies + " kopii do łączenia");
        return Command.SINGLE_SUCCESS;
    }

    private int weapons(CommandContext<CommandSourceStack> c) {
        Member m = editable(player(c));
        if (m == null) return 0;
        int fresh = AdminTools.allWeapons(m.loadout, CombatData.armory());
        store(m);
        m.tell("<gold>Bronie • " + fresh + " nowych • wybierzesz je w oknie Broń");
        return Command.SINGLE_SUCCESS;
    }

    private int armor(CommandContext<CommandSourceStack> c) {
        Member m = editable(player(c));
        if (m == null) return 0;
        String name = StringArgumentType.getString(c, "zestaw");
        ArmorSet set = ArmorSet.byId(name.toLowerCase(java.util.Locale.ROOT));
        if (set == null && !name.equals(ALL)) {
            m.tell("<red>Nie ma takiego zestawu. Wybierz z podpowiedzi (Tab).");
            return 0;
        }
        int fresh = set == null ? AdminTools.allArmor(m.wardrobe) : AdminTools.armor(m.wardrobe, set);
        m.armorChanged();
        store(m);
        m.tell("<gold>" + (set == null ? "Wszystkie zbroje" : set.title) + " • nowe części: " + fresh
                + " <gray>• zmienisz je w oknie zbroi");
        return Command.SINGLE_SUCCESS;
    }

    private int ware(CommandContext<CommandSourceStack> c) {
        Member m = editable(player(c));
        if (m == null) return 0;
        String name = StringArgumentType.getString(c, "towar").toLowerCase(java.util.Locale.ROOT);
        Ware ware = Ware.byId(name);
        if (ware == null ? !name.equals(NOTHING) : !Ware.STALL.contains(ware)) {
            m.tell("<red>Alchemik tego nie sprzedaje. Wybierz z podpowiedzi (Tab).");
            return 0;
        }
        if (ware == null) m.satchel.empty();
        else if (Alchemy.talisman(ware) && m.satchel.level(ware) == Ware.STEPS) {
            m.tell("<yellow>" + ware.title + " ma już najwyższy poziom.");
            return 0;
        } else m.satchel.give(ware);
        m.wardrobe.improve(m.satchel.armor());
        m.armorChanged();
        store(m);
        m.tell(
                ware == null
                        ? "<gold>Alchemik • wszystko zabrane, ceny od początku"
                        : "<gold>" + ware.title + " • " + Alchemy.works(m, ware));
        return Command.SINGLE_SUCCESS;
    }

    private int level(CommandContext<CommandSourceStack> c) {
        Member m = editable(player(c));
        if (m == null) return 0;
        int before = m.weaponLevel();
        int level = AdminTools.setLevel(m.loadout, m.weapon().id(), IntegerArgumentType.getInteger(c, "poziom"));
        m.hurry();
        store(m);
        m.tell("<gold>" + m.weapon().name() + " • poziom " + level);
        rooms.get(m.player.getUniqueId()).fray.grown(m, m.weapon(), before);
        return Command.SINGLE_SUCCESS;
    }

    /** The tutorial from its first step, as a new player sees it; what the admin has stays. */
    private int tutorial(CommandContext<CommandSourceStack> c) {
        Player p = player(c);
        Member m = members.get(p.getUniqueId());
        Expedition room = rooms.get(p.getUniqueId());
        if (m == null
                || room.battle != null
                || room.party.size() > 1
                || room.plaza.hatchery.busy(m)
                || room.theatre.staged(m)) {
            p.sendMessage(text("<yellow>Użyj na placu Legend (/legendy), bez partnera."));
            return 0;
        }
        p.closeInventory();
        p.teleport(room.spawn());
        m.tutorial = Tutorial.restart(m, room);
        m.tutorial.welcome();
        return Command.SINGLE_SUCCESS;
    }

    private int endTutorial(CommandContext<CommandSourceStack> c) {
        Player p = player(c);
        Member m = members.get(p.getUniqueId());
        if (m == null || !Tutorial.active(m)) {
            p.sendMessage(text("<yellow>Nie jesteś teraz w samouczku."));
            return 0;
        }
        Expedition room = rooms.get(p.getUniqueId());
        if (room.battle != null) room.finish("<gold>Koniec samouczka");
        Tutorial.stop(m);
        m.tell("<gold>Samouczek zakończony bez nagrody.");
        return Command.SINGLE_SUCCESS;
    }

    /** The tale of a region, as somebody sees it who comes there for the first time. */
    private int tale(CommandContext<CommandSourceStack> c, int region) {
        Player p = player(c);
        Member m = members.get(p.getUniqueId());
        Expedition room = rooms.get(p.getUniqueId());
        if (m == null || room.battle != null || room.plaza.hatchery.busy(m)) {
            p.sendMessage(text("<yellow>Użyj na placu Legend (/legendy)."));
            return 0;
        }
        if (Tale.of(region - 1) == null) {
            p.sendMessage(text("<yellow>Ta kraina nie ma jeszcze swojej scenki."));
            return 0;
        }
        room.theatre.visit(m, region - 1);
        return Command.SINGLE_SUCCESS;
    }

    private int forgetTales(CommandContext<CommandSourceStack> c) {
        Player p = player(c);
        Member m = members.get(p.getUniqueId());
        if (m == null) {
            p.sendMessage(text("<yellow>Użyj na placu Legend (/legendy)."));
            return 0;
        }
        Theatre.forget(m);
        m.tell("<gold>Scenki zapomniane. <gray>Każda pokaże się znowu przy najbliższym wejściu do swojej krainy.");
        return Command.SINGLE_SUCCESS;
    }

    private int everything(CommandContext<CommandSourceStack> c) {
        Member m = editable(player(c));
        if (m == null) return 0;
        AdminTools.addGems(m.roster, 1_000_000);
        AdminTools.addShells(m.roster, 100);
        AdminTools.unlockUpTo(m.roster, AdminTools.DUNGEONS);
        if (Plaza.get(m, "time_49") == 0) Plaza.set(m, "time_49", 2400);
        AdminTools.allCompanions(m.roster, 10);
        AdminTools.masterWeapons(m.loadout, CombatData.armory());
        m.hurry();
        AdminTools.allArmor(m.wardrobe);
        m.page = m.roster.unlocked / 5;
        try {
            guilds.addPoints(m.player.getUniqueId(), 100_000);
        } catch (java.io.UncheckedIOException error) {
            m.tell("<red>Nie udało się zapisać punktów gildii.");
        }
        store(m);
        m.tell(
                "<gold>Wszystko • +1 000 000 ◆, +100 000 ⚑, +100 skorupek, 50 lochów, wszyscy pomocnicy, bronie (poziom 20) i zbroje");
        return Command.SINGLE_SUCCESS;
    }

    /** The admin's own room on the plaza, alone, ready to open the test arena. */
    private int arena(CommandContext<CommandSourceStack> c, int dungeon) {
        Player p = player(c);
        Expedition room = rooms.get(p.getUniqueId());
        if (room == null || room.battle != null) {
            p.sendMessage(text("<yellow>Wejdź na plac Legend (/legendy) i dopiero wtedy otwórz arenę."));
            return 0;
        }
        room.practice(dungeon - 1);
        return Command.SINGLE_SUCCESS;
    }

    /** The fight for the crystal alone, from the plaza or from the test arena; 0 stays in the same dungeon. */
    private int siege(CommandContext<CommandSourceStack> c, int dungeon) {
        Player p = player(c);
        Expedition room = rooms.get(p.getUniqueId());
        if (room == null || room.battle != null && !room.practising()) {
            p.sendMessage(text("<yellow>Użyj na placu Legend (/legendy) albo na arenie testowej."));
            return 0;
        }
        room.practiceSiege(dungeon > 0 ? dungeon - 1 : room.battle == null ? 0 : room.battle.level);
        return Command.SINGLE_SUCCESS;
    }

    /** The fight with the boss of a lair alone: the dungeon is one of his region, the first if none is given. */
    private LiteralArgumentBuilder<CommandSourceStack> duel(Lair lair) {
        int first = 5 * lair.region + 1;
        return Commands.literal(lair.word)
                .executes(c -> duel(c, lair, first, null))
                .then(Commands.argument("loch", IntegerArgumentType.integer(first, first + 4))
                        .executes(c -> duel(c, lair, IntegerArgumentType.getInteger(c, "loch"), null))
                        .then(Commands.argument("popis", StringArgumentType.word())
                                .suggests((c, builder) -> {
                                    Duel.feats(lair).forEach(builder::suggest);
                                    return builder.buildFuture();
                                })
                                .executes(c -> duel(
                                        c,
                                        lair,
                                        IntegerArgumentType.getInteger(c, "loch"),
                                        StringArgumentType.getString(c, "popis")))));
    }

    /** Starts it from the plaza or from the test arena. */
    private int duel(CommandContext<CommandSourceStack> c, Lair lair, int dungeon, String feat) {
        Player p = player(c);
        Expedition room = rooms.get(p.getUniqueId());
        if (room == null || room.battle != null && !room.practising()) {
            p.sendMessage(text("<yellow>Użyj na placu Legend (/legendy) albo na arenie testowej."));
            return 0;
        }
        if (feat != null && !Duel.feats(lair).contains(feat)) {
            p.sendMessage(text("<yellow>Popisy do wyboru: " + String.join(", ", Duel.feats(lair))));
            return 0;
        }
        room.practiceDuel(dungeon - 1, feat);
        return Command.SINGLE_SUCCESS;
    }

    /** The test arena the admin is in, or null with a hint. */
    private Expedition arena(Player p) {
        Expedition room = rooms.get(p.getUniqueId());
        if (room == null || !room.practising()) {
            p.sendMessage(text("<yellow>Najpierw wejdź na arenę testową: /legendyadmin arena"));
            return null;
        }
        return room;
    }

    private int summon(CommandContext<CommandSourceStack> c, int count, int region) {
        Player p = player(c);
        Expedition room = arena(p);
        if (room == null) return 0;
        String kind = StringArgumentType.getString(c, "rodzaj");
        int zone = region > 0 ? region - 1 : room.battle.zone;
        Member m = members.get(p.getUniqueId());
        if (kind.equalsIgnoreCase("wszystkie")) {
            for (int role = 0; role < Pack.NAMES.length; role++) room.summon(m, 10 * zone + role, count);
            m.tell("<gold>Przyzwano wszystkie rodzaje ×" + count + " • kraina " + (zone + 1));
            return Command.SINGLE_SUCCESS;
        }
        int role = AdminTools.role(kind);
        if (role < 0) {
            m.tell("<red>Nie ma takiego rodzaju. Wybierz z podpowiedzi (Tab).");
            return 0;
        }
        room.summon(m, 10 * zone + role, count);
        m.tell("<gold>Przyzwano: " + Pack.NAMES[role] + " ×" + count + " • kraina " + (zone + 1));
        return Command.SINGLE_SUCCESS;
    }

    private int boss(CommandContext<CommandSourceStack> c, boolean mini) {
        Expedition room = arena(player(c));
        if (room == null) return 0;
        room.summonBoss(mini);
        return Command.SINGLE_SUCCESS;
    }

    private int solo(CommandContext<CommandSourceStack> c) {
        Player p = player(c);
        Expedition room = arena(p);
        if (room == null) return 0;
        room.toggleSolo();
        p.sendMessage(text(
                room.solo
                        ? "<yellow>Pomocnicy schowani • walczysz tylko bronią"
                        : "<green>Pomocnicy wracają do walki"));
        return Command.SINGLE_SUCCESS;
    }

    private int clear(CommandContext<CommandSourceStack> c) {
        Player p = player(c);
        Expedition room = arena(p);
        if (room == null) return 0;
        room.restArena();
        p.sendMessage(text("<gray>Arena wyczyszczona."));
        return Command.SINGLE_SUCCESS;
    }

    private int end(CommandContext<CommandSourceStack> c) {
        Expedition room = arena(player(c));
        if (room == null) return 0;
        room.finish("<gold>Koniec treningu");
        return Command.SINGLE_SUCCESS;
    }
}
