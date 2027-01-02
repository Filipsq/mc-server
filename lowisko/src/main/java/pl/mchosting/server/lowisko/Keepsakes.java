package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/**
 * Two things in the hotbar that bring a player away from everywhere while the right button is held: a small house to the own house, and
 * the bell to the port, or to the island they have chosen in the {@link TravelWindow}. What they cost is what the tug takes: out on the
 * sea with fish on board a part of them, else nothing.
 */
final class Keepsakes implements Part, Listener {

    /** Ticks between two looks at what lies in the hotbar. */
    private static final int LOOK = 20;

    /** How many parts the line above the hotbar has. */
    private static final int PARTS = 24;

    /** So many pictures, one for every tick, show the bell swinging to both sides, or two hops of the house. */
    static final int PICTURES = 20;

    /** One player who holds one of them; {@code gone} when they are there already and only the button is still down. */
    private static final class Holding {
        private final Keepsake thing;
        private final Hold hold;
        private boolean gone;

        /** The picture of the thing in the hand, from 1 on, see {@code resourcepack/lowisko_returns.py}. */
        private int picture = 1;

        private Holding(Keepsake thing, int now) {
            this.thing = thing;
            this.hold = new Hold(thing.ticks, now);
        }
    }

    /** On a player: the ways to the other islands are paid with mcoins, see {@link Travel}. Nothing takes that away again. */
    static final NamespacedKey PAID = new NamespacedKey("lowisko", "podroze");

    /** So near to the pier of an island one is there already. */
    private static final double THERE = 48;

    private final LowiskoPlugin game;
    private final Map<UUID, Holding> holding = new HashMap<>();

    /** Where the bell of a player goes the next time, if that is not the port. */
    private final Map<UUID, Island> chosen = new HashMap<>();

    private int now;

    Keepsakes(LowiskoPlugin game) {
        this.game = game;
    }

    /** Whether a player holds one right now: then the line above the hotbar is taken. */
    boolean holds(Player player) {
        return holding.containsKey(player.getUniqueId());
    }

    @Override
    public void tick() {
        now++;
    }

    @Override
    public void join(Player player, Journal journal) {
        if (!game.rehearses(player)) {
            // The journal goes with every full reset, and what was paid with mcoins does not.
            if (player.getPersistentDataContainer().has(PAID)) {
                journal.travels = Optional.of(Travel.Paid.MCOINY);
            } else if (journal.travels.filter(Travel.Paid.MCOINY::equals).isPresent()) {
                note(player);
            }
        }
        lay(player, journal);
    }

    private static void note(Player player) {
        player.getPersistentDataContainer().set(PAID, PersistentDataType.BOOLEAN, true);
    }

    @Override
    public void tick(Player player, Journal journal) {
        if ((now + player.getEntityId()) % LOOK == 0) {
            lay(player, journal);
        }
        Holding held = holding.get(player.getUniqueId());
        if (held != null) {
            hold(player, journal, held);
            held.picture = held.picture % PICTURES + 1;
            lay(player, journal);
        }
    }

    @Override
    public void leave(Player player) {
        holding.remove(player.getUniqueId());
        chosen.remove(player.getUniqueId());
    }

    // ---------------------------------------------------------------- in the hotbar

    private void lay(Player player, Journal journal) {
        for (Keepsake thing : Keepsake.values()) {
            thing.slot(journal).ifPresent(slot -> {
                ItemStack item = item(thing, goal(player, thing), Travel.owned(journal), picture(player, thing));
                if (!item.equals(player.getInventory().getItem(slot))) {
                    player.getInventory().setItem(slot, item);
                }
            });
        }
    }

    /** Which picture of a thing is to be seen: it moves only while its button is held, and 0 is the thing at rest. */
    private int picture(Player player, Keepsake thing) {
        Holding held = holding.get(player.getUniqueId());
        return held == null || held.gone || held.thing != thing ? 0 : held.picture;
    }

