package pl.mchosting.server.lowy;

import java.math.BigInteger;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntConsumer;
import java.util.random.RandomGenerator;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.title.Title;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * The chest menus of the {@link Machine}s in the walls of the tunnel: choosing animals for the
 * mixer and its drum, the forge of shine and the nursery. The rules are in {@link Mixer},
 * {@link Forge}, {@link Nursery} and {@link Hunter}; this only shows them and takes the clicks.
 */
final class MachineMenus {

    /** Animals on one page: rows 1 to 4, under the window's header. */
    private static final int PAGE = 36;

    private static final int FIRST_ANIMAL = 9;
    /** First slot of the bottom row, for the buttons. */
    private static final int BOTTOM = 45;

    private final Plugin plugin;
    private final HuntGame game;
    private final McoinShop shop;
    private final RandomGenerator random;

    MachineMenus(Plugin plugin, HuntGame game, McoinShop shop, RandomGenerator random) {
        this.plugin = plugin;
        this.game = game;
        this.shop = shop;
        this.random = random;
    }

    /** A click on a machine's room. */
    void open(Player player, Machine.Place place) {
        Optional<Hunter> found = game.hunter(player);
        if (found.isEmpty()) {
            return;
        }
        Hunter hunter = found.get();
        Machine machine = place.machine();
        if (!place.openFor(hunter.farthestZone())) {
            game.denied(player);
            player.sendMessage(Text.text("<red>Ta maszyna działa od krainy <white>"
                    + place.zone().displayName() + "</white>. Trenuj zasięg, aby ją odblokować."));
            return;
        }
        switch (machine) {
            case MIESZALNIK -> mixer(player, hunter, new LinkedHashSet<>(), 0);
            case KUZNIA -> forge(player, hunter, 0);
            case ZLOBEK -> nursery(player, hunter, 0);
        }
    }

    // ---- the mixer ----

    private void mixer(Player player, Hunter hunter, Set<Long> chosen, int page) {
        chosen.removeIf(id -> !hunter.owns(id));
        Menu menu = new Menu(
                WindowGlyphs.ROWS,
                WindowGlyphs.title(
                        player.getServer(),
                        WindowGlyphs.Window.MIESZALNIK,
                        "<dark_purple><b>Mieszalnik</b> <dark_gray>• wybierz zwierzęta"));
        List<OwnedAnimal> animals = hunter.animals();
        int shown = pageOf(animals.size(), page, PAGE);
        for (int i = shown * PAGE; i < animals.size() && i < (shown + 1) * PAGE; i++) {
            OwnedAnimal animal = animals.get(i);
            long id = animal.id();
            boolean in = chosen.contains(id);
            List<String> lore = animalLore(hunter, animal);
            lore.add("");
            lore.add(in ? "<green>✔ W maszynie <gray>(kliknij, aby wyjąć)" : "<yellow>Kliknij, aby wrzucić");
            ItemStack icon = Menus.animalIcon(player.getServer(), animal.specimen(), lore);
            if (in) {
                icon.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
            }
            menu.set(FIRST_ANIMAL + i - shown * PAGE, icon, (clicked, click) -> {
                if (!chosen.remove(id)) {
                    if (chosen.size() >= Mixer.MAX_ANIMALS) {
                        game.denied(clicked);
                    } else {
                        chosen.add(id);
                    }
                }
                mixer(clicked, hunter, chosen, shown);
            });
        }
        List<String> chances = new ArrayList<>();
        chances.add("<gray>Wrzuć od <white>" + Mixer.MIN_ANIMALS + "</white> do <white>" + Mixer.MAX_ANIMALS
                + "</white> zwierząt. Wyjdzie jedno nowe.");
        chances.add("<gray>Liczy się, ile razem zarabiały:");
        for (Mixer.Outcome outcome : Mixer.Outcome.values()) {
            chances.add("<white>" + outcome.percent() + "% szans: "
                    + Text.paint(
                            outcome.color(),
                            "×" + Menus.decimal(outcome.minFactor()) + " do ×" + Menus.decimal(outcome.maxFactor()))
                    + " <gray>tej sumy");
        }
        chances.add("<gray>Wrzucone zwierzęta przepadają.");
        menu.set(BOTTOM, Menus.icon(Material.PAPER, "<yellow>Jak to działa?", chances));
        pageArrows(menu, animals.size(), shown, PAGE, target -> mixer(player, hunter, chosen, target));
        menu.set(
                BOTTOM + 2,
                Menus.icon(Material.BUCKET, "<gray>Wyjmij wszystkie", List.of()),
                (clicked, click) -> mixer(clicked, hunter, new LinkedHashSet<>(), shown));
        List<Specimen> inputs = hunter.specimens(chosen).orElse(List.of());
        List<String> lore = new ArrayList<>();
        lore.add("<gray>W maszynie: <white>" + inputs.size() + "/" + Mixer.MAX_ANIMALS);
        if (!inputs.isEmpty()) {
            lore.add("<gray>Razem zarabiają: <gold>" + Money.format(Mixer.total(inputs)) + " ⛁/s");
            lore.add("<gray>Opłata: " + Text.coins(Mixer.fee(inputs)));
        }
        lore.add("");
        Hunter.MixState state = hunter.canMix(chosen);
        lore.add(
                switch (state) {
                    case READY -> "<yellow>Kliknij, aby zamieszać!";
                    case WRONG_COUNT -> "<red>Wrzuć co najmniej " + Mixer.MIN_ANIMALS + " zwierzęta";
                    case TOO_POOR -> "<red>Za mało monet na opłatę";
                    case MISSING -> "<red>Wybierz zwierzęta jeszcze raz";
                });
        ItemStack mix = Menus.icon(Material.DRAGON_BREATH, "<light_purple><b>Mieszaj!", lore);
        mix.setAmount(Math.max(1, inputs.size()));
        menu.set(BOTTOM + 4, mix, (clicked, click) -> {
            List<Specimen> put = hunter.specimens(chosen).orElse(List.of());
            Optional<Mixer.Result> result = hunter.mix(chosen, random);
            if (result.isEmpty()) {
                game.denied(clicked);
                mixer(clicked, hunter, chosen, shown);
                return;
            }
            game.refreshPen(clicked, hunter);
            new Drum(clicked, hunter, put, result.get()).start();
        });
        menu.set(BOTTOM + 8, close(), (clicked, click) -> clicked.closeInventory());
        menu.open(player);
    }

