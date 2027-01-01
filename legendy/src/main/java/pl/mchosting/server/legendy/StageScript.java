package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.legendy.act.Size;

/**
 * The show on the hatching stage, after Fiq's films (2026-12-23: Legendy-Wylegarnia.mp4 and Legendy-Stala-kamera.mp4):
 * the egg pops up, becomes as many as were bought and lands on the podiums, rocks and cracks, flies apart in a flash and
 * the companion stands there under its light with its name on a plate. Every display of it with its whole way, in ticks
 * from the first moment; the sounds are cut from the same films, so the moments of the cracks and of the burst are
 * theirs. Pure.
 */
final class StageScript {
    /** Ticks between two poses; a display glides from one to the next. */
    static final int STEP = 2;

    /** Ticks after the burst until all names are there. */
    private static final int SEEN = 22;

    static final String PATH = "legendy/scena/";

    /**
     * The sheets that dim the world have their borders drawn out, so that no screen and no field of view sees where they
     * end: only this part of the model is the picture itself (legendy_scena.py: endless).
     */
    static final float ENDLESS = 16 / 6f;

    /**
     * How far away the frame round the stage is, and how much of the view its picture covers (legendy_scena.py: FRAME).
     * The game draws what is farther first, piece by piece and by their middles. Were the frame farther away, the drawn
     * out parts of it would come before the ground and hide it.
     */
    static final float FRAME = .6f, FRAME_WIDE = 2.25f, FRAME_HIGH = 1.55f;

    static final String FRAME_NAME = PATH + "rama";

    private static final int WHITE = 0xFFFFFF, WARM = 0xFFF3C4;
    /** Colours of the plates and lights of the ranks (legendy_scena.py: RANKS). */
    static final int[] RANK = {0xDDE6F5, 0x7DF58C, 0x63E6F7, 0xC08BFF, 0xFFC83D, 0xFF6B6B, 0xFF7AD1, 0xFFD86B};
    /** The rainbow egg throws sparks of all colours. */
    private static final int[] RAINBOW = {0xFF5D5D, 0xFFB03A, 0xFFE95A, 0x7CF57C, 0x5DE3FF, 0x8C9BFF, 0xE27BFF};

    /** Half the height of a light's model for half a width of a block. */
    private static final float STREAK = .25f, COLUMN = 4;

    /** The rainbow egg: how high its model is at scale 1, and the part that flies off. */
    private static final float RAINBOW_TALL = 3.37f;

    private static final class Rainbow {
        static final Bones BONES = Bones.read("/pomocnicy/jajko.txt").getFirst();
        static final int TOP = BONES.part("top"), JEWEL = BONES.part("jewel");
    }

    final StageLayout layout;
    /** When the shell cracks for the first, second and third time, when the eggs burst and when the show is over. */
    final int[] cracks;

    final int burst, end;

    private final List<StageProp> props = new ArrayList<>();
    private final Random dice;
    private final int egg, quality;
    private final boolean ultimate, alone;
    private final int greatest;
    private final int[] shell;
    /** The colour of its runes and sparks, and of the light that breaks out of it. */
    private final int light, blaze;

    /**
     * @param egg the egg's number; {@link UltimateEgg#ID} for the rainbow egg
     * @param heading its name
     * @param shell its colours, the main one first
     * @param quality 0 to 3: how many sparks and splinters fly
     */
    StageScript(int egg, String heading, int[] shell, List<Hatchling> cast, int quality) {
        this.egg = egg;
        this.shell = shell;
        this.quality = quality;
        ultimate = egg == UltimateEgg.ID;
        alone = cast.size() == 1;
        greatest = cast.stream()
                .filter(guest -> guest.hero() >= 0)
                .mapToInt(Hatchling::rank)
                .max()
                .orElse(-1);
        cracks = ultimate ? new int[] {27, 34, 41} : new int[] {17, 24, 31};
        burst = ultimate ? 50 : 40;
        end = burst + (alone ? 64 : cast.size() < 5 ? 72 : 84) + (ultimate ? 16 : 0);
        light = bright(shell[0]);
        blaze = ultimate ? 0xFFDF8E : light;
        dice = new Random(egg * 31L + cast.hashCode());
        layout = StageLayout.of(cast.size());
        ground();
        for (int i = 0; i < cast.size(); i++) new Act(i, layout.spots().get(i), cast.get(i)).play();
        heading(heading, cast.size());
    }

    List<StageProp> props() {
        return props;
    }

    boolean ultimate() {
        return ultimate;
    }

    /** The rank of the rarest companion in the eggs, or -1 when there are only crystals. */
    int greatest() {
        return greatest;
    }

    /** Where a player who skips lands: right before the burst, or at the end once they saw what was in the eggs. */
    int skip(int tick) {
        return tick < burst - 2 ? burst - 2 : tick < burst + SEEN ? tick : end;
    }

    // ------------------------------------------------------------------------------------------ the place