    private ItemStack item(Keepsake thing, Travel.Stop goal, boolean travels, int picture) {
        boolean pack = game.getServer().isResourcePackRequired();
        boolean home = thing == Keepsake.HOME;
        // Nothing that does something by itself when it is used.
        ItemStack item = ItemStack.of(Material.CLOCK);
        item.editMeta(meta -> {
            meta.setItemModel(
                    pack
                            ? new NamespacedKey("mchosting", home ? "lowisko/powrot_dom" : "lowisko/powrot_dzwon")
                            : NamespacedKey.minecraft(home ? "campfire" : "bell"));
            if (picture > 0) {
                var data = meta.getCustomModelDataComponent();
                data.setFloats(List.of((float) picture));
                meta.setCustomModelDataComponent(data);
            }
            meta.customName(Texts.item(home ? "<#8fe9ff><b>Powrót do domu" : "<#ffc93c><b>Dzwon do " + goal.to()));
            List<Component> lore = new ArrayList<>(List.of(
                    Texts.item("<white>Przytrzymaj prawy przycisk."),
                    Texts.item("<gray>Po " + Math.ceilDiv(thing.ticks, 20)
                            + (home ? " sekundach jesteś w domu." : " sekundach jesteś na miejscu.")),
                    Texts.item(
                            home
                                    ? "<gray>Działa z każdego miejsca."
                                    : travels
                                            ? "<gray>Krótkie kliknięcie: <white>wybierz wyspę."
                                            : "<gray>Lewy przycisk: <white>inne wyspy.")));
            if (!home) {
                lore.add(Texts.item("<yellow>Kliknij go w ekwipunku<white>: wszystkie wyspy"));
            }
            meta.lore(lore);
        });
        return item;
    }

    /** Where a thing brings a player now. */
    private Travel.Stop goal(Player player, Keepsake thing) {
        return thing == Keepsake.HOME
                ? Travel.Stop.DOM
                : Travel.Stop.of(chosen.getOrDefault(player.getUniqueId(), Island.PORT));
    }

    // ---------------------------------------------------------------- where to

    /** Which of the places a player is at, on their feet. */
    Optional<Travel.Stop> here(Player player) {
        if (game.homes().athome(player)) {
            return Optional.of(Travel.Stop.DOM);
        }
        Location at = player.getLocation();
        if (game.boats().aboard(player) || Lagoon.here(at.getX())) {
            return Optional.empty();
        }
        if (Island.PORT.away(at.getX(), at.getZ()) < Lesson.PORT) {
            return Optional.of(Travel.Stop.PORT);
        }
        return Arrays.stream(Travel.Stop.values())
                .filter(stop -> stop.island != null)
                .filter(stop -> {
                    Isle.Dock pier = Ports.pier(stop.island);
                    return Math.hypot(pier.x() - at.getX(), pier.z() - at.getZ()) < THERE;
                })
                .findFirst();
    }

    /** A player has chosen a place: what brings them there is in their hand, and they only have to hold the button. */
    void choose(Player player, Journal journal, Travel.Stop stop) {
        if (stop.island != null) {
            chosen.put(player.getUniqueId(), stop.island);
        }
        lay(player, journal);
        Keepsake thing = stop.island == null ? Keepsake.HOME : Keepsake.BELL;
        thing.slot(journal).ifPresent(slot -> {
            player.getInventory().setHeldItemSlot(slot);
            game.boats().tell(player, "<white>Przytrzymaj <yellow>prawy przycisk<white>: do " + stop.to());
        });
    }

    /** Pays the ways to the other islands with mcoins. */
    boolean buy(Player player, Journal journal) {
        if (!Travel.offered(journal) || game.rehearses(player) || !Mint.pays(game, player, Travel.MCOINS)) {
            return false;
        }
        journal.travels = Optional.of(Travel.Paid.MCOINY);
        note(player);
        game.save(player);
        game.getLogger().info("Podróże: " + player.getName() + " kupuje za " + Mint.words(Travel.MCOINS));
        return true;
    }

    // ---------------------------------------------------------------- the button

    @Override
    public boolean click(Player player, Journal journal, int slot) {
        Optional<Keepsake> thing = Keepsake.in(journal, slot);
        thing.ifPresent(each -> press(player, journal, each));
        return thing.isPresent();
    }

    @Override
    public boolean hit(Player player, Journal journal, int slot) {
        if (Keepsake.in(journal, slot).isEmpty()) {
            return false;
        }
        if (!holds(player)) {
            if (Keepsake.in(journal, slot).filter(Keepsake.BELL::equals).isPresent()
                    && !game.lessons().guides(player)) {
                TravelWindow.of(game, player, journal).open();
            } else {
                game.boats().tell(player, "<white>Przytrzymaj <yellow>prawy przycisk<white> myszki.");
            }
        }
        return true;
    }

    /** Whoever holds one looks somewhere, and nobody there is meant by it. */
    @EventHandler(priority = EventPriority.LOWEST)
    void onUse(PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();
        game.journal(player)
                .flatMap(journal -> Keepsake.in(journal, player.getInventory().getHeldItemSlot()))
                .ifPresent(thing -> {
                    event.setCancelled(true);
                    if (event.getHand() == EquipmentSlot.HAND) {
                        press(player, game.journal(player).orElseThrow(), thing);
                    }
                });
    }

