package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.*;

import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.Expedition.Member;

/**
 * The live part of the hatchery of one lobby: what each player sees when the crosshair rests on an egg (a golden
 * outline and one description, both shown to that player only), the marks on a remembered or newly unlocked egg, and
 * the hatch animations (one per player, so two players can open eggs at the same time). The exhibit eggs
 * themselves are static and belong to {@link Plaza}; nothing here moves or hides them.
 */
final class Hatchery {
    /** The crosshair finds an egg up to this far from the eye. */
    static final double REACH = 5;
    /** Lobby frames (5 ticks each) an egg stays marked after a jump to it: 2.5 s. */
    private static final int HOLD = 10;
    /** Frames the newly unlocked eggs stay marked: three minutes, or until the player looks at them. */
    private static final int FRESH = 4 * 180;
    /** The marks of new eggs are only drawn for a player this close to them. */
    private static final double FRESH_VIEW = 48;

    private static final Color GOLD = Color.fromRGB(0xF6C453), NEW = Color.fromRGB(0x20D6C7);

    /** What one player sees and remembers in this lobby's hatchery. */
    private static final class Gaze {
        /** The egg that is outlined and described now, or -1. */
        int egg = -1;

        ItemDisplay outline;
        TextDisplay label;
        String text = "";
        /** The egg under the crosshair at the last sample, or -1. */
        int looked = -1;
        /** An egg marked after a jump and the frame its mark ends. */
        int held = -1, heldUntil;
        /** Unlocked dungeons when this player was last seen in the lobby; -1 before the first sample. */
        int seen = -1;
        /** Newly unlocked eggs and their marks (null while the player is far away). */
        final Map<Integer, ItemDisplay> fresh = new LinkedHashMap<>();

        int freshUntil;
    }

    /** The egg of the ultimate companions, on its altar in front of the others. */
    final RainbowStand rainbow = new RainbowStand();

    private final Map<UUID, Gaze> gazes = new HashMap<>();
    private final Map<UUID, HatchAnimation> shows = new HashMap<>();
    /** The players who open eggs on the stage in front of their eyes, and what comes after it. */
    private final Map<Member, HatchStage> stages = new LinkedHashMap<>();

    private final Map<Member, Consumer<Boolean>> next = new HashMap<>();
    private final Map<UUID, Runnable> after = new HashMap<>();

    private static Plugin plugin() {
        return JavaPlugin.getProvidingPlugin(Hatchery.class);
    }

    // ---------------------------------------------------------------------------------- last egg

    /**
     * The egg the player selected last (opened its window or hatched it), or -1. It is kept with the player's own
     * data next to the roster (never inside the roster save), so it survives reconnects and server restarts and old
     * saves stay as they are.
     */
    static int last(Member m) {
        return HatcheryInfo.decode(Plaza.get(m, LAST));
    }

    /** Remembers {@code egg} as the player's last egg. */
    static void remember(Member m, int egg) {
        if (egg < 0 || egg >= HatcheryInfo.EGGS) return;
        m.egg = egg;
        if (last(m) != egg) Plaza.set(m, LAST, HatcheryInfo.encode(egg));
    }

    private static final String LAST = "last_egg";

    // --------------------------------------------------------------------------------------- aim

    /** The egg under the player's crosshair, or -1; only inside the hatchery. */
    int aimed(Expedition room, Member m) {
        return aimed(room, m, -1);
    }

    /** As {@link #aimed(Expedition, Member)}, for a click on the click box of display column {@code column}. */
    int aimed(Expedition room, Member m, int column) {
        if (room.battle != null) return -1;
        Location eye = m.player.getEyeLocation(), centre = room.center();
        if (eye.getWorld() != centre.getWorld()) return -1;
        double x = eye.getX() - centre.getX(), y = eye.getY() - centre.getY(), z = eye.getZ() - centre.getZ();
        var dir = eye.getDirection();
        if (column >= 0) return HatcheryInfo.aimed(column, x, y, z, dir.getX(), dir.getY(), dir.getZ(), REACH);
        if (HatcheryLayout.regionAt(x, z) < 0) return -1;
        return HatcheryLayout.lookedAt(x, y, z, dir.getX(), dir.getY(), dir.getZ(), REACH);
    }

