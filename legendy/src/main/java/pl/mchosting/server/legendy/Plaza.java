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
    private static final int[] WEAPON_SLOTS = {11, 13, 15, 20, 21, 22, 23, 24};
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

    static void open(Member m, int tab) {
        m.panel = tab;
        Inventory inv = Bukkit.createInventory(
                null,
                54,
                tab == 8
                        ? LegendsUi.title(m.player, LegendsUi.COLOSSEUM, "<white><bold>Mapa Koloseum")
                        : text("<dark_purple><bold>" + NAMES[tab]));
        if (tab == 8) {
            for (int i = 0; i < 8; i++)
                inv.setItem(
                        LegendsUi.STATIONS[i],
                        item(ICON[i], "<gold>" + NAMES[i], INFO[i], "<aqua>Kliknij, aby się przenieść"));
            inv.setItem(22, item(Material.SEA_LANTERN, "<aqua>Fontanna • powrót na środek"));
            LegendsUi.button(
                    m.player,
                    inv,
                    LegendsUi.HATCHERY_BUTTON,
                    item(Material.DRAGON_EGG, "<light_purple>Północ • jajka", Atlas.REGIONS[m.page]));
            LegendsUi.button(
                    m.player,
                    inv,
                    LegendsUi.PORTALS_BUTTON,
                    item(Material.ENDER_EYE, "<green>Południe • portale", Atlas.REGIONS[m.page]));
        } else if (tab == 0 || tab == 4) {
            for (Arsenal w : Arsenal.values()) {
                int n = w.ordinal();
                inv.setItem(
                        WEAPON_SLOTS[n],
                        model(
                                (w.available(m.roster) ? "arm" : "shadow_arm") + n,
                                (m.weapon == w ? "<green>✓ " : w.available(m.roster) ? "<gold>" : "<gray>■ ") + w.label,
                                w.skill,
                                "Moc " + w.power + " • zasięg " + w.reach,
                                "Ranga " + Math.min(3, m.roster.mastery[n] / 12) + "/3",
                                w.available(m.roster)
                                        ? "Kliknij, aby wyposażyć"
                                        : "<gray>Ukończ loch " + w.requiredDungeons()));
            }
            inv.setItem(
                    31,
                    item(
                            Material.TARGET,
                            "<yellow>Trening • LPM z bronią",
                            "Próba trwa 10 s i obejmuje zwykłe ataki.",
                            "Bez PD, rang i nagród. Zmiana broni resetuje próbę."));
        } else if (tab == 3) {
            inv.setItem(
                    13,
                    item(
                            Material.EMERALD,
                            "<gold>Wymiana w duecie",
                            "Każdy z graczy wybiera jednego duplikata.",
                            "Potwierdź wymianę po sprawdzeniu obu ofert."));
            inv.setItem(
                    22,
                    item(
                            Material.AMETHYST_SHARD,
                            "<aqua>Wybierz pomocnika do wymiany",
                            "Shift+PPM na pomocniku z duplikatem",
                            "Zaproszenie z Koloseum • /legendy zapros NICK"));
        } else if (tab == 5) {
            var now = java.time.ZonedDateTime.now(pl.mchosting.server.api.DailyReward.NETWORK_ZONE);
            var midnight = now.toLocalDate().plusDays(1).atStartOfDay(now.getZone());
            var remaining = java.time.Duration.between(now, midnight);
            inv.setItem(
                    13,
                    item(
                            Material.CLOCK,
                            "<aqua>Odnowienie zlecenia",
                            "%d godz. %02d min".formatted(remaining.toHours(), remaining.toMinutesPart()),
                            "Codziennie o północy • czas polski"));
            int day = (int) now.toLocalDate().toEpochDay();
            inv.setItem(
                    22,
                    item(
                            Material.CHEST,
                            "<gold>Pokonaj dowolnego bossa • 150 ◆",
                            get(m, "paid") == day
                                    ? "Dziś już odebrano"
                                    : get(m, "won") == day
                                            ? "<green>Kliknij, aby odebrać"
                                            : "Ukończ 10. salę dowolnego lochu",
                            "Odnowienie o północy • czas polski"));
        } else {
            int page = m.guide;
            inv.setItem(45, LegendsUi.previous("Poprzednia strona"));
            inv.setItem(53, LegendsUi.next("Następna strona"));
            inv.setItem(
                    4,
                    item(
                            Material.BOOK,
                            "<gold>"
                                    + (tab == 7 && page == 0
                                            ? "Pierwsze Legendy"
                                            : Atlas.REGIONS[page - (tab == 7 ? 1 : 0)])));
            if (tab == 2) {
                for (int i = 0; i < 10; i++)
                    inv.setItem(
                            11 + i % 5 + i / 5 * 9,
                            model("foe" + (10 * page + i), "<green>" + Pack.NAMES[i], ROLES[i]));
                inv.setItem(
                        31,
                        model(
                                "phase" + page + "_head",
                                "<gold>" + Battle.BOSSES[page],
                                Hazard.FORMS[page],
                                new Hazard(page, 0, 0, true, Hazard.SIGNATURE).cue()));
            } else if (tab == 6) {
                for (int i = 0; i < 5; i++) {
                    int level = 5 * page + i, time = get(m, "time_" + level);
                    inv.setItem(
                            20 + i,
                            item(
                                    time == 0 ? Material.PAPER : Material.GOLD_INGOT,
                                    "<gold>" + Atlas.dungeon(level),
                                    time == 0 ? "Brak wyniku" : "Rekord • " + time / 4.0 + " s"));
                }
            } else if (tab == 7)
                for (int i = 0; i < 15; i++) {
                    int id = 15 * page + i;
                    inv.setItem(
                            11 + i % 5 + i / 5 * 9,
                            model(
                                    "h" + id + "_s5",
                                    "<light_purple>" + Roster.NAMES[id],
                                    Roster.SKILLS[id],
                                    m.roster.xp[id] == 0
                                            ? "Nieodkryty"
                                            : "Twoja forma • " + Roster.FORMS[m.roster.stars[id]]));
                }
        }
        inv.setItem(49, item(Material.NETHER_STAR, "<aqua>Menu Legend"));
        if (tab == 8) inv.setItem(48, item(Material.FILLED_MAP, "<green>Mapa lochów"));
        else inv.setItem(48, item(Material.ENDER_PEARL, "<green>Skróty po Koloseum"));
        m.menu = inv;
        m.player.openInventory(inv);
    }

    static boolean click(Member m, Expedition room, int tab, int slot) {
        if (slot == 49) return false;
        if (slot == 48) {
            if (tab == 8) TravelMenu.open(m, false);
            else open(m, 8);
            return true;
        }
        if (tab == 8) {
            Location dest = null;
            if (slot == 22) dest = room.spawn();
            boolean hatchery = LegendsUi.hits(slot, LegendsUi.HATCHERY_BUTTON);
            if (hatchery || LegendsUi.hits(slot, LegendsUi.PORTALS_BUTTON)) {
                var p = hatchery ? Colosseum.eggLanding(m.page * 10 + 2) : Colosseum.gateLanding(m.page * 5 + 2);
                dest = room.center().add(p.x(), Colosseum.floorRise(p.x(), p.z()), p.z());
                dest.setYaw(hatchery ? 180 : 0);
            }
            for (int i = 0; i < 8; i++)
                if (slot == LegendsUi.STATIONS[i]) {
                    var p = Colosseum.landing(i);
                    dest = room.center().add(p.x(), 0, p.z()).setDirection(new org.bukkit.util.Vector(p.x(), 0, p.z()));
                    m.tell("<gold>" + NAMES[i] + " • " + INFO[i] + " • PPM na slocie 1");
                    m.player.getInventory().setHeldItemSlot(0);
                }
            if (dest != null) {
                m.player.closeInventory();
                m.player.teleport(dest);
                m.player.playSound(dest, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1, 1.3f);
                return true;
            }
        } else if (tab == 0 || tab == 4) {
            for (int n = 0; n < 8; n++)
                if (slot == WEAPON_SLOTS[n]) {
                    Arsenal weapon = Arsenal.values()[n];
                    if (!weapon.available(m.roster)) {
                        m.tell("<yellow>Ukończ loch " + weapon.requiredDungeons() + ", aby odblokować tę broń.");
                        open(m, tab);
                        return true;
                    }
                    m.weapon = weapon;
                    m.player.getInventory().setHeldItemSlot(0);
                    m.equip();
                    m.practice = 0;
                    m.player.closeInventory();
                    m.tell("<green>Wyposażono • " + m.weapon.label);
                    return true;
                }
        } else if (tab == 5 && slot == 13) {
            open(m, tab);
            return true;
        } else if (tab == 5 && slot == 22) {
            int day = today();
            if (get(m, "won") == day && get(m, "paid") != day) {
                set(m, "paid", day);
                m.roster.gems += 150;
                m.save();
                m.tell("<gold>Zlecenie dnia • +150 ◆");
            }
        } else if (slot == 45 || slot == 53)
            m.guide = Math.floorMod(m.guide + (slot == 45 ? -1 : 1), tab == 7 ? 11 : 10);
        open(m, tab);
        return true;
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
