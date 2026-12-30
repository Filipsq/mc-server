package pl.mchosting.server.lowisko;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.StringJoiner;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Brings two players together who want to swap something, see {@link Barter}: one asks, the other one asks back, and both sit
 * before the same things. Whoever closes the window ends it, and nothing has changed.
 */
final class Barters implements Part, Listener {

    /** Ticks in which the other one can say yes. */
    private static final int WAITS = 60 * 20;

    /** Ticks in which the click at a player comes a second time, for what is in the hand. */
    private static final int SAME = 3;

    /** Ticks between two looks at whether everything is still there. */
    private static final int LOOK = 10;

    private record Invitation(UUID by, UUID to) {}

    /** Two players before the same things. */
    private final class Deal implements BarterWindow.Table {

        private final Barter barter;
        private final Player one;
        private final Player two;
        private BarterWindow first;
        private BarterWindow second;

        /** What the clock has changed in the windows since they were painted. */
        private int shown;

        private Deal(Player one, Journal ofOne, Player two, Journal ofTwo) {
            this.one = one;
            this.two = two;
            this.barter = new Barter(ofOne, ofTwo, Races.today());
            this.first = new BarterWindow(game, one, ofOne, this, barter.one, two.getName());
            this.second = new BarterWindow(game, two, ofTwo, this, barter.two, one.getName());
            this.shown = clock();
            first.open();
            second.open();
        }

        @Override
        public Barter barter() {
            return barter;
        }

        @Override
        public int now() {
            return Barters.this.now();
        }

        private boolean has(Player player) {
            return one.equals(player) || two.equals(player);
        }

        private boolean sits(Player player, BarterWindow window) {
            return player.isOnline()
                    && game.isPlaying(player.getUniqueId())
                    && player.getOpenInventory().getTopInventory().getHolder(false) == window;
        }

        private int clock() {
            return barter.seconds(now()).orElse(-1) * 4
                    + (barter.news(barter.one, now()) ? 2 : 0)
                    + (barter.news(barter.two, now()) ? 1 : 0);
        }

        @Override
        public void paint(BarterWindow clicked) {
            shown = clock();
            first = first.next(clicked == first);
            second = second.next(clicked == second);
        }

        @Override
        public void changed(BarterWindow clicked, Sound sound, float pitch) {
            hear(sound, pitch);
            paint(clicked);
        }

        private void hear(Sound sound, float pitch) {
            for (Player player : List.of(one, two)) {
                player.playSound(player, sound, SoundCategory.PLAYERS, 0.6f, pitch);
            }
        }

        /** Only the time goes on: everything lies where it was, so whoever clicks just now, to stop it say, is not too early. */
        private void goesOn() {
            int seconds = barter.seconds(now()).orElse(-1);
            if (seconds > 0) {
                hear(Sound.BLOCK_NOTE_BLOCK_HAT, 0.8f + 0.25f * (3 - seconds));
            }
            shown = clock();
            first = first.next(true);
            second = second.next(true);
        }

        /** False when it is over. */
        private boolean tick() {
            Player gone = !sits(one, first) ? one : !sits(two, second) ? two : null;
            if (gone != null) {
                ends(gone);
                return false;
            }
            if (now() % LOOK == 0 && barter.settle(now())) {
                paint(null);
                return true;
            }
            if (barter.due(now())) {
                if (barter.swap(now())) {
                    done();
                    return false;
                }
                paint(null);
            } else if (shown != clock()) {
                goesOn();
            }
            return true;
        }

        /** Somebody has closed the window. */
        private void ends(Player gone) {
            Player other = gone.equals(one) ? two : one;
            if (sits(other, gone.equals(one) ? second : first)) {
                other.closeInventory();
            }
            if (other.isOnline()) {
                other.sendMessage(Texts.text(
                        "<#ffd36b><nick> <white>kończy wymianę. Wszystko zostaje tak, jak było.", nick(gone)));
                other.playSound(other, Sound.BLOCK_WOODEN_DOOR_CLOSE, SoundCategory.PLAYERS, 0.6f, 1);
            }
            if (gone.isOnline()) {
                gone.sendMessage(Texts.text("<gray>Koniec wymiany. Wszystko zostaje tak, jak było."));
            }
        }

        private void done() {
            game.save(one, two);
            game.getLogger()
                    .info("Wymiana: " + one.getName() + " daje " + words(barter.one) + ", " + two.getName() + " daje "
                            + words(barter.two));
            one.closeInventory();
            two.closeInventory();
            tells(one, two, barter.one, barter.two);
            tells(two, one, barter.two, barter.one);
        }

