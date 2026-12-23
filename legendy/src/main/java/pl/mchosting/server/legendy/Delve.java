package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.text;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.title.Title;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.joml.Matrix4f;
import pl.mchosting.server.legendy.Chart.Site;
import pl.mchosting.server.legendy.Expedition.Member;
import pl.mchosting.server.legendy.Wilds.Cave;
import pl.mchosting.server.legendy.Wilds.Shape;

/**
 * A run through a mapped dungeon: the party walks from room to room, picks doors in the galleries and fights only in
 * the rooms it enters. Connects the {@link Chart} and the {@link Vault} layout with the expedition's fights.
 */
final class Delve {
    /** Frames of walking and extra waves a mapped dungeon may take before the grade starts to drop (3 min). */
    static final int PAR = 720;
    /** Frames a player stands at an offer to take it (1.5 s). */
    private static final int HOLD = 6;

    private static final class Offer {
        final String name;
        final int price;
        final Runnable effect;
        final Location at;
        /** Taking it leaves the other offers of the room alone. */
        final boolean alone;

        final List<Entity> parts = new ArrayList<>();
        int hold;

        Offer(String name, int price, Location at, boolean alone, Runnable effect) {
            this.name = name;
            this.price = price;
            this.at = at;
            this.alone = alone;
            this.effect = effect;
        }
    }

    private final Expedition room;
    private final Chart chart = Chart.draw(ThreadLocalRandom.current().nextLong());
    private final int level, originZ;
    private final List<int[]> trail = new ArrayList<>();
    private final List<Portal> portals = new ArrayList<>();
    private final List<Entity> props = new ArrayList<>();
    private final List<Offer> offers = new ArrayList<>();
    private int floor = Chart.ENTRANCE, lane = Chart.MIDDLE;
    private Site site;
    private boolean open, ambush;
    private ItemDisplay chest;
    /** Caches still closed in the caves of this room, how many finds it had and how many the party has found. */
    private final List<ItemDisplay> caches = new ArrayList<>();

    private int hidden, found;
    /** The cave of a sleeping guard the party is fighting right now, or -1. */
    private int lair = -1;

    private MapBoard board;
    /** Counts moves, so chunks that load late are not kept for a room the party has already left. */
    private int moves;

