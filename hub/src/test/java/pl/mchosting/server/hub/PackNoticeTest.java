package pl.mchosting.server.hub;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

class PackNoticeTest {

    @Test
    void everyProblemSaysWhatToDoAndFitsIntoTheChat() {
        for (PackNotice.Problem problem : PackNotice.Problem.values()) {
            String all = String.join("\n", PackNotice.lines(problem));
            assertTrue(all.contains("jeszcze raz"), problem.name());
            for (String line : PackNotice.lines(problem)) {
                String plain = PlainTextComponentSerializer.plainText()
                        .serialize(MiniMessage.miniMessage().deserialize(line));
                assertFalse(plain.contains("<"), plain);
                assertTrue(plain.length() <= 90, plain);
            }
        }
    }
}
