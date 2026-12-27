package pl.mchosting.server.lowisko;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URL;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Level;
import javax.imageio.ImageIO;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.profile.PlayerTextures;

/**
 * The skins of the players for their doubles ({@link Twin}). They are loaded in the background when somebody comes to the game;
 * until one is here, and for whoever has none, there is the fisherman of our own ({@code resourcepack/lowisko_skin.py}).
 */
final class Skins {

    /** The only place from which the pictures of skins come. */
    private static final String HOST = "textures.minecraft.net";

    private static final Duration PATIENCE = Duration.ofSeconds(8);

    private static final int KEPT = 200;

    private final Plugin plugin;
    private final Skin fisherman;
    private final HttpClient client =
            HttpClient.newBuilder().connectTimeout(PATIENCE).build();

    /** By the address of their picture; only the main thread looks in here. */
    private final Map<String, Skin> known = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Skin> eldest) {
            return size() > KEPT;
        }
    };

    Skins(Plugin plugin) {
        this.plugin = plugin;
        try (InputStream in = Objects.requireNonNull(Skins.class.getResourceAsStream("/rybak.png"))) {
            fisherman = read(in.readAllBytes(), false);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** What the player wears, as far as it is known by now. */
    Skin of(Player player) {
        URL picture = player.getPlayerProfile().getTextures().getSkin();
        return picture == null ? fisherman : known.getOrDefault(picture.toString(), fisherman);
    }

    /** Gets the skin of somebody who may need it soon. */
    void fetch(Player player) {
        PlayerTextures textures = player.getPlayerProfile().getTextures();
        URL picture = textures.getSkin();
        if (picture == null || !HOST.equals(picture.getHost()) || known.containsKey(picture.toString())) {
            return;
        }
        String address = picture.toString();
        boolean slim = textures.getSkinModel() == PlayerTextures.SkinModel.SLIM;
        HttpRequest ask = HttpRequest.newBuilder(URI.create("https://" + HOST + picture.getPath()))
                .timeout(PATIENCE)
                .build();
        client.sendAsync(ask, HttpResponse.BodyHandlers.ofByteArray())
                .thenApply(answer -> {
                    if (answer.statusCode() != 200) {
                        throw new IllegalStateException("HTTP " + answer.statusCode());
                    }
                    return read(answer.body(), slim);
                })
                .whenComplete((skin, problem) -> {
                    if (problem != null) {
                        // They get the fisherman; their next visit tries again.
                        plugin.getLogger()
                                .log(Level.INFO, "Skórki gracza nie da się wczytać: {0}", problem.getMessage());
                    } else if (plugin.isEnabled()) {
                        plugin.getServer().getScheduler().runTask(plugin, () -> known.put(address, skin));
                    }
                });
    }

    /** A skin from a PNG. The oldest ones are only half as high and have one arm and one leg for both sides. */
    static Skin read(byte[] png, boolean slim) {
        BufferedImage image;
        try {
            image = ImageIO.read(new ByteArrayInputStream(png));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        if (image == null
                || image.getWidth() != Skin.SIDE
                || image.getHeight() != Skin.SIDE && image.getHeight() != 32) {
            throw new IllegalArgumentException("not a skin");
        }
        int[] pixels = new int[Skin.SIDE * Skin.SIDE];
        image.getRGB(0, 0, Skin.SIDE, image.getHeight(), pixels, 0, Skin.SIDE);
        if (image.getHeight() == 32) {
            copy(pixels, 0, 16, 16, 48);
            copy(pixels, 40, 16, 32, 48);
        }
        return new Skin(pixels, slim);
    }

    private static void copy(int[] pixels, int fromX, int fromY, int toX, int toY) {
        for (int y = 0; y < 16; y++) {
            System.arraycopy(pixels, (fromY + y) * Skin.SIDE + fromX, pixels, (toY + y) * Skin.SIDE + toX, 16);
        }
    }
}
