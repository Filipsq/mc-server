package pl.mchosting.server.lowy;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import java.util.Optional;
import java.util.function.BiConsumer;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/** {@code /lowy} for players and {@code /lowyadmin} for staff. */
final class LowyCommands {

    static final String ADMIN_PERMISSION = "mchosting.lowy.admin";
    private static final String AMOUNT = "ile";

    private final Plugin plugin;
    private final HuntGame game;
    private final Menus menus;
    /** {@code /lowy dodatki} opens the shop of the extras for shots; messages in the chat link to it. */
    static final String EXTRAS = "dodatki";

    private final McoinShop shop;
    private final Tutorial tutorial;

    LowyCommands(Plugin plugin, HuntGame game, Menus menus, McoinShop shop, Tutorial tutorial) {
        this.plugin = plugin;
        this.game = game;
        this.menus = menus;
        this.shop = shop;
        this.tutorial = tutorial;
    }

    LiteralCommandNode<CommandSourceStack> play() {
        return Commands.literal("lowy")
                .requires(source -> source.getExecutor() instanceof Player)
                .executes(context -> {
                    Player player = (Player) context.getSource().getExecutor();
                    if (game.playing(player)) {
                        game.hunter(player).ifPresent(hunter -> menus.main(player, hunter));
                    } else {
                        game.enter(player, true);
                    }
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.literal("skrzynki").executes(context -> {
                    Player player = (Player) context.getSource().getExecutor();
                    if (!game.playing(player)) {
                        player.sendMessage(Text.text("<gray>Skrzynki otworzysz w grze: wpisz <white>/lowy</white>."));
                        return 0;
                    }
                    game.hunter(player).ifPresent(hunter -> shop.crates(player, hunter, Optional.empty()));
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal(EXTRAS).executes(context -> {
                    Player player = (Player) context.getSource().getExecutor();
                    if (!game.playing(player)) {
                        player.sendMessage(
                                Text.text("<gray>Dodatki do strzału są w grze: wpisz <white>/lowy</white>."));
                        return 0;
                    }
                    game.hunter(player)
                            .ifPresent(hunter -> shop.extras(player, hunter, back -> menus.mcoinShop(back, hunter)));
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("klasy").executes(context -> {
                    Player player = (Player) context.getSource().getExecutor();
                    if (!game.playing(player)) {
                        player.sendMessage(Text.text("<gray>Klasy łowców są w grze: wpisz <white>/lowy</white>."));
                        return 0;
                    }
                    game.hunter(player)
                            .ifPresent(hunter ->
                                    shop.classes(player, hunter, Optional.of(back -> menus.mcoinShop(back, hunter))));
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("samouczek")
                        .executes(context -> tutorialCommand(context.getSource(), false))
                        .then(Commands.literal("pomin")
                                .executes(context -> tutorialCommand(context.getSource(), true))))
                .then(Commands.literal("muzyka")
                        .executes(context -> music(context.getSource(), null))
                        .then(Commands.literal("wylacz").executes(context -> music(context.getSource(), true)))
                        .then(Commands.literal("wlacz").executes(context -> music(context.getSource(), false))))
                .then(Commands.literal("wyjdz").executes(context -> {
                    Player player = (Player) context.getSource().getExecutor();
                    if (game.playing(player)) {
                        game.leave(player);
                    } else {
                        player.sendMessage(Text.text("<gray>Nie grasz teraz w Łowców Okazów."));
                    }
                    return Command.SINGLE_SUCCESS;
                }))
                .build();
    }

    /** {@code /lowy muzyka [wylacz|wlacz]}; without an argument it toggles. */
    private int music(CommandSourceStack source, Boolean off) {
        Player player = (Player) source.getExecutor();
        boolean mute = off != null ? off : !RollMusic.muted(player);
        RollMusic.setMuted(player, mute);
        player.sendMessage(Text.text(
                mute
                        ? "<gray>Muzyka w Łowcach <red>wyłączona</red>. Włączysz ją: <white>/lowy muzyka wlacz</white>."
                        : "<gray>Muzyka w Łowcach <green>włączona</green>."));
        return Command.SINGLE_SUCCESS;
    }

    private int tutorialCommand(CommandSourceStack source, boolean skip) {
        Player player = (Player) source.getExecutor();
        if (!game.playing(player)) {
            player.sendMessage(Text.text("<gray>Samouczek działa w grze: wpisz <white>/lowy</white>."));
            return 0;
        }
        game.hunter(player).ifPresent(hunter -> {
            if (skip) {
                tutorial.skip(player, hunter);
            } else {
                tutorial.restart(player, hunter);
            }
        });
        return Command.SINGLE_SUCCESS;
    }

    /** {@code /handel <nick>}, {@code /handel akceptuj}, {@code /handel anuluj}: trading animals. */
    LiteralCommandNode<CommandSourceStack> trade(Trading trading) {
        return Commands.literal("handel")
                .requires(source -> source.getExecutor() instanceof Player)
                .executes(context -> {
                    context.getSource()
                            .getSender()
                            .sendMessage(Text.text("<gray>Wpisz <white>/handel [nick]</white>, aby wymienić się"
                                    + " zwierzętami z innym graczem."));
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.literal("akceptuj").executes(context -> {
                    trading.accept((Player) context.getSource().getExecutor());
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("anuluj").executes(context -> {
                    trading.cancel((Player) context.getSource().getExecutor());
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.argument("gracz", ArgumentTypes.player()).executes(context -> {
                    Player player = (Player) context.getSource().getExecutor();
                    Player other = context.getArgument("gracz", PlayerSelectorArgumentResolver.class)
                            .resolve(context.getSource())
                            .getFirst();
                    trading.ask(player, other);
                    return Command.SINGLE_SUCCESS;
                }))
                .build();
    }

    LiteralCommandNode<CommandSourceStack> admin() {
        return Commands.literal("lowyadmin")
                .requires(source ->
                        source.getSender().hasPermission(ADMIN_PERMISSION) && source.getExecutor() instanceof Player)
                .then(Commands.literal("generuj").executes(this::generate))
                .then(Commands.literal("monety")
                        .then(Commands.argument(AMOUNT, StringArgumentType.word())
                                .executes(this::giveCoins)))
                .then(cheat("zasieg", (hunter, amount) -> hunter.addRange(amount)))
                .then(Commands.literal("klucz")
                        .then(Commands.argument("skrzynka", StringArgumentType.word())
                                .suggests((context, builder) -> {
                                    shop.config().crates().forEach(crate -> builder.suggest(crate.id()));
                                    return builder.buildFuture();
                                })
                                .then(Commands.argument(AMOUNT, IntegerArgumentType.integer(1))
                                        .executes(this::giveKeys))))
                .then(Commands.literal("przeladuj").executes(context -> {
                    Player player = (Player) context.getSource().getExecutor();
                    shop.reload().thenAccept(problems -> {
                        if (problems.isEmpty()) {
                            player.sendMessage(Text.text("<green>Wczytano " + McoinShop.FILE + ": skrzynki "
                                    + shop.config().crates().size() + "."));
                        } else {
                            player.sendMessage(Text.text("<yellow>Wczytano " + McoinShop.FILE + ", błędy: "
                                    + problems.size() + " (szczegóły w konsoli)."));
                        }
                    });
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("wydarzenie").executes(context -> {
                    Player player = (Player) context.getSource().getExecutor();
                    player.sendMessage(game.startEvent(player)
                            .map(event -> Text.text("<yellow>Zaczyna się: <white>" + event.title() + "</white>."))
                            .orElseGet(() -> Text.text("<red>Wejdź na podest albo w tryb celownika. Jeśli tam jesteś,"
                                    + " wydarzenie w tej krainie już trwa.")));
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("reset").executes(context -> {
                    Player player = (Player) context.getSource().getExecutor();
                    boolean wasPlaying = game.playing(player);
                    if (wasPlaying) {
                        game.quit(player);
                    }
                    game.store().reset(player.getUniqueId());
                    if (wasPlaying) {
                        game.enter(player, false);
                    }
                    player.sendMessage(Text.text("<yellow>Twoja gra zaczyna się od nowa."));
                    return Command.SINGLE_SUCCESS;
                }))
                .build();
    }

    private int giveCoins(CommandContext<CommandSourceStack> context) {
        Player player = (Player) context.getSource().getExecutor();
        String digits = StringArgumentType.getString(context, AMOUNT);
        if (!digits.matches("[0-9]+") || digits.chars().allMatch(c -> c == '0')) {
            player.sendMessage(Text.text("<red>Podaj dodatnią liczbę całkowitą."));
            return 0;
        }
        var amount = new java.math.BigInteger(digits);
        var hunter = game.hunter(player);
        if (hunter.isEmpty()) {
            player.sendMessage(Text.text("<red>Nie masz wczytanej gry."));
            return 0;
        }
        hunter.get().addMoney(amount);
        player.sendMessage(Text.text("<yellow>Dodano " + Text.coins(amount) + "."));
        return Command.SINGLE_SUCCESS;
    }

    private com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> cheat(
            String name, BiConsumer<Hunter, Long> change) {
        return Commands.literal(name)
                .then(Commands.argument(AMOUNT, LongArgumentType.longArg(1)).executes(context -> {
                    Player player = (Player) context.getSource().getExecutor();
                    long amount = LongArgumentType.getLong(context, AMOUNT);
                    game.hunter(player)
                            .ifPresentOrElse(
                                    hunter -> {
                                        change.accept(hunter, amount);
                                        player.sendMessage(Text.text("<yellow>Dodano " + Text.number(amount) + "."));
                                    },
                                    () -> player.sendMessage(Text.text("<red>Nie masz wczytanej gry.")));
                    return Command.SINGLE_SUCCESS;
                }));
    }

    /** {@code /lowyadmin klucz <skrzynka> <ile>}: gives yourself keys, for testing the wheel. */
    private int giveKeys(CommandContext<CommandSourceStack> context) {
        Player player = (Player) context.getSource().getExecutor();
        String crateId = StringArgumentType.getString(context, "skrzynka");
        int amount = IntegerArgumentType.getInteger(context, AMOUNT);
        if (shop.config().crate(crateId).isEmpty()) {
            player.sendMessage(Text.text("<red>Nie ma takiej skrzyni w " + McoinShop.FILE + "."));
            return 0;
        }
        game.hunter(player)
                .ifPresentOrElse(
                        hunter -> {
                            hunter.addKeys(crateId, amount);
                            player.sendMessage(Text.text("<yellow>Dodano kluczy: " + amount + "."));
                        },
                        () -> player.sendMessage(Text.text("<red>Nie masz wczytanej gry.")));
        return Command.SINGLE_SUCCESS;
    }

    private int generate(CommandContext<CommandSourceStack> context) {
        Player player = (Player) context.getSource().getExecutor();
        if (!game.startRebuild()) {
            player.sendMessage(Text.text("<red>Mapa już się buduje, poczekaj chwilę."));
            return 0;
        }
        World world = game.gameWorld().create();
        // Every copy of the map that exists is rebuilt, so all of them have the newest map.
        int copies = Math.max(1, game.gameWorld().arenas());
        player.sendMessage(Text.text("<yellow>Buduję mapę Łowców Okazów w świecie <white>" + GameWorld.NAME
                + "</white> (kopie: " + copies + "). Najpierw usuwam starą, to potrwa do pół minuty."));
        buildCopy(world, 0, copies, () -> {
            game.gameWorld().markBuilt(copies);
            game.open();
            player.sendMessage(Text.text("<green>Gotowe! Gracze wchodzą przez <white>/lowy</white>."));
            if (player.isOnline()) {
                game.enter(player, true);
            }
        });
        return Command.SINGLE_SUCCESS;
    }

    private void buildCopy(World world, int index, int copies, Runnable done) {
        if (index >= copies) {
            done.run();
            return;
        }
        int offset = Layout.arenaOffset(index);
        // Clear first: an older map may have had blocks where the new one has none.
        MapBuilder.clear(
                plugin,
                world,
                offset,
                () -> MapBuilder.build(plugin, world, offset, () -> buildCopy(world, index + 1, copies, done)));
    }
}