        private void tells(Player player, Player other, Barter.Side gave, Barter.Side got) {
            player.sendMessage(Texts.text(
                    "<#ffc93c>⇄ <white>Wymiana z graczem <#ffd36b><nick></#ffd36b>. Dajesz: <#ff9a8a>" + words(gave)
                            + "</#ff9a8a>. Dostajesz: <#8df07e>" + words(got) + "</#8df07e>.",
                    nick(other)));
            game.cheers()
                    .say(
                            player,
                            "<#8df07e><b>Wymiana gotowa!",
                            "<white>Dostajesz: <#ffd36b>" + brief(got),
                            70,
                            got.animals().stream().anyMatch(Animal::rare) ? Cheers.Size.HUGE : Cheers.Size.BIG);
            Journal journal = gave.journal;
            got.fish().forEach(fish -> game.strays().landed(player, journal, fish));
        }
    }

    private final LowiskoPlugin game;

    /** Who has asked whom, and when. As long as a question stands, the same one is not asked again. */
    private final Map<Invitation, Integer> invitations = new HashMap<>();

    private final List<Deal> deals = new ArrayList<>();

    /** When somebody has clicked at another player. */
    private final Map<UUID, Integer> clicked = new HashMap<>();

    Barters(LowiskoPlugin game) {
        this.game = game;
    }

    private int now() {
        return game.getServer().getCurrentTick();
    }

    private static TagResolver nick(Player player) {
        return Placeholder.unparsed("nick", player.getName());
    }

    // ---------------------------------------------------------------- what somebody gives, in words

    /** "Piesek, Kotek ×2, 3 ryby, 5 000 muszelek". */
    static String words(Barter.Side side) {
        StringJoiner all = new StringJoiner(", ");
        side.animals().stream().distinct().forEach(animal -> all.add(animal.label + times(side.animals(), animal)));
        List<Catch> fish = side.fish();
        fish.stream().map(one -> Species.label(one.species())).distinct().forEach(label -> {
            long count = fish.stream()
                    .filter(one -> Species.label(one.species()).equals(label))
                    .count();
            all.add(label + (count > 1 ? " ×" + count : ""));
        });
        if (side.shells() > 0) {
            all.add(Words.shells(side.shells()));
        }
        return all.length() == 0 ? "nic" : all.toString();
    }

    private static String times(List<Animal> animals, Animal animal) {
        long count = animals.stream().filter(animal::equals).count();
        return count > 1 ? " ×" + count : "";
    }

    /** Short enough for one line on the screen. */
    static String brief(Barter.Side side) {
        StringJoiner all = new StringJoiner(", ");
        List<Animal> animals = side.animals();
        if (animals.size() > 2) {
            all.add(animals.size() + " " + Words.form(animals.size(), "zwierzaka", "zwierzaki", "zwierzaków"));
        } else {
            animals.stream().distinct().forEach(animal -> all.add(animal.label + times(animals, animal)));
        }
        List<Catch> fish = side.fish();
        if (fish.size() == 1) {
            all.add(Species.label(fish.getFirst().species()));
        } else if (!fish.isEmpty()) {
            all.add(fish.size() + " " + Words.form(fish.size(), "rybę", "ryby", "ryb"));
        }
        if (side.shells() > 0) {
            all.add(Words.shells(side.shells()));
        }
        return all.length() == 0 ? "nic, to prezent" : all.toString();
    }

    // ---------------------------------------------------------------- one asks, the other one asks back

    @Override
    public void tick() {
        deals.removeIf(deal -> !deal.tick());
        if (now() % 20 == 0) {
            invitations.values().removeIf(at -> now() - at > WAITS);
        }
    }

    @Override
    public void leave(Player player) {
        clicked.remove(player.getUniqueId());
        forget(player);
    }

    /** Whether somebody waits for an answer of this player. */
    boolean asked(Player player, Player by) {
        Integer at = invitations.get(new Invitation(by.getUniqueId(), player.getUniqueId()));
        return at != null && now() - at <= WAITS;
    }

    /** All questions of a player and to them are over. */
    private void forget(Player player) {
        UUID id = player.getUniqueId();
        invitations.keySet().removeIf(invitation -> invitation.by.equals(id) || invitation.to.equals(id));
    }

    /** Everybody one could swap something with. */
    List<Player> others(Player player) {
        return game.getServer().getOnlinePlayers().stream()
                .filter(other -> !other.equals(player) && game.isPlaying(other.getUniqueId()))
                .map(Player.class::cast)
                .toList();
    }

