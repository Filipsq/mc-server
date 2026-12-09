package pl.mchosting.server.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ConfigRepairTest {

    @Test
    void dropsTheLooseHalfOfAWrappedComment() {
        String broken = "points: {}\n"
                + "# Nie wpisuj ręcznie: /hubadmin brama <gra> rog1,\n"
                + " rog2.\n"
                + "gates:\n"
                + "  lowy: wyspy 1 2 3 4 5 6\n";
        String fixed =
                "points: {}\n# Nie wpisuj ręcznie: /hubadmin brama <gra> rog1,\ngates:\n  lowy: wyspy 1 2 3 4 5 6\n";
        assertEquals(fixed, ConfigRepair.withoutLooseLines(broken));
    }

    @Test
    void keepsAValidFileAsItIs() {
        String valid = "# komentarz\nvoid-y: 60\nlist:\n  - a\n  - b\n\ngates: {}\n";
        assertEquals(valid, ConfigRepair.withoutLooseLines(valid));
    }
}