    private static final int SCALE_MARKER_ROW = 9;
    private static final int SCALE_ROW = 18;
    private static final int RESULT_BEFORE = 29;
    private static final int RESULT_ANIMAL = 31;
    private static final int RESULT_AFTER = 33;

    private static final Material[] SCALE_PANES = {
        Material.RED_STAINED_GLASS_PANE,
        Material.RED_STAINED_GLASS_PANE,
        Material.ORANGE_STAINED_GLASS_PANE,
        Material.YELLOW_STAINED_GLASS_PANE,
        Material.YELLOW_STAINED_GLASS_PANE,
        Material.LIME_STAINED_GLASS_PANE,
        Material.LIME_STAINED_GLASS_PANE,
        Material.GREEN_STAINED_GLASS_PANE,
        Material.MAGENTA_STAINED_GLASS_PANE
    };

    /** "×1,5", and "×5+" for the last step. */
    private static String scaleLabel(int step) {
        return "×" + Menus.decimal(Mixer.SCALE[step]) + (step == Mixer.SCALE.length - 1 ? "+" : "");
    }

    /** "2× więcej", "1,5× mniej" or "prawie tyle samo": the new income against the old in plain words. */
    static String compared(double ratio) {
        if (ratio >= 1.05) {
            return Menus.decimal(Math.round(ratio * 10) / 10.0) + "× więcej";
        }
        if (ratio <= 0.95) {
            return Menus.decimal(Math.round(10 / ratio) / 10.0) + "× mniej";
        }
        return "prawie tyle samo";
    }

    /**
     * The mixer's result on the whole window: a marker runs over a scale from "×0,4" to "×5+" and
     * stops where the new animal's income stands against what went in; under it the old income,
     * the new animal and its income. Numbers instead of words, so nothing has to be read closely.
     */
    private final class Drum {

        private final Player player;
        private final Hunter hunter;
        private final Mixer.Result result;
        private final BigInteger before;
        private final int inputs;
        private final double ratio;
        private final boolean pack;
        private final Menu menu;
        /** Where the marker is at each step: right, back left and right again to the result. */
        private final List<Integer> path = new ArrayList<>();

        private int step;
        private boolean done;

        Drum(Player player, Hunter hunter, List<Specimen> inputs, Mixer.Result result) {
            this.player = player;
            this.hunter = hunter;
            this.result = result;
            this.before = Mixer.total(inputs);
            this.inputs = inputs.size();
            this.ratio = Mixer.ratio(inputs, result.specimen());
            this.pack = BookGlyphs.packActive(player.getServer());
            this.menu = new Menu(
                    WindowGlyphs.ROWS,
                    WindowGlyphs.title(
                            player.getServer(),
                            WindowGlyphs.Window.MIESZALNIK_WYNIK,
                            "<dark_purple><b>Mieszalnik</b> <dark_gray>• ile zarabia nowe?"));
            int last = Mixer.SCALE.length - 1;
            int target = Mixer.scaleStep(ratio);
            for (int i = 0; i <= last; i++) {
                path.add(i);
            }
            for (int i = last - 1; i >= 0; i--) {
                path.add(i);
            }
            for (int i = 1; i <= target; i++) {
                path.add(i);
            }
        }

