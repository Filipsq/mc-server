package pl.mchosting.server.lowisko;

import java.util.List;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * A caught fish jumps out of the water, turns in front of the angler for a few seconds with its card beside it and
 * disappears. Everyone sees the fish, only the angler the card. Until this moment it was nothing but a {@link Shade}.
 */
final class FishShow {

    /** Ticks until a fish has jumped to its place; a very rare one flies higher and needs longer. */
    private static final int JUMP = 16;

    private static final int LONGER = 6;

    /** How high the jump goes above the straight way, and how much more for every step of {@link Fanfare}. */
    private static final double HIGH = 1.6;

    private static final double HIGHER = 0.45;

    /** Blocks between a fish that flies to the double and the eyes, that go around them below it meanwhile. */
    private static final double OVERHEAD = 1.5;

    /** How far below the water it begins, so that it breaks through the top, and how steeply it looks up then, in radians. */
    private static final double BELOW = 0.35;

    private static final double STEEP = 1.15;

    /** How far a ray is tilted, in radians: one sees it best from above. */
    static final float FLAT = 0.75f;

    private static final int SHOWN = 80;
    private static final int LEAVE = 8;

    /** How big the letters of the card are, and how many blocks one pixel of the font is then wide. */
    private static final float LETTERS = 0.72f;

    private static final double PIXEL = LETTERS / 40;

    /** From more blocks away than this the letters are larger, or nobody could read them. */
    private static final double READ = 3.2;

    private static final double LARGEST = 2.4;

    /** Blocks from the eyes to the place where the fish turns; a large one is farther away, or its card would not be seen. */
    private static final double AWAY = 3.4;

    /** How much an eye sees to each side at one block, with a little left at the edge. */
    private static final double WIDE = 1.18;

    /** Blocks from the end of the fish to the edge of its card. */
    private static final double GAP = 0.3;

    /** So many blocks above the middle of the picture nothing is in the way of the card any more. */
    private static final double OVER = 0.08;

    /** The model is moved this often; the player's game draws everything between. */
    private static final int BEAT = 2;

    /** Drops of water when it breaks through the top, and as many more for every block of its half. */
    private static final int DROPS = 50;

    /** Ticks from one line of the price to the next. */
    private static final int COUNT = 5;

    private final Plugin plugin;
    private final Player player;
    private final Fish fish;
    private final Location from;
    private final Location stage;
    private final FishCard words;
    private final float size;

    /** How many times larger it leaves the water: as large as its shadow was. */
    private final double leaps;

    private final double below;
    private final int jump;
    private int end;
    private final double high;
    private final Fanfare fanfare;

    /** On which side of the fish the angler sees the card: 1 on the right, -1 on the left. */
    private final int side;

    private final ItemDisplay body;
    private final ItemDisplay tail;

    /** The middle of the card is as high as the eyes, or its lower edge if there is a map below it. */
    private final double level;

    private final boolean own;
    private final double heavy;

    /** How many times larger than usual the card is. */
    private final double large;

    private TextDisplay card;
    private int counted;
    private int ticks;

    /** @param eyes from where the angler will look at it */
    FishShow(Plugin plugin, Player player, Location eyes, Fish fish, Location from, FishCard words) {
        // The card on the left: on the right is the board with the shells, and the game draws it over everything.
        this(
                plugin,
                player,
                new Trophy(eyes, eyes.clone().add(flat(eyes).multiply(away(fish, words))), -1, SHOWN, true, 0),
                fish,
                from,
                words);
    }

    /**
     * Where the fish is shown.
     *
     * @param side of the fish on which the angler sees its card: 1 on the right, -1 on the left
     * @param shown ticks that it stays there
     * @param own the angler looks with their own eyes, and the map in their left hand covers the lower half of what they see;
     *     otherwise their double holds the fish ({@link Cheer})
     * @param heavy how heavy it is for the double, 0 to 1
     */
    record Trophy(Location eyes, Location stage, int side, int shown, boolean own, double heavy) {}

