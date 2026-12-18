package pl.mchosting.server.lowy;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.title.Title;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * The chest menus of the {@link Machine}s in the walls of the tunnel: choosing animals for the
 * mixer and its drum, the forge of shine and the nursery. The rules are in {@link Mixer},
 * {@link Forge}, {@link Nursery} and {@link Hunter}; this only shows them and takes the clicks.
 */
final class MachineMenus {

    /** Animal slots of the big menus: five rows. */
    private static final int ANIMAL_SLOTS = 45;
    /** Steps of the mixer's drum before it stops. */
    private static final int DRUM_STEPS = 26;
    /** The drum's row and the slot under its pointer. */
    private static final int DRUM_ROW_START = 9;

    private static final int DRUM_CENTER = 13;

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
    void open(Player player, Machine machine) {
        Optional<Hunter> found = game.hunter(player);
        if (found.isEmpty()) {
            return;
        }
        Hunter hunter = found.get();
        if (!machine.openFor(hunter.farthestZone())) {
            game.denied(player);
            player.sendMessage(Text.text("<red>Ta maszyna działa od krainy <white>"
                    + machine.zone().displayName() + "</white>. Trenuj zasięg, aby ją odblokować."));
            return;
        }
        switch (machine) {
            case MIESZALNIK -> mixer(player, hunter, new LinkedHashSet<>());
            case KUZNIA -> forge(player, hunter);
            case ZLOBEK -> nursery(player, hunter);
        }
    }

    // ---- the mixer ----

    private void mixer(Player player, Hunter hunter, Set<Long> chosen) {
        chosen.removeIf(id -> !hunter.owns(id));
        Menu menu = new Menu(6, Text.text("<dark_purple><b>Mieszalnik</b> <dark_gray>• wybierz zwierzęta"));
        List<OwnedAnimal> animals = hunter.animals();
        for (int i = 0; i < animals.size() && i < ANIMAL_SLOTS; i++) {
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
            menu.set(i, icon, (clicked, click) -> {
                if (!chosen.remove(id)) {
                    if (chosen.size() >= Mixer.MAX_ANIMALS) {
                        game.denied(clicked);
                    } else {
                        chosen.add(id);
                    }
                }
                mixer(clicked, hunter, chosen);
            });
        }
        List<String> chances = new ArrayList<>();
        chances.add("<gray>Wrzuć od <white>" + Mixer.MIN_ANIMALS + "</white> do <white>" + Mixer.MAX_ANIMALS
                + "</white> zwierząt. Wyjdzie jedno nowe.");
        chances.add("<gray>Liczy się, ile razem zarabiały:");
        for (Mixer.Outcome outcome : Mixer.Outcome.values()) {
            chances.add("<white>" + outcome.percent() + "% " + Text.paint(outcome.color(), outcome.displayName())
                    + " <gray>(" + Menus.decimal(outcome.minFactor()) + "–" + Menus.decimal(outcome.maxFactor())
                    + "× tej sumy)");
        }
        chances.add("<gray>Wrzucone zwierzęta przepadają.");
        menu.set(45, Menus.icon(Material.PAPER, "<yellow>Jak to działa?", chances));
        menu.set(
                47,
                Menus.icon(Material.BUCKET, "<gray>Wyjmij wszystkie", List.of()),
                (clicked, click) -> mixer(clicked, hunter, new LinkedHashSet<>()));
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
        menu.set(49, Menus.icon(Material.DRAGON_BREATH, "<light_purple><b>Mieszaj!", lore), (clicked, click) -> {
            Optional<Mixer.Result> result = hunter.mix(chosen, random);
            if (result.isEmpty()) {
                game.denied(clicked);
                mixer(clicked, hunter, chosen);
                return;
            }
            game.refreshPen(clicked, hunter);
            new Drum(clicked, hunter, result.get()).start();
        });
        menu.set(53, close(), (clicked, click) -> clicked.closeInventory());
        menu.open(player);
    }

    /** The mixer's drum: panes of the outcomes run under the pointer until the drawn one stops there. */
    private final class Drum {

        private final Player player;
        private final Hunter hunter;
        private final Mixer.Result result;
        private final Menu menu = new Menu(3, Text.text("<dark_purple><b>Mieszalnik</b> <dark_gray>• miesza..."));
        private final List<Mixer.Outcome> strip = new ArrayList<>();
        private int step;
        private boolean done;

