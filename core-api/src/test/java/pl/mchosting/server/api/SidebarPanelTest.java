package pl.mchosting.server.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class SidebarPanelTest {

    @Test
    void wideSlicesAddUpToTheFrame() {
        for (SidebarPanel.Banner banner : SidebarPanel.Banner.values()) {
            assertEquals(SidebarPanel.WIDTH, SidebarPanel.width(SidebarPanel.title(banner, true)));
        }
        assertEquals(SidebarPanel.WIDTH, SidebarPanel.width(SidebarPanel.divider(true)));
        assertEquals(SidebarPanel.WIDTH, SidebarPanel.width(SidebarPanel.bottom(true)));
        assertEquals(101, SidebarPanel.width(SidebarPanel.bar(0.4, true)));
    }

    @Test
    void framedTextStartsAfterTheLeftEdge() {
        assertEquals(8, SidebarPanel.width(SidebarPanel.row("", true)));
    }

    /** The pack's letters are the ones the code spaces, and each is as wide as the code thinks. */
    @Test
    void lettersMatchThePack() throws IOException {
        Path pack = Path.of("../resourcepack/pack/assets/mchosting");
        assertEquals(SidebarPanel.LETTERS.length(), SidebarPanel.STEPS.length());
        BufferedImage sheet =
                ImageIO.read(pack.resolve("textures/font/panel/litery.png").toFile());
        for (int i = 0; i < SidebarPanel.LETTERS.length(); i++) {
            int right = 0;
            for (int x = 0; x < 43; x++) {
                for (int y = 0; y < 52; y++) {
                    if (sheet.getRGB(i % 16 * 44 + x, i / 16 * 52 + y) >>> 24 > 128) {
                        right = x + 1;
                    }
                }
            }
            double step = (SidebarPanel.STEPS.charAt(i) - 'A') / 2.0;
            assertEquals(step + 1, right / 4.0, 1.1, "letter " + SidebarPanel.LETTERS.charAt(i));
        }
        String font = Files.readString(pack.resolve("font/panel.json"));
        assertTrue(font.contains(SidebarPanel.LETTERS.substring(0, 16)), "same order of letters");
        assertTrue(font.contains(SidebarPanel.LETTERS.substring(64, 80)), "same order of letters");
    }

    @Test
    void polishThousands() {
        assertEquals("65 278", SidebarPanel.number(65278));
        assertEquals("1 000 000", SidebarPanel.number(1_000_000));
        assertEquals("999", SidebarPanel.number(999));
    }
}
