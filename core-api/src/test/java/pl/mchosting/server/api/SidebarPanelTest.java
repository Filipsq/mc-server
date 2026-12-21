package pl.mchosting.server.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
    void framedRowEndsAtTheRightEdge() {
        assertEquals(
                SidebarPanel.WIDTH - 5 + 5 - SidebarPanel.WIDTH + 5 + 3,
                SidebarPanel.width(SidebarPanel.row("", true)));
    }

    @Test
    void polishThousands() {
        assertEquals("65 278", SidebarPanel.number(65278));
        assertEquals("1 000 000", SidebarPanel.number(1_000_000));
        assertEquals("999", SidebarPanel.number(999));
    }
}
