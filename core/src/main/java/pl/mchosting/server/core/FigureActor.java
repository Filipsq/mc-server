package pl.mchosting.server.core;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.bukkit.World;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import pl.mchosting.server.api.Figures;

/** A figure in a scene: it plays its plan once, when it is told to, and only its audience sees it. */
final class FigureActor implements Figures.Actor {
    /** While it grows every part changes all the time: a new place for each of them every so many ticks. */
    private static final int STEP = 2;

    private final JavaPlugin plugin;
    private final FigurePlan plan;
    private final FigureBody body;
    private final Supplier<Set<UUID>> audience;
    private final Consumer<FigureActor> gone;
    private final Set<UUID> watching = new HashSet<>();
    /** Ticks since it was told to play, or -1. */
    private int clock = -1;

    private float from = 1, to = 1;
    /** Ticks since it began to grow, and how long it takes. */
    private int grown, growing;
    /** Whether the parts were taken from what their orders say and have to be told again. */
    private boolean astray;

    FigureActor(
            JavaPlugin plugin,
            FigurePlan plan,
            FigureBody body,
            World world,
            Supplier<Set<UUID>> audience,
            Consumer<FigureActor> gone) {
        this.plugin = plugin;
        this.plan = plan;
        this.body = body;
        this.audience = audience;
        this.gone = gone;
        body.show(world, 0, part -> part.setVisibleByDefault(false));
    }

    @Override
    public void play() {
        clock = 0;
    }

    @Override
    public void grow(float times, int ticks) {
        from = size(grown);
        to = times;
        grown = 0;
        growing = ticks;
        if (ticks == 0) stretch(0);
    }

    @Override
    public float top() {
        return body.top();
    }

    @Override
    public void remove() {
        gone.accept(this);
        body.hide();
    }

    void tick() {
        if (clock >= 0) clock++;
        reveal();
        if (grown < growing) {
            if (grown % STEP == 0) stretch(Math.min(STEP, growing - grown));
            grown++;
        } else if (astray) {
            astray = false;
            body.each((part, shown) -> follow(shown, plan.rest(part, Math.max(0, clock))));
        } else
            body.each((part, shown) -> {
                FigurePlan.Order order = part.begins(clock);
                if (order != null) follow(shown, order);
            });
        for (FigurePlan.Event event : plan.events)
            if (event.tick() == clock) FigureEffects.play(event.what(), body.at(event.at()), near());
    }

    private float size(int tick) {
        return growing == 0 ? to : from + (to - from) * tick / growing;
    }

    /** All parts together to where they are, and as large as they are, so many ticks from now. */
    private void stretch(int ticks) {
        astray = true;
        body.size = size(grown + ticks);
        body.each((part, shown) -> body.move(shown, plan.pose(part, Math.max(0, clock) + ticks), ticks));
    }

    private void follow(ItemDisplay shown, FigurePlan.Order order) {
        body.move(shown, new FigurePlan.Pose(order.at(), order.turn()), order.ticks());
    }

    private List<Player> near() {
        List<Player> near = new ArrayList<>();
        for (UUID id : watching) {
            Player player = plugin.getServer().getPlayer(id);
            if (player != null) near.add(player);
        }
        return near;
    }

    /** Shows it to its audience. A player taken far away forgets it, so this is looked after in every tick. */
    private void reveal() {
        Set<UUID> now = audience.get();
        for (UUID id : List.copyOf(watching)) if (!now.contains(id)) show(id, false);
        watching.retainAll(now);
        for (UUID id : now) {
            show(id, true);
            watching.add(id);
        }
    }

    private void show(UUID id, boolean seen) {
        Player player = plugin.getServer().getPlayer(id);
        if (player == null) return;
        for (ItemDisplay part : body.displays())
            if (part.isValid() && player.canSee(part) != seen) {
                if (seen) player.showEntity(plugin, part);
                else player.hideEntity(plugin, part);
            }
    }
}