    /** The egg the player was looking at when the lobby last sampled, or -1 (cheap, for the action bar). */
    int looked(Member m) {
        Gaze gaze = gazes.get(m.player.getUniqueId());
        return gaze == null ? -1 : gaze.looked;
    }

    /** Marks an egg for the player for two and a half seconds, for example after a jump to it. */
    void mark(Expedition room, Member m, int egg) {
        if (egg < 0 || egg >= HatcheryInfo.EGGS) return;
        Gaze gaze = gazes.computeIfAbsent(m.player.getUniqueId(), id -> new Gaze());
        gaze.held = egg;
        gaze.heldUntil = room.frame + HOLD;
    }

    // ------------------------------------------------------------------------------------- hatching

    /** True while this player's hatch animation runs or the rainbow egg opens for them. */
    boolean busy(Member m) {
        return shows.containsKey(m.player.getUniqueId()) || rainbow.busy(m) || staged(m);
    }

    /** True while the player looks at the hatching stage: they are not really in the lobby then. */
    boolean staged(Member m) {
        return stages.containsKey(m);
    }

    /** The stage a player looks at, or null. */
    HatchStage stage(Member m) {
        return stages.get(m);
    }

    /**
     * Whether eggs open for the player on the stage in front of their eyes; it is all pictures of the resource pack, so
     * without the pack they open in the lobby.
     */
    static boolean seesStage(Member m) {
        return m.player.hasResourcePack();
    }

    /**
     * Opens eggs on the stage in front of the player's eyes. {@code done} runs once when it is over: with true when the
     * player still stands there without another window, with false when something cut it short.
     */
    void stage(Expedition room, Member m, StageScript script, Consumer<Boolean> done) {
        leave(m);
        Location eyes = m.player.getEyeLocation();
        List<Location> eggs = IntStream.range(0, HatcheryInfo.EGGS)
                .mapToObj(egg -> Plaza.eggAt(room, egg))
                .filter(egg -> egg.distanceSquared(eyes) < 14 * 14)
                .toList();
        next.put(m, done);
        stages.put(m, new HatchStage(m, script, rainbow.middle(room), eggs));
    }

    /** Takes the player off the stage at once, for example before they leave for another place. */
    void leave(Member m) {
        HatchStage stage = stages.remove(m);
        if (stage == null) return;
        stage.remove();
        Consumer<Boolean> done = next.remove(m);
        if (done != null) done.accept(false);
    }

    /** Every tick: what moves smoothly. */
    void animate(Expedition room) {
        rainbow.animate(room);
        for (Member m : List.copyOf(stages.keySet())) {
            HatchStage stage = stages.get(m);
            if (stage == null) continue;
            if (!room.party.contains(m) || !m.player.isOnline()) leave(m);
            else if (!stage.tick()) {
                stages.remove(m);
                stage.remove();
                next.remove(m).accept(m.player.getOpenInventory().getType() == InventoryType.CRAFTING);
            }
        }
    }

    /** A fight begins: nobody stays on the stage. */
    void close() {
        for (Member m : List.copyOf(stages.keySet())) leave(m);
    }

    /** Starts the hatch animation of {@code m}; {@code done} runs when it ended on its own (the result window). */
    void hatch(Expedition room, Member m, List<Integer> heroes, List<Boolean> fresh, Runnable done) {
        UUID id = m.player.getUniqueId();
        HatchAnimation old = shows.remove(id);
        if (old != null) old.remove();
        remember(m, m.egg);
        shows.put(id, new HatchAnimation(room, m, m.egg, heroes, fresh));
        after.put(id, done);
    }

    // ----------------------------------------------------------------------------------------- loop

