package pl.mchosting.server.legendy;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.StringJoiner;
import java.util.random.RandomGenerator;

final class Roster {
    static final String[] ORIGINAL = {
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
        "Bóg Czasu"
    };
    static final String[] RANKS = {
        "Zwykły", "Niepospolity", "Rzadki", "Epicki", "Legendarny", "Mityczny", "Sekretny", "Ultimate"
    };
    static final String[] COLORS = {"white", "green", "aqua", "light_purple", "gold", "red", "#ff67c9", "#a98bff"};
    static final String[] BASE = {
        "Bastion • cios i 20 osłony",
        "Kwitnienie • +7 ❤ co sekundę przez 5 s",
        "Lodowa pieczęć • zamrożenie na 3 s",
        "Żar • podpalenie na 5 s",
        "Celownik • trzy podwójne trafienia",
        "Zasadzka • zatrzymanie i podwójny cios",
        "Źródło • +24 ❤ i osłona",
        "Piaskowy wir • cios i 13 osłony",
        "Lustro • odbicie następnego ataku",
        "Piorun • przerywa atak bossa",
        "Odrodzenie • jeden ratunek na wyprawę",
        "Rozkaz • skraca odnowienia o 3 s",
        "Konstelacja • cztery podwójne trafienia",
        "Otchłań • mocniejszy cios poniżej ⅓ ❤",
        "Zastój • +13 ❤ i 4 s zamrożenia"
    };
    static final int GROUP = 15;
    /** The first {@link Ultimate} companion: those before it come in groups of fifteen from the hatchery's eggs. */
    static final int ULTIMATE = 165;

    static final String[] NAMES = java.util.Arrays.copyOf(ORIGINAL, ULTIMATE + Ultimate.COUNT);
    static final String[] SKILLS = java.util.Arrays.copyOf(BASE, NAMES.length);
    static final String[] BONUS = {
        "Pąk • +7 ❤",
        "Piasek • +8 osłony",
        "Szron • +1 s zatrzymania",
        "Przypływ • +1 znak",
        "Zarodniki • +2 s regeneracji",
        "Magma • 2× moc w obrażeniach",
        "Bambus • +4 ❤ i +4 osłony",
        "Geoda • następny cios odbija moc",
        "Burza • 1 s szybsze odnowienie",
        "Pustka • dodatkowy cios przy niskim ❤ celu"
    };

    static {
        String[] classes = {
            "Wilczek",
            "Pszczoła",
            "Aksolotl",
            "Śluz",
            "Sowa",
            "Lis",
            "Żółw",
            "Pająk",
            "Nietoperz",
            "Golem",
            "Ronin",
            "Zaklinaczka",
            "Mnich",
            "Łowczyni",
            "Mistrz"
        };
        String[] titles = {
            "Dzikiej Kniei",
            "Słonecznych Wydm",
            "Wiecznej Zimy",
            "Głębin",
            "Grzybowych Wysp",
            "Bazaltu",
            "Jadeitu",
            "Geody",
            "Piorunów",
            "Kresu"
        };
        for (int id = GROUP; id < ULTIMATE; id++) {
            int region = id / GROUP - 1;
            NAMES[id] = classes[id % GROUP] + " " + titles[region];
            SKILLS[id] = BASE[id % GROUP] + " • " + BONUS[region];
        }
        for (Ultimate ultimate : Ultimate.values()) {
            NAMES[ultimate.id()] = ultimate.label;
            SKILLS[ultimate.id()] = ultimate.skill + " • " + ultimate.effect;
        }
    }

    /** The skill of a companion for a description: a line "name: effect" for its own and for its region's bonus. */
    static List<String> skills(int id) {
        String[] parts = SKILLS[id].split(" • ");
        List<String> lines = new ArrayList<>();
        for (int i = 0; i + 1 < parts.length; i += 2)
            lines.add(LegendStyle.TEXT + parts[i] + ": " + LegendStyle.MUTED + parts[i + 1]);
        return lines;
    }

