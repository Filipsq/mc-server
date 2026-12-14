package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.*;

import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.title.Title;
import org.bukkit.Color;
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
        int cooldown;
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
            for (int i = 0; i < roster.team.size(); i++)
                player.getInventory().setItem(i, hero(roster, roster.team.get(i)));
            player.getInventory().setItem(8, item(org.bukkit.Material.NETHER_STAR, "<light_purple>Legendy • PPM"));
        }
    }

    final List<Member> party = new ArrayList<>();
    final List<ItemDisplay> models = new ArrayList<>();
    final World world;
    final int x;
    Battle battle;
    final List<Mob> enemies = new ArrayList<>();
    ItemDisplay reveal;
    int revealFrames;

    void reveal(Member m, int id) {
        Location at = center().add(0, 2, -2);
        reveal = world.spawn(at, ItemDisplay.class, model -> {
            model.setPersistent(false);
            model.setItemStack(hero(m.roster, id));
            model.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            model.setGlowing(true);
            model.setTeleportDuration(5);
            var transform = model.getTransformation();
            transform.getScale().set(2.6f);
            model.setTransformation(transform);
        });
        revealFrames = 12;
    }

    int frame;

    Expedition(World world, int x) {
        this.world = world;
        this.x = x;
    }

    Location center() {
        return new Location(world, x + 0.5, 65, battle == null ? 0.5 : (battle.zone + 1) * 128 + 0.5);
    }

    Location spawn() {
        Location at = center().add(0, 0, 6);
        at.setYaw(180);
        return at;
    }

    void clear() {
        models.forEach(Entity::remove);
        models.clear();
        if (reveal != null) reveal.remove();
        reveal = null;
        removeEnemies();
    }

    void refresh() {
        clear();
        int n = 0;
        for (Member m : party) {
            m.bar();
            for (int id : m.roster.team) {
                ItemStack icon = hero(m.roster, id);
                Location pos = center().add(-4 + n++ * 1.1, 1, 3);
                ItemDisplay model = world.spawn(pos, ItemDisplay.class, e -> {
                    e.setPersistent(false);
                    e.setItemStack(icon);
                    e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                    e.setTeleportDuration(5);
                    e.setGlowing(m.roster.stars[id] > 0);
                    var transform = e.getTransformation();
                    transform.getScale().set(1.3f + 0.18f * m.roster.stars[id]);
                    e.setTransformation(transform);
                });
                models.add(model);
            }
        }
    }

    void start(int zone) {
        if (party.stream().anyMatch(m -> m.roster.unlocked < zone)) {
            party.forEach(m -> m.tell("<red>Każdy gracz musi odblokować tę krainę."));
            return;
        }
        clear();
        battle = new Battle(zone, party.size());
        frame = 0;
        for (Member m : party) {
            m.menu = null;
            m.player.closeInventory();
            m.cooldown = 0;
            if (!m.player.teleport(spawn())) {
                finish("<red>Nie udało się wejść na arenę.");
                return;
            }
            m.tell("<yellow>Wybierz bohatera 1–4 i kliknij PPM, aby aktywować zdolność.");
        }
        refresh();
        enemy();
    }

    private void removeEnemies() {
        enemies.forEach(Entity::remove);
        enemies.clear();
    }

    private Location position(int i) {
        double offset = i - (battle.count() - 1) * .5;
        double shift = switch (battle.wave) {
            case 2 -> -5;
            case 3 -> 5;
            default -> 0;
        };
        Location at = center().add(shift + offset * 4, 0, -6 + Math.abs(offset) * .85);
        at.setDirection(spawn().toVector().subtract(at.toVector()));
        return at;
    }

    private Mob spawnEnemy(int index) {
        boolean boss = battle.wave == 5;
        Class<? extends Mob> type = switch (battle.zone) {
            case 0 -> boss ? Ravager.class : Vindicator.class;
            case 1 -> boss ? Evoker.class : Husk.class;
            default -> boss ? IronGolem.class : Stray.class;
        };
        Mob mob = world.spawn(position(index), type, e -> {
            e.setAI(false);
            e.setPersistent(false);
            e.setRemoveWhenFarAway(false);
            e.setInvulnerable(true);
            e.setGlowing(boss);
            e.setCustomNameVisible(true);
            var scale = e.getAttribute(org.bukkit.attribute.Attribute.SCALE);
            if (boss && scale != null) scale.setBaseValue(1.7);
        });
        mob.customName(text("<gold>" + battle.name() + " <red>" + battle.hp(index) + " ❤"));
        return mob;
    }

    private int advance;

    private void march() {
        if (battle.freeze > 0) return;
        advance++;
        for (int i = 0; i < enemies.size(); i++) {
            if (battle.hp(i) == 0) continue;
            double step = advance * .32;
            Location at = position(i).add(.45 * Math.sin(step + i), 0, 1.3 * (1 - Math.cos(step)));
            enemies.get(i).teleport(at);
        }
    }

    void enemy() {
        advance = 0;
        removeEnemies();
        for (int i = 0; i < battle.count(); i++) enemies.add(spawnEnemy(i));
        if (battle.wave == 5)
            party.forEach(m -> m.player.showTitle(Title.title(text("<red>BOSS"), text("<gold>" + battle.name()))));
    }

    private void syncEnemies() {
        for (int i = 0; i < enemies.size(); i++) {
            Mob mob = enemies.get(i);
            if (battle.hp(i) == 0) {
                if (mob.isValid()) {
                    world.spawnParticle(Particle.POOF, mob.getLocation().add(0, 1, 0), 12, .35, .55, .35, .04);
                    mob.remove();
                }
            } else if (!mob.isValid()) enemies.set(i, spawnEnemy(i));
            else mob.customName(text("<gold>" + battle.name() + " <red>" + battle.hp(i) + " ❤"));
        }
    }

    void cast(Member m) {
        int slot = m.player.getInventory().getHeldItemSlot();
        if (slot >= m.roster.team.size() || m.cooldown > 0) return;
        int id = m.roster.team.get(slot);
        int index =
                slot + (m == party.getFirst() ? 0 : party.getFirst().roster.team.size());
        int focus = battle.target(index);
        if (focus < 0) return;
        Location target = enemies.get(focus).getLocation();
        battle.cast(id, m.roster.power(id), index);
        syncEnemies();
        if (id >= Roster.ORIGINAL_COUNT) {
            Location origin = id % 3 == 1 ? m.player.getLocation() : target.clone();
            var dust = new Particle.DustOptions(Color.fromRGB(Roster.AURAS[id - Roster.ORIGINAL_COUNT]), 1.45f);
            for (int i = 0; i < 48; i++) {
                double angle = i * Math.PI / 12;
                double radius = switch (id % 3) {
                    case 0 -> .35 + i * .023;
                    case 1 -> .9 + .35 * Math.cos(angle * 5);
                    default -> 1.15;
                };
                double height = id % 3 == 2 ? .35 + Math.abs(Math.sin(angle * 3)) * 1.6 : i / 24.0;
                world.spawnParticle(
                        Particle.DUST,
                        origin.clone().add(radius * Math.cos(angle), height, radius * Math.sin(angle)),
                        1,
                        0,
                        0,
                        0,
                        0,
                        dust);
            }
        }
        m.cooldown = 6;
        m.player.playSound(m.player, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1, 1);
        world.spawnParticle(
                switch (id % 3) {
                    case 0 -> Particle.CRIT;
                    case 1 -> Particle.HEART;
                    default -> Particle.SNOWFLAKE;
                },
                id % 3 == 1
                        ? m.player.getLocation().add(0, 1, 0)
                        : target.clone().add(0, 1, 0),
                25,
                0.6,
                0.5,
                0.6,
                0.1);
    }

    private Location attackPosition(int index, int id) {
        Mob target = enemies.get(battle.target(index));
        Location aim = target.getLocation().add(0, target.getHeight() * 0.55, 0);
        int living = battle.remaining();
        double offset = index / living - ((models.size() - 1 - index % living) / living) * .5;
        double angle = offset * 0.38;
        boolean melee = id % 3 == 0;
        int phase = frame % 4;
        double radius = melee ? 3.4 : 5.2;
        if (phase == 2) radius += 0.35;
        if (phase == 3 || phase == 0) radius = melee ? 1.25 : 4.65;
        Location at = aim.clone().add(Math.sin(angle) * radius, 0, Math.cos(angle) * radius);
        at.setY(center().getY() + 1.05 + Math.sin(frame * 0.55 + index) * 0.12);
        if (!melee && phase == 2) at.add(0, 0.5, 0);
        at.setDirection(aim.toVector().subtract(at.toVector()).setY(0));
        // FIXED item displays rotate the model by 180 degrees around Y.
        at.setYaw(at.getYaw() + 180);
        if (phase == 0) {
            if (melee) {
                world.spawnParticle(Particle.SWEEP_ATTACK, at, 1, 0, 0, 0, 0);
            } else {
                Color color = id >= Roster.ORIGINAL_COUNT
                        ? Color.fromRGB(Roster.AURAS[id - Roster.ORIGINAL_COUNT])
                        : id % 3 == 1 ? Color.LIME : Color.AQUA;
                var dust = new Particle.DustOptions(color, 1.2f);
                var delta = aim.toVector().subtract(at.toVector()).multiply(1.0 / 14);
                Location point = at.clone();
                for (int i = 0; i < 14; i++) {
                    world.spawnParticle(Particle.DUST, point.add(delta), 1, 0, 0, 0, 0, dust);
                }
                world.spawnParticle(
                        id % 3 == 1 ? Particle.HAPPY_VILLAGER : Particle.SNOWFLAKE, aim, 6, 0.3, 0.3, 0.3, 0.03);
            }
        }
        return at;
    }

    void step() {
        frame++;
        if (reveal != null) {
            if (--revealFrames == 0) {
                reveal.remove();
                reveal = null;
            } else {
                Location at = center().add(0, 2 + Math.sin(revealFrames * 0.5) * 0.25, -2);
                at.setYaw(Math.max(0, revealFrames - 3) * 45);
                reveal.teleport(at);
            }
        }
        if (battle != null) {
            if (frame % 4 == 0) syncEnemies();
            march();
        }
        int n = 0;
        for (Member m : party) {
            Location p = m.player.getLocation();
            if (p.distanceSquared(center()) > (battle == null ? 225 : 900) || p.getY() < 64) m.player.teleport(spawn());
            for (int i = 0; i < m.roster.team.size(); i++) {
                Location at;
                if (battle == null) {
                    at = p.clone().add((i - (m.roster.team.size() - 1) / 2.0) * 1.2, 1.1, 1.8);
                    at.add(0, Math.sin(frame * 0.55 + n) * 0.15, 0);
                    at.setYaw(0);
                    at.setPitch(0);
                } else {
                    if (battle.remaining() == 0) {
                        n++;
                        continue;
                    }
                    at = attackPosition(n, m.roster.team.get(i));
                }
                models.get(n++).teleport(at);
            }
        }
        if (frame % 4 != 0) return;
        if (battle == null) {
            world.spawnParticle(Particle.END_ROD, center().add(0, 3, -4), 12, 1.4, 1.4, 0.2, 0.02);
            for (Member m : party)
                m.player.sendActionBar(text("<light_purple>◆ " + m.roster.gems + "   <white>PPM • Drużyna i wyprawy"));
            return;
        }
        int[] before = new int[battle.count()];
        for (int i = 0; i < before.length; i++) before[i] = battle.hp(i);
        Battle.Result result = battle.tick(party.stream().map(m -> m.roster).toList());
        if (result == Battle.Result.CLEAR || result == Battle.Result.WIN) {
            for (Member m : party) {
                m.save();
                m.tell("<aqua>+" + ((result == Battle.Result.WIN ? 60 : 12) * (battle.zone + 1)) + " ◆   <green>+"
                        + (result == Battle.Result.WIN ? 6 : 2) + " PD dla drużyny");
            }
            if (result == Battle.Result.WIN) {
                finish("<gold>Zwycięstwo!");
                return;
            }
            enemy();
        }
        if (result == Battle.Result.LOSS) {
            finish("<red>Porażka");
            return;
        }
        if (result == Battle.Result.FIGHT) {
            boolean sounded = false;
            for (int i = 0; i < before.length; i++) {
                if (battle.hp(i) >= before[i]) continue;
                Mob hit = enemies.get(i);
                hit.playHurtAnimation(0);
                if (!sounded) world.playSound(hit.getLocation(), Sound.ENTITY_PLAYER_ATTACK_STRONG, .65f, 1.1f);
                sounded = true;
                world.spawnParticle(Particle.CRIT, hit.getLocation().add(0, 1, 0), 10, .35, .45, .35, .1);
            }
            syncEnemies();
        }
        for (Member m : party) {
            if (m.cooldown > 0) m.cooldown--;
            m.player.sendActionBar(text("<green>❤ " + battle.health + "   <gold>" + battle.name() + " <red>"
                    + battle.totalHp() + " ❤ • " + battle.remaining() + "/" + battle.count() + "   <aqua>"
                    + (m.cooldown == 0 ? "PPM • moc" : m.cooldown + " s")));
        }
    }

    void finish(String title) {
        clear();
        battle = null;
        for (Member m : party) {
            m.player.teleport(spawn());
            m.player.showTitle(Title.title(text(title), text("<aqua>" + m.roster.gems + " ◆  •  PPM otwiera menu")));
        }
        refresh();
    }
}
