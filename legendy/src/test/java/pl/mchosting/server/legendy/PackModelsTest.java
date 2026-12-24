package pl.mchosting.server.legendy;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import pl.mchosting.server.legendy.combat.ArmorPart;
import pl.mchosting.server.legendy.combat.ArmorSet;

/**
 * Every item model and font glyph the Java code asks for exists in the resource pack ({@code resourcepack/pack}),
 * so nothing shows as a purple-black cube or a missing-glyph box. Skipped when the pack is not next to the module.
 */
final class PackModelsTest {
    private static final Path PACK = Path.of("..", "resourcepack", "pack", "assets", "mchosting");
    private static final Path ITEMS = PACK.resolve("items");
    private static final Path SOURCES = Path.of("src", "main", "java", "pl", "mchosting", "server", "legendy");

    private static final Set<String> SIDES = Set.of("down", "up", "north", "south", "west", "east");

    private static final Set<String> missing = new TreeSet<>();

    @BeforeAll
    static void pack() {
        assumeTrue(Files.isDirectory(ITEMS), "resource pack not found next to the module");
    }

    private static void model(String id, String where) {
        if (!Files.isRegularFile(ITEMS.resolve(id + ".json"))) missing.add("mchosting:" + id + " (" + where + ")");
    }

    private static void ui(String area, String name, String where) {
        model("legendy/ui/" + area + "/" + name, where);
    }

    private static List<Path> sources() throws IOException {
        try (Stream<Path> files = Files.walk(SOURCES)) {
            return files.filter(p -> p.toString().endsWith(".java")).toList();
        }
    }

    /**
     * A particle that needs data (a colour, a block, an item) throws when it is spawned without it, and an unknown
     * name is silently dropped; the effect book may only name plain particles and dust.
     */
    @Test
    void everyParticleOfTheEffectBookCanBeSpawned() {
        Set<String> bad = new TreeSet<>();
        int count = 0;
        for (var effect : CombatData.effects())
            for (var layer : effect.layers()) {
                if (!layer.isParticle()) continue;
                count++;
                // "element" is the particle of the weapon's element; Fray.particle picks a safe one for it.
                if (layer.particle().equals("element")) continue;
                try {
                    Class<?> data = org.bukkit.Particle.valueOf(layer.particle().toUpperCase(java.util.Locale.ROOT))
                            .getDataType();
                    if (data != Void.class && data != org.bukkit.Particle.DustOptions.class)
                        bad.add(layer.particle() + " needs " + data.getSimpleName() + " (" + effect.name() + ")");
                } catch (IllegalArgumentException unknown) {
                    bad.add(layer.particle() + " is no particle (" + effect.name() + ")");
                }
            }
        assertTrue(count > 0);
        assertEquals(Set.of(), bad, "particles of walka/efekty.yml the game cannot spawn as they are");
    }

    /** The region tables of the hatchery agree: one colour, one banner and one name per region of the atlas. */
    @Test
    void everyRegionHasItsColourBannerAndName() {
        assertEquals(Atlas.REGIONS.length, HatcheryDecor.COLOR.length);
        assertSame(HatcheryDecor.COLOR, HatcheryInfo.REGION_COLOR);
        assertEquals(Atlas.REGIONS.length, HatcheryDecor.banners().size());
        assertEquals(Atlas.REGIONS.length, HatcheryDecor.names().size());
        for (var name : HatcheryDecor.names()) assertEquals(Atlas.REGIONS[name.region()], name.text());
    }

