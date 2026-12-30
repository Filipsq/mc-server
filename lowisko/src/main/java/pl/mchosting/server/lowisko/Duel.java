package pl.mchosting.server.lowisko;

import java.util.Optional;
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

    /** How strong the angler was when the fish took the hook, see {@link Might}: calm water counts then, wherever it swims later. */
    private int might;

    /** The fight on the bar in this round; null between the rounds. */
    Reel reel;

    Word word = Word.ON;

    /** The click for the bite came. */
    boolean struck;

    /** Rounds lost before the first one that was won, see {@link Bout#counts}. */
    int slipped;

    /** In the {@link Finale} the angler has pressed something and wants to go on. */
    boolean enough;

    /** Whether a key is held; at first it is still the one of the fight. */
    private boolean held = true;

    Duel(Angler angler, Player player, Journal journal, FishHook hook, FightLevel level, Beast beast, int might) {
        this.angler = angler;
        this.player = player;
        this.journal = journal;
        this.hook = hook;
        this.level = level;
        this.beast = beast;
        this.might = might;
    }

    /** The strength of the angler, with those who pull at the same fish. */
    int might() {
        return might + Might.friends(beast.duels().size());
    }

    void might(int now) {
        might = now;
    }

    Might.Odds odds() {
        return Might.odds(beast.giant.needs, might());
    }

    /** What would help against this fish, if anything is missing. */
    Optional<String> advice() {
        int lacks = Might.lacks(beast.giant.needs, might());
        return lacks == 0 ? Optional.empty() : Advice.of(journal, lacks, Advice.calmed(journal, might), true);
    }

    /** Whether the hand of the angler moves something now; in a leap everybody only looks. */
    boolean pulls() {
        return reel != null && beast.state() == Beast.State.FIGHTS;
    }

    /** What the hand of the angler does while nothing moves on the bar; only a new press counts. */
    void presses(boolean now) {
        enough |= now && !held && beast.state() == Beast.State.POSES;
        held = now;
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
