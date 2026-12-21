package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.text;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.title.Title;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.MultipleFacing;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.joml.Matrix4f;
import pl.mchosting.server.legendy.Chart.Site;
import pl.mchosting.server.legendy.Expedition.Member;

/**
 * A run through a mapped dungeon: the party walks from room to room, picks doors in the galleries and fights only in
 * the rooms it enters. Connects the {@link Chart} and the {@link Vault} layout with the expedition's fights.
 */
final class Delve {
    /** Frames of walking and extra waves a mapped dungeon may take before the grade starts to drop (3 min). */
    static final int PAR = 720;
    /** Frames a player stands at an offer to take it (1.5 s). */
    private static final int HOLD = 6;

    /** Spacing of the map's columns: the same as the portals' below it, so each column stands over its portal. */
    private static final double BOARD_X = Crossing.SPACING, BOARD_Y = 1.25;

    /** Only the first dungeon is mapped for now; the others keep their ten rooms in a row. */
    static boolean covers(int level) {
        return level == 0;
    }

    private static final class Offer {
        final String name;
        final int price;
        final Runnable effect;
        final Location at;
        final List<Entity> parts = new ArrayList<>();
        int hold;

        Offer(String name, int price, Location at, Runnable effect) {
            this.name = name;
            this.price = price;
            this.at = at;
            this.effect = effect;
        }
    }

    private final Expedition room;
    private final Chart chart = Chart.draw(ThreadLocalRandom.current().nextLong());
    private final int level, originZ;
    private final List<int[]> trail = new ArrayList<>();
    private final List<Entity> signs = new ArrayList<>();
    private final List<Entity> props = new ArrayList<>();
    private final List<Offer> offers = new ArrayList<>();
    private int floor = Chart.ENTRANCE, lane = Chart.MIDDLE;
    private Site site;
    private boolean open, ambush;
    private ItemDisplay chest;

    Delve(Expedition room, int level) {
        this.room = room;
        this.level = level;
        originZ = Vault.originZ(level);
    }

    private Location at(double x, double y, double row) {
        return new Location(room.world, room.x + x + .5, y, originZ - row + .5);
    }

    private double row(Location p) {
        return originZ + .5 - p.getZ();
    }

    Location center() {
        return floor < 0 ? at(0, 65, 5) : at(Vault.roomX(floor, lane), 65, Vault.middle(floor));
    }

    Location spawn() {
        Location at = floor < 0
                ? at(0, 65, 3)
                : Vault.arena(floor) ? center().add(0, 0, 6) : at(Vault.roomX(floor, lane), 65, Vault.south(floor) + 3);
        at.setYaw(180);
        return at;
    }

    /** How far from the middle of the room companions may wander. */
    double reach() {
        return Vault.arena(floor) ? 12 : 20;
    }

    /** Whether a player is still in the part of the dungeon the party may be in right now. */
    boolean contains(Location p) {
        // A boss fight keeps everyone inside the round arena, out of the corridor behind it.
        if (!open && floor >= 0 && Vault.arena(floor)) return p.distanceSquared(center()) <= 14.5 * 14.5;
        // The doors stay shut: the party leaves a room only through its portals.
        double row = row(p);
        double from = floor < 0 ? -1.5 : Vault.south(floor) - .5;
        double to = floor < 0 ? Vault.ENTRY : Vault.north(floor) + .5;
        return row >= from && row <= to && Math.abs(p.getX() - room.x - .5) <= Vault.EDGE + .5;
    }

    void begin() {
        room.battle.progress = "wejście";
        for (Member m : room.party) {
            m.player.showTitle(Title.title(
                    text("<gold>" + Atlas.dungeon(level)), text("<aqua>Wybierz drzwi • każda droga jest inna")));
            m.tell("<gold>Mapa lochu • <white>miecz: walka  <red>czaszka: elita  <gold>skrzynia: skarbiec  "
                    + "<green>ognisko: odpoczynek  <aqua>szmaragd: kupiec  <yellow>?: niewiadoma");
        }
        open();
    }

