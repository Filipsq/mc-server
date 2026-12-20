package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.*;

import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.*;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import pl.mchosting.server.api.ProfileService;
import pl.mchosting.server.api.Stats;
import pl.mchosting.server.legendy.combat.Fighter;
import pl.mchosting.server.legendy.combat.Loadout;
import pl.mchosting.server.legendy.combat.WeaponSpec;
import pl.mchosting.server.legendy.combat.WeaponSpec.Slot;

final class Expedition {
    static final class Member {
        static final int STRENGTH_SLOT = 9, FOCUS_SLOT = 10, SPARE_SLOT = 7;
        final Player player;
        final Roster roster;
        final NamespacedKey key;
        final int[] ready = new int[4];
        int collection, page, egg = -1, offer = -1;
        boolean accepted;
        Affinity.Link link = new Affinity.Link();
        int panel = -1, guide, practice, score, practiceReady;
        Arsenal.Chain training = new Arsenal.Chain();
        int previewReady;
        int weaponReady, downUntil, rescue, fury, bond, armor;
        boolean momentum, aegis, resonance;
        Location fallen;

        void damage(Battle battle, int amount, int now, int count) {
            if (fallen != null || battle.health <= 0) return;
            battle.hurt(amount);
            if (battle.rescue(count)) {
                fallen = player.getLocation();
                downUntil = now + 60;
                rescue = 0;
                player.setGlowing(true);
                tell("<red>Powalenie • partner ma 15 s na ratunek!");
            }
        }

        void stand() {
            if (fallen != null) player.setGlowing(false);
            fallen = null;
            rescue = 0;
        }

        Arsenal.Chain chain = new Arsenal.Chain();
        /** The weapons the player owns and their settings; saved next to the roster. */
        final Loadout loadout;
        /** Attack state of the weapon in hand. */
        final Fighter fighter;
        /** The spot the running attack was aimed at. */
        Location spot;
        /** Where a dash attack started. */
        Location dashFrom;

        int dodgeReady, muteSwing, swapReady;
        /** Movement keys held (left, right, back) and the tick each was last pressed, for the double-tap dodge. */
        final boolean[] keys = new boolean[3];

        final int[] tapped = new int[3];
        /** A weapon that was just won and still waits for its reveal. */
        WeaponSpec reveal;

        boolean revealFresh;
        int revealAt;
        net.kyori.adventure.bossbar.BossBar hud;

        WeaponSpec weapon() {
            return fighter.weapon();
        }

        int path() {
            return loadout.state(weapon().id()).path;
        }

        /** Puts the weapon and the spare one on the hotbar. */
        void equip() {
            WeaponSpec weapon = weapon();
            player.getInventory().setItem(0, WeaponItems.held(weapon, loadout.state(weapon.id())));
            WeaponSpec spare =
                    loadout.spare().isEmpty() ? null : CombatData.armory().get(loadout.spare());
            ItemStack second = spare == null
                    ? item(org.bukkit.Material.GRAY_DYE, "<gray>Druga broń", "Wybierz ją w Zbrojowni (PPM na broni).")
                    : WeaponItems.held(spare, loadout.state(spare.id()));
            if (spare != null)
                second.editMeta(meta ->
                        meta.displayName(text("<!italic><gray>Zmień na: <" + spare.rarity().tag + ">" + spare.name())));
            player.getInventory().setItem(SPARE_SLOT, second);
            updateOffhand(player.getInventory().getHeldItemSlot());
            updatePathItems();
        }

        /** Paired weapons (daggers, gauntlets) show in both hands while the weapon slot is selected. */
        void updateOffhand(int slot) {
            var inventory = player.getInventory();
            if (weapon().kind().dual && slot == 0) {
                ItemStack main = inventory.getItem(0);
                if (main != null) inventory.setItemInOffHand(main.clone());
            } else if (WeaponItems.isWeapon(inventory.getItemInOffHand())) inventory.setItemInOffHand(null);
        }

        GuildMenu guildMenu;
        Inventory menu;
        /** The open menu of the new look (see {@link Screen}); null or stale when an old menu is open. */
        Screen screen;

        Member(Player player, NamespacedKey key) {
            this.player = player;
            this.key = key;
            roster = Roster.load(player.getPersistentDataContainer().get(key, PersistentDataType.STRING));
            String saved = player.getPersistentDataContainer().get(loadoutKey(), PersistentDataType.STRING);
            loadout = Loadout.load(saved, CombatData.armory());
            if (saved == null) inherit();
            fighter = new Fighter(CombatData.armory().get(loadout.equipped()));
            fighter.haste(path() == 1 ? 0.2 : 0);
        }

        private NamespacedKey loadoutKey() {
            return new NamespacedKey(key.getNamespace(), "bronie");
        }

        /** Players who unlocked weapons of the old arsenal keep their counterparts in the new one. */
        private void inherit() {
            String[] heirs = {"ignar", "terron", "arcanum", "umbra", "draven", "astra", "noctis", "solaris"};
            for (Arsenal old : Arsenal.values()) {
                WeaponSpec heir = CombatData.armory().get(heirs[old.ordinal()]);
                if (heir != null && roster.mastery[old.ordinal()] > 0) loadout.grant(heir);
            }
        }

        int completedDungeons() {
            return Plaza.get(this, "time_49") > 0 ? 50 : roster.unlocked;
        }

        void save() {
            player.getPersistentDataContainer().set(key, PersistentDataType.STRING, roster.save());
            player.getPersistentDataContainer().set(loadoutKey(), PersistentDataType.STRING, loadout.save());
        }

        void tell(String message) {
            player.sendMessage(text(message));
        }

        void selectPath(int path) {
            loadout.state(weapon().id()).path = path;
            fighter.haste(path == 1 ? 0.2 : 0);
            save();
            equip();
            tell(path == 0 ? "<gold>Siła • +15% obrażeń" : "<aqua>Skupienie • −20% odnowienia umiejętności");
        }

        private void updatePathItems() {
            player.getInventory()
                    .setItem(
                            STRENGTH_SLOT,
                            item(
                                    org.bukkit.Material.BLAZE_POWDER,
                                    "<gold>Siła",
                                    "+15% obrażeń tej broni",
                                    path() == 0 ? "<green>Aktywna" : "Kliknij, aby wybrać"));
            player.getInventory()
                    .setItem(
                            FOCUS_SLOT,
                            item(
                                    org.bukkit.Material.AMETHYST_SHARD,
                                    "<aqua>Skupienie",
                                    "−20% odnowienia umiejętności",
                                    path() == 1 ? "<green>Aktywne" : "Kliknij, aby wybrać"));
        }

        void bar() {
            player.getInventory().clear();
            equip();
            for (int i = 0; i < roster.team.size(); i++)
                player.getInventory().setItem(i + 1, hero(roster, roster.team.get(i)));
            player.getInventory().setItem(8, item(org.bukkit.Material.NETHER_STAR, "<light_purple>Legendy • PPM"));
        }
    }

    final Plaza plaza = new Plaza();
    /** Weapon combat of this room; ticks 20 times a second, the room itself 4 times. */
    final Fray fray = new Fray(this);

    final List<Member> party = new ArrayList<>();
    final List<ItemDisplay> models = new ArrayList<>();
    /** The previous room's enemies that are still playing their death. */
    private Pack graveyard;
    /** Heroes caught mid-cast: puffed up and leaning at their target until the next frame settles them. */
    private final java.util.Set<ItemDisplay> casting = new java.util.HashSet<>();

    final World world;
    final int x;
    Battle battle;
    Entity target;
    Pack pack;
    int started, gate;
    ItemDisplay portal;
    /** The mapped dungeon the party is walking through, or null in the lobby and in ten-room dungeons. */
    Delve delve;

