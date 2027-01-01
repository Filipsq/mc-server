package pl.mchosting.server.lowisko;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import pl.mchosting.server.api.UnderConstruction;

/**
 * {@link Groundbait} in the hand and on the water: who throws it where and which {@link Patch} lies at a place. What it does
 * for a float is in {@link Grounds}.
 */
final class Groundbaits implements Part {

    /** Players this near see a circle. */
    private static final double SEEN = 120;

    /** Ticks between two looks at who is near and what is in the hands. */
    private static final int LOOK = 10;

    /** While more than this part of its time is left, a circle needs no new groundbait of the same kind. */
    private static final double FRESH = 0.25;

    /** With fewer seconds left nobody has to come back to a circle. */
    private static final int WORTH = 20;

    /** The first circles explain what to do now. */
    private static final int LESSONS = 2;

    private final LowiskoPlugin game;

    /** A circle and what is shown of it, null while nobody is near. */
    private static final class Circle {
        private final Patch patch;
        private Scenery scenery;

        Circle(Patch patch) {
            this.patch = patch;
        }

        void hide() {
            if (scenery != null) {
                scenery.remove();
                scenery = null;
            }
        }
    }

    /** Everybody can have one circle that calls fish, and one that calms them. */
    private record Whose(UUID owner, boolean calms) {}

    private final Map<Whose, Circle> circles = new HashMap<>();

    /** What is in the air or on its way over the water, one for every player. */
    private final Map<UUID, Flight> flights = new HashMap<>();

    /** What lies in the slot now, to see when it has to change. */
    private final Map<UUID, List<Object>> shown = new HashMap<>();

    private World world;
    private int now;

    Groundbaits(LowiskoPlugin game) {
        this.game = game;
    }

    @Override
    public void open(World opened) {
        world = opened;
    }

    /** The best groundbait that calls fish to a place. */
    Optional<Patch> at(double x, double z) {
        return over(x, z, false);
    }

    /** The best groundbait that calms the fish at a place. */
    Optional<Patch> calm(double x, double z) {
        return over(x, z, true);
    }

    private Optional<Patch> over(double x, double z, boolean calms) {
        return circles.values().stream()
                .map(circle -> circle.patch)
                .filter(patch -> patch.kind().calms() == calms && patch.over(x, z))
                .max(Comparator.comparing(Patch::kind));
    }

    /** The circle of a player, if it is still worth sailing to it; of two the one that calls fish. */
    Optional<Patch> own(UUID owner) {
        return circle(owner, false)
                .filter(patch -> patch.left(now) >= WORTH)
                .or(() -> circle(owner, true).filter(patch -> patch.left(now) >= WORTH));
    }

    private Optional<Patch> circle(UUID owner, boolean calms) {
        return Optional.ofNullable(circles.get(new Whose(owner, calms))).map(circle -> circle.patch);
    }

    /** Seconds until a circle is gone. */
    int left(Patch patch) {
        return patch.left(now);
    }

    // ---------------------------------------------------------------- every tick

    @Override
    public void tick() {
        now++;
        flights.entrySet().removeIf(entry -> !entry.getValue().tick());
        circles.entrySet().removeIf(entry -> {
            Circle circle = entry.getValue();
            if (now >= circle.patch.ends()) {
                circle.hide();
                return true;
            }
            if (now % LOOK == 0) {
                look(circle);
            }
            if (circle.scenery != null) {
                circle.scenery.tick(now - circle.patch.begins());
            }
            return false;
        });
    }

    private void look(Circle circle) {
        Patch patch = circle.patch;
        boolean seen = world.getPlayers().stream().anyMatch(player -> patch.away(player.getX(), player.getZ()) < SEEN);
        if (!seen) {
            circle.hide();
        } else if (circle.scenery == null) {
            circle.scenery = Scenery.of(game, world, patch.x(), patch.z(), new BaitAct(patch));
        }
    }

    /** It has reached the water. */
    void land(UUID owner, Groundbait kind, Thrower thrower, double x, double z) {
        Circle circle = new Circle(Patch.of(owner, kind, thrower, x, z, now));
        Circle old = circles.put(new Whose(owner, kind.calms()), circle);
        if (old != null) {
            old.hide();
        }
        look(circle);
        Player player = game.getServer().getPlayer(owner);
        Journal journal = player == null ? null : game.journal(player).orElse(null);
        if (journal == null) {
            return;
        }
        if (journal.pantry.thrown <= LESSONS) {
            game.cheers().word(player, "", "<white>Teraz rzuć wędkę <yellow><b>w to kółko", 60);
        }
        tell(player, kind.coloured() + "<white>: jeszcze " + clock(thrower.seconds) + ". Kolegom w kółku też pomaga!");
        Tasks.settle(journal).forEach(prize -> game.cheers().prize(player, prize));
    }

