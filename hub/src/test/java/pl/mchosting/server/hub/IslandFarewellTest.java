package pl.mchosting.server.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class IslandFarewellTest {

    private static final String CONFIG = """
            # Ustawienia huba
            points:
              spawn:
                ==: org.bukkit.Location
                world: wyspy
                x: 0.5
                y: 101.0
                z: -6.5
                pitch: -12.0
                yaw: 0.0
              aleja:
                ==: org.bukkit.Location
                world: world
                x: 1.0
            void-y: 60
            link:
              panel-url: https://mchosting.pl
              allowed-domains:
                - mchosting.pl
            gates:
              lowy: wyspy -4 101 20 4 104 22
              spleef: world 1 2 3 4 5 6
              smecz: 'wyspy 1 2 3 4 5 6'
            """;

    @Test
    void onlyPlacesOnTheIslandsGo() {
        assertEquals("""
                # Ustawienia huba
                points:
                  aleja:
                    ==: org.bukkit.Location
                    world: world
                    x: 1.0
                void-y: 60
                link:
                  panel-url: https://mchosting.pl
                  allowed-domains:
                    - mchosting.pl
                gates:
                  spleef: world 1 2 3 4 5 6
                """, IslandFarewell.without(CONFIG));
    }

    @Test
    void aConfigWithoutThemStaysTheSame() {
        String cleaned = IslandFarewell.without(CONFIG);
        assertEquals(cleaned, IslandFarewell.without(cleaned));
    }
}
