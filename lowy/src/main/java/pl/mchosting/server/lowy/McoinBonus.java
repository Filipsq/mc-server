package pl.mchosting.server.lowy;

import java.util.Arrays;
import java.util.Optional;

/**
 * Lasting bonuses bought with mcoins (Fiq's decision of 10.12.2026: in the minigames bonuses may be
 * bought for mcoins). They are kept through rebirths. Prices come from {@code skrzynki.yml}, section
 * {@code bonusy}; {@link #defaultPrice()} when the file has none.
 */
enum McoinBonus {
    MONETY_X2("monety-x2", "<gold>Stałe monety ×2", "Zagroda zarabia 2 razy więcej, na zawsze.", 200),
    ZASIEG_X2("zasieg-x2", "<aqua>Stały zasięg ×2", "Trening daje 2 razy więcej zasięgu, na zawsze.", 200),
    SZCZESCIE_X15("szczescie-x1.5", "<yellow>Stałe szczęście ×1,5", "Półtora raza więcej szczęścia, na zawsze.", 150);

    private final String id;
    private final String displayName;
    private final String description;
    /** The multiplier in hundredths (×2 = 200). */
    private final int hundredths;

    McoinBonus(String id, String displayName, String description, int hundredths) {
        this.id = id;
        this.displayName = displayName;
        this.description = description;
        this.hundredths = hundredths;
    }

    /** The name in the shop file. */
    String id() {
        return id;
    }

    /** Name for menus, as MiniMessage. */
    String displayName() {
        return displayName;
    }

    String description() {
        return description;
    }

    int hundredths() {
        return hundredths;
    }

    long defaultPrice() {
        return 300;
    }

    static Optional<McoinBonus> byId(String id) {
        return Arrays.stream(values()).filter(bonus -> bonus.id.equals(id)).findFirst();
    }
}
