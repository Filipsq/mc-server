package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.*;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.HatchTimeline.Phase;
import pl.mchosting.server.legendy.HatchTimeline.Pose;

/**
 * One player's hatching, drawn with its own entities between the player and the exhibit: a copy of the egg rises in
 * the light of its region, rocks harder and harder while cracks appear, bursts into shards with a flash and leaves
 * the companion with its name and rarity. The exhibit egg is never touched. {@link HatchTimeline} says what happens
 * when; this class only draws it, one sample every lobby frame (5 ticks), the client interpolates in between.
 *
 * <p>The egg copy, the companion and its name are visible to everybody in the lobby (a duo partner sees what
 * hatched); cracks, shards, particles and sounds are for the opening player only, so two players opening eggs side by
 * side do not disturb each other. Sneaking (Shift) skips to the burst.
 */
final class HatchAnimation {
    private static final int COLUMNS = 5;
    private static final int[] RARITY = {0xFFFFFF, 0x55FF55, 0x55FFFF, 0xFF55FF, 0xFFAA00, 0xFF5555, 0xFF67C9};
    /** Where the cracks sit on the shell (x, y relative to the egg's size) and how they lean, in degrees. */
    private static final float[][] CRACKS = {{-.08f, .05f, 24}, {.1f, -.12f, -38}, {.02f, .2f, 68}};

    private static final class Pull {
        final int hero;
        final boolean fresh;
        final Location at;
        final float size;
        ItemDisplay model;
        final List<TextDisplay> cracks = new ArrayList<>();
        final List<TextDisplay> shards = new ArrayList<>();
        TextDisplay label;

        Pull(int hero, boolean fresh, Location at, float size) {
            this.hero = hero;
            this.fresh = fresh;
            this.at = at;
            this.size = size;
        }
    }

    final int egg;
    private final Member opener;
    private final Player player;
    private final HatchTimeline timeline;
    private final List<Pull> pulls = new ArrayList<>();
    private final Color regionColor;
    private final int[] shellColors;
    /** 0..3, the player's effect quality: fewer shards and particles on the low settings. */
    private final int quality;

    /** The pull whose reveal is heard. */
    private final int loudest;

    private int tick;

    HatchAnimation(Expedition room, Member opener, int egg, List<Integer> heroes, List<Boolean> fresh) {
        this.opener = opener;
        this.player = opener.player;
        this.egg = Math.clamp(egg, 0, HatcheryInfo.EGGS - 1);
        timeline = new HatchTimeline(heroes.size());
        regionColor = Color.fromRGB(HatcheryInfo.REGION_COLOR[HatcheryLayout.region(this.egg)]);
        shellColors = HatcheryColors.of(this.egg);
        quality = Math.clamp(opener.loadout.quality, 0, 3);

        boolean single = heroes.size() == 1;
        Location origin = origin(room, single);
        Vector toPlayer =
                player.getEyeLocation().toVector().subtract(origin.toVector()).setY(0);
        if (toPlayer.lengthSquared() < .001) toPlayer = new Vector(0, 0, 1);
        toPlayer.normalize();
        Vector right = new Vector(0, 1, 0).crossProduct(toPlayer);
        int rows = (heroes.size() + COLUMNS - 1) / COLUMNS;
        float size = single ? 1.1f : .62f;
        for (int i = 0; i < heroes.size(); i++) {
            int row = i / COLUMNS;
            int width = Math.min(COLUMNS, heroes.size() - row * COLUMNS);
            Location at = origin.clone()
                    .add(right.clone().multiply((i % COLUMNS - (width - 1) / 2.0) * .95))
                    .add(0, ((rows - 1) / 2.0 - row) * 1.45, 0);
            Pull pull = new Pull(heroes.get(i), i < fresh.size() && fresh.get(i), at, size);
            int index = i;
            pull.model = room.world.spawn(at, ItemDisplay.class, display -> {
                display.setPersistent(false);
                display.addScoreboardTag(Showcase.TAG);
                display.setBrightness(new Display.Brightness(6, 6));
                display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                display.setItemStack(shell(this.egg));
                display.setBillboard(Display.Billboard.VERTICAL);
                display.setGlowing(true);
                display.setGlowColorOverride(regionColor);
                display.setTransformation(shellPose(timeline.pose(0, index), size));
            });
            pulls.add(pull);
        }
        // The reveal sound plays once, for the rarest companion of the show (the first of them).
        int best = 0;
        for (int i = 1; i < heroes.size(); i++)
            if (Roster.rank(heroes.get(i)) > Roster.rank(heroes.get(best))) best = i;
        loudest = best;
        HatcherySfx.activate(opener, origin);
        player.sendActionBar(text("<gray>Shift • pomiń animację"));
    }

