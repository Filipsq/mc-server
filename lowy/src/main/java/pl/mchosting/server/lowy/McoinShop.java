package pl.mchosting.server.lowy;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.random.RandomGenerator;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import pl.mchosting.server.api.Mcoins;
import pl.mchosting.server.api.PlayerProfile;
import pl.mchosting.server.api.ProfileService;

/**
 * The mcoin shop of Łowcy Okazów: crates opened with keys that mcoins from the network account buy
 * ({@link CratesScreen}, {@link CrateShow}), extras for shots ({@link ExtrasScreen}) and classes
 * ({@link ClassesScreen}). Crates, weights and prices come from {@code skrzynki.yml}. Main thread
 * only, except reading the file.
 */
final class McoinShop {

    static final String FILE = "skrzynki.yml";
    /** Where an older crate file is kept when the new default replaces it. */
    static final String OLD_FILE = "skrzynki-stare.yml";

    /** Rewards rarer than this are announced to everyone. */
    private static final double ANNOUNCE_BELOW = .01;

    static final Sound BUY_SOUND =
            Sound.sound(Key.key("entity.experience_orb.pickup"), Sound.Source.MASTER, 0.8f, 1.0f);
    private static final Sound DENY_SOUND = Sound.sound(Key.key("entity.villager.no"), Sound.Source.MASTER, 0.8f, 1.0f);

    private final JavaPlugin plugin;
    private final HuntGame game;
    private final CrateShow show;
    /** Opens a crate for hunters without the resource pack. */
    private final CrateWheel wheel;

    private final RandomGenerator random;
    private final CratesScreen crates;
    private final ExtrasScreen extras;
    private final ClassesScreen classes;
    private volatile ShopConfig config = ShopConfig.parse(Map.of());

    McoinShop(JavaPlugin plugin, HuntGame game, CrateShow show, CrateWheel wheel, RandomGenerator random) {
        this.plugin = plugin;
        this.game = game;
        this.show = show;
        this.wheel = wheel;
        this.random = random;
        this.crates = new CratesScreen(this);
        this.extras = new ExtrasScreen(game, this);
        this.classes = new ClassesScreen(game, this);
    }

    ShopConfig config() {
        return config;
    }

    /**
     * Reads {@code skrzynki.yml} in the background (writes the default one first if missing) and
     * uses it on the main thread. The future gives the problems found in the file.
     */
    CompletableFuture<List<String>> reload() {
        Path file = plugin.getDataPath().resolve(FILE);
        CompletableFuture<List<String>> result = new CompletableFuture<>();
        CompletableFuture.supplyAsync(() -> read(file))
                .whenComplete((loaded, error) -> plugin.getServer()
                        .getScheduler()
                        .runTask(plugin, () -> {
                            if (error != null) {
                                plugin.getLogger().severe("Nie da się wczytać " + FILE + ": " + error.getMessage());
                                result.complete(List.of("nie da się wczytać pliku: " + error.getMessage()));
                                return;
                            }
                            config = loaded;
                            loaded.problems()
                                    .forEach(problem -> plugin.getLogger().warning(FILE + ": " + problem));
                            plugin.getLogger()
                                    .info("Sklep mcoin: " + loaded.crates().size() + " skrzynki, dodatki do strzału "
                                            + loaded.extraPrices() + ", klasy " + loaded.classPrices());
                            result.complete(loaded.problems());
                        }));
        return result;
    }

