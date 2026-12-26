package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;

/**
 * One {@link Plot} of the world as it is right now: which house stands there, what is being built and what swims in it. It is
 * told who lives there and brings the plot to that, bit by bit.
 */
final class Yard {

    /** Nobody knows what stands there: the world was saved with the house of somebody. */
    private static final int UNKNOWN = -1;

    final Plot plot;
    private final LowiskoPlugin game;
    private final World world;
    private int standing = UNKNOWN;
    private int goal;
    private boolean slow;
    private CompletableFuture<List<Mason.Brick>> plan;
    private Mason mason;

    /** The land is kept in the memory until then. */
    private int kept;

    private int asked;
    private List<int[]> chunks;
    private int loaded;
    private TankShow show;
    private Interaction box;
    private TextDisplay sign;
    private String words = "";

    Yard(LowiskoPlugin game, World world, Plot plot) {
        this.game = game;
        this.world = world;
        this.plot = plot;
    }

    /** Somebody is on the way here: the land is loaded and stays for a while. */
    void expect(int now) {
        kept = Math.max(kept, now + 200);
        if (asked > 0) {
            return;
        }
        for (int[] chunk : chunks()) {
            asked++;
            world.getChunkAtAsync(chunk[0], chunk[1]).thenAccept(got -> {
                got.addPluginChunkTicket(game);
                loaded++;
            });
        }
    }

    private List<int[]> chunks() {
        if (chunks == null) {
            chunks = around();
        }
        return chunks;
    }

    private List<int[]> around() {
        int[] x = {plot.x(-Plot.WIDE, Plot.FRONT), plot.x(Plot.WIDE, Plot.HEAD)};
        int[] z = {plot.z(-Plot.WIDE, Plot.FRONT), plot.z(Plot.WIDE, Plot.HEAD)};
        List<int[]> chunks = new ArrayList<>();
        for (int cx = Math.min(x[0], x[1]) >> 4; cx <= Math.max(x[0], x[1]) >> 4; cx++) {
            for (int cz = Math.min(z[0], z[1]) >> 4; cz <= Math.max(z[0], z[1]) >> 4; cz++) {
                chunks.add(new int[] {cx, cz});
            }
        }
        return chunks;
    }

    private boolean land() {
        return asked > 0 && loaded == asked;
    }

    /** Whether the house of its tenant stands and the land is loaded, so that somebody can come. */
    boolean ready(Tenant tenant) {
        return land() && plan == null && mason == null && standing == stage(tenant);
    }

    private static int stage(Tenant tenant) {
        return tenant == null ? 0 : tenant.home.stage;
    }

    /**
     * @param tenant who has the plot, or null
     * @param near the players in the settlement
     * @param room how many blocks may still be looked at in this tick
     * @return how many were
     */
    int tick(int now, Tenant tenant, List<Player> near, int room) {
        int wanted = stage(tenant);
        if (plan == null && mason == null && standing != wanted) {
            begin(now, tenant, wanted);
        }
        int used = 0;
        if (plan != null && plan.isDone() && land()) {
            mason = new Mason(world, plot, plan.join(), slow);
            plan = null;
            clear();
            if (slow) {
                aside(near);
            }
        }
        if (mason != null) {
            kept = Math.max(kept, now + 40);
            used = mason.tick(room);
            if (mason.done()) {
                mason = null;
                standing = goal;
                game.boats().changed(plot);
                if (slow) {
                    finished();
                }
            }
        } else if (plan == null) {
            furnish(now, tenant, near);
        }
        if (asked > 0 && loaded == asked && now > kept) {
            letGo();
        }
        return used;
    }

    private void begin(int now, Tenant tenant, int wanted) {
        goal = wanted;
        slow = tenant != null && tenant.building && standing == wanted - 1;
        if (tenant != null) {
            tenant.building = false;
        }
        int from = standing;
        // The drawing and the sum of what changes take a moment; the world is not touched by them.
        plan = CompletableFuture.supplyAsync(() -> Mason.plan(plot, from, wanted));
        expect(now);
    }

    /** Nobody may be where walls are going to be: from the path one sees the house grow. */
    private void aside(List<Player> near) {
        int place = 0;
        for (Player player : near) {
            Location at = player.getLocation();
            if (plot.near(at.getX(), at.getZ(), 1) && !game.boats().aboard(player)) {
                Location path = game.homes().path(plot, place++ % 3 - 1);
                player.teleport(path);
            }
        }
    }

