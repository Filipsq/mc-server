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
import java.util.random.RandomGenerator;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import pl.mchosting.server.api.Mcoins;
import pl.mchosting.server.api.PlayerProfile;
import pl.mchosting.server.api.ProfileService;

/**
 * The mcoin shop of Łowcy Okazów: crate keys bought with mcoins from the network account, crates
 * opened with keys on the {@link CrateWheel}, and shot trails. Crates and weights come from
 * {@code skrzynki.yml}. Main thread only, except reading the file.
 */
final class McoinShop {

    static final String FILE = "skrzynki.yml";
    /** Where an older crate file is kept when the new default replaces it. */
    static final String OLD_FILE = "skrzynki-stare.yml";

    private static final Sound BUY_SOUND =
            Sound.sound(Key.key("entity.experience_orb.pickup"), Sound.Source.MASTER, 0.8f, 1.0f);
    private static final Sound DENY_SOUND = Sound.sound(Key.key("entity.villager.no"), Sound.Source.MASTER, 0.8f, 1.0f);

    private final JavaPlugin plugin;
    private final CrateWheel wheel;
    private final RandomGenerator random;
    private volatile ShopConfig config = new ShopConfig(List.of(), Map.of(), Forge.Prices.DEFAULT, List.of());

    McoinShop(JavaPlugin plugin, CrateWheel wheel, RandomGenerator random) {
        this.plugin = plugin;
        this.wheel = wheel;
        this.random = random;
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
                                    .info("Sklep mcoin: " + loaded.crates().size() + " skrzynki, "
                                            + loaded.trailPrices().size() + " śladów");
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

    // ---- menus ----

    /** The crates: left click opens one with a key, right click buys a key for mcoins. */
    void crates(Player player, Hunter hunter) {
        List<Crate> crates = config.crates();
        Menu menu = new Menu(
                WindowGlyphs.ROWS,
                WindowGlyphs.title(player.getServer(), WindowGlyphs.Window.SKRZYNKI, "<dark_purple>Skrzynki"));
        int[] slots = centered(crates.size(), 9);
        for (int i = 0; i < crates.size() && i < slots.length; i++) {
            Crate crate = crates.get(i);
            menu.set(27 + slots[i], crateIcon(hunter, crate), (clicked, click) -> {
                if (click == ClickType.RIGHT || click == ClickType.SHIFT_RIGHT) {
                    buyKey(clicked, hunter, crate, click == ClickType.SHIFT_RIGHT ? 5 : 1);
                    crates(clicked, hunter);
                } else {
                    openCrate(clicked, hunter, crate);
                }
            });
        }
        menu.set(48, mcoinIcon(player), (clicked, click) -> buyMcoins(clicked));
        menu.set(
                50,
                Menus.icon(
                        Material.BLAZE_POWDER,
                        "<light_purple>Ślady strzałów",
                        List.of("<gray>Sam wygląd strzału, za mcoiny.", "", "<yellow>Kliknij, aby otworzyć")),
                (clicked, click) -> trails(clicked, hunter));
        menu.open(player);
    }

    private static ItemStack crateIcon(Hunter hunter, Crate crate) {
        List<String> lore = new ArrayList<>();
        lore.add("<gray>Klucze: <white>" + hunter.keys(crate.id()));
        lore.add("<gray>Klucz: <aqua>" + Text.number(crate.keyPrice()) + " mcoin");
        if (crate.keyDropOdds() > 0) {
            lore.add("<dark_gray>Klucz wypada też z łapania (1 na " + Text.number(crate.keyDropOdds()) + ")");
        }
        lore.add("");
        lore.add("<gray>Możesz wylosować:");
        List<Crate.Entry> sorted = new ArrayList<>(crate.rewards());
        sorted.sort((a, b) -> Long.compare(b.weight(), a.weight()));
        for (Crate.Entry entry : sorted) {
            lore.add(" " + entry.reward().displayName() + " <dark_gray>" + CrateLook.percent(crate.chance(entry)));
        }
        lore.add("");
        lore.add(hunter.keys(crate.id()) > 0 ? "<green>Lewy klik: otwórz" : "<red>Nie masz klucza");
        lore.add("<yellow>Prawy klik: kup klucz <gray>(shift: 5 kluczy)");
        ItemStack icon = Menus.icon(CrateLook.crateIcon(crate), crate.displayName(), lore);
        icon.setAmount(Math.clamp(hunter.keys(crate.id()), 1, 64));
        return icon;
    }

    private ItemStack mcoinIcon(Player player) {
        long mcoins = profiles()
                .flatMap(p -> p.profile(player.getUniqueId()))
                .map(PlayerProfile::mcoins)
                .orElse(0L);
        return Menus.icon(
                Material.AMETHYST_SHARD,
                "<aqua>Masz " + Text.number(mcoins) + " mcoin",
                List.of("<gray>Mcoiny są wspólne dla całego serwera.", "", "<yellow>Kliknij, aby kupić mcoiny"));
    }

    /** Closes the menu and sends a link to where mcoins are bought. */
    private static void buyMcoins(Player player) {
        player.closeInventory();
        player.sendMessage(Text.text("<aqua>Mcoiny kupisz na <white><u>mchosting.pl</u></white> <gray>(kliknij)")
                .clickEvent(ClickEvent.openUrl(Mcoins.SHOP_URL))
                .hoverEvent(HoverEvent.showText(Text.text("<gray>Otwórz " + Mcoins.SHOP_URL))));
    }

    void trails(Player player, Hunter hunter) {
        Menu menu = new Menu(
                WindowGlyphs.ROWS,
                WindowGlyphs.title(player.getServer(), WindowGlyphs.Window.SLADY, "<dark_purple>Ślady strzałów"));
        List<Map.Entry<Trail, Long>> sold = config.trailPrices().entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .toList();
        int[] slots = centered(sold.size(), 9);
        for (int i = 0; i < sold.size() && i < slots.length; i++) {
            Trail trail = sold.get(i).getKey();
            long price = sold.get(i).getValue();
            boolean owned = hunter.owns(trail);
            boolean chosen = hunter.trail().filter(trail::equals).isPresent();
            List<String> lore = new ArrayList<>();
            lore.add("<gray>Tylko wygląd strzału.");
            lore.add("");
            if (chosen) {
                lore.add("<green>Używasz go");
            } else if (owned) {
                lore.add("<yellow>Kliknij, aby używać");
            } else {
                lore.add("<gray>Cena: <aqua>" + Text.number(price) + " mcoin");
                lore.add("<yellow>Kliknij, aby kupić");
            }
            ItemStack icon = Menus.icon(TrailLook.icon(trail), trail.fancyName(), lore);
            if (chosen) {
                icon.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
            }
            menu.set(27 + slots[i], icon, (clicked, click) -> {
                if (!hunter.owns(trail) && !pay(clicked, price)) {
                    return;
                }
                hunter.addTrail(trail);
                hunter.chooseTrail(Optional.of(trail));
                clicked.playSound(BUY_SOUND);
                trails(clicked, hunter);
            });
        }
        menu.set(
                49,
                Menus.icon(Material.ARROW, "<gray>Ślad broni", List.of("<gray>Wraca zwykły ślad Twojej broni.")),
                (clicked, click) -> {
                    hunter.chooseTrail(Optional.empty());
                    trails(clicked, hunter);
                });
        menu.set(
                45,
                Menus.icon(Material.CHEST, "<gray>← Skrzynki", List.of()),
                (clicked, click) -> crates(clicked, hunter));
        menu.open(player);
    }

    /**
     * A floating crate on the square was clicked: {@code preview} (left click) shows what it gives
     * and sells keys; a right click opens it right there with a key.
     */
    void standClick(Player player, Hunter hunter, CrateStands.Stand stand, boolean preview) {
        Optional<Crate> found = config.crate(stand.crate());
        if (found.isEmpty()) {
            deny(player, "<red>Tej skrzyni nie ma teraz w sklepie.");
            return;
        }
        Crate crate = found.get();
        if (preview) {
            rewards(player, hunter, crate, stand);
            return;
        }
        if (wheel.spinning(player)) {
            return;
        }
        if (hunter.keys(crate.id()) <= 0) {
            deny(
                    player,
                    "<red>Nie masz klucza do: " + crate.displayName()
                            + "<red>. <yellow>Lewy klik na skrzynię pokaże nagrody i sprzeda klucz.");
            return;
        }
        wheel.openAt(player, hunter, crate, stand);
    }

    /** What a crate on the square can give, with chances, and its keys. */
    private void rewards(Player player, Hunter hunter, Crate crate, CrateStands.Stand stand) {
        Menu menu = new Menu(
                WindowGlyphs.ROWS,
                WindowGlyphs.title(player.getServer(), WindowGlyphs.Window.SKRZYNKI, "<dark_purple>Co wypada"));
        List<Crate.Entry> sorted = new ArrayList<>(crate.rewards());
        sorted.sort((a, b) -> Long.compare(b.weight(), a.weight()));
        int[] slots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34};
        for (int i = 0; i < sorted.size() && i < slots.length; i++) {
            menu.set(slots[i], CrateLook.rewardItem(crate, sorted.get(i).reward()));
        }
        List<String> lore = new ArrayList<>();
        lore.add("<gray>Klucze: <white>" + hunter.keys(crate.id()));
        lore.add("<gray>Klucz: <aqua>" + Text.number(crate.keyPrice()) + " mcoin");
        if (crate.keyDropOdds() > 0) {
            lore.add("<dark_gray>Klucz wypada też z łapania (1 na " + Text.number(crate.keyDropOdds()) + ")");
        }
        lore.add("");
        lore.add(hunter.keys(crate.id()) > 0 ? "<green>Lewy klik: otwórz tutaj" : "<red>Nie masz klucza");
        lore.add("<yellow>Prawy klik: kup klucz <gray>(shift: 5 kluczy)");
        ItemStack icon = Menus.icon(CrateLook.crateIcon(crate), crate.displayName(), lore);
        icon.setAmount(Math.clamp(hunter.keys(crate.id()), 1, 64));
        menu.set(49, icon, (clicked, click) -> {
            if (click == ClickType.RIGHT || click == ClickType.SHIFT_RIGHT) {
                buyKey(clicked, hunter, crate, click == ClickType.SHIFT_RIGHT ? 5 : 1);
                rewards(clicked, hunter, crate, stand);
            } else {
                clicked.closeInventory();
                standClick(clicked, hunter, stand, false);
            }
        });
        menu.open(player);
    }

