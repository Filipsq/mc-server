package pl.mchosting.server.lowisko;

import java.util.Arrays;
import java.util.List;

/** What the cook of the {@link Tavern} makes; the name in lower case is saved. What has to be brought for it is its {@link Want}. */
enum Dish {
    ZUPA("Zupa rybna", Want.WYSPA),
    POLMISEK("Wielki półmisek", Want.WYSPA),
    PIEROGI("Pierogi z rybą", Want.WYSPA),
    PALUSZKI("Rybne paluszki", Want.WYSPA),
    GULASZ("Gulasz rybaka", Want.WYSPA),
    ZAPIEKANKA("Rybna zapiekanka", Want.WYSPA),
    KANAPKI("Kanapki marynarza", Want.WYSPA),

    // These come after the name of the fish.
    KOPEREK("w koperku", Want.GATUNEK),
    PATELNIA("z patelni", Want.GATUNEK),
    PARA("na parze", Want.GATUNEK),
    CIASTO("w cieście", Want.GATUNEK),
    CYTRYNA("z cytryną", Want.GATUNEK),
    GRZANKA("na grzance", Want.GATUNEK),
    PIERZYNKA("pod pierzynką", Want.GATUNEK),

    UCZTA("Uczta admirała", Want.RZADKIE),
    SMAKOSZ("Talerz smakosza", Want.RZADKIE),
    KROLOWA("Danie dla królowej", Want.EPICKA),
    BURMISTRZ("Obiad burmistrza", Want.EPICKA),
    STOL("Ryba na cały stół", Want.WIELKA),
    OLBRZYM("Porcja olbrzyma", Want.WIELKA),
    DESER("Błyszczący deser", Want.MUTACJA),
    GALARETKA("Bajkowa galaretka", Want.MUTACJA);

    /** What goes into a dish. */
    enum Want {
        /** Any fish of one island. */
        WYSPA(5, 20, 40),
        /** One kind of fish: two of a common one, and one is enough of an uncommon one. */
        GATUNEK(2, 25, 50),
        /** From a rare one to an epic one, from anywhere. */
        RZADKIE(3, 35, 80),
        /** A very rare one or an epic one. */
        EPICKA(1, 35, 80),
        /** A big one, see {@link Weight#WIELKA}, or a heavier one. */
        WIELKA(1, 35, 80),
        /** Any one with a mutation. */
        MUTACJA(1, 35, 80);

        /** So many fish. */
        final int count;

        /** What the cook gives on top of the price of the fish, in percent of what ten minutes of fishing bring. */
        final int tip;

        /** Experience for the dish. */
        final int practice;

        Want(int count, int tip, int practice) {
            this.count = count;
            this.tip = tip;
            this.practice = practice;
        }

        List<Dish> dishes() {
            return Arrays.stream(Dish.values())
                    .filter(dish -> dish.want == this)
                    .toList();
        }
    }

    final String label;
    final Want want;

    Dish(String label, Want want) {
        this.label = label;
        this.want = want;
    }
}