    /**
     * Where the show stands: in front of the player at eye height, towards the egg when the player is at the
     * exhibit, and never inside the exhibit or a wall.
     */
    private Location origin(Expedition room, boolean single) {
        Location eye = player.getEyeLocation(), centre = room.center();
        double x = eye.getX() - centre.getX(), z = eye.getZ() - centre.getZ();
        Vector forward = eye.getDirection().setY(0);
        boolean atExhibit = eye.getWorld() == centre.getWorld() && HatcheryLayout.regionAt(x, z) >= 0;
        if (atExhibit) {
            var slot = HatcheryLayout.slot(egg);
            Vector toEgg = new Vector(slot.x() - x, 0, slot.z() - z);
            if (toEgg.lengthSquared() < 9 * 9 && toEgg.lengthSquared() > .01) forward = toEgg;
        }
        if (forward.lengthSquared() < .001) forward = new Vector(0, 0, 1);
        forward.normalize();
        double distance = single ? 2.0 : 2.6;
        var wall = room.world.rayTraceBlocks(eye, forward, distance + .4);
        if (wall != null) distance = Math.max(1.2, wall.getHitPosition().distance(eye.toVector()) - .5);
        if (atExhibit)
            // Stay in the alley: the copy floats in front of the display, not among the exhibit eggs.
            while (distance > 1.2
                    && Math.hypot(x + forward.getX() * distance, z + forward.getZ() * distance)
                            > HatcheryLayout.FRONT - .45) distance -= .2;
        return eye.clone().add(forward.multiply(distance)).add(0, -.2, 0);
    }

    private static Plugin plugin() {
        return JavaPlugin.getProvidingPlugin(HatchAnimation.class);
    }

    private static Transformation shellPose(Pose pose, float size) {
        return new Transformation(
                new Vector3f(0, (float) pose.lift(), 0),
                new Quaternionf().rotateZ((float) pose.roll()),
                new Vector3f((float) (Plaza.EGG_SCALE * size * pose.scale())),
                new Quaternionf());
    }

    /** The companion's model is drawn turned half a circle: after a turn of PI its front looks at the player. */
    private static Transformation heroPose(Pose pose, float size, float turn) {
        return new Transformation(
                new Vector3f(0, (float) pose.lift(), 0),
                new Quaternionf().rotateY((float) Math.PI + turn),
                new Vector3f((float) (1.25 * size * pose.grow())),
                new Quaternionf());
    }

    private static void move(Display display, Transformation pose, int ticks) {
        display.setInterpolationDelay(0);
        display.setInterpolationDuration(ticks);
        display.setTransformation(pose);
    }

    /** One lobby frame; false when the show is over. */
    boolean tick() {
        tick += HatchTimeline.STEP;
        if (tick > HatchTimeline.STEP && player.isSneaking() && timeline.skip(tick) > tick) {
            tick = timeline.skip(tick);
            HatcherySfx.cut(opener);
        }
        if (tick >= timeline.end()) return false;
        sounds();
        for (int i = 0; i < pulls.size(); i++) {
            Pull pull = pulls.get(i);
            Pose pose = timeline.pose(tick, i);
            switch (pose.phase()) {
                case ACTIVATION, TENSION -> rock(pull, i, pose);
                case CRACK -> {
                    if (tick == timeline.crackAt(i)) burst(pull);
                }
                default -> {
                    if (pull.label == null) reveal(pull, pose);
                    else present(pull, pose, tick - timeline.revealAt(i));
                }
            }
        }
        return true;
    }

    /**
     * The sounds whose moment lies between two samples: the hum of the tension ends exactly at the first burst and
     * every shell starts to crack a little before its flash. Each is started from the sample before, a few ticks
     * later.
     */
    private void sounds() {
        int hum = timeline.crackAt(0) - HatcherySfx.TENSION;
        if (tick <= hum && hum < tick + HatchTimeline.STEP) later(hum - tick, () -> HatcherySfx.tension(opener, at(0)));
        for (int i = 0; i < pulls.size(); i++) {
            int index = i, crack = timeline.crackAt(i) - HatcherySfx.CRACK_LEAD;
            if (tick <= crack && crack < tick + HatchTimeline.STEP)
                later(crack - tick, () -> HatcherySfx.crack(opener, at(index)));
        }
    }

    private Location at(int index) {
        return pulls.get(index).at.clone().add(0, HatchTimeline.LIFT, 0);
    }

    /** Runs {@code sound} in {@code ticks} ticks, unless the show ended or its player left by then. */
    private void later(int ticks, Runnable sound) {
        Runnable guarded = () -> {
            if (!pulls.isEmpty() && player.isOnline()) sound.run();
        };
        if (ticks <= 0) guarded.run();
        else Bukkit.getScheduler().runTaskLater(plugin(), guarded, ticks);
    }