        Drum(Player player, Hunter hunter, Mixer.Result result) {
            this.player = player;
            this.hunter = hunter;
            this.result = result;
            // The pane that ends under the pointer is the real outcome; the rest is for show.
            int landing = DRUM_STEPS + DRUM_CENTER - DRUM_ROW_START;
            for (int i = 0; i < DRUM_STEPS + 9; i++) {
                strip.add(i == landing ? result.outcome() : Mixer.rollOutcome(random));
            }
        }

        void start() {
            ItemStack pointer = Menus.icon(Material.HOPPER, "<yellow>▼", List.of());
            menu.set(DRUM_CENTER - 9, pointer);
            menu.set(DRUM_CENTER + 9, Menus.icon(Material.HOPPER, "<yellow>▲", List.of()));
            // Closing the menu early only skips the show: the animal is the hunter's already.
            menu.onClose(closer -> finish());
            draw();
            menu.open(player);
            next();
        }

        private void next() {
            // The drum slows down towards the end.
            long delay = 2 + step / 6;
            plugin.getServer().getScheduler().runTaskLater(plugin, this::turn, delay);
        }

        private void turn() {
            if (done || !player.isOnline()) {
                return;
            }
            step++;
            draw();
            player.playSound(Sound.sound(
                    Key.key("block.note_block.hat"), Sound.Source.MASTER, 0.7f, 0.7f + 1.1f * step / DRUM_STEPS));
            if (step >= DRUM_STEPS) {
                plugin.getServer().getScheduler().runTaskLater(plugin, this::finish, 12L);
            } else {
                next();
            }
        }

        private void draw() {
            for (int i = 0; i < 9; i++) {
                Mixer.Outcome outcome = strip.get(step + i);
                menu.set(
                        DRUM_ROW_START + i,
                        Menus.icon(pane(outcome), Text.paint(outcome.color(), outcome.displayName()), List.of()));
            }
        }

        private void finish() {
            if (done) {
                return;
            }
            done = true;
            Mixer.Outcome outcome = result.outcome();
            Specimen specimen = result.specimen();
            String animal = Text.paint(specimen.finish().color(), specimen.displayName());
            String headline = Text.paint(outcome.color(), "<b>" + outcome.displayName() + "</b>");
            player.sendMessage(Text.text("<light_purple>Mieszalnik:</light_purple> " + headline + " <gray>• wyszło: "
                    + animal + " <gold>(+" + Money.format(specimen.income()) + " ⛁/s)"));
            player.showTitle(Title.title(
                    Text.text(headline),
                    Text.text(animal),
                    Title.Times.times(Duration.ofMillis(100), Duration.ofMillis(2200), Duration.ofMillis(400))));
            boolean good = outcome == Mixer.Outcome.LEPIEJ || outcome == Mixer.Outcome.JACKPOT;
            player.playSound(Sound.sound(
                    Key.key(
                            outcome == Mixer.Outcome.JACKPOT
                                    ? "ui.toast.challenge_complete"
                                    : good ? "entity.player.levelup" : "block.brewing_stand.brew"),
                    Sound.Source.MASTER,
                    0.9f,
                    outcome == Mixer.Outcome.GORZEJ ? 0.7f : 1.1f));
            burst(player, Machine.MIESZALNIK, good ? Particle.TOTEM_OF_UNDYING : Particle.WITCH, good ? 90 : 40);
            if (outcome == Mixer.Outcome.JACKPOT) {
                game.announce(Text.text(
                        "<light_purple>✦</light_purple> <white><player></white> <gray>trafił(a)"
                                + " </gray><rainbow><b>JACKPOT</b></rainbow><gray> w Mieszalniku: </gray>" + animal
                                + "<gray>!",
                        Placeholder.unparsed("player", player.getName())));
            }
            if (player.isOnline() && player.getOpenInventory().getTopInventory().getHolder(false) == menu) {
                List<String> lore = new ArrayList<>();
                lore.add(headline);
                lore.add("<gold>+" + Money.format(specimen.income()) + " ⛁/s");
                lore.add("");
                lore.add("<yellow>Kliknij, aby mieszać dalej");
                menu.set(
                        DRUM_CENTER,
                        Menus.animalIcon(player.getServer(), specimen, lore),
                        (clicked, click) -> mixer(clicked, hunter, new LinkedHashSet<>()));
            }
        }
    }