    private void openCrate(Player player, Hunter hunter, Crate crate) {
        if (wheel.spinning(player)) {
            return;
        }
        if (hunter.keys(crate.id()) <= 0) {
            deny(player, "<red>Nie masz klucza do tej skrzyni. <yellow>Prawy klik kupuje klucz.");
            return;
        }
        wheel.open(player, hunter, crate);
    }

    private void buyKey(Player player, Hunter hunter, Crate crate, int count) {
        long price = Money.times(crate.keyPrice(), count);
        if (!pay(player, price)) {
            return;
        }
        hunter.addKeys(crate.id(), count);
        player.playSound(BUY_SOUND);
        player.sendMessage(Text.text("<green>Kupiono kluczy: <white>" + count + "</white> do " + crate.displayName()));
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
            deny(player, "<red>Masz za mało mcoinów (potrzeba <aqua>" + Text.number(price) + "</aqua>).");
            return false;
        }
    }

    private static void deny(Player player, String message) {
        player.playSound(DENY_SOUND);
        player.sendMessage(Text.text(message));
    }

    private Optional<ProfileService> profiles() {
        return Optional.ofNullable(plugin.getServer().getServicesManager().load(ProfileService.class));
    }

    /** Columns for {@code count} items centred in a row of {@code width}. */
    static int[] centered(int count, int width) {
        int shown = Math.min(count, width);
        int[] columns = new int[shown];
        int gap = shown <= (width + 1) / 2 ? 2 : 1;
        int used = (shown - 1) * gap + 1;
        int start = (width - used) / 2;
        for (int i = 0; i < shown; i++) {
            columns[i] = start + i * gap;
        }
        return columns;
    }
}
