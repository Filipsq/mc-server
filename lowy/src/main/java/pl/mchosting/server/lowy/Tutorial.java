package pl.mchosting.server.lowy;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.title.Title;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

/**
 * The tutorial for new hunters: a bar at the top of the screen names the step, a glowing path on
 * the ground leads to where it happens, and each done step gives a sound and the next one. Every
 * player starts it on their first visit; once finished or skipped it never comes back by itself.
 */
final class Tutorial {

    private static final Sound STEP_SOUND =
            Sound.sound(Key.key("entity.player.levelup"), Sound.Source.MASTER, 0.7f, 1.4f);
    private static final Sound DONE_SOUND =
            Sound.sound(Key.key("ui.toast.challenge_complete"), Sound.Source.MASTER, 0.8f, 1f);
    private static final Particle.DustOptions PATH = new Particle.DustOptions(Color.fromRGB(255, 205, 60), 1.3f);
    /** The path shows this many blocks ahead of the player. */
    private static final double PATH_LENGTH = 14;

    private static final double PATH_STEP = 0.8;
    /** Close enough to the goal: only the glowing column over it stays. */
    private static final double NEAR = 2.5;
    /** So much range ends the step at the shooting range without a golden hit: 30 shots at the first target. */
    private static final long RANGE_WITHOUT_GOLD = 60;

    private final Plugin plugin;
    private final HuntGame game;
    private final Map<UUID, BossBar> bars = new HashMap<>();

    Tutorial(Plugin plugin, HuntGame game) {
        this.plugin = plugin;
        this.game = game;
    }

