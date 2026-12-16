package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.*;

import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.title.Title;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.*;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

final class Expedition {
    static final class Member {
        final Player player;
        final Roster roster;
        final NamespacedKey key;
        final int[] ready = new int[4];
        int collection, page, egg = -1, offer = -1;
        boolean accepted;
        Affinity.Link link = new Affinity.Link();
        int panel = -1, guide, practice, score, practiceReady;
        Arsenal.Chain training = new Arsenal.Chain();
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

        Arsenal weapon = Arsenal.PHOENIX;
        Arsenal.Chain chain = new Arsenal.Chain();

        int rank() {
            return Math.min(3, roster.mastery[weapon.ordinal()] / 12);
        }

        int path() {
            return roster.path[weapon.ordinal()];
        }

        void equip() {
            int id = weapon.ordinal();
            ItemStack icon = item(
                    org.bukkit.Material.IRON_SWORD,
                    "<gold>" + weapon.label + " • " + rank() + "/3",
                    "LPM • combo   PPM • " + weapon.skill,
                    "Shift+PPM • następna broń",
                    "F • unik   Shift+F • ultimate",
                    "Trafienia " + roster.mastery[id] + " • ranga co 12",
                    "Ścieżka • " + (path() == 0 ? "Siła" : "Skupienie"));
            icon.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "legendy/arm" + id)));
            player.getInventory().setItem(0, icon);
        }

        GuildMenu guildMenu;
        Inventory menu;

        Member(Player player, NamespacedKey key) {
            this.player = player;
            this.key = key;
            roster = Roster.load(player.getPersistentDataContainer().get(key, PersistentDataType.STRING));
        }

        void save() {
            player.getPersistentDataContainer().set(key, PersistentDataType.STRING, roster.save());
        }

        void tell(String message) {
            player.sendMessage(text(message));
        }

        void bar() {
            player.getInventory().clear();
            equip();
            player.getInventory()
                    .setItem(5, item(org.bukkit.Material.BLAZE_POWDER, "<gold>PPM • Siła", "+10% obrażeń na rangę"));
            player.getInventory()
                    .setItem(
                            6,
                            item(
                                    org.bukkit.Material.AMETHYST_SHARD,
                                    "<aqua>PPM • Skupienie",
                                    "−0,75 s odnowienia mocy na rangę"));
            for (int i = 0; i < roster.team.size(); i++)
                player.getInventory().setItem(i + 1, hero(roster, roster.team.get(i)));
            player.getInventory().setItem(8, item(org.bukkit.Material.NETHER_STAR, "<light_purple>Legendy • PPM"));
        }
    }

    final Plaza plaza = new Plaza();
    final List<Member> party = new ArrayList<>();
    final List<ItemDisplay> models = new ArrayList<>();
    final World world;
    final int x;
    Battle battle;
    Entity target;
    Pack pack;
    int started, gate;
    ItemDisplay portal;

    private void resetRoom() {
        if (pack != null) pack.remove();
        pack = null;
        if (portal != null) portal.remove();
        portal = null;
        gate = 0;
    }

    private void openGate() {
        if (bossModel != null) bossModel.remove();
        bossModel = null;
        if (target != null) target.remove();
        target = null;
        resetRoom();
        gate = frame + 32;
        portal = world.spawn(center().add(0, 1, -9), ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setItemStack(new ItemStack(org.bukkit.Material.ENDER_EYE));
            e.setBrightness(new Display.Brightness(15, 15));
            e.setTeleportDuration(5);
        });
        world.playSound(center(), Sound.BLOCK_END_PORTAL_SPAWN, .4f, 1.3f);
    }

    private void transition() {
        Location at = center().add(0, 0, -9);
        portal.teleport(at.clone().add(0, 1.4 + .3 * Math.sin(frame * .5), 0));
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12;
            world.spawnParticle(
                    Particle.END_ROD, at.clone().add(1.7 * Math.cos(a), 2 + 1.7 * Math.sin(a), 0), 1, 0, 0, 0, 0);
        }
        for (Member m : party)
            m.player.sendActionBar(
                    text("<aqua>Wejdź w bramę • sala " + battle.wave + "/10 • " + ((gate - frame + 3) / 4) + " s"));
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
    private int victoryFrames;
    private float aim;
    ItemDisplay reveal;
    private final java.util.Map<Integer, ItemDisplay> shells = new java.util.HashMap<>();

    private void updateShells() {
        for (int i = 0; i < 100; i++) {
            int egg = i;
            Location at = center().add(Atlas.x(i), 1.85, Atlas.z(i));
            boolean visible =
                    party.stream().anyMatch(m -> m.player.getLocation().distanceSquared(at) < 400);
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
    int revealFrames;
    private Location hatchAt;
    private Member opener;
    private int hatchId;

    int near(Member m) {
        Location pos = m.player.getLocation();
        var facing = pos.getDirection();
        return Atlas.nearest(pos.getX() - x - .5 + facing.getX() * .8, pos.getZ() - .5 + facing.getZ() * .8);
    }

    void reveal(Member m, int id) {
        opener = m;
        hatchId = id;
        hatchAt = center().add(Atlas.x(m.egg), 3.2, Atlas.z(m.egg));
        Location at = hatchAt.clone();
        reveal = world.spawn(at, ItemDisplay.class, model -> {
            model.setPersistent(false);
            model.setItemStack(LegendMenu.shell(m.egg));
            model.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            model.setGlowing(true);
            model.setTeleportDuration(5);
            var transform = model.getTransformation();
            transform.getScale().set(2.6f);
            model.setTransformation(transform);
        });
        revealFrames = 16;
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
        return new Location(
                world,
                x + 0.5,
                65,
                battle == null ? 0.5 : Route.z(battle.level, battle.wave - (gate > 0 ? 1 : 0)) + 0.5);
    }

    Location spawn() {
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
            boolean nearby = party.stream().anyMatch(m -> m.player.getLocation().distanceSquared(at) < 625);
            if (!nearby) {
                TextDisplay old = labels.remove(i);
                if (old != null) old.remove();
                continue;
            }
            boolean open = party.stream().allMatch(m -> m.roster.unlocked >= level);
            if (!labels.containsKey(i)) {
                labels.put(i, world.spawn(at.clone().add(0, 7.5, 0), TextDisplay.class, label -> {
                    label.setPersistent(false);
                    label.setBillboard(Display.Billboard.CENTER);
                    label.text(text((open ? "<green>" : "<red>") + Atlas.dungeon(level) + "<newline><white>"
                            + (open ? "Wejdź • 10 poziomów" : "Zablokowany")));
                }));
            }
            if (open) {
                double angle = i * Math.PI / 50 + Math.PI / 100;
                for (int k = 0; k < 22; k++) {
                    double theta = k * Math.PI / 11 + frame * .13;
                    double side = Math.cos(theta) * 1.6;
                    world.spawnParticle(
                            Particle.END_ROD,
                            at.clone().add(side * Math.sin(angle), 2.3 + 2 * Math.sin(theta), side * Math.cos(angle)),
                            1,
                            0,
                            0,
                            0,
                            0);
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
                m.player.teleport(p.clone()
                        .add(center().toVector()
                                .subtract(p.toVector())
                                .normalize()
                                .multiply(4)));
            } else {
                start(level);
                return true;
            }
        }
        return false;
    }

    private final java.util.Map<Display, Integer> transientDisplays = new java.util.HashMap<>();

    private void damageText(Location end, int damage, boolean critical, boolean ult) {
        TextDisplay label = world.spawn(end.clone().add(Math.random() - .5, 1.3, 0), TextDisplay.class, e -> {
            e.setPersistent(false);
            e.setBillboard(Display.Billboard.CENTER);
            e.setSeeThrough(true);
            e.setTeleportDuration(5);
            e.text(text((ult ? "<light_purple><bold>ULT " : critical ? "<gold><bold>✦ " : "<red>") + damage));
        });
        transientDisplays.put(label, frame + 4);
    }

    private void effect(Member m, Location start, Location end) {
        var delta = end.toVector().subtract(start.toVector());
        switch (m.weapon) {
            case PHOENIX -> {
                for (int i = 1; i <= 24; i++)
                    world.spawnParticle(
                            Particle.FLAME, start.clone().add(delta.clone().multiply(i / 24d)), 3, .12, .15, .12, .01);
            }
            case STORM -> {
                for (int i = 0; i < 32; i++)
                    world.spawnParticle(
                            Particle.ELECTRIC_SPARK,
                            end.clone().add(Math.sin(i) * .45, i * .27, 0),
                            5,
                            .12,
                            .1,
                            .12,
                            .03);
                world.playSound(end, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, .55f, 1.5f);
            }
            case FROST -> world.spawnParticle(Particle.SNOWFLAKE, end, 80, 1, 1, 1, .05);
            case STAR -> {
                for (int i = 0; i < 18; i++)
                    world.spawnParticle(
                            Particle.END_ROD,
                            end.clone().add(Math.sin(i) * 1.5, 4, Math.cos(i) * 1.5),
                            0,
                            0,
                            -1,
                            0,
                            .7);
            }
            case DRAGON -> {
                Location jaw = end.clone().add(0, 1.3, 0);
                jaw.setDirection(start.toVector().subtract(end.toVector()));
                ItemDisplay dragon = world.spawn(jaw, ItemDisplay.class, e -> {
                    e.setPersistent(false);
                    e.setItemStack(new ItemStack(org.bukkit.Material.DRAGON_HEAD));
                    e.setTransformationMatrix(new org.joml.Matrix4f().scale(3f));
                    e.setTeleportDuration(5);
                });
                transientDisplays.put(dragon, frame + 3);
                world.spawnParticle(Particle.DRAGON_BREATH, end, 70, .6, .5, .6, .1);
                world.playSound(end, Sound.ENTITY_ENDER_DRAGON_GROWL, 1, 1);
            }
            case REAPER -> world.spawnParticle(Particle.HEART, start, 8, .45, .5, .45, .1);
            case SHADOW, SUN -> {
                var flat = delta.setY(0);
                if (flat.lengthSquared() < .01) return;
                var point = target.getLocation().add(flat.normalize().multiply(m.weapon == Arsenal.SHADOW ? 2 : -1.6));
                point.setDirection(end.toVector().subtract(point.toVector()).setY(0));
                if (point.getBlock().isPassable()
                        && point.clone().add(0, 1, 0).getBlock().isPassable()
                        && point.clone().subtract(0, 1, 0).getBlock().getType().isSolid()) {
                    if (m.weapon == Arsenal.SHADOW) m.player.teleport(point);
                    else
                        m.player.setVelocity(flat.multiply(Math.min(1.7, Math.max(0, start.distance(end) - 1.6) * .32))
                                .setY(.12));
                }
                world.spawnParticle(
                        m.weapon == Arsenal.SHADOW ? Particle.PORTAL : Particle.GLOW, end, 40, .7, .7, .7, .1);
            }
        }
    }

    void clear() {
        plaza.clear();
        if (gauge != null) gauge.removeAll();
        gauge = null;
        transformStart = -1;
        resetRoom();
        transientDisplays.keySet().forEach(Entity::remove);
        transientDisplays.clear();
        labels.values().forEach(Entity::remove);
        labels.clear();
        shells.values().forEach(Entity::remove);
        shells.clear();
        models.forEach(Entity::remove);
        models.clear();
        if (reveal != null) reveal.remove();
        reveal = null;
        opener = null;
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
        int n = 0;
        for (Member m : party) {
            m.bar();
            m.practice = 0;
            if (battle == null)
                m.player.getInventory().setItem(7, item(org.bukkit.Material.COMPASS, "<aqua>Mapa Koloseum • PPM"));
            for (int id : m.roster.team) {
                ItemStack icon = hero(m.roster, id);
                Location pos = center().add(-4 + n++ * 1.1, 1, 3);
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
            m.tell(
                    "<yellow>LPM • atak bronią   PPM • moc   Shift+PPM • zmień broń   F • unik   Shift+F • ultimate   2–5 • pomocnicy   6/7 • rozwój");
        }
        refresh();
        enemy();
    }

    void enemy() {
        battle.shield = Math.max(
                battle.shield, party.stream().mapToInt(m -> 3 * m.armor).max().orElse(0));
        if (bossModel != null) bossModel.remove();
        bossModel = null;
        if (target != null) target.remove();
        warning = null;
        nextWarning = frame + 8;
        sequence = 0;
        for (Member m : party) m.link = new Affinity.Link();
        counterUntil = 0;
        boolean boss = battle.boss();
        if (!boss && !battle.mini()) {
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
            nextWarning = frame + 3;
            party.forEach(
                    m -> m.player.showTitle(Title.title(text("<gold>MINIBOSS"), text("<yellow>" + battle.name()))));
        }
        target = world.spawn(center().add(0, 0, -4), type, e -> {
            e.setAI(false);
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
            if (!boss) return;
            if (gauge != null) gauge.removeAll();
            gauge = org.bukkit.Bukkit.createBossBar(
                    battle.name(), org.bukkit.boss.BarColor.RED, org.bukkit.boss.BarStyle.SEGMENTED_10);
            for (Member m : party) gauge.addPlayer(m.player);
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
        if (battle == null || gate > 0 || !battle.boss() || bossModel == null) return false;
        boolean changing = shifting();
        if (gauge != null) {
            gauge.setProgress(Math.clamp((double) battle.enemy / battle.maxEnemy(), 0, 1));
            gauge.setTitle((changing
                            ? "PRZEMIANA"
                            : battle.awakened ? "II • " + Hazard.FORMS[battle.zone] : "I • " + battle.name())
                    + "  " + Math.max(0, battle.enemy) + " / " + battle.maxEnemy());
        }
        if (!changing) return false;
        if (transformStart < 0) {
            transformStart = frame;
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
    private int sequence, counterUntil;
    private int impactFrame;
    private int nextWarning;

    void strike(Member m) {
        if (m.fallen != null) return;
        if (battle != null) {
            attack(m, false, false);
            return;
        }
        if (m.player.getInventory().getHeldItemSlot() != 0 || Plaza.near(m, this) != 4 || frame < m.practiceReady)
            return;
        Location eye = m.player.getEyeLocation();
        var pos = Colosseum.PLAZA[4];
        Location dummy = center().add(pos.x(), 1.6, pos.z());
        var delta = dummy.toVector().subtract(eye.toVector());
        if (delta.length() > m.weapon.reach
                || delta.lengthSquared() < .01
                || delta.normalize().dot(eye.getDirection()) < .84) return;
        if (m.practice == 0) {
            m.practice = frame + 40;
            m.score = 0;
            m.training = new Arsenal.Chain();
        }
        m.practiceReady = frame + m.weapon.delay;
        boolean crit = m.training.hit(frame) == 3;
        int damage = (int) (m.weapon.power
                * (1 + .025 * Math.min(12, m.training.count(frame)) + (m.path() == 0 ? .1 * m.rank() : 0))
                * (crit ? 1.65 : 1));
        m.score += damage;
        damageText(dummy, damage, crit, false);
        world.spawnParticle(Particle.CRIT, dummy, 12, .3, .3, .3, .12);
        m.player.playSound(dummy, Sound.BLOCK_CHAIN_HIT, 1, crit ? 1.6f : .9f);
    }

    void swap(Member m) {
        if (m.fallen != null) return;
        if (gate > 0 || victoryFrames > 0 || battle.enemy <= 0) return;
        if (m.player.isSneaking()) {
            if (m.chain.energy < 100) {
                m.tell("<aqua>Ultimate " + m.chain.energy + "%");
                return;
            }
            attack(m, false, true);
            return;
        }
        if (frame < m.chain.dash) return;
        m.chain.dash = frame + 12;
        m.chain.evade = frame + 2;
        Location here = m.player.getLocation();
        if (warning != null
                && impactFrame - frame <= 2
                && warning.hits(here.getX() - center().getX(), here.getZ() - center().getZ()))
            m.chain.perfect = impactFrame;
        var dir = here.getDirection().setY(0);
        if (dir.lengthSquared() < .001) dir.setZ(1);
        m.player.setVelocity(dir.normalize().multiply(1.25).setY(.16));
        world.spawnParticle(Particle.CLOUD, here, 20, .4, .35, .4, .07);
        world.playSound(here, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1, 1.7f);
    }

    private void attack(Member m, boolean special, boolean ult) {
        if (shifting()) return;
        Arsenal w = m.weapon;
        boolean bow = w.reach > 10;
        int step = m.chain.count(frame) % 3 + 1;

        if (battle == null
                || target == null
                || (!ult && m.player.getInventory().getHeldItemSlot() != 0)
                || victoryFrames > 0
                || special && frame < m.chain.skill
                || frame < m.weaponReady
                || battle.enemy <= 0) return;
        m.weaponReady = frame + w.delay;
        double reach = ult ? 24 : special ? Math.max(w.reach, 14) : w.reach;
        Location start = m.player.getEyeLocation();
        if (pack != null) {
            Entity selected = pack.aim(start, reach);
            if (selected == null) return;
            target = selected;
        }
        Location end = target.getLocation().add(0, pack == null ? target.getHeight() * 0.6 : 1, 0);
        var delta = end.toVector().subtract(start.toVector());
        double distance = delta.length();
        var direction = start.getDirection();
        var wall = world.rayTraceBlocks(start, direction, Math.min(distance, reach));
        boolean hit = distance <= (reach)
                && (distance < 0.1 || delta.normalize().dot(direction) >= (ult || special ? .75 : bow ? 0.975 : 0.80))
                && (wall == null || wall.getHitPosition().distanceSquared(start.toVector()) >= distance * distance);
        if (bow) {
            double length = hit
                    ? distance
                    : wall == null ? 12 : Math.min(12, wall.getHitPosition().distance(start.toVector()));
            for (double d = 0.5; d < length; d += 0.65)
                world.spawnParticle(
                        Particle.END_ROD, start.clone().add(direction.clone().multiply(d)), 1, 0, 0, 0, 0);
        } else {
            var side = direction.clone().crossProduct(new org.bukkit.util.Vector(0, 1, 0));
            for (int i = -4; i <= 4; i++) {
                double angle = i * (step == 3 ? .32 : .16);
                Location point = start.clone()
                        .add(direction.clone().multiply(Math.cos(angle) * 1.8))
                        .add(side.clone().multiply(Math.sin(angle) * 1.8))
                        .add(0, angle * (step == 1 ? .5 : step == 2 ? -.5 : 0) - .4, 0);
                world.spawnParticle(Particle.CRIT, point, 1, 0, 0, 0, 0);
            }
        }
        m.player.playSound(m.player, bow ? Sound.ENTITY_ARROW_SHOOT : Sound.ENTITY_PLAYER_ATTACK_SWEEP, 0.8f, 1.1f);
        if (hit) {
            if (bossModel != null) bossModel.hit();
            if (ult && !m.chain.spend()) return;
            int scale = battle.level / 5 + 1;
            int before = battle.enemy;
            boolean critical = !special && !ult && m.chain.hit(frame) == 3;
            if (critical && m.momentum) m.chain.charge(10);
            int id = w.ordinal();
            double bonus =
                    1 + .03 * m.fury + .025 * Math.min(12, m.chain.count(frame)) + (m.path() == 0 ? .1 * m.rank() : 0);
            battle.weaponHit(
                    (int) (scale
                            * (ult ? 85 : special ? 26 : w.power)
                            * bonus
                            * (critical ? 1.65 : 1)
                            * (frame < counterUntil ? 1.5 : 1)),
                    m.chain.last != null && m.chain.last != w);
            m.chain.last = w;
            if (special) {
                m.chain.skill = frame + 24 - (m.path() == 1 ? 3 * m.rank() : 0);
                w.apply(battle, scale);
                effect(m, start, end);
            }
            if (ult) {
                world.playSound(end, Sound.ENTITY_ENDER_DRAGON_GROWL, 1, 1.6f);
                for (int i = 0; i < 64; i++)
                    world.spawnParticle(
                            Particle.END_ROD,
                            end.clone().add(3 * Math.cos(i * .3), i * .07 - 1, 3 * Math.sin(i * .3)),
                            1);
            }
            if (++m.roster.mastery[id] % 12 == 0 && m.roster.mastery[id] <= 36) {
                m.equip();
                m.tell("<gold>" + w.label + " • ranga " + m.rank());
            }
            if (pack != null) target = pack.resolve(target, ult ? 25 : special ? 5 : critical && !bow ? 3 : 0);
            battle.atThreshold();
            damageText(end, Math.min(before, before - battle.enemy), critical, ult);
            if (battle.enemy <= 0 && battle.boss()) {
                world.spawnParticle(Particle.TOTEM_OF_UNDYING, end, 110, 1, 2, 1, .25);
                world.playSound(end, Sound.UI_TOAST_CHALLENGE_COMPLETE, 1, .6f);
            }
            world.spawnParticle(Particle.CRIT, end, 16, 0.3, 0.3, 0.3, 0.15);
            world.playSound(end, Sound.BLOCK_CHAIN_HIT, 0.9f, 0.8f);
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
            world.spawnParticle(Particle.SNOWFLAKE, target.getLocation().add(0, 2, 0), 18, 1, 1, 1, .02);
            return;
        }
        if (warning == null && frame >= nextWarning) {
            Member focus = party.get((frame / 3) % party.size());
            if (focus.fallen != null) focus = party.get(1 - party.indexOf(focus));
            Location pos = focus.player.getLocation();
            int move = rage ? Hazard.secondMove(sequence++) : Hazard.attack(battle.wave, sequence++);
            if (move == Hazard.SIGNATURE) bossModel.echoes(origin);
            bossModel.prepare(move);
            warning = new Hazard(battle.zone, pos.getX() - origin.getX(), pos.getZ() - origin.getZ(), rage, move);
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
            aim = (float) Math.atan2(pos.getX() - caster.getX(), pos.getZ() - caster.getZ());
            impactFrame = frame + (move == Hazard.SIGNATURE ? 10 : shadow ? (rage ? 5 : 6) : rage ? 6 : 8);
            world.playSound(origin, Sound.BLOCK_NOTE_BLOCK_BASS, 1, .65f + .2f * (move % 3));
            party.forEach(m -> m.player.sendActionBar(text("<gold><bold>" + warning.cue())));
        }
        if (warning != null) {
            boolean impact = frame >= impactFrame;
            for (int x = -11; x <= 11; x++)
                for (int z = -11; z <= 11; z++) {
                    if (x * x + z * z > 120 || !warning.hits(x, z)) continue;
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
                            m.chain.skill = frame;
                            m.player.playSound(pos, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1, 1.8f);
                            m.tell("<aqua>Perfekcyjny unik! +25 energii • moc gotowa");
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
                    party.forEach(m -> m.player.sendActionBar(text("<green>Unik! • 2 s na kontrę ×1,5")));
                }
                bossModel.clearEchoes();
                bossModel.strike();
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
                nextWarning = frame + (shadow ? (rage ? 5 : 8) : rage ? 9 : 15);
            }
        }
        if (bossModel != null)
            bossModel.pose(
                    frame,
                    aim,
                    warning == null
                            ? 0
                            : Math.max(0, 1 - (impactFrame - frame) / (warning.move() == Hazard.SIGNATURE ? 10f : 9f)),
                    0);
    }

    void cast(Member m) {
        if (m.fallen != null) return;
        if (shifting() || gate > 0 || target == null || battle.enemy <= 0) return;
        if (victoryFrames > 0) return;
        int slot = m.player.getInventory().getHeldItemSlot();
        if (slot == 0) {
            if (m.player.isSneaking()) {
                m.weapon = Arsenal.values()[(m.weapon.ordinal() + 1) % 8];
                m.equip();
                m.tell("<gold>" + m.weapon.label + " • " + m.weapon.skill);
            } else attack(m, true, false);
            return;
        }
        if (slot == 5 || slot == 6) {
            m.roster.path[m.weapon.ordinal()] = slot - 5;
            m.equip();
            m.save();
            m.tell(slot == 5 ? "<gold>Siła • +10% obrażeń na rangę" : "<aqua>Skupienie • −0,75 s na rangę");
            return;
        }
        slot--;
        if (slot >= m.roster.team.size() || frame < m.ready[slot]) return;
        int hero = m.roster.team.get(slot);
        int id = hero % Roster.GROUP;
        if (id == 10 && (battle.phoenix || battle.revived)) {
            m.tell("<yellow>Odrodzenie jest już aktywne lub wykorzystane.");
            return;
        }
        if (id == 11) for (Member ally : party) for (int i = 0; i < ally.ready.length; i++) ally.ready[i] -= 12;
        if (id == 9 && warning != null) {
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
            if (m.resonance) m.chain.skill = frame;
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
                partner.player.sendActionBar(text("<gold>Przytrzymaj Shift do 3 bloków • " + m.rescue + "/12 • "
                        + ((m.downUntil - frame + 3) / 4) + " s"));
            if (gate > 0) {
                gate++;
                return true;
            }
        }
        return false;
    }

    void step() {
        frame++;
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
        if (reveal != null) {
            if (--revealFrames == 0) {
                reveal.remove();
                reveal = null;
                opener = null;
            } else {
                Location at = hatchAt.clone().add(0, Math.sin(revealFrames * .7) * .23, 0);
                if (revealFrames == 10) {
                    reveal.setItemStack(hero(opener.roster, hatchId));
                    world.spawnParticle(Particle.END_ROD, at, 65, .6, .7, .6, .15);
                    int rank = Roster.rank(hatchId);
                    opener.player.playSound(opener.player, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1, .75f + rank * .15f);
                    opener.player.showTitle(Title.title(
                            text("<" + Roster.COLORS[rank] + ">" + Roster.NAMES[hatchId]),
                            text("<white>" + Roster.RANKS[rank] + " • Kopie " + opener.roster.copies[hatchId])));
                }
                at.setYaw(Math.max(0, revealFrames - 3) * 45);
                reveal.teleport(at);
            }
        }
        if (rescue()) return;
        if (gate > 0) {
            transition();
            return;
        }
        int n = 0;
        for (Member m : party) {
            Location p = m.player.getLocation();
            if (p.distanceSquared(center()) > (battle == null ? 14400 : 225) || p.getY() < 64)
                m.player.teleport(spawn());
            for (int i = 0; i < m.roster.team.size(); i++) {
                Location at = battle == null
                        ? p.clone().add((i - (m.roster.team.size() - 1) / 2.0) * 1.2, 1.1, 1.8)
                        : center().add((n - (models.size() - 1) / 2.0) * 1.2, 1, 1.5);
                at.add(0, Math.sin(frame * 0.55 + n) * 0.15, 0);
                at.setYaw(battle == null ? 0 : 180);
                at.setPitch(0);
                if (battle != null && frame % 4 == 0) at.add(0, 0, -1);
                models.get(n++).teleport(at);
                int tier = m.roster.stars[m.roster.team.get(i)];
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
        if (battle == null && enterGate()) return;
        if (battle == null) {
            plaza.step(this);
            for (Member m : party)
                if (m.practice > 0) {
                    if (frame >= m.practice) {
                        m.tell("<gold>" + m.weapon.label + " • " + m.score + " obrażeń • " + m.score / 10.0 + " DPS");
                        m.practice = 0;
                    } else
                        m.player.sendActionBar(text(
                                "<gold>Trening • " + m.score + " obrażeń • " + ((m.practice - frame + 3) / 4) + " s"));
                }
            for (var entry : shells.entrySet()) {
                int id = entry.getKey();
                ItemDisplay egg = entry.getValue();
                egg.setTeleportDuration(5);
                Location at = center().add(Atlas.x(id), 2.1 + .2 * Math.sin(frame * .45 + id), Atlas.z(id));
                at.setYaw((frame * 5 + id * 17) % 360);
                egg.teleport(at);
            }
        }
        if (phaseStep()) return;
        if (pack != null) {
            target = pack.resolve(null, 0);
            if (target != null) {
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
                String label = egg < 0 ? "Północ • jajka   Południe • portale   PPM • menu" : Atlas.egg(egg) + " • PPM";
                int station = Plaza.near(m, this);
                if (station >= 0) label = Plaza.NAMES[station] + " • PPM na slocie 1";
                else if (egg < 0) label = "8 • mapa   9 • menu   Północ • jajka   Południe • portale";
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
                pack != null || party.stream().allMatch(m -> frame <= m.chain.evade));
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
                    m.tell("<gold>Ocena " + Route.grade(frame - started, battle.taken) + " • " + ((frame - started) / 4)
                            + " s • strata " + battle.taken + " ❤");
                    if (battle.mode == Challenge.NORMAL) Plaza.victory(m, battle.level, frame - started);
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
        if (pack == null) target.customName(text("<gold>" + battle.name() + " <red>" + battle.enemy + " ❤"));
        for (Member m : party) {
            m.player.sendActionBar(text("<green>❤ " + battle.health + "   <gold>"
                    + (pack == null ? battle.name() : "Sala " + battle.wave + " • " + pack.units.size() + " wrogów")
                    + " <red>"
                    + battle.enemy + " ❤   <aqua>" + "×" + m.chain.count(frame) + "  ULT " + m.chain.energy + "%  F "
                    + remaining(m.chain.dash) + "  PPM " + remaining(m.chain.skill)));
        }
    }

    private String remaining(int ready) {
        return ready <= frame ? "✔" : ((ready - frame + 3) / 4) + "s";
    }

    void finish(String title) {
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
