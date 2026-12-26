package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.joml.Matrix4f;

/**
 * A hole in the ground, stroke by stroke, then the chest that comes out of it and what it holds. Everybody near sees it.
 * The ground itself is never touched: the hole is a dark round thing that lies on it, with crumbs of the real ground
 * around. The models are made by resourcepack/lowisko_treasure.py.
 */
final class DigShow {

    private static final String HOLE = "skarb_dol";
    private static final String SPADE = "skarb_lopata";
    private static final String CHEST = "skarb_skrzynia";
    private static final String LID = "skarb_wieko";

    /** Models this class shows, for the test of the pack. */
    static final List<String> MODELS = List.of(HOLE, SPADE, CHEST, LID);

    /** Ticks after the last stroke: the chest is up, the lid is open, the card goes, everything is gone. */
    private static final int UP = 14;

    private static final int OPEN = UP + 14;

    /** Until then the card of the find is on the screen. */
    static final int CARD = OPEN + 90;

    private static final int DOWN = CARD + 4;
    private static final int END = DOWN + 16;

    private static final int CRUMBS = 9;

    /** The hinge of the lid in the model of the chest, in blocks from its middle: up and to the back. */
    private static final float HINGE_Y = 1 / 16f;

    private static final float HINGE_Z = -5 / 16f;

    private static final float SIZE = 1.15f;

    private record Crumb(BlockDisplay display, float x, float z, float size, float turn, float tilt) {}

    private final LowiskoPlugin game;
    private final Player player;
    private final World world;
    private final Location middle;
    private final BlockData ground;
    private final float turn;
    private final List<Entity> all = new ArrayList<>();
    private final List<Crumb> crumbs = new ArrayList<>();
    private final ItemDisplay hole;
    private final ItemDisplay spade;
    private ItemDisplay chest;
    private ItemDisplay lid;
    private ItemDisplay relic;
    private TextDisplay card;
    private Loot.Found found;
    private int ticks;

    DigShow(LowiskoPlugin game, Player player, Spot spot) {
        this.game = game;
        this.player = player;
        this.world = player.getWorld();
        this.middle = new Location(world, spot.x() + 0.5, spot.y(), spot.z() + 0.5);
        this.ground = world.getBlockData(spot.x(), spot.y() - 1, spot.z());
        // The chest looks at whoever digs.
        this.turn = (float) Math.atan2(player.getX() - middle.getX(), player.getZ() - middle.getZ());
        hole = model(HOLE, Material.COAL_BLOCK);
        spade = model(SPADE, Material.IRON_SHOVEL);
        for (int i = 0; i < CRUMBS; i++) {
            double angle = Math.PI * 2 * i / CRUMBS + Harbour.chance(spot.x(), i, 531) * 0.5;
            double far = 0.72 + Harbour.chance(spot.z(), i, 532) * 0.22;
            BlockDisplay crumb = world.spawn(middle, BlockDisplay.class, display -> {
                display.setBlock(ground);
                ready(display);
            });
            all.add(crumb);
            crumbs.add(new Crumb(
                    crumb,
                    (float) (Math.sin(angle) * far),
                    (float) (Math.cos(angle) * far),
                    (float) (0.2 + Harbour.chance(i, spot.x(), 533) * 0.2),
                    (float) angle * 3,
                    (float) (Harbour.chance(i, spot.z(), 534) - 0.5)));
        }
    }

    private static void ready(Display display) {
        display.setPersistent(false);
        display.setViewRange(0.5f);
        display.setInterpolationDuration(4);
        display.setTransformationMatrix(new Matrix4f().scale(0.001f));
    }

