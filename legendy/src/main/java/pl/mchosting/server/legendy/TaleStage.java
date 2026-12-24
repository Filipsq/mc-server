package pl.mchosting.server.legendy;

import java.time.Duration;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;
import pl.mchosting.server.api.Figures;
import pl.mchosting.server.legendy.Expedition.Member;

/**
 * Plays a {@link Tale} on its glade. Those who watch look through a camera and nobody else sees any of it. Everybody may
 * stop watching with Shift, for themselves only; at the end they stand where they stood.
 */
final class TaleStage {
    /** Ticks a player's game knows the camera before they look through it, and before the curtain opens. */
    private static final int KNOWN = 2, SETTLED = 10;
    /** Ticks after which it begins even if somebody's game has not heard of the camera: they do not see the tale. */
    private static final int PATIENCE = 60;
    /** Ticks after the first one during which a key still held from before does not skip. */
    private static final int HELD = 10;
    /** Ticks in which the curtain opens, falls and stays down; quicker where the picture is cut. */
    private static final int OPENS = 12, FALLS = 6, STAYS = 4, CUTS = 3;

    private static final int CARD = 46;
    /** Ticks between two repeats of what stays on the screen. */
    private static final int REPEAT = 20;

    private static final double SIGHT = 48;
    /** Too small to be seen. */
    private static final float NOTHING = .001f;

    /** Somebody who watches, and how they were before. */
    private static final class Viewer {
        final Member m;
        final Location home;
        final GameMode mode;
        final boolean wings;
        final Set<Entity> away = new HashSet<>();
        final BossBar top;
        int known;
        boolean released;
        /** Ticks since they pressed the key to skip, or -1. */
        int skips = -1;

        Component low = Component.empty();

        Viewer(Member m, BossBar top) {
            this.m = m;
            this.top = top;
            home = m.player.getLocation();
            mode = m.player.getGameMode();
            wings = m.player.getAllowFlight();
        }
    }

    private final Plugin plugin = JavaPlugin.getProvidingPlugin(TaleStage.class);
    private final Tale tale;
    /** The middle of the glade, on the ground. */
    private final Location middle;

    private final long day;
    private final Map<Member, Viewer> viewers = new LinkedHashMap<>();
    private final Map<Tale.Role, Figures.Actor> cast = new LinkedHashMap<>();
    private final SteadyCamera camera, second;
    private final RigBoss boss;
    private int age, t = -1;

    TaleStage(Tale tale, Location middle, Collection<Member> watching) {
        this.tale = tale;
        this.middle = middle;
        day = Wilds.time(tale.region());
        camera = new SteadyCamera(middle, tale.eye(0));
        second = new SteadyCamera(middle, tale.eye(tale.cut()));
        boss = new RigBoss(place(tale.boss().x(), 0, tale.boss().z()), tale.region(), this::players);
        Figures figures = Bukkit.getServicesManager().load(Figures.class);
        for (Tale.Role role : tale.roles()) {
            Location at = place(role.x(), 0, role.z());
            Objects.requireNonNull(figures)
                    .act(
                            role.figure(),
                            new Figures.Place(at.getWorld().getUID(), at.getX(), at.getY(), at.getZ(), role.yaw()),
                            Figures.Style.of(role.scale()).shadowless(),
                            this::ids)
                    .ifPresent(actor -> {
                        if (role.growth().length > 0) actor.grow(NOTHING, 0);
                        cast.put(role, actor);
                    });
        }
        for (Member m : watching) sit(m);
    }

    /** Whether the player's game can show a tale at all; there are figures only where everybody has the pack. */
    static boolean sees(Member m) {
        return m.player.hasResourcePack()
                && Bukkit.getServer().isResourcePackRequired()
                && Bukkit.getServicesManager().isProvidedFor(Figures.class);
    }

    private Location place(double x, double y, double z) {
        return middle.clone().add(x, y, z);
    }

    private Set<UUID> ids() {
        return viewers.keySet().stream().map(m -> m.player.getUniqueId()).collect(Collectors.toSet());
    }

    private List<Player> players() {
        return viewers.keySet().stream().map(m -> m.player).toList();
    }

    boolean watched(Member m) {
        return viewers.containsKey(m);
    }

    boolean empty() {
        return viewers.isEmpty();
    }

    // ---------------------------------------------------------------------------------------- who watches

    private void sit(Member m) {
        Player player = m.player;
        BossBar top = BossBar.bossBar(TaleFace.top(tale), 0, BossBar.Color.BLUE, BossBar.Overlay.PROGRESS);
        Viewer viewer = new Viewer(m, top);
        viewers.put(m, viewer);
        player.closeInventory();
        curtain(player, 0, 40, 0);
        player.showEntity(plugin, camera.entity);
        player.showEntity(plugin, second.entity);
        player.leaveVehicle();
        player.setVelocity(new Vector());
        player.setGameMode(GameMode.SPECTATOR);
        around(viewer);
    }

