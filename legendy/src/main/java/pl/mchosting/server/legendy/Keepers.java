package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Villager;
import pl.mchosting.server.api.Figures;
import pl.mchosting.server.legendy.Colosseum.Host;
import pl.mchosting.server.legendy.Colosseum.Spot;

/**
 * Who stands at the stations of the square: a figure of the resource pack for each of them, at its own work (Fiq
 * 2026-12-23: "charakterystyczne dla tych miejsc postaci"). The core plugin moves them ({@link Figures}); here is only
 * where they stand, their names and the boxes a click hits. Without the resource pack they are villagers.
 */
final class Keepers {
    /**
     * Somebody of the square.
     *
     * @param figure the name of the figure in resourcepack/npc/legendy.py
     * @param ahead how far before their place they stand, and how far to their left, in blocks: so that no arm and no tail
     *     goes into the furniture around them
     */
    private record Who(String figure, float scale, double ahead, double left) {}

    private static Who host(String figure, double ahead, double left) {
        return new Who(figure, 1.6f, ahead, left);
    }

    /** Behind the high counter of a hall: larger, so that one sees what they do, and a step back from it. */
    private static Who behindCounter(String figure) {
        return new Who(figure, 1.75f, -.4, 0);
    }

    /** By station number (see {@link Plaza#NAMES}). */
    private static final Who[] HOSTS = {
        behindCounter("bronie"),
        behindCounter("opiekunka"),
        host("kronikarz", 0, 1),
        host("kupiec", 0, 0),
        host("trener", -.8, -1),
        host("herold", .6, 0),
        host("zegarmistrz", 0, 0),
        host("kustosz", 0, 0),
        behindCounter("mistrz_gildii"),
        host("straznik_prob", .2, -.2)
    };

    /** The two by the eggs, by the number of their stand (Colosseum.STATIONS), and the outline of each. */
    private static final Who[] STANDS = {new Who("kowal", 1.9f, 0, 0), new Who("druid", 1.8f, 0, 0)};

    private static final int[] OUTLINES = {0xFFB454, 0xC08BFF};
    /** How high a click by the eggs counts when nobody stands there, without the resource pack. */
    private static final float NOBODY = 4;
    /** Where the smith's anvil stands, in front of him, in blocks. */
    private static final double ANVIL = 2.5;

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

    private final List<Figures.Figure> figures = new ArrayList<>();

    /** Puts them all on the square of a lobby, with their names and click boxes. */
    void build(Expedition room, Showcase showcase) {
        for (Host host : Colosseum.HOSTS) {
            int station = host.station();
            Who who = HOSTS[station];
            Location feet = feet(room, host.x(), host.y(), host.z(), host.yaw(), who);
            var figure = place(feet, who, Figures.Style.NO_OUTLINE);
            if (figure.isEmpty()) {
                villager(room, showcase, host);
                continue;
            }
            float top = figure.get().top();
            showcase.add(
                    feet,
                    where -> room.world.spawn(where, Interaction.class, e -> {
                        e.setInteractionWidth(2.1f);
                        e.setInteractionHeight(top);
                        e.setResponsive(true);
                    }),
                    null,
                    1,
                    station,
                    false);
            showcase.add(
                    feet.clone().add(0, top + .25, 0),
                    where -> room.world.spawn(where, TextDisplay.class, e -> {
                        e.setBillboard(Display.Billboard.CENTER);
                        e.setViewRange(.5f);
                        e.setShadowed(true);
                        e.setBackgroundColor(Color.fromARGB(0xB0, 0x10, 0x18, 0x2C));
                        e.text(LegendMenu.text("<gold>" + Plaza.NAMES[station]));
                    }));
        }
        for (int stand = 0; stand < STANDS.length; stand++) {
            Spot spot = Colosseum.keeper(stand);
            Who who = STANDS[stand];
            Location feet = feet(room, spot.x(), spot.y(), spot.z(), spot.yaw(), who);
            float top =
                    place(feet, who, OUTLINES[stand]).map(Figures.Figure::top).orElse(NOBODY);
            Plaza.clickBox(showcase, feet, 2.4f, top, stand);
            if (stand == Colosseum.FORGE_STATION) {
                Location anvil = feet.clone().add(feet.getDirection().multiply(ANVIL));
                Plaza.clickBox(showcase, anvil, 1.6f, 1.7f, stand);
            }
        }
    }

    void clear() {
        figures.forEach(Figures.Figure::remove);
        figures.clear();
    }

    private static Location feet(Expedition room, double x, double y, double z, float yaw, Who who) {
        Location feet = room.center().add(x, y, z);
        feet.setYaw(yaw);
        feet.setPitch(0);
        var ahead = feet.getDirection();
        // The left of somebody who looks south (+z) is east (+x).
        return feet.add(
                ahead.getX() * who.ahead + ahead.getZ() * who.left,
                0,
                ahead.getZ() * who.ahead - ahead.getX() * who.left);
    }

    private Optional<Figures.Figure> place(Location feet, Who who, int outline) {
        Figures service = Bukkit.getServicesManager().load(Figures.class);
        if (service == null) return Optional.empty();
        var at = new Figures.Place(feet.getWorld().getUID(), feet.getX(), feet.getY(), feet.getZ(), feet.getYaw());
        var figure = service.place(
                "legendy/" + who.figure, at, Figures.Style.of(who.scale).outlined(outline));
        figure.ifPresent(figures::add);
        return figure;
    }

    private static void villager(Expedition room, Showcase showcase, Host host) {
        Location at = room.center().add(host.x(), host.y(), host.z());
        at.setYaw(host.yaw());
        showcase.add(
                at,
                where -> room.world.spawn(where, Villager.class, e -> {
                    e.setInvulnerable(true);
                    e.setCollidable(false);
                    e.setAI(false);
                    e.setSilent(true);
                    e.setProfession(PROFESSIONS[host.station()]);
                    e.setVillagerType(Villager.Type.PLAINS);
                    e.customName(LegendMenu.text("<gold>" + Plaza.NAMES[host.station()]));
                    e.setCustomNameVisible(true);
                    e.setRecipes(List.of());
                    e.setRotation(where.getYaw(), 0);
                }),
                null,
                1,
                host.station(),
                false);
    }
}
