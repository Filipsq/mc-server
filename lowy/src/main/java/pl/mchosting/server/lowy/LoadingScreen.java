package pl.mchosting.server.lowy;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * Hides the world from a hunter who has just come to a copy of the map, until their game has the plaza and the start
 * of the tunnel. It looks like the one between the maps of Legendy and uses the same glyph of the resource pack.
 */
final class LoadingScreen {
    /** Ticks between two frames. */
    static final int FRAME_TICKS = 5;
    /** Frames after which the screen goes away even if a slow connection has not caught up. */
    static final int PATIENCE = 24;
    /** Chunks around the hunter that have to be there: the whole width of the plaza and the first land. */
    static final int REACH = 5;
    /** The game gets the near chunks first, so the far corners would only make the screen stay longer. */
    private static final int ROUND = 32;

    /** One glyph of {@code resourcepack/legendy_loading.py}: a dark sheet larger than any screen. */
    static final String SHEET = "\uE000";

    private static final Key FONT = Key.key("mchosting", "legendy_loading");

    /** The colour of the portal in the hub, see PortalLook there. */
    private static final TextColor COLOUR = TextColor.color(0x12260c);

    private final Player player;
    private final Location goal;
    private int age;
    private boolean complete;

    LoadingScreen(Player player, Location goal) {
        this.player = player;
        this.goal = goal;
    }

    /** Puts the screen up; called right before the teleport, so nobody sees the empty world. */
    void cover() {
        sheet(0);
    }

    /** One frame; true once the map is there and the screen has gone. */
    boolean step() {
        if (complete) {
            // The client had one frame to draw the last chunks behind the sheet.
            show(1, 0, 450);
            return true;
        }
        double share = share();
        complete = share >= 1 || ++age >= PATIENCE;
        sheet(complete ? 1 : share);
        return false;
    }

    /** Takes the screen down at once: the hunter goes somewhere else. */
    void drop() {
        player.clearTitle();
    }

    private double share() {
        if (!goal.getWorld().equals(player.getWorld())) {
            return 0;
        }
        // The outermost chunks a player is to get are never all sent.
        int sees = Math.max(2, Math.min(player.getClientViewDistance(), player.getSendViewDistance()) - 1);
        return share(chunks(goal.getBlockX() >> 4, goal.getBlockZ() >> 4, sees), player.getSentChunkKeys());
    }

    static double share(List<Long> wanted, Set<Long> sent) {
        return (double) wanted.stream().filter(sent::contains).count() / wanted.size();
    }

    /** Keys of the chunks around a chunk, no further than {@code sees} chunks away. */
    static List<Long> chunks(int midX, int midZ, int sees) {
        int reach = Math.min(REACH, sees);
        List<Long> keys = new ArrayList<>();
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                if (x * x + z * z <= ROUND) {
                    keys.add(Chunk.getChunkKey(midX + x, midZ + z));
                }
            }
        }
        return keys;
    }

    private void sheet(double share) {
        show(share, 1500, 300);
    }

    private void show(double share, int stay, int fade) {
        Component sheet = player.hasResourcePack()
                ? Component.text(SHEET, COLOUR).font(FONT).shadowColor(ShadowColor.none())
                : Component.empty();
        player.showTitle(Title.title(
                sheet,
                Text.text("<gradient:#d9ff5a:#ffb53a><b>Łowcy Okazów</b></gradient>  " + bar(share)),
                Title.Times.times(Duration.ZERO, Duration.ofMillis(stay), Duration.ofMillis(fade))));
    }

    /** Ten marks that fill up as the map arrives. */
    static String bar(double share) {
        int full = (int) Math.clamp(Math.floor(share * 10), 0, 10);
        return "<white>" + "▰".repeat(full) + "<dark_gray>" + "▰".repeat(10 - full);
    }
}
