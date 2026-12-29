package pl.mchosting.server.core;

import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import pl.mchosting.server.api.Cosmetics;
import pl.mchosting.server.api.PlayerProfile;
import pl.mchosting.server.api.ResetPlan;

/** What the full reset does with accounts: the level goes back to the start, mcoins and cosmetics stay. */
final class CoreReset {

    /** Accounts do not say whose they are, and it does not matter here. */
    private static final UUID NOBODY = new UUID(0, 0);

    private CoreReset() {}

    static ResetPlan plan() {
        return new ResetPlan("MchostingCore")
                .keepFiles("config.yml", "ustawienia i klucz mcoinów")
                .editFiles(
                        "profiles/*.properties",
                        "konta graczy (poziom, monety huba, statystyki i seria dni od zera, mcoiny i kosmetyki zostają)",
                        ResetPlan.properties(CoreReset::fresh),
                        ResetPlan.undoProperties(CoreReset::undone))
                .wipeFiles("profiles/*.tmp", "niedokończone zapisy kont")
                .keepFiles("mcoiny-czekajace.txt", "kupione mcoiny, które czekają na gracza")
                .keepFiles("mcoiny-czekajace.txt.tmp", "kupione mcoiny, które czekają na gracza")
                .keepFiles(FullReset.REQUEST, "prośba o reset")
                .keepFiles(FullReset.COPIES + "/**", "kopie i raporty resetów");
    }

    static Optional<Map<String, String>> fresh(Map<String, String> before) {
        PlayerProfile old = decode(before);
        Map<String, String> after = new TreeMap<>();
        before.forEach((key, value) -> {
            switch (key) {
                // The account cannot be read without these two.
                case "xp", "coins" -> after.put(key, "0");
                case "schema", "mcoins", "first-join", "tutorial-done", "cosmetics" -> after.put(key, value);
                default -> {
                    if (key.startsWith("worn.")) {
                        after.put(key, value);
                    } else if (!key.startsWith("daily.") && !key.startsWith("stat.")) {
                        throw new IllegalArgumentException("unknown key " + key);
                    }
                }
            }
        });
        PlayerProfile kept = decode(after);
        if (kept.mcoins() != old.mcoins() || !kept.cosmetics().equals(old.cosmetics())) {
            throw new IllegalStateException("something bought would be lost");
        }
        return Optional.of(after);
    }

    /** The old account, with what was bought since the reset. */
    private static Map<String, String> undone(Map<String, String> saved, Map<String, String> now) {
        PlayerProfile old = decode(saved);
        PlayerProfile current = decode(now);
        Set<String> owned = new HashSet<>(old.cosmetics().owned());
        owned.addAll(current.cosmetics().owned());
        // Nobody may end up with less than they paid for, so it is rather too much than too little: what
        // was bought since stays, also inside the games, and the balance is the higher one.
        PlayerProfile both = new PlayerProfile(
                NOBODY,
                old.totalXp(),
                old.coins(),
                Math.max(old.mcoins(), current.mcoins()),
                old.daily(),
                old.stats(),
                old.firstJoin(),
                old.tutorialDone(),
                new Cosmetics(owned, old.cosmetics().equipped()));
        Map<String, String> values = new TreeMap<>();
        Properties encoded = ProfileCodec.encode(both);
        encoded.stringPropertyNames().forEach(key -> values.put(key, encoded.getProperty(key)));
        return values;
    }

    private static PlayerProfile decode(Map<String, String> values) {
        Properties properties = new Properties();
        values.forEach(properties::setProperty);
        return ProfileCodec.decode(NOBODY, properties);
    }
}