    FishShow(Plugin plugin, Player player, Trophy place, Fish fish, Location from, FishCard words) {
        this.plugin = plugin;
        this.player = player;
        this.fish = fish;
        this.words = words;
        this.size = (float) fish.size();
        this.leaps = Shade.size(fish) / size;
        this.below = BELOW + FishSize.of(fish.species().id()).up() * Shade.size(fish);
        this.from = from.clone();
        Location eyes = place.eyes;
        this.side = place.side;
        this.level = eyes.getY();
        this.own = place.own;
        this.heavy = place.heavy;
        this.large = large(place, fish, words);
        this.stage = place.stage.clone();
        // Both look the way the angler looks; the turning is part of the transformation.
        stage.setYaw(eyes.getYaw());
        stage.setPitch(0);
        this.from.setYaw(eyes.getYaw());
        this.from.setPitch(0);
        Rarity rarity = fish.species().rarity;
        int above = Fanfare.worth(rarity) ? rarity.ordinal() - Rarity.EPICKA.ordinal() + 1 : 0;
        this.jump = JUMP + LONGER * above;
        this.end = jump + place.shown;
        // From a high deck it would fly right past the eyes and hide the double, so it goes over them and comes down
        // then.
        double over = eyes.getY() + OVERHEAD + FishSize.of(fish.species().id()).up() * size;
        this.high = Math.max(HIGH + HIGHER * above, own ? 0 : over - (from.getY() + stage.getY()) / 2);
        this.fanfare = above == 0
                ? null
                : new Fanfare(
                        plugin,
                        player,
                        rarity,
                        this.from,
                        stage,
                        eyes,
                        jump,
                        end,
                        plugin.getServer().isResourcePackRequired());
        this.body = part("cialo");
        this.tail = part("ogon");
    }

    /** The card is as easy to read from far away as from near, if there is so much room beside the fish. */
    private static double large(Trophy place, Fish fish, FishCard words) {
        Vector way = place.stage.toVector().subtract(place.eyes.toVector());
        Vector ahead = flat(place.eyes);
        double far = way.dot(ahead);
        double aside = way.dot(new Vector(-ahead.getZ(), 0, ahead.getX())) * place.side;
        double room = far * WIDE - aside - half(fish) - GAP;
        return Math.clamp(Math.min(far / READ, room / wide(words)), 1, LARGEST);
    }

    /** Blocks from the middle of the fish to its end. */
    private static double half(Fish fish) {
        return FishSize.of(fish.species().id()).ahead() * fish.size();
    }

    /** How wide a card is, in blocks. */
    static double wide(FishCard words) {
        return words.width() * PIXEL;
    }

    /** So far away the angler sees the whole fish and its card. */
    private static double away(Fish fish, FishCard words) {
        return Math.max(AWAY, (half(fish) + GAP + wide(words)) / WIDE);
    }

    private static Vector flat(Location eye) {
        double yaw = Math.toRadians(eye.getYaw());
        return new Vector(-Math.sin(yaw), 0, Math.cos(yaw));
    }

    private ItemDisplay part(String name) {
        ItemStack item = new ItemStack(Material.COD);
        if (plugin.getServer().isResourcePackRequired()) {
            item.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", fish.model(name))));
        }
        return from.getWorld().spawn(from, ItemDisplay.class, display -> {
            display.setPersistent(false);
            display.setItemStack(item);
            display.setBrightness(new Display.Brightness(15, 15));
            display.setTeleportDuration(BEAT);
            display.setInterpolationDuration(BEAT);
            display.setTransformationMatrix(new Matrix4f().scale(0.05f));
        });
    }

    /** The tick in which the fish is at its place. */
    int arrives() {
        return jump;
    }

    /** The fish goes away now. */
    void leaves() {
        if (ticks < end) {
            end = ticks;
            if (card != null) {
                card.remove();
            }
        }
    }

