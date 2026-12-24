package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendStyle.*;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;
import pl.mchosting.server.legendy.CompanionSettings.Around;
import pl.mchosting.server.legendy.Expedition.Member;

/**
 * Whom of the others a player sees, chosen with the eye on the hotbar or in the window "Ustawienia kompanów" (Fiq
 * 2026-12-24): their partner with the companions, the partner alone, or nobody. Here the partner is hidden and shown;
 * their companions are up to {@link Expedition}, effects to {@link VfxStage}, and what the partner bought in the shop
 * goes with them (Wearers in the plugin of cosmetics).
 */
final class Sight {
    /** Hotbar slot of the eye (key 6). */
    static final int SLOT = 5;

    /** Ticks without a click after which the next one counts: the game repeats the click while the button is held. */
    private static final int PAUSE = 6;

    private Sight() {}

    // ------------------------------------------------------------------------------------ the hotbar

    /** The eye of the hotbar, or null where it would only be in the way: alone in a dungeon and in the tutorial. */
    static ItemStack item(Member m, boolean lobby) {
        if (Tutorial.active(m) || !lobby && !m.duo) return null;
        Around now = m.settings.around();
        var item = LegendStyle.item(
                        switch (now) {
                            case ALL -> Material.LIME_DYE;
                            case PLAYERS -> Material.YELLOW_DYE;
                            case NOBODY -> Material.GRAY_DYE;
                        })
                .name(GOLD + "Kogo widzisz: " + (now == Around.NOBODY ? ERROR : SUCCESS) + name(now));
        for (Around one : Around.values()) item.line(one == now ? SUCCESS + "✓ " + name(one) : "• " + name(one));
        return item.line("Dotyczy gracza, z którym grasz w duecie.")
                .action("PPM", "zmień na: " + name(now.next()))
                .model(m.player, "menu", picture(now))
                .build();
    }

    /** The picture of the eye: an icon of the area "menu", and its name among the things on the hotbar. */
    static String picture(Around around) {
        return switch (around) {
            case ALL -> "sight_all";
            case PLAYERS -> "sight_players";
            case NOBODY -> "sight_nobody";
        };
    }

    private static String name(Around around) {
        return switch (around) {
            case ALL -> "gracz i kompani";
            case PLAYERS -> "sam gracz";
            case NOBODY -> "nikt";
        };
    }

    /** A right click with the eye: the next choice. */
    static void press(Member m, Expedition room) {
        int now = room.fray.now;
        boolean held = now - m.looked < PAUSE;
        m.looked = now;
        if (held) return;
        Around next = m.settings.around().next();
        m.settings(m.settings.with(next));
        m.sight(room.battle == null);
        keep(room);
        m.player.playSound(m.player, Sound.UI_BUTTON_CLICK, .5f, next == Around.NOBODY ? 1.2f : 1.6f);
        LegendsHud.whisper(
                m.player,
                (m.duo ? "<white>Widzisz: " : "<white>W duecie zobaczysz: ")
                        + (next == Around.NOBODY ? "<red>" : "<green>")
                        + name(next),
                40);
    }

    // ----------------------------------------------------------------------------------- the others

    /** Hides the players of this room from those who want to see nobody. Asked on every tick, like all hiding here. */
    static void keep(Expedition room) {
        for (Member m : room.party) {
            // Whoever opens eggs or watches a tale sees nobody anyway, and everybody again at the end.
            if (room.watching(m)) continue;
            for (Member other : room.party)
                // Somebody who has fallen waits for help, and has to be found.
                if (other != m)
                    show(m.player, other.player, m.settings.around() != Around.NOBODY || other.fallen != null);
        }
    }

    private static void show(Player viewer, Player other, boolean seen) {
        if (viewer.canSee(other) == seen) return;
        var plugin = JavaPlugin.getPlugin(LegendyPlugin.class);
        if (seen) viewer.showPlayer(plugin, other);
        else viewer.hidePlayer(plugin, other);
    }

    /** Something that rides a member goes out of sight and comes back together with them. */
    static void follow(Expedition room, Member owner, Entity thing) {
        for (Member viewer : room.party) {
            if (viewer == owner) continue;
            boolean seen = viewer.player.canSee(owner.player);
            if (viewer.player.canSee(thing) == seen) continue;
            var plugin = JavaPlugin.getPlugin(LegendyPlugin.class);
            if (seen) viewer.player.showEntity(plugin, thing);
            else viewer.player.hideEntity(plugin, thing);
        }
    }

    /** Particles that come off a member: only for those who see them. */
    static void sparks(Member m, Particle particle, Location at, int count, Vector spread, double speed, Object data) {
        for (Player viewer : at.getWorld().getPlayers())
            if (viewer == m.player || viewer.canSee(m.player))
                viewer.spawnParticle(
                        particle, at, count, spread.getX(), spread.getY(), spread.getZ(), speed, data, true);
    }

    /** A member leaves: in the other games everybody is seen again. */
    static void leave(Member m, Expedition room) {
        for (Member other : room.party)
            if (other != m) {
                show(m.player, other.player, true);
                show(other.player, m.player, true);
            }
    }
}
