package pl.mchosting.server.lowy;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.random.RandomGenerator;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.title.Title;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

/**
 * Opening a crate with a key: a ring of rewards in a chest menu with a lit field running around it, slower
 * and slower, until it stops on the reward. The reward is drawn first ({@link Crate#roll}); the
 * wheel only shows it. Closing the menu or leaving the server gives the reward at once, so a
 * crate is never lost. Main thread only.
 */
final class CrateWheel implements Listener {

    /** The ring in a 5-row chest, clockwise from the top left corner. */
    static final int[] RING = {0, 1, 2, 3, 4, 5, 6, 7, 8, 17, 26, 35, 44, 43, 42, 41, 40, 39, 38, 37, 36, 27, 18, 9};

    private static final int ROWS = 5;
    private static final int CENTER = 22;
    private static final int POINTER = 13;
    /** Rewards rarer than this are announced to everyone. */
    private static final double ANNOUNCE_BELOW = 0.01;

    private static final Sound TICK = sound("block.note_block.hat", 0.6f);
    private static final Sound WIN = sound("entity.player.levelup", 1.0f);
    private static final Sound BIG_WIN = sound("ui.toast.challenge_complete", 1.0f);

    private final Plugin plugin;
    private final RandomGenerator random;
    private final CrateShow show;
    private final CrateRoll roll;
    private final Map<UUID, Spin> spins = new HashMap<>();

    CrateWheel(Plugin plugin, RandomGenerator random, CrateShow show, CrateRoll roll) {
        this.plugin = plugin;
        this.random = random;
        this.show = show;
        this.roll = roll;
    }

    /** Whether a crate of the player is still opening, on the wheel or in the world. */
    boolean spinning(Player player) {
        return spins.containsKey(player.getUniqueId()) || show.running(player) || roll.running(player);
    }

    /**
     * Uses one key and opens the crate on its spot on the square: the strip of rewards over it,
     * then the 3D chest; without the resource pack the wheel spins. False if the player has no key.
     */
    boolean openAt(Player player, Hunter hunter, Crate crate, CrateStands.Stand stand) {
        if (spinning(player) || !hunter.takeKey(crate.id())) {
            return false;
        }
        if (CrateShow.available(player.getServer())) {
            roll.start(player, hunter, crate, stand.ground(), stand.parts());
        } else {
            spin(player, hunter, crate);
        }
        return true;
    }

    /**
     * Uses one key and opens the crate: as a 3D chest in the world when every player has the
     * resource pack, else on the wheel. False if the player has no key to this crate.
     */
    boolean open(Player player, Hunter hunter, Crate crate) {
        if (spinning(player) || !hunter.takeKey(crate.id())) {
            return false;
        }
        if (CrateShow.available(player.getServer())) {
            show.start(player, hunter, crate, crate.roll(random));
        } else {
            spin(player, hunter, crate);
        }
        return true;
    }

    /** Spins the wheel of {@code crate}, already paid for by the caller (the banker's wheel). */
    void spin(Player player, Hunter hunter, Crate crate) {
        Crate.Entry won = crate.roll(random);
        WheelPlan plan = WheelPlan.plan(crate, won.reward(), RING.length, random);
        Spin spin = new Spin(player, hunter, crate, won, plan);
        spins.put(player.getUniqueId(), spin);
        spin.start();
    }

    /** Gives the reward of a running spin now (the player closed the menu or left). */
    void finish(Player player) {
        Spin spin = spins.get(player.getUniqueId());
        if (spin != null) {
            spin.finish(false);
        }
    }

    /** Server stopping: every running spin gives its reward. */
    void finishAll() {
        List.copyOf(spins.values()).forEach(spin -> spin.finish(false));
        roll.finishAll();
        show.finishAll();
    }

    /** Before the game saves and forgets the player. */
    @EventHandler(priority = EventPriority.LOWEST)
    void onQuit(PlayerQuitEvent event) {
        finish(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void onClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player && event.getInventory().getHolder(false) instanceof Menu menu) {
            Spin spin = spins.get(player.getUniqueId());
            if (spin != null && spin.menu == menu) {
                spin.finish(false);
            }
        }
    }

    private final class Spin {

