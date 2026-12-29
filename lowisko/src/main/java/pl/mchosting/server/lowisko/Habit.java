package pl.mchosting.server.lowisko;

/**
 * What only one {@link Animal} does, every now and then and for a moment: the raccoon washes its coin, the puppy cannot keep its tail
 * still, the capybara dozes off. Only numbers, like {@link Poise}, which adds them to how every animal holds itself.
 */
enum Habit {
    /** Licks its paw. */
    KOTEK(60, 270, 470) {
        @Override
        Move at(int age) {
            return new Move(0, 0, 24, -24 + 7 * wave(age, 12), 8, 4, 10 * wave(age, 40));
        }
    },
    /** Dances: it bobs and leans its head from side to side. */
    PAPUGA(64, 250, 430) {
        @Override
        Move at(int age) {
            return new Move(0.05 * Math.abs(wave(age, 32)), 9 * wave(age, 32), 0, 4, 24 * wave(age, 32), 0, 0);
        }
    },
    /** Rocks on its belly with its nose in the air. */
    FOKA(60, 290, 500) {
        @Override
        Move at(int age) {
            return new Move(0, 9 * wave(age, 30), 0, 24, 0, 0, 16 * wave(age, 20));
        }
    },
    /** Listens with its head to one side. */
    LISEK(50, 230, 430) {
        @Override
        Move at(int age) {
            return new Move(0, 0, 12, 4, 26, 0, 14 * wave(age, 24));
        }
    },
    /** Pecks at the planks. */
    KRUK(48, 230, 430) {
        @Override
        Move at(int age) {
            double down = Math.max(0, wave(age, 16));
            return new Move(0, 0, 0, -8 - 18 * down, 0, 7 * down, 4 * wave(age, 16));
        }
    },
    /** Leans back and rolls its shell between its paws. */
    WYDRA(80, 250, 430) {
        @Override
        Move at(int age) {
            return new Move(0, 5 * wave(age, 20), 0, -14, 6 * wave(age, 40), -13, 12 * wave(age, 40));
        }
    },
    /** Dozes off, and its head sinks. */
    KAPIBARA(200, 360, 720) {
        @Override
        Move at(int age) {
            return new Move(0, 0, 0, -13 + 1.5 * wave(age, 80), 5, 0, 0);
        }
    },
    /** Yawns and sways. */
    MIS(76, 290, 540) {
        @Override
        Move at(int age) {
            return new Move(0, 7 * wave(age, 50), 0, 24, 8 * wave(age, 50), -4, 0);
        }
    },
    /** Washes its coin. */
    SZOP(80, 220, 400) {
        @Override
        Move at(int age) {
            return new Move(0, 3.5 * wave(age, 12), 0, -20, 0, 7 + 2 * wave(age, 12), 12 * wave(age, 40));
        }
    },
    /** Throws its head back twice to swallow the fish. */
    PELIKAN(56, 290, 500) {
        @Override
        Move at(int age) {
            return new Move(0, 0, 0, 26 * Math.max(0, wave(age, 28)), 0, -4, 8 * wave(age, 14));
        }
    },
    /** Wags its tail as fast as it can, with its head first on one side and then on the other. */
    PIESEK(70, 180, 320) {
        @Override
        Move at(int age) {
            return new Move(0, 2.5 * wave(age, 12), 0, 8, 20 * wave(age, 70), 0, 30 * wave(age, 12));
        }
    };

    /**
     * What comes on top of how an animal holds itself.
     *
     * @param lift as in {@link Poise.Pose}
     * @param sway degrees that the whole animal leans to its side
     * @param yaw as there
     * @param pitch as there
     * @param tilt degrees that its head leans to its side
     * @param bow degrees that the whole animal leans forward
     * @param wag as there
     */
    record Move(double lift, double sway, double yaw, double pitch, double tilt, double bow, double wag) {

        static final Move NONE = new Move(0, 0, 0, 0, 0, 0, 0);

        Move times(double k) {
            return new Move(lift * k, sway * k, yaw * k, pitch * k, tilt * k, bow * k, wag * k);
        }
    }

    /** Ticks in which it begins and in which it ends. */
    private static final int SOFT = 10;

    /** Ticks that it takes. */
    final int lasts;

    /** Ticks between two times, at least and at most. */
    final int soon;

    final int late;

    Habit(int lasts, int soon, int late) {
        this.lasts = lasts;
        this.soon = soon;
        this.late = late;
    }

    /** What it does {@code age} ticks after it began, at its strongest. */
    abstract Move at(int age);

    static Habit of(Animal animal) {
        return valueOf(animal.name());
    }

    /** What is seen so many ticks after it began: it comes and goes softly. */
    Move after(int age) {
        if (age < 0 || age >= lasts) {
            return Move.NONE;
        }
        return at(age).times(much(age));
    }

    /** How far it has begun, from 0 to 1. */
    double much(int age) {
        double part = Math.clamp(Math.min(age, lasts - age) / (double) SOFT, 0, 1);
        return part * part * (3 - 2 * part);
    }

    /** From -1 to 1 and back within so many ticks. */
    private static double wave(int age, int ticks) {
        return Math.sin(age * 2 * Math.PI / ticks);
    }
}
