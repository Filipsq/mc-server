package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.joml.Matrix4f;

/**
 * What lives in a house and is not made of blocks: the fish in the aquarium, the light on its glass, the treasures on their
 * pedestals and the golden fish on the roof. The fish stay where they are for the server; only their poses change, and the games of
 * the players draw all between.
 *
 * <p>With fifty houses around a harbour somebody always stands near one of them, so it depends on the player what they get: whoever is
 * near a tank sees all of it, whoever looks from the street behind sees a few fish that move seldom, and from the other side of the
 * harbour one sees only the house.
 */
final class TankShow {

    /** So near a player gets everything. A little more to lose it again. */
    private static final double NEAR = 30;

    private static final double LEAVE = 36;

    /** So near a player gets a few fish. */
    private static final double FAR = 64;

    private static final double LOSE = 70;

    /** The golden fish on a roof is seen from here. */
    static final double SEEN = 112;

    private static final int FEW = 10;

    /** Ticks between two poses, near and far. */
    private static final int BEAT = 10;

    private static final int SLOW = 20;

    private static final Display.Brightness LIGHT = new Display.Brightness(15, 15);

    /** One fish: its two models and how it swims. */
    private record Swimmer(ItemDisplay body, ItemDisplay tail, double scale, FishSize size, float joint, int colour) {}

    private final Plugin plugin;
    private final World world;
    private final Plot plot;
    private final House house;
    private final Tank tank;
    private final Function<String, ItemStack> items;
    private final Location anchor;
    private final View near = new View(true);
    private final View far = new View(false);
    private final List<Entity> roof = new ArrayList<>();
    private List<Catch> fish = List.of();
    private List<Relic> relics = List.of();

    /** @param items gives the thing with a model of the pack */
    TankShow(Plugin plugin, World world, Plot plot, House house, Function<String, ItemStack> items) {
        this.plugin = plugin;
        this.world = world;
        this.plot = plot;
        this.house = house;
        this.items = items;
        this.tank = house.tank().orElseThrow();
        this.anchor = place(tank.middleX(), (tank.y0() + tank.top()) / 2, tank.middleZ());
    }

    private Location place(double x, double y, double z) {
        return new Location(world, plot.worldX(x, z), y, plot.worldZ(x, z));
    }

    /**
     * @param players everybody who may be near enough
     * @param fish what swims here, the dearest first
     */
    void tick(int now, List<Player> players, List<Catch> fish, List<Relic> relics) {
        if (!fish.equals(this.fish) || !relics.equals(this.relics)) {
            this.fish = List.copyOf(fish);
            this.relics = List.copyOf(relics);
            near.remove();
            far.remove();
        }
        List<Player> close = new ArrayList<>();
        List<Player> away = new ArrayList<>();
        for (Player player : players) {
            double blocks = player.getLocation().distance(anchor);
            if (blocks < (near.seen.contains(player.getUniqueId()) ? LEAVE : NEAR)) {
                close.add(player);
            } else if (blocks < (far.seen.contains(player.getUniqueId()) ? LOSE : FAR)) {
                away.add(player);
            }
        }
        near.tick(now, close);
        far.tick(now, away);
        if (roof.isEmpty() || roof.stream().anyMatch(Entity::isDead)) {
            roof.forEach(Entity::remove);
            roof.clear();
            house.statue().ifPresent(this::golden);
        }
    }

    /** What players in one distance see, and nobody else. */
    private final class View {

        /** Everything, or only a few fish. */
        private final boolean whole;

        private final List<Swimmer> swimmers = new ArrayList<>();
        private final List<Entity> things = new ArrayList<>();
        private final Set<UUID> seen = new HashSet<>();

        private View(boolean whole) {
            this.whole = whole;
        }

        private void tick(int now, List<Player> players) {
            if (players.isEmpty()) {
                remove();
                return;
            }
            // The land around may be forgotten for a moment, and the displays with it.
            if (things.isEmpty() || things.stream().anyMatch(Entity::isDead)) {
                remove();
                fill(now);
            }
            show(players);
            int beat = whole ? BEAT : SLOW;
            for (int i = 0; i < swimmers.size(); i++) {
                // Not all in the same tick: that keeps the work and the packets even.
                if ((now + i * 3) % beat == 0) {
                    move(i, now + beat, beat);
                }
            }
            if (whole && now % 10 == 0 && !swimmers.isEmpty()) {
                sparkle(now, players);
            }
        }

        private void show(List<Player> players) {
            Set<UUID> now = new HashSet<>();
            for (Player player : players) {
                now.add(player.getUniqueId());
                if (seen.add(player.getUniqueId())) {
                    things.forEach(thing -> player.showEntity(plugin, thing));
                }
            }
            for (UUID gone : List.copyOf(seen)) {
                if (!now.contains(gone)) {
                    seen.remove(gone);
                    Player player = plugin.getServer().getPlayer(gone);
                    if (player != null) {
                        things.forEach(thing -> player.hideEntity(plugin, thing));
                    }
                }
            }
        }

        private void fill(int now) {
            int count = whole ? fish.size() : Math.min(FEW, fish.size());
            for (int i = 0; i < count; i++) {
                swimmers.add(swimmer(fish.get(i)));
                move(i, now, 0);
            }
            if (whole) {
                panes();
                treasures();
            }
        }

