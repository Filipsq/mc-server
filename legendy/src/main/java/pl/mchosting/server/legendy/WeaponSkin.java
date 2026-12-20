package pl.mchosting.server.legendy;

/**
 * A cosmetic look for a weapon's effects: it only recolours slashes, trails and bursts. Damage, reach and timing
 * never depend on it.
 */
enum WeaponSkin {
    ZLOTY("zloty", "Złoty blask", 0xFFD24A, 0xFFF6C8),
    SZMARAGD("szmaragd", "Szmaragdowy", 0x3DE08A, 0xC8FFE0),
    ROZANY("rozany", "Różany", 0xFF7AB8, 0xFFE0EE),
    BLEKIT("blekit", "Błękitny", 0x4AB4FF, 0xDCF2FF),
    MROK("mrok", "Mroczny", 0x7A3AD0, 0x1E1430);
    final String id, label;
    final int main, second;

    WeaponSkin(String id, String label, int main, int second) {
        this.id = id;
        this.label = label;
        this.main = main;
        this.second = second;
    }

    /** The skin saved under that id, or null for the weapon's own colours. */
    static WeaponSkin of(String id) {
        for (WeaponSkin skin : values()) if (skin.id.equals(id)) return skin;
        return null;
    }
}
