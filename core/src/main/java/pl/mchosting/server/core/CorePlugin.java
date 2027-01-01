package pl.mchosting.server.core;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.time.Clock;
import java.time.Duration;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.title.Title;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import pl.mchosting.server.api.Figures;
import pl.mchosting.server.api.ProfileService;
import pl.mchosting.server.api.ResetPlan;

public final class CorePlugin extends JavaPlugin {

    private static final long AUTOSAVE_TICKS = 20L * 60 * 5;
    private static final long MINUTE_TICKS = 20L * 60;
    /**
     * The resource pack downloads between pre-login and join, which can take minutes on a slow
     * connection; a preload forgotten before the join would kick the player.
     */
    private static final Duration PENDING_MAX_AGE = Duration.ofMinutes(10);

    private static final Sound LEVEL_UP_SOUND =
            Sound.sound(Key.key("entity.player.levelup"), Sound.Source.MASTER, 1f, 1f);

    private ExecutorService io;
    private ProfileManager profiles;
    private final ActivePlaytime playtime = new ActivePlaytime();
    private final FigureStage figures = new FigureStage(this);

    @Override
    public void onLoad() {
        getServer().getServicesManager().register(ResetPlan.class, CoreReset.plan(), this, ServicePriority.Normal);
    }

    @Override
    public void onEnable() {
        // First of all: whatever reads its saves before the full reset would write them back later.
        if (!ResetStart.run(this)) {
            return;
        }
        io = Executors.newSingleThreadExecutor(
                Thread.ofPlatform().name("mchosting-accounts").daemon().factory());
        profiles = new ProfileManager(
                new FileProfileStore(getDataPath().resolve("profiles")),
                io,
                Clock.systemUTC(),
                getLogger(),
                this::announceLevelUp);

        getServer().getServicesManager().register(ProfileService.class, profiles, this, ServicePriority.Normal);
        getServer().getServicesManager().register(Figures.class, figures, this, ServicePriority.Normal);
        figures.start();
        getServer().getPluginManager().registerEvents(new ProfileLifecycleListener(profiles, getLogger()), this);
        getServer().getScheduler().runTaskTimer(this, this::autosave, AUTOSAVE_TICKS, AUTOSAVE_TICKS);
        startMcoinDelivery();
        getServer().getScheduler().runTaskTimer(this, this::playtimeMinute, MINUTE_TICKS, MINUTE_TICKS);
        ResetCommand reset = new ResetCommand(this);
        getServer().getPluginManager().registerEvents(reset, this);
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            event.registrar().register(ProfileCommand.create(profiles), "Pokazuje Twój poziom konta");
            event.registrar().register(reset.create(), "Pełny reset wszystkich trybów (tylko Właściciel)");
            event.registrar().register(AccountAdminCommand.create(profiles), "Konto gracza (dla obsługi)");
        });
    }

    /** Account XP for active play in any game (Fiq 21.12.2026), checked once a minute. */
    private void playtimeMinute() {
        Set<UUID> online = new HashSet<>();
        for (Player player : getServer().getOnlinePlayers()) {
            UUID id = player.getUniqueId();
            online.add(id);
            Location at = player.getLocation();
            long pose = Objects.hash(
                    at.getWorld() == null ? "" : at.getWorld().getName(),
                    at.getBlockX(),
                    at.getBlockY(),
                    at.getBlockZ(),
                    Math.round(at.getYaw() / 10),
                    Math.round(at.getPitch() / 10));
            long xp = playtime.minute(id, pose);
            if (xp > 0 && profiles.profile(id).isPresent()) {
                profiles.addXp(id, xp);
            }
        }
        playtime.keepOnly(online);
    }

    /** Mcoins bought on the website reach players only with the website's key in config.yml. */
    private void startMcoinDelivery() {
        saveDefaultConfig();
        String key = getConfig().getString("mcoins.key", "").trim();
        if (key.isEmpty()) {
            getLogger().info("Mcoiny ze strony wyłączone: brak mcoins.key w config.yml");
            return;
        }
        McoinDelivery delivery = new McoinDelivery(
                this, profiles, getConfig().getString("mcoins.panel-url", "https://mchosting.pl"), key, io);
        getServer().getPluginManager().registerEvents(delivery, this);
        delivery.load();
        getServer()
                .getScheduler()
                .runTaskTimer(this, delivery::claimOnline, McoinDelivery.EVERY_TICKS, McoinDelivery.EVERY_TICKS);
    }

    @Override
    public void onDisable() {
        figures.clear();
        if (profiles == null) {
            return;
        }
        // Server is stopping: the only moment we wait for the disk on the main thread.
        profiles.saveAll();
        io.shutdown();
        try {
            if (!io.awaitTermination(30, TimeUnit.SECONDS)) {
                getLogger().severe("Saving accounts did not finish in 30 seconds");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void autosave() {
        profiles.saveChanged();
        profiles.forgetStalePending(PENDING_MAX_AGE);
    }

    private void announceLevelUp(UUID playerId, int level) {
        getServer().getScheduler().runTask(this, () -> {
            Player player = getServer().getPlayer(playerId);
            if (player == null) {
                return;
            }
            String text = String.valueOf(level);
            player.showTitle(Title.title(
                    MiniMessage.miniMessage().deserialize("<gold>Poziom <level>!", Placeholder.unparsed("level", text)),
                    MiniMessage.miniMessage().deserialize("<gray>Gratulacje, grasz coraz lepiej")));
            player.playSound(LEVEL_UP_SOUND);
        });
    }
}
