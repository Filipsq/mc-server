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
    /** Aurelion and the four guardians above the walls of this lobby. */
    final Showpieces showpieces = new Showpieces();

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
        "<gold><bold>PRÓBY MISTRZÓW</bold><newline><white>Wyzwania dla najlepszych<newline><gray>Odblokujesz po 50. lochu",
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

    /** Scoreboard tag of an egg's click box, followed by the egg id. */
    static final String EGG_TAG = "legendy_egg_";

    /** The egg whose click box this is, or -1. */
    static int eggOf(Entity entity) {
        if (!(entity instanceof Interaction)) return -1;
        for (String tag : entity.getScoreboardTags())
            if (tag.startsWith(EGG_TAG)) {
                try {
                    return Integer.parseInt(tag.substring(EGG_TAG.length()));
                } catch (NumberFormatException ignored) {
                    return -1;
                }
            }
        return -1;
    }

    int hostStation(Entity entity) {
        return showcase.station(entity);
    }

    /** Takes an egg off its pedestal while it hatches; it returns once the reveal is over. */
    void hide(int egg) {
        showcase.remove(egg);
    }

    void clear() {
        showcase.clear();
        showpieces.settle();
    }

    /** Places the hosts, signs, floating models and eggs of the lobby; they appear when a player comes near. */
    void build(Expedition room) {
        if (!showcase.isEmpty()) return;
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
        // A label over the forge's anvil: a right click on it opens the weapon upgrades (ForgeScreen).
        showcase.add(
                room.center().add(Colosseum.ANVIL[0] + .5, Colosseum.ANVIL[1] + 1.1, Colosseum.ANVIL[2] + .5),
                where -> room.world.spawn(where, TextDisplay.class, e -> {
                    e.setPersistent(false);
                    e.setBillboard(Display.Billboard.CENTER);
                    e.setViewRange(.3f);
                    e.setShadowed(true);
                    e.setBackgroundColor(Color.fromARGB(0xB0, 0x10, 0x18, 0x2C));
                    e.text(text("<gold><bold>KOWADŁO</bold><newline><white>PPM • ulepsz broń z ręki"));
                }));
        int index = 0;
        for (var piece : Colosseum.SHOWPIECES) {
            Location at = room.center().add(piece.x(), piece.y(), piece.z());
            at.setYaw(piece.yaw() + 180); // the display draws the model turned around
            ItemStack item = model("plaza/" + piece.model(), piece.model());
            var shown = showcase.add(
                    at,
                    where -> display(room, where, item, piece.scale()),
                    new Hover(.35f, piece.spin(), piece.spin() == 0 ? 14 : 0, index++ * 1.7f),
                    piece.scale(),
                    -1,
                    false);
            if (piece.model().equals("book")) {
                // Now and then a page of the book turns: one second of the turning model in every eight.
                ItemStack turning = model("plaza/book_turn", "book");
                List<ItemStack> pages = new ArrayList<>(Collections.nCopies(7, item));
                pages.add(turning);
                shown.pages = pages;
            }
        }
        for (int id = 0; id < 100; id++) eggs(room, id);
        for (var prop : Colosseum.PROPS) {
            Location at = room.center().add(prop.x(), prop.y(), prop.z());
            at.setYaw(prop.yaw() + 180);
            ItemStack item = model("plaza/" + prop.model(), prop.model());
            showcase.add(
                    at,
                    where -> display(room, where, item, prop.scale()),
                    new Hover(.06f, 0, 8, index++ * 1.3f),
                    prop.scale(),
                    -1,
                    false);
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
        // An invisible click box around the whole egg: a right click on its top opens the egg window too, not only a
        // click on the pedestal or the lower half (the egg model itself cannot be clicked).
        Location box = room.center().add(egg.x(), Colosseum.pedestalTop(id) + .05, egg.z());
        showcase.add(
                box,
                where -> room.world.spawn(where, Interaction.class, e -> {
                    e.setPersistent(false);
                    e.setInteractionWidth(scale * .8f);
                    e.setInteractionHeight(scale * .95f);
                    e.setResponsive(true);
                    e.addScoreboardTag(EGG_TAG + id);
                }));
        var plaque = Colosseum.plaque(id);
        Location label = room.center().add(plaque.x(), plaque.y() - .14, plaque.z());
        label.setYaw(plaque.yaw());
        int tier = id / 20;
        String text = "<white>Jajo " + Atlas.SIGILS[id % 10] + "<newline><gray>" + Atlas.REGIONS[id / 10] + "<newline><"
                + TIER_COLORS[tier] + ">" + TIERS[tier] + "<newline><gold>" + Atlas.cost(id) + " ◆";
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
        showpieces.keep(room);
        sparkle(room, viewers);
    }

    /** Sparks fly off the forge's anvil and a little magic rises from the floating book, only with a player near. */
    private static void sparkle(Expedition room, List<Location> viewers) {
        if (room.frame % 4 != 0) return;
        Location anvil = room.center().add(Colosseum.ANVIL[0] + .5, Colosseum.ANVIL[1], Colosseum.ANVIL[2] + .5);
        if (room.frame % 12 == 0 && close(anvil, viewers)) {
            room.world.spawnParticle(Particle.CRIT, anvil, 7, .15, .05, .15, .22);
            room.world.spawnParticle(Particle.LAVA, anvil, 1, .1, 0, .1, 0);
        }
        var book = Colosseum.SHOWPIECES[Colosseum.BOOK];
        Location page = room.center().add(book.x(), book.y(), book.z());
        if (close(page, viewers)) room.world.spawnParticle(Particle.ENCHANT, page, 4, .8, .5, .8, .4);
    }

    private static boolean close(Location at, List<Location> viewers) {
        for (Location viewer : viewers)
            if (viewer.getWorld() == at.getWorld() && viewer.distanceSquared(at) < 28 * 28) return true;
        return false;
    }
}
