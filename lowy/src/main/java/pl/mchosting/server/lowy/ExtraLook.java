package pl.mchosting.server.lowy;

import java.util.Locale;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * What the {@link ShotExtra}s look like: one look for each pattern, and one for each element a weapon can have. The
 * pictures are made by {@code resourcepack/lowy_extras.py}.
 */
enum ExtraLook {
    SAKURA("płatki i kwiaty wiśni", ShotStage.Puff.PETAL, true, 0xff9ec5, 0xffe3ef, 0xf471a6),
    GALAKTYKA("gwiazdy i planety", ShotStage.Puff.STAR, true, 0x9a7bff, 0xffd6f6, 0x58c4ff),
    FENIKS("ogniste pióra", ShotStage.Puff.FLAME, true, 0xff9a2e, 0xffe08a, 0xe8420f),
    OGIEN("ogień", ShotStage.Puff.FLAME, false, 0xff8a2b, 0xffd84a, 0xe8420f),
    LOD("płatki śniegu", ShotStage.Puff.SNOWFLAKE, true, 0x9fdcff, 0xffffff, 0x5aa8e8),
    DUSZE("duszki", ShotStage.Puff.SOUL_FLAME, false, 0x4fd8e0, 0xc8fff8, 0x1f8f9a),
    BURZA("pioruny", ShotStage.Puff.ELECTRIC_SPARK, false, 0x8fd0ff, 0xffffff, 0x4a78ff),
    LISCIE("liście", ShotStage.Puff.LEAF, true, 0x7ddc5a, 0xd8ffb0, 0x2f9a4a),
    GWIAZDY("gwiazdy", ShotStage.Puff.STAR, true, 0xffe27a, 0xffffff, 0xb79aff),
    KRES("kryształy Endu", ShotStage.Puff.PORTAL, false, 0xc07aff, 0xf0d8ff, 0x6b2fbf),
    WODA("krople wody", ShotStage.Puff.SPLASH, false, 0x5fd0ff, 0xe0fbff, 0x1f7fd0),
    BLASK("promienie światła", ShotStage.Puff.CRIT, true, 0xffd86a, 0xfffbe0, 0xe0a030),
    OTCHLAN("oczy otchłani", ShotStage.Puff.PORTAL, false, 0x9a5cff, 0xe0c8ff, 0x4a1f9a),
    SMOK("smocze łuski", ShotStage.Puff.DRAGON_BREATH, true, 0xf07aff, 0xffd8ff, 0x8a2fc0),
    ISKRY("iskry", ShotStage.Puff.CRIT, true, 0xffb050, 0xfff0c0, 0xff6a20);

    private static final String FOLDER = "lowy/dodatki/";
    private static final double[][] LEANS = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};

    private final String displayName;
    private final ShotStage.Puff puff;
    private final boolean tumbles;
    private final int main;
    private final int pale;
    private final int deep;

    ExtraLook(String displayName, ShotStage.Puff puff, boolean tumbles, int main, int pale, int deep) {
        this.displayName = displayName;
        this.puff = puff;
        this.tumbles = tumbles;
        this.main = main;
        this.pale = pale;
        this.deep = deep;
    }

    static ExtraLook of(ExtraStyle style, Weapon weapon) {
        return switch (style) {
            case SAKURA -> SAKURA;
            case GALAKTYKA -> GALAKTYKA;
            case FENIKS -> FENIKS;
            case ZYWIOL -> element(weapon);
        };
    }

    private static ExtraLook element(Weapon weapon) {
        return switch (weapon) {
            case LUK_MYSLIWEGO, LUK_CISOWY, LUK_ELFI -> LISCIE;
            case KUSZA_TRAPERSKA, PISTOLET, KARABIN -> ISKRY;
            case KUSZA_STRAZNIKA, REWOLWER -> BLASK;
            case LUK_PLOMIENI, LUK_FENIKSA -> OGIEN;
            case KUSZA_BURZY, STRZELBA_BURZY, TROJZAB_SZTORMU -> BURZA;
            case LUK_MROZU -> LOD;
            case LUK_DUSZ -> DUSZE;
            case KUSZA_ENDU -> KRES;
            case LUK_SMOKA -> SMOK;
            case LUK_GWIAZD, SNAJPERKA, DZIALO_GWIEZDNE -> GWIAZDY;
            case KUSZA_OTCHLANI -> OTCHLAN;
            case TROJZAB_GLEBIN -> WODA;
        };
    }

    /** What it is made of, in Polish. */
    String displayName() {
        return displayName;
    }

    /** The name in the pack: "sakura". */
    String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** A model of this look: its ribbon, a line of light, or the wreath that opens before a pulled arrow. */
    String model(String piece) {
        return FOLDER + id() + "_" + piece;
    }

    /** A sound of this look; all elements of weapons share theirs. */
    String sound(String moment) {
        String voice = switch (this) {
            case SAKURA, GALAKTYKA, FENIKS -> id();
            default -> "zywiol";
        };
        return "dodatki." + voice + "." + moment;
    }

    ShotStage.Puff puff() {
        return puff;
    }

    int main() {
        return main;
    }

    int pale() {
        return pale;
    }

    int deep() {
        return deep;
    }

    /** One of its three colours, for sparks. */
    int colour(int index) {
        return switch (index % 3) {
            case 0 -> main;
            case 1 -> pale;
            default -> deep;
        };
    }

    /**
     * A small piece of this look: a petal, a star, a flame. Petals and stars tumble as {@code turn} says, flames and
     * drops always stand upright.
     */
    void bit(ShotStage stage, String key, Vector3dc at, Quaternionf turn, double size) {
        if (tumbles) {
            lit(stage, key, model("drobina"), ShotFx.WHITE, at, turn, size);
        } else {
            stage.sign(key, model("drobina"), ShotFx.WHITE, at, size);
        }
    }

    /**
     * A flat picture that is bright whichever way it is turned. The game lights a model by the axis its sides look
     * along, so the pack has every such picture leaned over, in four ways (a, b, c, d). The one that catches the most
     * light is taken, and each is a piece of its own, so that none swings round when they change.
     */
    static void lit(
            ShotStage stage, String key, String model, int colour, Vector3dc at, Quaternionf turn, double size) {
        int best = 0;
        double most = -2;
        for (int i = 0; i < LEANS.length; i++) {
            double up = turn.transform(new Vector3d(LEANS[i][0], 0, LEANS[i][1])).y;
            if (up > most + .05) {
                most = up;
                best = i;
            }
        }
        char way = "abcd".charAt(best);
        Quaternionf leaned = new Quaternionf(turn).rotateY((float) (-best * Math.PI / 2));
        stage.model(key + way, model + '_' + way, colour, at, unlean(leaned), ShotKit.cube(size));
    }

    /** Turns a model that the pack has leaned over by half a right angle back upright. */
    static Quaternionf unlean(Quaternionf turn) {
        return turn.rotateZ((float) (-Math.PI / 4));
    }
}
