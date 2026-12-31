package pl.mchosting.server.lowisko;

import java.time.Duration;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.title.TitlePart;
import org.bukkit.entity.Player;

/**
 * Shows somebody who fishes what their hand has to do now: a moving picture above the middle of the screen, see {@link Gestures}, and a few
 * words below it. The fight with a better fish draws the same pictures itself, see {@link TussleBar}.
 */
final class Prompt {

    /** The picture is sent anew before it would fade. */
    private static final int AGAIN = 8;

    /** Ticks for the words that come first. */
    private static final int FIRST = 36;

    private static final Title.Times TIMES =
            Title.Times.times(Duration.ZERO, Duration.ofMillis(700), Duration.ofMillis(200));

    private final Player player;

    private Gestures.Kind kind;
    private TussleBar.Line words;
    private Component shown;

    /** What stands there before the words, and for how many ticks more. */
    private TussleBar.Line first;

    private int waits;

    /** Whether it is on the screen, for how many ticks already, and how many are left. */
    private boolean on;

    private int ticks;
    private int left;

    Prompt(Player player) {
        this.player = player;
    }

    /** Whether it is on the screen. */
    boolean on() {
        return on;
    }

    /** Whether this player sees our pictures at all; everybody else has to read. */
    boolean seen() {
        return player.hasResourcePack();
    }

    /**
     * Shows a picture from the next tick on. One that is there already goes on moving as before.
     *
     * @param words what stands below it
     * @param first what stands there for a moment before that, or nothing
     * @param length ticks until it goes away again
     */
    void shows(Gestures.Kind kind, TussleBar.Line words, TussleBar.Line first, int length) {
        left = length;
        this.words = words;
        if (!on || !first.words().isEmpty()) {
            this.first = first;
            waits = first.words().isEmpty() ? 0 : FIRST;
        }
        if (!on) {
            on = true;
            shown = null;
            player.sendTitlePart(TitlePart.TIMES, TIMES);
        } else if (kind == this.kind) {
            return;
        }
        this.kind = kind;
        ticks = 0;
    }

    /** One tick. */
    void tick() {
        if (!on) {
            return;
        }
        if (left-- <= 0) {
            ends();
            return;
        }
        TussleBar.Line line = waits > 0 ? first : words;
        waits--;
        Component now = Texts.painted(List.of(Gestures.alone(kind, ticks), line.layer()));
        if (!now.equals(shown)) {
            shown = now;
            player.sendTitlePart(TitlePart.SUBTITLE, now);
        }
        if (ticks % AGAIN == 0) {
            // Nothing stands there, but it keeps the line with the picture on the screen.
            player.sendTitlePart(TitlePart.TITLE, Component.empty());
        }
        ticks++;
    }

    /** Takes it off the screen, if it is there. */
    void ends() {
        if (on) {
            on = false;
            player.clearTitle();
        }
    }

    /** Something else has just been written over it. */
    void drops() {
        on = false;
    }
}