    private void ground() {
        StageView view = layout.view();
        // The veil: first a thin one, it gets darker while the eggs rock and clears after the burst.
        // The light of the burst shines through it for a moment.
        int tint = ultimate ? 0x3C1FA4 : 0x16142E, haze = ultimate ? 0xE8D2F0 : 0xF2E6D4;
        float back = layout.back();
        // It stands on the ground of the stage, and there goes on towards the eyes.
        float ground = -layout.floor() - .02f;
        float foot = (float) ((back * Math.sin(view.down()) + ground) / (back * Math.cos(view.down()))),
                high = 1.4f - foot;
        StagePose wall = new StagePose(
                view.point(0, foot + high / 2, back),
                view.facing(),
                new Vector3f(ENDLESS * back * 1.9f, ENDLESS * back * high / 2, 1),
                new Quaternionf());
        float behind = -view.point(0, foot, back).z;
        StagePose low = new StagePose(
                new Vector3f(0, ground, -behind / 2),
                new Quaternionf(),
                new Vector3f(ENDLESS * back * 1.9f, 1, behind / 2),
                new Quaternionf());
        // Beyond the stage there may be something nearer than the veil, so there it is dark right before the eyes too.
        StagePose round = new StagePose(
                view.point(0, 0, FRAME),
                view.facing(),
                new Vector3f(1.6f * FRAME * FRAME_WIDE, 1.6f * FRAME * FRAME_HIGH, 1),
                new Quaternionf());
        for (StagePose place : List.of(wall, low, round)) {
            String name = place == round ? FRAME_NAME : PATH + (place == low ? "cien_ziemi" : "zaslona");
            // All round the violet one would be too bright.
            int dye = place == round && ultimate ? 0x1C1050 : tint;
            props.add(new StageProp(
                    0,
                    end + 1,
                    t -> t >= burst - 1 && t < burst + 7
                            ? new StageProp.Model(name + (t < burst + 3 ? 2 : t < burst + 5 ? 1 : 0), haze)
                            : new StageProp.Model(name + veil(t), dye),
                    t -> place));
        }
        Vector3f floor = new Vector3f(0, -layout.floor(), -layout.middle());
        props.add(new StageProp(
                0,
                end + 1,
                t -> new StageProp.Model(PATH + "scena", stone(t)),
                t -> StagePose.of(floor, layout.radius() / 1.5f * (.35f + .65f * soft(t / 7f)))));
        StageLayout.Shelf shelf = layout.shelf();
        if (shelf == null) return;
        int pieces = Math.max(2, Math.round(shelf.wide() / 2.7f));
        float wide = shelf.wide() / pieces;
        for (int i = 0; i < pieces; i++) {
            float x = (i - (pieces - 1) / 2f) * wide;
            props.add(new StageProp(0, end + 1, t -> new StageProp.Model(PATH + "polka", stone(t)), t -> {
                float up = soft((t - 1) / 7f);
                return new StagePose(
                        new Vector3f(x, shelf.top() - (1 - up) * shelf.tall(), shelf.front()),
                        new Quaternionf(),
                        new Vector3f(wide / 3, shelf.tall() / 1.25f, shelf.deep()),
                        new Quaternionf());
            }));
        }
    }

    /** The colour of the light on the floor and the shelf: it darkens with the veil, and the burst lights it up. */
    private int stone(int t) {
        float dark = .30f * (t < burst - 1 ? tension(t) : 0) + (t > burst ? .22f * soft((t - burst - 4) / 8f) : 0);
        float lit = .92f - dark,
                violet = ultimate ? Math.min(1, soft(t / 14f)) * (t < burst - 1 ? 1 : soft((t - burst - 3) / 8f)) : 0;
        return channel(lit * (1 - .30f * violet)) << 16 | channel(lit * (1 - .42f * violet)) << 8 | channel(lit);
    }

    private static int channel(float part) {
        // In steps, so that a change nobody sees is not sent.
        return Math.clamp(Math.round(part * 42) * 6, 0, 255);
    }

    private int veil(int t) {
        if (t < 3 || t >= end - 1) return 0;
        if (t < cracks[0]) return 1;
        if (t < burst) return t < cracks[1] ? 2 : 3;
        return ultimate ? 2 : 1;
    }

