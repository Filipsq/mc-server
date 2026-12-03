package pl.mchosting.server.lowy;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.random.RandomGenerator;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.title.Title;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import pl.mchosting.server.api.LobbyService;

/**
 * The running game: who is playing, their items, shots, catches, training and the income every
 * second. Connects Bukkit events with the plain game classes ({@link Hunter}, {@link CatchRoll}).
 * Main thread only.
 */
final class HuntGame {

    static final String SIGN_TAG = "lowy_napis";

    private static final String ITEM_WEAPON = "bron";
    private static final String ITEM_MENU = "menu";
    private static final String ITEM_LEAVE = "wyjscie";
    private static final int WEAPON_SLOT = 0;
    private static final int MENU_SLOT = 4;
    private static final int LEAVE_SLOT = 8;
    private static final int ARROW_SLOT = 9;
    private static final int ARROWS = 64;
    /** Arrows still flying after this many ticks are removed. */
    private static final long ARROW_LIFE_TICKS = 200;

    private static final int SAVE_EVERY_SECONDS = 60;
    private static final int DAY_EVERY_SECONDS = 10;

    private static final Sound CATCH_SOUND = sound("entity.player.levelup", 0.6f, 1.6f);
    private static final Sound RARE_SOUND = sound("ui.toast.challenge_complete", 0.8f, 1.0f);
    private static final Sound TRAIN_SOUND = sound("entity.arrow.hit_player", 0.6f, 1.2f);
    private static final Sound UNLOCK_SOUND = sound("entity.player.levelup", 1.0f, 0.8f);
    private static final Sound BUY_SOUND = sound("entity.experience_orb.pickup", 0.8f, 1.0f);
    private static final Sound DENY_SOUND = sound("entity.villager.no", 0.8f, 1.0f);

    record Shot(UUID shooter, AbstractArrow arrow, double originX, double originZ, Zone farthest, long firedTick) {}

    private final JavaPlugin plugin;
    private final HunterStore store;
    private final GameWorld gameWorld;
    private final Herd herd;
    private final Pens pens = new Pens();
    private final RandomGenerator random;
    private final NamespacedKey itemKey;
    private final Set<UUID> players = new HashSet<>();
    private final Map<UUID, Shot> shots = new HashMap<>();
    private final List<Entity> signs = new ArrayList<>();
    private long ticks;
    private long seconds;

    HuntGame(JavaPlugin plugin, HunterStore store, GameWorld gameWorld, RandomGenerator random) {
        this.plugin = plugin;
        this.store = store;
        this.gameWorld = gameWorld;
        this.random = random;
        this.herd = new Herd(random);
        this.itemKey = new NamespacedKey(plugin, "lowy_item");
    }

    private static Sound sound(String key, float volume, float pitch) {
        return Sound.sound(Key.key(key), Sound.Source.MASTER, volume, pitch);
    }

    GameWorld gameWorld() {
        return gameWorld;
    }

    HunterStore store() {
        return store;
    }

    boolean playing(Player player) {
        return players.contains(player.getUniqueId());
    }

    Optional<Hunter> hunter(Player player) {
        return store.get(player.getUniqueId());
    }

    /** Opens the map for players: animals, pen signs and zone signs. Call once the world is built. */
    void open() {
        World world = gameWorld.world();
        herd.clear();
        pens.clear();
        signs.forEach(Entity::remove);
        signs.clear();
        // Leftovers from a crash: nothing of ours is saved with the world, but be sure.
        for (Entity entity : world.getEntities()) {
            Set<String> tags = entity.getScoreboardTags();
            if (tags.contains(Herd.TAG) || tags.contains(Pens.TAG) || tags.contains(SIGN_TAG)) {
                entity.remove();
            }
        }
        pens.showLabels(world);
        for (Zone zone : Zone.values()) {
            sign(
                    world,
                    Layout.zoneLabel(zone),
                    "<" + zone.color() + "><b>" + zone.displayName() + "</b></" + zone.color() + ">\n<gray>zasięg od "
                            + Text.number(zone.requiredRange()));
        }
        sign(world, Layout.laneLabel(), "<yellow><b>Strzelnica</b></yellow>\n<gray>trafienia w tarczę dają zasięg");
        for (UUID playerId : players) {
            Player player = plugin.getServer().getPlayer(playerId);
            if (player != null) {
                enter(player, true);
            }
        }
    }

