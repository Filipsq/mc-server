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
        "Galeria Eclipse",
        "Gildia",
        "Próby mistrzów"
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
            ArmoryMenu.fill(m, inv);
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

    static boolean click(Member m, Expedition room, int tab, int slot, boolean right, boolean shift) {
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
                dest = hatchery
                        ? room.at(Colosseum.eggSpot(m.page * 10 + 2))
                        : room.at(Colosseum.spot(Colosseum.Stand.SPAWN));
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
            ArmoryMenu.click(m, room, slot, right, shift);
            open(m, tab);
            return true;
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

    /** Tier names of the eggs, two terraces (regions) per tier, with their MiniMessage colour. */
    static final String[] TIERS = {"Zwykłe", "Niepospolite", "Rzadkie", "Epickie", "Legendarne"};

    static final String[] TIER_COLORS = {"white", "green", "#5aa9ff", "light_purple", "gold"};

    private static final String[] SIGN_TEXT = {
        "<gold><bold>KOLOSEUM LEGEND</bold><newline><white>Kompas prowadzi do każdego stanowiska",
        "<gold><bold>WYLĘGARNIA</bold><newline><white>Podejdź do jaja i kliknij PPM",
        "<gold><bold>KUŹNIA • ZBROJOWNIA</bold><newline><white>Bronie i ich ulepszenia",
        "<gold><bold>PLAC TRENINGOWY</bold><newline><white>LPM na manekinie • próba 10 s",
        "<gold><bold>POMOCNICY</bold><newline><white>Drużyna, ewolucje i synergie",
        "<gold><bold>GILDIA • KRONIKA</bold><newline><white>Skarbiec, drzewko i bestiariusz",
        "<gold><bold>PRÓBY MISTRZÓW</bold><newline><white>Wyzwania po 50. lochu",
        "<gold><bold>ZLECENIE DNIA</bold><newline><white>Pokonaj bossa • 150 ◆",
        "<gold><bold>RANKING • REKORDY</bold><newline><white>Twoje najlepsze czasy"
    };

    private static final Villager.Profession[] PROFESSIONS = {
        Villager.Profession.WEAPONSMITH,
        Villager.Profession.CLERIC,
        Villager.Profession.LIBRARIAN,
        Villager.Profession.MASON,
        Villager.Profession.ARMORER,
        Villager.Profession.CARTOGRAPHER,
        Villager.Profession.TOOLSMITH,
        Villager.Profession.LIBRARIAN,
        Villager.Profession.CARTOGRAPHER,
        Villager.Profession.ARMORER
    };

    private final Showcase showcase = new Showcase();

    int hostStation(Entity entity) {
        return showcase.station(entity);
    }

    /** Takes an egg off its pedestal while it hatches; it returns once the reveal is over. */
    void hide(int egg) {
        showcase.remove(egg);
    }

    void clear() {
        showcase.clear();
        if (dragon != null) dragon.remove();
        dragon = null;
    }

    /** Places the hosts, signs, floating models and eggs of the lobby; they appear when a player comes near. */
    void build(Expedition room) {
        showcase.clear();
        for (var host : Colosseum.HOSTS) {
            int station = host.station();
            Location at = room.center().add(host.x(), host.y(), host.z());
            at.setYaw(host.yaw());
            showcase.add(
                    at,
                    where -> room.world.spawn(where, Villager.class, e -> {
                        e.setPersistent(false);
                        e.setInvulnerable(true);
                        e.setCollidable(false);
                        e.setAI(false);
                        e.setSilent(true);
                        e.setProfession(PROFESSIONS[station]);
                        e.setVillagerType(Villager.Type.PLAINS);
                        e.customName(text("<gold>" + NAMES[station]));
                        e.setCustomNameVisible(true);
                        e.setRecipes(List.of());
                        e.setRotation(where.getYaw(), 0);
                    }),
                    null,
                    1,
                    station,
                    false);
        }
        var dummy = Colosseum.DUMMY;
        Location dummyAt = room.center().add(dummy.x(), 1.6, dummy.z());
        dummyAt.setYaw(90); // model front (+z in the file) turned east, towards the yard's gate
        showcase.add(dummyAt, where -> display(room, where, model("foe0", "Manekin"), 3.2f));
        for (int i = 0; i < Colosseum.SIGNS.length; i++) {
            var sign = Colosseum.SIGNS[i];
            String label = SIGN_TEXT[i];
            showcase.add(
                    room.center().add(sign.x(), sign.y(), sign.z()),
                    where -> room.world.spawn(where, TextDisplay.class, e -> {
                        e.setPersistent(false);
                        e.setBillboard(Display.Billboard.CENTER);
                        e.setViewRange(.5f);
                        e.setShadowed(true);
                        e.setBackgroundColor(Color.fromARGB(0xB0, 0x10, 0x18, 0x2C));
                        e.text(text(label));
                    }));
        }
        int index = 0;
        for (var piece : Colosseum.SHOWPIECES) {
            Location at = room.center().add(piece.x(), piece.y(), piece.z());
            at.setYaw(piece.yaw() + 180); // the display draws the model turned around
            ItemStack item = model("plaza/" + piece.model(), piece.model());
            showcase.add(
                    at,
                    where -> display(room, where, item, piece.scale()),
                    new Hover(.35f, piece.spin(), piece.spin() == 0 ? 14 : 0, index++ * 1.7f),
                    piece.scale(),
                    -1,
                    false);
        }
        for (int id = 0; id < 100; id++) eggs(room, id);
        for (int row = 0; row < Colosseum.ROWS; row++)
            for (int side : new int[] {-1, 1}) {
                var spot = Colosseum.rowLabel(row, side);
                Location at = room.center().add(spot.x(), spot.y(), spot.z());
                at.setYaw(spot.yaw());
                String label =
                        "<" + TIER_COLORS[row / 2] + "><bold>" + (row + 1) + "</bold> <white>" + Atlas.REGIONS[row];
                showcase.add(
                        at,
                        where -> room.world.spawn(where, TextDisplay.class, e -> {
                            e.setPersistent(false);
                            e.setBillboard(Display.Billboard.FIXED);
                            e.setViewRange(.45f);
                            e.setBackgroundColor(Color.fromARGB(0xB0, 0x10, 0x18, 0x2C));
                            e.text(text(label));
                            e.setTransformation(scaled(e.getTransformation(), .45f));
                        }));
            }
    }

    private void eggs(Expedition room, int id) {
        var egg = Colosseum.egg(id);
        float scale = Colosseum.eggScale(id);
        // The model stands on y = 1/16 of its 16-pixel cube, which the display centres.
        double rest = Colosseum.pedestalTop(id) + .05 + scale * 7 / 16;
        Location at = room.center().add(egg.x(), rest, egg.z());
        at.setYaw(Colosseum.eggSpot(id).yaw());
        showcase.add(
                at,
                where -> display(room, where, LegendMenu.shell(id), scale),
                new Hover(.12f, 20, 0, id * .37f),
                scale,
                id,
                true);
        var plaque = Colosseum.plaque(id);
        Location label = room.center().add(plaque.x(), plaque.y() - .14, plaque.z());
        label.setYaw(plaque.yaw());
        int tier = id / 20;
        String text = "<white>" + Atlas.SIGILS[id % 10] + "<newline><" + TIER_COLORS[tier] + ">" + TIERS[tier]
                + "<newline><gold>" + Atlas.cost(id) + " ◆";
        showcase.add(
                label,
                where -> room.world.spawn(where, TextDisplay.class, e -> {
                    e.setPersistent(false);
                    e.setBillboard(Display.Billboard.FIXED);
                    e.setViewRange(.3f);
                    e.setLineWidth(80);
                    e.setBackgroundColor(Color.fromARGB(0xC8, 0x10, 0x18, 0x2C));
                    e.text(text(text));
                    e.setTransformation(scaled(e.getTransformation(), .3f));
                }));
    }

    private static org.bukkit.util.Transformation scaled(org.bukkit.util.Transformation t, float scale) {
        return new org.bukkit.util.Transformation(
                t.getTranslation(), t.getLeftRotation(), new org.joml.Vector3f(scale), t.getRightRotation());
    }

    private static ItemDisplay display(Expedition room, Location at, ItemStack item, float scale) {
        return room.world.spawn(at, ItemDisplay.class, e -> {
            e.setPersistent(false);
            e.setBrightness(new Display.Brightness(15, 15));
            e.setBillboard(Display.Billboard.FIXED);
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setItemStack(item);
            e.setViewRange(1.5f);
            e.setTransformationMatrix(new Matrix4f().scale(scale));
        });
    }

    void step(Expedition room) {
        List<Location> viewers = new ArrayList<>();
        for (Member m : room.party) viewers.add(m.player.getLocation());
        showcase.tick(viewers, room.frame, room.reveal != null ? room.reveal.egg : -1);
        double angle = room.frame * .028;
        Location at = room.center().add(23 * Math.sin(angle), 17 + 2 * Math.sin(angle * 3), 23 * Math.cos(angle));
        boolean visible =
                room.party.stream().anyMatch(m -> m.player.getLocation().distanceSquared(room.center()) < 55 * 55);
        if (!visible) {
            if (dragon != null) dragon.remove();
            dragon = null;
            return;
        }
        if (dragon == null) dragon = new BossModel(at, 8, room.frame, 0, true);
        dragon.warp(at);
        dragon.pose(room.frame, (float) (angle + Math.PI / 2), 0, 0);
    }
}
