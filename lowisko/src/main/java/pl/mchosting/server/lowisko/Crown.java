package pl.mchosting.server.lowisko;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;
import java.util.logging.Level;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.joml.Matrix4f;
import pl.mchosting.server.api.UnderConstruction;

/**
 * The pirate crown over the head of the richest player ({@link Fortune}), in the game and in the hub, but not in the worlds
 * of other games. It floats above the name, so it hides neither the name nor a hat, and it flies after the player instead
 * of riding on them: the game does not teleport somebody to another world while something sits on them. Whoever wears it
 * does not see it; before the own eyes it would only be in the way.
 */
final class Crown implements Part {

    static final String MODEL = "skarb_korona";

    /** From the top of the head to the middle of the crown, in blocks: the name lies between. */
    private static final double ABOVE = 1.35;

    private static final float SIZE = 0.75f;

    /** Ticks between two steps of its slow turn, the steps of a whole turn, and between two sparks. */
    private static final int STEP = 10;

    private static final int STEPS = 18;
    private static final int SPARK = 14;

    /** Ticks between two looks at who is the richest, and between two writes of the file. */
    private static final int COUNT = 40;

    private static final int SAVE = 20 * 30;

    private final LowiskoPlugin game;
    private final Path file;
    private final Object disk = new Object();
    private final Fortune fortune = new Fortune();

    /** False until the file is read: before that nobody knows who is the richest. */
    private boolean ready;

    private ItemDisplay crown;
    private int now;

    Crown(LowiskoPlugin game) {
        this.game = game;
        this.file = game.getDataFolder().toPath().resolve("korona.json");
    }

    @Override
    public void open(World world) {
        game.getServer().getScheduler().runTaskAsynchronously(game, () -> {
            String text = read();
            if (game.isEnabled()) {
                game.getServer().getScheduler().runTask(game, () -> restore(text));
            }
        });
    }

    private String read() {
        synchronized (disk) {
            try {
                return Files.exists(file) ? Files.readString(file) : null;
            } catch (IOException e) {
                game.getLogger().log(Level.WARNING, "Nie udało się przeczytać " + file, e);
                return null;
            }
        }
    }

    private void restore(String text) {
        if (text != null) {
            try {
                fortune.restore(text);
            } catch (RuntimeException e) {
                // The list fills itself again as soon as people play.
                game.getLogger().log(Level.WARNING, "Lista najbogatszych była uszkodzona, zaczynam nową", e);
            }
        }
        ready = true;
    }

    /** Who wears it, for the window of the pirate. */
    Optional<Fortune.Rich> holder() {
        return fortune.holder();
    }

    /** Shells the player still needs to get it. */
    long missing(Player player, Journal journal) {
        return fortune.missing(player.getUniqueId(), journal.purse.shells());
    }

    @Override
    public void join(Player player, Journal journal) {
        count(player, journal);
    }

    @Override
    public void tick(Player player, Journal journal) {
        if (now % COUNT == 0) {
            count(player, journal);
        }
    }

    @Override
    public void leave(Player player) {
        game.journal(player).ifPresent(journal -> count(player, journal));
    }

    /** The shells of a trial are not theirs, and nobody loses the crown because of it. */
    private void count(Player player, Journal journal) {
        if (!game.rehearses(player)) {
            fortune.put(player.getUniqueId(), player.getName(), journal.purse.shells());
        }
    }

    @Override
    public void tick() {
        now++;
        if (!ready) {
            return;
        }
        if (now % COUNT == 1) {
            fortune.settle();
            fortune.news(System.currentTimeMillis()).ifPresent(this::tell);
        }
        if (now % SAVE == 0) {
            fortune.write()
                    .ifPresent(text -> game.getServer().getScheduler().runTaskAsynchronously(game, () -> write(text)));
        }
        follow();
    }

