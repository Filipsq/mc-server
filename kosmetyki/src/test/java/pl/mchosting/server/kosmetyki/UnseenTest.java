package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class UnseenTest {

    private final UUID ola = UUID.randomUUID();
    private final UUID jan = UUID.randomUUID();
    private final UUID ewa = UUID.randomUUID();
    private final Unseen unseen = new Unseen();

    @Test
    void onlyThoseWhoHidThePlayerDoNotSeeThem() {
        unseen.hide(jan, ola);
        assertEquals(Set.of(jan), unseen.from(ola));
        assertEquals(Set.of(), unseen.from(jan));
        unseen.show(jan, ola);
        assertEquals(Set.of(), unseen.from(ola));
    }

    @Test
    void whoLeavesTheServerSeesEverybodyWhenTheyAreBack() {
        unseen.hide(jan, ola);
        unseen.hide(jan, ewa);
        unseen.hide(ewa, ola);
        unseen.forget(jan);
        assertEquals(Set.of(ewa), unseen.from(ola));
        assertEquals(Set.of(), unseen.from(ewa));
    }
}