    private void press(Player player, Journal journal, Keepsake thing) {
        Holding held = holding.get(player.getUniqueId());
        if (held != null && held.thing == thing) {
            held.hold.click(now);
            return;
        }
        Optional<String> reason = reason(player, thing);
        if (reason.isPresent()) {
            if (thing == Keepsake.HOME
                    && busy(player).isEmpty()
                    && !game.lessons().stays(player)) {
                // There already: the click is for the house.
                game.homes().window(player);
                return;
            }
            game.boats().tell(player, reason.get());
            return;
        }
        holding.put(player.getUniqueId(), new Holding(thing, now));
        show(player, journal, holding.get(player.getUniqueId()));
    }

    /** Why it does not work now. */
    private Optional<String> reason(Player player, Keepsake thing) {
        Travel.Stop goal = goal(player, thing);
        return busy(player)
                .or(() -> here(player).filter(goal::equals).map(there -> switch (there) {
                    case DOM -> "<white>Jesteś już w domu.";
                    case PORT -> "<white>Jesteś już w Porcie.";
                    default -> "<white>Jesteś już na miejscu.";
                }));
    }

    /** What a player has to finish first. */
    private Optional<String> busy(Player player) {
        if (game.angler(player)
                .filter(angler -> !angler.busy() && !angler.away())
                .isEmpty()) {
            return Optional.of("<yellow>Najpierw wyciągnij rybę.");
        }
        if (game.races().racing(player)) {
            return Optional.of("<yellow>Najpierw dokończ wyścig.");
        }
        if (game.thieves().busy(player)) {
            return Optional.of("<yellow>Najpierw dokończ wyścig o rybę.");
        }
        if (game.boats().below(player)) {
            return Optional.of("<#8fe9ff>Najpierw wypłyń na górę: <white>spacja");
        }
        if (game.boats().fights(player)) {
            return Optional.of("<yellow>Poczekaj chwilę. <white>Ktoś na pokładzie walczy z rybą.");
        }
        return Optional.empty();
    }

    private void hold(Player player, Journal journal, Holding held) {
        if (held.hold.released(now)) {
            holding.remove(player.getUniqueId());
            if (held.gone) {
                // Not while the button is down: it would throw the line.
                player.getInventory().setHeldItemSlot(Hotbar.ROD);
            } else if (held.thing == Keepsake.BELL && held.hold.brief() && Travel.owned(journal)) {
                TravelWindow.of(game, player, journal).open();
            } else {
                game.boats().tell(player, "<white>Trzymaj <yellow>prawy przycisk<white> do końca.");
            }
            return;
        }
        if (held.gone) {
            return;
        }
        boolean other = Keepsake.in(journal, player.getInventory().getHeldItemSlot())
                .filter(held.thing::equals)
                .isEmpty();
        Optional<String> reason = other ? Optional.of("") : reason(player, held.thing);
        if (reason.isPresent()) {
            holding.remove(player.getUniqueId());
            game.boats().tell(player, reason.get());
            return;
        }
        if (held.hold.done(now) < 1) {
            show(player, journal, held);
            return;
        }
        held.gone = true;
        player.sendActionBar(Texts.text(""));
        switch (held.thing) {
            case HOME -> game.homes().back(player, () -> game.boats().pay(player, journal));
            case BELL -> {
                Island to = goal(player, held.thing).island;
                chosen.remove(player.getUniqueId());
                game.boats().ring(player, to, () -> game.boats().pay(player, journal));
            }
        }
    }

    /** Whoever holds it sees how long it still takes, and everybody around sees that somebody is about to go. */
    private void show(Player player, Journal journal, Holding held) {
        double done = held.hold.done(now);
        int since = (int) Math.round(done * held.thing.ticks);
        if (since % 2 == 0) {
            int full = (int) Math.round(done * PARTS);
            String colour = String.format("<#%06x>", held.thing.colour);
            int due = game.boats().due(player, journal);
            player.sendActionBar(Texts.text(colour
                    + "<b>Do " + goal(player, held.thing).to() + "</b> "
                    + "|".repeat(full) + "<#3b4d5e>" + "|".repeat(PARTS - full)
                    + " <white>" + held.hold.seconds(now) + " s"
                    + (due == 0
                            ? ""
                            : " <gray>(holownik weźmie " + due + " " + Words.form(due, "rybę", "ryby", "ryb") + ")")));
            double angle = since * 0.35;
            Location at = player.getLocation();
            for (int side = 0; side < 2; side++) {
                double turn = angle + side * Math.PI;
                player.getWorld()
                        .spawnParticle(
                                Particle.DUST,
                                at.getX() + Math.cos(turn) * 0.9,
                                at.getY() + 0.1 + 2.1 * done,
                                at.getZ() + Math.sin(turn) * 0.9,
                                1,
                                new Particle.DustOptions(Color.fromRGB(held.thing.colour), 1.1f));
            }
        }
        if (since % 20 == 0) {
            Sounds.returns(player, held.thing == Keepsake.BELL, done);
        }
    }
}
