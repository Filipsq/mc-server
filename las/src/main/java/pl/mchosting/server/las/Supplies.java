package pl.mchosting.server.las;

final class Supplies {
    int satiety = 100;
    int capacity = 6;
    int logs, mushrooms;
    boolean pockets, fast;

    int space() {
        return capacity + (pockets ? 6 : 0);
    }

    private int elapsed;

    int load() {
        return logs + mushrooms;
    }

    boolean gather(Camp camp, long position, boolean mushroom, Camp.Role role) {
        int amount;
        if (mushroom) amount = role == Camp.Role.HERBALIST ? 2 : 1;
        else {
            amount = switch (role) {
                case RANGER -> 3;
                case WOODCUTTER -> 2;
                default -> 1;
            };
            if (fast) amount++;
        }
        if (load() + amount > space() || !camp.claim(position)) return false;
        if (mushroom) mushrooms += amount;
        else logs += amount;
        return true;
    }

    void unload(Camp camp) {
        camp.wood += logs;
        camp.food += mushrooms;
        logs = mushrooms = 0;
    }

    String sew(Camp camp) {
        if (capacity >= 18) return "Plecak ma już 18 miejsc.";
        if (camp.wood < 3) return "Powiększenie plecaka kosztuje 3 drewna.";
        camp.wood -= 3;
        capacity += 6;
        return "Plecak powiększony do " + capacity + " miejsc.";
    }

    String cook(Camp camp) {
        if (satiety == 100) return "Jesteś najedzony.";
        if (camp.food == 0) return "Przynieś czerwony grzyb.";
        camp.food--;
        satiety = Math.min(100, satiety + 45);
        return "Zupa grzybowa • sytość " + satiety + "%";
    }

    void tick(Camp camp, boolean cold) {
        elapsed++;
        if (elapsed % 5 == 0) {
            satiety = Math.max(0, satiety - (cold ? 5 : 2));
            if (satiety == 0) camp.fire--;
        }
    }
}
