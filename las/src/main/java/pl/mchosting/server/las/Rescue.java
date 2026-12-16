package pl.mchosting.server.las;

import java.util.*;
import net.kyori.adventure.text.Component;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;

final class Rescue {
    private enum Character {
        MINER(
                "Iga • górniczka",
                Villager.class,
                1,
                -50,
                "Iga: Pod kopalnią znaleźliśmy poroże oplecione przewodem. Kiedy je odcięłam, las zaczął szeptać. Mam przewód."),
        SAWYER(
                "Jan • drwal",
                Villager.class,
                -50,
                1,
                "Jan: Strażnik prowadził nas kiedyś przez mgłę. Teraz goni każdy głos z radia. Ocaliłem akumulator."),
        KEEPER(
                "Mira • kronikarka",
                Villager.class,
                50,
                1,
                "Mira: Strażnik powtarza ostatnie wezwanie zaginionej załogi. Na tej częstotliwości ktoś jeszcze słucha."),
        FOX("Lis • 1 grzyb", Fox.class, -10, 0, "Lis dołącza do obozu. O każdym świcie przyniesie grzyb."),
        WOLF("Wilk • 1 grzyb", Wolf.class, 10, 0, "Wilk dołącza do obozu. O każdym zmierzchu wzmocni ogień o 5 żaru.");
        final String label, story;
        final Class<? extends Mob> type;
        final int x, z;

        Character(String label, Class<? extends Mob> type, int x, int z, String story) {
            this.label = label;
            this.type = type;
            this.x = x;
            this.z = z;
            this.story = story;
        }

        boolean animal() {
            return type != Villager.class;
        }
    }

    private final Map<Character, Mob> actors = new EnumMap<>(Character.class);
    private final Set<Character> rescued = EnumSet.noneOf(Character.class);
    private final Set<UUID> votes = new HashSet<>();
    private final Set<UUID> members;
    private final World world;
    private final int origin;
    private final int rotation;
    private final List<BlockDisplay> aircraft = new ArrayList<>();
    private int flight;
    private boolean repaired;

    Rescue(World world, int origin, Set<UUID> members) {
        this.world = world;
        this.origin = origin;
        this.members = members;
        rotation = Forest.rotation(world.getSeed(), origin / Forest.SPACING);
    }

    private Location at(double x, double y, double z) {
        return new Location(world, origin + 0.5 + x, y, 0.5 + z);
    }

    private Location position(Character role) {
        if (rescued.contains(role)) return at((role.ordinal() - 2) * 2, 65, -4);
        int x = role.x, z = role.z;
        if (!role.animal())
            for (int i = 0; i < rotation; i++) {
                int old = x;
                x = z;
                z = -old;
            }
        return at(x, 65, z);
    }

