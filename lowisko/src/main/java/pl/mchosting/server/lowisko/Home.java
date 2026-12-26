package pl.mchosting.server.lowisko;

import com.google.gson.JsonObject;

/** The house of a player, its aquarium and what stands in it: a part of the {@link Journal}. */
final class Home {

    JsonObject write() {
        return new JsonObject();
    }

    /** Never throws; what cannot be read is counted in {@code in} and left out. */
    static Home read(Journal.Parts in) {
        return new Home();
    }
}