    /** False when the show is over and everything is gone. */
    boolean tick() {
        if (ticks > end + LEAVE || !player.isOnline() || player.getWorld() != stage.getWorld()) {
            remove();
            return false;
        }
        if (ticks % BEAT == 0) {
            move();
        }
        if (ticks < jump) {
            water();
        }
        if (fanfare != null) {
            fanfare.tick(ticks);
        }
        if (ticks == jump) {
            showCard();
            if (fish.mutation().isPresent()) {
                Sounds.glitters(player);
            }
        }
        if (ticks == end && card != null) {
            card.remove();
        }
        if (ticks >= jump && ticks < end) {
            count();
            sparkle();
        }
        ticks++;
        return true;
    }

    private void move() {
        // One beat ahead: the game needs that long to get there.
        int now = ticks + BEAT;
        double way = Math.min(1, now / (double) jump);
        // A very rare fish first rises in its light and comes to the angler then, so that nobody loses sight of it.
        double eased = fanfare == null ? 1 - (1 - way) * (1 - way) : way * way * (3 - 2 * way);
        Location at = from.clone();
        at.add(stage.clone().subtract(from).toVector().multiply(eased));
        at.add(0, Math.sin(Math.PI * way) * high + (way < 1 ? 0 : floats(now - jump)), 0);
        at.subtract(0, below * (1 - way) * (1 - way), 0);
        body.teleport(at);
        tail.teleport(at);
        float grown = (float) (leaps + (1 - leaps) * way);
        if (now > end) {
            grown = Math.max(0.02f, 1 - (now - end) / (float) LEAVE);
        }
        // Seen from the side, with its nose to the card, it slowly swings to both sides; in the air it turns over once.
        double swings = own ? Math.sin(now * 0.05) * 0.55 : struggles(now - jump);
        float turn = (float) (-side * (Math.PI / 2 + swings) + (1 - way) * Math.PI * 2);
        float nose = (float) (STEEP * Math.cos(Math.PI / 2 * Math.min(1, way * 1.3)));
        Matrix4f pose = seen(turn).rotateX(-nose).scale(size * grown);
        if (!own) {
            // Held at its tail it swings around the hand and not around its middle.
            FishSize model = FishSize.of(fish.species().id());
            Vector3f grip = new Vector3f(0, (float) model.under(), (float) -model.back());
            Vector3f hand = seen((float) (-side * Math.PI / 2)).scale(size).transformPosition(new Vector3f(grip));
            pose.translateLocal(hand.sub(pose.transformPosition(grip)).mul((float) Math.pow(way, 4)));
        }
        body.setInterpolationDelay(0);
        body.setTransformationMatrix(pose);
        // The game turns item models around, so what is behind the middle in the file is in front of it here.
        float joint = -fish.species().tail / 16f;
        float wag = fish.species().spins()
                ? now * 0.3f
                : (float) Math.sin(now * (way < 1 ? 0.9 : 0.45)) * (own || way < 1 ? 0.4f : 0.12f);
        tail.setInterpolationDelay(0);
        tail.setTransformationMatrix(
                new Matrix4f(pose).translate(0, 0, joint).rotateY(wag).translate(0, 0, -joint));
    }

    /** It is turned around and tilted, so that the angler sees its back. */
    private Matrix4f seen(float turn) {
        return new Matrix4f().rotateX(fish.species().flat ? -FLAT : -0.12f).rotateY(turn);
    }

    /** How far a fish that is held by its tail turns its nose to the eyes, in radians: first it struggles, then it gives in. */
    private static double struggles(int since) {
        return -0.06
                + 0.2 * Math.sin(since * 0.05)
                + (since < 0 ? 0 : 0.2 * Math.sin(since * 0.9) * Math.exp(-since / 14.0));
    }

