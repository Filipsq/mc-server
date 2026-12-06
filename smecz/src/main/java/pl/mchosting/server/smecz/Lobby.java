package pl.mchosting.server.smecz;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Villager;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Players in the Smecz! lobby: who is here, the pads they stand on, the floating signs over the
 * pads and the shopkeeper. Players come here from the hub portal and after every match.
 */
final class Lobby {

    /** Tag of everything the lobby spawns, so a restart can clear what is left. */
    static final String TAG = "smecz_lobby";

    private final SmeczGame game;
    private final Arenas arenas;
    private final Set<UUID> here = new HashSet<>();
    /** Players queued by a pad: they leave the queue when they step off. */
    private final Set<UUID> onPad = new HashSet<>();

    private final List<TextDisplay> padLabels = new ArrayList<>();
    private Villager shopkeeper;

    Lobby(SmeczGame game, Arenas arenas) {
        this.game = game;
        this.arenas = arenas;
    }

    boolean contains(UUID player) {
        return here.contains(player);
    }

    int size() {
        return here.size();
    }

    boolean isShopkeeper(Entity entity) {
        return shopkeeper != null && shopkeeper.equals(entity);
    }

    /** Takes the player to the lobby spawn with the lobby items. */
    void enter(Player player) {
        here.add(player.getUniqueId());
        onPad.remove(player.getUniqueId());
        Location spawn = arenas.lobbyAt(LobbyPlan.SPAWN);
        spawn.setYaw(180f);
        player.teleport(spawn);
        player.closeInventory();
        Match.strip(player);
        player.setGameMode(GameMode.ADVENTURE);
        player.setFoodLevel(20);
        player.getInventory().setItem(0, SmeczItems.shop());
        player.getInventory().setItem(4, SmeczItems.modes());
        player.getInventory().setItem(8, SmeczItems.hub());
        player.getInventory().setHeldItemSlot(4);
        player.sendActionBar(
                Text.text("<gold>Lobby Smecz! <gray>• stań na polu, aby zagrać • sklep z dodatkami za ladą"));
    }

    /** The player is no longer in the lobby (match, hub, offline). */
    void remove(UUID player) {
        here.remove(player);
        onPad.remove(player);
    }

    /** Puts up the pad signs and the shopkeeper; once the lobby is built. */
    void decorate() {
        World world = arenas.lobbyAt(Vec3.ZERO).getWorld();
        if (world == null) {
            return;
        }
        for (Entity entity : world.getEntities()) {
            if (entity.getScoreboardTags().contains(TAG)) {
                entity.remove();
            }
        }
        padLabels.clear();
        for (LobbyPlan.Pad pad : LobbyPlan.PADS) {
            Location at = arenas.lobbyAt(new Vec3(pad.x(), 2.6, pad.z()));
            padLabels.add(world.spawn(at, TextDisplay.class, display -> {
                display.setBillboard(Display.Billboard.CENTER);
                display.setAlignment(TextDisplay.TextAlignment.CENTER);
                display.setDefaultBackground(false);
                display.setBackgroundColor(Color.fromARGB(0x60000000));
                display.setTransformation(
                        new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(1.4f), new Quaternionf()));
                display.setPersistent(false);
                display.addScoreboardTag(TAG);
            }));
        }
        world.spawn(arenas.lobbyAt(new Vec3(0, 4.6, -13)), TextDisplay.class, display -> {
            display.text(Text.text("<gradient:#ffb02e:#ff5a3c><b>SKLEP</b></gradient>\n<gray>dodatki piłki"));
            display.setBillboard(Display.Billboard.CENTER);
            display.setAlignment(TextDisplay.TextAlignment.CENTER);
            display.setDefaultBackground(false);
            display.setTransformation(
                    new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(1.6f), new Quaternionf()));
            display.setPersistent(false);
            display.addScoreboardTag(TAG);
        });
        Location shop = arenas.lobbyAt(LobbyPlan.SHOP);
        shop.setYaw(0f);
        shopkeeper = world.spawn(shop, Villager.class, villager -> {
            villager.setAI(false);
            villager.setInvulnerable(true);
            villager.setSilent(true);
            villager.setCollidable(false);
            villager.setPersistent(false);
            villager.setProfession(Villager.Profession.CARTOGRAPHER);
            villager.customName(Text.text("<gold><b>Sprzedawca piłek"));
            villager.setCustomNameVisible(true);
            villager.addScoreboardTag(TAG);
        });
        updateLabels();
    }

    void removeDecor() {
        for (TextDisplay label : padLabels) {
            label.remove();
        }
        padLabels.clear();
        if (shopkeeper != null) {
            shopkeeper.remove();
        }
    }

    /** Pads: standing on one queues (or starts the bot); stepping off leaves. Every few ticks. */
    void tick() {
        for (UUID id : List.copyOf(here)) {
            Player player = game.server().getPlayer(id);
            if (player == null || !arenas.contains(player.getWorld())) {
                remove(id);
                continue;
            }
            Vec3 local = Arenas.lobbyLocal(player.getLocation());
            if (local.y() < -6) {
                enter(player);
                continue;
            }
            Optional<LobbyPlan.Pad> pad = local.y() < 1.5 ? LobbyPlan.padAt(local.x(), local.z()) : Optional.empty();
            Optional<Mode> queued = game.queued(id);
            if (pad.isPresent()) {
                Mode mode = pad.get().mode();
                if (mode == Mode.BOT) {
                    if (!game.choose(player, Mode.BOT)) {
                        enter(player);
                    }
                } else if (queued.isEmpty() || queued.get() != mode) {
                    onPad.add(id);
                    game.choose(player, mode);
                }
            } else if (onPad.remove(id) && queued.isPresent()) {
                game.leaveQueue(player);
            }
        }
        updateLabels();
    }

    private void updateLabels() {
        for (int i = 0; i < padLabels.size() && i < LobbyPlan.PADS.size(); i++) {
            Mode mode = LobbyPlan.PADS.get(i).mode();
            String line = mode == Mode.BOT
                    ? "<gray>od razu, bez czekania"
                    : "<gray>Czeka: <white>" + game.waiting(mode) + "/" + mode.players();
            padLabels.get(i).text(Text.text("<gold><b>" + mode.displayName() + "</b>\n" + line));
        }
    }
}