    private void sign(World world, Point point, String miniMessage) {
        Consumer<TextDisplay> setup = display -> {
            display.setBillboard(Display.Billboard.CENTER);
            display.setPersistent(false);
            display.addScoreboardTag(SIGN_TAG);
            display.text(Text.text(miniMessage));
        };
        signs.add(world.spawn(gameWorld.at(point), TextDisplay.class, setup));
    }

    /** Puts the player into the game: items, a pen and (if asked) the spawn. */
    void enter(Player player, boolean teleport) {
        if (!gameWorld.ready()) {
            player.sendMessage(Text.text("<red>Łowcy Okazów nie są jeszcze gotowi. Wróć niedługo!"));
            return;
        }
        Optional<Hunter> found = hunter(player);
        if (found.isEmpty()) {
            player.sendMessage(Text.text("<red>Nie udało się wczytać Twojej gry. Wejdź ponownie na serwer."));
            return;
        }
        Hunter hunter = found.get();
        UUID playerId = player.getUniqueId();
        boolean first = players.add(playerId);
        equip(player, hunter);
        if (teleport) {
            player.teleport(gameWorld.spawn());
        }
        OptionalInt plot = pens.assign(playerId);
        refreshPen(player, hunter);
        if (!first) {
            return;
        }
        player.sendMessage(Text.text("<green><b>Łowcy Okazów</b> <gray>• strzelaj do zwierząt, a trafione trafią do"
                + " Twojej zagrody i będą zarabiać monety co sekundę."));
        if (hunter.caught() == 0) {
            player.sendMessage(Text.text("<gray>Celuj z podestu w zwierzęta na Łące. Im dalszy strzał, tym większa"
                    + " szansa na rzadką odmianę."));
            player.sendMessage(Text.text("<gray>Strzelnica po prawej podnosi <aqua>zasięg</aqua>: dalsze strefy"
                    + " dają lepsze zwierzęta. Sklep i zagroda: <white>szmaragd</white> na pasku."));
        }
        if (plot.isEmpty()) {
            player.sendMessage(Text.text(
                    "<yellow>Wszystkie zagrody są zajęte, więc Twoich zwierząt nie widać, ale" + " i tak zarabiają."));
        }
    }

    /** Back to the hub. */
    void leave(Player player) {
        end(player);
        clearItems(player);
        LobbyService lobby = plugin.getServer().getServicesManager().load(LobbyService.class);
        if (lobby != null) {
            lobby.sendToLobby(player.getUniqueId());
        } else {
            player.teleport(plugin.getServer().getWorlds().getFirst().getSpawnLocation());
        }
    }

    /** The player went to another world some other way (a command, a portal). */
    void leftWorld(Player player) {
        if (players.contains(player.getUniqueId())) {
            end(player);
            clearItems(player);
        }
    }

    /** The player left the server. */
    void quit(Player player) {
        end(player);
    }

    private void end(Player player) {
        UUID playerId = player.getUniqueId();
        if (!players.remove(playerId)) {
            return;
        }
        pens.release(playerId);
        player.sendActionBar(Component.empty());
        store.save(playerId);
    }

    private void clearItems(Player player) {
        player.getInventory().clear();
    }

