package pl.mchosting.server.las;

import java.util.*;

final class Camp {
    static final int DAY = 45, NIGHT = 30;
    int round = 1, seconds = DAY, fire = 60, wood, food, level;
    boolean night;
    final boolean[] fences = new boolean[3];
    private final Set<String> caches = new HashSet<>();

    enum Role {
        WOODCUTTER("Drwal"),
        BUILDER("Budowniczy"),
        KEEPER("Strażnik"),
        HERBALIST("Zielarz"),
        RANGER("Leśniczy");
        final String label;

        Role(String label) {
            this.label = label;
        }
    }

    boolean loot(String cache, boolean underground) {
        if (night || !caches.add(cache)) return false;
        if (underground) food += 4;
        else wood += 2;
        return true;
    }

    boolean build(int lane, Role role) {
        int cost = role == Role.BUILDER ? 1 : 2;
        if (night || fences[lane] || wood < cost) return false;
        wood -= cost;
        fences[lane] = true;
        return true;
    }

    final List<Spirit> spirits = new ArrayList<>();
    private final Set<Long> gathered = new HashSet<>();
    private final Random random = new Random();

    static final class Spirit {
        final int lane;
        final boolean boss;
        int distance = 18, health;

        Spirit(int lane, int health) {
            this.lane = lane;
            this.health = health;
            boss = health > 1;
        }
    }

    boolean claim(long position) {
        return !night && gathered.add(position);
    }

    enum Event {
        CALM("Spokojna noc"),
        BLOOD("Krwawy Księżyc • podwójna fala"),
        STORM("Burza • żar gaśnie szybciej"),
        ECLIPSE("Zaćmienie • ciemność"),
        FROST("Zamieć • ogrzej się przy ogniu"),
        PHANTOMS("Noc duchów • widma znikają");

        final String title;

        Event(String title) {
            this.title = title;
        }
    }

    Event event() {
        if (round % 3 != 0) return Event.CALM;
        return Event.values()[1 + (round / 3 - 1) % 5];
    }

    boolean tend(boolean upgrade) {
        if (upgrade) {
            if (level >= 3 || wood < 4) return false;
            wood -= 4;
            level++;
        } else {
            if (wood == 0 || fire >= 100) return false;
            wood--;
            fire = Math.min(100, fire + 15);
        }
        return true;
    }

    boolean repel(int lane, Role role) {
        Spirit nearest = spirits.stream()
                .filter(s -> s.lane == lane)
                .min(Comparator.comparingInt(s -> s.distance))
                .orElse(null);
        if (nearest == null) return false;
        nearest.health -= role == Role.KEEPER ? 2 : 1;
        if (nearest.health <= 0) spirits.remove(nearest);
        return true;
    }

    enum Result {
        PLAY,
        DUSK,
        DAWN,
        LOST,
        WON
    }

    Result tick(int players) {
        if (night) {
            int elapsed = NIGHT - seconds;
            if (elapsed < 21 && elapsed % Math.max(2, 5 - round / 25) == 0) {
                int lane = random.nextInt(3);
                int count = (players + 1) / 2;
                if (event() == Event.BLOOD) count *= 2;
                for (int i = 0; i < count; i++) {
                    boolean boss = elapsed == 0 && i == 0 && (round % 10 == 0 || round == 99);
                    spirits.add(new Spirit((lane + i) % 3, boss ? 5 : 1));
                }
            }
            fire -= event() == Event.STORM && elapsed % 3 == 0 ? 2 : 1;
            for (Spirit s : spirits) {
                s.distance -= 2;
                if (s.distance == 6 && fences[s.lane]) {
                    fences[s.lane] = false;
                    if (--s.health == 0) s.distance = 0;
                }
                if (s.distance <= 0) fire -= (12 - level * 2) * s.health;
            }
            spirits.removeIf(s -> s.distance <= 0);
            if (fire <= 0) return Result.LOST;
        }
        if (--seconds > 0) return Result.PLAY;
        if (!night) {
            night = true;
            seconds = NIGHT;
            fire = Math.min(100, fire + food * 5);
            food = 0;
            return Result.DUSK;
        }
        if (round == 99) return Result.WON;
        night = false;
        round++;
        seconds = DAY;
        gathered.clear();
        caches.clear();
        return Result.DAWN;
    }
}