    /** Takes whatever does not belong to the tale out of the sight of somebody: companions, the partner, portals. */
    private void around(Viewer viewer) {
        Player player = viewer.m.player;
        for (Entity e : middle.getWorld()
                .getNearbyEntities(
                        middle, SIGHT, SIGHT, SIGHT, e -> e.isVisibleByDefault() && !(e instanceof Interaction))) {
            // What they did not see before stays out of sight afterwards, too.
            if (e == player || !player.canSee(e)) continue;
            viewer.away.add(e);
            player.hideEntity(plugin, e);
        }
    }

    /** The same for all who watch, when whoever has skipped is back in the glade with all their companions. */
    void veil() {
        viewers.values().forEach(this::around);
    }

    /** Whether somebody still looks through a camera, which only the end of the tale may take from them. */
    boolean holds(Member m) {
        Viewer viewer = viewers.get(m);
        return viewer != null && viewer.known >= KNOWN;
    }

    /** Somebody stops watching: they stand where they stood, and everything is as it was before. */
    void leave(Member m) {
        Viewer viewer = viewers.remove(m);
        if (viewer == null) return;
        Player player = m.player;
        player.hideBossBar(viewer.top);
        player.sendActionBar(Component.empty());
        for (String sound :
                tale.sounds().stream().map(Tale.Sound::key).distinct().toList()) {
            // What sounds at the end may fade away by itself.
            if (t < tale.end() || !sound.equals(tale.sounds().getLast().key())) player.stopSound(sound);
        }
        for (Entity e : viewer.away) if (e.isValid()) player.showEntity(plugin, e);
        player.setPlayerTime(day, false);
        player.setSpectatorTarget(null);
        player.setGameMode(viewer.mode);
        player.setAllowFlight(viewer.wings);
        if (player.getWorld() == viewer.home.getWorld()) player.teleport(viewer.home);
    }

    /** Takes the stage away. */
    void remove() {
        for (Member m : List.copyOf(viewers.keySet())) leave(m);
        cast.values().forEach(Figures.Figure::remove);
        cast.clear();
        boss.remove();
        camera.entity.remove();
        second.entity.remove();
    }

    // ---------------------------------------------------------------------------------------- the tale

    /** One tick; false once nobody watches any more. */
    boolean tick() {
        age++;
        for (Viewer viewer : List.copyOf(viewers.values())) watch(viewer);
        if (viewers.isEmpty()) return false;
        if (t < 0 && !ready()) return true;
        t++;
        play();
        for (Viewer viewer : List.copyOf(viewers.values())) {
            if (viewer.skips < 0 && t < tale.end()) show(viewer);
            else if (viewer.skips < 0 || viewer.skips > FALLS) {
                Theatre.saw(viewer.m, tale.region());
                leave(viewer.m);
            }
        }
        return !viewers.isEmpty();
    }

    /** Whether everybody looks through the camera; whoever does not even after a while only waits for the others. */
    private boolean ready() {
        for (Viewer viewer : List.copyOf(viewers.values())) {
            if (viewer.known >= KNOWN + SETTLED) continue;
            if (age < PATIENCE) return false;
            leave(viewer.m);
        }
        return !viewers.isEmpty();
    }

    /** Keeps the view of somebody where it belongs, and listens whether they want to skip. */
    private void watch(Viewer viewer) {
        Player player = viewer.m.player;
        around(viewer);
        for (SteadyCamera one : List.of(camera, second))
            if (!player.canSee(one.entity)) player.showEntity(plugin, one.entity);
        SteadyCamera now = tale.after(t) ? second : camera;
        // A game that does not know the camera would not look through it, and would never be told again.
        if (now.entity.isTrackedBy(player)) viewer.known++;
        if (viewer.known >= KNOWN && player.getSpectatorTarget() != now.entity) player.setSpectatorTarget(now.entity);
        // The curtain is down until everybody is ready.
        if (t < 0 && age % REPEAT == 0) curtain(player, 0, 2 * REPEAT, 0);
        if (viewer.skips >= 0) viewer.skips++;
        boolean pressed = player.getCurrentInput().isSneak();
        if (!pressed) viewer.released = true;
        else if (viewer.released && viewer.skips < 0 && t > HELD && t < tale.end() - FALLS) {
            viewer.skips = 0;
            curtain(player, FALLS, STAYS, OPENS);
        }
    }