    /** Called every frame while no fight is running: quiet rooms, and stepping into a portal to the next room. */
    void roam() {
        quiet();
        if (!open) return;
        int[] exits = chart.exits(floor, lane);
        double portals = portalRow();
        for (Member m : room.party) {
            Location p = m.player.getLocation();
            double side = p.getX() - room.x - .5 - Vault.roomX(floor, lane);
            int to = Crossing.stepped(exits, side, row(p) - portals);
            if (to >= 0) {
                enter(floor + 1, to);
                return;
            }
        }
        for (int exit : exits)
            room.world.spawnParticle(Particle.PORTAL, portal(exit).add(0, 1.6, 0), 6, .7, 1.1, .1, .3);
    }

    /** Row of the portals of the current room: a little north of its middle. */
    private double portalRow() {
        return floor < 0 ? Crossing.ENTRANCE_ROW : Vault.middle(floor) + Crossing.DEPTH;
    }

    /** Foot of the middle of the portal to this lane. */
    private Location portal(int lane) {
        return at(Vault.roomX(floor, this.lane) + Crossing.offset(lane), 65, portalRow());
    }

    private void enter(int toFloor, int toLane) {
        floor = toFloor;
        lane = toLane;
        open = false;
        trail.add(new int[] {floor, lane});
        clear(signs);
        clear(props);
        offers.clear();
        chest = null;
        doors(floor, -1, new int[0]);
        Location entry = spawn();
        for (Member m : room.party) m.player.teleport(entry);
        room.world.playSound(entry, Sound.BLOCK_PORTAL_TRAVEL, .25f, 1.6f);
        Battle battle = room.battle;
        battle.progress = "pokój " + (floor + 1) + "/" + Chart.FLOORS;
        site = chart.site(floor, lane);
        if (site == Site.MYSTERY) {
            site = Chart.reveal(ThreadLocalRandom.current().nextInt(100));
            for (Member m : room.party) m.tell("<yellow>Niewiadoma • to " + site.color + site.label);
        }
        switch (site) {
            case FIGHT, ELITE -> {
                battle.wave = site == Site.ELITE ? 8 : floor <= 1 ? floor + 1 : (floor + lane) % 2 == 0 ? 7 : 5;
                room.engage();
                String hint = switch (battle.wave) {
                    case 5 -> "Obroń kryształ przed czerwonymi znakami";
                    case 7 -> "Unikaj płonących pasów";
                    case 8 -> "Zniszcz oba gniazda, aby przerwać posiłki";
                    default -> site.hint;
                };
                title(site.color + site.label, hint);
            }
            case GUARDIAN, BOSS -> {
                battle.wave = site == Site.BOSS ? Battle.FINAL : 3 + 3 * (level % 3);
                battle.enemy = battle.maxEnemy();
                battle.freeze = 0;
                room.engage();
            }
            case TREASURE -> {
                chest = room.world.spawn(center().add(0, .6, 0), ItemDisplay.class, e -> {
                    e.setPersistent(false);
                    e.setGlowing(true);
                    e.setItemStack(new ItemStack(Material.CHEST));
                    e.setTransformationMatrix(new Matrix4f().scale(1.7f));
                    e.setCustomNameVisible(true);
                    e.customName(text("<gold>Skarb • podejdź"));
                });
                props.add(chest);
                title(site.color + site.label, site.hint);
            }
            default -> {
                furnish();
                open();
                title(site.color + site.label, site.hint);
            }
        }
    }

    private void title(String title, String subtitle) {
        for (Member m : room.party) m.player.showTitle(Title.title(text(title), text("<aqua>" + subtitle)));
    }

    /** Builds the enemies of the hall the party has just entered. */
    Pack muster() {
        Battle battle = room.battle;
        int variant = battle.wave;
        battle.wave = Surge.strength(floor);
        int budget = battle.maxEnemy();
        battle.wave = variant;
        Location center = center();
        // An elite hall sends its waves out of two spawners in the far corners, which can be destroyed.
        boolean elite = site == Site.ELITE && !ambush;
        int first = elite ? Vault.SPAWNERS : 0;
        Location[] nests = new Location[elite ? 2 : Vault.NESTS.length];
        for (int i = 0; i < nests.length; i++) {
            int[] nest = Vault.NESTS[first + i];
            nests[i] = center.clone().add(nest[0], 0, -nest[1]);
        }
        int[][] roles = ambush ? new int[][] {{1, 3, 8}} : Surge.roles(level, site, floor, room.party.size());
        Pack pack = new Pack(
                center,
                battle,
                room.frame,
                roles,
                ambush ? Surge.health(budget, false) : Surge.health(budget, site, floor),
                nests,
                elite,
                Vault.HALF_X - 1,
                Vault.HALF_Z - 1);
        if (ambush) pack.mimic(center.clone(), room.frame);
        return pack;
    }

