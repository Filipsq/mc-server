package pl.mchosting.server.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;

/**
 * Mcoins a player bought on mchosting.pl/mcoiny and the panel gave out to this server: order id,
 * the nick typed by the buyer and how many mcoins.
 */
record McoinOrder(String id, String nick, long mcoins) {

    /**
     * Reads the panel's answer {@code {"orders": [{"id", "nick", "mcoins"}]}}. Broken entries are
     * skipped; a broken answer gives no orders.
     */
    static List<McoinOrder> parse(String json) {
        List<McoinOrder> orders = new ArrayList<>();
        try {
            JsonElement root = JsonParser.parseString(json);
            if (!root.isJsonObject() || !root.getAsJsonObject().has("orders")) {
                return orders;
            }
            JsonElement list = root.getAsJsonObject().get("orders");
            if (!list.isJsonArray()) {
                return orders;
            }
            for (JsonElement element : (JsonArray) list) {
                if (!element.isJsonObject()) {
                    continue;
                }
                JsonObject o = element.getAsJsonObject();
                String id = string(o, "id");
                String nick = string(o, "nick");
                long mcoins = o.has("mcoins") && o.get("mcoins").isJsonPrimitive()
                        ? o.get("mcoins").getAsLong()
                        : 0;
                if (id != null && nick != null && mcoins > 0) {
                    orders.add(new McoinOrder(id, nick, mcoins));
                }
            }
        } catch (JsonParseException | IllegalStateException | NumberFormatException e) {
            return List.of();
        }
        return orders;
    }

    /** The request body asking for these nicks: {@code {"nicks": [...]}}. */
    static String request(List<String> nicks) {
        JsonArray array = new JsonArray();
        nicks.forEach(array::add);
        JsonObject body = new JsonObject();
        body.add("nicks", array);
        return body.toString();
    }

    private static String string(JsonObject o, String field) {
        JsonElement e = o.get(field);
        return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isString() ? e.getAsString() : null;
    }
}