    private void tell(String message) {
        for (UUID id : members) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) p.sendMessage(message);
        }
    }

    private void populate() {
        for (Character role : Character.values()) {
            Mob current = actors.get(role);
            if (current != null && current.isValid()) continue;
            Location pos = position(role);
            if (!world.isChunkLoaded(pos.getBlockX() >> 4, pos.getBlockZ() >> 4)) continue;
            Mob actor = world.spawn(pos, role.type, e -> {
                e.setPersistent(false);
                e.setAI(false);
                e.setInvulnerable(true);
                e.setCollidable(false);
                e.setCustomNameVisible(true);
                e.customName(Component.text(
                        rescued.contains(role) ? "Ocalono • " + role.label.split(" • ")[0] : role.label));
            });
            actors.put(role, actor);
        }
    }

    void interact(PlayerInteractEntityEvent event, Camp camp, boolean down) {
        for (var entry : actors.entrySet()) {
            if (!entry.getValue().equals(event.getRightClicked())) continue;
            event.setCancelled(true);
            if (down || flight > 0 || event.getHand() != EquipmentSlot.HAND) return;
            Character role = entry.getKey();
            Player player = event.getPlayer();
            if (rescued.contains(role)) {
                player.sendMessage(role.story);
                return;
            }
            if (camp.night) {
                player.sendMessage("Wróć za dnia, kiedy mgła opadnie.");
                return;
            }
            if (role.animal() && camp.food < 1) {
                player.sendMessage("Dostarcz grzyb do obozu i wróć.");
                return;
            }
            if (role.animal()) camp.food--;
            rescued.add(role);
            entry.getValue().remove();
            tell(role.story);
            tell(status());
            return;
        }
    }

    private boolean complete() {
        return rescued.containsAll(List.of(Character.MINER, Character.SAWYER, Character.KEEPER));
    }

    String status() {
        if (repaired) return "Radio działa. PPM na szafie grającej przy ogniu • głos za ewakuacją lub wycofanie głosu.";
        if (complete()) return "Za dnia napraw radio przy ognisku za 6 drewna. Kliknij PPM szafę grającą.";
        return "Ocal mieszkańców • " + rescued.stream().filter(r -> !r.animal()).count()
                + "/3. Przeszukaj kopalnię, tartak i cmentarz.";
    }

    void radio(Player player, Camp camp) {
        if (flight > 0) return;
        if (!complete()) {
            player.sendMessage(status());
            return;
        }
        if (camp.night || camp.seconds < 10) {
            player.sendMessage("Wróć za dnia, minimum 10 s przed nocą.");
            return;
        }
        if (!repaired) {
            if (!player.isSneaking() || camp.wood < 6) {
                player.sendMessage("Kucnij i kliknij PPM • naprawa za 6 drewna.");
                return;
            }
            camp.wood -= 6;
            repaired = true;
            tell("Radio: Tu Świt. Widzimy wasz ogień. Potwierdźcie odbiór. " + status());
            return;
        }
        UUID id = player.getUniqueId();
        if (!votes.add(id)) votes.remove(id);
        tell("Ewakuacja kończy wyprawę • głosy " + votes.size() + "/" + members.size()
                + ". PPM na radiu zmienia głos.");
        if (votes.equals(members)) {
            flight = 8;
            tell("Świt nadlatuje! Zabieramy wszystkich.");
            helicopter();
        }
    }

    private void part(Material material, float x, float y, float z, float w, float h, float d) {
        aircraft.add(world.spawn(at(0, 81, 12), BlockDisplay.class, e -> {
            e.setPersistent(false);
            e.setBlock(material.createBlockData());
            e.setTeleportDuration(19);
            var t = e.getTransformation();
            t.getTranslation().set(x, y, z);
            t.getScale().set(w, h, d);
            e.setTransformation(t);
        }));
    }

    private void helicopter() {
        part(Material.ORANGE_CONCRETE, -1, 0, -2, 2, 1.7f, 4);
        part(Material.BLACK_STAINED_GLASS, -0.95f, 0.45f, -2.8f, 1.9f, 1.1f, 0.9f);
        part(Material.WHITE_CONCRETE, -0.3f, 0.8f, 2, 0.6f, 0.6f, 4);
        part(Material.ORANGE_CONCRETE, -0.2f, 1, 5, 0.4f, 1.7f, 1);
        for (float x : new float[] {-0.85f, 0.65f}) {
            part(Material.BLACK_CONCRETE, x, -0.55f, -2, 0.2f, 0.2f, 4);
            part(Material.IRON_BLOCK, x, -0.4f, -1, 0.2f, 0.4f, 2);
        }
        part(Material.IRON_BLOCK, -0.2f, 1.7f, -0.2f, 0.4f, 0.5f, 0.4f);
        part(Material.BLACK_CONCRETE, -5, 2.2f, -0.15f, 10, 0.12f, 0.3f);
        part(Material.BLACK_CONCRETE, -0.15f, 2.2f, -5, 0.3f, 0.12f, 10);
    }

    void spin() {
        if (aircraft.isEmpty()) return;
        for (BlockDisplay blade : aircraft.subList(aircraft.size() - 2, aircraft.size())) {
            var transform = blade.getTransformation();
            transform.getTranslation().rotateY(0.65f);
            transform.getLeftRotation().rotateY(0.65f);
            blade.setInterpolationDelay(0);
            blade.setInterpolationDuration(2);
            blade.setTransformation(transform);
        }
    }

    boolean flying() {
        return flight > 0;
    }

    boolean tick(Camp camp) {
        if (flight > 0) {
            int approach = Math.max(0, flight - 3);
            Location pos = at(0, flight <= 2 ? 80 : 69 + approach * 2, approach * 2);
            for (BlockDisplay part : aircraft) part.teleport(pos);
            world.playSound(pos, Sound.ENTITY_ENDER_DRAGON_FLAP, 1.5f, 1.7f);
            world.spawnParticle(Particle.CLOUD, at(0, 66, 0), 30, 3, 0.2, 3, 0.1);
            return --flight == 0;
        }
        populate();
        if (camp.night && camp.seconds == Camp.NIGHT) {
            votes.clear();
            if (rescued.contains(Character.WOLF)) camp.fire = Math.min(100, camp.fire + 5);
        }
        if (!camp.night && camp.seconds == Camp.DAY && rescued.contains(Character.FOX)) camp.food++;
        return false;
    }

    void leave(UUID id) {
        votes.remove(id);
    }

    void clear() {
        actors.values().forEach(Entity::remove);
        aircraft.forEach(Entity::remove);
    }
}
