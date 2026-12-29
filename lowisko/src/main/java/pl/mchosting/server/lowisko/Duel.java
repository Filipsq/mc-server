package pl.mchosting.server.lowisko;

import org.bukkit.entity.FishHook;
import org.bukkit.entity.Player;

/** An angler whose float a big fish has seen: from then on the {@link Beast} says what happens on the line. */
final class Duel {

    /** What the angler has to know after every tick. */
    enum Word {
        ON,
        /** The fish is gone without having taken the hook; the float still lies in the water. */
        MISSED,
        OVER
    }

    final Angler angler;
    final Player player;
    final Journal journal;
    final FishHook hook;
    final FightLevel level;
    final Beast beast;

    /** The fight on the bar in this round; null between the rounds. */
    Reel reel;

    Word word = Word.ON;

    /** The click for the bite came. */
    boolean struck;

    /** Rounds lost before the first one that was won, see {@link Bout#counts}. */
    int slipped;

    Duel(Angler angler, Player player, Journal journal, FishHook hook, FightLevel level, Beast beast) {
        this.angler = angler;
        this.player = player;
        this.journal = journal;
        this.hook = hook;
        this.level = level;
        this.beast = beast;
    }

    /** Whether the hand of the angler moves something now; in a leap everybody only looks. */
    boolean pulls() {
        return reel != null && beast.state() == Beast.State.FIGHTS;
    }

    /** Before the bite the line may be pulled out as always. */
    boolean loose() {
        return beast.state() == Beast.State.COMES;
    }

    /** The angler goes, or the line is gone. */
    void end() {
        beast.drop(this);
    }
}