    @Test
    void everyItemModelUsedInTheCodeIsInThePack() throws IOException {
        missing.clear();
        // Literal ids in the sources.
        Pattern modelCall = Pattern.compile("\\.model\\(\\s*player,\\s*\"(\\w+)\",\\s*\"(\\w+)\"\\s*\\)");
        Pattern styleIcon = Pattern.compile("LegendStyle\\.icon\\(\\s*\"(\\w+)\",\\s*\"(\\w+)\"\\s*\\)");
        Pattern guildIcon = Pattern.compile("icon\\([^;]*?,\\s*\"(\\w+)\"\\)");
        Pattern guildAction = Pattern.compile("new Action\\(\\s*\"[^\"]*\",\\s*\"[^\"]*\",\\s*\"(\\w+)\"");
        Pattern literal = Pattern.compile("\"(legendy/[\\w/]*\\w)\"\\s*\\)");
        Pattern mapNode = Pattern.compile("\"(node_\\w+)\"");
        int found = 0;
        for (Path file : sources()) {
            String name = file.getFileName().toString();
            String text = Files.readString(file);
            Matcher m = modelCall.matcher(text);
            while (m.find()) {
                ui(m.group(1), m.group(2), name);
                found++;
            }
            m = styleIcon.matcher(text);
            while (m.find()) ui(m.group(1), m.group(2), name);
            if (name.startsWith("Guild")) {
                for (Pattern p : List.of(guildIcon, guildAction)) {
                    m = p.matcher(text);
                    while (m.find()) ui("guild", m.group(1), name);
                }
            }
            if (name.equals("MapScreen.java")) {
                m = mapNode.matcher(text);
                while (m.find()) ui("menu", m.group(1), name);
            }
            m = literal.matcher(text);
            while (m.find()) model(m.group(1), name);
        }
        assertTrue(found > 5, "the scan finds the menu icons (" + found + ")");

        // Ids built at run time.
        for (int id = 0; id < Roster.NAMES.length; id++) {
            model("legendy/h" + id, "companion");
            model("legendy/shadow_h" + id, "undiscovered companion");
            for (int stars = 1; stars <= Roster.MAX_STARS; stars++) model("legendy/h" + id + "_s" + stars, "form");
            for (int stars = 0; stars <= Roster.MAX_STARS; stars++)
                for (String kind : new String[] {"big", "spin"})
                    model(CompanionItems.portrait(kind, id, stars).getKey(), "companion portrait");
        }
        for (int egg = 0; egg < HatcheryInfo.EGGS; egg++) {
            model("legendy/egg" + egg, "egg");
            model("legendy/big/egg" + egg, "egg on its pedestal");
        }
        for (Ultimate ultimate : Ultimate.values())
            for (int stars : new int[] {Ultimate.STARS, Roster.MAX_STARS})
                for (int part = -1;
                        part < CompanionGait.of(ultimate.id(), stars).size();
                        part++) model(CompanionGait.model(ultimate.id(), stars, part), "bone of an ultimate companion");
        for (int id = 0; id < Roster.NAMES.length; id++)
            for (String form : new String[] {"", "_s2", "_s4"})
                model("legendy/show/h" + id + form, "hatched companion");
        for (var weapon : CombatData.armory().all())
            model(WeaponArt.portrait(weapon).getKey(), "weapon on its card");
        for (int region = 0; region < HatcheryLayout.REGIONS; region++) {
            model(HatcheryDecor.bannerModel(region).substring("mchosting:".length()), "region banner");
            model(HatcheryDecor.sigilModel(region).substring("mchosting:".length()), "region symbol");
        }
        // Effect shapes: every model of the effect book, and the fade steps of those that fade away.
        int shapes = 0;
        for (var effect : CombatData.effects())
            for (var layer : effect.layers()) {
                // "ground" is a block of the floor, not a shape of the pack.
                if (layer.isParticle() || layer.isGround()) continue;
                shapes++;
                int steps = layer.fade() == 0 ? 1 : pl.mchosting.server.legendy.vfx.Layer.FADE_STEPS;
                for (int fade = 0; fade < steps; fade++)
                    model("legendy/fx/" + layer.model() + (fade == 0 ? "" : "_" + fade), "effect " + effect.name());
            }
        assertTrue(shapes > 100, "the effect book has its model layers (" + shapes + ")");
        for (int foe = 0; foe < 100; foe++) {
            model("legendy/foe" + foe, "bestiary");
            for (var limb : pl.mchosting.server.legendy.rig.Limb.values())
                if (Pack.rig(foe).has(limb)) model("legendy/foe" + foe + "_" + limb.key(), "limb");
        }
        for (int region = 0; region < 10; region++) {
            for (int cracks = 0; cracks <= Siege.cracks(0); cracks++)
                model("legendy/krysztal/rdzen_" + region + "_" + cracks, "crystal to guard");
            for (String part : new String[] {"odlamek_", "cokol_", "krag_"})
                model("legendy/krysztal/" + part + region, "crystal to guard");
        }
        model("legendy/krysztal/strzalka", "way of a wave to the crystal");
        for (String layer : Portal.LAYERS) model("legendy/portal/" + layer, "portal");
        for (String bone : RigBoss.models()) model(bone, "boss with a skeleton");
        for (String model : WyrmStage.models()) model(model, "fight in the lair");
        for (int zone = 0; zone < 10; zone++) {
            model("legendy/phase" + zone + "_head", "bestiary boss");
        }
        for (var weapon : CombatData.armory().all()) {
            model(weapon.model(), "weapon " + weapon.id());
            if (!Hands.swings(weapon)) continue;
            model(weapon.model() + WeaponItems.AWAY, "weapon in the middle of a blow");
            model(
                    "legendy/fx/"
                            + CombatData.swings().weapons().get(weapon.id()).model(),
                    "weapon that strikes in the hands");
        }
        for (var set : ArmorSet.values()) {
            model("legendy/zbroja/" + set.id() + "_head", "helmet");
            for (var part : ArmorPart.values())
                for (boolean dark : new boolean[] {false, true})
                    model(ArmorItems.icon(set, part, dark).getKey(), "armour in the window");
            for (var mount : ArmorLook.load().get(set)) {
                model(mount.model(), "armour on the body");
                if (mount.own()) model(mount.model() + "_own", "armour on the own body");
            }
            for (String layer : new String[] {"humanoid", "humanoid_leggings"}) {
                Path picture = PACK.resolve("textures/entity/equipment/" + layer + "/legendy_" + set.id() + ".png");
                if (!Files.isRegularFile(picture)) missing.add(picture.toString());
            }
        }
        for (var piece : Colosseum.SHOWPIECES) model("legendy/plaza/" + piece.model(), "Colosseum showpiece");
        model("legendy/plaza/crystal", "the great crystal of the square");
        for (var role : Guilds.Role.values()) ui("guild", GuildMenu.roleIcon(role), "role");
        for (var type : Chronicle.Type.values()) ui("guild", "event_" + type.icon, "chronicle");
        for (int i = 0; i < GuildTree.SIZE; i++)
            for (var state : GuildTree.State.values()) {
                // A bought node is OWNED, a bought crown MAXED (GuildTree.state).
                boolean crown = GuildTree.node(i) == GuildTree.CROWN;
                if (state == (crown ? GuildTree.State.OWNED : GuildTree.State.MAXED)) continue;
                ui("guild", GuildTreeScreens.stateIcon(i, state), "tree");
            }
        for (int place = 1; place <= 3; place++) ui("guild", "medal_" + place, "ranking");
        for (String coins : new String[] {"coins_1", "coins_2", "coins_3", "coins_4", "sack", "quill", "coins_off"})
            ui("guild", coins, "treasury");

        // Showpieces: every part of the dragon and the guardians, over a few moments of their animation.
        Skyline sky = Skyline.lobby();
        AurelionFlight flight = new AurelionFlight(sky);
        for (int t = 0; t < 2000; t += 37)
            for (ShowPart part : flight.pose(t)) model("legendy/" + part.model(), "Aurelion");
        for (var kind : GuardianIdle.Kind.values())
            for (int t = 0; t < 400; t += 13)
                for (ShowPart part : GuardianIdle.pose(kind, sky.bastions().get(0), t, 0))
                    model("legendy/" + part.model(), "guardian " + kind);

        assertEquals(Set.of(), missing, "item models missing in the resource pack");
    }

