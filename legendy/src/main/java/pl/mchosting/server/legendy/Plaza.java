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
        "Ulepszenia",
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

    private static final String[] SIGN_TEXT = {
        "<gold><bold>KOLOSEUM LEGEND</bold><newline><white>Kompas prowadzi do każdego stanowiska",
        "<gold><bold>WYLĘGARNIA</bold><newline><white>Spójrz na jajko i kliknij PPM",
        "<gold><bold>KUŹNIA • ZBROJOWNIA</bold><newline><white>Bronie i ich ulepszenia",
        "<gold><bold>PLAC TRENINGOWY</bold><newline><white>LPM na manekinie • próba 10 s",
        "<gold><bold>POMOCNICY</bold><newline><white>Drużyna, ulepszenia i synergie",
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

    /** The live part of the hatchery: outlines, descriptions and hatch animations of this lobby. */
    final Hatchery hatchery = new Hatchery();

    /** Scoreboard tag of a click box of the hatchery, followed by the number of its display column. */
    static final String EGG_TAG = "legendy_egg_";

    /** Scoreboard tag of the click box round the rainbow egg and its altar. */
    static final String RAINBOW_TAG = "legendy_rainbow";

    /** How big the egg models are drawn: the one scale of {@link HatcheryLayout#MODEL_SCALE}. */
    static final float EGG_SCALE = HatcheryLayout.MODEL_SCALE;

    /** The armourer by the road from the gate. */
    private final Armourer armourer = new Armourer();
    /** The alchemist opposite him. */
    private final Alchemist alchemist = new Alchemist();

    /** Scoreboard tag of a keeper's click box, followed by the number of its station (Colosseum.STATIONS). */
    static final String KEEPER_TAG = "legendy_keeper_";

    /** How big the keepers' holograms are drawn and how high their middle floats over the plate. */
    static final float KEEPER_SCALE = 2.2f;

    static final double KEEPER_MIDDLE = 2.1;

    /** The station whose keeper this click box belongs to, or -1. */
    static int keeperOf(Entity entity) {
        if (!(entity instanceof Interaction)) return -1;
        for (int i = 0; i < Colosseum.STATIONS.length; i++)
            if (entity.getScoreboardTags().contains(KEEPER_TAG + i)) return i;
        return -1;
    }

    /** Whether this is the click box of the rainbow egg. */
    static boolean rainbow(Entity entity) {
        return entity instanceof Interaction && entity.getScoreboardTags().contains(RAINBOW_TAG);
    }

    /** The display column (0 = westernmost) whose click box this is, or -1. */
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

    /** Where the model of an exhibit egg is drawn: the middle of its cube, turned to the rose. */
    static Location eggAt(Expedition room, int id) {
        var slot = HatcheryLayout.slot(id);
        // The display centres the model's cube; the shell's foot hangs MODEL_ORIGIN below it, right on the slot.
        Location at = room.center().add(slot.x(), slot.y() + HatcheryLayout.MODEL_ORIGIN, slot.z());
        at.setYaw(slot.yaw() + 180); // the display draws the model turned around
        return at;
    }

    int hostStation(Entity entity) {
        return showcase.station(entity);
    }

    void clear() {
        hatchery.clear();
        showcase.clear();
        armourer.clear();
        alchemist.clear();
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
        // Names over the two stations by the eggs (Fiq 2026-12-21): what their tools open.
        String[] labels = {
            "<gold><bold>KUŹNIA POLOWA</bold><newline><white>PPM na kowadło • ulepsz broń",
            "<light_purple><bold>KRĄG PRZYWOŁAŃ</bold><newline><white>PPM na księgę • pomocnicy"
        };
        for (int i = 0; i < labels.length; i++) {
            Colosseum.Point stand = Colosseum.STATIONS[i];
            String label = labels[i];
            showcase.add(
                    room.center().add(stand.x() + .5, 4.2, stand.z() + .5),
                    where -> room.world.spawn(where, TextDisplay.class, e -> {
                        e.setPersistent(false);
                        e.setBillboard(Display.Billboard.CENTER);
                        e.setViewRange(.35f);
                        e.setShadowed(true);
                        e.setBackgroundColor(Color.fromARGB(0xB0, 0x10, 0x18, 0x2C));
                        e.text(text(label));
                    }));
        }
        int index = 0;
        // Their keepers: a companion model drawn big with a glowing outline, like a hologram
        // (Fiq 2026-12-21), the fire golem as the smith and the druid by the book. A click on either opens its menu.
        String[] keepers = {"h3_s4", "h1_s4"};
        Color[] glows = {Color.fromRGB(0xFFB454), Color.fromRGB(0xC08BFF)};
        for (int i = 0; i < keepers.length; i++) {
            var spot = Colosseum.keeper(i);
            Location at = room.center().add(spot.x() + .5, spot.y() + KEEPER_MIDDLE, spot.z() + .5);
            at.setYaw(spot.yaw() + 180);
            ItemStack item = model(keepers[i], i == 0 ? "Kowal" : "Druid");
            Color glow = glows[i];
            showcase.add(
                    at,
                    where -> {
                        ItemDisplay shown = display(room, where, item, KEEPER_SCALE);
                        shown.setGlowing(true);
                        shown.setGlowColorOverride(glow);
                        return shown;
                    },
                    new Hover(.18f, 0, 10, index++ * 1.7f),
                    KEEPER_SCALE,
                    -1,
                    false);
            clickBox(showcase, room.center().add(spot.x() + .5, spot.y(), spot.z() + .5), 1.8f, 3.6f, i);
        }
        armourer.build(room, showcase);
        alchemist.build(room, showcase);
        // The great crystal of the square turns inside the copper ring of LobbyStands.
        ItemStack jewel = model("plaza/crystal", "crystal");
        showcase.add(
                room.center().add(0, 10.4, 0),
                where -> {
                    ItemDisplay gem = display(room, where, jewel, 7);
                    gem.setViewRange(1.5f);
                    return gem;
                },
                new Hover(.35f, 24, 0, 0),
                7,
                -1,
                false);
        // Short viewing distance: a meeting point up close, an unobstructed view of the hatchery from spawn.
        showcase.add(
                room.center().add(0, 4.6, 0),
                where -> room.world.spawn(where, TextDisplay.class, e -> {
                    e.setPersistent(false);
                    e.setBillboard(Display.Billboard.CENTER);
                    e.setViewRange(.26f);
                    e.setShadowed(true);
                    e.setBackgroundColor(Color.fromARGB(0x9C, 0x11, 0x16, 0x3B));
                    e.text(
                            text(
                                    "<gold>✦ <aqua><bold>ŹRÓDŁO LEGEND</bold> <gold>✦<newline><white>Kompas • wybierz cel podróży"));
                }));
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
        eggs(room);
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

    /**
     * The exhibit of the hatchery: the banner and the name of every region on the back wall (what a player sees from
     * afar), every egg model on its slot, one invisible click box per display column and a small golden plate under
     * every egg. All of it is static: spawned once when a player comes near and never touched again, nothing bobs or
     * spins. The box reaches from the front of the display to above the upper egg, so the egg at the back can be
     * clicked from the alley too; which of the two eggs the player meant is decided by the crosshair ({@link
     * Hatchery#aimed}). There are no signs on the eggs: the description appears for the player who looks at one.
     */
    private void eggs(Expedition room) {
        for (var banner : HatcheryDecor.banners()) {
            Location at = room.center().add(banner.x(), banner.y(), banner.z());
            // The model's hook point (the middle of its top edge) is the middle of its cube, so it hangs from the
            // display's own position; like every item model it is drawn turned around, hence the half turn that
            // brings its front to the rose.
            at.setYaw(banner.yaw() + 180);
            ItemStack item = model("region/banner" + banner.region(), HatcheryDecor.name(banner.region()));
            showcase.add(at, where -> display(room, where, item, banner.scale()));
        }
        for (var name : HatcheryDecor.names()) {
            Location at = room.center().add(name.x(), name.y(), name.z());
            at.setYaw(name.yaw()); // a text display's face looks along its yaw: at the rose
            String label = "<" + HatcheryDecor.hex(name.region()) + "><bold>" + name.text() + "</bold>";
            showcase.add(
                    at,
                    where -> room.world.spawn(where, TextDisplay.class, e -> {
                        e.setPersistent(false);
                        e.setBillboard(Display.Billboard.FIXED);
                        e.setAlignment(TextDisplay.TextAlignment.CENTER);
                        e.setLineWidth(400); // one line, however long the region's name is
                        e.setShadowed(true);
                        e.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
                        e.setBrightness(new Display.Brightness(15, 15));
                        e.setViewRange(1.5f);
                        e.text(text(label));
                        e.setTransformationMatrix(new Matrix4f().scale(name.scale()));
                    }));
        }
        for (int id = 0; id < HatcheryInfo.EGGS; id++) {
            int egg = id;
            showcase.add(eggAt(room, id), where -> display(room, where, LegendMenu.shell(egg), EGG_SCALE));
        }
        double middle = (HatcheryLayout.RADIUS[0] + HatcheryLayout.FRONT) / 2 + .45;
        for (int column = 0; column < HatcheryInfo.COLUMN_COUNT; column++) {
            int tag = column;
            double[] at = HatcheryLayout.point(middle, HatcheryLayout.angle(HatcheryInfo.column(column)[0]));
            showcase.add(
                    room.center().add(at[0], .2, at[1]),
                    where -> room.world.spawn(where, Interaction.class, e -> {
                        e.setPersistent(false);
                        e.setInteractionWidth(1.9f);
                        e.setInteractionHeight(
                                (float) (HatcheryLayout.BASE[HatcheryLayout.TIERS - 1] + HatcheryLayout.EGG_HEIGHT));
                        e.setResponsive(false);
                        e.addScoreboardTag(EGG_TAG + tag);
                    }));
        }
        // One box round the altar and the rainbow egg over it (RainbowStand draws both).
        showcase.add(
                room.center().add(Colosseum.RAINBOW.x(), .1, Colosseum.RAINBOW.z()),
                where -> room.world.spawn(where, Interaction.class, e -> {
                    e.setPersistent(false);
                    e.setInteractionWidth(2.8f);
                    e.setInteractionHeight(Colosseum.RAINBOW_TOP + RainbowTimeline.FLOAT + 3);
                    e.setResponsive(false);
                    e.addScoreboardTag(RAINBOW_TAG);
                }));
        // The plates come last: when a fresh lobby fills up over a few seconds, the eggs appear before them. The egg
        // models have no base of their own and stand a plate's height above the step, so without the plates they
        // would float. A plate is one squeezed block: no item model, no animation, drawn only from nearby.
        var gold = Bukkit.createBlockData("minecraft:" + HatcheryDecor.PLATE_BLOCK);
        float side = HatcheryDecor.PLATE_SIDE;
        Matrix4f flat = new Matrix4f().translate(-side / 2, 0, -side / 2).scale(side, HatcheryDecor.PLATE_HEIGHT, side);
        for (var plate : HatcheryDecor.plates()) {
            Location at = room.center().add(plate.x(), plate.y(), plate.z());
            at.setYaw(plate.yaw());
            showcase.add(
                    at,
                    where -> room.world.spawn(where, BlockDisplay.class, e -> {
                        e.setPersistent(false);
                        e.setBlock(gold);
                        e.setBrightness(new Display.Brightness(15, 15));
                        e.setViewRange(.6f);
                        e.setTransformationMatrix(flat);
                    }));
        }
    }

    /** The invisible box a click on the keeper of a station hits: its feet, its width and height. */
    static void clickBox(Showcase showcase, Location feet, float width, float height, int station) {
        showcase.add(
                feet,
                where -> where.getWorld().spawn(where, Interaction.class, e -> {
                    e.setPersistent(false);
                    e.setInteractionWidth(width);
                    e.setInteractionHeight(height);
                    e.setResponsive(true);
                    e.addScoreboardTag(KEEPER_TAG + station);
                }));
    }

    static ItemDisplay display(Expedition room, Location at, ItemStack item, float scale) {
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
        showcase.tick(viewers, room.frame);
        armourer.step(room, viewers);
        alchemist.step(room, viewers);
        hatchery.step(room);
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
        // The fountain splashes round its golden cap; the keepers' holograms shimmer.
        Location fountain = room.center().add(0, Colosseum.COLUMN + 1.1, 0);
        if (close(fountain, viewers)) {
            room.world.spawnParticle(Particle.SPLASH, fountain, 14, .6, .2, .6, .1);
            room.world.spawnParticle(Particle.FALLING_WATER, fountain, 6, 1.6, .1, 1.6, 0);
        }
        for (int i = 0; i < Colosseum.ARMOR_STATION; i++) {
            var spot = Colosseum.keeper(i);
            Location keeper = room.center().add(spot.x() + .5, spot.y() + KEEPER_MIDDLE, spot.z() + .5);
            if (!close(keeper, viewers)) continue;
            room.world.spawnParticle(Particle.END_ROD, keeper, 2, .6, 1.2, .6, .01);
            if (i == Colosseum.FORGE_STATION)
                room.world.spawnParticle(Particle.FLAME, keeper.clone().add(0, -1.6, 0), 3, .5, .1, .5, .01);
            else room.world.spawnParticle(Particle.ENCHANT, keeper, 6, .7, 1, .7, .5);
        }
    }

    static boolean close(Location at, List<Location> viewers) {
        for (Location viewer : viewers)
            if (viewer.getWorld() == at.getWorld() && viewer.distanceSquared(at) < 28 * 28) return true;
        return false;
    }
}