        void start() {
            ItemStack was = Menus.icon(
                    Material.BUNDLE,
                    "<gray>Wrzucone: <white>" + inputs + " zwierząt",
                    List.of("<gray>Razem zarabiały <gold>" + Money.format(before) + " ⛁/s"));
            was.setAmount(inputs);
            menu.set(RESULT_BEFORE, was);
            menu.set(
                    RESULT_ANIMAL,
                    Menus.icon(
                            Material.GRAY_STAINED_GLASS_PANE, "<gray>?", List.of("<gray>Maszyna jeszcze miesza...")));
            // Closing the menu early only skips the show: the animal is the hunter's already.
            menu.onClose(closer -> finish());
            draw();
            menu.open(player);
            next();
        }

        private void next() {
            // The marker slows down towards the end.
            long delay = 2 + Math.max(0, step - (path.size() - 10)) / 2;
            plugin.getServer().getScheduler().runTaskLater(plugin, this::turn, delay);
        }

        private void turn() {
            if (done || !player.isOnline()) {
                return;
            }
            step++;
            draw();
            player.playSound(Sound.sound(
                    Key.key("block.note_block.hat"), Sound.Source.MASTER, 0.7f, 0.7f + 0.14f * path.get(step)));
            if (step >= path.size() - 1) {
                plugin.getServer().getScheduler().runTaskLater(plugin, this::finish, 12L);
            } else {
                next();
            }
        }

        private void draw() {
            int at = path.get(Math.min(step, path.size() - 1));
            for (int i = 0; i < Mixer.SCALE.length; i++) {
                menu.set(
                        SCALE_MARKER_ROW + i,
                        i == at ? Menus.icon(Material.HOPPER, "<yellow>▼ " + scaleLabel(i), List.of()) : null);
                if (!pack) {
                    // Without the pack's picture of the scale, panes stand in for it.
                    menu.set(SCALE_ROW + i, Menus.icon(SCALE_PANES[i], "<white>" + scaleLabel(i), List.of()));
                }
            }
        }

        private void finish() {
            if (done) {
                return;
            }
            done = true;
            step = path.size() - 1;
            Specimen specimen = result.specimen();
            String animal = Text.paint(specimen.finish().color(), specimen.displayName());
            String color = ratio >= 1.05 ? "<green>" : ratio <= 0.95 ? "<red>" : "<yellow>";
            String headline = color + "<b>" + compared(ratio) + (ratio >= 1.05 ? "!" : "") + "</b>";
            String numbers =
                    "<gray>" + Money.format(before) + " ⛁/s <white>→ <gold>" + Money.format(specimen.income()) + " ⛁/s";
            player.sendMessage(Text.text("<light_purple>Mieszalnik:</light_purple> " + numbers
                    + " <dark_gray>•</dark_gray> " + headline + " <dark_gray>•</dark_gray> " + animal));
            player.showTitle(Title.title(
                    Text.text(headline),
                    Text.text(numbers),
                    Title.Times.times(Duration.ofMillis(100), Duration.ofMillis(2600), Duration.ofMillis(400))));
            boolean good = ratio >= 1.05;
            boolean jackpot = result.outcome() == Mixer.Outcome.JACKPOT;
            player.playSound(Sound.sound(
                    Key.key(
                            jackpot
                                    ? "ui.toast.challenge_complete"
                                    : good ? "entity.player.levelup" : "block.brewing_stand.brew"),
                    Sound.Source.MASTER,
                    0.9f,
                    ratio <= 0.95 ? 0.7f : 1.1f));
            burst(player, Machine.MIESZALNIK, good ? Particle.TOTEM_OF_UNDYING : Particle.WITCH, good ? 90 : 40);
            if (jackpot) {
                game.announce(Text.text(
                        "<light_purple>✦</light_purple> <white><player></white> <gray>trafił(a)"
                                + " </gray><rainbow><b>JACKPOT</b></rainbow><gray> w Mieszalniku: </gray>" + animal
                                + " <gray>(" + compared(ratio) + ")!",
                        Placeholder.unparsed("player", player.getName())));
            }
            if (!player.isOnline()
                    || player.getOpenInventory().getTopInventory().getHolder(false) != menu) {
                return;
            }
            draw();
            ItemStack icon = Menus.animalIcon(
                    player.getServer(), specimen, List.of("<gold>+" + Money.format(specimen.income()) + " ⛁/s"));
            icon.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
            menu.set(RESULT_ANIMAL, icon);
            menu.set(
                    RESULT_AFTER,
                    Menus.icon(
                            good
                                    ? Material.EMERALD_BLOCK
                                    : ratio <= 0.95 ? Material.REDSTONE_BLOCK : Material.GOLD_BLOCK,
                            "<gold>" + Money.format(specimen.income()) + " ⛁/s",
                            List.of(headline, "<gray>Było: " + Money.format(before) + " ⛁/s")));
            menu.set(
                    BOTTOM + 4,
                    Menus.icon(Material.DRAGON_BREATH, "<light_purple><b>Mieszaj dalej", List.of("<yellow>Kliknij")),
                    (clicked, click) -> mixer(clicked, hunter, new LinkedHashSet<>(), 0));
            menu.set(BOTTOM + 8, close(), (clicked, click) -> clicked.closeInventory());
        }
    }

