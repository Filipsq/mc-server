package pl.mchosting.server.lowisko;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.logging.Level;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * The three big fish that swim circles around the whirlpool of {@link Occasion#WIR}. They are there while somebody is near;
 * for one that was caught another one comes after a while. A fight that has begun is always finished.
 */
final class Whirl {

    /** Ticks until the next fish comes. */
    private static final int PAUSE = 20 * 8;

    private final LowiskoPlugin game;
    private final Giants giants;
    private final RandomGenerator random = RandomGenerator.getDefault();
    private final Beast[] beasts = new Beast[3];
    private final int[] pauses = new int[beasts.length];
    private Almanac.Entry entry;

    Whirl(LowiskoPlugin game, Giants giants) {
        this.game = game;
        this.giants = giants;
    }

    Stream<Beast> beasts() {
        return Arrays.stream(beasts).filter(Objects::nonNull);
    }

    /** The event a fish belongs to; empty for all that swim elsewhere. */
    Optional<Almanac.Entry> entry(Beast beast) {
        return beasts().anyMatch(beast::equals) ? Optional.of(entry) : Optional.empty();
    }

    void tick(World world) {
        Optional<Almanac.Entry> now = game.occasions().now().filter(event -> event.occasion() == Occasion.WIR);
        List<Island> farthest = now.map(event -> around(world, event)).orElse(List.of());
        for (int i = 0; i < beasts.length; i++) {
            Beast beast = beasts[i];
            if (beast != null) {
                try {
                    beast.tick();
                } catch (RuntimeException error) {
                    game.getLogger().log(Level.SEVERE, "Błąd wielkiej ryby przy wirze: " + beast.giant, error);
                    remove(i);
                    continue;
                }
                boolean over = farthest.isEmpty() || !now.get().equals(entry);
                if (beast.gone() || over && beast.duels().isEmpty() && beast.state() == Beast.State.ROAMS) {
                    remove(i);
                    pauses[i] = PAUSE;
                }
            } else if (!farthest.isEmpty()
                    && pauses[i]-- <= 0
                    && (now.get().equals(entry) || beasts().findAny().isEmpty())) {
                entry = now.get();
                Giant giant = Feast.around(farthest).get(i);
                double angle = (i + random.nextDouble(0.3)) * Math.PI * 2 / beasts.length;
                beasts[i] = new Beast(giants, world, giant, Swim.around(giant, entry.spot(), angle, random), random);
            }
        }
    }

    /** The farthest islands of the players who are near. */
    private List<Island> around(World world, Almanac.Entry event) {
        return world.getPlayers().stream()
                .filter(player -> event.away(player.getX(), player.getZ()) < Occasions.NEAR)
                .map(this::farthest)
                .flatMap(Optional::stream)
                .toList();
    }

    private Optional<Island> farthest(Player player) {
        return game.journal(player).map(Journal::farthest);
    }

    private void remove(int place) {
        beasts[place].clear();
        beasts[place] = null;
    }

    void close() {
        beasts().forEach(Beast::clear);
        Arrays.fill(beasts, null);
    }
}
