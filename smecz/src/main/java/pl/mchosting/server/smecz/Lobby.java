package pl.mchosting.server.smecz;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.mchosting.server.api.Figures;

/**
 * Players in the Smecz! lobby: who is here, the pads they stand on, the floating signs over the
 * pads and the shopkeeper. Players come here from the hub portal and after every match.
 */
final class Lobby {

    /** Tag of everything the lobby spawns, so a restart can clear what is left. */
    static final String TAG = "smecz_lobby";

    /** Where the two leaderboards stand: left and right of the spawn, looking at the pads. */
    private static final double BOARD_X = 29;

    private static final double BOARD_Z = 32;

    /** The ranked board and the list of leagues, beside the pads. */
    private static final double RANKED_X = 29;

    private static final double RANKED_Z = 20;

    private final SmeczGame game;
    private final Arenas arenas;
    private final pl.mchosting.server.api.LobbyMusic music = new pl.mchosting.server.api.LobbyMusic();
    private final Set<UUID> here = new HashSet<>();
    private final List<TextDisplay> signs = new ArrayList<>();
    private final List<TextDisplay> padLabels = new ArrayList<>();
    private TextDisplay winsBoard;
    private TextDisplay spikeBoard;
    private TextDisplay ratingBoard;
    /** What a click on the shopkeeper hits: the box around the figure, or the villager without the resource pack. */
    private Entity shopkeeper;

    private Figures.Figure figure;
    private ItemDisplay exhibitionBall;
    private int flight;
    /** Things from the shop circling over the shopkeeper, so everybody sees what is for sale. */
    private final List<ItemDisplay> showcase = new ArrayList<>();

    private int showcaseTurn;

    private static final List<BallEffect> SHOWCASE = List.of(
            BallEffect.TRAIL_FLAME,
            BallEffect.GLOVES_FIRE,
            BallEffect.SPIKE_LIGHTNING,
            BallEffect.GLOVES_SPACE,
            BallEffect.TRAIL_HEARTS,
            BallEffect.GLOVES_ICE,
            BallEffect.SPIKE_FIREWORK,
            BallEffect.GLOVES_GOLD);
    /** Radius of the circle of shop things around the shopkeeper. */
    private static final double SHOWCASE_RADIUS = 1.8;
    /** Over the shopkeeper's head and under the roof of the kiosk. */
    private static final double SHOWCASE_HEIGHT = 3.25;

    Lobby(SmeczGame game, Arenas arenas) {
        this.game = game;
        this.arenas = arenas;
    }

    boolean contains(UUID player) {
        return here.contains(player);
    }

    int size() {
        return here.size();
    }

    boolean isShopkeeper(Entity entity) {
        return shopkeeper != null && shopkeeper.equals(entity);
    }

    /** Takes the player to the lobby spawn with the lobby items. */
    void enter(Player player) {
        here.add(player.getUniqueId());
        Location spawn = arenas.lobbyAt(LobbyPlan.SPAWN);
        spawn.setYaw(180f);
        player.teleport(spawn);
        player.closeInventory();
        Match.strip(player);
        player.setGameMode(GameMode.ADVENTURE);
        player.setFoodLevel(20);
        game.shop().giveGloves(player);
        player.getInventory().setItem(3, SmeczItems.shop());
        player.getInventory().setItem(4, SmeczItems.modes());
        game.lastMode(player.getUniqueId())
                .ifPresent(mode -> player.getInventory().setItem(5, SmeczItems.again(mode)));
        player.getInventory().setItem(8, SmeczItems.hub(player.getServer()));
        player.getInventory().setHeldItemSlot(0);
        player.sendActionBar(
                Text.text("<gold>Lobby Smecz! <gray>• stań na polu, aby zagrać • sklep z dodatkami za ladą"));
    }

    /** The player is no longer in the lobby (match, hub, offline). */
    void remove(UUID player) {
        if (music.forget(player)) {
            Player leaving = game.server().getPlayer(player);
            if (leaving != null)
                leaving.stopSound(pl.mchosting.server.api.LobbyMusic.TRACK, org.bukkit.SoundCategory.MUSIC);
        }
        here.remove(player);
    }