    // ---------------------------------------------------------------- in the hand

    @Override
    public void tick(Player player, Journal journal) {
        if ((now + player.getEntityId()) % LOOK != 0 && shown.containsKey(player.getUniqueId())) {
            return;
        }
        Pantry pantry = journal.pantry;
        // Who has never had any does not need to wonder what this is.
        boolean known = !pantry.empty() || pantry.thrown > 0;
        List<Object> look = List.of(known, pantry.chosen, pantry.left(pantry.chosen), pantry.thrower);
        List<Object> before = shown.put(player.getUniqueId(), look);
        if (!look.equals(before) && (known || before != null)) {
            player.getInventory().setItem(Hotbar.BAIT, known ? item(pantry) : null);
        }
    }

    @Override
    public void leave(Player player) {
        shown.remove(player.getUniqueId());
        Flight flight = flights.remove(player.getUniqueId());
        if (flight != null) {
            flight.remove();
        }
    }

    private ItemStack item(Pantry pantry) {
        Groundbait kind = pantry.chosen;
        int left = pantry.left(kind);
        ItemStack item = plain(kind);
        item.setAmount(Math.clamp(left, 1, Pantry.MOST));
        item.editMeta(meta -> {
            meta.customName(Texts.item(kind.coloured() + " <white>" + (left == 0 ? "(pusto)" : "× " + left)));
            List<String> lore = new ArrayList<>();
            lore.add(works(kind));
            lore.add(
                    "<gray>Rzucasz: <white>" + pantry.thrower.label + "<gray>, do " + pantry.thrower.reach + " kratek");
            lore.add("");
            lore.add("<yellow>Prawy przycisk<white>: rzuć na wodę, " + Coast.SMALL + " kratek od brzegu");
            lore.add("<yellow>Lewy przycisk<white>: zmień zanętę");
            lore.add("<yellow>Kliknij ją w ekwipunku<white>: wszystkie zanęty");
            lore.add("<gray>Nową kupisz u wędkarza albo rybaka.");
            meta.lore(lore.stream().map(Texts::item).toList());
        });
        return item;
    }

    /** One of a kind, as it looks in the hand and in the air. */
    ItemStack plain(Groundbait kind) {
        ItemStack item = ItemStack.of(material(kind));
        item.editMeta(meta -> {
            meta.setMaxStackSize(Pantry.MOST);
            if (game.getServer().isResourcePackRequired()) {
                meta.setItemModel(new NamespacedKey("mchosting", "lowisko/zaneta_" + kind.id()));
            }
        });
        return item;
    }

    /** What stands for it without the pack; nothing that does something by itself when it is used. */
    static Material material(Groundbait kind) {
        return switch (kind) {
            case OKRUSZKI -> Material.WHEAT;
            case KONFETTI -> Material.GOLD_NUGGET;
            case MGIELKA -> Material.PINK_DYE;
            case KULE -> Material.CLAY_BALL;
            case HALIBUT -> Material.PRISMARINE_CRYSTALS;
            case MELISA -> Material.LIME_DYE;
        };
    }

    /** What a kind does, in one line. */
    static String works(Groundbait kind) {
        if (kind.calms()) {
            return "<gray>Siła <#6beb6b>+" + kind.calm + "</#6beb6b> w walce z każdą dużą rybą";
        }
        return "<gray>Szczęście <#6beb6b>+" + kind.luck + "%</#6beb6b>"
                + (kind.speed == 0 ? "" : "  Szybkość <#8fe9ff>+" + kind.speed + "%</#8fe9ff>")
                + (kind.heft == 0 ? "" : "  Duże ryby <#ffb45c>+" + kind.heft + "%</#ffb45c>");
    }

    /** "2:30". */
    static String clock(int seconds) {
        return seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
    }

