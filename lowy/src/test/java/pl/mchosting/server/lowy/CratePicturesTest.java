package pl.mchosting.server.lowy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import org.bukkit.configuration.file.YamlConfiguration;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.junit.jupiter.api.Test;

/** Everything that the boards, the shows and the window of the crates draw is in the resource pack. */
class CratePicturesTest {

    private static final Path PACK = Path.of("..", "resourcepack");
    private static final Path ASSETS = PACK.resolve(Path.of("pack", "assets", "mchosting"));
    private static final List<Crate> CRATES = crates();

    /** Notes what is drawn; nothing may be drawn twice in one picture. */
    private static final class Notes implements CrateStage {
        private final Set<String> models = new HashSet<>();
        private final Set<Line> lines = new HashSet<>();
        private final Set<String> sounds = new HashSet<>();
        private final Set<String> now = new HashSet<>();

        @Override
        public void model(String key, String model, int colour, CratePose pose) {
            assertTrue(now.add(key), key + " twice");
            assertTrue(
                    pose.at().isFinite()
                            && pose.turn().isFinite()
                            && pose.size().isFinite(),
                    key);
            models.add(model);
        }

        @Override
        public void words(String key, List<Line> words, float alpha, CratePose pose) {
            assertTrue(now.add(key), key + " twice");
            assertTrue(pose.at().isFinite() && pose.size().isFinite(), key);
            lines.addAll(words);
        }

        @Override
        public void bits(Bits bits, Vector3fc at, int count, Vector3fc spread, float speed) {
            assertTrue(at.isFinite());
        }

        @Override
        public void sound(String key, float volume, float pitch) {
            sounds.add(key);
        }
    }

    private static List<Crate> crates() {
        try (Reader file = new InputStreamReader(
                CratePicturesTest.class.getResourceAsStream("/" + McoinShop.FILE), StandardCharsets.UTF_8)) {
            YamlConfiguration yaml = new YamlConfiguration();
            yaml.options().pathSeparator('/');
            yaml.load(file);
            Map<String, Object> values = new LinkedHashMap<>();
            for (String path : yaml.getKeys(true)) {
                if (!yaml.isConfigurationSection(path)) {
                    values.put(path, yaml.get(path));
                }
            }
            return ShopConfig.parse(values).crates();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (org.bukkit.configuration.InvalidConfigurationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static JsonObject read(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }

    /** The characters a font of the pack has. */
    private static Set<Integer> letters(String font) throws IOException {
        Set<Integer> letters = new HashSet<>();
        for (JsonElement element :
                read(ASSETS.resolve(Path.of("font", font + ".json"))).getAsJsonArray("providers")) {
            JsonObject provider = element.getAsJsonObject();
            switch (provider.get("type").getAsString()) {
                case "space" ->
                    provider.getAsJsonObject("advances").keySet().forEach(key -> letters.add(key.codePointAt(0)));
                case "reference" ->
                    letters.addAll(letters(provider.get("id").getAsString().substring("mchosting:".length())));
                default -> {
                    String picture = provider.get("file").getAsString().substring("mchosting:".length());
                    assertTrue(Files.exists(ASSETS.resolve("textures").resolve(picture)), picture);
                    provider.getAsJsonArray("chars")
                            .forEach(row -> row.getAsString().codePoints().forEach(letters::add));
                }
            }
        }
        return letters;
    }

    private static void inPack(Notes notes) throws IOException {
        for (String model : notes.models) {
            assertTrue(Files.exists(ASSETS.resolve(Path.of("items", model + ".json"))), model);
        }
        Map<String, Set<Integer>> fonts = new LinkedHashMap<>();
        for (CrateStage.Line line : notes.lines) {
            if (!fonts.containsKey(line.font())) {
                fonts.put(line.font(), letters(line.font()));
            }
            line.text()
                    .codePoints()
                    .forEach(letter -> assertTrue(fonts.get(line.font()).contains(letter), line.toString()));
        }
        JsonObject book = read(PACK.resolve(Path.of("audio", "sounds.json")));
        for (String sound : notes.sounds) {
            assertTrue(book.has("lowy.skrzynia." + sound), sound);
            assertTrue(Files.exists(PACK.resolve(Path.of("audio", "lowy", "skrzynia_" + sound + ".ogg"))), sound);
        }
    }

    private static void play(CrateOpening opening, String crate, Notes notes) {
        CrateDraw draw = new CrateDraw(notes, crate);
        for (int t = 0; t <= opening.end(); t++) {
            notes.now.clear();
            opening.draw(draw, t);
            assertFalse(notes.now.isEmpty());
        }
        assertTrue(opening.known() < opening.leaves() && opening.leaves() < opening.end());
        // Two skips lead from the beginning to the end.
        int seen = opening.skip(0);
        assertTrue(seen < opening.known());
        assertEquals(opening.leaves(), opening.skip(opening.known() + 12));
    }

    @Test
    void everythingInTheWorldIsInThePack() throws IOException {
        Notes notes = new Notes();
        for (Crate crate : CRATES) {
            List<CrateCard> cards = CrateCard.all(crate);
            CrateBoard board = new CrateBoard(crate.id(), "Diamentowa skrzynia", cards, CrateBoard.foot(2, 50));
            for (float open = 0; open <= 1; open += .25f) {
                notes.now.clear();
                board.draw(new CrateDraw(notes, crate.id()), new Vector3f(1, .6f, 7), open, 0);
            }
            Random random = new Random(3);
            for (CrateCard card : cards) {
                play(
                        CrateOpening.of(crate.id(), List.of(card), () -> CrateCard.of(crate, crate.roll(random))),
                        crate.id(),
                        notes);
            }
            play(
                    CrateOpening.of(crate.id(), cards.subList(0, ManyCrates.MOST), () -> cards.getFirst()),
                    crate.id(),
                    notes);
            play(
                    CrateOpening.of(crate.id(), cards.subList(5, ManyCrates.MOST), () -> cards.getFirst()),
                    crate.id(),
                    notes);
        }
        inPack(notes);
        assertEquals(CrateRank.values().length * 2 + 10, notes.sounds.size());
    }

    @Test
    void theWindowIsWrittenInLettersOfThePack() throws IOException {
        Map<String, Set<Integer>> fonts = new LinkedHashMap<>();
        for (Crate crate : CRATES) {
            List<Optional<CratesWindow.Tab>> tabs = new ArrayList<>();
            for (Crate tab : CRATES) {
                tabs.add(Optional.of(new CratesWindow.Tab(tab == crate ? 3 : 0, tab.keyPrice())));
            }
            for (CratesWindow.Button button : CratesWindow.Button.values()) {
                List<CratesWindow.Offer> offers = CratesWindow.COUNTS.stream()
                        .map(count -> new CratesWindow.Offer(CrateOrder.of(count, 3, crate.keyPrice()), button))
                        .toList();
                List<CrateCard> cards = CratesWindow.order(CrateCard.all(crate));
                assertTrue(cards.size() <= CratesWindow.TILES);
                int open = CrateDraw.LOOKS.indexOf(crate.id());
                for (CratesWindow.Piece piece : CratesWindow.pieces(open, tabs, cards, offers, 1_234_567)) {
                    if (!fonts.containsKey(piece.font())) {
                        fonts.put(piece.font(), letters(CratesWindow.FONTS + piece.font()));
                    }
                    piece.text()
                            .codePoints()
                            .forEach(
                                    letter -> assertTrue(fonts.get(piece.font()).contains(letter), piece.toString()));
                }
            }
        }
        assertEquals(CrateDraw.LOOKS, CRATES.stream().map(Crate::id).toList());
    }
}