    private void tell(Fortune.Rich rich) {
        var words = Texts.text(
                "<#ffc93c><b>Korona Piratów</b> <white>ma nowego właściciela: <#ffe27a><imie></#ffe27a>, <#ffc93c>"
                        + Words.shells(rich.shells()) + "</#ffc93c>!",
                Placeholder.unparsed("imie", rich.name()));
        for (Player player : game.getServer().getOnlinePlayers()) {
            // Whoever cannot play the game yet does not have to read about it in the lobby.
            if (here(player) && UnderConstruction.mayEnter(LowiskoPlugin.ID, player::hasPermission)) {
                player.sendMessage(words);
            }
        }
    }

    private boolean here(Player player) {
        return game.isPlaying(player.getUniqueId()) || game.inLobby(player);
    }

    /** Keeps the crown over the head of whoever wears it, or takes it away. */
    private void follow() {
        Player wearer = fortune.holder()
                .map(rich -> game.getServer().getPlayer(rich.id()))
                .filter(player -> here(player) && player.getGameMode() != GameMode.SPECTATOR && !player.isInvisible())
                .orElse(null);
        if (wearer == null || wearer.isDead()) {
            remove();
            return;
        }
        Location at = wearer.getLocation().add(0, wearer.getHeight() + ABOVE, 0);
        at.setYaw(0);
        at.setPitch(0);
        if (crown == null || crown.isDead() || crown.getWorld() != at.getWorld()) {
            remove();
            crown = spawn(at);
        }
        // Asked again and again, because the server forgets the answer when the land around was away for a moment.
        if (wearer.canSee(crown)) {
            wearer.hideEntity(game, crown);
        }
        if (crown.getLocation().distanceSquared(at) > 0.0001) {
            crown.teleport(at);
        }
        if (now % STEP == 0) {
            crown.setInterpolationDelay(0);
            crown.setInterpolationDuration(STEP);
            crown.setTransformationMatrix(pose(now / STEP));
        }
        if (now % SPARK == 0) {
            double angle = now * 0.7;
            Location spark = at.clone().add(Math.sin(angle) * 0.3, 0.12, Math.cos(angle) * 0.3);
            for (Player viewer : at.getWorld().getPlayers()) {
                if (viewer != wearer && viewer.getLocation().distanceSquared(at) < 32 * 32) {
                    viewer.spawnParticle(Particle.WAX_ON, spark, 1, 0.05, 0.05, 0.05, 0);
                }
            }
        }
    }

    private static Matrix4f pose(int step) {
        double angle = Math.PI * 2 * (step % STEPS) / STEPS;
        return new Matrix4f()
                .translate(0, (float) Math.sin(angle * 2) * 0.04f, 0)
                .rotateY((float) angle)
                .scale(SIZE);
    }

    private ItemDisplay spawn(Location at) {
        ItemDisplay made = at.getWorld().spawn(at, ItemDisplay.class, display -> {
            ItemStack item = ItemStack.of(Material.GOLDEN_HELMET);
            if (game.getServer().isResourcePackRequired()) {
                item.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "lowisko/" + MODEL)));
            }
            display.setPersistent(false);
            display.setItemStack(item);
            display.setBrightness(new Display.Brightness(15, 15));
            display.setViewRange(0.75f);
            // As long as the players' games take to move a player, so that it does not wobble over the head.
            display.setTeleportDuration(3);
            display.setTransformationMatrix(pose(now / STEP));
        });
        return made;
    }

    private void remove() {
        if (crown != null) {
            crown.remove();
            crown = null;
        }
    }

    private void write(String text) {
        synchronized (disk) {
            try {
                Files.createDirectories(file.getParent());
                Path temp = file.resolveSibling("korona.tmp");
                Files.writeString(temp, text);
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException e) {
                game.getLogger().log(Level.WARNING, "Nie udało się zapisać " + file, e);
            }
        }
    }

    @Override
    public void close() {
        remove();
        // The server stops: nobody waits for this thread any more. Without the old list a new one would replace it.
        if (ready) {
            fortune.write().ifPresent(this::write);
        }
    }
}