    static final String[] FORMS = {"Normal", "Shiny", "Rainbow", "Awakened", "Divine", "Eclipse"};
    static final int MAX_STARS = FORMS.length - 1;

    /** The upgrade level as players see it: an up arrow and 1 for a fresh companion up to 6. */
    static String upgrade(int stars) {
        return "▲" + (stars + 1);
    }

    static final int COST = 50;
    private static final int[] LIMITS = {50000, 80000, 94000, 99000, 99900, 99999, 100000};
    private static final int[] FIRST = {0, 3, 6, 9, 11, 13, 14, 15};
    final List<Integer> team = new ArrayList<>(List.of(0));
    final int[] xp = new int[NAMES.length];
    final int[] copies = new int[NAMES.length];
    final int[] stars = new int[NAMES.length];
    final int[] mastery = new int[8], path = new int[8];
    int gems = 150, unlocked = 0;
    /**
     * Opens of each egg since it last gave its guaranteed companion (Fiq 2026-12-21: the guarantee is per egg, not
     * shared between eggs).
     */
    final int[] pity = new int[Atlas.EGGS];

    /** The eggs whose prize for all their companions the player already got. */
    final boolean[] prized = new boolean[Atlas.EGGS];

    /** The rainbow egg ({@link UltimateEgg}): its shells, its eggs since the last ultimate one, eggs left with luck. */
    int shells, rainbow, clover;

    /**
     * The prize of a rainbow egg that is still opening: it is the player's already, and saved, but nothing beside the egg
     * may give it away before the show is over. Empty when no egg opens.
     */
    List<UltimateEgg.Drop> secret = List.of();

    Roster() {
        xp[0] = 1;
    }

    static int rank(int id) {
        if (id >= ULTIMATE) return RANKS.length - 1;
        id %= GROUP;
        int r = 0;
        while (id >= FIRST[r + 1]) r++;
        return r;
    }

    static int rarity(int roll) {
        int r = 0;
        while (roll >= LIMITS[r]) r++;
        return r;
    }

    int summon(RandomGenerator rng) {
        return hatch(0, rng);
    }

    int hatch(int egg, RandomGenerator rng) {
        return hatch(egg, rng, new Satchel());
    }

    /** Opens an egg, with one of the free ones of the satchel first, and with the luck in it. */
    int hatch(int egg, RandomGenerator rng, Satchel satchel) {
        if (egg < 0 || egg >= Atlas.EGGS || egg > unlocked) return -1;
        if (!satchel.freeEgg()) {
            if (gems < Atlas.cost(egg)) return -1;
            gems -= Atlas.cost(egg);
        }
        // The guarantee gives the next rarer companion of this egg that the player still misses, from the common end
        // up (Fiq 2026-12-21: "nie najrzadszej, tylko rzadszej, po kolei"); with all of them owned, the rarest.
        int goal = target(egg);
        boolean sure = ++pity[egg] >= HatcheryInfo.PITY;
        int index = sure ? goal : Atlas.pick(egg, rng.nextInt(Atlas.ROLLS), satchel.eggs());
        // An egg that is sure anyway takes nothing from the potion of luck.
        if (!sure) satchel.hatched();
        if (sure || index == goal) pity[egg] = 0;
        int id = Atlas.pool(egg)[index];
        receive(id);
        return id;
    }

    /** Which result (1..6 in the egg's pool) the guarantee of {@code egg} gives now. */
    int target(int egg) {
        int[] pool = Atlas.pool(egg);
        for (int i = 1; i < pool.length; i++) if (xp[pool[i]] == 0) return i;
        return pool.length - 1;
    }

    /** How many companions of {@code egg} the player has. */
    int found(int egg) {
        int owned = 0;
        for (int id : Atlas.pool(egg)) if (owns(id)) owned++;
        return owned;
    }

    /** Gives the prizes of all eggs whose companions the player has together now, and returns those eggs. */
    List<Integer> collect() {
        List<Integer> eggs = new ArrayList<>();
        for (int egg = 0; egg < Atlas.EGGS; egg++) {
            if (prized[egg] || found(egg) < Atlas.RESULTS) continue;
            prized[egg] = true;
            gems += Atlas.prize(egg);
            eggs.add(egg);
        }
        return eggs;
    }

