package pl.mchosting.server.lowisko;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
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

/**
 * Two things in the hotbar that bring a player back from everywhere while the right button is held: a small house to the own house, and
 * the bell to the port. What they cost is what the tug takes: out on the sea with fish on board a part of them, else nothing.
 */
final class Keepsakes implements Part, Listener {

    /** Ticks between two looks at what lies in the hotbar. */
    private static final int LOOK = 20;

    /** How many parts the line above the hotbar has. */
    private static final int PARTS = 24;

    /** One player who holds one of them; {@code gone} when they are there already and only the button is still down. */
    private static final class Holding {
        private final Keepsake thing;
        private final Hold hold;
        private boolean gone;

        private Holding(Keepsake thing, int now) {
            this.thing = thing;
            this.hold = new Hold(thing.ticks, now);
        }
    }

    private final LowiskoPlugin game;
    private final Map<UUID, Holding> holding = new HashMap<>();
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
        lay(player, journal);
    }

    @Override
    public void tick(Player player, Journal journal) {
        if ((now + player.getEntityId()) % LOOK == 0) {
            lay(player, journal);
        }
        Holding held = holding.get(player.getUniqueId());
        if (held != null) {
            hold(player, journal, held);
        }
    }

    @Override
    public void leave(Player player) {
        holding.remove(player.getUniqueId());
    }

    // ---------------------------------------------------------------- in the hotbar

    private void lay(Player player, Journal journal) {
        for (Keepsake thing : Keepsake.values()) {
            thing.slot(journal).ifPresent(slot -> {
                ItemStack item = item(thing);
                if (!item.equals(player.getInventory().getItem(slot))) {
                    player.getInventory().setItem(slot, item);
                }
            });
        }
    }

    private ItemStack item(Keepsake thing) {
        boolean pack = game.getServer().isResourcePackRequired();
        // Nothing that does something by itself when it is used.
        ItemStack item = ItemStack.of(Material.CLOCK);
        item.editMeta(meta -> {
            meta.setItemModel(
                    pack
                            ? new NamespacedKey(
                                    "mchosting", thing == Keepsake.HOME ? "lowisko/powrot_dom" : "lowisko/powrot_dzwon")
                            : NamespacedKey.minecraft(thing == Keepsake.HOME ? "campfire" : "bell"));
            meta.customName(
                    Texts.item(thing == Keepsake.HOME ? "<#8fe9ff><b>Powrót do domu" : "<#ffc93c><b>Dzwon do Portu"));
            meta.lore(List.of(
                    Texts.item("<white>Przytrzymaj prawy przycisk."),
                    Texts.item(
                            thing == Keepsake.HOME
                                    ? "<gray>Po 3 sekundach jesteś w domu."
                                    : "<gray>Po 7 sekundach jesteś w Porcie."),
                    Texts.item("<gray>Działa z każdego miejsca.")));
        });
        return item;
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
            game.boats().tell(player, "<white>Przytrzymaj <yellow>prawy przycisk<white> myszki.");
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
            game.boats().tell(player, reason.get());
            return;
        }
        holding.put(player.getUniqueId(), new Holding(thing, now));
        show(player, journal, holding.get(player.getUniqueId()));
    }

    /** Why it does not work now. */
    private Optional<String> reason(Player player, Keepsake thing) {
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
        Location at = player.getLocation();
        return switch (thing) {
            case HOME -> game.homes().athome(player) ? Optional.of("<white>Jesteś już w domu.") : Optional.empty();
            case BELL ->
                !game.boats().aboard(player)
                                && !Lagoon.here(at.getX())
                                && Island.PORT.away(at.getX(), at.getZ()) < Lesson.PORT
                        ? Optional.of("<white>Jesteś już w Porcie.")
                        : Optional.empty();
        };
    }

    private void hold(Player player, Journal journal, Holding held) {
        if (held.hold.released(now)) {
            holding.remove(player.getUniqueId());
            if (held.gone) {
                // Not while the button is down: it would throw the line.
                player.getInventory().setHeldItemSlot(Hotbar.ROD);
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
                game.boats().pay(player, journal);
                game.boats().ring(player);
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
                    + "<b>" + held.thing.label + "</b> "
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
