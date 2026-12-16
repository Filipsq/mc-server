package pl.mchosting.server.las;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;

final class Journal {
    private static final NamespacedKey DATA = new NamespacedKey("mchosting", "las_progress");
    private static final ZoneId WARSAW = ZoneId.of("Europe/Warsaw");
    private final Player player;
    private final int[] data;
    private static final int COINS = 0, DATE = 1, NIGHTS = 2, HARVEST = 3, HERBALIST = 4, BEST = 5;

    Journal(Player player) {
        this.player = player;
        int[] old = player.getPersistentDataContainer().get(DATA, PersistentDataType.INTEGER_ARRAY);
        data = old == null ? new int[6] : Arrays.copyOf(old, 6);
        int today = (int) LocalDate.now(WARSAW).toEpochDay();
        if (data[DATE] != today) {
            data[DATE] = today;
            data[NIGHTS] = data[HARVEST] = 0;
        }
    }

    private void save() {
        player.getPersistentDataContainer().set(DATA, PersistentDataType.INTEGER_ARRAY, data);
    }

    int coins() {
        return data[COINS];
    }

    boolean herbalist() {
        return data[HERBALIST] != 0;
    }

    boolean unlock() {
        if (herbalist() || coins() < 100) return false;
        data[COINS] -= 100;
        data[HERBALIST] = 1;
        save();
        return true;
    }

    String badges() {
        StringJoiner badges = new StringJoiner(" • ");
        for (int target : new int[] {10, 25, 50, 99}) if (data[BEST] >= target) badges.add(target + " nocy");
        return badges.length() == 0 ? "Pierwsza odznaka po 10 nocach" : "Odznaki: " + badges;
    }

    String goals() {
        return "Dziś • noce " + data[NIGHTS] + "/3 • zbiory " + data[HARVEST] + "/10 • rekord " + data[BEST];
    }

    private void advance(int index, int limit) {
        if (data[index] < limit && ++data[index] == limit) {
            data[COINS] += 25;
            player.sendMessage("Zadanie dnia ukończone! +25 leśnych monet");
        }
        save();
    }

    void harvest() {
        advance(HARVEST, 10);
    }

    void survived(int streak) {
        int reward = 10;
        if (streak > data[BEST]) {
            if (streak == 10 || streak == 25 || streak == 50 || streak == 99) {
                reward += streak * 2;
                player.sendMessage("Nowa odznaka • " + streak + " nocy!");
            }
            data[BEST] = streak;
        }
        data[COINS] += reward;
        advance(NIGHTS, 3);
        player.sendMessage("Przetrwano noc • +" + reward + " leśnych monet • saldo " + coins());
    }

    static String ranking(World world, boolean boosted, String team, int score) {
        var key = new NamespacedKey("mchosting", boosted ? "las_plus" : "las_top");
        var storage = world.getPersistentDataContainer();
        String old = storage.getOrDefault(key, PersistentDataType.STRING, "");
        if (score == 0) return old.isEmpty() ? "Brak wyników" : old;
        List<String> rows = new ArrayList<>(old.lines().toList());
        int best = score;
        for (String row : List.copyOf(rows)) {
            if (row.substring(row.indexOf(' ') + 1).equals(team)) {
                best = Math.max(best, Integer.parseInt(row.split(" ", 2)[0]));
                rows.remove(row);
            }
        }
        rows.add(best + " " + team);
        rows.sort(Comparator.comparingInt((String row) -> Integer.parseInt(row.split(" ", 2)[0]))
                .reversed());
        String result = String.join("\n", rows.subList(0, Math.min(10, rows.size())));
        storage.set(key, PersistentDataType.STRING, result);
        return result;
    }
}
