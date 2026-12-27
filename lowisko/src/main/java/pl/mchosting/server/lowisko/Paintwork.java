package pl.mchosting.server.lowisko;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** The paints a player has bought and what each of their boats is painted with: a part of the {@link Journal}. */
final class Paintwork {

    /** What can be painted, in the order of {@link BoatLook#coats}. */
    static final int COATS = 3;

    final Set<Paint> bought = EnumSet.noneOf(Paint.class);

    /** The paint of every coat; empty where the boat has its colour from the shipyard. */
    private final Map<Boat, List<Optional<Paint>>> boats = new EnumMap<>(Boat.class);

    /** What the coats of a boat are called. */
    static String name(Boat boat, int coat) {
        return switch (coat) {
            case 0 -> "Kadłub";
            case 1 -> "Paski";
            default ->
                BoatLook.of(boat).pieces().stream().anyMatch(piece -> piece.motion() == BoatLook.Motion.SAIL)
                        ? "Żagiel"
                        : "Dach";
        };
    }

    static boolean paintable(Boat boat) {
        return !BoatLook.of(boat).coats().isEmpty();
    }

    /** The boat the painter works on: the wanted one, else the one the player sails, else any of theirs that can be painted. */
    static Optional<Boat> canvas(Journal journal, Boat wanted) {
        List<Boat> own = new ArrayList<>(List.of(wanted, journal.boat));
        own.addAll(journal.boats);
        return own.stream()
                .filter(boat -> journal.boats.contains(boat) && paintable(boat))
                .findFirst();
    }

    static boolean has(Journal journal, Paint paint) {
        return paint.price == 0 && paint.deed.isEmpty()
                || journal.paintwork.bought.contains(paint)
                || paint.deed.filter(deed -> deed.done(journal)).isPresent();
    }

    List<Optional<Paint>> on(Boat boat) {
        return boats.getOrDefault(boat, Collections.nCopies(COATS, Optional.empty()));
    }

    void put(Boat boat, List<Optional<Paint>> coats) {
        if (coats.stream().allMatch(Optional::isEmpty)) {
            boats.remove(boat);
        } else {
            boats.put(boat, List.copyOf(coats));
        }
    }

    /** The colours its models are shown with; none for a boat that cannot be painted. */
    List<Integer> colours(Boat boat) {
        return colours(boat, on(boat));
    }

    static List<Integer> colours(Boat boat, List<Optional<Paint>> coats) {
        List<Integer> colours = new ArrayList<>(BoatLook.of(boat).coats());
        for (int coat = 0; coat < Math.min(colours.size(), COATS); coat++) {
            if (coats.get(coat).isPresent()) {
                colours.set(coat, coats.get(coat).get().colour);
            }
        }
        return colours;
    }

    JsonObject write() {
        JsonObject out = new JsonObject();
        JsonArray own = new JsonArray();
        bought.forEach(paint -> own.add(paint.id()));
        out.add("bought", own);
        JsonObject painted = new JsonObject();
        boats.forEach((boat, coats) -> {
            JsonObject row = new JsonObject();
            for (int coat = 0; coat < COATS; coat++) {
                String place = String.valueOf(coat);
                coats.get(coat).ifPresent(paint -> row.addProperty(place, paint.id()));
            }
            painted.add(boat.id(), row);
        });
        out.add("boats", painted);
        return out;
    }

    /** Never throws; what cannot be read is counted in {@code in} and left out. */
    static Paintwork read(Journal.Parts in) {
        Paintwork work = new Paintwork();
        work.bought.addAll(in.all("bought", Paint.class));
        Journal.Parts painted = new Journal.Parts(in.object("boats"));
        for (Boat boat : Boat.values()) {
            Journal.Parts row = new Journal.Parts(painted.object(boat.id()));
            List<Optional<Paint>> coats = new ArrayList<>();
            for (int coat = 0; coat < COATS; coat++) {
                coats.add(row.one(String.valueOf(coat), Paint.class));
            }
            work.put(boat, coats);
            painted.repaired += row.repaired;
        }
        in.repaired += painted.repaired;
        return work;
    }
}
