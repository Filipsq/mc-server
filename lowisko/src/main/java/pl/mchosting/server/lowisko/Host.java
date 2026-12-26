package pl.mchosting.server.lowisko;

import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import pl.mchosting.server.api.Figures;

/** The keeper of the settlement: stands on the pier of the port and opens the window of the house. */
final class Host implements Part, Listener {

    /** Where he stands, beside the way every new player takes. */
    static final double X = -26.5;

    static final double Z = 2.5;

    private static final double NEAR = 64;

    private final LowiskoPlugin game;
    private final List<Entity> things = new ArrayList<>();
    private Figures.Figure figure;
    private Location place;

    Host(LowiskoPlugin game) {
        this.game = game;
    }

    @Override
    public void open(World world) {
        place = new Location(world, X, Harbour.DECK + 1, Z, 180, 0);
        Figures figures = game.getServer().getServicesManager().load(Figures.class);
        if (figures != null) {
            figure = figures.place(
                            "lowcy/hodowca",
                            new Figures.Place(world.getUID(), X, Harbour.DECK + 1, Z, 180),
                            Figures.Style.of(1))
                    .orElse(null);
        }
    }

    @Override
    public void tick() {
        if (place == null || game.getServer().getCurrentTick() % 20 != 0) {
            return;
        }
        boolean near = place.getWorld().getPlayers().stream()
                .anyMatch(player -> player.getLocation().distanceSquared(place) < NEAR * NEAR);
        // The game forgets them with the land around.
        if (near && (things.isEmpty() || things.stream().anyMatch(Entity::isDead))) {
            clear();
            things.add(place.getWorld().spawn(place, Interaction.class, box -> {
                box.setPersistent(false);
                box.setInteractionWidth(1.7f);
                box.setInteractionHeight(2.5f);
                box.setResponsive(true);
            }));
            Location over = place.clone().add(0, Market.name(figure), 0);
            things.add(place.getWorld().spawn(over, TextDisplay.class, label -> {
                label.setPersistent(false);
                label.text(Texts.text("<#ffd36b><b>Gospodarz osady</b>\n<white>Twój dom z akwarium"));
                label.setBillboard(Display.Billboard.VERTICAL);
                label.setBrightness(new Display.Brightness(15, 15));
                label.setBackgroundColor(Color.fromARGB(110, 7, 20, 34));
                label.setViewRange(0.5f);
            }));
        }
    }

    @EventHandler
    void onUse(PlayerInteractEntityEvent event) {
        if (things.contains(event.getRightClicked())) {
            event.setCancelled(true);
            if (event.getHand() == EquipmentSlot.HAND) {
                visited(event.getPlayer());
            }
        }
    }

    @EventHandler
    void onHit(PrePlayerAttackEntityEvent event) {
        if (things.contains(event.getAttacked())) {
            event.setCancelled(true);
            visited(event.getPlayer());
        }
    }

    private void visited(Player player) {
        game.homes().window(player);
    }

    private void clear() {
        things.forEach(Entity::remove);
        things.clear();
    }

    @Override
    public void close() {
        clear();
        if (figure != null) {
            figure.remove();
        }
    }
}