    /** The fight of the current room is won: pay the extra reward and let the party walk on. */
    void cleared() {
        // A short fanfare: the room is won and the doors open.
        room.world.playSound(center(), Sound.ENTITY_PLAYER_LEVELUP, .8f, 1.2f);
        room.world.spawnParticle(Particle.TOTEM_OF_UNDYING, center().add(0, 1.5, 0), 70, 3, 1, 3, .35);
        if (site == Site.ELITE) {
            int bonus = Roster.prize(level, false);
            for (Member m : room.party) {
                m.roster.gems += bonus;
                m.save();
                m.tell("<red>Sala elity • +" + bonus + " ◆ premii");
            }
        }
        ambush = false;
        open();
    }

    private void open() {
        open = true;
        int next = floor + 1;
        int[] exits = chart.exits(floor, lane);
        clear(signs);
        board(exits);
        for (int exit : exits) gate(next, exit);
        room.world.playSound(portal(Chart.MIDDLE), Sound.BLOCK_END_PORTAL_SPAWN, .5f, 1.3f);
        String ask = exits.length > 1 ? "Wybierz jeden z " + exits.length + " portali" : "Wejdź w portal";
        if (floor >= 0) for (Member m : room.party) LegendsHud.notice(m.player, text("<aqua>Droga wolna • " + ask), 60);
    }

    void close() {
        clear(signs);
        clear(props);
        offers.clear();
        if (open && floor < Chart.BOSS_FLOOR) doors(floor + 1, -1, new int[0]);
        open = false;
    }

    private static void clear(List<Entity> entities) {
        entities.forEach(Entity::remove);
        entities.clear();
    }

    /**
     * Sets every door around a gallery: the ones out of the previous floor and the ones into the next. Doors not
     * named here are shut, which also repairs anything a broken-off run left open.
     */
    private void doors(int gallery, int from, int[] exits) {
        boolean single = gallery == 0 || Vault.arena(gallery - 1);
        for (int l = 0; l < Chart.LANES; l++)
            if (!single || l == Chart.MIDDLE)
                door(single ? 0 : Vault.laneX(l), Vault.gallery(gallery) - 1, from >= 0 && (single || l == from));
        single = Vault.arena(gallery);
        for (int l = 0; l < Chart.LANES; l++) {
            if (single && l != Chart.MIDDLE) continue;
            boolean exit = false;
            for (int lane : exits) exit |= lane == l;
            door(single ? 0 : Vault.laneX(l), Vault.south(gallery), exit);
        }
    }

    private void door(int x, int row, boolean open) {
        MultipleFacing bars = (MultipleFacing) Material.IRON_BARS.createBlockData();
        bars.setFace(BlockFace.EAST, true);
        bars.setFace(BlockFace.WEST, true);
        for (int dx = -1; dx <= 1; dx++)
            for (int y = 65; y <= 68; y++) {
                Block block = room.world.getBlockAt(room.x + x + dx, y, originZ - row);
                if (open && block.getType() != Material.AIR) block.setType(Material.AIR, false);
                if (!open && block.getType() != Material.IRON_BARS) block.setBlockData(bars, false);
            }
    }

    private static Material icon(Site site) {
        return switch (site) {
            case FIGHT -> Material.IRON_SWORD;
            case ELITE -> Material.WITHER_SKELETON_SKULL;
            case TREASURE -> Material.CHEST;
            case REST -> Material.CAMPFIRE;
            case MERCHANT -> Material.EMERALD;
            case GUARDIAN -> Material.IRON_AXE;
            case BOSS -> Material.DRAGON_HEAD;
            case MYSTERY -> Material.AIR;
        };
    }

