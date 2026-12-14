package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;
import java.util.random.RandomGenerator;

final class Roster {
    static final String[] NAMES = {
        "Kamienny Strażnik",
        "Leśny Druid",
        "Lodowy Mag",
        "Iskra",
        "Łowca Burz",
        "Nocny Kruk",
        "Opiekunka Źródeł",
        "Piaskowy Duch",
        "Córka Słońca",
        "Władca Gromu",
        "Szafirowy Feniks",
        "Smoczy Cesarz",
        "Królowa Gwiazd",
        "Demon Otchłani",
        "Bóg Czasu",
        "Ren • Szkarłatny Wir",
        "Mira • Kwitnąca Łuna",
        "Yori • Lodowa Maska",
        "Kairo • Syn Zaćmienia",
        "Namiya • Pani Koralowców",
        "Vey • Tkacz Mgły"
    };
    static final String[] RANKS = {"Zwykły", "Niepospolity", "Rzadki", "Epicki", "Legendarny", "Mityczny", "Sekretny"};
    static final String[] COLORS = {"white", "green", "aqua", "light_purple", "gold", "red", "#ff67c9"};
    static final String[] SKILLS = {"Uderzenie", "Odnowa", "Zamrożenie"};
    static final int COST = 50;
    private static final int[] LIMITS = {50000, 80000, 94000, 99000, 99900, 99999, 100000};
    // IDs are persistent. New heroes join a pool without changing existing IDs.
    private static final int[][] POOLS = {
        {0, 1, 2}, {3, 4, 5, 15}, {6, 7, 8, 16}, {9, 10, 17, 20}, {11, 12, 18}, {13, 19}, {14}
    };
    static final int ORIGINAL_COUNT = 15;
    static final int[] AURAS = {0xff442f, 0xff85c4, 0x68eaff, 0xffbe28, 0x38ffbd, 0xaf87ff};
    private static final String[] TECHNIQUES = {
        "Czerwony cyklon", "Rozkwit", "Polarna pieczęć", "Rozbłysk korony", "Przypływ życia", "Senny całun"
    };

    static String skill(int id) {
        return id < ORIGINAL_COUNT ? SKILLS[id % 3] : TECHNIQUES[id - ORIGINAL_COUNT] + " • " + SKILLS[id % 3];
    }

    final List<Integer> team = new ArrayList<>(List.of(0));
    final int[] xp = new int[NAMES.length];
    final int[] stars = new int[NAMES.length];
    int gems = 150, unlocked = 0, pity = 0;

    Roster() {
        xp[0] = 1;
    }

    static int rank(int id) {
        for (int rank = 0; rank < POOLS.length; rank++) for (int hero : POOLS[rank]) if (hero == id) return rank;
        throw new IllegalArgumentException("Unknown hero " + id);
    }

    static int rarity(int roll) {
        int r = 0;
        while (roll >= LIMITS[r]) r++;
        return r;
    }

    int summon(RandomGenerator rng) {
        if (gems < COST) return -1;
        gems -= COST;
        int r = rarity(rng.nextInt(100000));
        if (++pity >= 30) r = Math.max(r, 4);
        if (r >= 4) pity = 0;
        int id = POOLS[r][rng.nextInt(POOLS[r].length)];
        xp[id] += xp[id] == 0 ? 1 : 10;
        if (team.size() < 4 && !team.contains(id)) team.add(id);
        return id;
    }

    boolean toggle(int id) {
        if (xp[id] == 0) return false;
        if (team.contains(id)) return team.size() > 1 && team.remove(Integer.valueOf(id));
        return team.size() < 4 && team.add(id);
    }

    int level(int id) {
        return Math.min(50, 1 + xp[id] / 10);
    }

    int power(int id) {
        return (5 + rank(id) * 2 + level(id)) * (2 + stars[id]) / 2;
    }

    int price(int id) {
        return 100 * (1 + stars[id]);
    }

    boolean evolve(int id) {
        if (xp[id] == 0 || stars[id] >= 3 || gems < price(id)) return false;
        gems -= price(id);
        stars[id]++;
        return true;
    }

    void reward(int zone, boolean boss) {
        gems += (boss ? 60 : 12) * (zone + 1);
        for (int id : team) xp[id] += boss ? 6 : 2;
        if (boss) unlocked = Math.max(unlocked, Math.min(2, zone + 1));
    }

    String save() {
        StringJoiner s = new StringJoiner(",");
        s.add("2").add("" + gems).add("" + unlocked).add("" + pity);
        s.add("" + xp.length);
        for (int i = 0; i < xp.length; i++) s.add("" + xp[i]).add("" + stars[i]);
        for (int id : team) s.add("" + id);
        return s.toString();
    }

    static Roster load(String data) {
        Roster r = new Roster();
        if (data == null) return r;
        String[] fields = data.split(",");
        if (!fields[0].equals("1") && !fields[0].equals("2"))
            throw new IllegalArgumentException("Unknown roster format");
        r.gems = Integer.parseInt(fields[1]);
        r.unlocked = Integer.parseInt(fields[2]);
        r.pity = Integer.parseInt(fields[3]);
        int i = 4;
        int count = fields[0].equals("1") ? ORIGINAL_COUNT : Integer.parseInt(fields[i++]);
        if (count < ORIGINAL_COUNT || count > r.xp.length) throw new IllegalArgumentException("Invalid roster size");
        for (int k = 0; k < count; k++) {
            r.xp[k] = Integer.parseInt(fields[i++]);
            r.stars[k] = Integer.parseInt(fields[i++]);
        }
        r.team.clear();
        while (i < fields.length) r.toggle(Integer.parseInt(fields[i++]));
        if (r.team.isEmpty()) throw new IllegalArgumentException("Empty team");
        return r;
    }
}
