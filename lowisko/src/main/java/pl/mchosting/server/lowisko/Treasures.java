package pl.mchosting.server.lowisko;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BiConsumer;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import pl.mchosting.server.api.UnderConstruction;

/**
 * Maps, what is buried on the islands and what players dig up there; see {@link Hoard} and {@link Loot}. The maps lie in the
 * same slot as the map of the sea: a click turns to the next one, and on the X it digs.
 */
final class Treasures implements Part {

    /** Blocks from the X at which one can dig, over the ground and up or down. */
    static final double REACH = 2.5;

    private static final double HIGH = 2;

    /** Strokes with the shovel until the chest is there. */
    static final int STROKES = 6;

    /** Ticks between two strokes while the button is held, and between two turns of the maps. */
    private static final int STROKE = 6;

    private static final int TURN = 5;

    /** After so many ticks without a stroke the ground falls back into the hole. */
    private static final int TIRED = 200;

    private static final int LOOK = 10;

    /** How near is warm and hot, in blocks. */
    private static final double WARM = 32;

    private static final double HOT = 12;

    /** One player with their maps. */
    private static final class Digger {
        /** 0 is the map of the sea, 1 to 3 are treasure maps. */
        private int page;

        /** The maps the item in the hotbar was made for. */
        private List<Spot> maps = List.of();

        private Spot spot;
        private int strokes;
        private int struck;
        private int clicked;
        private DigShow show;
    }

    private final LowiskoPlugin game;
    private final TreasureMaps maps;
    private final Map<UUID, Digger> diggers = new HashMap<>();
    private int now;

    Treasures(LowiskoPlugin game) {
        this.game = game;
        this.maps = new TreasureMaps(game);
    }

    @Override
    public void open(World world) {
        maps.open(world);
    }

    /** The pictures of all maps are ready. */
    void drawn(Map<Spot, byte[]> pictures) {
        maps.drawn(pictures);
    }

    @Override
    public void join(Player player, Journal journal) {
        Digger digger = new Digger();
        diggers.put(player.getUniqueId(), digger);
        show(player, journal, digger);
        // Some had all treasures before there was a ship for them.
        ship(player, journal);
    }

    private void ship(Player player, Journal journal) {
        if (!Loot.ship(journal)) {
            return;
        }
        game.save(player);
        game.cheers()
                .say(
                        player,
                        "<#ffc93c><b>" + Boat.PIRACKI.label,
                        "<white>Masz wszystkie skarby: okręt jest Twój!",
                        110,
                        Cheers.Size.HUGE);
    }

    @Override
    public void leave(Player player) {
        Digger digger = diggers.remove(player.getUniqueId());
        if (digger != null && digger.show != null) {
            digger.show.remove();
        }
        if (diggers.isEmpty()) {
            maps.forget();
        }
    }

    /** The player pulled a bottle with a map out of the water. */
    void bottle(Player player, Journal journal) {
        Optional<Spot> spot = Loot.map(journal, ThreadLocalRandom.current());
        String inside;
        if (spot.isPresent()) {
            String island = spot.get().island().label;
            inside = "<white>Skarb leży tutaj: <#ffb35c>" + island;
            player.sendMessage(
                    Texts.text(
                            "<#ffb35c>Masz mapę skarbu: <white>" + island
                                    + "</white>.</#ffb35c> <gray>Weź mapę do ręki i <yellow>kliknij prawym</yellow>, żeby ją obejrzeć."));
        } else {
            long shells = Loot.worth(journal, Loot.SPARE);
            journal.purse = journal.purse.plus(shells);
            inside = "<#ffc93c>+" + Words.shells(shells) + "<white>, bo masz już trzy mapy";
        }
        game.cheers().now(player, "<gradient:#ffe27a:#ff9a3c><b>Butelka z mapą!", inside, 90, Cheers.Size.HUGE);
        game.save(player);
    }

    /** Shows all treasures, found or not; the last tab of the album opens it too. */
    void collection(Player player, Journal journal) {
        new RelicWindow(game, player, journal, null).open();
    }

