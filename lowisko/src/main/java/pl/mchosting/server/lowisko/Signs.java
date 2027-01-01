package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.joml.Matrix4f;

/**
 * What makes the sellers easy to find: a big round sign with a picture floats over every counter, high enough to be seen over the roofs,
 * and on the market of a settlement, where they stand to both sides, a post with arrows shows the way. The models are made in
 * {@code resourcepack/lowisko_signs.py}.
 */
final class Signs implements Part {

    /**
     * What floats over somebody.
     *
     * @param model its picture
     * @param words what one gets there
     */
    record Look(String model, String words) {}

    /** A board on the post: whom it points at, and how high it is nailed. */
    record Arrow(Isle.Role role, double high) {}

    /** Ticks between two looks at who can see something. */
    private static final int LOOK = 20;

    /** Ticks a sign takes to float up or down. */
    private static final int FLOATS = 40;

    /** How many of the 24 pixels of a sign are a block, and how wide it is then. */
    private static final float SIZE = 1.8f;

    static final double WIDE = 1.5 * SIZE;

    /** From the lowest line of the words to the middle of the sign, and to its upper edge. */
    private static final double MIDDLE = 0.95 + WIDE / 2;

    static final double HIGH = 0.95 + WIDE + 0.2;

    /** From there to the middle of the big arrow, which bobs up and down and is bigger from far away. */
    private static final double POINTS = 1.7;

    /** It begins so high over the feet where there is no roof: over the name. Higher than the other it never hangs. */
    static final double LOW = 4;

    static final double TOP = 24;

    /** Free room between it and a roof, and the steps in which that is looked for. */
    private static final double FREE = 0.4;

    private static final double STEP = 0.5;

    /** How big the words are, how high their line is. */
    private static final int WORDS_WIDE = 3;

    private static final double LINE = 0.95;

    private static final double SIGHT = 116;

    /** The post before the fountain, between the two portals, counted from the middle of a settlement. */
    static final double POST_X = 0.5;

    static final double POST_Z = -30.5;

    /** How big it and its boards are, and the words on them. */
    private static final float POST = 1.4f;

    private static final float BOARD = 1.2f;

    private static final float WORDS = 2.1f;

    private static final double POST_SIGHT = 64;

    /** From the post to the middle of a board, and how far that stands out before it. */
    private static final double OUT = 1.2;

    private static final double BEFORE = 0.28;

    /** From the middle of a board to the words on it, a little more than half of its thickness. */
    private static final double PAINT = 0.085;

    /** The boards, those to one side after those to the other. */
    static final List<Arrow> ARROWS = List.of(
            new Arrow(Isle.Role.RYBAK, 3.25),
            new Arrow(Isle.Role.WEDKARZ, 2.5),
            new Arrow(Isle.Role.SZKUTNIK, 3.25),
            new Arrow(Isle.Role.KRONIKARZ, 2.5),
            new Arrow(Isle.Role.KARCZMARZ, 1.75));

    private final LowiskoPlugin game;

    /** What floats over whom. */
    private final Map<Isle.Stand, List<Display>> floating = new HashMap<>();

    /** The posts by the number of the settlement. */
    private final Map<Integer, List<Display>> posts = new HashMap<>();

    private World world;
    private int now;

    Signs(LowiskoPlugin game) {
        this.game = game;
    }

    static Look look(Isle.Role role) {
        return switch (role) {
            case RYBAK -> new Look("szyld_ryby", "Sprzedaj ryby");
            case WEDKARZ -> new Look("szyld_wedki", "Wędki");
            case SZKUTNIK -> new Look("szyld_lodki", "Łódki");
            case KRONIKARZ -> new Look("szyld_album", "Album");
            case PIRAT -> new Look("szyld_skarby", "Mapy skarbów");
            case GOSPODARZ -> new Look("szyld_domy", "Domy");
            case KARCZMARZ -> new Look("szyld_tawerna", "Tawerna");
            case BOSMAN -> new Look("szyld_zaloga", "Załogi");
        };
    }

    @Override
    public void open(World opened) {
        world = opened;
    }

    /**
     * Where the words under a sign begin, over the feet of the seller: in the first free room over the name. That is over a roof, but
     * under the rocks where somebody stands in a cave.
     */
    static double over(Isle.Stand stand, Nameplate.Solid solid) {
        double up = ahead(stand) > 0 ? Booth.over(stand.role()) : LOW;
        while (up < TOP && !free(stand, up, solid)) {
            up += STEP;
        }
        return up;
    }