    private ShopConfig read(Path file) {
        try {
            if (Files.notExists(file)) {
                Files.createDirectories(file.getParent());
                try (InputStream defaults = plugin.getResource(FILE)) {
                    if (defaults != null) {
                        Files.copy(defaults, file);
                    }
                }
            }
            YamlConfiguration yaml = load(file);
            if (yaml.getInt(ShopConfig.VERSION, 1) < ShopConfig.CURRENT_VERSION) {
                // An older file (coins in the crates): kept aside, the new default takes its place.
                Files.move(file, file.resolveSibling(OLD_FILE), StandardCopyOption.REPLACE_EXISTING);
                try (InputStream defaults = plugin.getResource(FILE)) {
                    if (defaults != null) {
                        Files.copy(defaults, file);
                    }
                }
                yaml = load(file);
            }
            // Only the leaf values: getValues(true) also lists the sections themselves
            // ("skrzynki/drewniana/nagrody"), which are not values of their own.
            Map<String, Object> values = new LinkedHashMap<>();
            yaml.getValues(true).forEach((path, value) -> {
                if (!(value instanceof ConfigurationSection)) {
                    values.put(path, value);
                }
            });
            return ShopConfig.parse(values);
        } catch (IOException | InvalidConfigurationException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }

    private static YamlConfiguration load(Path file) throws IOException, InvalidConfigurationException {
        YamlConfiguration yaml = new YamlConfiguration();
        // Reward ids have dots in them ("x1.5"), so paths use "/".
        yaml.options().pathSeparator('/');
        try (Reader reader = new InputStreamReader(Files.newInputStream(file), StandardCharsets.UTF_8)) {
            yaml.load(reader);
        }
        return yaml;
    }

    /** A catch may drop a free key; called after every catch. */
    void afterCatch(Player player, Hunter hunter) {
        for (Crate crate : config.crates()) {
            if (crate.dropsKey(random)) {
                hunter.addKeys(crate.id(), 1);
                player.sendMessage(Text.text("<light_purple>🗝 Znalazłeś klucz: " + crate.displayName()
                        + "<light_purple>! <gray>Otwórz ją szmaragdem w pasku."));
                return;
            }
        }
    }

    // ---- windows ----

    /** The window of the crates; its door leads {@code back}, without that there is only a way out. */
    void crates(Player player, Hunter hunter, Optional<Consumer<Player>> back) {
        config.crates().stream()
                .findFirst()
                .ifPresentOrElse(
                        crate -> crates.open(player, hunter, crate, Optional.empty(), back),
                        () -> deny(player, "<red>Skrzyń nie ma teraz w sklepie."));
    }

    /** A crate on the square was clicked: the window opens at it. */
    void standClick(Player player, Hunter hunter, CrateStands.Stand stand) {
        if (opening(player)) {
            return;
        }
        config.crate(stand.crate())
                .ifPresentOrElse(
                        crate -> crates.open(player, hunter, crate, Optional.of(stand), Optional.empty()),
                        () -> deny(player, "<red>Tej skrzyni nie ma teraz w sklepie."));
    }

    /** What the board over a crate shows to this hunter; empty for a crate that is not in the shop. */
    Optional<CrateBoard> board(Hunter hunter, String crateId) {
        return config.crate(crateId)
                .map(crate -> new CrateBoard(
                        crate.id(),
                        PlainTextComponentSerializer.plainText().serialize(Text.text(crate.displayName())),
                        CrateCard.all(crate),
                        CrateBoard.foot(hunter.keys(crate.id()), crate.keyPrice())));
    }

    // ---- opening crates ----

    private boolean opening(Player player) {
        return show.running(player) || wheel.spinning(player);
    }

    /**
     * Opens crates: takes the hunter's keys, buys the missing ones and draws the rewards. The hunter gets them when they
     * have seen them, or when the show ends in any other way.
     *
     * @param stand where on the square; without it at the place of this crate in their copy of the map
     */
    void openCrates(Player player, Hunter hunter, Crate crate, CrateOrder order, Optional<CrateStands.Stand> stand) {
        if (opening(player) || !pay(player, order.price())) {
            return;
        }
        if (order.missing() > 0) {
            hunter.addKeys(crate.id(), order.missing());
            // Paid with real money: written down at once.
            game.saveNow(player);
        }
        List<Crate.Entry> won = new ArrayList<>();
        for (int i = 0; i < order.count() && hunter.takeKey(crate.id()); i++) {
            won.add(crate.roll(random));
        }
        if (won.isEmpty()) {
            return;
        }
        Runnable reward = () -> {
            won.forEach(entry -> hunter.receive(entry.reward()));
            game.saveNow(player);
            if (player.isOnline()) {
                tell(player, crate, won);
            }
        };
        Optional<CrateStands.Stand> place =
                stand.or(() -> game.crateStands(player).flatMap(stands -> stands.of(crate.id())));
        if (CrateShow.available(player.getServer()) && place.isPresent()) {
            show.start(
                    player,
                    place.get(),
                    crate.id(),
                    won.stream().map(entry -> CrateCard.of(crate, entry)).toList(),
                    () -> CrateCard.of(crate, crate.roll(random)),
                    reward);
        } else if (won.size() == 1) {
            wheel.spin(player, crate, won.getFirst(), reward);
        } else {
            player.closeInventory();
            reward.run();
        }
    }

    /** What was won, in the chat; a line to everyone for the rarest rewards. */
    private void tell(Player player, Crate crate, List<Crate.Entry> won) {
        if (won.size() > 1) {
            player.sendMessage(Text.text("<green>Otwarte skrzynie: <white>" + won.size() + "</white>. Wygrane:"));
        }
        for (Crate.Entry entry : won) {
            String prize = entry.reward().displayName();
            String chance = " <dark_gray>(szansa " + CrateLook.percent(crate.chance(entry)) + ")";
            player.sendMessage(Text.text((won.size() > 1 ? "<gray>• " : "<green>Wygrana: ") + prize + chance));
            if (crate.chance(entry) < ANNOUNCE_BELOW) {
                player.getServer()
                        .broadcast(Text.text(
                                "<gold>★ <white><player></white> trafia " + prize + " <gold>w " + crate.displayName()
                                        + "<gold>!" + chance,
                                Placeholder.unparsed("player", player.getName())));
            }
        }
    }

    // ---- mcoins ----

    List<String> mcoinLore() {
        return List.of("<gray>Mcoiny są wspólne dla całego serwera.", "", "<yellow>Kliknij, aby kupić mcoiny");
    }

    long mcoins(Player player) {
        return profiles()
                .flatMap(p -> p.profile(player.getUniqueId()))
                .map(PlayerProfile::mcoins)
                .orElse(0L);
    }

    /** Closes the menu and sends a link to where mcoins are bought. */
    static void buyMcoins(Player player) {
        player.closeInventory();
        player.sendMessage(shopLink());
    }

    static Component shopLink() {
        return Text.text("<aqua>Mcoiny kupisz na <white><u>mchosting.pl</u></white> <gray>(kliknij)")
                .clickEvent(ClickEvent.openUrl(Mcoins.SHOP_URL))
                .hoverEvent(HoverEvent.showText(Text.text("<gray>Otwórz " + Mcoins.SHOP_URL)));
    }

    /** The extras for shots; the door of their window leads to {@code back}. */
    void extras(Player player, Hunter hunter, Consumer<Player> back) {
        extras.open(player, hunter, back);
    }

    /** The classes; the door of their window leads to {@code back}, without it there is only a way out. */
    void classes(Player player, Hunter hunter, Optional<Consumer<Player>> back) {
        classes.open(player, hunter, back);
    }

    /** Takes mcoins from the network account. False (and a message) if the player has too few. */
    boolean pay(Player player, long price) {
        Optional<ProfileService> service = profiles();
        if (service.isEmpty() || service.get().profile(player.getUniqueId()).isEmpty()) {
            deny(player, "<red>Konto gracza nie jest wczytane, spróbuj za chwilę.");
            return false;
        }
        if (price == 0) {
            return true;
        }
        try {
            service.get().changeMcoins(player.getUniqueId(), -price);
            return true;
        } catch (IllegalStateException e) {
            tooPoor(player, price);
            return false;
        }
    }

    void tooPoor(Player player, long price) {
        deny(player, "<red>Masz za mało mcoinów (potrzeba <aqua>" + Text.number(price) + "</aqua>).");
    }

    void deny(Player player, String message) {
        player.playSound(DENY_SOUND);
        player.sendMessage(Text.text(message));
    }

    private Optional<ProfileService> profiles() {
        return Optional.ofNullable(plugin.getServer().getServicesManager().load(ProfileService.class));
    }
}