    /** An icon of a room kind: an item, or a big question mark for a mystery room. */
    private Display icon(Location at, Site site, float scale, Color glow) {
        if (site == Site.MYSTERY)
            return room.world.spawn(at, TextDisplay.class, e -> {
                e.setPersistent(false);
                e.text(text("<yellow><bold>?"));
                e.setBillboard(Display.Billboard.VERTICAL);
                e.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
                e.setBrightness(new Display.Brightness(15, 15));
                e.setTransformationMatrix(
                        new Matrix4f().translate(0, -scale * .5f, 0).scale(scale * 4));
                if (glow != null) e.setShadowed(true);
            });
        // Item displays show their front to the north; the party reads the map from the south.
        at.setYaw(180);
        return room.world.spawn(at, ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(new ItemStack(icon(site)));
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTransformationMatrix(new Matrix4f().scale(scale));
            if (glow != null) {
                e.setGlowing(true);
                e.setGlowColorOverride(glow);
            }
        });
    }

    private TextDisplay words(Location at, String message, float scale) {
        return room.world.spawn(at, TextDisplay.class, e -> {
            e.setPersistent(false);
            e.text(text(message));
            e.setBillboard(Display.Billboard.VERTICAL);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setShadowed(true);
            e.setTransformationMatrix(new Matrix4f().scale(scale));
        });
    }

    /**
     * A portal to the room on this lane of the next floor: a shimmering frame in the middle of the room, the icon of
     * what waits behind it, and which way on the map it leads.
     */
    private void gate(int floor, int lane) {
        Site site = chart.site(floor, lane);
        Location foot = portal(lane);
        float width = (float) (2 * Crossing.HALF_WIDTH), height = 3.2f, rim = .3f;
        signs.add(block(
                foot,
                Material.NETHER_PORTAL,
                new Matrix4f().translate(-width / 2, 0, -.5f).scale(width, height, 1)));
        Color glow = Color.fromRGB(0xffd23c);
        signs.add(frame(
                foot,
                new Matrix4f().translate(-width / 2 - rim, -rim / 2, -rim / 2).scale(rim, height + rim, rim),
                glow));
        signs.add(frame(
                foot, new Matrix4f().translate(width / 2, -rim / 2, -rim / 2).scale(rim, height + rim, rim), glow));
        signs.add(frame(
                foot,
                new Matrix4f().translate(-width / 2 - rim, height, -rim / 2).scale(width + 2 * rim, rim, rim),
                glow));
        signs.add(icon(foot.clone().add(0, height + 1.1, 0), site, 1.2f, glow));
        signs.add(words(
                foot.clone().add(0, height + 1.9, 0),
                "<yellow><bold>" + Crossing.direction(lane) + "</bold><newline>" + site.color + site.label
                        + "<newline><gray>" + site.hint,
                1.3f));
    }

    private BlockDisplay block(Location at, Material material, Matrix4f matrix) {
        return room.world.spawn(at, BlockDisplay.class, e -> {
            e.setPersistent(false);
            if (material == Material.NETHER_PORTAL) {
                var data = (org.bukkit.block.data.Orientable) material.createBlockData();
                data.setAxis(org.bukkit.Axis.X);
                e.setBlock(data);
            } else e.setBlock(material.createBlockData());
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTransformationMatrix(matrix);
        });
    }

    private BlockDisplay frame(Location at, Matrix4f matrix, Color glow) {
        BlockDisplay part = block(at, Material.CRYING_OBSIDIAN, matrix);
        part.setGlowing(true);
        part.setGlowColorOverride(glow);
        return part;
    }

    private boolean visited(int floor, int lane) {
        for (int[] step : trail) if (step[0] == floor && step[1] == lane) return true;
        return false;
    }

    /** The map of the whole dungeon, hung over the doors ahead: the way so far, and where each door leads. */
    private void board(int[] exits) {
        int next = floor + 1;
        // Hung over the portals, lanes in the same order: the left column of the map is above the left portal.
        Location origin = at(Vault.roomX(floor, lane), 72.6, portalRow() + .6);
        for (int f = 0; f < Chart.FLOORS; f++)
            for (int l = 0; l < Chart.LANES; l++) {
                Site kind = chart.site(f, l);
                if (kind == null) continue;
                boolean here = f == floor && l == lane, choice = false;
                for (int exit : exits) choice |= f == next && exit == l;
                Color glow = here
                        ? Color.WHITE
                        : choice ? Color.fromRGB(0xffd23c) : visited(f, l) ? Color.fromRGB(0x55ff55) : null;
                Location spot = origin.clone().add((l - Chart.MIDDLE) * BOARD_X, f * BOARD_Y, 0);
                signs.add(icon(spot, kind, here || choice ? 1.2f : .85f, glow));
                if (f == Chart.FLOORS - 1) continue;
                for (int to = 0; to < Chart.LANES; to++)
                    if (chart.linked(f, l, to))
                        path(
                                origin,
                                l - Chart.MIDDLE,
                                f,
                                to - Chart.MIDDLE,
                                f + 1,
                                here && choice(exits, to)
                                        ? Material.YELLOW_CONCRETE
                                        : visited(f, l) && visited(f + 1, to)
                                                ? Material.LIME_CONCRETE
                                                : Material.GRAY_CONCRETE);
            }
        for (int l = 0; l < Chart.LANES; l++)
            if (chart.site(0, l) != null)
                path(
                        origin,
                        0,
                        -1,
                        l - Chart.MIDDLE,
                        0,
                        floor < 0
                                ? Material.YELLOW_CONCRETE
                                : visited(0, l) ? Material.LIME_CONCRETE : Material.GRAY_CONCRETE);
        signs.add(words(
                origin.clone().add(0, Chart.FLOORS * BOARD_Y + .3, 0),
                "<gold><bold>Mapa lochu</bold><newline><green>zielone<gray> • przebyta droga   <yellow>żółte<gray> •"
                        + " portale pod mapą",
                2.2f));
    }

    private static boolean choice(int[] exits, int lane) {
        for (int exit : exits) if (exit == lane) return true;
        return false;
    }

    /** A thin bar between two rooms on the map board. */
    private void path(Location origin, int fromLane, int fromFloor, int toLane, int toFloor, Material material) {
        float x = (float) (fromLane * BOARD_X), y = (float) (fromFloor * BOARD_Y);
        float dx = (float) (toLane * BOARD_X) - x, dy = (float) (toFloor * BOARD_Y) - y;
        float length = (float) Math.hypot(dx, dy), gap = .55f;
        Matrix4f bar = new Matrix4f()
                .translate(x + dx / length * gap, y + dy / length * gap, 0)
                .rotateZ((float) Math.atan2(dy, dx))
                .scale(length - 2 * gap, .09f, .09f)
                .translate(0, -.5f, -.5f);
        signs.add(room.world.spawn(origin, BlockDisplay.class, e -> {
            e.setPersistent(false);
            e.setBlock(material.createBlockData());
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTransformationMatrix(bar);
        }));
    }

    /** Sets up a campfire or a merchant: three things to walk up to. */
    private void furnish() {
        Battle battle = room.battle;
        Location center = center();
        boolean shop = site == Site.MERCHANT;
        int unit = level + 1;
        offer(-6, Material.GOLDEN_APPLE, shop ? "Mikstura • +30 ❤" : "Odpoczynek • +35 ❤", shop ? 20 * unit : 0, () -> {
            battle.health = Math.min(100, battle.health + (shop ? 30 : 35));
        });
        offer(0, Material.SHIELD, shop ? "Tarcza • +20 osłony" : "Tarcza • +25 osłony", shop ? 15 * unit : 0, () -> {
            battle.shield = Math.min(35, battle.shield + (shop ? 20 : 25));
        });
        if (battle.phoenix && !shop)
            offer(6, Material.SPECTRAL_ARROW, "Znak łowcy • 3 podwójne trafienia", 0, () -> battle.marks += 3);
        else
            offer(6, Material.FEATHER, "Pióro feniksa • jedno odrodzenie", shop ? 40 * unit : 0, () -> {
                battle.phoenix = true;
            });
        props.add(words(
                center.clone().add(0, 4.6, -2),
                shop
                        ? "<aqua><bold>Kupiec</bold><newline><gray>Stań przy towarze, aby go kupić za kryształy"
                        : "<green><bold>Ognisko</bold><newline><gray>Stań przy jednej z trzech rzeczy, aby ją wybrać",
                2.2f));
        if (!shop)
            props.add(room.world.spawn(center.clone().add(-1, 0, 2), BlockDisplay.class, e -> {
                e.setPersistent(false);
                e.setBlock(Material.CAMPFIRE.createBlockData());
                e.setBrightness(new Display.Brightness(15, 15));
                e.setTransformationMatrix(new Matrix4f().scale(2));
            }));
    }

    private void offer(int dx, Material material, String name, int price, Runnable effect) {
        Location at = center().add(dx, 0, -2);
        Offer offer = new Offer(name, price, at, effect);
        offer.parts.add(room.world.spawn(at.clone().add(0, 1.4, 0), ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(new ItemStack(material));
            e.setBillboard(Display.Billboard.VERTICAL);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setGlowing(true);
            e.setTransformationMatrix(new Matrix4f().scale(1.3f));
        }));
        offer.parts.add(words(
                at.clone().add(0, 2.4, 0),
                "<white>" + name + (price > 0 ? "<newline><aqua>" + price + " ◆" : "<newline><green>za darmo"),
                1.3f));
        props.addAll(offer.parts);
        offers.add(offer);
    }

    /** Rooms without a fight: the chest of a treasury, the offers of a campfire or a merchant. */
    private void quiet() {
        if (chest != null) {
            Location box = chest.getLocation();
            if (room.party.stream().noneMatch(m -> m.player.getLocation().distanceSquared(box) < 5)) return;
            clear(props);
            chest = null;
            if (ThreadLocalRandom.current().nextInt(4) == 0) {
                ambush = true;
                room.battle.wave = 2;
                room.engage();
                title("<red>Mimik!", "Odskocz od skrzyni");
                return;
            }
            int reward = 2 * Roster.prize(level, false);
            for (Member m : room.party) {
                m.roster.gems += reward;
                m.save();
                m.tell("<gold>Skarbiec • +" + reward + " ◆");
            }
            room.world.playSound(box, Sound.BLOCK_CHEST_OPEN, 1, 1);
            room.world.spawnParticle(Particle.TOTEM_OF_UNDYING, box, 40, .5, .6, .5, .2);
            open();
            return;
        }
        for (Offer offer : new ArrayList<>(offers)) {
            Member buyer = room.party.stream()
                    .filter(m -> m.player.getLocation().distanceSquared(offer.at) < 2.9)
                    .findFirst()
                    .orElse(null);
            if (buyer == null) {
                offer.hold = 0;
                continue;
            }
            offer.hold++;
            LegendsHud.notice(
                    buyer.player,
                    text("<gold>" + offer.name + " <yellow>" + "▰".repeat(offer.hold) + "<dark_gray>"
                            + "▰".repeat(Math.max(0, HOLD - offer.hold))),
                    12);
            if (offer.hold < HOLD) continue;
            offer.hold = 0;
            if (buyer.roster.gems < offer.price) {
                LegendsHud.notice(buyer.player, text("<red>Za mało kryształów • potrzeba " + offer.price + " ◆"), 40);
                continue;
            }
            buyer.roster.gems -= offer.price;
            buyer.save();
            offer.effect.run();
            room.world.playSound(offer.at, Sound.ENTITY_PLAYER_LEVELUP, .8f, 1.3f);
            for (Member m : room.party)
                m.tell("<green>" + offer.name + (offer.price > 0 ? " <gray>(−" + offer.price + " ◆)" : ""));
            // A campfire gives one thing; a merchant sells each of his goods once.
            List<Offer> gone = site == Site.MERCHANT ? List.of(offer) : new ArrayList<>(offers);
            for (Offer taken : gone) {
                taken.parts.forEach(Entity::remove);
                props.removeAll(taken.parts);
            }
            offers.removeAll(gone);
        }
    }
}