    private void equip(Player player, Hunter hunter) {
        PlayerInventory inventory = player.getInventory();
        inventory.clear();
        player.setGameMode(GameMode.ADVENTURE);
        player.setAllowFlight(false);
        player.setFlying(false);
        player.setFireTicks(0);
        player.setFoodLevel(20);
        player.setSaturation(5f);
        player.clearActivePotionEffects();
        AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth != null) {
            player.setHealth(maxHealth.getValue());
        }
        inventory.setItem(WEAPON_SLOT, weaponItem(hunter.weapon()));
        inventory.setItem(
                MENU_SLOT,
                tagged(
                        Material.EMERALD,
                        "<green>Sklep i zagroda <gray>(kliknij)",
                        List.of("<gray>Broń, tarcze treningowe, Twoje zwierzęta"),
                        ITEM_MENU));
        inventory.setItem(LEAVE_SLOT, tagged(Material.RED_BED, "<red>Wróć do huba", List.of(), ITEM_LEAVE));
        inventory.setItem(ARROW_SLOT, ItemStack.of(Material.ARROW, ARROWS));
        inventory.setHeldItemSlot(WEAPON_SLOT);
    }

    /** Gives the player their newest weapon after buying one. */
    void giveWeapon(Player player, Weapon weapon) {
        player.getInventory().setItem(WEAPON_SLOT, weaponItem(weapon));
    }

    private ItemStack weaponItem(Weapon weapon) {
        ItemStack stack = tagged(
                weapon.crossbow() ? Material.CROSSBOW : Material.BOW,
                "<gold>" + weapon.displayName(),
                List.of(
                        "<gray>Szczęście: <white>×" + Menus.decimal(weapon.luck()),
                        "<gray>Szybkość strzał: <white>×" + Menus.decimal(weapon.speed())),
                ITEM_WEAPON);
        stack.editMeta(meta -> {
            meta.setUnbreakable(true);
            if (weapon.crossbow()) {
                meta.addEnchant(Enchantment.QUICK_CHARGE, 2, true);
            }
        });
        return stack;
    }

    private ItemStack tagged(Material material, String name, List<String> lore, String id) {
        ItemStack stack = Menus.icon(material, name, lore);
        stack.editMeta(meta -> meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, id));
        return stack;
    }

    /** Runs the action of a game item in hand. True if it was one of ours. */
    boolean useItem(Player player, ItemStack stack, Menus menus) {
        if (stack == null || !stack.hasItemMeta() || !playing(player)) {
            return false;
        }
        String id = stack.getItemMeta().getPersistentDataContainer().get(itemKey, PersistentDataType.STRING);
        if (ITEM_MENU.equals(id)) {
            hunter(player).ifPresent(hunter -> menus.main(player, hunter));
            return true;
        }
        if (ITEM_LEAVE.equals(id)) {
            leave(player);
            return true;
        }
        return false;
    }

    /** After the player's placed animals changed. */
    void refreshPen(Player player, Hunter hunter) {
        if (!gameWorld.ready()) {
            return;
        }
        pens.refresh(gameWorld.world(), player.getUniqueId(), hunter.placed());
        pens.plotOf(player.getUniqueId())
                .ifPresent(plot -> pens.label(plot, player.getName(), hunter.incomePerSecond()));
    }

    void bought(Player player) {
        player.playSound(BUY_SOUND);
    }

    void denied(Player player) {
        player.playSound(DENY_SOUND);
    }

    // ---- shooting ----

    /** A player in the game shot an arrow: make it faster for better weapons and follow it. */
    void shoot(Player player, Entity projectile) {
        if (!(projectile instanceof AbstractArrow arrow)) {
            return;
        }
        Optional<Hunter> found = hunter(player);
        if (found.isEmpty()) {
            return;
        }
        Hunter hunter = found.get();
        arrow.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);
        arrow.setVelocity(arrow.getVelocity().multiply(hunter.weapon().speed()));
        Location from = player.getLocation();
        shots.put(
                arrow.getUniqueId(),
                new Shot(player.getUniqueId(), arrow, from.getX(), from.getZ(), hunter.farthestZone(), ticks));
    }

    /** Every tick: arrows over zones the shooter has not unlocked yet vanish. */
    void tickFast() {
        ticks++;
        Iterator<Shot> iterator = shots.values().iterator();
        while (iterator.hasNext()) {
            Shot shot = iterator.next();
            AbstractArrow arrow = shot.arrow();
            if (!arrow.isValid()) {
                iterator.remove();
                continue;
            }
            Location at = arrow.getLocation();
            boolean tooFar = Layout.overFields(at.getX(), at.getZ()) && at.getZ() > Layout.arrowLimitZ(shot.farthest());
            if (tooFar) {
                at.getWorld().spawnParticle(Particle.SMOKE, at, 8, 0.1, 0.1, 0.1, 0.01);
                Player player = plugin.getServer().getPlayer(shot.shooter());
                if (player != null) {
                    shot.farthest()
                            .next()
                            .ifPresent(next -> player.sendActionBar(Text.text("<red>Za mały zasięg! <" + next.color()
                                    + ">" + next.displayName() + "</" + next.color()
                                    + "> <red>wymaga <white>" + Text.number(next.requiredRange())
                                    + "</white>. Trenuj na strzelnicy.")));
                }
                arrow.remove();
                iterator.remove();
            } else if (ticks - shot.firedTick() > ARROW_LIFE_TICKS) {
                arrow.remove();
                iterator.remove();
            }
        }
    }

    /**
     * An arrow hit an entity in the game world. Arrows never hurt anything here; a hit on a wild
     * animal is a catch.
     */
    void hitEntity(Projectile projectile, Entity target) {
        Shot shot = shots.remove(projectile.getUniqueId());
        projectile.remove();
        if (shot == null) {
            return;
        }
        Optional<Species> species = herd.species(target);
        Player player = plugin.getServer().getPlayer(shot.shooter());
        if (species.isEmpty() || player == null || !playing(player)) {
            return;
        }
        Optional<Hunter> found = hunter(player);
        if (found.isEmpty()) {
            return;
        }
        Hunter hunter = found.get();
        Zone zone = species.get().zone();
        if (!zone.isUnlocked(hunter.range())) {
            player.sendActionBar(
                    Text.text("<red>Ta strefa wymaga zasięgu <white>" + Text.number(zone.requiredRange())));
            return;
        }
        Location at = target.getLocation();
        double distance = Math.hypot(at.getX() - shot.originX(), at.getZ() - shot.originZ());
        capture(player, hunter, target, species.get(), distance);
    }

    private void capture(Player player, Hunter hunter, Entity target, Species species, double distance) {
        Location at = target.getLocation();
        herd.capture(target);
        at.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, at.add(0, 0.6, 0), 20, 0.4, 0.4, 0.4, 0.0);
        Specimen specimen = CatchRoll.roll(species, CatchRoll.luck(hunter.weapon(), distance), random);
        Hunter.CatchOutcome outcome = hunter.addCatch(specimen);
        String color = specimen.finish().color();
        Component name = Text.text(
                "<" + color + "><name></" + color + ">", Placeholder.unparsed("name", specimen.displayName()));
        player.showTitle(Title.title(
                name,
                Text.text("<gold>+" + Money.format(specimen.income()) + " ⛁/s <gray>• strzał z " + Math.round(distance)
                        + " m"),
                Title.Times.times(Duration.ofMillis(150), Duration.ofMillis(1400), Duration.ofMillis(400))));
        switch (outcome) {
            case PLACED -> refreshPen(player, hunter);
            case STORED ->
                player.sendMessage(Text.text(
                        "<gray>Zagroda jest pełna, więc <animal> czeka w"
                                + " szmaragdzie: <white>Twoje zwierzęta → Wstaw najlepsze</white>.",
                        Placeholder.component("animal", name)));
            case SOLD ->
                player.sendMessage(Text.text(
                        "<gray>Masz już " + Hunter.MAX_ANIMALS + " zwierząt, więc"
                                + " <animal> od razu poszło na sprzedaż: <gold>+" + Money.format(specimen.sellValue())
                                + " ⛁",
                        Placeholder.component("animal", name)));
        }
        if (specimen.isRare()) {
            player.playSound(RARE_SOUND);
            Component announcement = Text.text(
                    "<light_purple>★</light_purple> <white><player></white> <gray>złapał(a)</gray> <animal> <gray>z "
                            + Math.round(distance) + " m!",
                    Placeholder.unparsed("player", player.getName()),
                    Placeholder.component("animal", name));
            for (Player other : gameWorld.world().getPlayers()) {
                other.sendMessage(announcement);
            }
        } else {
            player.playSound(CATCH_SOUND);
        }
    }

    /** An arrow hit a block: a hit on the training target adds range. */
    void hitBlock(Projectile projectile, Block block) {
        Shot shot = shots.remove(projectile.getUniqueId());
        plugin.getServer().getScheduler().runTask(plugin, () -> projectile.remove());
        if (shot == null
                || block.getType() != Material.TARGET
                || !Layout.isTarget(block.getX(), block.getY(), block.getZ())) {
            return;
        }
        Player player = plugin.getServer().getPlayer(shot.shooter());
        if (player == null || !playing(player)) {
            return;
        }
        hunter(player).ifPresent(hunter -> train(player, hunter));
    }

    private void train(Player player, Hunter hunter) {
        Zone before = hunter.farthestZone();
        if (!hunter.train(System.currentTimeMillis())) {
            return;
        }
        player.playSound(TRAIN_SOUND);
        player.sendActionBar(Text.text("<aqua>+" + Text.number(hunter.target().rangePerHit()) + " zasięgu <gray>(masz "
                + Text.number(hunter.range()) + ")"));
        Zone after = hunter.farthestZone();
        if (after != before) {
            player.playSound(UNLOCK_SOUND);
            player.showTitle(Title.title(
                    Text.text("<" + after.color() + ">" + after.displayName()),
                    Text.text("<gray>Nowa strefa odblokowana!")));
        }
    }

    // ---- every second ----

    void tickSecond() {
        if (!gameWorld.ready()) {
            return;
        }
        seconds++;
        World world = gameWorld.world();
        herd.tickSecond(world);
        if (seconds % DAY_EVERY_SECONDS == 0) {
            gameWorld.keepDay();
        }
        if (seconds % SAVE_EVERY_SECONDS == 0) {
            for (UUID playerId : players) {
                store.save(playerId);
            }
        }
        for (UUID playerId : players) {
            Player player = plugin.getServer().getPlayer(playerId);
            Optional<Hunter> found = store.get(playerId);
            if (player == null || found.isEmpty()) {
                continue;
            }
            Hunter hunter = found.get();
            hunter.earnSecond();
            ItemStack arrows = player.getInventory().getItem(ARROW_SLOT);
            if (arrows == null || arrows.getType() != Material.ARROW || arrows.getAmount() < ARROWS / 2) {
                player.getInventory().setItem(ARROW_SLOT, ItemStack.of(Material.ARROW, ARROWS));
            }
            if (player.getLocation().getY() < Layout.FALL_Y) {
                player.teleport(gameWorld.spawn());
                player.sendMessage(Text.text("<gray>Strzelaj z podestu, na pola nie da się zejść."));
            }
            Zone zone = hunter.farthestZone();
            player.sendActionBar(Text.text("<gold>⛁ " + Money.format(hunter.money()) + "</gold> <gray>+"
                    + Money.format(hunter.incomePerSecond()) + "/s</gray> <dark_gray>•</dark_gray> <aqua>Zasięg "
                    + Text.number(hunter.range()) + "</aqua> <dark_gray>•</dark_gray> <" + zone.color() + ">"
                    + zone.displayName()));
            pens.plotOf(playerId).ifPresent(plot -> pens.label(plot, player.getName(), hunter.incomePerSecond()));
        }
    }

    void shutdown() {
        for (UUID playerId : players) {
            store.save(playerId);
        }
        players.clear();
        shots.values().forEach(shot -> shot.arrow().remove());
        shots.clear();
        herd.clear();
        pens.clear();
        signs.forEach(Entity::remove);
        signs.clear();
    }
}
