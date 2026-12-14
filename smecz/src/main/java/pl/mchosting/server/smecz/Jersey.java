package pl.mchosting.server.smecz;

import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.persistence.PersistentDataType;

record Jersey(int color, int number) {
    static final String SLOT = "smecz_koszulka";
    static final String ID = "smecz.koszulka.personal";
    static final int PRICE = 150;
    private static final NamespacedKey DESIGN = new NamespacedKey("mchosting", "smecz_koszulka");

    enum Shade {
        WHITE("Biel", 0xffffff),
        BLACK("Grafit", 0x303443),
        RED("Karmazyn", 0xe33045),
        BLUE("Kobalt", 0x305bfc),
        MINT("Mięta", 0x36e3b2),
        YELLOW("Złoto", 0xffc635),
        PINK("Róż", 0xff71b8),
        VIOLET("Fiolet", 0x9944ef),
        ORANGE("Mandarynka", 0xff7926),
        GREEN("Limonka", 0x89e348),
        CYAN("Błękit", 0x40c8ff),
        BROWN("Karmel", 0xae703b);
        final String label;
        final int rgb;

        Shade(String label, int rgb) {
            this.label = label;
            this.rgb = rgb;
        }
    }

    Jersey {
        color = Math.floorMod(color, Shade.values().length);
        number = Math.floorMod(number, 100);
    }

    static Jersey read(Player player) {
        int saved = player.getPersistentDataContainer().getOrDefault(DESIGN, PersistentDataType.INTEGER, 7);
        return new Jersey(saved / 100, saved % 100);
    }

    void save(Player player) {
        player.getPersistentDataContainer().set(DESIGN, PersistentDataType.INTEGER, color * 100 + number);
    }

    String label() {
        return Shade.values()[color].label + " #" + (number < 10 ? "0" : "") + number;
    }

    ItemStack item(boolean pack) {
        ItemStack shirt = new ItemStack(Material.LEATHER_CHESTPLATE);
        shirt.editMeta(LeatherArmorMeta.class, meta -> {
            meta.setColor(Color.fromRGB(Shade.values()[color].rgb));
            meta.customName(Text.item("<gold>Koszulka • <white>" + label()));
            if (pack) {
                var equipment = meta.getEquippable();
                equipment.setModel(new NamespacedKey("mchosting", "smecz/koszulka_" + number));
                meta.setEquippable(equipment);
            }
        });
        return shirt;
    }
}