    /** Twice a second: checks the steps, keeps the bar and draws the path. */
    void tick() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            UUID playerId = player.getUniqueId();
            Optional<Hunter> found = game.playing(player) ? game.hunter(player) : Optional.empty();
            if (found.isEmpty()) {
                hide(player);
                continue;
            }
            Hunter hunter = found.get();
            if (hunter.tutorial() < 0) {
                // A save from before the tutorial: everyone who has not finished it gets it once.
                hunter.setTutorial(0);
            }
            Optional<TutorialStep> step = TutorialStep.of(hunter.tutorial());
            if (step.isEmpty()) {
                hide(player);
                continue;
            }
            if (!bars.containsKey(playerId)) {
                show(player, step.get());
            }
            if (done(player, hunter, step.get())) {
                advance(player, hunter, step.get());
                continue;
            }
            drawPath(player, step.get());
        }
    }

    /** A hotbar item was used or a trader clicked: some steps wait for that. */
    void signal(Player player, String signal) {
        game.hunter(player)
                .ifPresent(hunter -> TutorialStep.of(hunter.tutorial())
                        .filter(step -> switch (step) {
                            case STRZELNICA -> signal.equals(HuntGame.GOLDEN_FIELD);
                            case SMYCZ -> signal.equals(HuntGame.ITEM_PENS) || signal.equals("handlarz:ZWIERZETA");
                            case HANDLARZE ->
                                signal.equals("handlarz:BRON")
                                        || signal.equals("handlarz:ULEPSZENIA")
                                        || signal.equals("handlarz:TARCZE");
                            case BANKIER -> signal.equals("handlarz:BANKIER");
                            case KSIEGA -> signal.equals(HuntGame.ITEM_BOOK);
                            default -> false;
                        })
                        .ifPresent(step -> advance(player, hunter, step)));
    }

    /** {@code /lowy samouczek}: from the start again, without a second reward. */
    void restart(Player player, Hunter hunter) {
        int saved = hunter.tutorial();
        // The first run, not finished yet, starts over and still gives its reward at the end.
        boolean firstRun = TutorialStep.of(saved).isPresent() && !TutorialStep.replay(saved);
        hunter.setTutorial(firstRun ? 0 : TutorialStep.REPLAY);
        hide(player);
        player.sendMessage(
                Text.text("<yellow>Samouczek od początku. <gray>Pominiesz go: <white>/lowy samouczek pomin"));
    }

    /** {@code /lowy samouczek pomin}. */
    void skip(Player player, Hunter hunter) {
        hunter.setTutorial(TutorialStep.DONE);
        hide(player);
        player.sendMessage(Text.text("<gray>Samouczek pominięty. Wrócisz do niego: <white>/lowy samouczek"));
    }

    private boolean done(Player player, Hunter hunter, TutorialStep step) {
        return switch (step) {
            case ZAGRODA -> game.penSettled(player);
            case CELOWNIK -> game.isAiming(player);
            case ZLAP -> hunter.caught() > 0;
            case DRUZYNA -> !hunter.team().isEmpty();
            // The weapon shoots by itself, so the golden field is what there is to learn. Whoever does not find it goes
            // on after half a minute. Without a pen there is no training spot: nothing to show then.
            case STRZELNICA -> hunter.range() >= RANGE_WITHOUT_GOLD || !game.hasPen(player);
            default -> false;
        };
    }

    private void advance(Player player, Hunter hunter, TutorialStep step) {
        boolean replay = TutorialStep.replay(hunter.tutorial());
        int next = step.next(replay);
        hunter.setTutorial(next);
        Optional<TutorialStep> following = TutorialStep.of(next);
        if (following.isEmpty()) {
            finish(player, hunter, replay);
            return;
        }
        player.playSound(STEP_SOUND);
        show(player, following.get());
        player.showTitle(Title.title(
                Text.text("<green>✔ <white>" + step.title()),
                Text.text("<yellow>Teraz: " + following.get().title()),
                Title.Times.times(Duration.ofMillis(150), Duration.ofMillis(1800), Duration.ofMillis(400))));
    }

    private void finish(Player player, Hunter hunter, boolean replay) {
        hide(player);
        player.playSound(DONE_SOUND);
        if (!replay) {
            hunter.earn(TutorialStep.REWARD);
        }
        game.saveNow(player);
        player.showTitle(Title.title(
                Text.text("<gold><b>Samouczek ukończony!"),
                Text.text(
                        replay
                                ? "<gray>Powodzenia na łowach"
                                : "<yellow>+" + Text.number(TutorialStep.REWARD) + " ⛁")));
        player.sendMessage(Text.text("<gold>Gotowe! <gray>Kompas na pasku przenosi do krain, a od krainy 6"
                + " możesz się odrodzić u Bankiera po stałe bonusy. Samouczek powtórzysz: <white>/lowy samouczek"));
    }

    private void show(Player player, TutorialStep step) {
        BossBar bar = bars.computeIfAbsent(player.getUniqueId(), id -> {
            BossBar created = BossBar.bossBar(Text.text(""), 0f, BossBar.Color.YELLOW, BossBar.Overlay.NOTCHED_10);
            player.showBossBar(created);
            return created;
        });
        bar.name(Text.text("<yellow>Samouczek " + step.counter() + ": <white>" + step.title()));
        bar.progress((float) step.ordinal() / TutorialStep.values().length);
        player.sendMessage(Text.text(
                "<yellow>Samouczek " + step.counter() + " • <white>" + step.title() + "<gray>: " + step.hint()));
    }

    private void hide(Player player) {
        BossBar bar = bars.remove(player.getUniqueId());
        if (bar != null) {
            player.hideBossBar(bar);
        }
    }

    /** Only the player sees the path: dots on the ground towards the goal, and a column over it. */
    private void drawPath(Player player, TutorialStep step) {
        if (game.isAiming(player) || game.isFollowing(player) || game.isTraining(player)) {
            return;
        }
        Optional<Location> goal = game.guideTarget(player, step.guide());
        if (goal.isEmpty() || goal.get().getWorld() != player.getWorld()) {
            return;
        }
        Location target = goal.get();
        Location from = player.getLocation();
        for (double up = 0; up < 3; up += 0.5) {
            player.spawnParticle(Particle.END_ROD, target.clone().add(0, up, 0), 1, 0.05, 0, 0.05, 0);
        }
        Vector toGoal = target.toVector().subtract(from.toVector()).setY(0);
        double distance = toGoal.length();
        if (distance < NEAR) {
            return;
        }
        Vector direction = toGoal.normalize();
        double length = Math.min(distance, PATH_LENGTH);
        for (double along = 1; along < length; along += PATH_STEP) {
            Location dot = from.clone().add(direction.clone().multiply(along));
            dot.setY(from.getY() + 0.15);
            player.spawnParticle(Particle.DUST, dot, 1, 0, 0, 0, 0, PATH);
        }
    }
}