    private static Material pane(Mixer.Outcome outcome) {
        return switch (outcome) {
            case GORZEJ -> Material.RED_STAINED_GLASS_PANE;
            case PODOBNIE -> Material.YELLOW_STAINED_GLASS_PANE;
            case LEPIEJ -> Material.LIME_STAINED_GLASS_PANE;
            case JACKPOT -> Material.MAGENTA_STAINED_GLASS_PANE;
        };
    }

    // ---- the forge of shine ----

    private void forge(Player player, Hunter hunter) {
        Menu menu = new Menu(6, Text.text("<gold><b>Kuźnia blasku</b> <dark_gray>• wybierz zwierzę"));
        Forge.Prices prices = shop.config().forgePrices();
        List<OwnedAnimal> animals = hunter.animals();
        for (int i = 0; i < animals.size() && i < ANIMAL_SLOTS; i++) {
            OwnedAnimal animal = animals.get(i);
            long id = animal.id();
            List<String> lore = animalLore(hunter, animal);
            lore.add("");
            Optional<Specimen> upgraded = Forge.upgraded(animal.specimen());
            if (upgraded.isEmpty()) {
                lore.add("<green>Ma już najlepsze umaszczenie.");
                menu.set(i, Menus.animalIcon(player.getServer(), animal.specimen(), lore));
                continue;
            }
            Specimen better = upgraded.get();
            lore.add("<gray>Po kuźni: " + Text.paint(better.finish().color(), better.displayName()));
            lore.add("<gray>Zarobek: <gold>+" + Money.format(better.income()) + " ⛁/s");
            lore.add("");
            lore.add("<yellow>Lewy klik: <aqua>" + Text.number(prices.of(better.finish()))
                    + " mcoin</aqua> <gray>(zawsze się udaje)");
            lore.add("<yellow>Prawy klik: " + Text.coins(Forge.coinPrice(better)) + " <gray>("
                    + Forge.COIN_CHANCE_PERCENT + "% szans)");
            menu.set(i, Menus.animalIcon(player.getServer(), animal.specimen(), lore), (clicked, click) -> {
                if (click == ClickType.RIGHT || click == ClickType.SHIFT_RIGHT) {
                    forgeWithCoins(clicked, hunter, id);
                    forge(clicked, hunter);
                } else {
                    confirmForge(clicked, hunter, id);
                }
            });
        }
        menu.set(
                45,
                Menus.icon(
                        Material.PAPER,
                        "<yellow>Jak to działa?",
                        List.of(
                                "<gray>Kuźnia podnosi umaszczenie zwierzęcia",
                                "<gray>o jeden poziom, np. Złote na Rubinowe.",
                                "<gray>Za <aqua>mcoiny</aqua> udaje się zawsze.",
                                "<gray>Za monety ⛁ jest " + Forge.COIN_CHANCE_PERCENT + "% szans;",
                                "<gray>przy porażce przepadają tylko monety.")));
        menu.set(53, close(), (clicked, click) -> clicked.closeInventory());
        menu.open(player);
    }

    private void forgeWithCoins(Player player, Hunter hunter, long id) {
        switch (hunter.forgeWithCoins(id, random)) {
            case UPGRADED -> forged(player, hunter, id);
            case FAILED -> {
                player.playSound(Sound.sound(Key.key("block.anvil.land"), Sound.Source.MASTER, 0.6f, 0.6f));
                player.sendMessage(
                        Text.text("<gold>Kuźnia blasku:</gold> <red>nie udało się.</red> <gray>Zwierzę zostaje"
                                + " takie, jak było."));
                burst(player, Machine.KUZNIA, Particle.SMOKE, 40);
            }
            case TOO_POOR -> {
                game.denied(player);
                player.sendMessage(Text.text("<red>Masz za mało monet na próbę w kuźni."));
            }
            case NOTHING -> game.denied(player);
        }
    }

    /** Mcoins are real money, so one more click before they go. */
    private void confirmForge(Player player, Hunter hunter, long id) {
        Optional<Specimen> upgraded = hunter.forgeable(id);
        if (upgraded.isEmpty()) {
            forge(player, hunter);
            return;
        }
        Specimen better = upgraded.get();
        long price = shop.config().forgePrices().of(better.finish());
        Menu menu = new Menu(3, Text.text("<gold><b>Kuźnia blasku</b> <dark_gray>• na pewno?"));
        menu.set(
                13,
                Menus.animalIcon(
                        player.getServer(),
                        better,
                        List.of(
                                "<gray>Tak będzie wyglądać po kuźni.",
                                "<gold>+" + Money.format(better.income()) + " ⛁/s")));
        menu.set(
                11,
                Menus.icon(
                        Material.LIME_CONCRETE,
                        "<green><b>Tak, ulepsz",
                        List.of("<gray>Cena: <aqua>" + Text.number(price) + " mcoin")),
                (clicked, click) -> {
                    // The animal may be gone meanwhile (a trade): nothing is paid then.
                    if (hunter.forgeable(id).isPresent() && shop.pay(clicked, price)) {
                        hunter.forge(id);
                        game.saveNow(clicked);
                        forged(clicked, hunter, id);
                    }
                    forge(clicked, hunter);
                });
        menu.set(
                15,
                Menus.icon(Material.RED_CONCRETE, "<red><b>Nie, wróć", List.of()),
                (clicked, click) -> forge(clicked, hunter));
        menu.open(player);
    }