    private void play() {
        camera.move(tale.eye(Math.min(t + 1, tale.cut() - 1)));
        second.move(tale.eye(Math.max(t + 1, tale.cut())));
        cast.forEach((role, actor) -> {
            if (t == role.plays()) actor.play();
            for (Tale.Growth growth : role.growth()) if (t == growth.at()) actor.grow(growth.times(), growth.ticks());
        });
        cast.entrySet().removeIf(entry -> {
            if (t < entry.getKey().leaves()) return false;
            entry.getValue().remove();
            return true;
        });
        boss();
        for (Tale.Moment moment : tale.moments())
            if (t >= moment.from() && t < moment.to())
                trick(moment.trick(), place(moment.x(), moment.y(), moment.z()), t - moment.from());
        for (Tale.Sound sound : tale.sounds())
            if (t == sound.at())
                for (Member m : viewers.keySet())
                    if (m.loadout.volume > 0) Sfx.stage(m.player, sound.key(), m.loadout.volume / 100f);
    }

    private void boss() {
        Tale.Boss who = tale.boss();
        // He falls from the sky before anybody sees him, and is there when he touches the ground.
        int since = t - who.lands() + boss.drop();
        if (since < 0) return;
        if (tale.after(t)) {
            boss.remove();
            return;
        }
        if (t == who.raises()) boss.attack(0, tale.cut() - who.raises());
        if (since % 5 == 0) boss.frame(0, false);
        boss.tick();
        if (t < who.lands()) return;
        for (Player player : players())
            for (Entity bone : boss.bones()) if (!player.canSee(bone)) player.showEntity(plugin, bone);
    }

    // ---------------------------------------------------------------------------------------- the screen

    private void show(Viewer viewer) {
        Player player = viewer.m.player;
        if (t == 0) {
            player.showBossBar(viewer.top);
            curtain(player, 0, 0, OPENS);
        }
        if (t == tale.boss().card())
            player.showTitle(Title.title(TaleFace.boss(tale), Component.empty(), times(CUTS, CARD - 2 * CUTS, CUTS)));
        if (t == tale.cut() - CUTS) curtain(player, CUTS, CUTS, OPENS - CUTS);
        if (t == tale.end() - FALLS) curtain(player, FALLS, STAYS, OPENS);
        long time = tale.time(t, day);
        if (time != tale.time(t - 1, day)) player.setPlayerTime(time, false);
        Component low = TaleFace.low(tale, t, t > HELD && t < tale.end() - FALLS);
        if (t % REPEAT == 0 || !low.equals(viewer.low)) player.sendActionBar(low);
        viewer.low = low;
    }

    /** Makes the screen dark: it falls, stays and opens again in so many ticks. */
    private static void curtain(Player player, int falls, int stays, int opens) {
        player.showTitle(Title.title(Arrival.sheet(), Component.empty(), times(falls, stays, opens)));
    }

    private static Title.Times times(int in, int stay, int out) {
        return Title.Times.times(
                Duration.ofMillis(in * 50L), Duration.ofMillis(stay * 50L), Duration.ofMillis(out * 50L));
    }

    // ---------------------------------------------------------------------------------------- the air

    private void trick(Tale.Trick trick, Location at, int since) {
        switch (trick) {
            case FIREFLIES -> {
                if (since % 5 == 0) puff(Particle.FIREFLY, at, 1, 2.5, 1, 0, null);
            }
            case WONDER -> {
                puff(Particle.WAX_ON, at, 5, .3, .35, 2, null);
                puff(Particle.END_ROD, at, 2, .25, .3, .02, null);
            }
            case SMOKE -> {
                puff(Particle.LARGE_SMOKE, at, 4, .7, .1, .02, null);
                puff(Particle.WITCH, at, 3, .8, .3, 0, null);
                if (since % 3 == 0) puff(Particle.SCULK_SOUL, at, 1, .7, .1, .03, null);
            }
            case GLINT -> {
                puff(Particle.WAX_OFF, at, 8, .3, .15, 3, null);
                puff(Particle.END_ROD, at, 3, .15, .1, .04, null);
            }
            case JOLT -> {
                puff(Particle.BLOCK, at, 26, .6, .05, 1, ground());
                puff(Particle.CRIT, at.add(0, .8, 0), 10, .5, .4, .2, null);
            }
            case BURST -> {
                puff(Particle.FLASH, at, 1, 0, 0, 0, Color.fromRGB(0xffe2a0));
                puff(Particle.EXPLOSION, at, 7, .9, .8, 0, null);
                puff(Particle.LARGE_SMOKE, at, 45, 1, .8, .08, null);
                puff(Particle.TOTEM_OF_UNDYING, at, 40, .5, .6, .5, null);
            }
        }
    }

    private Object ground() {
        return place(tale.boss().x(), -1, tale.boss().z()).getBlock().getBlockData();
    }

    /** @param wide how far around the place, and {@code high} up and down */
    private void puff(Particle particle, Location at, int count, double wide, double high, double speed, Object data) {
        at.getWorld()
                .spawnParticle(
                        particle, players(), null, at.getX(), at.getY(), at.getZ(), count, wide, high, wide, speed,
                        data, true);
    }
}