    /** One lobby frame: hatch animations, the egg each player looks at, marks of new eggs. */
    void step(Expedition room) {
        for (Iterator<Map.Entry<UUID, HatchAnimation>> it = shows.entrySet().iterator(); it.hasNext(); ) {
            var entry = it.next();
            HatchAnimation show = entry.getValue();
            boolean here =
                    room.party.contains(show.opener()) && show.opener().player.isOnline();
            if (here && show.tick()) continue;
            show.remove();
            it.remove();
            Runnable done = after.remove(entry.getKey());
            // The result window opens by itself only when the player has no other window open by then.
            boolean free = show.opener().player.getOpenInventory().getType() == InventoryType.CRAFTING;
            if (here && free && done != null) done.run();
        }
        gazes.entrySet().removeIf(entry -> {
            for (Member m : room.party) if (m.player.getUniqueId().equals(entry.getKey())) return false;
            drop(entry.getValue());
            return true;
        });
        for (Member m : room.party) watch(room, m, gazes.computeIfAbsent(m.player.getUniqueId(), id -> new Gaze()));
        rainbow.step(room, this::staged);
    }

    private void watch(Expedition room, Member m, Gaze gaze) {
        unlocked(room, m, gaze);
        if (!busy(m)) prizes(m);
        int looked = busy(m) ? -1 : aimed(room, m);
        if (looked >= 0 && looked != gaze.looked) HatcherySfx.highlight(m);
        // After the stage they look at the same egg as before; that is no news.
        if (!staged(m)) gaze.looked = looked;
        if (gaze.held >= 0 && room.frame >= gaze.heldUntil) gaze.held = -1;
        int target = staged(m) ? -1 : looked >= 0 ? looked : gaze.held;
        if (target != gaze.egg || (gaze.outline != null && !gaze.outline.isValid())) {
            hide(gaze);
            gaze.egg = target;
            if (target >= 0 && Plaza.eggAt(room, target).isChunkLoaded()) {
                gaze.outline = outline(room, m.player, target, GOLD);
                gaze.label = label(room, m.player, target);
                gaze.text = "";
            } else gaze.egg = -1;
        }
        if (gaze.label != null) {
            String text = String.join(
                    "<newline>", HatcheryInfo.lines(HatcheryInfo.of(gaze.egg, m.roster, m.satchel), HatcheryInfo.HINT));
            if (!text.equals(gaze.text)) {
                gaze.text = text;
                gaze.label.text(text(text));
            }
        }
        if (looked >= 0 && gaze.fresh.containsKey(looked)) {
            ItemDisplay mark = gaze.fresh.remove(looked);
            if (mark != null) mark.remove();
        }
        fresh(room, m, gaze);
    }

    /** Pays the crystals for eggs whose companions the player now has together, whichever way the last one came. */
    private static void prizes(Member m) {
        List<Integer> eggs = m.roster.collect();
        if (eggs.isEmpty()) return;
        m.save();
        // Somebody who played before the prizes came may have many at once: one line is enough for them.
        if (eggs.size() > 3) {
            long sum = 0;
            for (int egg : eggs) sum += Atlas.prize(egg);
            m.tell("<#F6C453>★ Masz już komplet w jajkach: <#F1F5FF>" + eggs.size()
                    + "<#F6C453>! Nagroda razem: <#20D6C7>◆ " + sum);
        } else
            for (int egg : eggs)
                m.tell("<#F6C453>★ Komplet z jajka <#F1F5FF>" + Atlas.egg(egg) + "<#F6C453>! Nagroda: <#20D6C7>◆ "
                        + Atlas.prize(egg));
        HatcherySfx.result(m);
    }

    /** Tells the player about eggs a dungeon just unlocked and marks them; never moves the player. */
    private void unlocked(Expedition room, Member m, Gaze gaze) {
        int now = m.roster.unlocked;
        if (gaze.seen < 0) {
            gaze.seen = now;
            // Back from a reconnect: "the egg" of this player is the one remembered last time.
            if (m.egg < 0) m.egg = last(m);
        }
        if (now <= gaze.seen) return;
        List<Integer> eggs = HatcheryInfo.fresh(gaze.seen, now);
        gaze.seen = now;
        if (eggs.isEmpty()) return;
        for (int egg : eggs) gaze.fresh.putIfAbsent(egg, null);
        gaze.freshUntil = room.frame + FRESH;
        var first = HatcheryInfo.of(eggs.getFirst(), m.roster.gems, now);
        m.tell("<#64E99B>✦ " + (eggs.size() > 1 ? "Nowe jajka" : "Nowe jajko") + " w Wylęgarni: <#F1F5FF>"
                + first.regionName() + " • " + first.name() + (eggs.size() > 1 ? " i kolejne" : ""));
        m.tell("<#9AA8C4>Kompas (slot 9) → Wylęgarnia → „Mój aktualny region”. Nowe jajko świeci na turkusowo.");
    }

