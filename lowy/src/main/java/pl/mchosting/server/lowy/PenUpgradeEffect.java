package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.joml.Matrix4f;

/**
 * A rainbow wave that runs from the gate through an upgraded pen. Every block that changes turns
 * over like a tile: the old one spins away while the new one spins in.
 *
 * <p>The pen is already rebuilt when this starts. The changed blocks are put back to their old
 * look and handed out again row by row; invisible barriers stand in for solid blocks that are in
 * the air, so the animals never fall or walk out.
 */
final class PenUpgradeEffect {
    private static final float QUARTER = (float) (Math.PI / 2);
    private static final int TURN_TICKS = 2 * (PenWave.FLIP_FRAMES - 1) - 1;
    /** The sparks and sounds are sent to players so near, in blocks. */
    private static final double SEEN_FROM = 96;
    /** A sound played this loud to the owner's body, where the camera started, is still heard at the camera. */
    private static final float ACROSS_THE_PEN = 8;

    /** The owner, and the camera that shows them the wave. */
    record Viewer(Player owner, Entity camera) {}

    /** One block of the pen, with the frame its turn starts. */
    private static final class Flip {
        private final Block block;
        private final BlockData before;
        private final BlockData after;
        private final int start;
        private final float turn;
        private BlockDisplay leaving;
        private BlockDisplay arriving;

        private Flip(Block block, BlockData before, BlockData after, int start, float turn) {
            this.block = block;
            this.before = before;
            this.after = after;
            this.start = start;
            this.turn = turn;
        }
    }

    private final BlockData barrier = Material.BARRIER.createBlockData();
    private final List<Flip> waiting = new ArrayList<>();
    private final List<Flip> turning = new ArrayList<>();
    private final World world;
    private final Plot plot;
    private final int offsetX;
    private final int gateZ;
    private final Particle trail;
    private final Location center;
    private final PenStyle style;
    private final int top;
    private final Viewer viewer;
    private List<Player> seers = List.of();
    private int frame;

    /**
     * @param blocks every block of the plot that the rebuild could have touched
     * @param before what those blocks were before the rebuild, in the same order
     * @param wait frames before the wave starts
     * @param viewer null when no camera shows the wave
     */
    PenUpgradeEffect(
            World world,
            Plot plot,
            int offsetX,
            int slots,
            List<Block> blocks,
            List<BlockData> before,
            int wait,
            Viewer viewer) {
        this.viewer = viewer;
        this.world = world;
        this.plot = plot;
        this.offsetX = offsetX;
        frame = -1 - wait;
        style = PenStyle.forSlots(slots);
        gateZ = plot.opensNorth() ? plot.penMinZ() : plot.penMaxZ();
        trail = switch (style) {
            case LAKA, LAS -> Particle.HAPPY_VILLAGER;
            case SAD -> Particle.CHERRY_LEAVES;
            case BURSZTYN -> Particle.WAX_ON;
            case MORZE -> Particle.GLOW;
            case LOD -> Particle.SNOWFLAKE;
            case OGIEN -> Particle.SMALL_FLAME;
            case KRYSZTAL -> Particle.END_ROD;
            case KOSMOS -> Particle.REVERSE_PORTAL;
            case AURORA -> Particle.TOTEM_OF_UNDYING;
        };
        int height = PenUpgrade.upperFloor(slots) ? Plot.UPPER_FLOOR : 0;
        center =
                new Location(world, plot.aisleX() + offsetX + 0.5, Layout.STAND_Y + height + 1.5, plot.middleZ() + 0.5);
        int highest = Layout.STAND_Y;
        for (int i = 0; i < blocks.size(); i++) {
            Block block = blocks.get(i);
            BlockData old = before.get(i);
            BlockData now = block.getBlockData();
            if (now.equals(old)) {
                continue;
            }
            int rows = block.getZ() - gateZ;
            int start = PenWave.start(rows, block.getY() - Layout.STAND_Y);
            waiting.add(new Flip(block, old, now, start, rows < 0 ? -QUARTER : QUARTER));
            if (!now.getMaterial().isAir()) {
                highest = Math.max(highest, block.getY());
            }
            // New solid blocks hold the animals from the first moment, before they can be seen.
            boolean inAir = old.getMaterial().isAir() && now.getMaterial().isSolid();
            block.setBlockData(inAir ? barrier : old, false);
        }
        top = highest;
        waiting.sort(Comparator.comparingInt(flip -> flip.start));
    }

    /** True in the moment the front of the wave is in this row of the map. */
    boolean runsUnder(int z) {
        return frame >= 0 && Math.abs(z - gateZ) == frame;
    }

    /** Called every two ticks. Return true when the owner can discard this animation. */
    boolean advance() {
        frame++;
        if (frame < 0) {
            return false;
        }
        seers = world.getPlayers().stream()
                .filter(player -> watches(player) || player.getLocation().distance(center) < SEEN_FROM)
                .toList();
        if (frame == 0) {
            sound("block.beacon.activate", 0.6f, 1.6f);
        }
        turning.removeIf(flip -> {
            if (frame == flip.start + 1) {
                turn(flip.leaving, flip.turn, 0.05f);
                turn(flip.arriving, 0, 1);
            }
            if (frame < PenWave.end(flip.start)) {
                return false;
            }
            land(flip);
            return true;
        });
        while (!waiting.isEmpty() && waiting.getFirst().start <= frame) {
            Flip flip = waiting.removeFirst();
            lift(flip);
            turning.add(flip);
        }
        if (waiting.isEmpty() && turning.isEmpty()) {
            finish();
            return true;
        }
        crest();
        return false;
    }