    private void heading(String name, int count) {
        StageView view = layout.view();
        float far = 1.5f, y = .565f;
        int rank = ultimate ? 7 : 0;
        String times = "×" + count;
        int wide = StageText.width(StageText.MIDDLE, name), more = StageText.width(StageText.NUMBERS, times);
        int star = 34, gap = 30, all = star + wide + gap + more;
        float large = 1.75f, chip = 1.3f, unit = Math.min(.0015f, .95f / all);
        StageProp.Words label = StageText.label(rank, (int) ((all + 34) / large));
        heading(label, 0, y, far, unit * large, StageText.LABEL_HEIGHT);
        float left = -all / 2f;
        int accent = ultimate ? RANK[7] : light;
        heading(
                StageText.chip((int) ((more + 6) / chip), accent),
                (left + star + wide + gap + more / 2f) / chip,
                y,
                far * .995f,
                unit * chip,
                StageText.LABEL_HEIGHT);
        heading(StageText.sign(StageText.STAR, accent), left + star / 2f - 4, y, far * .99f, unit, 30);
        heading(
                StageText.words(StageText.MIDDLE, name, WHITE),
                left + star + wide / 2f,
                y,
                far * .99f,
                unit,
                LETTER_MIDDLE);
        heading(
                StageText.words(StageText.NUMBERS, times, 0x0F1228),
                left + star + wide + gap + more / 2f,
                y,
                far * .99f,
                unit,
                LETTER_MIDDLE);
        float side = all / 2f + 32 + 44;
        heading(StageText.sign(StageText.LINE_LEFT, accent), -side, y, far, unit, 9);
        heading(StageText.sign(StageText.LINE_RIGHT, accent), side, y, far, unit, 9);
    }

    /** How far under the line of the letters their middle is, for {@link #written}: minus half a capital letter. */
    static final int LETTER_LARGE = -42, LETTER_MIDDLE = -24, LETTER_SMALL = -14;

    private void heading(StageProp.Words words, float x, float y, float far, float unit, int tall) {
        StageView view = layout.view();
        props.add(StageProp.of(2, end - 1, words, t -> {
            float in = soft((t - 2) / 7f), out = soft((t - end + 5) / 4f);
            return written(view, x * unit, y + .16f * (1 - in) + .2f * out, far, unit, tall);
        }));
    }

    /**
     * Where a text display has to be so that its middle is seen at ({@code x}, {@code y}); a pixel of it is
     * {@code unit} wide there.
     *
     * @param tall how high the picture is; or, below 0, for letters: twice how far their middle is over their line
     */
    static StagePose written(StageView view, float x, float y, float far, float unit, int tall) {
        // A display draws its line 2 pixels over its place, and pictures hang down from it while letters stand on it.
        // Letters begin after their outline, and everything a pixel further to the right than it should.
        float middle = 2 - tall / 2f, right = 1 + (tall < 0 ? -tall / 12 + 1 : 0);
        return view.card(x - right * unit, y - middle * unit, far, unit * far / StageText.PIXEL);
    }

    // ------------------------------------------------------------------------------------------ one egg

    /** One egg and what is in it. */
    private final class Act {
        private final int index;
        private final StageLayout.Spot spot;
        private final Hatchling guest;
        private final StageView view = layout.view();
        private final int colour, lands;
        /** The rarest are the last to come out of the light. */
        private final int opens;
        /** How large the egg's model is; how far a picture reaches that is as large as the egg. */
        private final float scale, reach;
        /** Whoever stands at the side turns to the eyes. */
        private final float faces;

        Act(int index, StageLayout.Spot spot, Hatchling guest) {
            this.index = index;
            this.spot = spot;
            this.guest = guest;
            colour = RANK[guest.rank()];
            lands = alone ? 8 : 17 + index % 5;
            opens = burst + (guest.rank() >= 4 && !alone ? 3 : 1) + index % 2;
            scale = ultimate ? spot.tall() / RAINBOW_TALL : spot.tall() * 16 / 14;
            reach = spot.tall() / 2 / spot.far();
            faces = -.8f * (float) Math.atan(spot.x());
        }

        void play() {
            podium();
            if (ultimate) rainbow();
            else egg();
            lights();
            splinters();
            if (guest.hero() < 0) crystals();
            else companion();
            plate();
        }

        private void add(int from, int to, String model, int colour, StageProp.Motion motion) {
            props.add(StageProp.of(from, to, new StageProp.Model(PATH + model, colour), motion));
        }

        /** The egg's colour, and from the burst on that of the companion. */
        private StageProp.Looks dyed(String model) {
            var before = new StageProp.Model(PATH + model, light);
            var after = new StageProp.Model(PATH + model, colour);
            return t -> t < opens ? before : after;
        }

        // -------------------------------------------------------------------------------------- podium

