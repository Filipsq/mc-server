package pl.mchosting.server.legendy;

import java.util.List;
import org.bukkit.Location;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Entity;

/**
 * A boss with a fight of his own (Fiq 2026-12-24: "żeby każdy boss miał swoją mechanikę, styl walki"): he has an arena to
 * himself, blows that no other boss has, and parts of his body that can be hurt now or not. The room ({@link Expedition})
 * lets his time go on and counts his health, {@link Fray} asks him what the weapons reach.
 */
interface Duel {
    /** Something that weapons and companions can hit: a part of him, or a thing his strength hangs on. */
    interface Limb {
        /** Stands where it is, for everything that looks at an entity. */
        Entity mark();

        /** Whose wounds, burns and frost it shares: parts of one body answer with the same entity. */
        Entity bearer();

        /** Whether it is a part of the boss himself. */
        boolean flesh();

        /** The place under it. */
        Location feet();

        double radius();

        double height();

        /** How much of a blow it feels; 0 while nothing hurts it. */
        double share();

        /** Whether it is up to the party to find out if this is the right one: then companions leave it alone. */
        default boolean riddle() {
            return false;
        }
    }

    /**
     * The fight that belongs to a lair.
     *
     * @param feat the word of the feat he shows as soon as he has come, or null (tests)
     */
    static Duel in(Lair lair, Expedition room, String feat) {
        return switch (lair) {
            case SHELF -> new WyrmStage(room, feat);
            case CRATER -> new KragorStage(room, feat);
            case SUMMIT -> new VeyraStage(room, feat);
            case CAMP -> new WarlordStage(room, feat);
            case COURT -> new LancerStage(room, feat);
            case REEF -> new EmperorStage(room, feat);
            case GLADE -> new MatronStage(room, feat);
            case SHRINE -> new VixenStage(room, feat);
            case CAVERN -> new CitadelStage(room, feat);
            case RUINS -> new NoxStage(room, feat);
        };
    }

    /** The words of the great feats of the boss of a lair. */
    static List<String> feats(Lair lair) {
        return switch (lair) {
            case SHELF -> DuelFight.words(WyrmFight.Act.class);
            case CRATER -> DuelFight.words(KragorFight.Act.class);
            case SUMMIT -> DuelFight.words(VeyraFight.Act.class);
            case CAMP -> DuelFight.words(WarlordFight.Act.class);
            case COURT -> DuelFight.words(LancerFight.Act.class);
            case REEF -> DuelFight.words(EmperorFight.Act.class);
            case GLADE -> DuelFight.words(MatronFight.Act.class);
            case SHRINE -> DuelFight.words(VixenFight.Act.class);
            case CAVERN -> DuelFight.words(CitadelFight.Act.class);
            case RUINS -> DuelFight.words(NoxFight.Act.class);
        };
    }

    /** What can be hurt now; empty while nothing hurts him. */
    List<Limb> limbs();

    /**
     * A blow lands on one of them.
     *
     * @return the health the boss loses, 0 when only the thing itself suffers
     */
    int struck(Limb limb, int amount);

    /** Whether something hard of his is in the way from one spot to another; then everybody sees the blow glance off. */
    boolean wards(Location from, Location to, double radius);

    /** Moves to the part that matters most now: what can be hurt and is nearest to the party, else his head. */
    Entity mark();

    /** Ticks until the blow that is announced lands, or until he can be hurt again; -1 when nobody waits for either. */
    int blow();

    /** Whether whoever stays at a spot, relative to the arena, will be hurt. */
    boolean threatens(double x, double z);

    /** Whether something goes over the floor now that everybody has to leap over. */
    boolean leaping();

    /** How high over the floor of the arena companions walk there: they do not wade through what has flooded it. */
    default double surface(double x, double z) {
        return 0;
    }

    /** His time goes on by a frame of five ticks; without this he stands still. */
    void frame();

    /** Runs every tick. */
    void tick();

    /** Writes on the bar over the fight what is going on. */
    void tell(BossBar gauge);

    /** Whether he has fallen and nothing more is to be seen of it. */
    boolean over();

    void remove();
}