    /** A companion comes to the player: a new one, or one more copy of it. */
    void receive(int id) {
        if (xp[id] > 0) copies[id]++;
        else {
            discover(id);
            if (team.size() < TEAM_MAX) team.add(id);
        }
    }

    /** Adds a companion the player does not have yet. An ultimate one is already grown when it hatches. */
    void discover(int id) {
        boolean ultimate = Ultimate.of(id) != null;
        xp[id] = ultimate ? Ultimate.XP : 1;
        if (ultimate) stars[id] = Ultimate.STARS;
    }

    boolean merge(int id) {
        if (copies[id] < 2 || stars[id] >= MAX_STARS) return false;
        copies[id] -= 2;
        stars[id]++;
        return true;
    }

    /** An ultimate companion changes hands only for another ultimate one. */
    static boolean fair(int mine, int theirs) {
        return (Ultimate.of(mine) != null) == (Ultimate.of(theirs) != null);
    }

    /** Whether two companions can change hands for each other (-1: none is offered yet). */
    static boolean tradable(int mine, int theirs) {
        return mine >= 0 && theirs >= 0 && mine != theirs && fair(mine, theirs);
    }

    boolean trade(int mine, Roster other, int theirs) {
        if (other == this || !tradable(mine, theirs) || copies[mine] < 1 || other.copies[theirs] < 1) return false;
        copies[mine]--;
        other.copies[theirs]--;
        receive(theirs);
        other.receive(mine);
        return true;
    }

    /** Why a team change did or did not happen; the menu explains each one to the player. */
    enum TeamChange {
        DONE,
        NOT_OWNED,
        IN_TEAM,
        NOT_IN_TEAM,
        FULL,
        LAST
    }

    /**
     * Companions in a fight at once: three since 2026-12-23 ("żeby nie było tak, że na ekranie nie widać nic"), four
     * before. Each of the three does what four thirds of one did then ({@link #basePower}, {@link Battle#prepareCast}),
     * so the team is as strong as it was.
     */
    static final int TEAM_MAX = 3;

    /** Companions that a save from the time of bigger teams had there and that went back to the collection. */
    final List<Integer> benched = new ArrayList<>();

    /** The team as the lobby may show it now: without a companion whose egg is still opening. */
    List<Integer> shownTeam() {
        if (secret.isEmpty()) return team;
        return team.stream()
                .filter(id -> secret.stream().noneMatch(drop -> drop.fresh() && drop.hero() == id))
                .toList();
    }

    /** The crystals as the lobby may tell them now. */
    int shownGems() {
        long hidden = secret.stream()
                .filter(drop -> drop.prize() == UltimateEgg.Prize.GEMS)
                .count();
        return (int) Math.max(0, gems - hidden * UltimateEgg.GEMS);
    }

    boolean owns(int id) {
        return id >= 0 && id < xp.length && xp[id] > 0;
    }

    /** Puts an owned hero at the end of the team (its hotbar slot is the next free one). */
    TeamChange equip(int id) {
        if (!owns(id)) return TeamChange.NOT_OWNED;
        if (team.contains(id)) return TeamChange.IN_TEAM;
        if (team.size() >= TEAM_MAX) return TeamChange.FULL;
        team.add(id);
        return TeamChange.DONE;
    }

    /** Takes a hero off the team; the last one always stays. */
    TeamChange unequip(int id) {
        if (!team.contains(id)) return TeamChange.NOT_IN_TEAM;
        if (team.size() <= 1) return TeamChange.LAST;
        team.remove(Integer.valueOf(id));
        return TeamChange.DONE;
    }

    /** Puts {@code in} on the team in place of {@code out}, on the same slot (and hotbar key). */
    TeamChange replace(int out, int in) {
        if (!owns(in)) return TeamChange.NOT_OWNED;
        int index = team.indexOf(out);
        if (index < 0) return TeamChange.NOT_IN_TEAM;
        if (team.contains(in)) return TeamChange.IN_TEAM;
        team.set(index, in);
        return TeamChange.DONE;
    }

