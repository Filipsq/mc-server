package pl.mchosting.server.kosmetyki;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class EffectSettingsTest {

    private final UUID me = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();

    @Test
    void everyoneSeesEffectsUntilTheyHideThem() {
        EffectSettings settings = new EffectSettings();
        assertTrue(EffectSettings.sees(me, other, settings.hidingOthers()));
        assertTrue(settings.toggle(me));
        assertFalse(EffectSettings.sees(me, other, settings.hidingOthers()));
        assertTrue(EffectSettings.sees(other, me, settings.hidingOthers()));
        assertFalse(settings.toggle(me));
        assertTrue(EffectSettings.sees(me, other, settings.hidingOthers()));
    }

    @Test
    void ownEffectsAreAlwaysSeen() {
        EffectSettings settings = new EffectSettings();
        settings.set(me, true);
        assertTrue(EffectSettings.sees(me, me, settings.hidingOthers()));
    }
}