        private void podium() {
            int up = 1 + index % 5;
            Vector3f top = spot.top();
            float r = spot.radius(), under = StageLayout.PODIUM * r;
            StageProp.Motion rises = t -> {
                float in = over((t - up) / 9f);
                return StagePose.of(
                        new Vector3f(top).add(0, -under * (1 - Math.min(1, in)), 0), r * (.25f + .75f * in));
            };
            add(0, end + 1, "podest", -1, rises);
            flat(
                    "cien",
                    0,
                    t -> r * 1.42f * soft((t - up) / 8f),
                    -under + .012f,
                    0,
                    t -> new StageProp.Model(PATH + "cien"));
            StageProp.Looks outer = dyed("runy0"), inner = dyed("runy1");
            flat("runy0", up, t -> r * 1.05f * soft((t - up - 2) / 10f), .055f, .012f, outer);
            flat("runy1", up, t -> r * .92f * soft((t - up - 3) / 10f), .036f, -.02f, inner);
            StageProp.Looks strong = dyed("poswiata"), weak = dyed("poswiata_b");
            flat(
                    "poswiata",
                    up,
                    t -> {
                        float beat = 1 + .07f * (float) Math.sin(t * .22 + index);
                        float hot = t < burst ? .25f * tension(t) : .35f * (1 - soft((t - burst - 4) / 16f));
                        return r * (.86f + hot) * beat * soft((t - up - 3) / 8f);
                    },
                    .024f,
                    0,
                    t -> t > cracks[0] ? strong.at(t) : weak.at(t));
        }

        /** Something that lies on the podium and turns by {@code spin} a tick. */
        private void flat(String name, int from, Grow radius, float over, float spin, StageProp.Looks looks) {
            props.add(new StageProp(
                    from,
                    end + 1,
                    looks,
                    t -> new StagePose(
                            new Vector3f(spot.top()).add(0, over, 0),
                            new Quaternionf().rotateY(spin * t),
                            new Vector3f(
                                    Math.max(StagePose.SPECK, radius.at(t)),
                                    1,
                                    Math.max(StagePose.SPECK, radius.at(t))),
                            new Quaternionf())));
        }

        // -------------------------------------------------------------------------------------- the egg

        /** Where the egg's foot is and how large it is: from the middle of the stage onto its podium. */
        private Matrix4f stands(int t) {
            float grown = over((t - 1) / 7f);
            Vector3f foot = new Vector3f(spot.top());
            if (!alone) {
                Vector3f middle = view.point(0, -.12f, 3.9f);
                float way = soft((t - 9 - index % 5 * .6f) / 8f);
                float start = index == 0 ? 1 : .3f;
                foot.lerp(middle.sub(0, spot.tall() * .5f, 0), 1 - way);
                foot.y += .55f * (float) Math.sin(Math.PI * way);
                grown *= (index == 0 ? 1.15f : start) * (1 - way) + way;
            } else foot.y += .5f * (1 - soft(t / 8f));
            // It lands with a little bounce, and jumps with every crack.
            foot.y += .10f * spot.tall() * bounce(t - lands);
            float lean = .035f * (float) Math.sin(t * .35 + index) * soft((t - lands) / 6f);
            for (int crack : cracks) {
                int since = t - crack;
                if (since < 0) continue;
                foot.y += .09f * spot.tall() * bounce(since);
                lean += .17f * (float) (Math.exp(-since / 6.0) * Math.cos(since * .9)) * (crack == cracks[1] ? -1 : 1);
            }
            float tense = tension(t);
            lean += .075f * tense * (float) Math.sin(t * 1.35 + index * 2);
            grown *= 1 + .09f * tense * tense;
            return new Matrix4f()
                    .translate(foot)
                    .rotateZ(lean)
                    .rotateX(.4f * lean * (float) Math.sin(index + 1))
                    .rotateY(faces + .10f * (float) Math.sin(t * .11 + index))
                    .scale(Math.max(StagePose.SPECK, grown));
        }

        private int hidden() {
            return index == 0 || alone ? 0 : 9;
        }

        private void egg() {
            // The model stands on y = 1 of 16, the display is in its middle.
            StageProp.Motion whole = t -> StagePose.of(stands(t).scale(scale).translate(0, 7 / 16f, 0));
            props.add(StageProp.of(hidden(), burst + 1, new StageProp.Model("legendy/egg" + egg), whole));
            props.add(new StageProp(
                    cracks[0],
                    burst + 1,
                    t -> new StageProp.Model(
                            PATH + "rysa" + (t < cracks[1] ? 0 : t < cracks[2] ? 1 : 2) + "/" + egg,
                            mixed(light, WARM)),
                    whole));
            Matrix4f last = stands(burst);
            half("dol", last, false);
            half("gora", last, true);
        }

        /** Half of the shell: the lower one tips over on the podium, the upper one flies off. */
        private void half(String name, Matrix4f last, boolean upper) {
            add(
                    burst + 1,
                    burst + 22,
                    name + "/" + egg,
                    -1,
                    t -> StagePose.of(
                            thrown(last, t - burst, upper).scale(scale).translate(0, 7 / 16f, 0)));
        }

        private Matrix4f thrown(Matrix4f last, int since, boolean upper) {
            float side = alone || spot.x() > .01f ? 1 : -1, tall = spot.tall(), t = since;
            float gone = 1 - soft((t - (upper ? 5 : 6)) / 11f);
            Matrix4f m = new Matrix4f(last);
            if (upper) {
                float up = tall * (.075f * t - .0024f * t * t), out = side * tall * (alone ? .040f : .020f) * t;
                return m.translateLocal(out, up, .02f * t)
                        .translate(0, .55f * tall, 0)
                        .rotateZ(-side * .115f * t)
                        .rotateX(-.06f * t)
                        .scale(Math.max(StagePose.SPECK, gone))
                        .translate(0, -.55f * tall, 0);
            }
            return m.translateLocal(-side * tall * .010f * t, 0, 0)
                    .rotateZ(side * .05f * Math.min(t, 7))
                    .scale(Math.max(StagePose.SPECK, gone));
        }