    /** Sets the whole team at once (the recommended team): 1..{@link #TEAM_MAX} distinct owned companions, else nothing changes. */
    boolean assign(List<Integer> next) {
        if (next.isEmpty() || next.size() > TEAM_MAX || next.stream().distinct().count() != next.size()) return false;
        for (int id : next) if (!owns(id)) return false;
        team.clear();
        team.addAll(next);
        return true;
    }

    /** A team that is too big keeps the companions that are the strongest together, in the order they stood in. */
    private void shrink() {
        while (team.size() > TEAM_MAX) {
            int out = -1, best = -1;
            for (int id : team) {
                int left = strength(SynergyView.after(team, -1, id));
                if (left >= best) {
                    best = left;
                    out = id;
                }
            }
            team.remove(Integer.valueOf(out));
            benched.add(out);
        }
    }

    private List<TeamPlanner.Candidate> candidates(List<Integer> ids) {
        return ids.stream()
                .map(id -> new TeamPlanner.Candidate(id, power(id), EnumSet.copyOf(Affinity.all(id))))
                .toList();
    }

    /** How strong these companions are as a team: their power and what their bonuses are worth. */
    int strength(List<Integer> ids) {
        return TeamPlanner.strength(candidates(ids));
    }

    /** What a bonus adds to the strength of these companions, 0 when they do not have it. */
    int worth(List<Integer> ids, SynergyView.Bond bond) {
        return TeamPlanner.worth(candidates(ids), bond);
    }

    /** How much stronger the team gets with {@code in} in place of {@code out} (-1: on a free place). */
    int gain(int in, int out) {
        return strength(SynergyView.after(team, in, out)) - strength(team);
    }

    /**
     * The strongest team of the companions the player has, with a bonus it has to have or null. It is the team of now
     * when nobody else makes that stronger, and empty when nobody has the bonus.
     */
    List<Integer> best(SynergyView.Bond with) {
        return TeamPlanner.best(candidates(CompanionBook.owned(this, null)), team, with);
    }

    boolean toggle(int id) {
        if (xp[id] == 0) return false;
        if (team.contains(id)) return team.size() > 1 && team.remove(Integer.valueOf(id));
        return team.size() < TEAM_MAX && team.add(id);
    }

    int level(int id) {
        return Math.min(50, 1 + xp[id] / 10);
    }

    /** Power without upgrades: four thirds of what rank and level give, as three companions fight for four. */
    int basePower(int id) {
        return Math.round(growth(id) * 4 / 3f);
    }

    int power(int id) {
        return power(id, stars[id]);
    }

    /** Its power after the next upgrade. */
    int upgraded(int id) {
        return power(id, stars[id] + 1);
    }

    private int power(int id, int upgrades) {
        return Math.round(growth(id) * (2 + upgrades) * 2 / 3f);
    }

    private int growth(int id) {
        return 5 + (Ultimate.of(id) != null ? Ultimate.BONUS : rank(id) * 2) + level(id);
    }

    /**
     * Crystal price of the next evolution (Fiq 2026-12-20: "mega drogie"): the way for a player who saved up instead of
     * hatching copies. Two copies merged ({@link #merge}) stay the usual, free way. Rarer companions cost more.
     */
    int price(int id) {
        return EVOLVE_PRICE[rank(id)] * (1 + stars[id]);
    }

    /** Crystals of the first evolution per rank (Zwykły .. Ultimate); each further star adds the same again. */
    static final int[] EVOLVE_PRICE = {300, 500, 800, 1300, 2000, 3000, 4500, 6000};

    boolean evolve(int id) {
        if (xp[id] == 0 || stars[id] >= MAX_STARS || gems < price(id)) return false;
        gems -= price(id);
        stars[id]++;
        return true;
    }

    static int prize(int zone, boolean boss) {
        return (boss ? (zone % 5 == 3 ? 90 : 60) : 12) * (zone + 1);
    }

