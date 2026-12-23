package pl.mchosting.server.hub;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Everything that moves at the entrance of a game that is still being built: its name that keeps
 * breaking into signs, a hologram that closes the tunnel, warning tapes, the eye of the owl on the
 * crane and loose pixels of the plan. The blocks around it are {@link ForestGate}. Players pass
 * through all of it; {@link GateListener} is what keeps them out.
 */
final class SiteSigns {

    static final long STEP_TICKS = 3L;

    private static final TextColor NAME_LEFT = TextColor.color(0x8dff5a);
    private static final TextColor NAME_RIGHT = TextColor.color(0x35f0d0);
    private static final List<TextColor> BROKEN =
            List.of(TextColor.color(0xff2fd0), TextColor.color(0x29e7ff), TextColor.color(0xf4ff6b));
    private static final TextColor CYAN_GHOST = TextColor.color(0x00e5ff);
    private static final TextColor PINK_GHOST = TextColor.color(0xff1fa8);
    private static final TextColor CODE = TextColor.color(0xff4d6d);
    private static final TextColor WARNING = TextColor.color(0xfff0f3);
    private static final TextColor INK = TextColor.color(0x17130a);

    private static final int YELLOW_PLATE = 0xffffc400;
    private static final int CODE_ROWS = 13;
    private static final int CODE_COLUMNS = 26;
    private static final int PIXELS = 7;
    private static final float NAME_SCALE = 4f;

    /** The name on the board of the entrance, just in front of its wood. */
    private static final double NAME_UP = GateParts.onBoard(ForestGate.BOARD, NAME_SCALE) - 1;

    private static final double NAME_FRONT = 3.68;

    private final World world;
    private final RandomGenerator random = RandomGenerator.getDefault();
    private final List<Entrance> entrances = new ArrayList<>();
    private int step;

    SiteSigns(World world, List<HubPlan.Site> sites) {
        this.world = world;
        for (HubPlan.Site site : sites) {
            entrances.add(new Entrance(site));
        }
    }

    /** One step of every entrance; call from the main thread every {@link #STEP_TICKS} ticks. */
    void tick() {
        if (entrances.isEmpty() || world.getPlayers().isEmpty()) {
            return;
        }
        step++;
        for (Entrance entrance : entrances) {
            entrance.step(world);
        }
    }

    /** Takes everything down; the blocks stay. */
    void close() {
        entrances.forEach(Entrance::remove);
    }

    private final class Entrance {

        private final HubPlan.Site site;
        private final GlitchText name;
        private final GlitchText warning = new GlitchText("ZAKAZ WSTĘPU", random);
        private final List<Display> all = new ArrayList<>();
        private final List<BlockDisplay> pixels = new ArrayList<>();
        private final List<ForestGate.Cell> cells = ForestGate.pixels();
        /** The parts of the hanging eye, turning together around the chain. */
        private final List<BlockDisplay> eye = new ArrayList<>();

        private TextDisplay title;
        private TextDisplay cyanGhost;
        private TextDisplay pinkGhost;
        private TextDisplay plate;
        private TextDisplay code;
        private TextDisplay ban;

        Entrance(HubPlan.Site site) {
            this.site = site;
            String full = HubDestination.byGameId(site.gameId()).orElseThrow().displayName();
            this.name = new GlitchText(full.toUpperCase(java.util.Locale.forLanguageTag("pl")), random);
        }

        /** A place seen by a visitor: blocks to their right, up from the floor and towards them. */
        private Location at(World world, double right, double up, double front) {
            double angle = Math.toRadians(site.yaw());
            double fx = -Math.sin(angle);
            double fz = Math.cos(angle);
            return new Location(
                    world,
                    site.x() + fx * front + fz * right,
                    site.y() + up,
                    site.z() + fz * front - fx * right,
                    site.yaw(),
                    0);
        }