    /** Puts the map the player looks at into the hotbar. */
    private void show(Player player, Journal journal, Digger digger) {
        List<Spot> own = journal.hoard.maps;
        digger.page = Math.min(digger.page, own.size());
        digger.maps = List.copyOf(own);
        ItemStack item;
        if (digger.page > 0) {
            item = maps.item(own.get(digger.page - 1), digger.page - 1, own.size());
        } else {
            item = game.chart().item(journal);
            if (!own.isEmpty()) {
                item.editMeta(meta -> meta.lore(List.of(
                        Texts.item("<gray>Mapy skarbów: <#ffb35c>" + own.size() + " z " + Hoard.MAPS),
                        Texts.item("<yellow>Kliknij prawym</yellow><gray>, żeby je obejrzeć."),
                        Chart.hint(journal))));
            }
        }
        player.getInventory().setItem(Hotbar.MAP, item);
    }

    /** The words on the map have changed. */
    void again(Player player, Journal journal) {
        Digger digger = diggers.get(player.getUniqueId());
        if (digger != null) {
            show(player, journal, digger);
        }
    }

    @Override
    public boolean click(Player player, Journal journal, int slot) {
        if (slot != Hotbar.MAP) {
            return false;
        }
        Digger digger = diggers.get(player.getUniqueId());
        if (digger == null || digger.show != null && digger.show.opened()) {
            return true;
        }
        // One press can come in as several clicks, and a held button repeats them.
        boolean held = now - digger.clicked < TURN;
        digger.clicked = now;
        if (digger.page > 0 && onSpot(player, digger.maps.get(digger.page - 1))) {
            dig(player, journal, digger, digger.maps.get(digger.page - 1));
        } else if (!held) {
            turn(player, journal, digger);
        }
        return true;
    }

    private void turn(Player player, Journal journal, Digger digger) {
        int all = journal.hoard.maps.size();
        if (all == 0) {
            game.boats()
                    .tell(
                            player,
                            "<#ffb35c>Mapy skarbów</#ffb35c> <gray>pływają w butelkach na eventach, a drogo sprzedaje je Pirat na tratwie");
            return;
        }
        digger.page = (digger.page + 1) % (all + 1);
        show(player, journal, digger);
        player.playSound(player, Sound.ITEM_BOOK_PAGE_TURN, SoundCategory.PLAYERS, 0.7f, 1.1f);
        if (digger.page == 0) {
            game.boats().tell(player, "<#ffc93c>Mapa morza");
        } else {
            guide(player, digger.maps.get(digger.page - 1), 0);
        }
    }

    private boolean onSpot(Player player, Spot spot) {
        return spot.away(player.getX(), player.getZ()) <= REACH
                && Math.abs(player.getY() - spot.y()) <= HIGH
                && !game.boats().aboard(player);
    }

    private void dig(Player player, Journal journal, Digger digger, Spot spot) {
        if (now - digger.struck < STROKE) {
            return;
        }
        digger.struck = now;
        if (digger.show == null || digger.spot != spot) {
            stop(digger);
            digger.spot = spot;
            digger.show = new DigShow(game, player, spot);
        }
        digger.strokes++;
        digger.show.stroke(digger.strokes);
        guide(player, spot, digger.strokes);
        if (digger.strokes < STROKES) {
            return;
        }
        // What was in the chest belongs to the player from now on, even if they leave before it opens.
        Loot.dig(journal, spot, ThreadLocalRandom.current()).ifPresent(found -> {
            game.save(player);
            // The chest opens first, then the other news may come.
            game.cheers().hush(player, DigShow.CARD);
            digger.show.open(found);
            game.practise(player, found.practice());
            news(player, journal, found);
        });
        digger.page = 0;
        digger.strokes = 0;
        show(player, journal, digger);
    }