    private final List<Chunk> kept = new ArrayList<>();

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
        return at(Vault.roomX(floor, lane), 65, Vault.middle(floor));
    }

    Location spawn() {
        Location at = center().add(0, 0, Vault.shape(floor) == Shape.HALL ? 13 : floor < 0 ? 8 : 6);
        at.setYaw(180);
        return at;
    }

    /** How far from the middle of the room companions may wander: into the caves too once it is won. */
    double reach() {
        return open ? 38 : Vault.shape(floor) == Shape.HALL ? 20 : 12;
    }

    /** Whether a player is still in the part of the dungeon the party may be in right now. */
    boolean contains(Location p) {
        Location center = center();
        double x = p.getX() - center.getX(), z = p.getZ() - center.getZ();
        // The party leaves a room only through its portals.
        if (open) return Math.abs(x) <= WildCanvas.HALF_X && Math.abs(z) <= WildCanvas.HALF_Z;
        return Vault.shape(floor).edge(x, z) <= (Vault.shape(floor) == Shape.HALL ? 4 : 1);
    }

    void begin() {
        room.battle.progress = "wejście";
        for (Member m : room.party) {
            m.player.showTitle(Title.title(
                    text("<gold>" + Atlas.dungeon(level)), text("<aqua>Wybierz portal • każda droga jest inna")));
            m.tell("<gold>Mapa lochu • <white>miecz: walka  <red>czaszka: elita  <gold>skrzynia: skarbiec  "
                    + "<green>ognisko: odpoczynek  <aqua>szmaragd: kupiec  <yellow>?: niewiadoma");
            m.tell("<gray>Po walce zajrzyj do jaskiń, z których wyszły potwory. Zawsze coś się w nich kryje.");
        }
        open();
    }

    /** Called every frame while no fight is running: quiet rooms, and stepping into a portal to the next room. */
    void roam() {
        quiet();
        if (!open) return;
        int[] exits = chart.exits(floor, lane);
        for (Member m : room.party) {
            Location p = m.player.getLocation();
            double side = p.getX() - room.x - .5 - Vault.roomX(floor, lane);
            int to = Crossing.stepped(exits, side, row(p) - portalRow());
            if (to >= 0) {
                enter(floor + 1, to);
                return;
            }
        }
        for (Portal portal : portals) portal.step(room.frame);
        if (board != null) board.step(room.frame);
    }

    /** Row of the portals of the current room: a little north of its middle. */
    private double portalRow() {
        return Vault.middle(floor) + Crossing.DEPTH;
    }

    /** Foot of the middle of the portal to this lane. */
    private Location portal(int lane) {
        return at(Vault.roomX(floor, this.lane) + Crossing.offset(lane), 65, portalRow());
    }

    private void enter(int toFloor, int toLane) {
        floor = toFloor;
        lane = toLane;
        room.scene++;
        open = false;
        trail.add(new int[] {floor, lane});
        strip();
        Location entry = spawn();
        for (Member m : room.party) m.player.teleport(entry);
        caves(false);
        release();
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

    /** Takes down everything the party has set off in this room: portals, map, offers and finds. */
    private void strip() {
        portals.forEach(Portal::remove);
        portals.clear();
        if (board != null) board.remove();
        board = null;
        clear(props);
        offers.clear();
        caches.clear();
        chest = null;
        hidden = found = 0;
        lair = -1;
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
        // A short fanfare: the room is won and the portals open.
        room.world.playSound(center(), Sound.ENTITY_PLAYER_LEVELUP, .8f, 1.2f);
        room.world.spawnParticle(Particle.TOTEM_OF_UNDYING, center().add(0, 1.5, 0), 70, 3, 1, 3, .35);
        if (lair >= 0) {
            lair = -1;
            ambush = false;
            reward("Skarb z legowiska", 2 * Finds.cache(Roster.prize(level, false)));
            open();
            discover();
            return;
        }
        if (site == Site.ELITE && !ambush) {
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
        int[] exits = chart.exits(floor, lane);
        for (int exit : exits)
            portals.add(new Portal(portal(exit), level / 5, chart.site(floor + 1, exit), exit, room.frame));
        board = new MapBoard(at(Vault.roomX(floor, lane), MapBoard.BASE, portalRow() + 1.6), chart, trail, exits);
        if (floor >= 0 && hidden == 0) hide();
        caves(true);
        preload(exits);
        room.world.playSound(portal(Chart.MIDDLE), Sound.BLOCK_END_PORTAL_SPAWN, .5f, 1.3f);
        String ask = hidden > found
                ? "Przeszukaj jaskinie • znaleziska " + found + "/" + hidden
                : exits.length > 1 ? "Wybierz jeden z " + exits.length + " portali" : "Wejdź w portal";
        if (floor >= 0) for (Member m : room.party) LegendsHud.notice(m.player, text("<aqua>" + ask), 80);
    }

    /** Loads the rooms the party may go to next, so stepping into a portal does not freeze anyone. */
    private void preload(int[] exits) {
        Plugin plugin = JavaPlugin.getProvidingPlugin(Delve.class);
        int move = ++moves;
        for (int exit : exits) {
            int x = room.x + Vault.roomX(floor + 1, exit), z = originZ - Vault.middle(floor + 1);
            for (int cx = x - WildCanvas.HALF_X >> 4; cx <= x + WildCanvas.HALF_X >> 4; cx++)
                for (int cz = z - WildCanvas.HALF_Z >> 4; cz <= z + WildCanvas.HALF_Z >> 4; cz++)
                    room.world.getChunkAtAsync(cx, cz).thenAccept(chunk -> {
                        if (move != moves) return;
                        chunk.addPluginChunkTicket(plugin);
                        kept.add(chunk);
                    });
        }
    }

    private void release() {
        moves++;
        Plugin plugin = JavaPlugin.getProvidingPlugin(Delve.class);
        for (Chunk chunk : kept) chunk.removePluginChunkTicket(plugin);
        kept.clear();
    }

    /** Opens the caves of the room, or shuts them with an invisible wall while the fight is on. */
    private void caves(boolean open) {
        Location center = center();
        Material wall = open ? Material.AIR : Material.BARRIER;
        for (Cave cave : Vault.shape(floor).dens())
            for (int side = -2; side <= 2; side++)
                for (int y = 65; y <= 68; y++) {
                    Block block = room.world.getBlockAt(
                            center.getBlockX() + cave.x() + Wilds.GATE * cave.dx() + side * cave.dz(),
                            y,
                            center.getBlockZ() + cave.z() + Wilds.GATE * cave.dz() + side * cave.dx());
                    // Only the opening: the rock around it stays.
                    if (block.getType() != wall
                            && (block.getType() == Material.AIR || block.getType() == Material.BARRIER))
                        block.setType(wall, false);
                }
    }

    /** Puts what this room hides into the chambers of its caves. */
    private void hide() {
        List<Cave> dens = Vault.shape(floor).dens();
        List<Finds.Find> finds = Finds.draw(site, dens.size(), ThreadLocalRandom.current());
        hidden = finds.size();
        for (Finds.Find find : finds) {
            Cave cave = dens.get(find.cave());
            Location spot = center().add(cave.axisX(cave.length()), 0, cave.axisZ(cave.length()));
            switch (find.kind()) {
                case CACHE -> {
                    ItemDisplay cache = item(spot.clone().add(0, .6, 0), Material.CHEST, 1.4f, false);
                    caches.add(cache);
                    props.add(cache);
                    props.add(words(spot.clone().add(0, 1.9, 0), "<gold>" + find.kind().label, 1));
                }
                case SPRING ->
                    offer(spot, Material.HEART_OF_THE_SEA, "Źródełko • +" + Finds.HEAL + " ❤", 0, true, () -> {
                        room.battle.health = Math.min(100, room.battle.health + Finds.HEAL);
                        discover();
                    });
                case ALTAR ->
                    offer(
                            spot,
                            Material.WITHER_ROSE,
                            "Ołtarz • −" + Finds.PRICE + " ❤ za " + Finds.MARKS + " podwójne trafienia",
                            0,
                            true,
                            () -> {
                                // An altar never kills.
                                room.battle.health = Math.max(1, room.battle.health - Finds.PRICE);
                                room.battle.marks += Finds.MARKS;
                                discover();
                            });
                case LAIR -> {
                    int index = find.cave();
                    offer(
                            spot,
                            Material.BONE,
                            "Legowisko • obudź strażników, zabierz skarb",
                            0,
                            true,
                            () -> wake(index));
                }
            }
        }
    }

    /** The sleepers of a lair wake up: one more short fight, back in the hall. */
    private void wake(int cave) {
        lair = cave;
        ambush = true;
        open = false;
        room.battle.wave = 2;
        portals.forEach(Portal::remove);
        portals.clear();
        if (board != null) board.remove();
        board = null;
        Location back = spawn();
        for (Member m : room.party) if (!contains(m.player.getLocation())) m.player.teleport(back);
        caves(false);
        room.engage();
        title("<red>Legowisko!", "Strażnicy się obudzili");
    }

    /** The party has found one more thing; finding all of them pays a little extra. */
    private void discover() {
        found++;
        room.world.playSound(center(), Sound.UI_TOAST_IN, 1, 1.4f);
        for (Member m : room.party) LegendsHud.notice(m.player, text("<aqua>Znaleziska " + found + "/" + hidden), 50);
        if (found == hidden && hidden > 1)
            reward("Odkrywca • cała sala przeszukana", Finds.explorer(Roster.prize(level, false)));
    }

    private void reward(String reason, int gems) {
        for (Member m : room.party) {
            m.roster.gems += gems;
            m.save();
            m.tell("<gold>" + reason + " • +" + gems + " ◆");
        }
    }

    void close() {
        strip();
        release();
        open = false;
    }

    private static void clear(List<Entity> entities) {
        entities.forEach(Entity::remove);
        entities.clear();
    }

    private ItemDisplay item(Location at, Material material, float size, boolean turns) {
        return room.world.spawn(at, ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(new ItemStack(material));
            if (turns) e.setBillboard(Display.Billboard.VERTICAL);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setGlowing(true);
            e.setTransformationMatrix(new Matrix4f().scale(size));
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
                center.clone().add(0, 4.6, 2),
                shop
                        ? "<aqua><bold>Kupiec</bold><newline><gray>Stań przy towarze, aby go kupić za kryształy"
                        : "<green><bold>Ognisko</bold><newline><gray>Stań przy jednej z trzech rzeczy, aby ją wybrać",
                2.2f));
        if (!shop)
            props.add(room.world.spawn(center.clone().add(-1, 0, 4), BlockDisplay.class, e -> {
                e.setPersistent(false);
                e.setBlock(Material.CAMPFIRE.createBlockData());
                e.setBrightness(new Display.Brightness(15, 15));
                e.setTransformationMatrix(new Matrix4f().scale(2));
            }));
    }

    private void offer(int dx, Material material, String name, int price, Runnable effect) {
        offer(center().add(dx, 0, 2), material, name, price, false, effect);
    }

    private void offer(Location at, Material material, String name, int price, boolean alone, Runnable effect) {
        Offer offer = new Offer(name, price, at, alone, effect);
        offer.parts.add(item(at.clone().add(0, 1.4, 0), material, 1.3f, true));
        offer.parts.add(words(
                at.clone().add(0, 2.4, 0),
                "<white>" + name
                        + (price > 0 ? "<newline><aqua>" + price + " ◆" : "<newline><gray>stań tu, aby wybrać"),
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
        for (ItemDisplay cache : new ArrayList<>(caches)) {
            Location box = cache.getLocation();
            if (room.party.stream().noneMatch(m -> m.player.getLocation().distanceSquared(box) < 4)) continue;
            caches.remove(cache);
            cache.remove();
            room.world.playSound(box, Sound.BLOCK_CHEST_OPEN, 1, 1.1f);
            room.world.spawnParticle(Particle.TOTEM_OF_UNDYING, box, 30, .4, .5, .4, .2);
            reward(Finds.Kind.CACHE.label, Finds.cache(Roster.prize(level, false)));
            discover();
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
            // Waking a lair starts a fight: the rest of the room can wait.
            if (!open && lair >= 0) {
                offer.parts.forEach(Entity::remove);
                props.removeAll(offer.parts);
                offers.remove(offer);
                return;
            }
            room.world.playSound(offer.at, Sound.ENTITY_PLAYER_LEVELUP, .8f, 1.3f);
            for (Member m : room.party)
                m.tell("<green>" + offer.name + (offer.price > 0 ? " <gray>(−" + offer.price + " ◆)" : ""));
            // A campfire gives one thing; a merchant sells each of his goods once.
            List<Offer> gone = offer.alone || site == Site.MERCHANT
                    ? List.of(offer)
                    : offers.stream().filter(o -> !o.alone).toList();
            for (Offer taken : gone) {
                taken.parts.forEach(Entity::remove);
                props.removeAll(taken.parts);
            }
            offers.removeAll(gone);
        }
    }
}