    // ---- the forge of shine ----

    private void forge(Player player, Hunter hunter, int page) {
        Menu menu = new Menu(
                WindowGlyphs.ROWS,
                WindowGlyphs.title(
                        player.getServer(),
                        WindowGlyphs.Window.KUZNIA,
                        "<gold><b>Kuźnia blasku</b> <dark_gray>• wybierz zwierzę"));
        List<OwnedAnimal> animals = hunter.animals();
        int shown = pageOf(animals.size(), page, PAGE);
        for (int i = shown * PAGE; i < animals.size() && i < (shown + 1) * PAGE; i++) {
            OwnedAnimal animal = animals.get(i);
            long id = animal.id();
            int slot = FIRST_ANIMAL + i - shown * PAGE;
            List<String> lore = animalLore(hunter, animal);
            lore.add("");
            Optional<Specimen> upgraded = Forge.upgraded(animal.specimen());
            if (upgraded.isEmpty()) {
                lore.add("<green>Ma już najlepsze umaszczenie.");
                menu.set(slot, Menus.animalIcon(player.getServer(), animal.specimen(), lore));
                continue;
            }
            Specimen better = upgraded.get();
            lore.add("<gray>Po kuźni: " + Text.paint(better.finish().color(), better.displayName()));
            lore.add("<gray>Zarobek: <gold>+" + Money.format(better.income()) + " ⛁/s");
            lore.add("");
            lore.add("<yellow>Kliknij, aby położyć na kowadle");
            menu.set(
                    slot,
                    Menus.animalIcon(player.getServer(), animal.specimen(), lore),
                    (clicked, click) -> anvil(clicked, hunter, id, shown));
        }
        menu.set(
                BOTTOM,
                Menus.icon(
                        Material.PAPER,
                        "<yellow>Jak to działa?",
                        List.of(
                                "<gray>Kuźnia podnosi umaszczenie zwierzęcia",
                                "<gray>o jeden poziom, np. Złote na Rubinowe.",
                                "<gray>Za <aqua>mcoiny</aqua> udaje się zawsze.",
                                "<gray>Za monety ⛁ jest " + Forge.COIN_CHANCE_PERCENT + "% szans;",
                                "<gray>przy porażce przepadają tylko monety.")));
        pageArrows(menu, animals.size(), shown, PAGE, target -> forge(player, hunter, target));
        menu.set(BOTTOM + 8, close(), (clicked, click) -> clicked.closeInventory());
        menu.open(player);
    }

    private static final int ANVIL_BEFORE = 20;
    private static final int ANVIL_HAMMER = 13;
    private static final int ANVIL_BLOCK = 22;
    private static final int ANVIL_AFTER = 24;
    private static final int ANVIL_MCOINS = 38;
    private static final int ANVIL_COINS = 40;
    private static final int ANVIL_BACK = 42;
    /** Blows of the hammer before the animal is ready, and the ticks between its ups and downs. */
    private static final int HAMMER_BLOWS = 3;

    private static final long HAMMER_TICKS = 7;