    private void finished() {
        double high = House.of(goal).blocks().keySet().stream()
                .mapToInt(Harbour.Spot::y)
                .max()
                .orElse(Plot.HIGH);
        Location top = new Location(world, plot.worldX(0.5, 9), high, plot.worldZ(0.5, 9));
        world.playSound(top, Sound.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, SoundCategory.BLOCKS, 3, 1);
        world.playSound(top, Sound.BLOCK_BELL_USE, SoundCategory.BLOCKS, 2.5f, 1.2f);
        world.spawnParticle(Particle.FIREWORK, top, 90, 5, 3, 5, 0.18);
        world.spawnParticle(Particle.TOTEM_OF_UNDYING, top, 60, 6, 4, 6, 0.25);
    }

    private void furnish(int now, Tenant tenant, List<Player> near) {
        if (near.isEmpty() || !chunks().stream().allMatch(chunk -> world.isChunkLoaded(chunk[0], chunk[1]))) {
            // Never load land only to show something on it.
            clear();
            return;
        }
        if (standing > 0 && show == null) {
            show = new TankShow(world, plot, House.of(standing), this::item);
        }
        if (show != null && tenant != null) {
            double away = near.stream()
                    .mapToDouble(player -> player.getLocation().distance(show.middle()))
                    .min()
                    .orElse(Double.MAX_VALUE);
            show.tick(now, away, tenant.home.fish, tenant.relics);
        }
        if (now % 10 == 0) {
            label(tenant);
        }
    }

    private ItemStack item(String model) {
        return Vessel.item(game, model.substring(model.indexOf('/') + 1));
    }

    /** The name of the house over the post in front of it. */
    private void label(Tenant tenant) {
        if (sign == null || sign.isDead() || box.isDead()) {
            Location post = new Location(world, plot.worldX(2.5, -3.5), Harbour.DECK + 1, plot.worldZ(2.5, -3.5));
            unlabel();
            box = world.spawn(post, Interaction.class, one -> {
                one.setPersistent(false);
                one.setInteractionWidth(1.4f);
                one.setInteractionHeight(3.4f);
                one.setResponsive(true);
            });
            sign = world.spawn(post.clone().add(0, 2.35, 0), TextDisplay.class, one -> {
                one.setPersistent(false);
                one.setBillboard(Display.Billboard.VERTICAL);
                one.setBrightness(new Display.Brightness(15, 15));
                one.setBackgroundColor(Color.fromARGB(150, 7, 20, 34));
                one.setViewRange(0.8f);
            });
        }
        String now = words(tenant);
        if (!now.equals(words)) {
            words = now;
            sign.text(Texts.text(now, Placeholder.unparsed("nick", tenant == null ? "" : tenant.name)));
        }
    }

    static String words(Tenant tenant) {
        if (tenant == null) {
            return "<#bfd8e8>Wolna działka";
        }
        if (tenant.home.stage == 0) {
            Stage first = Stage.of(1);
            return "<#ffd36b><b>Działka: <nick></b>\n<#6beb6b>Na sprzedaż: <white>" + first.label + "\n<#ffc93c>"
                    + Words.shells(first.price);
        }
        int fish = tenant.home.fish.size();
        return "<#ffd36b><b>Dom: <nick></b>\n<white>" + Stage.of(tenant.home.stage).label + "\n<#8fe9ff>"
                + (fish == 0
                        ? "Akwarium czeka na ryby"
                        : Words.fish(fish) + "<white>, <#ffc93c>" + Aquarium.shown(Aquarium.rate(tenant.home))
                                + " muszelki na sekundę");
    }

    boolean isSign(Entity entity) {
        return box != null && box.equals(entity);
    }

    /** Nobody is in the settlement any more: only the blocks stay. */
    void sleep(int now) {
        clear();
        if (mason == null && plan == null && asked > 0 && loaded == asked && now > kept) {
            letGo();
        }
    }

    boolean busy() {
        return mason != null || plan != null || asked > 0;
    }

    private void letGo() {
        chunks().forEach(chunk -> world.removePluginChunkTicket(chunk[0], chunk[1], game));
        asked = 0;
        loaded = 0;
    }

    private void unlabel() {
        if (sign != null) {
            sign.remove();
            box.remove();
        }
        sign = null;
        box = null;
        words = "";
    }

    private void clear() {
        if (show != null) {
            show.remove();
            show = null;
        }
        unlabel();
    }

    void close() {
        clear();
        world.removePluginChunkTickets(game);
    }

    /** The stage that stands, or -1 while nobody knows. */
    int standing() {
        return mason == null && plan == null ? standing : UNKNOWN;
    }

    int entities() {
        return (show == null ? 0 : show.entities()) + (sign == null ? 0 : 2);
    }
}
