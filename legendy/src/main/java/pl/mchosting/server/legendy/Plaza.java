package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.*;

import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import org.joml.Matrix4f;
import pl.mchosting.server.legendy.Expedition.Member;

final class Plaza {
    static final String[] NAMES = {
        "Kuźnia",
        "Ewolucje",
        "Bestiariusz",
        "Targ duetu",
        "Plac treningowy",
        "Zlecenie dnia",
        "Sala rekordów",
        "Galeria Eclipse"
    };
    static final Material[] ICON = {
        Material.ANVIL,
        Material.AMETHYST_SHARD,
        Material.WRITABLE_BOOK,
        Material.EMERALD,
        Material.TARGET,
        Material.CLOCK,
        Material.GOLDEN_HELMET,
        Material.DRAGON_EGG
    };
    static final String[] INFO = {
        "Wybierz broń na kolejną wyprawę",
        "PPM ulepsza • Shift+LPM łączy kopie",
        "Sprawdź role wrogów i formy bossów",
        "Shift+PPM na kopii • wymiana z partnerem",
        "LPM na manekinie • próba 10 sekund",
        "Pokonaj bossa i odbierz 150 ◆",
        "Twoje najlepsze czasy w 50 lochach",
        "Przejrzyj najwyższe formy pomocników"
    };
    static final String[] ROLES = {
        "Podwójne zdrowie",
        "Atak z dystansu",
        "Leczy rannych",
        "Szybkie uderzenie",
        "Wybucha i znika",
        "Przyspiesza z daleka",
        "Ucieka z kryształami",
        "Rzuca zaklęcia na odległość",
        "Szybki pościg",
        "Walczy w zwarciu"
    };
    static final int[] SLOTS = {10, 13, 16, 19, 25, 28, 31, 34};
    final List<Entity> props = new ArrayList<>();
    BossModel dragon;

    private static NamespacedKey key(Member m, String suffix) {
        return new NamespacedKey(m.key.getNamespace(), "plaza_" + suffix);
    }

    static int today() {
        return (int)
                java.time.LocalDate.now(java.time.ZoneId.of("Europe/Warsaw")).toEpochDay();
    }

    static int get(Member m, String id) {
        return m.player.getPersistentDataContainer().getOrDefault(key(m, id), PersistentDataType.INTEGER, 0);
    }

    static void set(Member m, String id, int value) {
        m.player.getPersistentDataContainer().set(key(m, id), PersistentDataType.INTEGER, value);
    }

    static void victory(Member m, int level, int frames) {
        String id = "time_" + level;
        if (get(m, id) == 0 || get(m, id) > frames) {
            set(m, id, frames);
            m.tell("<gold>Nowy rekord • " + frames / 4.0 + " s");
        }
        int day = today();
        if (get(m, "won") != day) {
            set(m, "won", day);
            m.tell("<aqua>Zlecenie wykonane! Odbierz 150 ◆ w pawilonie Zlecenie dnia.");
        }
    }

    static int near(Member m, Expedition room) {
        Location p = m.player.getLocation();
        return Colosseum.station(p.getX() - room.x - .5, p.getZ() - .5);
    }

    static ItemStack model(String id, String title, String... lines) {
        ItemStack icon = item(Material.CARVED_PUMPKIN, title, lines);
        icon.editMeta(meta -> meta.setItemModel(new NamespacedKey("mchosting", "legendy/" + id)));
        return icon;
    }

    private final Map<UUID, Integer> hosts = new HashMap<>();

    int hostStation(Entity entity) {
        return hosts.getOrDefault(entity.getUniqueId(), -1);
    }

    void clear() {
        hosts.clear();
        props.forEach(Entity::remove);
        props.clear();
        if (dragon != null) dragon.remove();
        dragon = null;
    }