    /**
     * The anvil: the animal as it is on the left, as it will be on the right, and the two ways to
     * pay under them. Mcoins are real money, so they are never taken by the click in the list.
     */
    private void anvil(Player player, Hunter hunter, long id, int page) {
        Optional<Specimen> upgraded = hunter.forgeable(id);
        Optional<Specimen> current = hunter.specimens(List.of(id)).map(found -> found.get(0));
        if (upgraded.isEmpty() || current.isEmpty()) {
            forge(player, hunter, page);
            return;
        }
        Specimen before = current.get();
        Specimen better = upgraded.get();
        long price = shop.config().forgePrices().of(better.finish());
        Menu menu = new Menu(
                WindowGlyphs.ROWS,
                WindowGlyphs.title(
                        player.getServer(),
                        WindowGlyphs.Window.KUZNIA_MLOT,
                        "<gold><b>Kuźnia blasku</b> <dark_gray>• przed i po"));
        menu.set(
                ANVIL_BEFORE,
                Menus.animalIcon(
                        player.getServer(),
                        before,
                        List.of("<gray>Tak wygląda teraz.", "<gold>+" + Money.format(before.income()) + " ⛁/s")));
        menu.set(ANVIL_HAMMER, hammer(false));
        menu.set(
                ANVIL_BLOCK,
                Menus.icon(Material.ANVIL, "<gold>Kowadło", List.of("<gray>Wybierz poniżej, czym płacisz.")));
        ItemStack after = Menus.animalIcon(
                player.getServer(),
                better,
                List.of("<gray>Tak będzie wyglądać po kuźni.", "<gold>+" + Money.format(better.income()) + " ⛁/s"));
        after.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
        menu.set(ANVIL_AFTER, after);
        menu.set(
                ANVIL_MCOINS,
                Menus.icon(
                        Material.EMERALD,
                        "<aqua><b>Ulepsz za " + Text.number(price) + " mcoin",
                        List.of("<green>Zawsze się udaje.", "", "<yellow>Kliknij, aby kuć")),
                (clicked, click) -> {
                    // The animal may be gone meanwhile (a trade): nothing is paid then.
                    if (hunter.forgeable(id).isEmpty() || !shop.pay(clicked, price)) {
                        anvil(clicked, hunter, id, page);
                        return;
                    }
                    hunter.forge(id);
                    game.saveNow(clicked);
                    new Hammering(clicked, hunter, menu, id, page, before, Optional.of(better)).start();
                });
        menu.set(
                ANVIL_COINS,
                Menus.icon(
                        Material.GOLD_NUGGET,
                        "<gold><b>Spróbuj za " + Money.format(Forge.coinPrice(better)) + " ⛁",
                        List.of(
                                "<gray>Szansa: <white>" + Forge.COIN_CHANCE_PERCENT + "%",
                                "<gray>Przy porażce przepadają tylko monety.",
                                "",
                                "<yellow>Kliknij, aby kuć")),
                (clicked, click) -> {
                    switch (hunter.forgeWithCoins(id, random)) {
                        case UPGRADED ->
                            new Hammering(clicked, hunter, menu, id, page, before, Optional.of(better)).start();
                        case FAILED -> new Hammering(clicked, hunter, menu, id, page, before, Optional.empty()).start();
                        case TOO_POOR -> {
                            game.denied(clicked);
                            clicked.sendMessage(Text.text("<red>Masz za mało monet na próbę w kuźni."));
                        }
                        case NOTHING -> forge(clicked, hunter, page);
                    }
                });
        menu.set(
                ANVIL_BACK,
                Menus.icon(Material.ARROW, "<gray>Wróć do listy", List.of()),
                (clicked, click) -> forge(clicked, hunter, page));
        menu.open(player);
    }

    private static ItemStack hammer(boolean striking) {
        ItemStack hammer = Menus.icon(Material.MACE, "<gold>Młot kowalski", List.of());
        if (striking) {
            hammer.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
        }
        return hammer;
    }

    /**
     * The hammer beats the anvil a few times before the result shows. The coat (and the payment)
     * is settled before it starts: closing the menu only skips the show.
     */
    private final class Hammering {

        private final Player player;
        private final Hunter hunter;
        private final Menu menu;
        private final long id;
        private final int page;
        private final Specimen before;
        /** The upgraded animal, empty when the try failed. */
        private final Optional<Specimen> result;

        private int beat;
        private boolean done;

        Hammering(
                Player player,
                Hunter hunter,
                Menu menu,
                long id,
                int page,
                Specimen before,
                Optional<Specimen> result) {
            this.player = player;
            this.hunter = hunter;
            this.menu = menu;
            this.id = id;
            this.page = page;
            this.before = before;
            this.result = result;
        }

        void start() {
            game.refreshPen(player, hunter);
            for (int slot : new int[] {ANVIL_MCOINS, ANVIL_COINS, ANVIL_BACK}) {
                menu.set(slot, null, (clicked, click) -> {});
            }
            menu.set(
                    ANVIL_AFTER,
                    Menus.icon(Material.GRAY_STAINED_GLASS_PANE, "<gray>?", List.of("<gray>Młot jeszcze bije...")));
            menu.onClose(closer -> finish());
            plugin.getServer().getScheduler().runTaskLater(plugin, this::beat, HAMMER_TICKS);
        }

        private void beat() {
            if (done || !player.isOnline()) {
                return;
            }
            boolean down = beat % 2 == 0;
            menu.set(ANVIL_HAMMER, down ? null : hammer(false));
            menu.set(ANVIL_BLOCK, down ? hammer(true) : Menus.icon(Material.ANVIL, "<gold>Kowadło", List.of()));
            if (down) {
                player.playSound(
                        Sound.sound(Key.key("block.anvil.land"), Sound.Source.MASTER, 0.7f, 0.9f + 0.15f * (beat / 2)));
                burst(player, Machine.KUZNIA, Particle.CRIT, 25);
                burst(player, Machine.KUZNIA, Particle.LAVA, 6);
            }
            beat++;
            if (beat >= HAMMER_BLOWS * 2) {
                plugin.getServer().getScheduler().runTaskLater(plugin, this::finish, HAMMER_TICKS);
            } else {
                plugin.getServer().getScheduler().runTaskLater(plugin, this::beat, HAMMER_TICKS);
            }
        }

