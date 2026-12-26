package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.joml.Matrix4f;

/**
 * What lives in a house and is not made of blocks: the fish in the aquarium, the light on its glass, the treasures on their
 * pedestals and the golden fish on the roof. The fish stay where they are for the server; only their poses change, twice a
 * second for who stands near and rarely for who looks from far away, and the games of the players draw all between. So a whole
 * settlement of palaces costs less than one fight with a big fish.
 */
final class TankShow {

    /** Nobody closer than this: a few fish that move seldom. A little more to go back to that. */
    private static final double NEAR = 30;

    private static final double LEAVE = 36;

    /** Nobody closer than this: no fish at all. */
    static final double FAR = 100;

    private static final int FEW = 14;

    /** Ticks between two poses, near and far. */
    private static final int BEAT = 10;

    private static final int SLOW = 20;

    private static final Display.Brightness LIGHT = new Display.Brightness(15, 15);

    /** One fish: its two models and how it swims. */
    private record Swimmer(ItemDisplay body, ItemDisplay tail, double scale, FishSize size, float joint, int colour) {}

    private final World world;
    private final Plot plot;
    private final House house;
    private final Function<String, ItemStack> items;
    private final Location anchor;
    private final List<Swimmer> swimmers = new ArrayList<>();
    private final List<Entity> still = new ArrayList<>();
    private List<Catch> fish = List.of();
    private List<Relic> relics = List.of();
    private boolean near;
    private boolean shown;

    /** @param items gives the thing with a model of the pack */
    TankShow(World world, Plot plot, House house, Function<String, ItemStack> items) {
        this.world = world;
        this.plot = plot;
        this.house = house;
        this.items = items;
        Tank tank = house.tank().orElseThrow();
        this.anchor = place(tank.middleX(), (tank.y0() + tank.top()) / 2, tank.middleZ());
    }

    private Location place(double x, double y, double z) {
        return new Location(world, plot.worldX(x, z), y, plot.worldZ(x, z));
    }

    /** The middle of the water. */
    Location middle() {
        return anchor;
    }

    /**
     * @param away blocks to the nearest player
     * @param fish what swims here, the dearest first
     */
    void tick(int now, double away, List<Catch> fish, List<Relic> relics) {
        boolean close = away < (near ? LEAVE : NEAR);
        boolean seen = away < (shown ? FAR + 8 : FAR);
        if (close != near || seen != shown || !fish.equals(this.fish) || !relics.equals(this.relics) || lost()) {
            this.fish = List.copyOf(fish);
            this.relics = List.copyOf(relics);
            near = close;
            shown = seen;
            remove();
            if (seen) {
                fill(now);
            }
            return;
        }
        int beat = near ? BEAT : SLOW;
        for (int i = 0; i < swimmers.size(); i++) {
            // Not all in the same tick: that keeps the work and the packets even.
            if ((now + i * 3) % beat == 0) {
                move(i, now + beat, beat);
            }
        }
        if (near && now % 10 == 0 && !swimmers.isEmpty()) {
            sparkle(now);
        }
    }

    /** The land around was forgotten for a moment, and the displays with it. */
    private boolean lost() {
        return swimmers.stream().anyMatch(one -> one.body.isDead() || one.tail.isDead())
                || still.stream().anyMatch(Entity::isDead);
    }