    private ItemDisplay model(String name, Material plain) {
        ItemDisplay made = world.spawn(middle, ItemDisplay.class, display -> {
            ItemStack item = ItemStack.of(plain);
            if (game.getServer().isResourcePackRequired()) {
                item.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "lowisko/" + name)));
            }
            display.setItemStack(item);
            // Under a roof or in a cave the light at the hole can be none at all.
            display.setBrightness(new Display.Brightness(12, 15));
            ready(display);
        });
        all.add(made);
        return made;
    }

    private static void move(Display display, int during, Matrix4f to) {
        display.setInterpolationDelay(0);
        display.setInterpolationDuration(during);
        display.setTransformationMatrix(to);
    }

    /** One stroke with the shovel; the hole gets wider and the ground flies. */
    void stroke(int number) {
        float part = Math.min(1, number / (float) Treasures.STROKES);
        lay(0.45f + 0.55f * part, part, 4);
        world.spawnParticle(Particle.BLOCK, middle.clone().add(0, 0.25, 0), 22, 0.3, 0.15, 0.3, 0.12, ground);
        world.playSound(
                middle, ground.getSoundGroup().getBreakSound(), SoundCategory.PLAYERS, 0.9f, 0.7f + 0.05f * number);
        world.playSound(middle, Sound.ITEM_SHOVEL_FLATTEN, SoundCategory.PLAYERS, 0.6f, 0.75f + 0.05f * number);
        // In and out again, from another side every time.
        float side = turn + 0.9f + number * 0.7f;
        move(spade, 2, spade(side, 0.15f, 0.35f));
        game.getServer()
                .getScheduler()
                .runTaskLater(
                        game,
                        () -> {
                            if (found == null && !spade.isDead()) {
                                move(spade, 3, spade(side, 0.55f, 0.75f));
                            }
                        },
                        2);
    }

    private static Matrix4f spade(float side, float up, float tilt) {
        return new Matrix4f()
                .rotateY(side)
                .translate(0, up + 0.45f, 0.35f)
                .rotateX(tilt)
                .scale(1.1f);
    }

    private void lay(float wide, float high, int during) {
        move(hole, during, new Matrix4f().translate(0, 0.51f * wide, 0).scale(wide));
        for (Crumb crumb : crumbs) {
            float size = Math.max(0.001f, crumb.size * high);
            move(
                    crumb.display,
                    during,
                    new Matrix4f()
                            .translate(crumb.x * wide, size * 0.25f, crumb.z * wide)
                            .rotateY(crumb.turn)
                            .rotateX(crumb.tilt)
                            .scale(size)
                            .translate(-0.5f, -0.5f, -0.5f));
        }
    }

    /** The last stroke hit wood. */
    void open(Loot.Found inside) {
        found = inside;
        ticks = 0;
        world.playSound(middle, Sound.BLOCK_WOOD_BREAK, SoundCategory.PLAYERS, 1, 0.6f);
        move(spade, 3, new Matrix4f().scale(0.001f));
        chest = model(CHEST, Material.CHEST);
        lid = model(LID, Material.OAK_SLAB);
        rise(-1, 0, 1);
    }

    /** Whether the chest is on its way: from then on nobody digs here. */
    boolean opened() {
        return found != null;
    }

    private Matrix4f chest(float up) {
        return new Matrix4f()
                .translate(0, up + SIZE / 2 - 0.12f, 0)
                .rotateY(turn)
                .scale(SIZE);
    }

    private void rise(float up, float open, int during) {
        move(chest, during, chest(up));
        move(
                lid,
                during,
                chest(up).translate(0, HINGE_Y, HINGE_Z).rotateX(-open).translate(0, -HINGE_Y, -HINGE_Z));
    }

    /** False when it is over and everything is gone. */
    boolean tick() {
        if (found == null) {
            return true;
        }
        if (ticks > END || player.getWorld() != world) {
            remove();
            return false;
        }
        if (ticks == 2) {
            rise(0, 0, UP - 4);
        } else if (ticks == UP) {
            world.playSound(middle, Sound.BLOCK_CHEST_OPEN, SoundCategory.PLAYERS, 1, 0.8f);
            rise(0, 1.9f, OPEN - UP - 4);
        } else if (ticks == OPEN) {
            burst();
        } else if (ticks == DOWN) {
            card.remove();
            world.playSound(middle, ground.getSoundGroup().getPlaceSound(), SoundCategory.PLAYERS, 0.9f, 0.7f);
            world.spawnParticle(Particle.BLOCK, middle.clone().add(0, 0.2, 0), 26, 0.4, 0.1, 0.4, 0.05, ground);
            rise(-1.2f, 0, END - DOWN - 4);
            lay(0.001f, 0, END - DOWN);
            if (relic != null) {
                move(relic, 8, new Matrix4f().translate(0, 1.6f, 0).scale(0.001f));
            }
        }
        if (ticks > 2 && ticks < UP && ticks % 3 == 0) {
            world.spawnParticle(Particle.BLOCK, middle.clone().add(0, 0.2, 0), 8, 0.4, 0.1, 0.4, 0.08, ground);
        }
        // Slowly around, so that it can be looked at from every side.
        if (relic != null && ticks > OPEN && ticks < DOWN && (ticks - OPEN) % 10 == 1) {
            move(relic, 10, relic((ticks - OPEN) / 10 * 0.5f, 1));
        }
        ticks++;
        return true;
    }

    private Matrix4f relic(float angle, float size) {
        return new Matrix4f().translate(0, 1.55f, 0).rotateY(turn + angle).scale(0.95f * size);
    }

    private void burst() {
        Location inside = middle.clone().add(0, 0.8, 0);
        world.spawnParticle(Particle.ITEM, inside, 36, 0.2, 0.15, 0.2, 0.16, ItemStack.of(Material.NAUTILUS_SHELL));
        world.spawnParticle(Particle.ITEM, inside, 26, 0.2, 0.15, 0.2, 0.14, ItemStack.of(Material.GOLD_NUGGET));
        world.spawnParticle(Particle.FIREWORK, inside, 26, 0.1, 0.1, 0.1, 0.12);
        Sounds.treasure(player);
        Optional<Relic> inIt = found.relic();
        inIt.ifPresent(one -> {
            relic = model("skarb_" + one.id(), Material.GOLD_BLOCK);
            relic.setBrightness(new Display.Brightness(15, 15));
            relic.setTransformationMatrix(
                    new Matrix4f().translate(0, 0.6f, 0).rotateY(turn).scale(0.1f));
            world.playSound(middle, Sound.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.PLAYERS, 0.5f, 1.2f);
        });
        card(inIt);
    }

    private void card(Optional<Relic> inIt) {
        TextComponent.Builder text = Component.text();
        inIt.ifPresent(one -> text.append(Component.text("NOWY SKARB!", TextColor.color(0x6BEB6B)))
                .appendNewline()
                .append(Component.text(one.label, TextColor.color(0xFFC93C), TextDecoration.BOLD))
                .appendNewline());
        if (inIt.isEmpty()) {
            text.append(Component.text("SKRZYNIA PIRATÓW", TextColor.color(0xFFC93C), TextDecoration.BOLD))
                    .appendNewline();
        }
        text.append(Component.text("+" + Texts.shells(found.shells()), TextColor.color(0xFFFFFF)))
                .appendNewline()
                .append(Component.text("+" + found.practice() + " XP", TextColor.color(0x7BEB80)));
        card = world.spawn(middle.clone().add(0, inIt.isPresent() ? 2.25 : 1.35, 0), TextDisplay.class, display -> {
            display.setPersistent(false);
            display.setVisibleByDefault(false);
            display.text(text.build());
            display.setBackgroundColor(Color.fromARGB(215, 14, 18, 36));
            display.setBillboard(Display.Billboard.CENTER);
            display.setBrightness(new Display.Brightness(15, 15));
            display.setTransformationMatrix(new Matrix4f().scale(0.7f));
        });
        all.add(card);
        player.showEntity(game, card);
    }

    void remove() {
        all.forEach(Entity::remove);
        all.clear();
    }
}