        private void finish() {
            if (done) {
                return;
            }
            done = true;
            boolean open = player.isOnline()
                    && player.getOpenInventory().getTopInventory().getHolder(false) == menu;
            String was = Text.paint(before.finish().color(), before.displayName());
            if (result.isPresent()) {
                Specimen specimen = result.get();
                String now = Text.paint(specimen.finish().color(), specimen.displayName());
                player.playSound(Sound.sound(Key.key("block.anvil.use"), Sound.Source.MASTER, 0.8f, 1.2f));
                player.playSound(Sound.sound(Key.key("entity.player.levelup"), Sound.Source.MASTER, 0.7f, 1.4f));
                player.sendMessage(Text.text("<gold>Kuźnia blasku:</gold> <green>udało się!</green> " + was
                        + " <gray>→</gray> " + now + " <gold>(+" + Money.format(specimen.income()) + " ⛁/s)"));
                player.showTitle(Title.title(
                        Text.text("<gold><b>Udało się!"),
                        Text.text(now),
                        Title.Times.times(Duration.ofMillis(100), Duration.ofMillis(1800), Duration.ofMillis(400))));
                burst(player, Machine.KUZNIA, Particle.FLAME, 60);
                burst(player, Machine.KUZNIA, Particle.END_ROD, 30);
            } else {
                player.playSound(Sound.sound(Key.key("block.anvil.destroy"), Sound.Source.MASTER, 0.6f, 0.7f));
                player.sendMessage(Text.text("<gold>Kuźnia blasku:</gold> <red>nie udało się.</red> " + was
                        + " <gray>zostaje bez zmian, przepadły tylko monety."));
                burst(player, Machine.KUZNIA, Particle.LARGE_SMOKE, 40);
            }
            if (!open) {
                return;
            }
            menu.set(ANVIL_HAMMER, hammer(false));
            menu.set(ANVIL_BLOCK, Menus.icon(Material.ANVIL, "<gold>Kowadło", List.of()));
            if (result.isPresent()) {
                Specimen specimen = result.get();
                menu.set(
                        ANVIL_BEFORE,
                        Menus.animalIcon(player.getServer(), before, List.of("<gray>Tak wyglądało przed kuźnią.")));
                ItemStack after = Menus.animalIcon(
                        player.getServer(),
                        specimen,
                        List.of("<green>Gotowe!", "<gold>+" + Money.format(specimen.income()) + " ⛁/s"));
                after.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
                menu.set(ANVIL_AFTER, after);
            } else {
                menu.set(
                        ANVIL_AFTER,
                        Menus.icon(
                                Material.BARRIER,
                                "<red>Nie udało się",
                                List.of("<gray>Zwierzę zostaje takie, jak było.")));
            }
            if (hunter.forgeable(id).isPresent()) {
                menu.set(
                        ANVIL_COINS,
                        Menus.icon(
                                Material.MACE,
                                result.isPresent() ? "<gold>Kuj dalej" : "<gold>Spróbuj jeszcze raz",
                                List.of("<yellow>Kliknij")),
                        (clicked, click) -> anvil(clicked, hunter, id, page));
            }
            menu.set(
                    ANVIL_BACK,
                    Menus.icon(Material.ARROW, "<gray>Wróć do listy", List.of()),
                    (clicked, click) -> forge(clicked, hunter, page));
        }
    }

    // ---- the nursery ----

    private static final int[] NURSERY_PLACES = {11, 13, 15};
    /** Animals on one page of the nursery: three rows under its places. */
    private static final int NURSERY_PAGE = 27;