    private void fresh(Expedition room, Member m, Gaze gaze) {
        if (gaze.fresh.isEmpty()) return;
        if (room.frame >= gaze.freshUntil) {
            gaze.fresh.values().forEach(Hatchery::discard);
            gaze.fresh.clear();
            return;
        }
        Location at = m.player.getLocation();
        for (var entry : gaze.fresh.entrySet()) {
            Location egg = Plaza.eggAt(room, entry.getKey());
            boolean near = !staged(m)
                    && egg.getWorld() == at.getWorld()
                    && egg.distanceSquared(at) < FRESH_VIEW * FRESH_VIEW
                    && egg.isChunkLoaded();
            ItemDisplay mark = entry.getValue();
            if (mark != null && (!near || !mark.isValid())) {
                mark.remove();
                entry.setValue(null);
            } else if (mark == null && near) entry.setValue(outline(room, m.player, entry.getKey(), NEW));
        }
    }

    // ------------------------------------------------------------------------------------- entities

    /** A glowing copy of an exhibit egg that only {@code viewer} sees: the outline around the egg. */
    private static ItemDisplay outline(Expedition room, Player viewer, int egg, Color color) {
        Location at = Plaza.eggAt(room, egg);
        ItemDisplay outline = room.world.spawn(at, ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setVisibleByDefault(false);
            e.addScoreboardTag(Showcase.TAG);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setBillboard(Display.Billboard.FIXED);
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setItemStack(shell(egg));
            e.setGlowing(true);
            e.setGlowColorOverride(color);
            e.setTransformationMatrix(new Matrix4f().scale(Plaza.EGG_SCALE * 1.03f));
        });
        viewer.showEntity(plugin(), outline);
        return outline;
    }

    /** The description above an egg, shown to {@code viewer} only. */
    private static TextDisplay label(Expedition room, Player viewer, int egg) {
        var slot = HatcheryLayout.slot(egg);
        Location at = room.center().add(slot.x(), slot.y() + HatcheryLayout.EGG_HEIGHT + .7, slot.z());
        TextDisplay label = room.world.spawn(at, TextDisplay.class, e -> {
            e.setPersistent(false);
            e.setVisibleByDefault(false);
            e.addScoreboardTag(Showcase.TAG);
            e.setBillboard(Display.Billboard.CENTER);
            e.setAlignment(TextDisplay.TextAlignment.CENTER);
            e.setLineWidth(260);
            e.setShadowed(true);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setBackgroundColor(Color.fromARGB(0xB4, 0x10, 0x18, 0x2C));
            e.setTransformationMatrix(new Matrix4f().scale(new Vector3f(.45f)));
        });
        viewer.showEntity(plugin(), label);
        return label;
    }

    private static void hide(Gaze gaze) {
        discard(gaze.outline);
        discard(gaze.label);
        gaze.outline = null;
        gaze.label = null;
        gaze.egg = -1;
    }

    private static void drop(Gaze gaze) {
        hide(gaze);
        gaze.fresh.values().forEach(Hatchery::discard);
        gaze.fresh.replaceAll((egg, mark) -> null);
    }

    private static void discard(Entity entity) {
        if (entity != null) entity.remove();
    }

    /**
     * Removes every entity of the hatchery (a battle starts, the lobby empties, the plugin stops). What the players
     * remember (seen progress, which eggs are new) stays.
     */
    void clear() {
        close();
        shows.values().forEach(HatchAnimation::remove);
        shows.clear();
        after.clear();
        gazes.values().forEach(Hatchery::drop);
        rainbow.clear();
    }
}