    /** True while this player looks at the wave through the camera. */
    private boolean watches(Player player) {
        return viewer != null
                && player.equals(viewer.owner())
                && Ears.of(player).equals(viewer.camera());
    }

    /** A sound from the middle of the pen. It would not carry as far as the camera, so that has it with it. */
    private void sound(String key, float volume, float pitch) {
        for (Player player : seers) {
            if (watches(player)) {
                player.playSound(viewer.camera(), key, volume, pitch);
            } else {
                player.playSound(center, key, volume, pitch);
            }
        }
    }

    /** The building says hello. For its owner that goes on after the camera brought them back. */
    private void greet() {
        for (Player player : seers) {
            if (watches(player)) {
                player.playSound(player, style.voice, ACROSS_THE_PEN, 1f);
            } else {
                player.playSound(center, style.voice, 0.8f, 1f);
            }
        }
    }

    /** Sparks for everyone near, also for a camera high over the pen. */
    private <T> void sparks(
            Particle particle, Location at, int count, double x, double y, double z, double speed, T data) {
        if (seers.isEmpty()) {
            return;
        }
        world.spawnParticle(particle, seers, null, at.getX(), at.getY(), at.getZ(), count, x, y, z, speed, data, true);
    }

    /** The building stands: sparks at its corners and over its top, and it says hello in its own voice. */
    private void finish() {
        double corners = Math.min(top, Layout.STAND_Y + Plot.UPPER_FLOOR + 5) + 1.0;
        for (int x : new int[] {plot.minX(), plot.maxX()}) {
            for (int z : new int[] {plot.penMinZ(), plot.penMaxZ()}) {
                Location corner = new Location(world, x + offsetX + 0.5, corners, z + 0.5);
                sparks(Particle.FIREWORK, corner, 14, 0.2, 0.4, 0.2, 0.08, null);
            }
        }
        Location above = center.clone();
        above.setY(top + 1.5);
        sparks(trail, above, 40, 4, 1, 4, 0.02, null);
        sound("block.amethyst_block.chime", 1.2f, 1.2f);
        sound("entity.player.levelup", 0.7f, 1.4f);
        greet();
    }

    /** The glowing front of the wave, on both sides of the gate, with a rising note. */
    private void crest() {
        int minZ = Math.min(plot.penMinZ(), plot.yardMinZ());
        int maxZ = Math.max(plot.penMaxZ(), plot.yardMaxZ());
        boolean inside = false;
        for (int z : new int[] {gateZ - frame, gateZ + frame}) {
            if (z < minZ || z > maxZ) {
                continue;
            }
            inside = true;
            for (int x = plot.minX(); x <= plot.maxX(); x++) {
                double across = (double) (x - plot.minX()) / Plot.WIDTH;
                Color colour = Color.fromRGB(PenWave.rainbow(across + frame / 12.0));
                Location at = new Location(world, x + offsetX + 0.5, Layout.STAND_Y + 1.3, z + 0.5);
                sparks(Particle.DUST, at, 2, 0.25, 0.3, 0.1, 0, new Particle.DustOptions(colour, 1.6f));
            }
        }
        if (inside) {
            float pitch = Math.min(2f, 0.6f + frame * 0.07f);
            sound("block.note_block.chime", 0.5f, pitch);
        }
    }

    /** Takes the real block away and shows it as two turning copies. */
    private void lift(Flip flip) {
        boolean solid =
                flip.before.getMaterial().isSolid() || flip.after.getMaterial().isSolid();
        flip.block.setBlockData(solid ? barrier : Material.AIR.createBlockData(), false);
        flip.leaving = copy(flip, flip.before, 0, 1);
        flip.arriving = copy(flip, flip.after, -flip.turn, 0.05f);
    }

    private BlockDisplay copy(Flip flip, BlockData data, float angle, float scale) {
        if (data.getMaterial().isAir()) {
            return null;
        }
        Location middle = flip.block.getLocation().add(0.5, 0.5, 0.5);
        return world.spawn(middle, BlockDisplay.class, display -> {
            display.setPersistent(false);
            display.addScoreboardTag(Pens.TAG);
            display.setBlock(data);
            display.setBrightness(new Display.Brightness(15, 15));
            display.setTransformationMatrix(pose(angle, scale));
        });
    }

    private static void turn(BlockDisplay display, float angle, float scale) {
        if (display != null) {
            display.setInterpolationDelay(0);
            display.setInterpolationDuration(TURN_TICKS);
            display.setTransformationMatrix(pose(angle, scale));
        }
    }

    /** The block turned around its middle, along the way the wave runs. */
    private static Matrix4f pose(float angle, float scale) {
        return new Matrix4f().rotateX(angle).scale(scale).translate(-0.5f, -0.5f, -0.5f);
    }

    private void land(Flip flip) {
        flip.block.setBlockData(flip.after, false);
        remove(flip);
        if (!flip.after.getMaterial().isAir()) {
            Location top = flip.block.getLocation().add(0.5, 1.1, 0.5);
            sparks(trail, top, 1, 0.2, 0.1, 0.2, 0, null);
        }
    }

    private static void remove(Flip flip) {
        for (Entity copy : new Entity[] {flip.leaving, flip.arriving}) {
            if (copy != null) {
                copy.remove();
            }
        }
        flip.leaving = null;
        flip.arriving = null;
    }

    /** Ends the wave at once: the pen stands finished and nothing of the animation stays. */
    void clear() {
        for (List<Flip> flips : List.of(turning, waiting)) {
            for (Flip flip : flips) {
                flip.block.setBlockData(flip.after, false);
                remove(flip);
            }
            flips.clear();
        }
    }
}