        void step(World world) {
            if (!world.isChunkLoaded((int) Math.floor(site.x()) >> 4, (int) Math.floor(site.z()) >> 4)) {
                return; // Nobody near; spawning would load the chunk again and again.
            }
            if (all.isEmpty() || !all.stream().allMatch(Display::isValid)) {
                remove();
                spawn(world);
            }
            name.step();
            drawName();
            if (step % 2 == 0) {
                warning.step();
                ban.text(letters(warning, WARNING, WARNING));
                code.text(Component.text(code(), CODE));
            }
            if (step % 7 == 0) {
                boolean bright = step / 7 % 2 == 0;
                plate.text(plate(bright ? INK : TextColor.color(0xc01818)));
            }
            if (step % 3 == 0) {
                movePixel(world);
            }
            if (step % 13 == 0) {
                turnEye();
            }
            if (random.nextInt(14) == 0) {
                // Somebody is welding on the walkway.
                Location sparks = at(world, 1.5 + random.nextInt(5), 12 + random.nextInt(5), .6);
                world.spawnParticle(Particle.ELECTRIC_SPARK, sparks, 14, .15, .15, .15, .25);
            }
        }

        private void drawName() {
            title.text(letters(name, NAME_LEFT, NAME_RIGHT));
            // The two coloured shadows slip aside for a moment, like on a broken screen.
            boolean torn = random.nextInt(6) == 0;
            float reach = torn ? .22f : .07f;
            Component plain = plain(name);
            cyanGhost.text(plain.color(CYAN_GHOST));
            pinkGhost.text(plain.color(PINK_GHOST));
            shift(cyanGhost, -reach, torn ? .06f : .02f, -.05f);
            shift(pinkGhost, reach, torn ? -.06f : -.02f, -.1f);
        }

        private void shift(TextDisplay display, float x, float y, float z) {
            Transformation now = display.getTransformation();
            display.setTransformation(new Transformation(
                    new Vector3f(x, y, z), now.getLeftRotation(), now.getScale(), now.getRightRotation()));
        }

        private Component letters(GlitchText text, TextColor left, TextColor right) {
            TextComponent.Builder out = Component.text().decorate(TextDecoration.BOLD);
            for (int i = 0; i < text.length(); i++) {
                Component letter = Component.text(text.at(i));
                out.append(
                        switch (text.look(i)) {
                            case CLEAR -> letter.color(TextColor.lerp(i / (float) (text.length() - 1), left, right));
                            case SIGN -> letter.color(BROKEN.get(random.nextInt(BROKEN.size())));
                            case SCRAMBLED ->
                                letter.color(BROKEN.get(i % BROKEN.size())).decorate(TextDecoration.OBFUSCATED);
                        });
            }
            return out.build();
        }

        private Component plain(GlitchText text) {
            StringBuilder out = new StringBuilder();
            for (int i = 0; i < text.length(); i++) {
                out.append(text.at(i));
            }
            return Component.text(out.toString()).decorate(TextDecoration.BOLD);
        }

        /** The running code of the hologram, with a gap for the words in front of it. */
        private String code() {
            StringBuilder out = new StringBuilder();
            for (int row = 0; row < CODE_ROWS; row++) {
                if (row > 0) {
                    out.append('\n');
                }
                for (int column = 0; column < CODE_COLUMNS; column++) {
                    out.append(GlitchText.SIGNS.charAt(random.nextInt(GlitchText.SIGNS.length())));
                }
            }
            return out.toString();
        }

        private Component plate(TextColor signs) {
            return Component.text()
                    .decorate(TextDecoration.BOLD)
                    .append(Component.text("⚠", signs))
                    .append(Component.text(" W BUDOWIE ", INK))
                    .append(Component.text("⚠", signs))
                    .build();
        }

        private void movePixel(World world) {
            BlockDisplay pixel = pixels.get(random.nextInt(pixels.size()));
            ForestGate.Cell cell = cells.get(random.nextInt(cells.size()));
            pixel.teleport(at(world, cell.u(), cell.h() - 1, -cell.d()));
            float size = .25f + random.nextInt(3) * .2f;
            pixel.setTransformation(boxed(0, .5f, 0, size, size, size));
        }

        /** Turns the eye slowly to a new side, never far from looking at the plaza. */
        private void turnEye() {
            float yaw = site.yaw() + (step / 13 % 2 == 0 ? 1 : -1) * (12 + random.nextInt(14));
            for (BlockDisplay part : eye) {
                part.setTeleportDuration((int) (13 * STEP_TICKS));
                part.setRotation(yaw, 0);
            }
        }

        void remove() {
            all.forEach(Display::remove);
            all.clear();
            pixels.clear();
            eye.clear();
        }