        /** The rainbow egg moves by its bones; its top and the jewel on it fly off. */
        private void rainbow() {
            Matrix4f last = stands(burst);
            List<String> models = new ArrayList<>(List.of("body"));
            for (int i = 0; i < Rainbow.BONES.rig().size(); i++) models.add("p" + i);
            for (int i = 0; i < models.size(); i++) {
                int part = i - 1;
                boolean top = part == Rainbow.TOP || part == Rainbow.JEWEL;
                props.add(StageProp.of(
                        hidden(), burst + 22, new StageProp.Model("legendy/split/egg100_" + models.get(i)), t -> {
                            Matrix4f base = t <= burst ? stands(t) : thrown(last, t - burst, top);
                            base.scale(scale);
                            // The faster the closer the burst.
                            float pace = t + 40 * tension(t);
                            return StagePose.of(
                                    part < 0 ? base : base.mul(Rainbow.BONES.pose(pace / 20, 0, 0)[part]));
                        }));
            }
        }

        // -------------------------------------------------------------------------------------- lights

        private void lights() {
            float x = spot.x(), y = view.seen(spot.heart()).y, far = spot.far();
            // The egg glows brighter and brighter, until nobody sees how its shell comes apart.
            float halo = front(2.2f), core = halo - .05f, white = halo - .09f, line = halo - .13f;
            props.add(new StageProp(
                    burst - 12,
                    burst + 11,
                    t -> new StageProp.Model(
                            PATH
                                    + (t < burst - 7
                                            ? "blask_c"
                                            : t < burst - 3 ? "blask_b" : t < burst + 6 ? "blask" : "blask_b"),
                            blaze),
                    t -> {
                        int since = t - burst;
                        float r =
                                since < 0 ? .7f + 1.7f * soft((since + 12) / 12f) : 2.4f * (1 - soft((since - 2) / 9f));
                        return view.shine(x, y, halo, reach * r);
                    }));
            add(burst - 5, burst + 9, "blysk", mixed(blaze, WHITE), t -> {
                int since = t - burst;
                float r = since < 0 ? .35f + 1.25f * soft((since + 5) / 5f) : 1.65f * (1 - soft((since - 1) / 8f));
                return view.shine(x, y, core, reach * r);
            });
            add(
                    burst - 2,
                    burst + 7,
                    "blysk",
                    WHITE,
                    t -> view.shine(x, y, white, reach * (t < burst ? .7f : 1.2f * (1 - soft((t - burst - 1) / 6f)))));
            float wide = alone ? 2.9f : 1.9f;
            props.add(new StageProp(
                    burst - 6,
                    burst + 13,
                    t -> new StageProp.Model(
                            PATH + (t < burst + 6 ? "smuga" : "smuga_b"), mixed(mixed(blaze, WHITE), WHITE)),
                    t -> {
                        int since = t - burst;
                        float r = since < 0 ? soft((since + 6) / 6f) : 1 - soft((since - 4) / 9f);
                        return view.glow(x, y, line, reach * wide * r, reach * .34f * (.4f + .6f * r), STREAK, 0);
                    }));
            // A thin ring runs out of the burst.
            props.add(new StageProp(
                    burst + 1,
                    burst + 14,
                    t -> new StageProp.Model(
                            PATH + (t < burst + 6 ? "fala" : t < burst + 10 ? "fala_b" : "fala_c"),
                            mixed(colour, WHITE)),
                    t -> view.glow(x, y, front(1.7f), reach * (.4f + 1.3f * out((t - burst - 1) / 12f)), 0)));
            // The light the companion stands in: behind it, so it never washes it out.
            float behind = far + spot.radius() * .5f, foot = view.seen(spot.top()).y;
            float tall = alone ? .52f : .30f;
            StageProp.Looks beam = dyed("slup"), pale = dyed("slup_b");
            props.add(new StageProp(burst - 3, end + 1, t -> t < burst + 10 ? beam.at(t) : pale.at(t), t -> {
                float in = soft((t - burst + 3) / 5f), calm = soft((t - burst - 6) / 14f);
                float r = spot.radius() / far * (1.05f - .25f * calm) * in;
                return view.glow(x, foot + tall * .96f, behind, r, tall, COLUMN, 0);
            }));
            boolean rare = guest.rank() >= 4;
            props.add(new StageProp(
                    burst - 1,
                    rare ? end + 1 : burst + 16,
                    t -> new StageProp.Model(
                            PATH + (t < burst + 8 ? "promienie" : "promienie_b"), t < opens ? WARM : colour),
                    t -> {
                        float in = soft((t - burst + 1) / 6f), gone = rare ? 0 : soft((t - burst - 7) / 9f);
                        float r = reach * (rare ? 2.1f : 1.7f) * in * (1 - gone);
                        return view.glow(x, y, behind + .25f, r, .012f * t);
                    }));
            if (rare) {
                add(
                        opens,
                        end + 1,
                        "blask_c",
                        colour,
                        t -> view.glow(
                                x,
                                y,
                                behind + .2f,
                                reach * 1.55f * soft((t - opens) / 8f) * (1 + .05f * (float) Math.sin(t * .2)),
                                0));
            }
            if (guest.rank() >= 6 || ultimate && alone) {
                // A great ring of runes stands behind the greatest ones.
                for (int k = 0; k < 2; k++) {
                    int turn = k == 0 ? 1 : -1;
                    add(
                            opens,
                            end + 1,
                            "krag" + k,
                            mixed(colour, WHITE),
                            t -> view.glow(
                                    x,
                                    y + .01f,
                                    behind + .3f,
                                    reach * 1.32f * over((t - opens - 2) / 12f),
                                    turn * .012f * t));
                }
            }
        }

