package pl.mchosting.server.lowy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import pl.mchosting.server.api.ResetPlan;

/** What the full reset does with Łowcy: a new tunnel and pen for everybody, but classes and other things bought with mcoins stay. */
final class LowyReset {

    /** Bought with mcoins. Keys and boosts can be found too, but nothing tells those apart. */
    static final Set<String> BOUGHT =
            Set.of("classes", "class", "classChanged", "extras", "extraStyle", "trails", "trail", "keys", "boosts");

    /** Not progress: who the player is and a setting of the pen. */
    static final Set<String> HARMLESS = Set.of("version", "name", "skin", "skinSignature", "bestFirst");

    /** Keys of older versions that are not written any more; {@code decor} would even turn into coins. */
    private static final Set<String> OLD = Set.of("decor", "mcoinBonuses");

    /** Bought things say "nothing" this way, or by being empty. */
    private static final Set<String> NOT_BOUGHT_ALONE = Set.of("extraStyle", "classChanged", "class", "trail");

    private LowyReset() {}

    /** The contest for Minecraft Premium that ends on 15 January 2027 (Fiq 29.12.2026) is still called after December. */
    private static final String LAST_CONTEST = "2026-12;";

    static ResetPlan plan(Path folder) {
        return new ResetPlan("MchostingLowy")
                .unlessOwnerAgrees(() -> contestWithoutResult(folder.resolve(LowyRace.FILE)))
                .editFiles(
                        "gracze/*.properties",
                        "zapisy łowców (klasy, dodatki, ślady, klucze i dopalacze zostają)",
                        ResetPlan.properties(LowyReset::fresh),
                        ResetPlan.undoProperties(LowyReset::undone))
                .wipeFiles("gracze/*.tmp", "niedokończone zapisy łowców")
                .keepFiles(LowyRace.FILE, "wyniki konkursów o Premium")
                .keepFiles("skrzynki.yml", "ustawienia skrzynek i cen")
                .keepFiles("skrzynki-stare.yml", "ustawienia skrzynek i cen")
                .keepFiles("mapa-zbudowana", "znacznik zbudowanej mapy");
    }

    /** The winner is worked out from the coins in the saves, so it has to be written down before those are gone. */
    static Optional<String> contestWithoutResult(Path winners) {
        try {
            if (Files.exists(winners)
                    && Files.readString(winners).lines().anyMatch(line -> line.startsWith(LAST_CONTEST))) {
                return Optional.empty();
            }
        } catch (IOException e) {
            return Optional.of(LowyRace.FILE + " nie da się odczytać");
        }
        return Optional.of("konkurs o Premium do 15 stycznia nie ma jeszcze zwycięzcy w " + LowyRace.FILE
                + ", a reset zeruje monety, które się w nim liczą");
    }

    /** The hunter of before the reset. It took nothing that was bought, so the save of now knows all of that better. */
    static Map<String, String> undone(Map<String, String> saved, Map<String, String> now) {
        Map<String, String> both = new TreeMap<>(saved);
        for (String key : BOUGHT) {
            if (now.containsKey(key)) both.put(key, now.get(key));
        }
        return both;
    }

    /** A new hunter who still has what they bought; without a save when that is nothing. */
    static Optional<Map<String, String>> fresh(Map<String, String> before) {
        Set<String> known = new HashSet<>(HunterCodec.encode(Hunter.fresh()).keySet());
        known.addAll(BOUGHT);
        known.addAll(HARMLESS);
        known.addAll(OLD);
        for (String key : before.keySet()) {
            if (!known.contains(key)) {
                throw new IllegalArgumentException("unknown key " + key);
            }
        }
        Map<String, String> after = new TreeMap<>(HunterCodec.encode(Hunter.fresh()));
        boolean bought = false;
        for (Map.Entry<String, String> entry : before.entrySet()) {
            String key = entry.getKey();
            if (BOUGHT.contains(key) || HARMLESS.contains(key)) {
                after.put(key, entry.getValue());
            }
            bought |= BOUGHT.contains(key)
                    && !NOT_BOUGHT_ALONE.contains(key)
                    && !entry.getValue().isBlank();
        }
        return bought ? Optional.of(after) : Optional.empty();
    }
}
