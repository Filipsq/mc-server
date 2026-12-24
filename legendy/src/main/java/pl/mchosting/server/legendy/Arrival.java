package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.text;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import pl.mchosting.server.legendy.Expedition.Member;

/**
 * The loading screen between two maps (Fiq 2026-12-23: "żeby po wejściu od razu była cała mapa"). It hides the world
 * while the game gets the blocks of the new place, and goes away once everybody has all of them; only then does the
 * fight begin. When everybody has them already, as between neighbouring rooms, there is no screen at all.
 */
final class Arrival {
    /** Frames (a quarter of a second) after which the screen goes away even if a slow connection has not caught up. */
    static final int PATIENCE = 24;
    /** Frames the game gets to draw the blocks it has just received, and those the screen fades away in. */
    static final int DRAW = 1, FADE = 2;

    /** One glyph of {@code resourcepack/legendy_loading.py}: a dark sheet larger than any screen. */
    static final String SHEET = "\uE000";

    private static final Key FONT = Key.key("mchosting", "legendy_loading");

    private final List<Member> party;
    private final String label;
    private final Location goal;
    private final int reachX, reachZ;
    /** Whether the screen stays up at the end, for {@link #then} to take it away. */
    private final boolean dark;

    private final Runnable then;
    private int age, settled;

    /**
     * @param goal the middle of the new place
     * @param reachX how many blocks to the east and west of it have to be there, and {@code reachZ} north and south
     * @param dark whether the screen is still there when the place is
     * @param then what happens once the party sees the place, or could see it if it was not {@code dark}
     */
    Arrival(List<Member> party, String label, Location goal, int reachX, int reachZ, boolean dark, Runnable then) {
        this.party = party;
        this.label = label;
        this.goal = goal;
        this.reachX = reachX;
        this.reachZ = reachZ;
        this.dark = dark;
        this.then = then;
    }

    /** Whether everybody can already see the whole place, so there is nothing to hide. */
    boolean seamless() {
        return share() >= 1;
    }

    /** Puts the screen up; called right before the teleport, so nobody sees the empty world. */
    void cover() {
        for (Member m : party) sheet(m.player, 0);
    }

    /** One frame; true once the place is there and the screen has gone. */
    boolean step() {
        age++;
        if (settled == 0) {
            double share = share();
            if (share < 1 && age < PATIENCE) {
                for (Member m : party) sheet(m.player, share);
                return false;
            }
        }
        settled++;
        if (settled <= DRAW) {
            for (Member m : party) sheet(m.player, 1);
            return false;
        }
        if (dark) {
            then.run();
            return true;
        }
        if (settled == DRAW + 1) for (Member m : party) show(m.player, 1, 0, 450);
        if (settled <= DRAW + FADE) return false;
        then.run();
        return true;
    }

    /** Takes the screen down at once: the party goes somewhere else. */
    void drop() {
        for (Member m : party) m.player.clearTitle();
    }

    /** The share of the place the player who waits longest has got. */
    private double share() {
        double least = 1;
        for (Member m : party) {
            Player player = m.player;
            // Whoever left the server meanwhile must not keep their partner behind the screen.
            if (!player.isOnline()) continue;
            if (player.getWorld() != goal.getWorld()) return 0;
            // The outermost chunks a player is to get are never all sent.
            int sees = Math.max(2, Math.min(player.getClientViewDistance(), player.getSendViewDistance()) - 1);
            List<Long> wanted = chunks(goal.getBlockX(), goal.getBlockZ(), reachX, reachZ, sees);
            var sent = player.getSentChunkKeys();
            least = Math.min(
                    least, (double) wanted.stream().filter(sent::contains).count() / wanted.size());
        }
        return least;
    }

    /** Keys of the chunks around a spot, no further than {@code sees} chunks away. */
    static List<Long> chunks(int x, int z, int reachX, int reachZ, int sees) {
        List<Long> keys = new ArrayList<>();
        int midX = x >> 4, midZ = z >> 4;
        for (int cx = Math.max(x - reachX >> 4, midX - sees); cx <= Math.min(x + reachX >> 4, midX + sees); cx++)
            for (int cz = Math.max(z - reachZ >> 4, midZ - sees); cz <= Math.min(z + reachZ >> 4, midZ + sees); cz++)
                keys.add(Chunk.getChunkKey(cx, cz));
        return keys;
    }

    private void sheet(Player player, double share) {
        show(player, share, 1500, 300);
    }

    private void show(Player player, double share, int stay, int fade) {
        player.showTitle(Title.title(
                player.hasResourcePack() ? sheet() : Component.empty(),
                text(label + "  " + bar(share)),
                Title.Times.times(Duration.ZERO, Duration.ofMillis(stay), Duration.ofMillis(fade))));
    }

    /** A dark sheet over the whole screen, for a title. */
    static Component sheet() {
        return Component.text(SHEET, TextColor.color(0x0e1026)).font(FONT).shadowColor(ShadowColor.none());
    }

    /** Ten marks that fill up as the map arrives. */
    static String bar(double share) {
        int full = (int) Math.clamp(Math.floor(share * 10), 0, 10);
        return "<aqua>" + "▰".repeat(full) + "<dark_gray>" + "▰".repeat(10 - full);
    }
}