        /** Comets round the egg, splinters of its shell from the burst, and sparks round what came out. */
        private void splinters() {
            Vector3f heart = spot.heart();
            int comets = quality == 0 ? 0 : alone ? 3 : ultimate ? 2 : 1;
            for (int k = 0; k < comets; k++) {
                double phase = 2 * Math.PI * k / comets + index, tilt = .35 * (k % 2 == 0 ? 1 : -1);
                int dye = ultimate ? RAINBOW[(k * 2 + index) % RAINBOW.length] : mixed(light, WHITE);
                float r = spot.tall() * (.62f + .07f * k);
                add(lands + 4 + 3 * k, burst - 1, "kometa", dye, t -> {
                    Vector3f now = view.seen(orbit(heart, r, phase, tilt, t)),
                            next = view.seen(orbit(heart, r, phase, tilt, t + .5f));
                    float size = .26f * reach * soft((t - lands - 4) / 5f);
                    return view.glow(
                            now.x, now.y, now.z, size, size, 1, (float) Math.atan2(next.y - now.y, next.x - now.x));
                });
            }
            int count = Math.max(2, (alone ? 26 : layout.spots().size() < 5 ? 12 : 7) * (1 + quality) / 4);
            for (int k = 0; k < count; k++) {
                double angle = 2 * Math.PI * (k + dice.nextDouble() * .7) / count;
                float speed = spot.tall() * (.052f + .055f * dice.nextFloat()),
                        size = spot.tall() * (.016f + .022f * dice.nextFloat());
                Vector3f push = new Vector3f(
                        (float) Math.cos(angle) * speed,
                        (float) Math.sin(angle) * speed * .8f + .045f * spot.tall(),
                        (dice.nextFloat() - .35f) * speed);
                Quaternionf axis = new Quaternionf().rotateXYZ(dice.nextFloat() * 6, dice.nextFloat() * 6, 0);
                int gone = burst + 14 + dice.nextInt(10);
                int dye = ultimate
                        ? RAINBOW[k % RAINBOW.length]
                        : k % 3 == 0 ? WHITE : k % 3 == 1 ? mixed(light, WHITE) : bright(shell[k % shell.length]);
                add(burst + 1, gone, "kostka", dye, t -> {
                    float s = t - burst;
                    // The air holds them up: fast at first, then they sink.
                    float way = 9 * (1 - (float) Math.exp(-s / 9));
                    Vector3f at = new Vector3f(push).mul(way).add(heart).sub(0, .0011f * spot.tall() * s * s, 0);
                    return StagePose.of(
                            at, new Quaternionf(axis).rotateY(.22f * s), size * (1 - soft((t - gone + 8) / 8f)));
                });
            }
            int sparks = (alone ? 14 : layout.spots().size() < 5 ? 7 : 4) * (1 + quality) / 4;
            for (int k = 0; k < sparks; k++) {
                int from = opens + 4 + dice.nextInt(12), every = 18 + dice.nextInt(12);
                float px = (dice.nextFloat() - .5f) * 2.3f * reach,
                        py = (dice.nextFloat() * .95f - .35f) * 2.1f * reach;
                float size = reach * (.10f + .13f * dice.nextFloat());
                int dye = ultimate && guest.rank() < 7
                        ? RAINBOW[k % RAINBOW.length]
                        : k % 3 == 0 ? WHITE : mixed(colour, WHITE);
                float near = k % 3 == 0 ? before(spot) : spot.far() + .3f;
                add(from, end, "iskra", dye, t -> {
                    float life = (t - from) % every / (float) every, wave = (t - from) / every * 2.4f;
                    float glint = (float) Math.sin(Math.PI * Math.min(1, life * 1.35));
                    // It comes up again somewhere else.
                    float dx = px * (float) Math.cos(wave) - py * .6f * (float) Math.sin(wave);
                    float dy = py * (float) Math.cos(wave * .7f) + .25f * reach * life;
                    return view.glow(
                            spot.x() + dx,
                            view.seen(spot.heart()).y + dy,
                            near,
                            Math.max(1e-4f, size * glint),
                            .3f * life);
                });
            }
        }