    /** Over the stalls of the port it hangs at their front edge, so that the roof does not hide it from whoever comes near. */
    private static double ahead(Isle.Stand stand) {
        return stand.island() == Island.PORT && !Lagoon.here(stand.x()) ? Booth.FRONT + 1.5 : 0;
    }

    /** Where the big arrow hangs that leads to somebody: over the stall and the sign, so that it covers neither. */
    static Location above(LowiskoPlugin game, Isle.Stand stand) {
        double up = over(stand, game.market()::solid) + HIGH + POINTS;
        return new Location(game.getServer().getWorld(Sea.WORLD), x(stand), stand.y() + up, z(stand));
    }

    static double x(Isle.Stand stand) {
        return stand.x() - Math.sin(Math.toRadians(stand.yaw())) * ahead(stand);
    }

    static double z(Isle.Stand stand) {
        return stand.z() + Math.cos(Math.toRadians(stand.yaw())) * ahead(stand);
    }

    /** Blocks across the words below the picture. */
    static double wide(Isle.Stand stand) {
        return WORDS_WIDE * Market.wide("<b>" + look(stand.role()).words);
    }

    private static boolean free(Isle.Stand stand, double low, Nameplate.Solid solid) {
        for (double up = low - FREE; up < low + HIGH + FREE; up += STEP) {
            // The words are wider than the picture, and turn to whoever looks at them.
            double half = Math.max(WIDE, up < low + LINE ? wide(stand) : 0) / 2 + FREE;
            int steps = (int) Math.ceil(half / STEP);
            for (int dx = -steps; dx <= steps; dx++) {
                for (int dz = -steps; dz <= steps; dz++) {
                    double x = half * dx / steps;
                    double z = half * dz / steps;
                    boolean board = Math.max(Math.abs(x), Math.abs(z)) <= WIDE / 2 + FREE;
                    if ((board || Math.hypot(x, z) <= half) && solid.at(x(stand) + x, stand.y() + up, z(stand) + z)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    // ---------------------------------------------------------------- who sees what

    @Override
    public void tick() {
        now++;
        if (world == null) {
            return;
        }
        if (now % LOOK == 0) {
            signs();
            posts();
        }
        if (now % FLOATS == 0) {
            boolean up = now / FLOATS % 2 == 0;
            floating.values().stream().map(List::getFirst).forEach(sign -> {
                sign.setInterpolationDelay(0);
                sign.setInterpolationDuration(FLOATS);
                sign.setTransformationMatrix(board(up));
            });
        }
    }

    private static Matrix4f board(boolean up) {
        return new Matrix4f().translate(0, up ? 0.14f : 0, 0).scale(SIZE);
    }

    private void signs() {
        List<Isle.Stand> seen = new ArrayList<>();
        for (Player player : world.getPlayers()) {
            double x = player.getX();
            List<Isle.Stand> stands = Lagoon.here(x) ? Lagoon.stands(Lagoon.number(x)) : Market.islanders();
            for (Isle.Stand stand : stands) {
                if (!seen.contains(stand)
                        && Math.hypot(stand.x() - x, stand.z() - player.getZ()) < SIGHT
                        && loaded(stand.x(), stand.z())) {
                    seen.add(stand);
                }
            }
        }
        floating.entrySet().removeIf(entry -> gone(entry.getValue(), seen.contains(entry.getKey())));
        seen.forEach(stand -> floating.computeIfAbsent(stand, this::hang));
    }

    private void posts() {
        List<Integer> seen = new ArrayList<>();
        for (Player player : world.getPlayers()) {
            if (Lagoon.here(player.getX())) {
                int settlement = Lagoon.number(player.getX());
                double x = Lagoon.middle(settlement) + POST_X;
                if (!seen.contains(settlement)
                        && Math.hypot(x - player.getX(), POST_Z - player.getZ()) < POST_SIGHT
                        && loaded(x, POST_Z)) {
                    seen.add(settlement);
                }
            }
        }
        posts.entrySet().removeIf(entry -> gone(entry.getValue(), seen.contains(entry.getKey())));
        seen.forEach(settlement -> posts.computeIfAbsent(settlement, this::raise));
    }

    /** Whether some things are to go, or have gone already; they are all taken away then. */
    private static boolean gone(List<Display> things, boolean seen) {
        // Not isValid: that is false for a while although everything is there.
        boolean gone = !seen || things.stream().anyMatch(Entity::isDead);
        if (gone) {
            things.forEach(Entity::remove);
        }
        return gone;
    }

    private boolean loaded(double x, double z) {
        return world.isChunkLoaded((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4);
    }

    // ---------------------------------------------------------------- over the sellers

    /** The first one is the sign itself. */
    private List<Display> hang(Isle.Stand stand) {
        Look look = look(stand.role());
        double y = stand.y() + over(stand, game.market()::solid);
        ItemDisplay sign =
                world.spawn(new Location(world, x(stand), y + MIDDLE, z(stand)), ItemDisplay.class, board -> {
                    board.setPersistent(false);
                    board.setItemStack(Vessel.item(game, look.model));
                    board.setBillboard(Display.Billboard.VERTICAL);
                    board.setBrightness(new Display.Brightness(15, 15));
                    board.setViewRange(2);
                    board.setDisplayWidth(4);
                    board.setDisplayHeight(4);
                    board.setTransformationMatrix(board(false));
                });
        TextDisplay words = world.spawn(new Location(world, x(stand), y, z(stand)), TextDisplay.class, label -> {
            label.setPersistent(false);
            label.text(Texts.text("<#fff3c4><b>" + look.words));
            label.setBillboard(Display.Billboard.VERTICAL);
            label.setBrightness(new Display.Brightness(15, 15));
            label.setBackgroundColor(Color.fromARGB(140, 7, 20, 34));
            label.setViewRange(1.6f);
            label.setTransformationMatrix(new Matrix4f().scale(WORDS_WIDE));
        });
        return List.of(sign, words);
    }

    // ---------------------------------------------------------------- on the market

    private List<Display> raise(int settlement) {
        double floor = Harbour.DECK + 1;
        double x = Lagoon.middle(settlement) + POST_X;
        List<Display> things = new ArrayList<>();
        things.add(thing(
                new Location(world, x, floor + POST * 1.5, POST_Z), "drogowskaz_slup", new Matrix4f().scale(POST)));
        for (Arrow arrow : ARROWS) {
            double turn = turn(arrow);
            Location at = new Location(
                    world, x + Math.cos(turn) * OUT, floor + arrow.high, POST_Z - Math.sin(turn) * OUT + BEFORE);
            things.add(thing(
                    at, "drogowskaz_deska", new Matrix4f().rotateY((float) turn).scale(BOARD)));
            for (int side = 0; side < 2; side++) {
                Matrix4f words = new Matrix4f()
                        .rotateY((float) (turn + side * Math.PI))
                        .translate(side == 0 ? -0.1f : 0.1f, -WORDS * 0.125f, (float) PAINT)
                        .scale(WORDS);
                things.add(world.spawn(at, TextDisplay.class, label -> {
                    label.setPersistent(false);
                    label.text(Texts.text("<#fff3c4>" + Signs.word(arrow.role)));
                    label.setBrightness(new Display.Brightness(15, 15));
                    label.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
                    label.setShadowed(true);
                    label.setTransformationMatrix(words);
                }));
            }
        }
        return things;
    }

    /** What is written on an arrow. */
    static String word(Isle.Role role) {
        return role == Isle.Role.RYBAK ? "Rybak" : look(role).words;
    }

    /** How a board is turned that looks east by itself, so that it points at somebody. */
    static double turn(Arrow arrow) {
        Square.Seller to = Square.SELLERS.stream()
                .filter(seller -> seller.role() == arrow.role)
                .findFirst()
                .orElseThrow();
        return Math.atan2(POST_Z - to.z(), to.x() - POST_X);
    }

    private ItemDisplay thing(Location at, String model, Matrix4f shape) {
        return world.spawn(at, ItemDisplay.class, thing -> {
            thing.setPersistent(false);
            thing.setItemStack(Vessel.item(game, model));
            thing.setBrightness(new Display.Brightness(13, 15));
            thing.setViewRange(1.2f);
            thing.setDisplayWidth(4);
            thing.setDisplayHeight(4);
            thing.setTransformationMatrix(shape);
        });
    }

    @Override
    public void close() {
        floating.values().forEach(things -> things.forEach(Entity::remove));
        posts.values().forEach(things -> things.forEach(Entity::remove));
        floating.clear();
        posts.clear();
    }
}
