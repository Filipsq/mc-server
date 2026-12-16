package pl.mchosting.server.legendy;

/** Arena coordinates relative to the centre. Boss coordinates are captured at windup. */
record Hazard(int zone, double x, double z, boolean enraged, int move, double bossX, double bossZ) {
    Hazard(int zone, double x, double z, boolean enraged, int move) {
        this(zone, x, z, enraged, move, 0, -4);
    }

    Hazard(int zone, double x, double z, boolean enraged) {
        this(zone, x, z, enraged, 0);
    }

    private static final String[] SECOND = {
        "Wir ostrza • odsuń się od króla",
        "Słoneczny dysk • opuść złoty pas",
        "Pęknięcie • omiń lodowy krzyż",
        "Przypływ • zejdź z fali",
        "Grzybnia • omijaj wyspy zarodników",
        "Kaldera • uciekaj od środka",
        "Ogon lisa • omiń łuk",
        "Odłamki • przesuń się w bok",
        "Smocze skrzydła • omiń poziome pasy",
        "Rozdarcie • unikaj obu szczelin"
    };
    private static final String[] THIRD = {
        "Grad głazów • omiń trzy punkty",
        "Piaski czasu • zejdź z przekątnych",
        "Lawina • omiń trzy pasy",
        "Kleszcze • opuść klin",
        "Trujące kręgi • omiń pierścienie",
        "Deszcz żaru • uważaj na iskry",
        "Iluzje • unikaj trzech kopii",
        "Rezonans • opuść kwadrat",
        "Grom • odejdź od znaku",
        "Zaćmienie • omiń cienie"
    };

    static final int SIGNATURE = 6;
    static final String[] FORMS = {
        "Król Żelaznych Kłów",
        "Serafin Słońca",
        "Skrzydła Zamieci",
        "Cesarz Głębin",
        "Rozkwit Zarazy",
        "Otwarty Rdzeń",
        "Dziewięć Płomieni",
        "Pryzmat Pustki",
        "Korona Piorunów",
        "Trzy Oblicza Nocy"
    };
    private static final String[] CALLS = {
        "Oblężenie • stań w środkowym pasie między murami",
        "Słoneczny krzyż • szukaj luk między ośmioma promieniami",
        "Biały szkwał • schroń się w oku zamieci",
        "Wir pływów • wejdź między pierścienie",
        "Wykwit • omijaj sześć trujących kapeluszy i środek",
        "Pęknięcie rdzenia • odsuń się od środka i szczelin",
        "Lisie ogniki • przejdź między falami ognia",
        "Klatka • wyjdź poza romb, omijaj osie",
        "Burzowy front • znajdź lukę między zygzakami",
        "Potrójny cień • uciekaj od trzech widm"
    };

    static int secondMove(int sequence) {
        return sequence % 4 == 0 ? SIGNATURE : sequence % 4 - 1;
    }

    static double orbitX(int i, int count) {
        return 6 * Math.cos(2 * Math.PI * i / count);
    }

    static double orbitZ(int i, int count) {
        return 6 * Math.sin(2 * Math.PI * i / count);
    }

    private boolean signature(double a, double b) {
        double r = Math.hypot(a, b);
        return switch (zone) {
            case 0 -> Math.abs(a) > 3 && Math.abs(a) < 12;
            case 1 -> Math.min(Math.abs(a), Math.abs(b)) < 1.1 || Math.abs(Math.abs(a) - Math.abs(b)) < 1.55;
            case 2 -> r > 4.5;
            case 3 -> r < 3 || r > 6 && r < 9;
            case 4, 9 -> {
                int count = zone == 4 ? 6 : 3;
                boolean danger = zone == 4 && r < 2.5;
                for (int i = 0; i < count; i++)
                    danger |= Math.hypot(a - orbitX(i, count), b - orbitZ(i, count)) < (zone == 4 ? 2.45 : 4.6);
                yield danger;
            }
            case 5 -> r < 5 || Math.abs(Math.abs(a) - Math.abs(b)) < 1.8;
            case 6 -> Math.cos((a + 2 * Math.sin(b * .7)) * 1.15) > .05;
            case 7 -> Math.abs(a) + Math.abs(b) < 8 || Math.min(Math.abs(a), Math.abs(b)) < 1.4;
            case 8 -> Math.abs(Math.IEEEremainder(b - 2 * Math.abs(Math.IEEEremainder(a, 5)), 6)) < 1.55;
            default -> throw new IllegalArgumentException();
        };
    }

    static int attack(int wave, int sequence) {
        return switch (wave) {
            case 3 -> 3;
            case 6 -> 4;
            case 9 -> 5;
            case Battle.FINAL -> sequence % 3;
            default -> throw new IllegalArgumentException("No special attack on wave " + wave);
        };
    }