        private void spawn(World world) {
            title = text(at(world, 0, NAME_UP, NAME_FRONT), NAME_SCALE, 0);
            cyanGhost = text(at(world, 0, NAME_UP, NAME_FRONT), NAME_SCALE, 0);
            // The farthest of the three carries the dark plate, or it would hide the others.
            pinkGhost = text(at(world, 0, NAME_UP, NAME_FRONT), NAME_SCALE, 0x80060a14);
            for (TextDisplay ghost : List.of(cyanGhost, pinkGhost)) {
                ghost.setShadowed(false);
                ghost.setTextOpacity((byte) 150);
            }
            plate = text(at(world, 0, 5.6, 3.1), 2f, YELLOW_PLATE);
            plate.setShadowed(false);
            plate.text(plate(INK));

            code = text(at(world, 0, .05, -1.5), 1.75f, 0x66300014);
            code.setShadowed(false);
            code.setTextOpacity((byte) 130);
            ban = text(at(world, 0, 2.35, -1.4), 2.6f, 0xb0200010);

            tape(at(world, 0, .75, -.4), 5);
            tape(at(world, 0, 3.6, -.35), -7);

            hangEye(at(world, ForestGate.HOOK.u(), ForestGate.HOOK.h() - 1, -ForestGate.HOOK.d()));
            for (int i = 0; i < PIXELS; i++) {
                Material glass = i % 3 == 0 ? Material.MAGENTA_CONCRETE : Material.LIGHT_BLUE_CONCRETE;
                BlockDisplay pixel = block(at(world, 0, 0, 0), glass);
                pixels.add(pixel);
                movePixel(world);
            }
        }

        /** Yellow tape with black writing across the tunnel, tilted by {@code degrees}. */
        private void tape(Location at, float degrees) {
            TextDisplay tape = text(at, 1.5f, YELLOW_PLATE);
            tape.setShadowed(false);
            tape.text(Component.text("/// TEREN BUDOWY /// TEREN BUDOWY ///", INK, TextDecoration.BOLD));
            Transformation flat = tape.getTransformation();
            tape.setTransformation(new Transformation(
                    flat.getTranslation(),
                    new Quaternionf().rotateZ((float) Math.toRadians(degrees)),
                    flat.getScale(),
                    flat.getRightRotation()));
        }

        /** The missing eye of the owl, as big as the one that is in its place, hanging from {@code hook}. */
        private void hangEye(Location hook) {
            eye.add(boxAt(hook, Material.OCHRE_FROGLIGHT, 0, -2.5f, 0, 5, 3, 1.4f));
            eye.add(boxAt(hook, Material.OCHRE_FROGLIGHT, 0, -2.5f, 0, 3, 5, 1.39f));
            eye.add(boxAt(hook, Material.BLACK_CONCRETE, 0, -2.5f, .8f, 1, 2, .4f));
        }

        private BlockDisplay boxAt(
                Location at, Material material, float x, float y, float z, float width, float height, float depth) {
            BlockDisplay display = block(at, material);
            display.setTransformation(boxed(x, y, z, width, height, depth));
            return display;
        }

        private TextDisplay text(Location at, float scale, int background) {
            return add(at.getWorld().spawn(at, TextDisplay.class, display -> {
                prepare(display);
                display.setLineWidth(1000);
                display.setAlignment(TextDisplay.TextAlignment.CENTER);
                display.setShadowed(true);
                display.setDefaultBackground(false);
                display.setBackgroundColor(Color.fromARGB(background));
                Transformation base = display.getTransformation();
                display.setTransformation(new Transformation(
                        base.getTranslation(), base.getLeftRotation(), new Vector3f(scale), base.getRightRotation()));
            }));
        }

        private BlockDisplay block(Location at, Material material) {
            return add(at.getWorld().spawn(at, BlockDisplay.class, display -> {
                prepare(display);
                display.setBlock(material.createBlockData());
            }));
        }

        /** Not saved with the world: they are put up again by the plugin, and gone once the game opens. */
        private void prepare(Display display) {
            display.setPersistent(false);
            display.setBillboard(Display.Billboard.FIXED);
            display.setBrightness(new Display.Brightness(15, 15));
            display.setViewRange(3);
        }

        private <T extends Display> T add(T display) {
            all.add(display);
            return display;
        }
    }

    /** A block stretched to a box around ({@code x}, {@code y}, {@code z}). */
    private static Transformation boxed(float x, float y, float z, float width, float height, float depth) {
        return new Transformation(
                new Vector3f(x - width / 2, y - height / 2, z - depth / 2),
                new Quaternionf(),
                new Vector3f(width, height, depth),
                new Quaternionf());
    }
}
