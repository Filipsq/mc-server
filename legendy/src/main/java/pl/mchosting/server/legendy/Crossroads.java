package pl.mchosting.server.legendy;

import static pl.mchosting.server.legendy.LegendMenu.text;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.joml.Matrix4f;
import pl.mchosting.server.legendy.Expedition.Member;

/**
 * The choice between two maps of a trial (Fiq 2026-12-23: "czy chcesz przejść dalej, czy chcesz może wyjść"): a portal
 * out on the left, a portal on to the next map on the right, and over them a board that tells what was won and what
 * comes next. Nothing happens by itself, and in a duet both have to choose the same.
 */
final class Crossroads {
    enum Way {
        /** Between the portals, or a duet that has not agreed. */
        STAY,
        ON,
        OUT
    }

    /** Sideways offset of the portals from the middle of the room: out on the left, on to the right. */
    static final double SIDE = 4.5;
    /** Frames everybody has to stand in the portal out: running through it by mistake does nothing. */
    static final int HOLD = 6;

    /** Height of the lower edge of the board: over the words of both portals. */
    private static final double BOARD = 7;

    private final Location center;
    private final List<Portal> portals = new ArrayList<>();
    private final TextDisplay board;
    private int held;

    /**
     * @param next what the portal on to the next map says
     * @param lines the board over the portals, as MiniMessage text
     */
    Crossroads(Location center, int region, Portal.Face next, List<String> lines, int now) {
        this.center = center;
        portals.add(new Portal(foot(center, -SIDE), region, Portal.Face.OUT, now));
        portals.add(new Portal(foot(center, SIDE), region, next, now));
        board = center.getWorld().spawn(center.clone().add(0, BOARD, -Crossing.DEPTH - 1.5), TextDisplay.class, e -> {
            e.setPersistent(false);
            e.text(text(String.join("<newline>", lines)));
            e.setLineWidth(400);
            e.setBackgroundColor(Color.fromARGB(200, 14, 16, 38));
            e.setBrightness(new Display.Brightness(15, 15));
            e.setShadowed(true);
            e.setTransformationMatrix(new Matrix4f().scale(1.7f));
        });
        center.getWorld().playSound(center, Sound.BLOCK_END_PORTAL_SPAWN, .5f, 1.3f);
    }

    private static Location foot(Location center, double side) {
        return center.clone().add(side, 0, -Crossing.DEPTH);
    }

    /** One frame; what the party has decided. */
    Way step(List<Member> party, int now) {
        for (Portal portal : portals) portal.step(now);
        List<Way> ways = new ArrayList<>();
        for (Member m : party) {
            Location p = m.player.getLocation();
            ways.add(at(p.getX() - center.getX(), center.getZ() - p.getZ()));
        }
        Way way = agreed(ways);
        if (way == Way.STAY && now % 4 == 0)
            for (int i = 0; i < party.size(); i++)
                if (ways.get(i) != Way.STAY)
                    for (Member m : party)
                        LegendsHud.notice(
                                m.player,
                                text(
                                        m == party.get(i)
                                                ? "<yellow>Czekamy na partnera"
                                                : "<yellow>Partner chce "
                                                        + (ways.get(i) == Way.ON ? "iść dalej" : "wyjść")
                                                        + " • wejdź w ten sam portal"),
                                22);
        held = way == Way.OUT ? held + 1 : 0;
        if (way != Way.OUT) return way;
        for (Member m : party) LegendsHud.notice(m.player, text(leaving(held)), 12);
        return held >= HOLD ? Way.OUT : Way.STAY;
    }

    /** What a party that stands in a portal out reads. */
    static String leaving(int held) {
        return "<gold>Wychodzisz <yellow>" + "▰".repeat(Math.min(held, HOLD)) + "<dark_gray>"
                + "▰".repeat(Math.max(0, HOLD - held));
    }

    /** The portal a player stands in: {@code side} east of the middle of the room, {@code ahead} north of it. */
    static Way at(double side, double ahead) {
        if (Math.abs(ahead - Crossing.DEPTH) > Crossing.HALF_DEPTH) return Way.STAY;
        if (Math.abs(side - SIDE) <= Crossing.HALF_WIDTH) return Way.ON;
        return Math.abs(side + SIDE) <= Crossing.HALF_WIDTH ? Way.OUT : Way.STAY;
    }

    /** What everybody has chosen, or {@link Way#STAY} while they have not chosen the same. */
    static Way agreed(List<Way> ways) {
        return ways.stream().distinct().count() == 1 ? ways.getFirst() : Way.STAY;
    }

    void remove() {
        portals.forEach(Portal::remove);
        portals.clear();
        board.remove();
    }
}