    void build(Expedition room) {
        sign(room, 0, -16, "<gold><bold>JAJA</bold><newline><white>Cztery tarasy • PPM przy jajku");
        sign(room, -12, 12, "<green><bold>START • PORTALE</bold><newline><white>Pierwszy loch po lewej");
        sign(room, 0, 7, "<aqua><bold>KOLOSEUM</bold><newline><white>Kompas • mapa i szybka podróż");
        for (int region = 0; region < 10; region++) {
            var egg = Colosseum.egg(region * 10 + 2);
            int row = egg.z() + 1;
            sign(room, egg.x(), row, 3.8 + Colosseum.floorRise(egg.x(), row), "<gold>" + Atlas.REGIONS[region]);
            var gate = Colosseum.gate(region * 5 + 2);
            sign(room, gate.x(), gate.z() + 1, 8.5, "<gold>" + Atlas.REGIONS[region]);
        }
        for (int i = 0; i < 8; i++) {
            int n = i;
            var p = Colosseum.PLAZA[i];
            Location at = room.center().add(p.x(), 0, p.z());
            {
                var landing = Colosseum.landing(n);
                Location host = at.clone().add(p.x() == 0 ? 2 : 0, 0, p.x() == 0 ? 0 : 2);
                host.setDirection(room.center()
                        .add(landing.x(), 0, landing.z())
                        .subtract(host)
                        .toVector());
                Villager villager = room.world.spawn(host, Villager.class, e -> {
                    e.setPersistent(false);
                    e.setInvulnerable(true);
                    e.setCollidable(false);
                    e.setAI(false);
                    e.setSilent(true);
                    e.setProfession(
                            switch (n) {
                                case 0 -> Villager.Profession.WEAPONSMITH;
                                case 1 -> Villager.Profession.CLERIC;
                                case 2 -> Villager.Profession.LIBRARIAN;
                                case 3 -> Villager.Profession.MASON;
                                case 4 -> Villager.Profession.ARMORER;
                                case 7 -> Villager.Profession.LIBRARIAN;
                                case 5 -> Villager.Profession.CARTOGRAPHER;
                                default -> Villager.Profession.ARMORER;
                            });
                    e.customName(text("<gold>" + NAMES[n]));
                    e.setRecipes(List.of());
                });
                villager.setRotation(host.getYaw(), 0);
                props.add(villager);
                hosts.put(villager.getUniqueId(), n);
            }
            if (n == 5) {
                var clock = room.world.spawn(at, org.bukkit.entity.Interaction.class, e -> {
                    e.setPersistent(false);
                    e.setInteractionWidth(1.6f);
                    e.setInteractionHeight(2.6f);
                });
                props.add(clock);
                hosts.put(clock.getUniqueId(), n);
            }
            props.add(room.world.spawn(at.clone().add(0, 4.6, 0), TextDisplay.class, e -> {
                e.setPersistent(false);
                e.setBillboard(Display.Billboard.CENTER);
                e.setSeeThrough(false);
                e.text(text("<gold><bold>" + NAMES[n] + "</bold><newline><white>" + INFO[n]));
            }));
            props.add(room.world.spawn(
                    at.clone().add(0, 1.6, 0).setDirection(new org.bukkit.util.Vector(-p.x(), 0, -p.z())),
                    ItemDisplay.class,
                    e -> {
                        e.setPersistent(false);
                        e.setBrightness(new Display.Brightness(15, 15));
                        e.setBillboard(Display.Billboard.FIXED);
                        e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                        e.setItemStack(
                                n == 4
                                        ? model("foe0", "Manekin")
                                        : n == 7 ? model("h29_s5", "Eclipse") : new ItemStack(ICON[n]));
                        e.setTransformationMatrix(new Matrix4f().scale(n == 4 ? 3.2f : 2.2f));
                    }));
        }
    }

    private void sign(Expedition room, int x, int z, String label) {
        sign(room, x, z, 4.7, label);
    }

    private void sign(Expedition room, int x, int z, double height, String label) {
        props.add(room.world.spawn(room.center().add(x, height, z), TextDisplay.class, e -> {
            e.setPersistent(false);
            e.setBillboard(Display.Billboard.CENTER);
            e.setViewRange(.65f);
            e.text(text(label));
        }));
    }

    void step(Expedition room) {
        double angle = room.frame * .028;
        Location at = room.center().add(23 * Math.sin(angle), 17 + 2 * Math.sin(angle * 3), 23 * Math.cos(angle));
        boolean visible =
                room.party.stream().anyMatch(m -> m.player.getLocation().distanceSquared(room.center()) < 55 * 55);
        if (!visible) {
            if (dragon != null) dragon.remove();
            dragon = null;
            return;
        }
        if (room.frame % 8 == 0 && props.stream().anyMatch(e -> !e.isValid())) {
            props.forEach(Entity::remove);
            props.clear();
            hosts.clear();
            build(room);
        }
        for (int j = 0; j < 8; j++) {
            double a = room.frame * .12 + j * Math.PI / 4;
            double t = (room.frame + j) % 8 / 8.0;
            room.world.spawnParticle(
                    Particle.SPLASH,
                    room.center().add((1 + t * 2) * Math.cos(a), 6.2 - 5 * t * t, (1 + t * 2) * Math.sin(a)),
                    3,
                    .07,
                    .07,
                    .07,
                    .01);
        }
        if (dragon == null) dragon = new BossModel(at, 8, room.frame, 0, true);
        dragon.warp(at);
        dragon.pose(room.frame, (float) (angle + Math.PI / 2), 0, 0);
    }
}
