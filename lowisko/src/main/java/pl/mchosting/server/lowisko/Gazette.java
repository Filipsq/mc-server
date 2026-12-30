package pl.mchosting.server.lowisko;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.Level;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * What players have in common although they come at different hours: the {@link Chronicle} of great moments and the haul of
 * the week ({@link Together}). Both are read from the disk and written to it beside the main thread.
 */
final class Gazette implements Part {

    /** Ticks between two looks at what a player has reached. */
    private static final int LOOK = 100;

    private static final int SAVE = 20 * 120;

    /** Lines for somebody who comes back. */
    private static final int LINES = 3;

    /** What was true of a player at the last look; what is more now has just happened. */
    private record Reached(Island farthest, int stage, int giants, int golds) {}

    private final LowiskoPlugin game;
    private final Chronicle chronicle = new Chronicle();
    private final Together together = new Together();
    private final Map<UUID, Reached> reached = new HashMap<>();
    private final Object disk = new Object();
    private boolean ready;
    private int now;

    Gazette(LowiskoPlugin game) {
        this.game = game;
    }

    private Path file(String name) {
        return game.getDataFolder().toPath().resolve(name);
    }

    @Override
    public void open(World world) {
        game.getServer().getScheduler().runTaskAsynchronously(game, () -> {
            Optional<String> moments = read(file("kronika.json"));
            Optional<String> haul = read(file("polow.json"));
            if (game.isEnabled()) {
                game.getServer().getScheduler().runTask(game, () -> {
                    moments.ifPresent(text -> restore(text, chronicle::restore));
                    haul.ifPresent(text -> restore(text, together::restore));
                    ready = true;
                });
            }
        });
    }

    private Optional<String> read(Path file) {
        synchronized (disk) {
            try {
                return Files.exists(file) ? Optional.of(Files.readString(file)) : Optional.empty();
            } catch (IOException e) {
                game.getLogger().log(Level.WARNING, "Nie udało się przeczytać " + file, e);
                return Optional.empty();
            }
        }
    }

    private void restore(String text, Consumer<String> into) {
        try {
            into.accept(text);
        } catch (RuntimeException e) {
            // Nobody loses anything of their own: it fills itself again while people play.
            game.getLogger().log(Level.WARNING, "Kronika albo połów tygodnia były uszkodzone, zaczynam nowe", e);
        }
    }

    private static long second() {
        return System.currentTimeMillis() / 1000;
    }

    private Reached look(Player player, Journal journal) {
        int golds = 0;
        for (Track track : Track.values()) {
            List<RaceRecords.Entry> table = game.races().records().of(track);
            if (!table.isEmpty() && table.getFirst().id().equals(player.getUniqueId())) {
                golds |= 1 << track.ordinal();
            }
        }
        return new Reached(journal.farthest(), journal.home.stage, journal.giants.size(), golds);
    }

    @Override
    public void join(Player player, Journal journal) {
        UUID id = player.getUniqueId();
        reached.put(id, look(player, journal));
        long second = second();
        chronicle.away(id, second).ifPresent(time -> tell(player, time, chronicle.since(id, second - time, LINES)));
        chronicle.sees(id, second);
    }

    /** Says nothing when nothing has happened: an empty sea is no news. */
    private static void tell(Player player, long time, List<Chronicle.Entry> moments) {
        if (moments.isEmpty()) {
            return;
        }
        List<Component> lines = new ArrayList<>();
        lines.add(Texts.text("<#8fe9ff><b>Co słychać na morzu</b> <gray>(" + Chronicle.length(time) + " przerwy)"));
        moments.forEach(entry -> lines.add(line(entry)));
        player.sendMessage(Component.join(JoinConfiguration.newlines(), lines));
    }

    static Component line(Chronicle.Entry entry) {
        return Texts.text(
                String.format("<#%06x>★ <white><imie></white> <gray>·</gray> <what>", entry.kind().colour),
                Placeholder.unparsed("imie", entry.name()),
                Placeholder.unparsed("what", entry.what()));
    }

    /** A fish is out of the water. */
    void caught(Player player, Catch fish) {
        Chronicle.of(fish).ifPresent(kind -> note(player, kind, fish(kind, fish)));
        if (ready && together.caught(player.getUniqueId(), player.getName(), Races.today())) {
            var words = Texts.text("<#6beb6b>★ <b>Połów tygodnia gotowy!</b> <white>Wspólnie mamy "
                    + Words.fish(together.sum()) + ". Nagrodę dostaje każdy, kto pomaga.");
            game.getServer().getOnlinePlayers().stream()
                    .filter(one -> game.isPlaying(one.getUniqueId()))
                    .forEach(one -> game.cheers().news(one, () -> words));
        }
    }

    static String fish(Chronicle.Kind kind, Catch fish) {
        String name = Species.label(fish.species());
        return kind == Chronicle.Kind.POTWOR
                ? "Potwór: " + name + " " + Fish.weight(fish.grams() / 1000.0)
                : fish.rarity().label + ": " + name;
    }