    @Override
    public boolean hit(Player player, Journal journal, int slot) {
        if (slot != Hotbar.BAIT) {
            return false;
        }
        if (journal.pantry.turn()) {
            Sounds.rod(player);
            tell(player, "<white>W ręce: " + journal.pantry.chosen.coloured());
        } else if (!journal.pantry.empty()) {
            tell(player, "<yellow>To Twoja jedyna zanęta. <white>Inne kupisz u wędkarza albo rybaka.");
        }
        return true;
    }

    @Override
    public boolean click(Player player, Journal journal, int slot) {
        if (slot != Hotbar.BAIT) {
            return false;
        }
        UUID id = player.getUniqueId();
        if (!flights.containsKey(id) && game.angler(player).filter(Angler::busy).isEmpty()) {
            cast(player, journal).ifPresent(why -> tell(player, why));
        }
        return true;
    }

    /** Throws one circle, or says why not. */
    private Optional<String> cast(Player player, Journal journal) {
        Pantry pantry = journal.pantry;
        Thrower thrower = pantry.thrower;
        if (game.boats().below(player)) {
            return Optional.of("<#8fe9ff>Zanętę rzuca się z góry. <white>Najpierw wypłyń.");
        }
        if (!pantry.ready()) {
            return Optional.of(
                    pantry.left(pantry.chosen) == 0
                            ? "<yellow>Nie masz zanęty. <white>Kupisz ją u wędkarza albo rybaka."
                            : "<yellow>" + thrower.label + " bierze " + thrower.portions + " porcje naraz.");
        }
        Location eye = player.getEyeLocation();
        Hull.Land land = game.boats().land();
        Optional<Aim.Spot> aim = Aim.at(
                eye.getX(), eye.getZ(), eye.getY() - Vessel.WATER, eye.getYaw(), eye.getPitch(), thrower.reach, land);
        if (aim.isEmpty()) {
            return Optional.of("<yellow>Zanętę rzuca się na wodę.");
        }
        Aim.Spot spot = aim.get();
        if (game.reach(spot.x(), spot.z()) == Reach.BRZEG) {
            int more = Lagoon.here(spot.x()) ? 0 : Coast.farther(spot.x(), spot.z());
            return Optional.of("<yellow>Za blisko brzegu. <white>"
                    + (more == 0 ? "Rzuć zanętę na otwartym morzu!" : "Rzuć ją " + Coast.blocks(more) + " dalej!"));
        }
        Optional<Patch> own = circle(player.getUniqueId(), pantry.chosen.calms())
                .filter(patch -> patch.over(spot.x(), spot.z())
                        && patch.kind().compareTo(pantry.chosen) >= 0
                        && patch.left(now) > FRESH * thrower.seconds);
        if (own.isPresent()) {
            return Optional.of("<yellow>Tu zanęta jeszcze działa: <white>" + clock(left(own.get())) + ". Rzuć wędkę!");
        }
        Groundbait kind = pantry.chosen;
        pantry.take();
        game.save(player);
        Flight flight = thrower == Thrower.LODKA
                ? new BaitBoat(game, player, kind, Aim.launch(eye.getX(), eye.getZ(), spot, land), spot)
                : new Toss(game, player, kind, thrower, spot);
        flights.put(player.getUniqueId(), flight);
        player.setCooldown(material(kind), flight.takes());
        return Optional.empty();
    }

    /** Something with groundbait that is on its way. */
    interface Flight {

        /** False when it is over. */
        boolean tick();

        void remove();

        /** About how many ticks it takes. */
        int takes();
    }

    private void tell(Player player, String words) {
        game.boats().tell(player, words);
    }

    @Override
    public void close() {
        circles.values().forEach(Circle::hide);
        circles.clear();
        flights.values().forEach(Flight::remove);
        flights.clear();
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> commands() {
        return List.of(Commands.literal("zaneta")
                .requires(source -> source.getSender().hasPermission(UnderConstruction.ENTER))
                .executes(context -> {
                    if (context.getSource().getExecutor() instanceof Player player) {
                        game.journal(player).ifPresent(journal -> {
                            for (Groundbait kind : Groundbait.values()) {
                                journal.pantry.add(kind, 2 * Pantry.PACK);
                            }
                            journal.pantry.throwers.addAll(List.of(Thrower.values()));
                            journal.pantry.thrower = Thrower.LODKA;
                            player.sendMessage(
                                    Texts.text(
                                            "<green>Masz wszystkie zanęty i łódkę zanętową. <white>Inny sprzęt wybierzesz u wędkarza."));
                        });
                    }
                    return 1;
                }));
    }
}
