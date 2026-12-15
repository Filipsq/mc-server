package pl.mchosting.server.lowy;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

/**
 * Opening a crate on the square: a strip of rewards runs from right to left over the crate,
 * slower and slower ({@link RollPlan}), and stops on the won reward during the
 * usual {@link CrateShow}. Only the player who opens it sees the strip. Sneaking, leaving or
 * walking away gives the reward at once, so a crate is never lost. Main thread only.
 */
final class CrateRoll {

    /** Cards shown at once: the middle one and four on each side. */
    private static final int HALF = 4;
    /** Blocks between two cards. */
    private static final double SPACING = 0.75;
    /** Height of the strip over the bottom of the crate. */
    private static final double HEIGHT = CrateStands.SIZE + 1.45;

    private static final float CARD_SIZE = 0.55f;
    /** The dark bar behind the cards: a space is a tenth of a block, a line a quarter. */
    private static final String BAR = String.join("\n", " ".repeat(70), " ".repeat(70), " ".repeat(70));

    private static final Display.Brightness FULL = new Display.Brightness(15, 15);
    private static final Sound CLICK = Sound.sound(Key.key("block.note_block.hat"), Sound.Source.MASTER, 0.7f, 1.6f);
    private static final Sound STOP = Sound.sound(Key.key("block.note_block.bell"), Sound.Source.MASTER, 1f, 1.2f);

    private final Plugin plugin;
    private final RandomGenerator random;
    private final CrateShow show;

    CrateRoll(Plugin plugin, RandomGenerator random, CrateShow show) {
        this.plugin = plugin;
        this.random = random;
        this.show = show;
    }

    /**
     * Rolls {@code crate} over {@code crate}'s spot on the square, its key already used. {@code
     * standParts} (the floating crate) are hidden from the player while the chest opens.
     */
    void start(Player player, Hunter hunter, Crate crate, Location ground, List<Entity> standParts) {
        player.closeInventory();
        Crate.Entry won = crate.roll(random);
        Roll roll = new Roll(player, crate, won, ground);
        standParts.forEach(part -> player.hideEntity(plugin, part));
        roll.start();
        show.start(player, hunter, crate, won, ground, roll::tick, () -> {
            roll.stop();
            for (Entity part : standParts) {
                if (player.isOnline() && part.isValid()) {
                    player.showEntity(plugin, part);
                }
            }
        });
    }

    private final class Roll {

        private final Player player;
        private final RollPlan plan;
        private final Location middle;
        /** Screen right of the player looking at the crate, flat. */
        private final Vector right;

        private final List<ItemDisplay> cards = new ArrayList<>();
        private final List<Entity> spawned = new ArrayList<>();
        private TextDisplay label;
        private int tick;
        private int lastMiddle = -1;

        Roll(Player player, Crate crate, Crate.Entry won, Location ground) {
            this.player = player;
            this.plan = RollPlan.plan(crate, won.reward(), random);
            this.middle = ground.clone().add(0, HEIGHT, 0);
            Vector look =
                    ground.toVector().subtract(player.getLocation().toVector()).setY(0);
            if (look.lengthSquared() < 1e-6) {
                look = new Vector(0, 0, 1);
            }
            look.normalize();
            this.right = new Vector(-look.getZ(), 0, look.getX());
        }

        void start() {
            // A dark bar behind the cards and a pointer above and below the middle.
            spawned.add(text(middle.clone().add(0, -0.3, 0), BAR, Color.fromARGB(150, 10, 10, 20), 1f));
            spawned.add(text(middle.clone().add(0, 0.42, 0), "<white>▼", Color.fromARGB(0, 0, 0, 0), 1.2f));
            spawned.add(text(middle.clone().add(0, -0.62, 0), "<white>▲", Color.fromARGB(0, 0, 0, 0), 1.2f));
            label = text(middle.clone().add(0, -1.05, 0), "", Color.fromARGB(160, 0, 0, 0), 1f);
            spawned.add(label);
            for (int i = 0; i <= 2 * HALF + 1; i++) {
                ItemDisplay card = middle.getWorld().spawn(middle, ItemDisplay.class, display -> {
                    setUp(display);
                    display.setBillboard(Display.Billboard.VERTICAL);
                    display.setBrightness(FULL);
                    display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                    display.setTeleportDuration(1);
                });
                cards.add(card);
                spawned.add(card);
            }
            place();
        }

        private void tick(int at) {
            tick = at;
            if (tick >= CrateAnimation.REVEAL) {
                stop();
                return;
            }
            place();
            if (tick == plan.ticks()) {
                player.playSound(STOP);
            }
        }

        /** Puts the cards of the strip where they are at this tick. */
        private void place() {
            double position = plan.position(tick);
            int first = (int) Math.floor(position) - HALF;
            for (int i = 0; i < cards.size(); i++) {
                ItemDisplay card = cards.get(i);
                int index = first + i;
                double off = index - position;
                if (index < 0 || index >= plan.cards().size() || Math.abs(off) > HALF + 0.5) {
                    card.setTransformation(scaled(0));
                    continue;
                }
                card.setItemStack(
                        new ItemStack(CrateLook.rewardIcon(plan.cards().get(index))));
                // Smaller towards the ends of the strip.
                double fade = 1 - Math.pow(Math.abs(off) / (HALF + 0.5), 2);
                card.setTransformation(scaled((float) (CARD_SIZE * (0.45 + 0.55 * fade))));
                card.teleport(middle.clone().add(right.clone().multiply(off * SPACING)));
            }
            int now = plan.middleCard(tick);
            if (now != lastMiddle) {
                lastMiddle = now;
                label.text(Text.text(plan.cards().get(now).displayName()));
                if (tick < plan.ticks()) {
                    player.playSound(Sound.sound(
                            CLICK.name(), CLICK.source(), CLICK.volume(), (float) (1.2 + 0.6 * tick / plan.ticks())));
                }
            }
        }

        void stop() {
            spawned.forEach(Entity::remove);
            spawned.clear();
            cards.clear();
        }

        private TextDisplay text(Location at, String text, Color background, float scale) {
            TextDisplay display = at.getWorld().spawn(at, TextDisplay.class, created -> {
                setUp(created);
                created.setBillboard(Display.Billboard.VERTICAL);
                created.text(Text.text(text));
                created.setBackgroundColor(background);
                created.setBrightness(FULL);
                created.setTransformation(scaled(scale));
            });
            return display;
        }

        /** Seen only by this player, gone after a restart. */
        private void setUp(Display display) {
            display.setPersistent(false);
            display.setVisibleByDefault(false);
            display.setViewRange(2f);
            display.setInterpolationDuration(1);
            player.showEntity(plugin, display);
        }
    }

    private static Transformation scaled(float size) {
        return new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(size, size, size), new AxisAngle4f());
    }
}