    private void note(Player player, Chronicle.Kind kind, String what) {
        chronicle.add(new Chronicle.Entry(second(), player.getUniqueId(), player.getName(), kind, what));
    }

    @Override
    public void tick(Player player, Journal journal) {
        UUID id = player.getUniqueId();
        if ((now + player.getEntityId()) % LOOK != 0) {
            return;
        }
        chronicle.sees(id, second());
        if (game.rehearses(player)) {
            return; // nobody has to hear of a trial, and a prize would be gone with it
        }
        Reached before = reached.get(id);
        Reached after = look(player, journal);
        reached.put(id, after);
        if (before != null) {
            compare(player, before, after);
        }
        // Not in the middle of a fight: it waits for the next look.
        if (ready && !game.angler(player).filter(Angler::busy).isPresent() && together.claim(id)) {
            long shells = Together.pays(journal);
            journal.purse = journal.purse.plus(shells);
            game.save(player);
            // At once: if the server fell now, nobody would get it twice.
            save(task -> game.getServer().getScheduler().runTaskAsynchronously(game, task));
            game.cheers()
                    .say(
                            player,
                            "<#ffc93c><b>+" + Words.shells(shells),
                            "<white>Nagroda za połów tygodnia",
                            70,
                            Cheers.Size.BIG);
        }
    }

    private void compare(Player player, Reached before, Reached after) {
        if (after.farthest.worth > before.farthest.worth) {
            note(player, Chronicle.Kind.WYSPA, "nowa wyspa: " + after.farthest.label);
        }
        if (after.stage > before.stage) {
            note(player, Chronicle.Kind.DOM, "dom: " + Stage.of(after.stage).label);
        }
        if (after.giants > before.giants) {
            note(player, Chronicle.Kind.WIELKA, "wielkie ryby w albumie: " + after.giants);
        }
        for (Track track : Track.values()) {
            int bit = 1 << track.ordinal();
            if ((after.golds & bit) != 0 && (before.golds & bit) == 0) {
                note(player, Chronicle.Kind.WYSCIG, "rekord trasy " + track.label);
            }
        }
    }

    @Override
    public void tick() {
        now++;
        if (ready && now % SAVE == 0) {
            together.turn(Races.today());
            save(task -> game.getServer().getScheduler().runTaskAsynchronously(game, task));
        }
    }

    @Override
    public void leave(Player player) {
        reached.remove(player.getUniqueId());
        chronicle.sees(player.getUniqueId(), second());
    }

    private void save(Consumer<Runnable> how) {
        save(how, "kronika", chronicle::write);
        save(how, "polow", together::write);
    }

    private void save(Consumer<Runnable> how, String name, Supplier<Optional<String>> text) {
        text.get().ifPresent(words -> how.accept(() -> write(name, words)));
    }

    private void write(String name, String text) {
        Path file = file(name + ".json");
        synchronized (disk) {
            try {
                Files.createDirectories(file.getParent());
                Path temp = file(name + ".tmp");
                Files.writeString(temp, text);
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException e) {
                game.getLogger().log(Level.WARNING, "Nie udało się zapisać " + file, e);
            }
        }
    }

    @Override
    public void close() {
        // The server stops: nobody waits for this thread any more. Without the old files new ones would replace them.
        if (ready) {
            save(Runnable::run);
        }
    }

    /** The haul of the week on the board: seven lines, none wider than its planks. */
    Component haul() {
        return haul(together);
    }

    static Component haul(Together together) {
        List<Component> lines = new ArrayList<>();
        lines.add(Texts.text("<#6beb6b><b>Połów tygodnia"));
        lines.add(Texts.text(
                together.done()
                        ? "<#ffc93c>★ Gotowy! <white>" + Words.fish(together.sum())
                        : "<white>" + together.sum() + " z " + together.goal() + " ryb"));
        lines.add(Component.empty());
        List<Together.Share> best = together.best(4);
        if (best.isEmpty()) {
            lines.add(Texts.text("<#aeb9c7>Pierwsza ryba czeka"));
        }
        for (Together.Share share : best) {
            lines.add(Texts.text("<white><nick> <#8fe9ff>" + share.fish(), Placeholder.unparsed("nick", share.name())));
        }
        return Component.join(JoinConfiguration.newlines(), lines);
    }

    /** The last moments on the board, each in two lines so that long names have room. */
    Component moments() {
        return moments(chronicle.newest(3));
    }

    static Component moments(List<Chronicle.Entry> newest) {
        List<Component> lines = new ArrayList<>();
        lines.add(Texts.text("<#8fe9ff><b>Kronika morza"));
        if (newest.isEmpty()) {
            lines.add(Texts.text("<#aeb9c7>Tu będą wielkie chwile"));
        }
        for (Chronicle.Entry entry : newest) {
            lines.add(Texts.text(
                    String.format("<#%06x>★ <white><nick>", entry.kind().colour),
                    Placeholder.unparsed("nick", entry.name())));
            lines.add(Texts.text("<#c9d6e6><what>", Placeholder.unparsed("what", entry.what())));
        }
        return Component.join(JoinConfiguration.newlines(), lines);
    }
}