    /**
     * The parts of a skeleton are numbered in the order of its table. Its body is a model of its own, or empty when it
     * is only the joint the others hang on: then no shown bone may have gone into it, or that one is missing.
     */
    @Test
    void aSkeletonHasAModelForEveryBoneAndNoOther() throws IOException {
        for (Ultimate ultimate : Ultimate.values())
            for (int stars : new int[] {Ultimate.STARS, Roster.MAX_STARS}) {
                CompanionGait.Rig rig = CompanionGait.of(ultimate.id(), stars);
                String body = Files.readString(ITEMS.resolve(CompanionGait.model(ultimate.id(), stars, -1) + ".json"));
                boolean shown = rig.bones().all().getFirst().shown();
                assertEquals(shown, !body.contains("\"minecraft:empty\""), "body of " + ultimate.label);
                for (int part = 0; part <= rig.size(); part++) {
                    Path model = ITEMS.resolve(CompanionGait.model(ultimate.id(), stars, part) + ".json");
                    assertEquals(part < rig.size(), Files.isRegularFile(model), model + " of " + ultimate.label);
                }
            }
    }

    /** The hotbar of a player in armour is one model with a picture for everything that can lie there. */
    @Test
    void everyCompanionHasItsPictureOnTheBeltOfAnArmouredPlayer() throws IOException {
        String belt = Files.readString(ITEMS.resolve("legendy/pasek.json"));
        try (Stream<Path> files = Files.list(ITEMS.resolve("legendy"))) {
            List<String> absent = files.map(p -> p.getFileName().toString().replace(".json", ""))
                    .filter(name -> name.matches("h\\d+(_s\\d)?") && !belt.contains('"' + name + '"'))
                    .sorted()
                    .toList();
            assertEquals(List.of(), absent, "build legendy_armor.py again");
        }
    }