    private void forged(Player player, Hunter hunter, long id) {
        game.refreshPen(player, hunter);
        player.playSound(Sound.sound(Key.key("block.anvil.use"), Sound.Source.MASTER, 0.8f, 1.2f));
        hunter.animals().stream()
                .filter(animal -> animal.id() == id)
                .findFirst()
                .ifPresent(animal -> player.sendMessage(
                        Text.text("<gold>Kuźnia blasku:</gold> <green>udało się!</green> <gray>Teraz to "
                                + Text.paint(
                                        animal.specimen().finish().color(),
                                        animal.specimen().displayName())
                                + " <gold>(+" + Money.format(animal.specimen().income()) + " ⛁/s)")));
        burst(player, Machine.KUZNIA, Particle.FLAME, 60);
    }

    // ---- the nursery ----

    private static final int[] NURSERY_PLACES = {2, 4, 6};

    private void nursery(Player player, Hunter hunter) {
        Menu menu = new Menu(6, Text.text("<dark_green><b>Żłobek</b> <dark_gray>• zostaw zwierzę"));
        long now = System.currentTimeMillis();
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
                    nursery(clicked, hunter);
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
        List<String> help = new ArrayList<>();
        help.add("<gray>Zostaw zwierzę na kilka godzin.");
        help.add("<gray>W tym czasie nie zarabia w zagrodzie,");
        help.add("<gray>ale może wrócić o rozmiar większe:");
        for (Nursery.Stay stay : Nursery.Stay.values()) {
            help.add("<white>" + stay.hours() + " h <gray>→ <white>" + stay.growPercent() + "% szans");
        }
        help.add("<gray>Czas leci też, gdy nie ma Cię na serwerze.");
        menu.set(0, Menus.icon(Material.PAPER, "<yellow>Jak to działa?", help));
        menu.set(8, close(), (clicked, click) -> clicked.closeInventory());
        List<OwnedAnimal> animals = hunter.animals();
        for (int i = 0; i < animals.size() && i < ANIMAL_SLOTS; i++) {
            OwnedAnimal animal = animals.get(i);
            long id = animal.id();
            List<String> lore = animalLore(hunter, animal);
            lore.add("");
            Optional<Specimen> grown = Nursery.grown(animal.specimen());
            if (grown.isEmpty()) {
                lore.add("<green>Większe już nie urośnie.");
                menu.set(9 + i, Menus.animalIcon(player.getServer(), animal.specimen(), lore));
                continue;
            }
            lore.add("<gray>Może urosnąć na: "
                    + Text.paint(grown.get().finish().color(), grown.get().displayName()));
            lore.add("<yellow>Kliknij, aby zostawić w żłobku");
            menu.set(9 + i, Menus.animalIcon(player.getServer(), animal.specimen(), lore), (clicked, click) -> {
                if (hunter.nursery().size() >= hunter.nurseryPlaces()) {
                    game.denied(clicked);
                    clicked.sendMessage(Text.text("<red>W żłobku nie ma wolnego miejsca."));
                    return;
                }
                chooseStay(clicked, hunter, id);
            });
        }
        menu.open(player);
    }

    private void chooseStay(Player player, Hunter hunter, long id) {
        Menu menu = new Menu(3, Text.text("<dark_green><b>Żłobek</b> <dark_gray>• na jak długo?"));
        int[] slots = {11, 13, 15};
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
                nursery(clicked, hunter);
            });
        }
        menu.set(22, Menus.icon(Material.ARROW, "<gray>Wróć", List.of()), (clicked, click) -> nursery(clicked, hunter));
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

    private static ItemStack close() {
        return Menus.icon(Material.BARRIER, "<red>Zamknij", List.of());
    }
}