    private void rock(Pull pull, int index, Pose pose) {
        move(pull.model, shellPose(pose, pull.size), HatchTimeline.STEP);
        pull.model.setBrightness(new Display.Brightness(pose.light(), pose.light()));
        while (pull.cracks.size() < pose.cracks()) pull.cracks.add(crack(pull, pull.cracks.size()));
        for (int k = 0; k < pull.cracks.size(); k++)
            move(pull.cracks.get(k), crackPose(pull, k, pose), HatchTimeline.STEP);
        // One knock per rock of the first egg (ten eggs rocking together would only be noise).
        if (index == 0 && pose.phase() == Phase.TENSION)
            HatcherySfx.wobble(
                    opener,
                    pull.at,
                    (tick - HatchTimeline.ACTIVATION) / (double) (HatchTimeline.TENSION - HatchTimeline.STEP));
        // The light of the region gathers around the egg; more of it as the tension grows.
        int motes = (int) Math.round((pose.phase() == Phase.TENSION ? 2 + pose.cracks() : 1) * (.5 + quality * .25));
        if (motes > 0)
            player.spawnParticle(
                    Particle.DUST,
                    pull.at.clone().add(0, pose.lift(), 0),
                    motes,
                    .3 * pull.size,
                    .4 * pull.size,
                    .3 * pull.size,
                    0,
                    new Particle.DustOptions(regionColor, .8f));
    }

    /** A thin dark sliver on the shell, seen by the opening player only. */
    private TextDisplay crack(Pull pull, int k) {
        return quad(
                pull.at, Color.fromARGB(0xE6, 0x16, 0x0E, 0x0A), Display.Billboard.VERTICAL, crackPose(pull, k, null));
    }

    private Transformation crackPose(Pull pull, int k, Pose pose) {
        float roll = pose == null ? 0 : (float) pose.roll(), lift = pose == null ? 0 : (float) pose.lift();
        float reach = Plaza.EGG_SCALE * pull.size;
        Vector3f offset = new Vector3f(CRACKS[k][0] * reach, CRACKS[k][1] * reach, 0).rotateZ(roll);
        // In front of the shell (towards the viewer), leaning with it.
        return new Transformation(
                offset.add(0, lift, .46f * reach),
                new Quaternionf().rotateZ(roll + (float) Math.toRadians(CRACKS[k][2])),
                new Vector3f(.3f * reach, .75f * reach, 1),
                new Quaternionf());
    }

    /** A small flat rectangle of one colour that only the opening player sees (a text display with no text). */
    private TextDisplay quad(Location at, Color color, Display.Billboard billboard, Transformation pose) {
        TextDisplay quad = at.getWorld().spawn(at, TextDisplay.class, e -> {
            e.setPersistent(false);
            e.setVisibleByDefault(false);
            e.addScoreboardTag(Showcase.TAG);
            e.setBillboard(billboard);
            e.text(net.kyori.adventure.text.Component.text(" "));
            e.setBackgroundColor(color);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTransformation(pose);
        });
        player.showEntity(plugin(), quad);
        return quad;
    }