    private void news(Player player, Journal journal, Loot.Found found) {
        found.four()
                .ifPresent(island -> game.cheers()
                        .say(
                                player,
                                String.format("<#%06x><b>Komplet skarbów!", island.colour),
                                "<white>" + island.label + " <#ffc93c>+" + Words.shells(Loot.worth(journal, Loot.FOUR)),
                                80,
                                Cheers.Size.HUGE));
        if (found.all()) {
            game.cheers()
                    .say(
                            player,
                            "<#ffc93c><b>Komplet skarbów!",
                            "<white>Tytuł: " + Loot.TITLE + " <#ffc93c>+" + Words.shells(Loot.worth(journal, Loot.ALL)),
                            110,
                            Cheers.Size.HUGE);
            ship(player, journal);
        }
    }

    private static void stop(Digger digger) {
        if (digger.show != null) {
            digger.show.remove();
            digger.show = null;
        }
        digger.strokes = 0;
    }

    /** Cold, warm, hot: the only help besides the map itself. */
    private void guide(Player player, Spot spot, int strokes) {
        game.boats().tell(player, words(spot, player.getX(), player.getY(), player.getZ(), strokes));
    }

    static String words(Spot spot, double x, double y, double z, int strokes) {
        double away = spot.away(x, z);
        if (Sea.zone(x, z) != spot.island() || Sea.open(x, z) || Lagoon.here(x)) {
            return "<gray>Ten skarb leży tutaj: <white>" + spot.island().label;
        }
        if (away > WARM) {
            return "<#8fd0ff>Zimno";
        }
        if (away > HOT) {
            return "<#ffc93c>Ciepło";
        }
        if (away > REACH) {
            return "<#ff7a3c><b>Gorąco!";
        }
        if (Math.abs(y - spot.y()) > HIGH) {
            return "<#ff7a3c><b>Gorąco!</b> <white>Szukaj " + (y > spot.y() ? "niżej" : "wyżej");
        }
        return "<#ffe04a><b>Kop!</b> <white>Klikaj prawym <#ffb35c>" + "■".repeat(strokes) + "<dark_gray>"
                + "■".repeat(STROKES - strokes);
    }

    @Override
    public void tick() {
        now++;
    }

    @Override
    public void tick(Player player, Journal journal) {
        Digger digger = diggers.get(player.getUniqueId());
        if (digger == null) {
            return;
        }
        if (!digger.maps.equals(journal.hoard.maps)) {
            show(player, journal, digger);
        }
        if (digger.show != null) {
            if (!digger.show.opened() && (now - digger.struck > TIRED || !onSpot(player, digger.spot))) {
                stop(digger);
            } else if (!digger.show.tick()) {
                digger.show = null;
            }
        }
        boolean looks = player.getInventory().getHeldItemSlot() == Hotbar.MAP && digger.page > 0;
        if (looks && digger.show == null && now % LOOK == 0 && now - digger.clicked > LOOK) {
            guide(player, digger.maps.get(digger.page - 1), 0);
        }
    }

    @Override
    public List<LiteralArgumentBuilder<CommandSourceStack>> commands() {
        return List.of(
                Commands.literal("skarby").executes(context -> with(context.getSource(), this::collection)),
                Commands.literal("mapa")
                        .requires(source -> source.getSender().hasPermission(UnderConstruction.ENTER))
                        .executes(context -> with(context.getSource(), this::bottle))
                        .then(Commands.literal("zaprowadz")
                                .executes(context -> with(context.getSource(), this::lead))));
    }

    private int with(CommandSourceStack source, BiConsumer<Player, Journal> work) {
        if (source.getExecutor() instanceof Player player) {
            game.journal(player)
                    .ifPresentOrElse(
                            journal -> work.accept(player, journal),
                            () -> player.sendMessage(Texts.text("<red>Najpierw wejdź na łowisko: <yellow>/lowisko")));
        }
        return 1;
    }

    /** Brings the staff beside the X of the first map, to try it out. */
    private void lead(Player player, Journal journal) {
        if (journal.hoard.maps.isEmpty()) {
            player.sendMessage(Texts.text("<yellow>Nie masz żadnej mapy. Weź ją: <white>/lowisko mapa"));
            return;
        }
        Spot spot = journal.hoard.maps.getFirst();
        player.teleport(new Location(player.getWorld(), spot.x() + 0.5, spot.y(), spot.z() + 0.5, player.getYaw(), 40));
    }
}