        private final Player player;
        private final Hunter hunter;
        private final Crate crate;
        private final Crate.Entry won;
        private final WheelPlan plan;
        private final Menu menu;
        private BukkitTask task;
        private int step;
        private int wait;
        private boolean done;

        Spin(Player player, Hunter hunter, Crate crate, Crate.Entry won, WheelPlan plan) {
            this.player = player;
            this.hunter = hunter;
            this.crate = crate;
            this.won = won;
            this.plan = plan;
            this.menu = new Menu(
                    ROWS,
                    WindowGlyphs.dynamicTitle(
                            player.getServer(), WindowGlyphs.Window.KOLO, Text.text(crate.displayName())));
        }

        void start() {
            Inventory inventory = menu.getInventory();
            ItemStack filler = Menus.icon(Material.BLACK_STAINED_GLASS_PANE, " ", List.of());
            for (int slot = 0; slot < inventory.getSize(); slot++) {
                menu.set(slot, filler);
            }
            for (int i = 0; i < RING.length; i++) {
                menu.set(RING[i], CrateLook.rewardItem(crate, plan.fields().get(i)));
            }
            menu.set(
                    POINTER,
                    Menus.icon(Material.HOPPER, "<yellow>Losuję...", List.of("<gray>Zamknij, żeby od razu odebrać.")));
            light(0, -1);
            menu.open(player);
            wait = plan.delays().getFirst();
            task = plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 1L, 1L);
        }

        private void tick() {
            if (done) {
                return;
            }
            if (--wait > 0) {
                return;
            }
            int before = plan.fieldAfter(step);
            step++;
            light(plan.fieldAfter(step), before);
            player.playSound(Sound.sound(TICK.name(), TICK.source(), TICK.volume(), 0.6f + 1.2f * step / plan.steps()));
            if (step >= plan.steps()) {
                finish(true);
                return;
            }
            wait = plan.delays().get(step);
        }

        /** Lights field {@code field} and puts the light out on {@code previous} (-1 for none). */
        private void light(int field, int previous) {
            if (previous >= 0) {
                menu.set(
                        RING[previous],
                        CrateLook.rewardItem(crate, plan.fields().get(previous)));
            }
            ItemStack lit = CrateLook.rewardItem(crate, plan.fields().get(field));
            lit.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
            menu.set(RING[field], lit);
            menu.set(CENTER, lit.clone());
        }

        /** Gives the reward. {@code landed}: the wheel stopped by itself (the menu stays open). */
        void finish(boolean landed) {
            if (done) {
                return;
            }
            done = true;
            spins.remove(player.getUniqueId());
            if (task != null) {
                task.cancel();
            }
            hunter.receive(won.reward());
            CrateReward reward = won.reward();
            if (landed) {
                light(plan.stop(), -1);
                menu.set(
                        POINTER,
                        Menus.icon(Material.LIME_STAINED_GLASS_PANE, "<green>Wygrana!", List.of(reward.displayName())));
            }
            if (player.isOnline()) {
                announce(player, crate, won);
            }
        }
    }

    /** The win: sound, title, chat line, and for very rare rewards a line to everyone. */
    static void announce(Player player, Crate crate, Crate.Entry won) {
        CrateReward reward = won.reward();
        double chance = crate.chance(won);
        boolean rare = chance < ANNOUNCE_BELOW;
        player.playSound(rare ? BIG_WIN : WIN);
        player.showTitle(Title.title(Text.text(reward.displayName()), Text.text(crate.displayName())));
        player.sendMessage(Text.text(
                "<green>Wygrana: " + reward.displayName() + " <dark_gray>(szansa " + CrateLook.percent(chance) + ")"));
        if (rare) {
            player.getServer()
                    .broadcast(Text.text(
                            "<gold>★ <white><player></white> trafia " + reward.displayName() + " <gold>w "
                                    + crate.displayName() + "<gold>! <dark_gray>(szansa "
                                    + CrateLook.percent(chance) + ")",
                            Placeholder.unparsed("player", player.getName())));
        }
    }

    private static Sound sound(String key, float pitch) {
        return Sound.sound(Key.key(key), Sound.Source.MASTER, 1.0f, pitch);
    }
}