    /** Puts up the pad signs and the shopkeeper; once the lobby is built. */
    void decorate() {
        World world = arenas.lobbyAt(Vec3.ZERO).getWorld();
        if (world == null) {
            return;
        }
        for (Entity entity : world.getEntities()) {
            if (entity.getScoreboardTags().contains(TAG)) {
                entity.remove();
            }
        }
        removeFigure();
        signs.clear();
        padLabels.clear();
        for (LobbyPlan.Pad pad : LobbyPlan.PADS) {
            Location at = arenas.lobbyAt(new Vec3(pad.x(), 2.6, pad.z()));
            padLabels.add(world.spawn(at, TextDisplay.class, display -> {
                display.setBillboard(Display.Billboard.CENTER);
                display.setAlignment(TextDisplay.TextAlignment.CENTER);
                display.setDefaultBackground(false);
                display.setBackgroundColor(Color.fromARGB(0x60000000));
                display.setTransformation(
                        new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(1.4f), new Quaternionf()));
                display.setPersistent(false);
                display.addScoreboardTag(TAG);
            }));
        }
        sign(
                world,
                new Vec3(LobbyPlan.SHOP.x(), 5.4, LobbyPlan.SHOP.z()),
                "<gradient:#ffb02e:#ff5a3c><b>SKLEP</b></gradient>\n<white>piłki i rękawice",
                1.6f);
        sign(world, new Vec3(17, 5.4, 15), "<aqua><b>AKADEMIA SMECZA</b>", 1.6f);
        sign(
                world,
                new Vec3(17, 1.3, 16.7),
                "<yellow>LPM <white>atak  <aqua>PPM <white>wystawa\n<yellow>Shift <white>szczupak  <aqua>2× spacja <white>skok\n<green>Wejdź na zielone pole treningu",
                1.15f);
        sign(
                world,
                new Vec3(0, 5.8, 24),
                "<gradient:#52eaff:#fff571:#ff7634><b>SMECZ!</b></gradient>\n<white>Stań na polu, aby zagrać",
                2.2f);
        Location shop = arenas.lobbyAt(LobbyPlan.SHOP);
        shop.setYaw(0f);
        shopkeeper = figure(shop).orElseGet(() -> villager(shop));
        spawnShowcase(world);
        flight = 0;
        exhibitionBall = world.spawn(arenas.lobbyAt(LobbyPlan.ballPosition(flight)), ItemDisplay.class, display -> {
            display.setPersistent(false);
            display.addScoreboardTag(TAG);
            display.setItemStack(
                    ShopWindow.withModel(game.server(), new ItemStack(Material.WHITE_WOOL), "smecz/pilka"));
            display.setBrightness(new Display.Brightness(15, 15));
            display.setTeleportDuration(2);
            display.setTransformation(
                    new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(1.6f), new Quaternionf()));
        });
        sign(world, new Vec3(-BOARD_X, 5.0, BOARD_Z), "<gold><b>TOP 10</b></gold>\n<gray>najwięcej wygranych", 1.6f);
        sign(world, new Vec3(BOARD_X, 5.0, BOARD_Z), "<aqua><b>TOP 10</b></aqua>\n<gray>najszybszy smecz", 1.6f);
        winsBoard = sign(world, new Vec3(-BOARD_X, 1.0, BOARD_Z), "", 1f);
        spikeBoard = sign(world, new Vec3(BOARD_X, 1.0, BOARD_Z), "", 1f);
        sign(
                world,
                new Vec3(-RANKED_X, 5.0, RANKED_Z),
                "<light_purple><b>TOP 10</b></light_purple>\n<gray>mecze rankingowe",
                1.6f);
        ratingBoard = sign(world, new Vec3(-RANKED_X, 1.0, RANKED_Z), "", 1f);
        sign(world, new Vec3(RANKED_X, 1.0, RANKED_Z), leagues(), 1.2f);
        showBoards();
        updateLabels();
    }

    /** The shopkeeper of the resource pack, spinning a ball on one finger, and the box that takes the clicks. */
    private Optional<Entity> figure(Location at) {
        Figures figures = game.server().getServicesManager().load(Figures.class);
        if (figures == null) {
            return Optional.empty();
        }
        // A little further back than a villager, so that the hands stay behind the counter.
        var place = new Figures.Place(at.getWorld().getUID(), at.getX(), at.getY(), at.getZ() - 0.1, 0);
        return figures.place("smecz/sprzedawca", place, Figures.Style.of(1.3f)).map(placed -> {
            figure = placed;
            return at.getWorld().spawn(at, Interaction.class, box -> {
                box.setPersistent(false);
                box.setInteractionWidth(2.2f);
                box.setInteractionHeight(3f);
                box.setResponsive(true);
                box.addScoreboardTag(TAG);
            });
        });
    }

    private static Villager villager(Location at) {
        return at.getWorld().spawn(at, Villager.class, villager -> {
            villager.setAI(false);
            villager.setInvulnerable(true);
            villager.setSilent(true);
            villager.setCollidable(false);
            villager.setPersistent(false);
            villager.setProfession(Villager.Profession.CARTOGRAPHER);
            villager.customName(Text.text("<gold><b>Sprzedawca piłek"));
            villager.setCustomNameVisible(true);
            villager.addScoreboardTag(TAG);
        });
    }

    private TextDisplay sign(World world, Vec3 at, String miniMessage, float scale) {
        TextDisplay sign = world.spawn(arenas.lobbyAt(at), TextDisplay.class, display -> {
            display.text(Text.text(miniMessage));
            display.setBillboard(Display.Billboard.CENTER);
            display.setAlignment(TextDisplay.TextAlignment.CENTER);
            display.setDefaultBackground(false);
            display.setBackgroundColor(Color.fromARGB(0x70000000));
            display.setTransformation(
                    new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(scale), new Quaternionf()));
            display.setPersistent(false);
            display.addScoreboardTag(TAG);
        });
        signs.add(sign);
        return sign;
    }

    /** New numbers on the leaderboards (after every match and once the file is read). */
    void showBoards() {
        SmeczRanking ranking = game.ranking();
        if (winsBoard != null && winsBoard.isValid()) {
            winsBoard.text(board(ranking.topWins(10), entry -> entry.wins() + " wygr."));
        }
        if (spikeBoard != null && spikeBoard.isValid()) {
            spikeBoard.text(board(ranking.topSpikes(10), entry -> entry.bestSpike() + " km/h"));
        }
        if (ratingBoard != null && ratingBoard.isValid()) {
            ratingBoard.text(board(
                    ranking.topRating(10),
                    entry -> entry.rating() + " <color:" + entry.league().color() + ">"
                            + entry.league().displayName()));
        }
    }

    private static String leagues() {
        StringBuilder text = new StringBuilder("<light_purple><b>LIGI</b></light_purple>");
        SmeczRanking.League[] all = SmeczRanking.League.values();
        for (int i = all.length - 1; i >= 0; i--) {
            text.append("\n<color:")
                    .append(all[i].color())
                    .append(">")
                    .append(all[i].displayName())
                    .append("</color> <gray>od ")
                    .append(all[i].from())
                    .append(" pkt");
        }
        return text.append("\n<gray>Start: ")
                .append(SmeczRanking.START_RATING)
                .append(" pkt")
                .toString();
    }

    private static Component board(List<SmeczRanking.Entry> entries, Function<SmeczRanking.Entry, String> value) {
        if (entries.isEmpty()) {
            return Text.text("<gray>Jeszcze nikt.\nZagraj i bądź pierwszy!");
        }
        StringBuilder text = new StringBuilder();
        List<TagResolver> names = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            SmeczRanking.Entry entry = entries.get(i);
            String color = i == 0 ? "<gold>" : i < 3 ? "<yellow>" : "<white>";
            if (i > 0) {
                text.append('\n');
            }
            text.append(color)
                    .append(i + 1)
                    .append(". <n")
                    .append(i)
                    .append("> <gray>")
                    .append(value.apply(entry));
            names.add(Placeholder.unparsed("n" + i, entry.name()));
        }
        return Text.text(text.toString(), names.toArray(TagResolver[]::new));
    }

    private void spawnShowcase(World world) {
        showcase.clear();
        for (int i = 0; i < SHOWCASE.size(); i++) {
            BallEffect effect = SHOWCASE.get(i);
            Location at = arenas.lobbyAt(showcaseSpot(i, 0));
            ItemStack item =
                    ShopWindow.withModel(game.server(), new ItemStack(SmeczShop.material(effect)), effect.icon());
            showcase.add(world.spawn(at, ItemDisplay.class, display -> {
                display.setItemStack(item);
                display.setBillboard(Display.Billboard.CENTER);
                display.setTeleportDuration(10);
                display.setBrightness(new Display.Brightness(15, 15));
                display.setTransformation(
                        new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0.8f), new Quaternionf()));
                display.setPersistent(false);
                display.addScoreboardTag(TAG);
            }));
        }
    }

    /** Where shop thing {@code i} floats at {@code turn}: a slowly turning, gently bobbing circle. */
    private static Vec3 showcaseSpot(int i, int turn) {
        double angle = Math.PI * 2 * i / SHOWCASE.size() + turn * 0.12;
        double bob = Math.sin(turn * 0.5 + i) * 0.15;
        return new Vec3(
                LobbyPlan.SHOP.x() + Math.cos(angle) * SHOWCASE_RADIUS,
                LobbyPlan.SHOP.y() + SHOWCASE_HEIGHT + bob,
                LobbyPlan.SHOP.z() + Math.sin(angle) * SHOWCASE_RADIUS);
    }

    private void turnShowcase() {
        showcaseTurn++;
        for (int i = 0; i < showcase.size(); i++) {
            ItemDisplay display = showcase.get(i);
            if (display.isValid()) {
                display.teleport(arenas.lobbyAt(showcaseSpot(i, showcaseTurn)));
            }
        }
    }

    void animateCourt() {
        if (here.isEmpty() || exhibitionBall == null || !exhibitionBall.isValid()) {
            return;
        }
        flight = (flight + 1) % (2 * LobbyPlan.FLIGHT_STEPS);
        Location at = arenas.lobbyAt(LobbyPlan.ballPosition(flight));
        at.setYaw(flight * 30f);
        exhibitionBall.teleport(at);
        if (flight % LobbyPlan.FLIGHT_STEPS == 0) {
            at.getWorld().spawnParticle(Particle.FIREWORK, at, 12, 0.3, 0.2, 0.3, 0.06);
        }
    }

    void removeDecor() {
        if (exhibitionBall != null) {
            exhibitionBall.remove();
            exhibitionBall = null;
        }
        for (ItemDisplay display : showcase) {
            display.remove();
        }
        showcase.clear();
        for (TextDisplay label : padLabels) {
            label.remove();
        }
        padLabels.clear();
        if (shopkeeper != null) {
            shopkeeper.remove();
        }
        removeFigure();
        signs.forEach(Entity::remove);
        signs.clear();
    }

    private void removeFigure() {
        if (figure != null) {
            figure.remove();
            figure = null;
        }
    }

    void moveToSector(Player player, Mode mode) {
        LobbyPlan.Pad sector = LobbyPlan.sector(mode);
        Location centre = arenas.lobbyAt(new Vec3(sector.x(), 0, sector.z()));
        centre.setYaw(player.getYaw());
        centre.setPitch(player.getPitch());
        player.teleport(centre);
    }

    void waitForMatch(Player player, Mode mode) {
        player.closeInventory();
        Match.strip(player);
        player.getInventory().setItem(8, SmeczItems.leaveQueue(player.getServer()));
        player.getInventory().setHeldItemSlot(0);
        moveToSector(player, mode);
    }

    /** Keep queued players on their pad, including after a same-world teleport. */
    void tick() {
        turnShowcase();
        for (UUID id : List.copyOf(here)) {
            Player player = game.server().getPlayer(id);
            if (player == null || !arenas.contains(player.getWorld())) {
                remove(id);
                continue;
            }
            if (player.hasResourcePack() && music.due(player.getUniqueId()))
                player.playSound(
                        player, pl.mchosting.server.api.LobbyMusic.TRACK, org.bukkit.SoundCategory.MUSIC, .135f, 1f);
            Vec3 local = Arenas.lobbyLocal(player.getLocation());
            Optional<Mode> queued = game.queued(id);
            if (queued.isPresent()) {
                if (LobbyPlan.outside(local) || !LobbyPlan.inSector(queued.get(), local))
                    moveToSector(player, queued.get());
                continue;
            }
            if (LobbyPlan.outside(local)) {
                enter(player);
                continue;
            }
            Optional<LobbyPlan.Pad> pad = local.y() < 1.5 ? LobbyPlan.padAt(local.x(), local.z()) : Optional.empty();
            if (pad.isPresent() && !game.choose(player, pad.get().mode())) enter(player);
        }
        updateLabels();
    }

    private void updateLabels() {
        for (int i = 0; i < padLabels.size() && i < LobbyPlan.PADS.size(); i++) {
            Mode mode = LobbyPlan.PADS.get(i).mode();
            String line = mode.instant()
                    ? "<gray>od razu, bez czekania"
                    : "<gray>Czeka: <white>" + game.waiting(mode) + "/" + mode.players();
            padLabels.get(i).text(Text.text("<gold><b>" + mode.displayName() + "</b>\n" + line));
        }
    }
}