    void reward(int zone, boolean boss) {
        reward(zone, boss, false);
    }

    void reward(int zone, boolean boss, boolean mini) {
        gems += prize(zone, boss) + (mini ? 12 * (zone + 1) : 0);
        for (int id : team) xp[id] += boss ? 6 : mini ? 4 : 2;
        if (boss) unlocked = Math.max(unlocked, Math.min(49, zone + 1));
    }

    String save() {
        StringJoiner s = new StringJoiner(",");
        // Format 7: field 3 unused, the number of companions before them, so new ones need no new format, the counters
        // of the fifty eggs after the weapon mastery, the prizes of the eggs as 0 and 1, and the rainbow egg.
        s.add("7").add("" + gems).add("" + unlocked).add("0").add("" + xp.length);
        for (int i = 0; i < xp.length; i++) s.add("" + xp[i]).add("" + stars[i]).add("" + copies[i]);
        for (int k = 0; k < 8; k++) s.add("" + mastery[k]).add("" + path[k]);
        for (int count : pity) s.add("" + count);
        for (boolean got : prized) s.add(got ? "1" : "0");
        s.add("" + shells).add("" + rainbow).add("" + clover);
        for (int id : team) s.add("" + id);
        return s.toString();
    }

    static Roster load(String data) {
        Roster r = new Roster();
        if (data == null) return r;
        String[] fields = data.split(",");
        boolean legacy = fields[0].equals("1");
        boolean paired = fields[0].equals("7");
        boolean counted = paired || fields[0].equals("6");
        boolean eggs = counted || fields[0].equals("5");
        boolean armed = eggs || fields[0].equals("4");
        boolean current = armed || fields[0].equals("3");
        if (!legacy && !current && !fields[0].equals("2")) throw new IllegalArgumentException("Unknown roster format");
        r.gems = Integer.parseInt(fields[1]);
        r.unlocked = Integer.parseInt(fields[2]);
        // Before format 5 one counter was shared by all eggs: every egg keeps it, so nobody loses progress.
        java.util.Arrays.fill(r.pity, Math.min(Integer.parseInt(fields[3]), HatcheryInfo.PITY - 1));
        int i = 4;
        // The deployed v2 format prefixes its companion pairs with their count.
        boolean deployed = fields[0].equals("2") && fields[4].equals("21") && fields.length >= 48;
        int count = deployed || counted ? Integer.parseInt(fields[i++]) : current ? ULTIMATE : GROUP;
        for (int k = 0; k < count; k++) {
            r.xp[k] = Integer.parseInt(fields[i++]);
            r.stars[k] = Integer.parseInt(fields[i++]);
            if (!legacy && !deployed) r.copies[k] = Integer.parseInt(fields[i++]);
        }
        if (armed)
            for (int k = 0; k < 8; k++) {
                r.mastery[k] = Integer.parseInt(fields[i++]);
                r.path[k] = Integer.parseInt(fields[i++]);
            }
        if (paired) {
            for (int k = 0; k < r.pity.length; k++) r.pity[k] = Integer.parseInt(fields[i++]);
            for (int k = 0; k < r.prized.length; k++) r.prized[k] = fields[i++].equals("1");
        } else if (eggs)
            // Formats 5 and 6 had two eggs for every dungeon: the one of today keeps the counter that was further.
            for (int k = 0; k < r.pity.length; k++)
                r.pity[k] = Math.max(Integer.parseInt(fields[i++]), Integer.parseInt(fields[i++]));
        if (counted) {
            r.shells = Integer.parseInt(fields[i++]);
            r.rainbow = Integer.parseInt(fields[i++]);
            r.clover = Integer.parseInt(fields[i++]);
        }
        r.team.clear();
        while (i < fields.length) {
            int id = Integer.parseInt(fields[i++]);
            if (r.owns(id) && !r.team.contains(id)) r.team.add(id);
        }
        r.shrink();
        if (r.team.isEmpty()) throw new IllegalArgumentException("Empty team");
        return r;
    }
}
