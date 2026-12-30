package pl.mchosting.server.lowisko;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** The house of a player, its aquarium and what stands in it: a part of the {@link Journal}. {@link Aquarium} has the rules. */
final class Home {

    /** The {@link Stage} that is built, 0 for a plot without a house. */
    int stage;

    /** What swims in the aquarium, at most as many as the stage allows. */
    final List<Catch> fish = new ArrayList<>();

    /** Until when the fish were paid for, in seconds since 1970; 0 before the first time. */
    long seen;

    /** Thousandths of a shell that are earned but not yet paid. */
    int rest;

    /** The highest stage the player was told they can pay. */
    int told;

    /** The number of the {@link Plot} on which it stood the last time, or -1. */
    int plot = -1;

    /** Fish that may be in the aquarium. */
    int room() {
        return stage == 0 ? 0 : Stage.of(stage).fish;
    }

    Optional<Stage> next() {
        return stage < Stage.MOST ? Optional.of(Stage.of(stage + 1)) : Optional.empty();
    }

    JsonObject write() {
        JsonObject out = new JsonObject();
        out.addProperty("stage", stage);
        out.addProperty("seen", seen);
        out.addProperty("rest", rest);
        out.addProperty("told", told);
        out.addProperty("plot", plot);
        JsonArray tank = new JsonArray();
        fish.forEach(one -> tank.add(Journal.written(one)));
        out.add("fish", tank);
        return out;
    }

    /** Never throws; what cannot be read is counted in {@code in} and left out. */
    static Home read(Journal.Parts in) {
        Home home = new Home();
        home.stage = (int) in.whole("stage", 0, Stage.MOST, 0);
        home.seen = in.whole("seen", 0, Long.MAX_VALUE, 0);
        home.rest = (int) in.whole("rest", 0, 999, 0);
        home.told = (int) in.whole("told", 0, Stage.MOST, 0);
        home.plot = (int) in.whole("plot", -1, Integer.MAX_VALUE, -1);
        for (JsonElement one : in.list("fish")) {
            Optional<Catch> fish = home.fish.size() < home.room() ? in.fish(one) : Optional.empty();
            fish.ifPresent(home.fish::add);
            if (fish.isEmpty()) {
                in.repaired++;
            }
        }
        return home;
    }
}