    private void nursery(Player player, Hunter hunter, int page) {
        Menu menu = new Menu(
                WindowGlyphs.ROWS,
                WindowGlyphs.title(
                        player.getServer(),
                        WindowGlyphs.Window.ZLOBEK,
                        "<dark_green><b>Żłobek</b> <dark_gray>• zostaw zwierzę"));
        long now = System.currentTimeMillis();
        List<OwnedAnimal> animals = hunter.animals();
        int shown = pageOf(animals.size(), page, NURSERY_PAGE);
        List<Nursery.Guest> guests = hunter.nursery();
        for (int place = 0; place < NURSERY_PLACES.length; place++) {
            int slot = NURSERY_PLACES[place];
            if (place < guests.size()) {
                Nursery.Guest guest = guests.get(place);
                boolean ready = guest.ready(now);
                List<String> lore = new ArrayList<>();
                lore.add("<gray>Szansa, że urośnie: <white>" + guest.stay().growPercent() + "%");
                if (ready) {
                    lore.add("<green>Gotowe!");
                    lore.add("");
                    lore.add("<yellow>Kliknij, aby odebrać");
                } else {
                    lore.add("<gray>Zostało: <white>" + clock(guest.secondsLeft(now)));
                    lore.add("");
                    lore.add("<yellow>Shift + klik: odbierz wcześniej <gray>(nie urośnie)");
                }
                ItemStack icon = Menus.animalIcon(player.getServer(), guest.specimen(), lore);
                if (ready) {
                    icon.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
                }
                int index = place;
                menu.set(slot, icon, (clicked, click) -> {
                    if (guest.ready(System.currentTimeMillis()) || click.isShiftClick()) {
                        pickUp(clicked, hunter, index, guest);
                    }
                    nursery(clicked, hunter, shown);
                });
            } else if (place < hunter.nurseryPlaces()) {
                menu.set(
                        slot,
                        Menus.icon(
                                Material.LIME_STAINED_GLASS_PANE,
                                "<green>Wolne miejsce",
                                List.of("<gray>Kliknij zwierzę poniżej, aby je tu zostawić.")));
            } else {
                menu.set(
                        slot,
                        Menus.icon(
                                Material.GRAY_STAINED_GLASS_PANE,
                                "<gray>Miejsce zablokowane",
                                List.of(
                                        "<gray>Kup „" + RebirthPerk.ZLOBEK.displayName() + "”",
                                        "<gray>u Bankiera za punkty odrodzenia.")));
            }
        }
        for (int i = shown * NURSERY_PAGE; i < animals.size() && i < (shown + 1) * NURSERY_PAGE; i++) {
            OwnedAnimal animal = animals.get(i);
            long id = animal.id();
            int slot = FIRST_ANIMAL + 9 + i - shown * NURSERY_PAGE;
            List<String> lore = animalLore(hunter, animal);
            lore.add("");
            Optional<Specimen> grown = Nursery.grown(animal.specimen());
            if (grown.isEmpty()) {
                lore.add("<green>Większe już nie urośnie.");
                menu.set(slot, Menus.animalIcon(player.getServer(), animal.specimen(), lore));
                continue;
            }
            lore.add("<gray>Może urosnąć na: "
                    + Text.paint(grown.get().finish().color(), grown.get().displayName()));
            lore.add("<yellow>Kliknij, aby zostawić w żłobku");
            menu.set(slot, Menus.animalIcon(player.getServer(), animal.specimen(), lore), (clicked, click) -> {
                if (hunter.nursery().size() >= hunter.nurseryPlaces()) {
                    game.denied(clicked);
                    clicked.sendMessage(Text.text("<red>W żłobku nie ma wolnego miejsca."));
                    return;
                }
                chooseStay(clicked, hunter, id, shown);
            });
        }
        List<String> help = new ArrayList<>();
        help.add("<gray>Zostaw zwierzę na kilka godzin.");
        help.add("<gray>W tym czasie nie zarabia w zagrodzie,");
        help.add("<gray>ale może wrócić o rozmiar większe:");
        for (Nursery.Stay stay : Nursery.Stay.values()) {
            help.add("<white>" + stay.hours() + " h <gray>→ <white>" + stay.growPercent() + "% szans");
        }
        help.add("<gray>Czas leci też, gdy nie ma Cię na serwerze.");
        menu.set(BOTTOM, Menus.icon(Material.PAPER, "<yellow>Jak to działa?", help));
        pageArrows(menu, animals.size(), shown, NURSERY_PAGE, target -> nursery(player, hunter, target));
        menu.set(BOTTOM + 8, close(), (clicked, click) -> clicked.closeInventory());
        menu.open(player);
    }

    private void chooseStay(Player player, Hunter hunter, long id, int page) {
        Menu menu = new Menu(
                WindowGlyphs.ROWS,
                WindowGlyphs.title(
                        player.getServer(),
                        WindowGlyphs.Window.ZLOBEK_CZAS,
                        "<dark_green><b>Żłobek</b> <dark_gray>• na jak długo?"));
        hunter.specimens(List.of(id))
                .map(found -> found.get(0))
                .ifPresent(specimen -> menu.set(
                        13,
                        Menus.animalIcon(
                                player.getServer(),
                                specimen,
                                List.of("<gray>Może urosnąć na: "
                                        + Nursery.grown(specimen)
                                                .map(grown -> Text.paint(
                                                        grown.finish().color(), grown.displayName()))
                                                .orElse("<gray>—")))));
        int[] slots = {29, 31, 33};
        Nursery.Stay[] stays = Nursery.Stay.values();
        for (int i = 0; i < stays.length; i++) {
            Nursery.Stay stay = stays[i];
            ItemStack icon = Menus.icon(
                    Material.CLOCK,
                    "<green><b>" + stay.hours() + " h",
                    List.of(
                            "<gray>Szansa, że urośnie: <white>" + stay.growPercent() + "%",
                            "",
                            "<yellow>Kliknij, aby zostawić"));
            icon.setAmount(stay.hours());
            menu.set(slots[i], icon, (clicked, click) -> {
                switch (hunter.leaveInNursery(id, stay, System.currentTimeMillis())) {
                    case LEFT -> {
                        game.bought(clicked);
                        game.refreshPen(clicked, hunter);
                        clicked.sendMessage(Text.text("<green>Zwierzę zostaje w żłobku na <white>" + stay.hours()
                                + " h</white>. <gray>Wróć po nie do maszyny w tunelu."));
                        burst(clicked, Machine.ZLOBEK, Particle.HEART, 12);
                    }
                    case FULL -> {
                        game.denied(clicked);
                        clicked.sendMessage(Text.text("<red>W żłobku nie ma wolnego miejsca."));
                    }
                    case TOO_BIG, MISSING -> game.denied(clicked);
                }
                nursery(clicked, hunter, page);
            });
        }
        menu.set(
                49,
                Menus.icon(Material.ARROW, "<gray>Wróć", List.of()),
                (clicked, click) -> nursery(clicked, hunter, page));
        menu.open(player);
    }