        /** How far away a light has to be that is this many times as large as the egg, so that it is all in front of it. */
        private float front(float large) {
            return (spot.far() - .55f * spot.tall()) / (1 + .6f * large * reach);
        }

        private static float before(StageLayout.Spot spot) {
            return spot.far() - spot.radius() * .8f;
        }

        private static Vector3f orbit(Vector3f heart, float r, double phase, double tilt, float t) {
            double a = phase + .23 * t + .0016 * t * t;
            float x = (float) Math.cos(a) * r, z = (float) Math.sin(a) * r;
            return new Vector3f(x, (float) (x * Math.sin(tilt)) + .12f * r * (float) Math.sin(a * 2), z).add(heart);
        }

        // -------------------------------------------------------------------------------------- what was in it

        /** Up out of the light, once around, down on the podium; then it sways so that it is seen from both sides. */
        private Matrix4f shown(int t, float room, float sway) {
            int since = t - opens;
            float grown = over((since - 1) / 9f) * room;
            float jump = since < 13
                    ? (alone ? .20f : .26f)
                            * spot.tall()
                            * (float) Math.sin(Math.PI * Math.clamp((since - 1) / 12f, 0, 1))
                    : 0;
            jump += .05f * spot.tall() * bounce(since - 13);
            float turn = -2.6f * (1 - out(since / 16f))
                    + sway * (float) Math.sin((since - 16) * .075 + index * .9) * soft((since - 12) / 12f);
            return new Matrix4f()
                    .translate(new Vector3f(spot.top()).add(0, jump, 0))
                    .rotateY((float) Math.PI + faces + turn)
                    .scale(Math.max(StagePose.SPECK, grown));
        }

        private void companion() {
            int hero = guest.hero();
            CompanionGait.Rig rig = CompanionGait.of(hero, 0);
            Size size = Size.of(hero, 0);
            // As large as its podium has room for: small ones grow, and long ones do not reach over to the next.
            float broad = (float) Math.max(size.width(), .72 * size.length());
            float room =
                    (float) Math.min(spot.tall() * 1.02 / size.height(), (alone ? 2.6 : 2.15) * spot.radius() / broad);
            // A long one would reach over to the next podium.
            float sway = (float) (.42 * Math.min(1, 1.1 * size.width() / size.length()));
            boolean flies = rig != null && rig.kind() == CompanionGait.Kind.FLY;
            float foot = (float) size.foot(), scale = CompanionGait.size(hero, 0);
            int parts = rig == null ? 0 : rig.size();
            for (int i = -1; i < parts; i++) {
                int part = i;
                String model = rig == null ? "legendy/h" + hero : CompanionGait.model(hero, 0, i);
                props.add(StageProp.of(opens, end + 1, new StageProp.Model(model), t -> {
                    float hover = flies ? .10f + .035f * (float) Math.sin(t * .16 + index) : 0;
                    Matrix4f body = shown(t, room, sway)
                            .translate(0, hover * spot.tall() / room - foot, 0)
                            .scale(scale);
                    if (part < 0 && (rig == null || rig.bones() != null)) return StagePose.of(body);
                    double seconds = (t + index * 9) / 20.0;
                    if (rig.bones() != null)
                        return StagePose.of(body.mul(rig.bones().pose(seconds, 0, 0)[part]));
                    var now = new CompanionGait.Moment(seconds * .9, seconds * 2, .22f, 0, 0, 0);
                    Matrix4f trunk = CompanionGait.body(rig, body, now, 0, 0);
                    return StagePose.of(part < 0 ? trunk : CompanionGait.part(rig, trunk, part, now));
                }));
            }
            shade(broad * room);
        }

        private void crystals() {
            float size = spot.tall() * 1.02f;
            props.add(StageProp.of(
                    opens,
                    end + 1,
                    new StageProp.Model(PATH + "krysztaly"),
                    t -> StagePose.of(shown(t, size, .55f).translate(0, .5f - 1 / 16f, 0))));
            shade(size * .7f);
        }

        /** What stands on the podium darkens it a little. */
        private void shade(float broad) {
            float r = Math.min(spot.radius() * .85f, broad * .55f);
            props.add(StageProp.of(
                    opens + 8,
                    end + 1,
                    new StageProp.Model(PATH + "cien"),
                    t -> StagePose.of(new Vector3f(spot.top()).add(0, .03f, 0), r * soft((t - opens - 8) / 6f))));
        }

