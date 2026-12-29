package pl.mchosting.server.lowisko;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.joml.Matrix4f;

/** The two boards on the market of a settlement: whose aquarium earns the most, and what happens next on the sea. */
final class Boards implements Part {

    /** Ticks between two looks at what is new. */
    private static final int PACE = 100;

    private static final int BEST = 5;

    /** Looks at the left board before its next page. */
    private static final int PAGE = 3;

    /** From the middle of a board to the front of its planks. */
    private static final double FRONT = 0.56;

    private record Pair(TextDisplay left, TextDisplay right) {
        private boolean dead() {
            return left.isDead() || right.isDead();
        }

        private void remove() {
            left.remove();
            right.remove();
        }
    }

    private final LowiskoPlugin game;
    private final Map<Integer, Pair> pairs = new HashMap<>();
    private World world;

    Boards(LowiskoPlugin game) {
        this.game = game;
    }

    @Override
    public void open(World opened) {
        world = opened;
    }

    @Override
    public void tick() {
        if (world == null || game.getServer().getCurrentTick() % PACE != 0) {
            return;
        }
        Map<Integer, Integer> crowd = new HashMap<>();
        for (Player player : world.getPlayers()) {
            if (Lagoon.here(player.getX())) {
                crowd.merge(Lagoon.number(player.getX()), 1, Integer::sum);
            }
        }
        pairs.entrySet().removeIf(entry -> {
            boolean gone =
                    !crowd.containsKey(entry.getKey()) || entry.getValue().dead();
            if (gone) {
                entry.getValue().remove();
            }
            return gone;
        });
        for (int settlement : crowd.keySet()) {
            Location left = board(settlement, -Square.BOARD);
            Location right = board(settlement, Square.BOARD);
            if (!world.isChunkLoaded(left.getBlockX() >> 4, left.getBlockZ() >> 4)
                    || !world.isChunkLoaded(right.getBlockX() >> 4, right.getBlockZ() >> 4)) {
                continue;
            }
            Pair pair = pairs.computeIfAbsent(settlement, key -> new Pair(sign(left), sign(right)));
            pair.left.text(page());
            pair.right.text(Texts.text(news(crowd.get(settlement))));
        }
    }

    private Location board(int settlement, int x) {
        return new Location(
                world, Lagoon.middle(settlement) + x + 0.5, Harbour.DECK + 2.25, Square.BOARD_ROW + 0.5 + FRONT, 0, 0);
    }

    private TextDisplay sign(Location at) {
        return world.spawn(at, TextDisplay.class, sign -> {
            sign.setPersistent(false);
            sign.setBillboard(Display.Billboard.FIXED);
            sign.setBrightness(new Display.Brightness(15, 15));
            sign.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            sign.setLineWidth(400);
            sign.setShadowed(true);
            sign.setViewRange(0.9f);
            sign.setTransformationMatrix(new Matrix4f().scale(1.35f));
        });
    }

    /** The left board turns its pages: the aquariums, the haul of the week, the great moments. */
    private Component page() {
        return switch (game.getServer().getCurrentTick() / (PACE * PAGE) % 3) {
            case 0 -> best(game.homes().hosts());
            case 1 -> game.gazette().haul();
            default -> game.gazette().moments();
        };
    }

    /** The houses that earn the most, the best first. */
    static Component best(List<Tenant> hosts) {
        List<Tenant> first = hosts.stream()
                .filter(host -> Aquarium.rate(host.home) > 0)
                .sorted(Comparator.comparingLong((Tenant host) -> -Aquarium.rate(host.home))
                        .thenComparing(host -> host.name))
                .limit(BEST)
                .toList();
        List<Component> lines = new ArrayList<>();
        lines.add(Texts.text("<#ffd36b><b>Najlepsze akwaria"));
        for (int i = 0; i < BEST; i++) {
            if (i >= first.size()) {
                lines.add(Texts.text("<#aeb9c7>" + (i + 1) + ". miejsce czeka"));
                continue;
            }
            Tenant host = first.get(i);
            lines.add(Texts.text(
                    (i == 0 ? "<#ffc93c>★ " : "<white>") + (i + 1) + ". <nick> <#8fe9ff>"
                            + Aquarium.shown(Aquarium.rate(host.home)) + " na s",
                    Placeholder.unparsed("nick", host.name)));
        }
        return Component.join(JoinConfiguration.newlines(), lines);
    }

    /** @param here players in the settlement */
    private String news(int here) {
        long ahead = (game.occasions().clock() - System.currentTimeMillis()) / 1000;
        long second = game.occasions().clock() / 1000;
        Almanac.Entry next = Almanac.next(second);
        String when = next.on(second)
                ? "<#8dff6b>trwa teraz!"
                : "<white>o " + Notices.CLOCK.format(Instant.ofEpochSecond(next.begins() - ahead));
        return "<#8fe9ff><b>Co słychać na morzu</b>\n"
                + String.format("<#%06x>★ %s ", next.occasion().colour, next.occasion().label) + when
                + "\n<white>" + next.spot().where()
                + "\n \n<#ffd36b>W osadzie teraz: <white>" + here
                + "\n<#ffd36b>Twój dom: <yellow>/lowisko dom";
    }

    @Override
    public void close() {
        pairs.values().forEach(Pair::remove);
        pairs.clear();
    }
}