    boolean hits(double px, double pz) {
        if (move == SIGNATURE) return signature(px, pz);
        double dx = px - x, dz = pz - z;
        double r = Math.hypot(dx, dz);
        double width = enraged ? 1.8 : 1.35;
        if (move == 3) return r <= 3;
        if (move == 4) return Math.abs(dx - dz) < 2.2;
        if (move == 5) return Math.abs(dx) < 1.5 || Math.abs(dz) < 1.5;
        if (move == 1)
            return switch (zone) {
                case 0 -> Math.hypot(px - bossX, pz - bossZ) < (enraged ? 7 : 5);
                case 1 -> Math.abs(Math.hypot(px, pz) - Math.hypot(x, z)) < width;
                case 2 -> Math.abs(dx) < width || Math.abs(dz) < width;
                case 3 -> Math.abs(dz - 1.6 * Math.sin(dx * .6)) < width;
                case 4 -> Math.cos(dx) + Math.cos(dz) > (enraged ? .25 : .6);
                case 5 -> Math.hypot(px, pz) < (enraged ? 6.5 : 5);
                case 6 -> Math.abs(dz - .14 * dx * dx) < width;
                case 7 -> Math.abs(dx) < width || Math.abs(dx + 5) < 1 || Math.abs(dx - 5) < 1;
                case 8 -> Math.cos(dz * 1.1) > (enraged ? 0 : .25);
                default -> Math.abs(dx) < width || Math.abs(px + x) < width;
            };
        if (move == 2)
            return switch (zone) {
                case 0 -> r < 2.4 || Math.hypot(dx - 5, dz + 2) < 2 || Math.hypot(dx + 5, dz + 2) < 2;
                case 1 -> Math.abs(dx + dz) < width || Math.abs(dx - dz) < width;
                case 2 -> Math.cos((dx + dz * .4) * .95) > .1;
                case 3 -> Math.abs(Math.abs(dx) - Math.abs(dz) * .55) < width;
                case 4 -> r < 2 || Math.abs(r - 6) < width;
                case 5 -> Math.cos(dx * 1.5) * Math.cos(dz * 1.5) > .15;
                case 6 -> r < 2 || Math.hypot(px - z, pz + x) < 2.5 || Math.hypot(px + z, pz - x) < 2.5;
                case 7 -> Math.abs(Math.max(Math.abs(dx), Math.abs(dz)) - 4) < width || r < 1.6;
                case 8 -> r < 3.2 || Math.abs(dx + .35 * dz) < 1;
                default -> r < 2.6 || Math.hypot(px + x, pz + z) < 2.6 || Math.hypot(px, pz) < 3;
            };
        return switch (zone) {
            case 0 -> {
                double angle = Math.atan2(x - bossX, z - bossZ);
                double side = (px - bossX) * Math.cos(angle) - (pz - bossZ) * Math.sin(angle);
                double along = (px - bossX) * Math.sin(angle) + (pz - bossZ) * Math.cos(angle);
                yield along >= -1 && Math.abs(side) <= (enraged ? 2.8 : 2);
            }
            case 1 -> Math.abs(dx) < 1.45 || Math.abs(dz) < 1.45 || enraged && Math.abs(dx - dz) < 1.5;
            case 3 -> Math.abs(Math.abs(dx) - 2.5) < (enraged ? 1.9 : 1.35) || Math.abs(dz) < 1;
            case 4 -> Math.hypot(dx, dz) < 2.5 || Math.hypot(px + x, pz + z) < (enraged ? 4 : 2.5);
            case 5 -> Math.abs(dx - dz) < 2 || Math.abs(dx + dz) < 2 || enraged && Math.abs(dx) < 1;
            case 6 -> Math.cos(dx * 1.1) > (enraged ? -.25 : .2);
            case 7 ->
                Math.abs(Math.abs(dx) + Math.abs(dz) - 5) < 2 || Math.abs(dx) + Math.abs(dz) < (enraged ? 2.8 : 1.5);
            case 8 -> Math.abs(dz - 2 * Math.sin(dx * .8)) < (enraged ? 3 : 2);
            case 9 -> Math.cos(dx * .8) * Math.cos(dz * .8) > (enraged ? -.1 : .15);
            default -> {
                double radius = Math.hypot(dx, dz);
                yield radius <= 3 || enraged && radius >= 5 && radius <= 7;
            }
        };
    }

    String cue() {
        if (move == SIGNATURE) return CALLS[zone];
        if (move == 1) return SECOND[zone];
        if (move == 2) return THIRD[zone];
        if (move == 3) return "Skok strażnika • wyjdź z koła!";
        if (move == 4) return "Cięcie egzekutora • zejdź z przekątnej!";
        if (move == 5) return "Pieczęć czempiona • opuść krzyż!";
        return switch (zone) {
            case 0 -> "Topór • uskocz w bok!";
            case 1 -> "Lanca słońca • zejdź z linii!";
            case 3 -> "Szczypce • omiń pasy na piasku!";
            case 4 -> "Zarodniki • uciekaj z obu chmur!";
            case 5 -> "Pięści wulkanu • uważaj na przekątne!";
            case 6 -> "Bambusowe ostrza • stań między pasami!";
            case 7 -> "Geoda • omiń diament i jego rdzeń!";
            case 8 -> "Piorun • zejdź z falującej linii!";
            case 9 -> "Krok cienia • szukaj pustego pola!";
            default -> enraged ? "Mróz • unikaj obu stref!" : "Lodowy oddech • wyjdź z kręgu!";
        };
    }
}