    /** Somebody wants to swap with another player. If that one has asked before, both sit down. */
    void ask(Player player, Player other) {
        if (player.equals(other)) {
            return;
        }
        if (!game.isPlaying(other.getUniqueId())) {
            player.sendMessage(Texts.text("<yellow><nick> nie łowi teraz ryb.", nick(other)));
            return;
        }
        if (game.rehearses(player) || game.rehearses(other)) {
            // What somebody has only to try the lessons must not come into the game.
            player.sendMessage(Texts.text("<yellow>W próbie samouczka nie ma wymiany."));
            return;
        }
        if (busy(player)) {
            player.sendMessage(Texts.text("<yellow>Najpierw skończ to, co robisz."));
            return;
        }
        if (asked(player, other)) {
            if (busy(other)) {
                player.sendMessage(Texts.text("<yellow><nick> robi teraz coś innego. Spróbuj za chwilę.", nick(other)));
            } else {
                sit(other, player);
            }
            return;
        }
        if (asked(other, player)) {
            player.sendMessage(Texts.text("<gray>Zaproszenie już poszło. Czekaj na odpowiedź.", nick(other)));
            return;
        }
        invitations.put(new Invitation(player.getUniqueId(), other.getUniqueId()), now());
        player.sendMessage(Texts.text(
                "<#ffc93c>⇄ <white>Zaproszenie do wymiany poszło do gracza <#ffd36b><nick></#ffd36b>. Ma minutę na odpowiedź.",
                nick(other)));
        player.playSound(player, Sound.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, 0.6f, 1.2f);
        Component yes = Texts.text("<#8df07e><b>[Kliknij, żeby zacząć]")
                .hoverEvent(Texts.text("<white>Wymiana zwierzaków, ryb i muszelek"))
                .clickEvent(ClickEvent.runCommand("/lowisko wymiana " + player.getName()));
        other.sendMessage(Texts.text(
                "<#ffc93c>⇄ <#ffd36b><b><nick></b></#ffd36b> <white>chce się z Tobą wymienić. <yes>",
                nick(player),
                Placeholder.component("yes", yes)));
        other.playSound(other, Sound.BLOCK_NOTE_BLOCK_BELL, SoundCategory.PLAYERS, 0.8f, 1.5f);
    }

    /** A fight, a race and another trade come first. */
    boolean busy(Player player) {
        return game.races().racing(player)
                || deals.stream().anyMatch(deal -> deal.has(player))
                || game.angler(player)
                        .filter(angler -> !angler.away() && !angler.busy())
                        .isEmpty();
    }

    private void sit(Player one, Player two) {
        Optional<Journal> first = game.journal(one);
        Optional<Journal> second = game.journal(two);
        if (first.isPresent() && second.isPresent()) {
            forget(one);
            forget(two);
            deals.add(new Deal(one, first.get(), two, second.get()));
        }
    }

    @EventHandler(ignoreCancelled = true)
    void onClick(PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();
        if (player.isSneaking()
                && event.getHand() == EquipmentSlot.HAND
                && event.getRightClicked() instanceof Player other
                && game.isPlaying(player.getUniqueId())) {
            event.setCancelled(true);
            clicked.put(player.getUniqueId(), now());
            ask(player, other);
        }
    }

    /** Whether the click of a player went to somebody else just now: then nothing else is done with it. */
    boolean asks(Player player) {
        return now() - clicked.getOrDefault(player.getUniqueId(), -SAME) < SAME;
    }

    @Override
    public boolean click(Player player, Journal journal, int slot) {
        return asks(player);
    }

    @Override
    public boolean hit(Player player, Journal journal, int slot) {
        return false;
    }

    /** The button in the window with the animals. */
    void open(Player player, Journal journal, Window before) {
        new PartnerWindow(game, player, journal, before).open();
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> commands() {
        return List.of(Commands.literal("wymiana")
                .executes(context -> {
                    Player player =
                            (Player) Objects.requireNonNull(context.getSource().getExecutor());
                    game.journal(player).ifPresentOrElse(journal -> open(player, journal, null), () -> outside(player));
                    return 1;
                })
                .then(Commands.argument("nick", StringArgumentType.word())
                        .suggests((context, builder) -> {
                            if (context.getSource().getExecutor() instanceof Player player) {
                                String typed = builder.getRemainingLowerCase();
                                others(player).stream()
                                        .map(Player::getName)
                                        .filter(name ->
                                                name.toLowerCase(Locale.ROOT).startsWith(typed))
                                        .forEach(builder::suggest);
                            }
                            return builder.buildFuture();
                        })
                        .executes(context -> {
                            Player player = (Player)
                                    Objects.requireNonNull(context.getSource().getExecutor());
                            Player other =
                                    game.getServer().getPlayerExact(StringArgumentType.getString(context, "nick"));
                            if (game.journal(player).isEmpty()) {
                                outside(player);
                            } else if (other == null) {
                                player.sendMessage(Texts.text("<yellow>Nie ma teraz takiego gracza."));
                            } else {
                                ask(player, other);
                            }
                            return 1;
                        })));
    }

    private static void outside(Player player) {
        player.sendMessage(Texts.text("<red>Najpierw wejdź na łowisko: <yellow>/lowisko"));
    }
}