    /** Blocks that it is higher than its place: it hangs in the air, or goes up and down with the hand that holds it. */
    private double floats(int since) {
        return own ? Math.sin(since * 0.12) * 0.05 : Cheer.lifts(heavy, since);
    }

    /** It breaks through the top of the water, and on its way some of that still runs down from it. */
    private void water() {
        double wide = half(fish);
        if (ticks == 0) {
            int drops = (int) Math.min(DROPS * 4, DROPS * (1 + wide));
            from.getWorld().spawnParticle(Particle.SPLASH, from, drops, 0.2 + wide * 0.4, 0.12, 0.2 + wide * 0.4, 0.2);
            from.getWorld()
                    .spawnParticle(Particle.FISHING, from, drops / 2, 0.15 + wide * 0.2, 0, 0.15 + wide * 0.2, 0.09);
            from.getWorld()
                    .spawnParticle(
                            Particle.BUBBLE_POP, from, drops / 3, 0.2 + wide * 0.4, 0.03, 0.2 + wide * 0.4, 0.02);
        } else if (ticks % BEAT == 0) {
            from.getWorld()
                    .spawnParticle(Particle.FALLING_WATER, body.getLocation(), 5, wide * 0.5, 0.12, wide * 0.5, 0);
        }
    }

    private void showCard() {
        Vector ahead = flat(stage);
        double beside = half(fish) + GAP + wide(words) * large / 2;
        Location at = stage.clone().add(new Vector(-ahead.getZ(), 0, ahead.getX()).multiply(beside * side));
        // The game holds it at its lower edge.
        at.setY(own ? sight() : level - words.lines() * FishCard.LINE * PIXEL * large / 2);
        card = at.getWorld().spawn(at, TextDisplay.class, display -> {
            display.setPersistent(false);
            display.setVisibleByDefault(false);
            display.text(words.after(0));
            display.setAlignment(TextDisplay.TextAlignment.LEFT);
            display.setBackgroundColor(Color.fromARGB(215, 14, 18, 36));
            display.setBillboard(Display.Billboard.CENTER);
            // Nothing that stands on the pier hides a part of it.
            display.setSeeThrough(true);
            display.setBrightness(new Display.Brightness(15, 15));
            display.setTransformationMatrix(new Matrix4f().scale((float) (LETTERS * large)));
        });
        player.showEntity(plugin, card);
    }

    /** How high the middle of the picture is where the fish turns; whoever looks far up or down sees only a part of it anyway. */
    private double sight() {
        Location eye = player.getEyeLocation();
        double far = eye.toVector().setY(0).distance(stage.toVector().setY(0));
        return eye.getY() - Math.tan(Math.toRadians(Math.clamp(eye.getPitch(), -5, 25))) * far + OVER;
    }

    /** The price is counted line by line, and the sum comes last. */
    private void count() {
        int now = Math.min(words.steps(), (ticks - jump) / COUNT);
        if (now > counted && card != null) {
            counted = now;
            card.text(words.after(now));
            Sounds.counts(player, now, now == words.steps());
            if (now == words.steps()) {
                Sounds.told(player, words.first, words.perfect);
            }
        }
    }

    private void sparkle() {
        int rare = fish.species().rarity.ordinal();
        if (rare < Rarity.EPICKA.ordinal() && fish.mutation().isEmpty()) {
            return;
        }
        if (ticks % 3 == 0) {
            int colour = fish.mutation().map(mutation -> mutation.colour).orElse(fish.species().rarity.colour);
            stage.getWorld()
                    .spawnParticle(
                            Particle.DUST,
                            stage,
                            1 + rare,
                            0.6,
                            0.45,
                            0.6,
                            0,
                            new Particle.DustOptions(Color.fromRGB(colour), 0.9f));
        }
    }

    void remove() {
        if (fanfare != null) {
            fanfare.remove();
        }
        List.<Entity>of(body, tail).forEach(Entity::remove);
        if (card != null) {
            card.remove();
        }
    }
}