    private void resetRoom() {
        if (pack != null) {
            // The enemies that fell last, often the final blow of the room, finish their death before they go.
            if (graveyard != null) graveyard.remove();
            graveyard = pack.retire();
        }
        pack = null;
        if (portal != null) portal.remove();
        portal = null;
        gate = 0;
    }

    private void openGate() {
        if (gauge != null) {
            gauge.removeAll();
            gauge = null;
        }
        show.clear();
        if (bossModel != null) bossModel.remove();
        bossModel = null;
        if (target != null) target.remove();
        target = null;
        resetRoom();
        if (delve != null) {
            gate = Integer.MAX_VALUE / 2;
            delve.cleared();
            return;
        }
        gate = frame + 32;
        portal = world.spawn(center().add(0, 1, -9), ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(new ItemStack(org.bukkit.Material.ENDER_EYE));
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTeleportDuration(5);
        });
        world.playSound(center(), Sound.BLOCK_END_PORTAL_SPAWN, .4f, 1.3f);
    }

    /** Starts the fight of the room the party has just walked into (mapped dungeons). */
    void engage() {
        resetRoom();
        enemy();
    }

    private void transition() {
        if (delve != null) {
            // Entering the next room is checked first: a fast player must not be pulled back by the leash.
            delve.roam();
            escort();
            return;
        }
        Location at = center().add(0, 0, -9);
        portal.teleport(at.clone().add(0, 1.4 + .3 * Math.sin(frame * .5), 0));
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12;
            world.spawnParticle(
                    Particle.END_ROD, at.clone().add(1.7 * Math.cos(a), 2 + 1.7 * Math.sin(a), 0), 1, 0, 0, 0, 0);
        }
        if (frame % 4 == 0)
            for (Member m : party)
                LegendsHud.notice(
                        m.player,
                        text("<aqua>Wejdź w bramę • sala " + battle.wave + "/10 • " + ((gate - frame + 3) / 4) + " s"),
                        22);
        if (frame < gate && party.stream().noneMatch(m -> m.player.getLocation().distanceSquared(at) < 4)) return;
        resetRoom();
        for (Member m : party)
            if (!m.player.teleport(spawn())) {
                finish("<red>Nie udało się przejść przez bramę.");
                return;
            }
        enemy();
    }

    BossModel bossModel;
    private final AttackShow show = new AttackShow();
    private int victoryFrames;
    private float aim;
    HatchAnimation reveal;
    private final java.util.Map<Integer, ItemDisplay> shells = new java.util.HashMap<>();

    private void updateShells() {
        for (int i = 0; i < 100; i++) {
            int egg = i;
            Location at = eggAt(i, 2.1);
            boolean visible = (reveal == null || reveal.egg != egg)
                    && party.stream().anyMatch(m -> m.player.getLocation().distanceSquared(at) < 42 * 42);
            if (!visible) {
                ItemDisplay shell = shells.remove(i);
                if (shell != null) shell.remove();
            } else if (!shells.containsKey(i)) {
                shells.put(i, world.spawn(at, ItemDisplay.class, shell -> {
                    shell.setPersistent(false);
                    shell.setItemStack(LegendMenu.shell(egg));
                    shell.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                    shell.customName(text("<gold>" + (egg + 1) + " • " + Atlas.SIGILS[egg % 10]));
                    shell.setCustomNameVisible(true);
                    var transform = shell.getTransformation();
                    transform.getScale().set(1.7f);
                    shell.setTransformation(transform);
                }));
            }
        }
    }

    int revision;

    void hideShell(int egg) {
        ItemDisplay shell = shells.remove(egg);
        if (shell != null) shell.remove();
    }

    private Location eggAt(int egg, double height) {
        var p = Colosseum.egg(egg);
        return center().add(p.x(), height + Colosseum.floorRise(p.x(), p.z()), p.z());
    }

    int near(Member m) {
        Location pos = m.player.getLocation();
        var facing = pos.getDirection();
        return Atlas.nearest(pos.getX() - x - .5 + facing.getX() * .8, pos.getZ() - .5 + facing.getZ() * .8);
    }

    int frame;

    final Guilds guilds;
    int floor, raidDay;

    Expedition(World world, int x, Guilds guilds) {
        this.guilds = guilds;
        this.world = world;
        this.x = x;
    }

    Location center() {
        if (arena != null && battle != null) return arena.clone();
        if (delve != null && battle != null) return delve.center();
        return new Location(
                world,
                x + 0.5,
                65,
                battle == null ? 0.5 : Route.z(battle.level, battle.wave - (gate > 0 ? 1 : 0)) + 0.5);
    }

    Location spawn() {
        if (delve != null && battle != null) return delve.spawn();
        Location at = center().add(0, 0, 6);
        at.setYaw(180);
        return at;
    }

    private final java.util.Map<Integer, TextDisplay> labels = new java.util.HashMap<>();

    private void updateGates() {
        for (int i = 0; i < 50; i++) {
            int level = i;
            var point = Colosseum.gate(i);
            Location at = center().add(point.x(), 0, point.z());
            boolean nearby = party.stream().anyMatch(m -> m.player.getLocation().distanceSquared(at) < 90);
            if (!nearby) {
                TextDisplay old = labels.remove(i);
                if (old != null) old.remove();
                continue;
            }
            boolean open = party.stream().allMatch(m -> m.roster.unlocked >= level);
            if (!labels.containsKey(i)) {
                labels.put(i, world.spawn(at.clone().add(0, 5.2, 0), TextDisplay.class, label -> {
                    label.setPersistent(false);
                    label.setBillboard(Display.Billboard.CENTER);
                    label.setViewRange(.3f);
                    label.text(text((open ? "<green>" : "<red>") + (level + 1) + " • " + Atlas.ROOMS[level % 5]
                            + "<newline><white>"
                            + (open ? (level == 0 ? "Start • pierwszy loch" : "Wejdź do portalu") : "Zablokowany")));
                }));
            }
            if (open) {
                for (int k = 0; k < 22; k++) {
                    double theta = k * Math.PI / 11 + frame * .13;
                    double side = Math.cos(theta) * .95;
                    world.spawnParticle(
                            Particle.END_ROD, at.clone().add(side, 2.3 + 1.8 * Math.sin(theta), 0), 1, 0, 0, 0, 0);
                }
            }
            world.spawnParticle(
                    open ? Particle.END_ROD : Particle.PORTAL, at.clone().add(0, 2, 0), 12, .45, 1, .45, .02);
        }
    }

    private boolean enterGate() {
        for (Member m : party) {
            Location p = m.player.getLocation();
            int level = Colosseum.gateAt(p.getX() - x - .5, p.getZ() - .5, 1.55);
            if (level < 0) continue;
            if (party.stream().anyMatch(a -> a.roster.unlocked < level)) {
                m.tell("<red>Każdy gracz musi najpierw ukończyć dungeon " + level + ".");
                var landing = Colosseum.gateLanding(level);
                m.player.teleport(center().add(landing.x(), 0, landing.z()));
            } else {
                start(level);
                return true;
            }
        }
        return false;
    }

    private final java.util.Map<Display, Integer> transientDisplays = new java.util.HashMap<>();

    private void leaveDelve() {
        if (delve != null) delve.close();
        delve = null;
    }

    void clear() {
        if (party.isEmpty()) leaveDelve();
        plaza.clear();
        show.clear();
        fray.clear();
        if (gauge != null) gauge.removeAll();
        gauge = null;
        transformStart = -1;
        resetRoom();
        if (graveyard != null) graveyard.remove();
        graveyard = null;
        transientDisplays.keySet().forEach(Entity::remove);
        transientDisplays.clear();
        labels.values().forEach(Entity::remove);
        labels.clear();
        shells.values().forEach(Entity::remove);
        shells.clear();
        models.forEach(Entity::remove);
        models.clear();
        casting.clear();
        if (reveal != null) reveal.remove();
        reveal = null;
        if (bossModel != null) bossModel.remove();
        bossModel = null;
        if (target != null) target.remove();
        target = null;
    }

    void refresh() {
        clear();
        if (battle == null) {
            plaza.build(this);
            updateShells();
        }
        for (Member m : party) {
            m.bar();
            m.practice = 0;
            if (battle == null) {
                m.player
                        .getInventory()
                        .setItem(
                                6,
                                item(
                                        org.bukkit.Material.RECOVERY_COMPASS,
                                        "<gold>Podróże • PPM",
                                        "Lochy i szybka podróż po Koloseum"));
            }
        }
        spawnHeroes();
    }

    /** Spawns the companion models that walk beside every player. */
    private void spawnHeroes() {
        for (Member m : party) {
            for (int id : heroes(m)) {
                ItemStack icon = hero(m.roster, id);
                Location pos = m.player.getLocation().add(0, 1.15, 0);
                ItemDisplay model = world.spawn(pos, ItemDisplay.class, e -> {
                    e.setPersistent(false);
                    e.setItemStack(icon);
                    e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                    e.setTeleportDuration(5);
                    if (m.roster.stars[id] > 0) {
                        e.setBrightness(new Display.Brightness(15, 15));
                        e.setGlowing(true);
                        e.setGlowColorOverride(org.bukkit.Color.fromRGB(
                                switch (m.roster.stars[id]) {
                                    case 1 -> 0xffc33c;
                                    case 2 -> 0x55efff;
                                    case 4 -> 0xfff3a5;
                                    case 5 -> 0x9725ff;
                                    default -> 0xf094ff;
                                }));
                    }
                    var transform = e.getTransformation();
                    transform.getScale().set(1.3f + 0.18f * m.roster.stars[id]);
                    e.setTransformation(transform);
                });
                models.add(model);
            }
        }
    }

    void resetOffers() {
        revision++;
        for (Member m : party) {
            m.accepted = false;
            m.offer = -1;
        }
    }

    void start(int zone) {
        challenge(Challenge.NORMAL, zone);
    }

    // ------------------------------------------------------------------ admin test arena

    /** Middle of the admin's test arena while it runs, otherwise null. */
    private Location arena;
    /** Test arena only: the party fights without its companions. */
    boolean solo;

    boolean practising() {
        return arena != null && battle != null;
    }

    /** The companions that fight beside a player: none while the test arena runs without them. */
    List<Integer> heroes(Member m) {
        return solo ? List.of() : m.roster.team;
    }

    /**
     * Opens the admin's test arena: the first hall of the old ten-room layout of that dungeon, empty until enemies
     * are summoned. Nothing is won there and a knockout only refills the health.
     */
    void practice(int level) {
        clear();
        resetOffers();
        leaveDelve();
        battle = new Battle(level, party.size());
        battle.practice = true;
        battle.progress = "trening";
        arena = new Location(world, x + .5, 65, Route.z(level, 1) + .5);
        started = frame;
        for (Member m : party) {
            m.menu = null;
            m.player.closeInventory();
            java.util.Arrays.fill(m.ready, 0);
            m.stand();
            m.chain = new Arsenal.Chain();
            if (!m.player.teleport(spawn())) {
                finish("<red>Nie udało się wejść na arenę testową.");
                return;
            }
        }
        refresh();
        restArena();
        for (Member m : party) {
            m.player.showTitle(Title.title(text("<gold>Arena testowa"), text("<aqua>" + Atlas.dungeon(level))));
            m.tell("<gold>Arena testowa • <gray>/legendy admin moby <rodzaj> [ile] [kraina], /legendy admin boss,"
                    + " /legendy admin kompani, /legendy admin wyczysc, /legendy admin koniec");
        }
    }

    /** Removes the enemies and any boss of the test arena and leaves it empty, ready for the next summon. */
    void restArena() {
        if (gauge != null) gauge.removeAll();
        gauge = null;
        show.clear();
        warning = null;
        transformStart = -1;
        counterUntil = 0;
        if (bossModel != null) bossModel.remove();
        bossModel = null;
        if (target != null) target.remove();
        target = null;
        resetRoom();
        battle.wave = 1;
        battle.awakened = false;
        battle.freeze = 0;
        battle.fire = 0;
        pack = Pack.empty(center(), battle, frame);
    }

    /** Summons enemies in front of the player who asked (test arena). */
    void summon(Member m, int id, int count) {
        if (pack == null) restArena();
        var ahead = m.player.getLocation().getDirection().setY(0);
        if (ahead.lengthSquared() < .01) ahead = new org.bukkit.util.Vector(0, 0, -1);
        Location at = m.player.getLocation().add(ahead.normalize().multiply(5));
        at.setY(65);
        // Summons never land outside the hall, where nobody could reach them.
        if (at.distanceSquared(center()) > 12 * 12)
            at = center().add(at.toVector()
                    .subtract(center().toVector())
                    .setY(0)
                    .normalize()
                    .multiply(12));
        pack.summon(at, id, count, frame);
        target = pack.resolve(null, 0);
    }

    /** Calls the boss or a mini-boss of this dungeon into the test arena. */
    void summonBoss(boolean mini) {
        restArena();
        battle.wave = mini ? 3 : Battle.FINAL;
        battle.enemy = battle.maxEnemy();
        enemy();
    }

    /** Shows or hides the companions in the test arena; with them hidden only the weapon deals damage. */
    void toggleSolo() {
        solo = !solo;
        models.forEach(Entity::remove);
        models.clear();
        casting.clear();
        spawnHeroes();
    }

    /** A started expedition counts as a game played, like in the other modes: then the menu lets the player rate Legendy. */
    private static void countGame(java.util.UUID id) {
        ProfileService profiles = Bukkit.getServicesManager().load(ProfileService.class);
        if (profiles != null && profiles.profile(id).isPresent()) {
            profiles.recordStat(id, Stats.gamesPlayed("legendy"), 1);
        }
    }

    void challenge(Challenge mode, int zone) {
        if (mode != Challenge.NORMAL && party.stream().anyMatch(m -> Plaza.get(m, "time_49") == 0)) {
            party.forEach(m -> m.tell("<yellow>Każdy gracz musi ukończyć 50. loch. Sprawdź Salę rekordów."));
            return;
        }
        floor = 1;
        raidDay = Plaza.today();
        if (party.stream().anyMatch(m -> m.roster.unlocked < zone)) {
            party.forEach(m -> m.tell("<red>Każdy gracz musi odblokować tę krainę."));
            return;
        }
        clear();
        resetOffers();
        battle = new Battle(zone, party.size(), mode, floor);
        started = frame;
        leaveDelve();
        if (mode == Challenge.NORMAL && Delve.covers(zone)) delve = new Delve(this, zone);

        for (Member m : party) {
            m.menu = null;
            m.player.closeInventory();
            java.util.Arrays.fill(m.ready, 0);
            m.weaponReady = 0;
            m.stand();
            var id = m.player.getUniqueId();
            m.momentum = guilds.crown(id, 0);
            m.aegis = guilds.crown(id, 1);
            m.resonance = guilds.crown(id, 2);
            m.fury = guilds.rank(id, 0);
            m.armor = guilds.rank(id, 1);
            m.bond = guilds.rank(id, 2);
            m.tell("<gold>" + mode.title + " • Furia " + m.fury + " • Bastion " + m.armor + " • Więź " + m.bond);
            m.chain = new Arsenal.Chain();
            if (!m.player.teleport(spawn())) {
                finish("<red>Nie udało się wejść na arenę.");
                return;
            }
            countGame(id);
            m.tell("<yellow>LPM • combo   Shift+LPM • mocny atak   PPM / Shift+PPM • umiejętności   F • ultimate  "
                    + " Q lub 2× A/S/D • unik   8 • druga broń   2–5 • pomocnicy");
        }
        refresh();
        if (delve != null) {
            gate = Integer.MAX_VALUE / 2;
            delve.begin();
            return;
        }
        enemy();
    }

    void enemy() {
        battle.shield = Math.max(
                battle.shield, party.stream().mapToInt(m -> 3 * m.armor).max().orElse(0));
        if (bossModel != null) bossModel.remove();
        bossModel = null;
        if (target != null) target.remove();
        show.clear();
        warning = null;
        nextWarning = frame + 8;
        sequence = 0;
        for (Member m : party) m.link = new Affinity.Link();
        counterUntil = 0;
        boolean boss = battle.boss();
        // Enemies of the previous room, and the deaths they still play, never stay behind in the world.
        if (pack != null) pack.remove();
        pack = null;
        if (!boss && !battle.mini()) {
            if (delve != null) {
                pack = delve.muster();
                target = pack.units.getFirst().model;
                return;
            }
            pack = new Pack(center(), battle, party.size(), frame);
            target = pack.units.getFirst().model;
            String name = (battle.zone == 0 ? Route.FOREST : Route.SITES)[battle.wave - 1];
            for (Member m : party)
                m.player.showTitle(
                        Title.title(text("<gold>" + name), text("<aqua>Sala " + battle.wave + "/10 • " + pack.hint())));
            return;
        }
        Class<? extends Mob> type = switch (battle.zone) {
            case 0 -> boss ? Ravager.class : Vindicator.class;
            case 1 -> boss ? Evoker.class : Husk.class;
            case 3 -> boss ? IronGolem.class : Drowned.class;
            case 4 -> boss ? IronGolem.class : Spider.class;
            case 5 -> boss ? IronGolem.class : Blaze.class;
            case 6 -> boss ? IronGolem.class : Pillager.class;
            case 7 -> boss ? IronGolem.class : Silverfish.class;
            case 8 -> boss ? IronGolem.class : Vex.class;
            case 9 -> boss ? IronGolem.class : Endermite.class;
            default -> boss ? IronGolem.class : Stray.class;
        };
        if (battle.mini()) {
            type = switch (battle.wave) {
                case 3 -> Vindicator.class;
                case 6 -> WitherSkeleton.class;
                default -> Ravager.class;
            };
            nextWarning = frame + 7;
            party.forEach(
                    m -> m.player.showTitle(Title.title(text("<gold>MINIBOSS"), text("<yellow>" + battle.name()))));
        }
        target = world.spawn(center().add(0, 0, -4), type, e -> {
            e.setAI(false);
            e.setGravity(false);
            e.setCollidable(false);
            e.setPersistent(false);
            e.setInvulnerable(true);
            e.setInvisible(boss || battle.mini());
            if (battle.mini()) {

                var scale = e.getAttribute(org.bukkit.attribute.Attribute.SCALE);
                if (scale != null) scale.setBaseValue(1.45);
            }
            e.setCustomNameVisible(!boss && !battle.mini());
        });
        target.customName(text("<gold>" + battle.name()));
        if (boss || battle.mini()) {
            bossModel = new BossModel(target.getLocation(), battle.zone, frame, battle.mini() ? battle.wave / 3 : 0);
            aim = 0;
            if (gauge != null) gauge.removeAll();
            gauge = org.bukkit.Bukkit.createBossBar(
                    battle.name(),
                    boss ? org.bukkit.boss.BarColor.RED : org.bukkit.boss.BarColor.YELLOW,
                    org.bukkit.boss.BarStyle.SEGMENTED_10);
            for (Member m : party) gauge.addPlayer(m.player);
            if (!boss) return;
            if (battle.awakened) bossModel.awaken();
            party.forEach(m -> m.player.showTitle(Title.title(text("<red>BOSS"), text("<gold>" + battle.name()))));
        }
    }

    private org.bukkit.boss.BossBar gauge;
    private int transformStart = -1;

    private boolean shifting() {
        return battle != null && gate == 0 && bossModel != null && battle.atThreshold();
    }

    private boolean phaseStep() {
        if (battle == null || gate > 0 || bossModel == null) return false;
        boolean changing = battle.boss() && shifting();
        if (gauge != null) {
            gauge.setProgress(Math.clamp((double) battle.enemy / battle.maxEnemy(), 0, 1));
            gauge.setTitle(
                    (changing ? "PRZEMIANA" : battle.awakened ? "II • " + Hazard.FORMS[battle.zone] : battle.name())
                            + "  HP " + Math.max(0, battle.enemy) + " / " + battle.maxEnemy());
        }
        if (!changing) return false;
        if (transformStart < 0) {
            transformStart = frame;
            show.cancel();
            warning = null;
            counterUntil = 0;
            sequence = 0;
            bossModel.prepare(0);
            if (gauge != null) gauge.setColor(org.bukkit.boss.BarColor.PURPLE);
            for (Member m : party) {
                m.chain.perfect = 0;
                m.player.showTitle(Title.title(
                        text("<light_purple><bold>FAZA II"),
                        text("<gold>" + Hazard.FORMS[battle.zone]),
                        Title.Times.times(
                                java.time.Duration.ofMillis(150),
                                java.time.Duration.ofMillis(1200),
                                java.time.Duration.ofMillis(350))));
            }
            world.playSound(center(), Sound.BLOCK_BEACON_ACTIVATE, 1, .65f);
        }
        int elapsed = frame - transformStart;
        if (elapsed < 8) {
            bossModel.transform(frame, elapsed, aim);
            if (elapsed == 4) {
                world.spawnParticle(Particle.EXPLOSION, target.getLocation().add(0, 2, 0), 6, 1, 1, 1, .03);
                for (int i = 0; i < 12; i++) {
                    double angle = i * Math.PI / 6;
                    Location point = center().add(5 * Math.cos(angle), .1, 5 * Math.sin(angle));
                    BlockDisplay fragment = world.spawn(point, BlockDisplay.class, e -> {
                        e.setPersistent(false);
                        e.setBlock(Islands.FLOOR[battle.zone].createBlockData());
                        e.setTeleportDuration(5);
                        e.setTransformationMatrix(new org.joml.Matrix4f()
                                .rotateY((float) angle)
                                .rotateX(.6f)
                                .scale(.65f));
                    });
                    transientDisplays.put(fragment, frame + 4);
                }
            }
            return true;
        }
        battle.awakened = true;
        nextWarning = frame;
        transformStart = -1;
        return false;
    }

    private Hazard warning;
    /** The rhythm of the boss attack under way: warning, hit, recovery (see Tempo); and the frame it was announced. */
    private Tempo tempo;

    private int warnedAt;
    private int sequence, counterUntil;
    private int impactFrame;
    private int nextWarning;

    void preview(Member m) {
        int slot = m.player.getInventory().getHeldItemSlot();
        if (slot == 0) {
            fray.press(m, m.player.isSneaking() ? Slot.SKILL2 : Slot.SKILL1);
            return;
        }
        if (frame < m.previewReady) return;
        Location eye = m.player.getEyeLocation();
        if (slot >= 1 && slot <= m.roster.team.size()) {
            int hero = m.roster.team.get(slot - 1);
            m.previewReady = frame + 8;
            Particle particle = switch (Affinity.of(hero)) {
                case FIRE -> Particle.FLAME;
                case ICE -> Particle.SNOWFLAKE;
                case WIND -> Particle.CLOUD;
                case WATER -> Particle.SPLASH;
                case STORM -> Particle.ELECTRIC_SPARK;
                case SHADOW -> Particle.PORTAL;
            };
            Location end = practiceEnd(eye, 4);
            world.spawnParticle(particle, end, 40, .55, .65, .55, .08);
            m.player.playSound(end, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1, 1.3f);
            m.player.sendActionBar(text("<aqua>Próba • " + Roster.SKILLS[hero]));
        }
    }

    private Location practiceEnd(Location start, double reach) {
        var dir = start.getDirection();
        var hit = world.rayTraceBlocks(start, dir, reach);
        return hit == null
                ? start.clone().add(dir.multiply(reach))
                : hit.getHitPosition().toLocation(world);
    }

    /** Left click: the next attack of the combo, or the heavy attack while sneaking. */
    void strike(Member m) {
        if (fray.now <= m.muteSwing) return;
        fray.press(m, m.player.isSneaking() ? Slot.HEAVY : Slot.BASIC);
    }

    /** The swap-hands key: the ultimate. */
    void swap(Member m) {
        fray.press(m, Slot.ULTIMATE);
    }

    /** True while weapons can hit something: a fight is on and nothing (gate, boss change, victory) pauses it. */
    boolean engaged() {
        return battle != null && gate == 0 && victoryFrames == 0 && !shifting() && battle.enemy > 0;
    }

    /** True in the short window after the whole party dodged a boss attack; hits count for more. */
    boolean countering() {
        return frame < counterUntil;
    }

    /** Cuts down a shadow servant in front of {@code eye}, if one is in reach. */
    boolean cutShade(Location eye, double reach) {
        return show.strike(eye, reach);
    }

    /** Starts the short window in which a dodging player cannot be hit; a dodge at the last moment is perfect. */
    void evade(Member m) {
        m.chain.dash = frame + Fray.DODGE_COOLDOWN / 5 + 1;
        m.chain.evade = frame + 2;
        Location here = m.player.getLocation();
        if (warning != null
                && impactFrame - frame <= 2
                && warning.hits(here.getX() - center().getX(), here.getZ() - center().getZ()))
            m.chain.perfect = impactFrame;
    }

    private void pursue(Location origin, Location goal) {
        Location at = target.getLocation();
        var direction = goal.toVector().subtract(at.toVector()).setY(0);
        double distance = direction.length();
        if (distance < .01) return;
        aim = (float) Math.atan2(direction.getX(), direction.getZ());
        if (distance < 2.6) return;
        double speed = battle.mini() ? .4 : battle.awakened ? .46 : .32;
        var forward = direction.normalize().multiply(Math.min(speed, distance - 2.6));
        for (var offset : List.of(
                forward,
                forward.clone().rotateAroundY(Math.PI / 3),
                forward.clone().rotateAroundY(-Math.PI / 3))) {
            Location next = at.clone().add(offset);
            if (next.distanceSquared(origin) > 88
                    || !next.getBlock().isPassable()
                    || !next.clone().add(0, 1, 0).getBlock().isPassable()
                    || !next.clone().subtract(0, 1, 0).getBlock().getType().isSolid()) continue;
            if (target.teleport(next)) bossModel.walk(next, offset.length());
            break;
        }
    }

    private Entity companionTarget(Location owner, int index) {
        if (battle == null || gate > 0 || battle.enemy <= 0) return null;
        if (pack == null) return target != null && target.isValid() ? target : null;
        var nearby = pack.units.stream()
                .filter(u -> u.hp > 0 && u.model.getLocation().distanceSquared(owner) <= 18 * 18)
                .sorted(java.util.Comparator.comparingDouble(
                        u -> u.model.getLocation().distanceSquared(owner)))
                .limit(3)
                .toList();
        return nearby.isEmpty() ? null : nearby.get(index % nearby.size()).model;
    }

    private Location moveCompanion(Member member, ItemDisplay model, int index, int total) {
        Location owner = member.player.getLocation();
        Entity enemy = member.fallen == null ? companionTarget(owner, index) : null;
        Location focus = enemy == null ? null : enemy.getLocation();
        var forward = owner.getDirection().setY(0);
        if (forward.lengthSquared() < .01) forward.setZ(1);
        forward.normalize();
        var side = new org.bukkit.util.Vector(-forward.getZ(), 0, forward.getX());
        Location destination = owner.clone()
                .subtract(forward.clone().multiply(1.55))
                .add(side.multiply((index - (total - 1) / 2d) * 1.25));
        if (focus != null) {
            var away = owner.toVector().subtract(focus.toVector()).setY(0);
            if (away.lengthSquared() < .01) away = forward.clone().multiply(-1);
            double separation = Math.clamp(away.length() - 1.5, 4.5, 8);
            away.normalize();
            double flank = (index - (total - 1) / 2d) * 1.55;
            destination = focus.clone()
                    .add(away.clone().multiply(separation))
                    .add(-away.getZ() * flank, 0, away.getX() * flank);
            destination.setY(owner.getY());
            var radial = destination.toVector().subtract(center().toVector()).setY(0);
            double reach = delve != null ? delve.reach() : 12;
            if (radial.lengthSquared() > reach * reach)
                destination = center().add(radial.normalize().multiply(reach));
        }
        destination.add(0, 1 + Math.sin(frame * .72 + index) * .13, 0);
        Location here = model.getLocation();
        double distance = destination.distance(here);
        if (distance > 12 || !here.getBlock().isPassable()) here = destination;
        else if (distance > .85) {
            var offset =
                    destination.toVector().subtract(here.toVector()).normalize().multiply(.85);
            here.add(offset);
        } else here = destination;
        // In a fight the companion keeps its eyes on the enemy it attacks; out of one it looks where its owner looks.
        // It turns a little every frame, the short way round (Facing), and the model is drawn turned half a circle.
        var looking = focus != null ? focus.toVector().subtract(here.toVector()).setY(0) : forward;
        float yaw = model.getLocation().getYaw();
        if (looking.lengthSquared() > .01)
            yaw = Facing.turn(yaw, Facing.yaw(looking.getX(), looking.getZ()) + 180, Facing.COMPANION);
        here.setYaw(yaw);
        here.setPitch(0);
        model.teleport(here);
        return here;
    }

    private void companionVolley() {
        int modelIndex = 0;
        for (Member member : party) {
            List<Integer> team = heroes(member);
            for (int i = 0; i < team.size(); i++) {
                ItemDisplay model = models.get(modelIndex++);
                Location from = model.getLocation();
                if (member.fallen != null || battle.enemy <= 0) continue;
                Entity victim = companionTarget(member.player.getLocation(), i);
                if (victim == null) continue;
                Location to = victim.getLocation().add(0, pack == null ? victim.getHeight() * .6 : 1, 0);
                if (from.distanceSquared(to) > 20 * 20) continue;
                int id = team.get(i);
                Particle trail = switch (Affinity.of(id)) {
                    case FIRE -> Particle.FLAME;
                    case ICE -> Particle.SNOWFLAKE;
                    case WIND -> Particle.CLOUD;
                    case WATER -> Particle.SPLASH;
                    case STORM -> Particle.ELECTRIC_SPARK;
                    case SHADOW -> Particle.WITCH;
                };
                var path = to.toVector().subtract(from.toVector());
                int steps = Math.clamp((int) Math.ceil(path.length() * 2), 5, 24);
                for (int j = 0; j < steps; j++) {
                    double t = (double) j / steps;
                    Location point = from.clone().add(path.clone().multiply(t)).add(0, Math.sin(Math.PI * t) * .55, 0);
                    world.spawnParticle(trail, point, 1, .02, .02, .02, .01);
                }
                world.spawnParticle(Particle.CRIT, to, 7, .2, .2, .2, .06);
                // A companion faces the enemy it strikes, whatever it was looking at a moment ago.
                model.setRotation(Facing.yaw(to.getX() - from.getX(), to.getZ() - from.getZ()) + 180, 0);
                int before = battle.enemy;
                battle.enemy -= Battle.companionDamage(member.roster, id, !battle.boss() && !battle.mini());
                if (pack != null) target = pack.resolve(victim, 0);
                fray.heroHit(member, id, i, victim, model, to, Math.min(before, before - battle.enemy));
                heroPose(model, member.roster.stars[id], true);
                casting.add(model);
            }
        }
    }

    /**
     * A hero's size by its stars; while casting it puffs up and leans at its target. The model faces -z, as an item
     * display draws its item turned half a circle.
     */
    private static void heroPose(ItemDisplay model, int stars, boolean cast) {
        float size = 1.3f + 0.18f * stars;
        model.setInterpolationDelay(0);
        model.setInterpolationDuration(cast ? 2 : 4);
        model.setTransformationMatrix(
                cast
                        ? new org.joml.Matrix4f().translate(0, .1f, -.3f).scale(size * 1.2f)
                        : new org.joml.Matrix4f().scale(size));
    }

    private boolean shadeHint;

    private void summonShades(Location origin, boolean rage) {
        int count = Shades.wave(sequence, rage, show.shades.alive().size());
        if (count == 0) return;
        show.summon(count, origin, frame);
        for (Member m : party) {
            m.player.addPotionEffect(new org.bukkit.potion.PotionEffect(
                    org.bukkit.potion.PotionEffectType.DARKNESS, 70, 0, false, false, false));
            if (!shadeHint) m.tell("<dark_purple>Sługi cienia wychodzą z mroku • zetnij je bronią, zanim cię dopadną!");
        }
        shadeHint = true;
    }

    private void prowl(Location origin) {
        List<double[]> prey = new ArrayList<>();
        for (Member m : party) {
            Location pos = m.player.getLocation();
            prey.add(
                    m.fallen != null || frame <= m.chain.evade
                            ? null
                            : new double[] {pos.getX() - origin.getX(), pos.getZ() - origin.getZ()});
        }
        for (int index : show.prowl(prey, frame)) {
            Member m = party.get(index);
            m.damage(battle, Shades.BITE, frame, party.size());
            m.player.playHurtAnimation(0);
            LegendsHud.notice(m.player, text("<dark_purple>Sługa cienia cię dopadł!"), 24);
        }
    }

    private void bossAttack() {
        if ((!battle.mini() && bossModel == null) || battle.enemy <= 0) return;
        Location origin = center();
        boolean shadow = battle.boss() && battle.zone == 9;
        boolean rage = battle.awakened;
        if (battle.freeze > 0) {
            impactFrame++;
            nextWarning++;
            warnedAt++;
            world.spawnParticle(Particle.SNOWFLAKE, target.getLocation().add(0, 2, 0), 18, 1, 1, 1, .02);
            return;
        }
        prowl(origin);
        if (warning == null) {
            Member focus = party.get((frame / 3) % party.size());
            if (focus.fallen != null) focus = party.get(1 - party.indexOf(focus));
            Location pos = focus.player.getLocation();
            pursue(origin, pos);
            if (frame < nextWarning) {
                bossModel.pose(frame, aim, 0, 0);
                return;
            }
            int move = rage ? Hazard.secondMove(sequence++) : Hazard.attack(battle.wave, sequence++);
            if (move == Hazard.SIGNATURE) bossModel.echoes(origin);
            bossModel.prepare(move);
            if (shadow) {
                double angle = sequence * Math.PI / 2;
                Location next = origin.clone().add(4 * Math.sin(angle), 0, -4 * Math.cos(angle));
                Location previous = target.getLocation();
                if (target.teleport(next)) {
                    bossModel.warp(next);
                    world.spawnParticle(Particle.REVERSE_PORTAL, previous.add(0, 2, 0), 55, .65, 1, .65, .1);
                    world.spawnParticle(Particle.PORTAL, next, 65, .45, 1, .45, .2);
                    world.playSound(next, Sound.ENTITY_ENDERMAN_TELEPORT, 1, 1.4f);
                }
            }
            Location caster = target.getLocation();
            warning = new Hazard(
                    battle.zone,
                    pos.getX() - origin.getX(),
                    pos.getZ() - origin.getZ(),
                    rage,
                    move,
                    caster.getX() - origin.getX(),
                    caster.getZ() - origin.getZ());
            aim = (float) Math.atan2(pos.getX() - caster.getX(), pos.getZ() - caster.getZ());
            tempo = Tempo.of(move, rage, shadow);
            warnedAt = frame;
            impactFrame = tempo.impact(frame);
            world.playSound(origin, Sound.BLOCK_NOTE_BLOCK_BASS, 1, .65f + .2f * (move % 3));
            party.forEach(m -> LegendsHud.notice(m.player, text("<gold><bold>" + warning.cue()), 32));
            show.begin(warning, origin, caster, frame);
            if (shadow) summonShades(origin, rage);
        }
        if (warning != null) {
            boolean impact = frame >= impactFrame;
            if (impact) show.impact(frame);
            else show.windup(frame, impactFrame);
            // Half a second before the hit a bright tick says "now": the last moment to step out.
            if (impactFrame - frame == 2) world.playSound(origin, Sound.BLOCK_NOTE_BLOCK_BELL, 1.2f, 1.6f);
            // The floor marks announce the attack; particles only add sparkle during the windup.
            for (int x = -11; x <= 11; x++)
                for (int z = -11; z <= 11; z++) {
                    if (x * x + z * z > 120 || !impact && (x + z + frame) % 3 != 0 || !warning.hits(x, z)) continue;
                    Location point = origin.clone().add(x, .15, z);
                    world.spawnParticle(
                            bossModel == null ? Particle.FLAME : bossModel.element(),
                            point,
                            impact ? 5 : 1,
                            .08,
                            impact ? .6 : .02,
                            .08,
                            impact ? .1 : 0);
                }
            if (impact) {
                boolean avoided = true;
                for (Member m : party) {
                    Location pos = m.player.getLocation();
                    if (m.fallen != null) continue;
                    if (frame <= m.chain.evade) {
                        if (m.chain.perfect == frame) {
                            m.chain.charge(25);
                            if (m.aegis) battle.shield = Math.min(35, battle.shield + 12);
                            m.fighter.energize(40);
                            m.player.playSound(pos, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1, 1.8f);
                            m.tell("<aqua>Perfekcyjny unik! +25% ultimate • +40 energii");
                        }
                        continue;
                    }
                    if (warning.hits(pos.getX() - origin.getX(), pos.getZ() - origin.getZ())) {
                        avoided = false;
                        m.damage(battle, battle.mini() ? 8 + battle.wave : 20, frame, party.size());
                        m.player.playHurtAnimation(0);
                    }
                }
                if (avoided) {
                    counterUntil = frame + 8;
                    party.forEach(m -> LegendsHud.notice(m.player, text("<green>Unik! • 2 s na kontrę ×1,5"), 32));
                }
                bossModel.clearEchoes();
                bossModel.strike();
                bossModel.recover(tempo.recover());
                world.playSound(
                        origin,
                        switch (battle.zone) {
                            case 0 -> Sound.ENTITY_GENERIC_EXPLODE;
                            case 1 -> Sound.BLOCK_BEACON_DEACTIVATE;
                            case 3 -> Sound.ENTITY_GENERIC_SPLASH;
                            case 4 -> Sound.BLOCK_SLIME_BLOCK_BREAK;
                            case 5 -> Sound.ENTITY_GENERIC_EXPLODE;
                            case 6 -> Sound.ENTITY_PLAYER_ATTACK_SWEEP;
                            case 7 -> Sound.BLOCK_AMETHYST_BLOCK_CHIME;
                            case 8 -> Sound.ENTITY_LIGHTNING_BOLT_THUNDER;
                            case 9 -> Sound.ENTITY_ENDERMAN_TELEPORT;
                            default -> Sound.BLOCK_GLASS_BREAK;
                        },
                        1.5f,
                        .7f);
                warning = null;
                nextWarning = tempo.next(frame);
            }
        }
        if (bossModel != null) bossModel.pose(frame, aim, warning == null ? 0 : tempo.windup(warnedAt, frame), 0);
    }

    void cast(Member m) {
        if (m.fallen != null) return;
        if (shifting() || gate > 0 || target == null || battle.enemy <= 0) return;
        if (victoryFrames > 0) return;
        int slot = m.player.getInventory().getHeldItemSlot();
        if (slot == 0) {
            fray.press(m, m.player.isSneaking() ? Slot.SKILL2 : Slot.SKILL1);
            return;
        }
        slot--;
        if (slot >= heroes(m).size() || frame < m.ready[slot]) return;
        int hero = m.roster.team.get(slot);
        int id = hero % Roster.GROUP;
        if (id == 10 && (battle.phoenix || battle.revived)) {
            m.tell("<yellow>Odrodzenie jest już aktywne lub wykorzystane.");
            return;
        }
        if (id == 11) for (Member ally : party) for (int i = 0; i < ally.ready.length; i++) ally.ready[i] -= 12;
        if (id == 9 && warning != null) {
            show.cancel();
            warning = null;
            bossModel.clearEchoes();
            nextWarning = frame + 12;
        }
        var pair = m.link.trigger(Affinity.of(hero), frame);
        battle.cast(hero, m.roster.power(hero) * (100 + 5 * m.bond) / 100);
        Affinity.enhance(battle, m.roster, hero, m.chain, pair);
        battle.atThreshold();
        m.tell("<aqua>" + Roster.SKILLS[hero]);
        m.ready[slot] = frame + Affinity.cooldown(m.roster, hero);
        m.player.getInventory().setHeldItemSlot(0);
        m.player.playSound(m.player, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1, 1);
        world.spawnParticle(
                switch (id) {
                    case 1, 6, 10 -> Particle.HEART;
                    case 2, 14 -> Particle.SNOWFLAKE;
                    case 3, 13 -> Particle.FLAME;
                    case 4, 8, 9, 12 -> Particle.END_ROD;
                    case 5, 7 -> Particle.SMOKE;
                    default -> Particle.CRIT;
                },
                id == 1 || id == 6 || id == 10 || id == 11 || id == 8
                        ? m.player.getLocation().add(0, 1, 0)
                        : target.getLocation().add(0, 1, 0),
                25,
                0.6,
                0.5,
                0.6,
                0.1);
        if (pair != null) {
            if (m.resonance) m.fighter.energize(40);
            m.tell("<gold>✦ " + pair.name);
            Location at = target.getLocation();
            world.playSound(at, Sound.BLOCK_BEACON_POWER_SELECT, 1, 1.35f);
            Particle spark = switch (pair) {
                case TORNADO -> Particle.FLAME;
                case CHAIN -> Particle.ELECTRIC_SPARK;
                case ECLIPSE -> Particle.SNOWFLAKE;
            };
            for (int n = 0; n < 40; n++) {
                double angle = n * .48, radius = pair == Affinity.Pair.TORNADO ? .6 + n * .065 : 2;
                world.spawnParticle(
                        spark,
                        at.clone().add(radius * Math.cos(angle), n * .08, radius * Math.sin(angle)),
                        2,
                        .06,
                        .06,
                        .06,
                        .01);
            }
        }
        if (pack != null)
            target = pack.resolve(null, pair == Affinity.Pair.TORNADO || pair == Affinity.Pair.CHAIN ? 6 : 0);
    }

    private void nextFloor() {
        int hp = battle.health;
        boolean used = battle.rescueUsed;
        Challenge mode = battle.mode;
        clear();
        floor++;
        battle = new Battle(mode.level(floor), party.size(), mode, floor);
        battle.rescueUsed = used;
        battle.health = Math.min(100, hp + 10);
        started = frame;
        for (Member m : party) {
            m.stand();
            m.tell("<gold>" + mode.title + " • " + floor);
            if (!m.player.teleport(spawn())) {
                finish("<red>Błąd przejścia");
                return;
            }
        }
        refresh();
        enemy();
    }

    private boolean rescue() {
        if (party.size() != 2 || battle == null) return false;
        for (Member m : party) {
            if (m.fallen == null) continue;
            Member partner = party.get(1 - party.indexOf(m));
            if (frame >= m.downUntil || battle.health <= 0) {
                finish("<red>Drużyna poległa");
                return true;
            }
            if (m.player.getLocation().distanceSquared(m.fallen) > .09) m.player.teleport(m.fallen);
            boolean helping =
                    partner.player.isSneaking() && partner.player.getLocation().distanceSquared(m.fallen) <= 9;
            m.rescue = helping ? m.rescue + 1 : 0;
            if (m.rescue >= 12) {
                m.stand();
                battle.health = Math.min(100, battle.health + 25);
                for (Member ally : party) {
                    ally.chain.evade = frame + 5;
                    ally.tell("<green>Ratunek udany! +25 ❤");
                }
                return false;
            }
            world.spawnParticle(Particle.HEART, m.fallen.clone().add(0, 2, 0), 1);
            if (frame % 2 == 0)
                LegendsHud.notice(
                        partner.player,
                        text("<gold>Przytrzymaj Shift do 3 bloków • " + m.rescue + "/12 • "
                                + ((m.downUntil - frame + 3) / 4) + " s"),
                        12);
            if (gate > 0) {
                gate++;
                return true;
            }
        }
        return false;
    }

    void step() {
        frame++;
        if (graveyard != null && !graveyard.fade(frame)) graveyard = null;
        if (battle != null) for (Member m : party) LegendsHud.send(m, this);
        show.fade(frame);
        transientDisplays.entrySet().removeIf(entry -> {
            var label = entry.getKey();
            if (frame >= entry.getValue()) {
                label.remove();
                return true;
            }
            label.teleport(label.getLocation().add(0, .27, 0));
            return false;
        });
        if (battle != null)
            for (Member m : party)
                if (frame <= m.chain.evade)
                    world.spawnParticle(Particle.CLOUD, m.player.getLocation(), 6, .2, .3, .2, .01);
        if (victoryFrames > 0) {
            bossModel.pose(frame, aim, 0, 1 - victoryFrames / 7f);
            if (--victoryFrames == 0) {
                if (battle.mode.continues(floor)) nextFloor();
                else finish("<gold>Zwycięstwo!");
            }
            return;
        }
        if (reveal != null && !reveal.tick()) {
            reveal.remove();
            reveal = null;
        }
        if (rescue()) return;
        if (gate > 0) {
            transition();
            return;
        }
        escort();
        if (battle == null && enterGate()) return;
        if (battle == null) {
            plaza.step(this);
            for (Member m : party)
                if (m.practice > 0) {
                    if (frame >= m.practice) {
                        m.tell("<gold>" + m.weapon().name() + " • " + m.score + " obrażeń • " + m.score / 10.0
                                + " DPS");
                        m.practice = 0;
                    } else
                        m.player.sendActionBar(text(
                                "<gold>Trening • " + m.score + " obrażeń • " + ((m.practice - frame + 3) / 4) + " s"));
                }
            for (var entry : shells.entrySet()) {
                int id = entry.getKey();
                ItemDisplay egg = entry.getValue();
                egg.setTeleportDuration(5);
                Location at = eggAt(id, 2.1 + .2 * Math.sin(frame * .45 + id));
                at.setYaw((frame * 5 + id * 17) % 360);
                egg.teleport(at);
            }
        }
        if (phaseStep()) return;
        if (pack != null) {
            pack.fade(frame);
            target = pack.resolve(null, 0);
            if (target != null || pack.pending()) {
                pack.step(party, frame);
                target = pack.resolve(null, 0);
            }
            if (pack.treasure > 0) {
                for (Member m : party) {
                    m.roster.gems += pack.treasure;
                    m.tell("<gold>Skarbnik • +" + pack.treasure + " ◆");
                }
                pack.treasure = 0;
            }
        } else if (battle != null) bossAttack();
        if (frame % 4 != 0) return;
        if (battle == null) {
            updateShells();
            updateGates();
            world.spawnParticle(Particle.END_ROD, center().add(0, 3, -4), 12, 1.4, 1.4, 0.2, 0.02);
            for (Member m : party) {
                if (m.practice > 0) continue;
                int egg = near(m);
                String label = egg < 0
                        ? "Północ • Wylęgarnia   Południe • Portale"
                        : Atlas.egg(egg) + " • " + Atlas.cost(egg) + " ◆ • PPM pokaż zawartość";
                int station = Plaza.near(m, this);
                if (station >= 0) label = Plaza.NAMES[station] + " • PPM na opiekunie lub Shift+PPM na slocie 1";
                else if (egg < 0) label = "7 • podróże   9 • menu";
                m.player.sendActionBar(text("<light_purple>◆ " + m.roster.gems + "   <white>" + label));
            }
            return;
        }
        if (pack == null) {
            if (!target.isValid()) enemy();
            target.setFireTicks(0);
            world.spawnParticle(Particle.CRIT, target.getLocation().add(0, 1, 0), 12, 0.4, 0.4, 0.4, 0.1);
        }
        boolean mini = battle.mini();
        Battle.Result result = battle.tick(
                party.stream().map(m -> m.roster).toList(),
                !battle.boss() && !mini,
                pack != null || party.stream().allMatch(m -> frame <= m.chain.evade),
                this::companionVolley);
        if (practising()) {
            if (battle.knockouts > 0) {
                battle.knockouts = 0;
                party.forEach(m -> m.tell("<red>Padłeś <gray>• na arenie testowej życie wraca do 100 ❤"));
            }
            if (pack == null && battle.enemy <= 0) {
                restArena();
                party.forEach(m -> m.tell("<gold>Pokonany • arena znów jest pusta"));
                return;
            }
        }
        if (result == Battle.Result.CLEAR || result == Battle.Result.WIN) {
            for (Member m : party) {
                if (pack != null && battle.wave == 6 && pack.crystal > 0) {
                    int reward = 15 * (battle.zone + 1);
                    m.roster.gems += reward;
                    m.tell("<aqua>Ocalono kryształ • +" + reward + " ◆");
                }
                m.save();
                m.tell("<aqua>+"
                        + (Roster.prize(battle.level, result == Battle.Result.WIN)
                                + (mini ? 12 * (battle.level + 1) : 0))
                        + " ◆   <green>+" + (result == Battle.Result.WIN ? 6 : mini ? 4 : 2) + " PD dla drużyny");
            }
            if (result == Battle.Result.WIN) {
                for (Member m : party) {
                    m.tell("<gold>Ocena " + Route.grade(frame - started - (delve != null ? Delve.PAR : 0), battle.taken)
                            + " • " + ((frame - started) / 4) + " s • strata " + battle.taken + " ❤");
                    if (battle.mode == Challenge.NORMAL) Plaza.victory(m, battle.level, frame - started);
                    fray.reward(m, battle.level);
                    if (battle.mode == Challenge.TOWER) Plaza.set(m, "tower", Math.max(floor, Plaza.get(m, "tower")));
                    m.page = m.roster.unlocked / 5;
                    m.tell("<gold>Dostępne wyprawy do poziomu " + (m.roster.unlocked + 1) + " • Jajka 1–"
                            + (m.roster.unlocked * 2 + 2));
                }
                try {
                    guilds.reward(party, battle.mode, battle.level, raidDay);
                } catch (java.io.UncheckedIOException ex) {
                    org.bukkit.Bukkit.getLogger()
                            .log(java.util.logging.Level.SEVERE, "Could not save guild rewards", ex);
                    party.forEach(m -> m.tell("<red>Błąd zapisu punktów gildii. Zgłoś to administracji."));
                }
                bossModel.clearEchoes();
                show.clear();
                if (gauge != null) gauge.setProgress(0);
                victoryFrames = 6;
                world.playSound(center(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1, 1);
                return;
            }
            openGate();
            return;
        }
        if (pack != null) target = pack.resolve(null, 0);
        if (result == Battle.Result.LOSS) {
            finish("<red>Porażka");
            return;
        }
        if (warning != null || frame < counterUntil) return;

        for (Member m : party) {
            if (m.player.hasResourcePack()) continue;
            Entity selected = pack == null ? null : pack.aim(m.player.getEyeLocation(), 12, .92);
            Pack.Unit seen = pack == null || selected == null
                    ? null
                    : pack.units.stream()
                            .filter(u -> u.model == selected)
                            .findFirst()
                            .orElse(null);
            String targetName = pack == null
                    ? battle.name()
                    : seen != null
                            ? seen.name()
                            : (delve != null ? pack.progress() : "Sala " + battle.wave) + " • " + pack.units.size()
                                    + " wrogów";
            m.player.sendActionBar(text("<gold>" + targetName + " <red>"
                    + (seen != null ? seen.hp + "/" + seen.max : battle.enemy) + " ❤   <aqua>×"
                    + m.fighter.streak(fray.now) + "  Q " + remaining(m.chain.dash)
                    + "  <green>HP " + battle.health + "/100"));
        }
    }

    /** Keeps players inside the playable area and their companions beside them. */
    private void escort() {
        int n = 0;
        for (Member m : party) {
            Location p = m.player.getLocation();
            if ((battle == null
                            ? !Colosseum.contains(p.getX() - x - .5, p.getZ() - .5)
                            : delve != null ? !delve.contains(p) : p.distanceSquared(center()) > 225)
                    || p.getY() < 64) m.player.teleport(spawn());
            List<Integer> team = heroes(m);
            for (int i = 0; i < team.size(); i++) {
                ItemDisplay model = models.get(n++);
                Location at = moveCompanion(m, model, i, team.size());
                int tier = m.roster.stars[team.get(i)];
                if (casting.remove(model)) heroPose(model, tier, false);
                if (tier > 0 && frame % 4 == i) {
                    double angle = frame * .32 + i;
                    Location spark =
                            at.clone().add(Math.cos(angle) * .8, .4 + Math.sin(angle) * .45, Math.sin(angle) * .8);
                    world.spawnParticle(
                            switch (tier) {
                                case 1 -> Particle.WAX_ON;
                                case 2 -> Particle.WAX_OFF;
                                case 4 -> Particle.TOTEM_OF_UNDYING;
                                case 5 -> Particle.REVERSE_PORTAL;
                                default -> Particle.END_ROD;
                            },
                            spark,
                            tier,
                            .08,
                            .08,
                            .08,
                            .01);
                }
            }
        }
    }

    private String remaining(int ready) {
        return ready <= frame ? "✔" : ((ready - frame + 3) / 4) + "s";
    }

    void finish(String title) {
        arena = null;
        solo = false;
        leaveDelve();
        clear();
        warning = null;
        victoryFrames = 0;
        battle = null;
        party.forEach(Member::stand);
        for (Member m : party) {
            m.player.teleport(spawn());
            m.player.showTitle(Title.title(text(title), text("<aqua>" + m.roster.gems + " ◆  •  PPM otwiera menu")));
        }
        refresh();
    }
}