        // -------------------------------------------------------------------------------------- its name

        private void plate() {
            int at = opens + 9;
            float far = StageLayout.Spot.NEAR, near = far * .99f, x = spot.x(), y = spot.plate();
            if (alone) {
                float unit = .00140f, small = 1.25f * unit, under = y - .097f;
                String name = guest.name();
                // A long name gets a little smaller, so that it fits into a narrow window.
                int wide = StageText.width(StageText.LARGE, name);
                float fit = Math.min(1, 560f / Math.max(1, wide));
                write(at, x, y, StageText.words(StageText.LARGE, name, WHITE), 0, 0, far, unit * fit, LETTER_LARGE);
                String about = guest.about();
                int pixels = StageText.width(StageText.SMALL, about);
                write(
                        at + 3,
                        x,
                        under,
                        StageText.label(guest.rank(), pixels + 18),
                        0,
                        0,
                        far,
                        small,
                        StageText.LABEL_HEIGHT);
                write(
                        at + 3,
                        x,
                        under,
                        StageText.words(StageText.SMALL, about, colour),
                        0,
                        0,
                        near,
                        small,
                        LETTER_SMALL);
                return;
            }
            float unit = (layout.spots().size() > 4 ? .315f : .42f) / StageText.PLATE_WIDTH;
            write(at, x, y, StageText.plate(guest.rank()), 0, 0, far, unit, StageText.PLATE_HEIGHT);
            String name = guest.call();
            float fit = Math.min(1, 212f / Math.max(1, StageText.width(StageText.MIDDLE, name)));
            write(
                    at,
                    x,
                    y,
                    StageText.words(StageText.MIDDLE, name, WHITE),
                    0,
                    13 * unit,
                    near,
                    unit * fit,
                    LETTER_MIDDLE);
            write(
                    at,
                    x,
                    y,
                    StageText.words(StageText.SMALL, guest.title(), colour),
                    0,
                    -15 * unit,
                    near,
                    unit,
                    LETTER_SMALL);
            if (!guest.fresh()) return;
            String fresh = "NOWOŚĆ";
            float right = x + 82 * unit, over = y + 38 * unit, small = unit * .9f;
            int pixels = StageText.width(StageText.SMALL, fresh) + 8;
            write(at + 5, right, over, StageText.label(4, pixels), 0, 0, near * .995f, small, StageText.LABEL_HEIGHT);
            write(
                    at + 5,
                    right,
                    over,
                    StageText.words(StageText.SMALL, fresh, RANK[4]),
                    0,
                    0,
                    near * .99f,
                    small,
                    LETTER_SMALL);
        }

        /** Words that pop up from ({@code x}, {@code y}) of the picture to their place {@code dx}, {@code dy} beside it. */
        private void write(
                int from,
                float x,
                float y,
                StageProp.Words words,
                float dx,
                float dy,
                float far,
                float unit,
                int tall) {
            props.add(StageProp.of(from, end + 1, words, t -> {
                float in = Math.max(.02f, over((t - from) / 7f));
                return written(view, x + dx * in, y + dy * in, far, unit * in, tall);
            }));
        }
    }

    @FunctionalInterface
    private interface Grow {
        float at(int tick);
    }

    // ------------------------------------------------------------------------------------------ curves

    /** 0 until the last third before the burst, 1 at the burst. */
    private float tension(int t) {
        return t > burst ? 0 : soft((t - cracks[0]) / (float) (burst - cracks[0]));
    }

    /** One small jump and a smaller one after it, {@code since} ticks ago. */
    private static float bounce(int since) {
        if (since < 0 || since > 9) return 0;
        return since <= 6 ? (float) Math.sin(Math.PI * since / 6) : .3f * (float) Math.sin(Math.PI * (since - 6) / 3);
    }

    private static float soft(float p) {
        return RainbowTimeline.smooth(p);
    }

    private static float over(float p) {
        return Math.max(0, RainbowTimeline.over(p));
    }

    /** 0 to 1, fast at first. */
    private static float out(float p) {
        p = 1 - Math.clamp(p, 0, 1);
        return 1 - p * p * p;
    }

    /** Halfway between two colours. */
    static int mixed(int a, int b) {
        return (a >> 16 & 255) + (b >> 16 & 255) >> 1 << 16
                | (a >> 8 & 255) + (b >> 8 & 255) >> 1 << 8
                | (a & 255) + (b & 255) >> 1;
    }

    /** The colour as a light: as bright as it gets, and never a dull one. */
    static int bright(int colour) {
        float[] hsb = java.awt.Color.RGBtoHSB(colour >> 16 & 255, colour >> 8 & 255, colour & 255, null);
        return java.awt.Color.HSBtoRGB(hsb[0], hsb[1] < .12f ? hsb[1] : Math.clamp(hsb[1], .45f, .72f), 1) & 0xFFFFFF;
    }
}