    private void fill(int now) {
        Tank tank = house.tank().orElseThrow();
        int count = near ? fish.size() : Math.min(FEW, fish.size());
        for (int i = 0; i < count; i++) {
            Catch one = fish.get(i);
            Species species = Arrays.stream(Species.values())
                    .filter(kind -> kind.id().equals(one.species()))
                    .findFirst()
                    .orElse(Species.PLOTKA);
            FishSize size = FishSize.of(species.id());
            String look = one.mutation().map(kind -> "_" + kind.id()).orElse("");
            String model = "lowisko/" + species.id();
            swimmers.add(new Swimmer(
                    display(anchor, model + "_cialo" + look, tank),
                    display(anchor, model + "_ogon" + look, tank),
                    size.scale(tank, one.rarity()),
                    size,
                    -species.tail / 16f,
                    one.mutation().map(kind -> kind.colour).orElse(one.rarity().colour)));
            move(i, now, 0);
        }
        if (near) {
            for (Tank.Pane pane : tank.panes()) {
                ItemDisplay glass =
                        display(place(pane.x(), pane.y() + pane.high() / 2, pane.z()), "lowisko/dom_szyba", tank);
                glass.setTransformationMatrix(new Matrix4f()
                        .rotateY((float) -Math.toRadians(plot.yaw(pane.yaw())))
                        .scale((float) pane.wide() / 3.2f, (float) pane.high() / 3.2f, 1));
                still.add(glass);
            }
            for (int i = 0; i < Math.min(relics.size(), house.pedestals().size()); i++) {
                Harbour.Spot at = house.pedestals().get(i);
                ItemDisplay relic = display(
                        place(at.x() + 0.5, at.y() + 0.45, at.z() + 0.5),
                        relics.get(i).model(),
                        tank);
                double yaw = plot.yaw(Math.toDegrees(Math.atan2(-at.x(), at.z() - tank.middleZ())));
                relic.setTransformationMatrix(
                        new Matrix4f().rotateY((float) -Math.toRadians(yaw)).scale(0.9f));
                still.add(relic);
            }
        }
        house.statue().ifPresent(this::golden);
    }

    /** The golden fish on the roof of the palace. */
    private void golden(Harbour.Spot at) {
        for (String part : List.of("cialo", "ogon")) {
            ItemDisplay fish = display(
                    place(at.x() + 0.5, at.y() + 2.2, at.z() + 0.5),
                    "lowisko/karp_" + part + "_zlota",
                    house.tank().orElseThrow());
            fish.setTransformationMatrix(new Matrix4f()
                    .rotateY((float) -Math.toRadians(plot.yaw(90)))
                    .rotateX(-0.35f)
                    .scale(3.4f));
            fish.setViewRange(3);
            still.add(fish);
        }
    }

    private ItemDisplay display(Location at, String model, Tank tank) {
        return world.spawn(at, ItemDisplay.class, display -> {
            display.setPersistent(false);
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

    /** Where a fish is at a moment. */
    private Tank.Spot spot(int number, int tick) {
        Swimmer one = swimmers.get(number);
        return house.tank()
                .orElseThrow()
                .swim(number, fish.size(), one.size.ahead() * 2 * one.scale, one.size.up() * one.scale, tick / 20.0);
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
        float wag = near ? ((then / BEAT + number) % 2 == 0 ? 0.42f : -0.42f) : 0;
        pose(one.body, pose, ticks);
        pose(
                one.tail,
                new Matrix4f(pose).translate(0, 0, one.joint).rotateY(wag).translate(0, 0, -one.joint),
                ticks);
    }

    private static void pose(ItemDisplay display, Matrix4f pose, int ticks) {
        display.setInterpolationDuration(ticks);
        display.setInterpolationDelay(0);
        display.setTransformationMatrix(pose);
    }

    /** Bubbles rise, and the dearest fish leaves a trail of light so that every guest finds it. */
    private void sparkle(int now) {
        Tank.Spot spot = spot(0, now);
        world.spawnParticle(
                Particle.DUST,
                place(spot.x(), spot.y(), spot.z()),
                3,
                0.35,
                0.25,
                0.35,
                0,
                new Particle.DustOptions(Color.fromRGB(swimmers.getFirst().colour), 0.8f));
        Tank.Spot other = spot(now / 10 % swimmers.size(), now);
        world.spawnParticle(Particle.BUBBLE_COLUMN_UP, place(other.x(), other.y(), other.z()), 2, 0.2, 0.1, 0.2, 0);
    }

    void remove() {
        swimmers.forEach(one -> {
            one.body.remove();
            one.tail.remove();
        });
        swimmers.clear();
        still.forEach(Entity::remove);
        still.clear();
    }

    int entities() {
        return swimmers.size() * 2 + still.size();
    }
}