        private Swimmer swimmer(Catch one) {
            Species species = Arrays.stream(Species.values())
                    .filter(kind -> kind.id().equals(one.species()))
                    .findFirst()
                    .orElse(Species.PLOTKA);
            FishSize size = FishSize.of(species.id());
            String look = one.mutation().map(kind -> "_" + kind.id()).orElse("");
            String model = "lowisko/" + species.id();
            return new Swimmer(
                    hidden(anchor, model + "_cialo" + look),
                    hidden(anchor, model + "_ogon" + look),
                    size.scale(tank, one.rarity()),
                    size,
                    -species.tail / 16f,
                    one.mutation().map(kind -> kind.colour).orElse(one.rarity().colour));
        }

        private void panes() {
            for (Tank.Pane pane : tank.panes()) {
                ItemDisplay glass = hidden(place(pane.x(), pane.y() + pane.high() / 2, pane.z()), "lowisko/dom_szyba");
                glass.setTransformationMatrix(new Matrix4f()
                        .rotateY((float) -Math.toRadians(plot.yaw(pane.yaw())))
                        .scale((float) pane.wide() / 3.2f, (float) pane.high() / 3.2f, 1));
            }
        }

        private void treasures() {
            for (int i = 0; i < Math.min(relics.size(), house.pedestals().size()); i++) {
                Harbour.Spot at = house.pedestals().get(i);
                ItemDisplay relic = hidden(
                        place(at.x() + 0.5, at.y() + 0.45, at.z() + 0.5),
                        relics.get(i).model());
                double yaw = plot.yaw(Math.toDegrees(Math.atan2(-at.x(), at.z() - tank.middleZ())));
                relic.setTransformationMatrix(
                        new Matrix4f().rotateY((float) -Math.toRadians(yaw)).scale(0.9f));
            }
        }

        /** A display nobody sees yet. */
        private ItemDisplay hidden(Location at, String model) {
            ItemDisplay display = display(at, model, false);
            things.add(display);
            return display;
        }

        /** Where a fish is at a moment. */
        private Tank.Spot spot(int number, int tick) {
            Swimmer one = swimmers.get(number);
            return tank.swim(
                    number, fish.size(), one.size.ahead() * 2 * one.scale, one.size.up() * one.scale, tick / 20.0);
        }

        private void move(int number, int then, int ticks) {
            Swimmer one = swimmers.get(number);
            Tank.Spot spot = spot(number, then);
            Location at = place(spot.x(), spot.y(), spot.z()).subtract(anchor);
            Matrix4f pose = new Matrix4f()
                    .translate((float) at.getX(), (float) at.getY(), (float) at.getZ())
                    .rotateY((float) -Math.toRadians(plot.yaw(spot.yaw())))
                    .scale((float) one.scale);
            // From side to side with every pose; the players see it swing.
            float wag = whole ? ((then / BEAT + number) % 2 == 0 ? 0.42f : -0.42f) : 0;
            pose(one.body, pose, ticks);
            pose(
                    one.tail,
                    new Matrix4f(pose).translate(0, 0, one.joint).rotateY(wag).translate(0, 0, -one.joint),
                    ticks);
        }

        /** Bubbles rise, and the dearest fish leaves a trail of light so that every guest finds it. */
        private void sparkle(int now, List<Player> players) {
            Tank.Spot spot = spot(0, now);
            Location dearest = place(spot.x(), spot.y(), spot.z());
            Particle.DustOptions dust = new Particle.DustOptions(Color.fromRGB(swimmers.getFirst().colour), 0.8f);
            Tank.Spot other = spot(now / 10 % swimmers.size(), now);
            Location bubbles = place(other.x(), other.y(), other.z());
            for (Player player : players) {
                player.spawnParticle(Particle.DUST, dearest, 3, 0.35, 0.25, 0.35, 0, dust);
                player.spawnParticle(Particle.BUBBLE_COLUMN_UP, bubbles, 2, 0.2, 0.1, 0.2, 0);
            }
        }

        private void remove() {
            things.forEach(Entity::remove);
            things.clear();
            swimmers.clear();
            seen.clear();
        }
    }

    /** The golden fish on the roof of the palace; everybody sees it. */
    private void golden(Harbour.Spot at) {
        for (String part : List.of("cialo", "ogon")) {
            ItemDisplay fish =
                    display(place(at.x() + 0.5, at.y() + 2.2, at.z() + 0.5), "lowisko/karp_" + part + "_zlota", true);
            fish.setTransformationMatrix(new Matrix4f()
                    .rotateY((float) -Math.toRadians(plot.yaw(90)))
                    .rotateX(-0.35f)
                    .scale(3.4f));
            fish.setViewRange(3);
            roof.add(fish);
        }
    }

    private ItemDisplay display(Location at, String model, boolean everybody) {
        return world.spawn(at, ItemDisplay.class, display -> {
            display.setPersistent(false);
            display.setVisibleByDefault(everybody);
            display.setItemStack(items.apply(model));
            display.setBrightness(LIGHT);
            display.setViewRange(2);
            // It moves away from where it is for the server, and must be drawn as long as any of the tank is seen.
            float wide = (float) (tank.round() ? tank.x1() * 2 + 4 : tank.x1() - tank.x0() + 5);
            display.setDisplayWidth(wide);
            display.setDisplayHeight((float) tank.high() + 4);
            display.setTransformationMatrix(new Matrix4f().scale(0.02f));
        });
    }

    private static void pose(ItemDisplay display, Matrix4f pose, int ticks) {
        display.setInterpolationDuration(ticks);
        display.setInterpolationDelay(0);
        display.setTransformationMatrix(pose);
    }

    void remove() {
        near.remove();
        far.remove();
        roof.forEach(Entity::remove);
        roof.clear();
    }

    int entities() {
        return near.things.size() + far.things.size() + roof.size();
    }
}
