package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.junit.jupiter.api.Test;

final class OwnMovesTest {

    private static final Location TO = new Location(null, 1, 2, 3);

    /** An animal that only knows how to be moved. */
    private static Entity animal(BooleanSupplier teleport) {
        return (Entity) Proxy.newProxyInstance(
                OwnMovesTest.class.getClassLoader(),
                new Class<?>[] {Entity.class},
                (self, method, args) -> switch (method.getName()) {
                    case "teleport" -> teleport.getAsBoolean();
                    case "equals" -> self == args[0];
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    @Test
    void onlyTheAnimalThatTheGameMovesMayBeMoved() {
        Entity[] animals = new Entity[2];
        boolean[] seen = new boolean[2];
        animals[1] = animal(() -> true);
        animals[0] = animal(() -> {
            seen[0] = OwnMoves.moves(animals[0]);
            seen[1] = OwnMoves.moves(animals[1]);
            return true;
        });
        assertFalse(OwnMoves.moves(animals[0]));
        OwnMoves.teleport(animals[0], TO);
        assertTrue(seen[0]);
        assertFalse(seen[1]);
        assertFalse(OwnMoves.moves(animals[0]));
    }

    @Test
    void aMoveThatFailsIsOverToo() {
        Entity animal = animal(() -> {
            throw new IllegalStateException();
        });
        assertThrows(IllegalStateException.class, () -> OwnMoves.teleport(animal, TO));
        assertFalse(OwnMoves.moves(animal));
    }

    /** Minecraft tells the players about an animal at once only when its data changes. */
    @Test
    void anAnimalInAShowChangesInEveryTickAndStaysInItsPlace() {
        List<Location> places = new ArrayList<>();
        List<Integer> frost = new ArrayList<>();
        Entity animal = (Entity) Proxy.newProxyInstance(
                OwnMovesTest.class.getClassLoader(), new Class<?>[] {Entity.class}, (self, method, args) -> {
                    if (method.getName().equals("teleport")) {
                        return places.add((Location) args[0]);
                    }
                    frost.add((Integer) args[0]);
                    return null;
                });
        for (int tick = 0; tick < 6; tick++) {
            OwnMoves.show(animal, TO, tick);
            assertTrue(places.get(tick).toVector().distance(TO.toVector()) < .01);
            if (tick > 0) {
                assertNotEquals(places.get(tick - 1), places.get(tick));
                assertNotEquals(frost.get(tick - 1), frost.get(tick));
            }
        }
    }
}