    private void pickUp(Player player, Hunter hunter, int place, Nursery.Guest guest) {
        // The same guest must still be there: the menu may be older than the nursery.
        List<Nursery.Guest> guests = hunter.nursery();
        if (place >= guests.size() || !guests.get(place).equals(guest)) {
            return;
        }
        Optional<Specimen> back = hunter.pickUpFromNursery(place, System.currentTimeMillis(), random);
        if (back.isEmpty()) {
            game.denied(player);
            player.sendMessage(Text.text("<red>Nie masz miejsca na zwierzę. Sprzedaj inne i wróć."));
            return;
        }
        Specimen specimen = back.get();
        game.refreshPen(player, hunter);
        boolean grew = specimen.size() != guest.specimen().size();
        String animal = Text.paint(specimen.finish().color(), specimen.displayName());
        if (grew) {
            player.playSound(Sound.sound(Key.key("entity.player.levelup"), Sound.Source.MASTER, 0.9f, 1.2f));
            player.sendMessage(Text.text("<green>Żłobek: urosło! <gray>Teraz to " + animal + " <gold>(+"
                    + Money.format(specimen.income()) + " ⛁/s)"));
            burst(player, Machine.ZLOBEK, Particle.HAPPY_VILLAGER, 60);
        } else {
            game.bought(player);
            player.sendMessage(Text.text("<gray>Żłobek: " + animal + " <gray>wraca bez zmian."));
        }
    }

    // ---- shared ----

    private static List<String> animalLore(Hunter hunter, OwnedAnimal animal) {
        Specimen specimen = animal.specimen();
        Rarity rarity = specimen.rarity();
        List<String> lore = new ArrayList<>();
        lore.add(Text.paint(rarity.color(), rarity.displayName())
                + (specimen.odds() > 1 ? " <dark_gray>• 1 na " + Text.number(specimen.odds()) : ""));
        lore.add("<gold>+" + Money.format(specimen.income()) + " ⛁/s");
        lore.add(
                animal.placed()
                        ? "<green>W zagrodzie"
                        : hunter.inTeam(animal.id()) ? "<light_purple>W drużynie" : "<gray>Poza zagrodą");
        return lore;
    }

    /** "3 h 12 min", "45 min", "mniej niż minuta". */
    static String clock(long seconds) {
        long minutes = seconds / 60;
        if (minutes < 1) {
            return "mniej niż minuta";
        }
        return minutes >= 60 ? minutes / 60 + " h " + minutes % 60 + " min" : minutes + " min";
    }

    private void burst(Player player, Machine machine, Particle particle, int count) {
        Optional<Location> center = game.machineCenter(player, machine);
        center.ifPresent(at -> at.getWorld().spawnParticle(particle, at.add(0, 3.5, 0), count, 1.0, 1.2, 1.0, 0.05));
    }

    /** The page to show: {@code wanted} kept within the pages {@code count} animals need. */
    private static int pageOf(int count, int wanted, int perPage) {
        return Math.clamp(wanted, 0, Math.max(0, (count - 1) / perPage));
    }

    /** Arrows to the previous and next page of animals, where there is one. */
    private static void pageArrows(Menu menu, int count, int page, int perPage, IntConsumer open) {
        int last = Math.max(0, (count - 1) / perPage);
        if (page > 0) {
            menu.set(
                    BOTTOM + 1,
                    Menus.icon(Material.ARROW, "<yellow>◀ Poprzednia strona", List.of()),
                    (clicked, click) -> open.accept(page - 1));
        }
        if (page < last) {
            menu.set(
                    BOTTOM + 7,
                    Menus.icon(Material.ARROW, "<yellow>Następna strona ▶", List.of()),
                    (clicked, click) -> open.accept(page + 1));
        }
    }

    private static ItemStack close() {
        return Menus.icon(Material.BARRIER, "<red>Zamknij", List.of());
    }
}