    /** Out of their own eyes players see gloves they bought or were given, too. */
    @Test
    void everyGloveIsOnTheOwnHandOfAPlayer() throws IOException {
        String belt = Files.readString(ITEMS.resolve("legendy/pasek.json"));
        try (Stream<Path> files = Files.list(PACK.resolve("models/item/kosmetyki/reka"))) {
            List<String> absent = files.map(p -> p.getFileName().toString().replace(".json", ""))
                    .filter(name -> !belt.contains("kosmetyki/reka/" + name + '"'))
                    .sorted()
                    .toList();
            assertEquals(List.of(), absent, "build legendy_armor.py again");
        }
    }

    @Test
    void everyPartOfACompanionHasItsSeeThroughTwin() throws IOException {
        Path models = PACK.resolve("models/item/legendy/split");
        try (Stream<Path> files = Files.list(models)) {
            List<String> absent = files.map(p -> p.getFileName().toString())
                    .filter(name -> name.startsWith("h") && name.endsWith(".json"))
                    .filter(name -> {
                        try {
                            return !Files.exists(models.resolve("duch").resolve(name))
                                    || !Files.readString(ITEMS.resolve("legendy/split")
                                                    .resolve(name))
                                            .contains("legendy/split/duch/" + name.replace(".json", "\""));
                        } catch (IOException e) {
                            throw new java.io.UncheckedIOException(e);
                        }
                    })
                    .sorted()
                    .toList();
            assertEquals(List.of(), absent, "run resourcepack/legendy_companion_ghosts.py");
        }
    }

    /** Why the game throws away the whole model because of this box, or null. The rules are those of its own reader. */
    private static String refused(JsonObject box) {
        JsonArray from = box.getAsJsonArray("from"), to = box.getAsJsonArray("to");
        for (JsonArray corner : List.of(from, to))
            for (JsonElement at : corner)
                if (at.getAsDouble() < -16 || at.getAsDouble() > 32) return "a box too far out: " + from + " " + to;
        JsonObject faces = box.getAsJsonObject("faces");
        if (faces == null || faces.isEmpty()) return "a box without a face: " + from + " " + to;
        for (var face : faces.entrySet()) {
            JsonObject side = face.getValue().getAsJsonObject();
            if (!SIDES.contains(face.getKey()) || !side.has("texture")) return "a face " + face;
            if (side.has("rotation") && side.get("rotation").getAsInt() % 90 != 0)
                return "a face turned askew: " + face;
        }
        JsonObject turn = box.getAsJsonObject("rotation");
        if (turn != null
                && (!turn.has("origin") || Stream.of("axis", "x", "y", "z").noneMatch(turn::has)))
            return "a turn " + turn;
        if (box.has("light_emission")) {
            double light = box.get("light_emission").getAsDouble();
            if (light < 0 || light > 15 || light != Math.rint(light)) return "a light of " + light;
        }
        return null;
    }

    private static boolean insideOut(JsonObject box) {
        JsonArray from = box.getAsJsonArray("from"), to = box.getAsJsonArray("to");
        for (int axis = 0; axis < 3; axis++)
            if (from.get(axis).getAsDouble() > to.get(axis).getAsDouble()) return true;
        return false;
    }