    /** Phase 3: the shell is gone in a flash and its shards fly apart. */
    private void burst(Pull pull) {
        pull.cracks.forEach(Entity::remove);
        pull.cracks.clear();
        // The copy of the egg is not needed any more; the same entity later shows the companion.
        pull.model.setGlowing(false);
        move(pull.model, new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0), new Quaternionf()), 0);
        Location middle = pull.at.clone().add(0, HatchTimeline.LIFT, 0);
        player.spawnParticle(Particle.FLASH, middle, 1, 0, 0, 0, 0, regionColor);
        int count = 4 + 2 * quality;
        float reach = Plaza.EGG_SCALE * pull.size;
        List<Transformation> targets = new ArrayList<>();
        for (int k = 0; k < count; k++) {
            double angle = 2 * Math.PI * k / count + pull.hero * .7, spread = .22 * reach;
            float tilt = (float) (angle * 1.7);
            Vector3f start = new Vector3f(
                    (float) (Math.cos(angle) * spread),
                    (float) (HatchTimeline.LIFT + Math.sin(angle) * spread * 1.2),
                    .1f);
            pull.shards.add(quad(
                    pull.at,
                    Color.fromRGB(shellColors[k % shellColors.length]),
                    Display.Billboard.CENTER,
                    new Transformation(
                            start,
                            new Quaternionf().rotateZ(tilt),
                            new Vector3f(1.1f * reach, .45f * reach, 1),
                            new Quaternionf())));
            targets.add(new Transformation(
                    new Vector3f(start).mul(4.2f).add(0, -.25f, 0),
                    new Quaternionf().rotateZ(tilt + 2.4f),
                    new Vector3f(.25f * reach, .1f * reach, 1),
                    new Quaternionf()));
        }
        // A display only interpolates from a pose the client has already seen, so the flight starts two ticks later.
        List<TextDisplay> flying = List.copyOf(pull.shards);
        Bukkit.getScheduler()
                .runTaskLater(
                        plugin(),
                        () -> {
                            for (int k = 0; k < flying.size(); k++)
                                if (flying.get(k).isValid())
                                    move(flying.get(k), targets.get(k), HatchTimeline.CRACK - 3);
                        },
                        2);
    }

    /** Phase 4: the companion, its name and rarity, and an ending that grows with the rarity. */
    private void reveal(Pull pull, Pose pose) {
        pull.shards.forEach(Entity::remove);
        pull.shards.clear();
        int rank = Roster.rank(pull.hero);
        // Five results per egg: the place in the egg's pool is the tier of the reveal (0 common .. 4 rarest).
        int tier = 0;
        int[] pool = Atlas.pool(egg);
        for (int i = 0; i < pool.length; i++) if (pool[i] == pull.hero) tier = i;
        Color color = Color.fromRGB(RARITY[rank]);
        Location middle = pull.at.clone().add(0, pose.lift(), 0);
        ItemDisplay model = pull.model;
        model.setGlowing(tier >= 2);
        model.setGlowColorOverride(color);
        model.setBrightness(new Display.Brightness(15, 15));
        model.setItemStack(hero(opener.roster, pull.hero));
        move(model, heroPose(pose, pull.size, 0), HatchTimeline.STEP);
        if (pulls.indexOf(pull) == loudest) HatcherySfx.reveal(opener, middle, rank);
        double amount = .5 + quality * .25;
        player.spawnParticle(Particle.END_ROD, middle, (int) ((6 + tier * 5) * amount), .1, .1, .1, .05 + tier * .02);
        if (tier >= 1) {
            // A ring in the colour of the rarity; wider and denser for the rarer ones.
            Particle.DustOptions dust = new Particle.DustOptions(color, 1 + tier * .15f);
            int points = (int) ((8 + tier * 5) * amount);
            double radius = (.55 + tier * .1) * pull.size;
            for (int k = 0; k < points; k++) {
                double angle = 2 * Math.PI * k / points;
                player.spawnParticle(
                        Particle.DUST,
                        middle.clone().add(Math.cos(angle) * radius, -.45 * pull.size, Math.sin(angle) * radius),
                        1,
                        0,
                        0,
                        0,
                        0,
                        dust);
            }
        }
        if (tier >= 3) player.spawnParticle(Particle.FLASH, middle, 1, 0, 0, 0, 0, color);
        if (tier >= 4) player.spawnParticle(Particle.TOTEM_OF_UNDYING, middle, (int) (30 * amount), .3, .4, .3, .3);
        if (rank >= 5) player.spawnParticle(Particle.FIREWORK, middle, (int) (36 * amount), .2, .2, .2, .2);
        boolean single = pulls.size() == 1;
        pull.label = player.getWorld().spawn(middle.clone().add(0, -.56 * pull.size, 0), TextDisplay.class, label -> {
            label.setPersistent(false);
            label.addScoreboardTag(Showcase.TAG);
            label.setBillboard(Display.Billboard.CENTER);
            label.setAlignment(TextDisplay.TextAlignment.CENTER);
            label.setLineWidth(single ? 200 : 110);
            label.setSeeThrough(true);
            label.setBackgroundColor(Color.fromARGB(150, 10, 16, 32));
            Affinity element = Affinity.of(pull.hero);
            label.text(text("<" + Roster.COLORS[rank] + "><bold>" + Roster.NAMES[pull.hero] + "</bold><newline>"
                    + "<" + Roster.COLORS[rank] + ">" + Roster.RANKS[rank] + " <gray>• "
                    + CompanionScreen.ELEMENT_COLORS[element.ordinal()] + element.label + "<newline>"
                    + (pull.fresh
                            ? "<#64E99B>✦ NOWY POMOCNIK"
                            : "<#9AA8C4>Kopia • masz " + opener.roster.copies[pull.hero])));
            label.setTransformation(new Transformation(
                    new Vector3f(), new Quaternionf(), new Vector3f(single ? .55f : .32f), new Quaternionf()));
        });
    }

    private void present(Pull pull, Pose pose, int since) {
        // Settles to its size, then sways a little so it does not stand like a statue.
        float sway = (float) Math.sin(since * .12) * .25f;
        move(pull.model, heroPose(pose, pull.size, sway), HatchTimeline.STEP);
    }

    Member opener() {
        return opener;
    }

    /** Removes every entity of this show. */
    void remove() {
        for (Pull pull : pulls) {
            pull.model.remove();
            pull.cracks.forEach(Entity::remove);
            pull.shards.forEach(Entity::remove);
            if (pull.label != null) pull.label.remove();
        }
        pulls.clear();
    }
}
