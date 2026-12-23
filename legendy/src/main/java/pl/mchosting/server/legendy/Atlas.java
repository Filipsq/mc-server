package pl.mchosting.server.legendy;

final class Atlas {
    static final String[] REGIONS = {
        "Zielona Dolina",
        "Złote Wydmy",
        "Kraina Lodu",
        "Koralowa Rafa",
        "Grzybowy Las",
        "Kuźnia Magmy",
        "Bambusowy Gaj",
        "Kryształowe Groty",
        "Wyspy Burz",
        "Astralne Ruiny"
    };
    static final String[] RULES = {
        "Pierwsze trafienie bronią w każdej fali zadaje podwójne obrażenia.",
        "Co trzecie trafienie bronią leczy drużynę o 4 ❤.",
        "Trafienie po zmianie broni daje 50% premii.",
        "Zwycięstwo daje 50% więcej kryształów za bossa.",
        "Boss wchodzi w drugą fazę przy 70% zdrowia."
    };
    static final String[] ROOMS = {"Brama", "Krypta", "Labirynt", "Skarbiec", "Cytadela"};
    static final String[] SIGILS = {
        "Rosy", "Echa", "Blasku", "Mgły", "Iskier", "Tajemnic", "Pełni", "Run", "Świtu", "Zaćmienia"
    };

    static String dungeon(int level) {
        return (level + 1) + " • " + ROOMS[level % 5] + " • " + REGIONS[level / 5];
    }

    static String egg(int id) {
        return (id + 1) + " • Jajo " + SIGILS[id % 10] + " • " + REGIONS[id / 10];
    }

    static int cost(int id) {
        return 50 + id * 3;
    }

    static int[] pool(int id) {
        int local = id % 10;
        int offset = (id / 10 + 1) * Roster.GROUP;
        int[] slots = {local % 3, 3 + local / 3 % 3, 6 + (local * 2 + local / 3) % 3, 9 + local % 2, 11 + local % 4};
        // The last four eggs mix a classic companion into one slot.
        int classic = local < 6 ? -1 : (local == 9 ? 4 : local - 6);
        for (int i = 0; i < slots.length; i++) {
            if (i != classic) slots[i] += offset;
            else
                slots[i] = switch (i) {
                    case 0 -> id / 10 % 3;
                    case 1 -> 3 + id / 10 % 3;
                    case 2 -> 6 + id / 10 % 3;
                    default -> 11 + id / 10 % 4;
                };
        }
        if (local == 5) slots[3] = 9 + id / 10 % 2;
        return slots;
    }

    static int[] weights(int id) {
        int rare = 10000 + id * 30, epic = 3000 + id * 20;
        int top = switch (pool(id)[4] % Roster.GROUP) {
            case 14 -> 1;
            case 13 -> 100;
            default -> 900;
        };
        return new int[] {70000 - rare - epic - top, 30000, rare, epic, top};
    }

    /** Rolls of an egg: a hundred for each of {@link #weights}, so that luck also counts for the rarest result. */
    static final int ROLLS = 100 * 100_000;

    /**
     * How many of the {@link #ROLLS} give each result. {@code luck} is added to the chances of the two rarest ones (.5 is
     * half as much again) and taken from the commonest.
     */
    static int[] odds(int id, double luck) {
        int[] odds = weights(id);
        for (int i = 0; i < odds.length; i++) odds[i] *= ROLLS / 100_000;
        for (int i = 3; i < odds.length; i++) {
            int more = (int) Math.round(odds[i] * luck);
            odds[i] += more;
            odds[0] -= more;
        }
        return odds;
    }

    static int pick(int egg, int roll, double luck) {
        int[] odds = odds(egg, luck);
        for (int i = 0; i < 4; i++) if ((roll -= odds[i]) < 0) return i;
        return 4;
    }

    private Atlas() {}
}