    /**
     * The game draws a purple and black block instead of a model it cannot read: one with a single box it refuses, or
     * with a picture that is not in the pack under exactly this name. A name like {@code fx/../bron} is found on a disk
     * but not in the game.
     */
    @Test
    void theGameCanReadEveryModel() throws IOException {
        Set<String> pictures = new java.util.HashSet<>();
        Path textures = PACK.resolve("textures"), models = PACK.resolve("models");
        Path ours = models.resolve("item").resolve("legendy");
        try (Stream<Path> files = Files.walk(textures)) {
            files.forEach(p -> pictures.add(textures.relativize(p).toString().replace('\\', '/')));
        }
        Set<String> problems = new TreeSet<>();
        int boxes = 0;
        try (Stream<Path> files = Files.walk(models)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".json")).toList()) {
                JsonObject model =
                        JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                String name = models.relativize(file).toString();
                if (model.has("textures"))
                    for (var texture : model.getAsJsonObject("textures").entrySet()) {
                        String id = texture.getValue().getAsString();
                        if (id.startsWith("mchosting:") && !pictures.contains(id.substring(10) + ".png"))
                            problems.add(name + " has no picture " + id);
                    }
                // The game cuts a scale at 4 and a shift at 80 sixteenths of a block, and says nothing.
                if (model.has("display"))
                    for (var place : model.getAsJsonObject("display").entrySet())
                        for (var limit :
                                java.util.Map.of("scale", 4, "translation", 80).entrySet()) {
                            var values = place.getValue().getAsJsonObject().getAsJsonArray(limit.getKey());
                            if (values == null) continue;
                            for (JsonElement value : values)
                                if (Math.abs(value.getAsDouble()) > limit.getValue())
                                    problems.add(name + " " + place.getKey() + " " + limit.getKey() + " " + values);
                        }
                if (!model.has("elements")) continue;
                for (JsonElement element : model.getAsJsonArray("elements")) {
                    boxes++;
                    JsonObject box = element.getAsJsonObject();
                    String problem = refused(box);
                    if (problem != null) problems.add(name + " has " + problem);
                    // The game does draw a box that is inside out, but from within.
                    else if (file.startsWith(ours) && insideOut(box)) problems.add(name + " is inside out: " + box);
                }
            }
        }
        assertTrue(boxes > 10_000, "the models have boxes (" + boxes + ")");
        assertEquals(Set.of(), problems, "models the game cannot read");
    }

    @Test
    void fontGlyphsAreValidAndUnique() throws IOException {
        Path fonts = PACK.resolve("font");
        List<Path> files = new ArrayList<>();
        files.add(fonts.resolve("legendy_gui.json"));
        if (Files.isDirectory(fonts.resolve("legendy_guild")))
            try (Stream<Path> guild = Files.list(fonts.resolve("legendy_guild"))) {
                guild.filter(p -> p.toString().endsWith(".json")).sorted().forEach(files::add);
            }
        Pattern provider = Pattern.compile("\\{[^{}]*\"type\"\\s*:\\s*\"bitmap\"[^{}]*}");
        Pattern file = Pattern.compile("\"file\"\\s*:\\s*\"([^\"]+)\"");
        Pattern ascent = Pattern.compile("\"ascent\"\\s*:\\s*(-?[\\d.]+)");
        Pattern height = Pattern.compile("\"height\"\\s*:\\s*(-?[\\d.]+)");
        Pattern chars = Pattern.compile("\"chars\"\\s*:\\s*\\[(.*?)]", Pattern.DOTALL);
        Pattern string = Pattern.compile("\"((?:[^\"\\\\]|\\\\.)*)\"");
        List<String> problems = new ArrayList<>();
        Set<Integer> gui = new java.util.HashSet<>();
        for (Path font : files) {
            assertTrue(Files.isRegularFile(font), font + " exists");
            String json = Files.readString(font);
            Set<Integer> seen = new java.util.HashSet<>();
            Matcher p = provider.matcher(json);
            while (p.find()) {
                String block = p.group();
                Matcher f = file.matcher(block), a = ascent.matcher(block), h = height.matcher(block);
                assertTrue(f.find() && a.find(), "bitmap provider with file and ascent in " + font);
                String texture = f.group(1);
                String[] parts = texture.split(":", 2);
                Path png = PACK.getParent()
                        .resolve(parts.length == 2 ? parts[0] : "minecraft")
                        .resolve("textures")
                        .resolve(parts[parts.length - 1]);
                if (!Files.isRegularFile(png)) problems.add(font.getFileName() + ": missing texture " + texture);
                String asc = a.group(1), hgt = h.find() ? h.group(1) : "8";
                if (asc.contains(".") || hgt.contains("."))
                    problems.add(font.getFileName() + ": non-integer ascent/height in " + texture);
                else if (Integer.parseInt(asc) > Integer.parseInt(hgt))
                    problems.add(font.getFileName() + ": ascent " + asc + " > height " + hgt + " in " + texture);
                Matcher c = chars.matcher(block);
                if (!c.find()) continue;
                Matcher s = string.matcher(c.group(1));
                while (s.find())
                    for (int code : unescape(s.group(1)).codePoints().toArray()) {
                        if (font.getFileName().toString().equals("legendy_gui.json")) gui.add(code);
                        if (code != 0 && !seen.add(code))
                            problems.add(font.getFileName() + ": U+" + Integer.toHexString(code) + " defined twice");
                    }
            }
        }
        // Space glyphs (pen moves) are a "space" provider.
        Matcher space = Pattern.compile("\"advances\"\\s*:\\s*\\{(.*?)}", Pattern.DOTALL)
                .matcher(Files.readString(files.get(0)));
        while (space.find()) {
            Matcher key = Pattern.compile("\"((?:[^\"\\\\]|\\\\.)*)\"\\s*:").matcher(space.group(1));
            while (key.find()) unescape(key.group(1)).codePoints().forEach(gui::add);
        }
        List<Integer> needed = new ArrayList<>();
        IntStream menus = IntStream.concat(
                IntStream.concat(
                        IntStream.range(MenuArt.HOME, MenuArt.MAP_FIRST + Atlas.REGIONS.length),
                        IntStream.rangeClosed(MenuArt.EGG, MenuArt.HATCHERY)),
                IntStream.rangeClosed(MenuArt.RECORDS, MenuArt.TRADE));
        for (int window : IntStream.concat(menus, IntStream.of(MenuArt.ARMOR)).toArray())
            LegendStyle.panel(LegendStyle.MENU + 4 * window).chars().forEach(needed::add);
        for (int page = 0; page < BestiaryScreen.PAGES; page++)
            LegendStyle.panel(BestiaryScreen.window(page)).chars().forEach(needed::add);
        for (int trial = 0; trial < TrialsScreen.TRIALS; trial++)
            LegendStyle.panel(TrialsScreen.window(trial)).chars().forEach(needed::add);
        for (int window = 0; window <= WeaponArt.EFFECTS; window++)
            LegendStyle.panel(LegendStyle.TEAM + 4 * window).chars().forEach(needed::add);
        for (int window = 0; window <= GuildArt.MANAGE; window++)
            LegendStyle.panel(LegendStyle.GUILD + 4 * window).chars().forEach(needed::add);
        for (int branch = 0; branch < GuildTree.BRANCHES; branch++)
            for (int[] edge : GuildTree.EDGES) needed.add(GuildArt.edge(branch, edge[0], edge[1])[1]);
        needed.add((int) GuildArt.SEG_HOME);
        needed.add((int) GuildArt.SEG_GOAL);
        needed.add((int) GuildArt.SEG_RAID);
        for (int bit = 0; bit < 9; bit++) {
            needed.add(0xF801 + bit);
            needed.add(0xF811 + bit);
        }
        for (int code : needed)
            if (!gui.contains(code)) problems.add("legendy_gui.json: U+" + Integer.toHexString(code) + " used in Java");
        assertEquals(List.of(), problems);
    }

    private static String unescape(String json) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < json.length(); i++) {
            char ch = json.charAt(i);
            if (ch == '\\' && i + 1 < json.length()) {
                char next = json.charAt(++i);
                if (next == 'u') {
                    out.append((char) Integer.parseInt(json.substring(i + 1, i + 5), 16));
                    i += 4;
                } else out.append(next);
            } else out.append(ch);
        }
        return out.toString();
    }
}
