package pl.mchosting.server.minigry;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import pl.mchosting.server.api.ResetPlan;

/** What the full reset does with minigames: arenas and parkour courses stay, records go. Other results are in the accounts. */
final class MinigryReset {

    private MinigryReset() {}

    static ResetPlan plan() {
        return new ResetPlan("MchostingMinigry")
                .keepFiles("arenas.yml", "areny")
                .wipeFiles("arenas.yml.tmp", "niedokończone zapisy")
                .editFiles(
                        "parkour.yml", "trasy parkouru (trasy zostają, rekordy znikają)", MinigryReset::withoutRecords)
                .wipeFiles("parkour.yml.tmp", "niedokończone zapisy");
    }

    static Optional<byte[]> withoutRecords(byte[] file) throws InvalidConfigurationException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString(new String(file, StandardCharsets.UTF_8));
        if (!yaml.contains("records")) {
            return Optional.of(file);
        }
        yaml.set("records", null);
        return Optional.of(yaml.saveToString().getBytes(StandardCharsets.UTF_8));
    }
}
