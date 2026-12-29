package pl.mchosting.server.minigry;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.nio.charset.StandardCharsets;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class MinigryResetTest {

    @Test
    void coursesStayWithoutTheirRecords() throws Exception {
        String courses = "courses:\n  trasa1:\n    name: Łąka\n    points:\n    - 1,2,3\n";
        byte[] file = (courses + "records:\n  trasa1:\n  - a;Ala;1000\n").getBytes(StandardCharsets.UTF_8);

        byte[] after = MinigryReset.withoutRecords(file).orElseThrow();

        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString(new String(after, StandardCharsets.UTF_8));
        assertFalse(yaml.contains("records"));
        assertEquals("Łąka", yaml.getString("courses.trasa1.name"));
        assertEquals(1, yaml.getStringList("courses.trasa1.points").size());
        assertArrayEquals(after, MinigryReset.withoutRecords(after).orElseThrow());
    }
}
