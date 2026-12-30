package pl.mchosting.server.lowisko;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

/**
 * The tree of skills: a coral that grows out of the head of the player and gets its colours back with everything they
 * learn (painted by resourcepack/lowisko_skills.py). One click on a skill shows what it does, a second one learns it.
 */
final class SkillWindow extends Window {

    /** The upper edge and the left edge of the whole coral. */
    private static final int TOP = 30;

    private static final int LEFT = 7;

    /** Sizes of the pictures that lie on a skill, and how far below its middle the dots begin. */
    private static final int MEDAL = 22;

    private static final int PEAK = 30;
    private static final int SIGN = 16;
    private static final int DOTS = 5;
    private static final int FLASH = 36;

    private static final int HEAD = 49;

    /** Signs of what is not learned yet: next, and still closed. */
    private static final int READY = 0xDCEBF5;

    private static final int ASLEEP = 0x5F7F92;

    private static final int[] LINES = {146, 156, 166, 176};

    /** Ticks the light on a new step stays. */
    private static final int LIGHT = 6;

    private final Skill chosen;
    private final boolean fresh;
    private final Window before;

    SkillWindow(LowiskoPlugin game, Player player, Journal journal, Skill wanted, Window before) {
        this(game, player, journal, wanted, before, false);
    }

    /** @param fresh the chosen skill was learned just now */
    private SkillWindow(
            LowiskoPlugin game, Player player, Journal journal, Skill wanted, Window before, boolean fresh) {
        super(game, player, journal);
        this.chosen = wanted == null ? next(journal) : wanted;
        this.before = before;
        this.fresh = fresh;
    }

    /** The first skill that can be learned now. */
    static Skill next(Journal journal) {
        for (Skill skill : Skill.values()) {
            if (Skills.open(journal, skill) && !Skills.full(journal, skill)) {
                return skill;
            }
        }
        return Skill.KORONA;
    }

    @Override
    Window back() {
        return before;
    }

    @Override
    String name() {
        return "Drzewko postaci";
    }

    @Override
    String under() {
        return under(journal);
    }

    static String under(Journal journal) {
        int points = Skills.points(journal);
        if (Skills.spent(journal) == Skills.ALL) {
            return "Umiesz już wszystko!";
        }
        return points == 0
                ? "Następny punkt za " + left(journal) + " XP"
                : points + " " + Words.form(points, "punkt", "punkty", "punktów") + " do wydania";
    }

    /** No shells here. */
    @Override
    String numbers() {
        return "";
    }

    @Override
    void corner(WindowArt art) {
        corner(art, journal);
    }

    static void corner(WindowArt art, Journal journal) {
        art.picture("punkty", 7, 112)
                .right(WindowArt.Size.M, 11, 164, String.valueOf(Skills.points(journal)), WindowArt.GOLD);
    }

    @Override
    void paint(WindowArt art) {
        paint(art, journal, chosen, fresh);
    }

    /** Where a skill lies in the window: every branch climbs in a zigzag, the crown is in the middle on top. */
    static int slot(Skill skill) {
        if (skill.branch.isEmpty()) {
            return 9 + 4;
        }
        Branch branch = skill.branch.get();
        int step = branch.skills().indexOf(skill);
        int column = 2 * branch.ordinal() + 1;
        if (step % 2 == 1) {
            column += branch.ordinal() < 2 ? -1 : 1;
        }
        return (4 - step) * 9 + column;
    }

    static void paint(WindowArt art, Journal journal, Skill chosen, boolean fresh) {
        art.picture("koral", TOP, LEFT);
        int peaks = 0;
        for (Branch branch : Branch.values()) {
            List<Skill> skills = branch.skills();
            for (int step = 0; step < skills.size(); step++) {
                if (journal.can(skills.get(step))) {
                    art.picture("galaz_" + id(branch) + "_" + (step + 1), TOP, LEFT);
                }
            }
            peaks += journal.can(skills.getLast()) ? 1 : 0;
        }
        if (peaks > 0) {
            art.picture("galaz_pien_" + peaks, TOP, LEFT);
        }
        art.picture("glowa", 107, 79);
        art.picture("poziom", 107, 25);
        art.text(WindowArt.Size.S, 110, 29, "Poziom " + Practice.level(journal.practice), WindowArt.WHITE);
        art.bar("pasek", 119, 29, (int) (Practice.share(journal.practice) * 46), 0x7BEB80);
        art.picture(button(journal, chosen), 107, 97);
        art.middle(WindowArt.Size.M, 113, 133, word(journal, chosen), WindowArt.WHITE);
        for (Skill skill : Skill.values()) {
            medal(art, journal, skill, skill == chosen, fresh && skill == chosen);
        }
        art.picture("notatka", 128, 7);
        describe(art, journal, chosen);
    }

    private static void medal(WindowArt art, Journal journal, Skill skill, boolean chosen, boolean fresh) {
        int slot = slot(skill);
        double x = 16 + 18 * (slot % 9);
        int y = 26 + 18 * (slot / 9);
        String look = skill.branch.map(SkillWindow::id).orElse("korona");
        int level = journal.level(skill);
        boolean open = Skills.open(journal, skill);
        if (fresh) {
            art.picture("blysk", y - FLASH / 2, x - FLASH / 2.0, colour(skill));
        }
        if (skill.top()) {
            String state = level > 0 ? "mam_" + look : open ? "otwarty_" + look : "zamkniety";
            art.picture("szczyt_" + state, y - PEAK / 2, x - PEAK / 2.0);
        } else {
            String state = level == skill.most()
                    ? "pelny_" + look
                    : level > 0 ? "mam_" + look : open ? "otwarty_" + look : "zamkniety";
            art.picture("medal_" + state, y - MEDAL / 2, x - MEDAL / 2.0);
        }
        if (chosen) {
            int size = skill.top() ? PEAK : MEDAL;
            art.picture(skill.top() ? "wybor_szczyt" : "wybor", y - size / 2, x - size / 2.0);
        }
        art.picture(
                "umie_" + skill.id(),
                y - SIGN / 2,
                x - SIGN / 2.0,
                level > 0 ? WindowArt.WHITE : open ? READY : ASLEEP);
        for (int dot = 0; skill.most() > 1 && dot < skill.most(); dot++) {
            art.picture(dot < level ? "kropka_tak" : "kropka_nie", y + DOTS, x - 2 * skill.most() + 4 * dot - 0.5);
        }
        if (open && level < skill.most() && Skills.points(journal) > 0) {
            art.picture("plus", y - 10, x + 3);
        }
    }

    private static String button(Journal journal, Skill skill) {
        if (Skills.full(journal, skill)) {
            return "cztery_zloty";
        }
        return Skills.open(journal, skill) && Skills.points(journal) > 0 ? "cztery_zielony" : "cztery_szary";
    }

    static String word(Journal journal, Skill skill) {
        if (Skills.full(journal, skill)) {
            return "Umiesz!";
        }
        if (!Skills.open(journal, skill)) {
            return "Zamknięte";
        }
        if (Skills.points(journal) == 0) {
            return "Brak punktu";
        }
        return journal.can(skill) ? "Ulepsz" : "Naucz się";
    }

    private static void describe(WindowArt art, Journal journal, Skill skill) {
        art.text(WindowArt.Size.M, 133, 13, skill.label, colour(skill));
        if (skill.most() > 1) {
            art.right(WindowArt.Size.M, 133, 163, journal.level(skill) + "/" + skill.most(), WindowArt.WHITE);
        }
        List<String> words = WindowArt.lines(WindowArt.Size.S, skill.words, 150);
        for (int i = 0; i < words.size(); i++) {
            art.text(WindowArt.Size.S, LINES[i], 13, words.get(i), WindowArt.WHITE);
        }
        List<Note> notes = notes(journal, skill);
        for (int i = 0; i < notes.size(); i++) {
            Note note = notes.get(i);
            art.text(WindowArt.Size.S, LINES[LINES.length - notes.size() + i], 13, note.words, note.colour);
        }
        skill.branch.ifPresent(
                branch -> art.right(WindowArt.Size.S, LINES[LINES.length - 1], 163, branch.label, branch.colour));
    }

    /** A line below the words of a skill. */
    record Note(String words, int colour) {}

    /** What the skill gives now and next, or what is missing for it; at most two lines. */
    static List<Note> notes(Journal journal, Skill skill) {
        List<Note> notes = new ArrayList<>();
        int level = journal.level(skill);
        boolean open = Skills.open(journal, skill);
        if (level > 0 && skill.most() > 1) {
            notes.add(new Note("Teraz: " + skill.effect(level), WindowArt.GREEN));
        }
        if (level < skill.most() && skill.most() > 1) {
            notes.add(new Note(
                    (level > 0 ? "Po ulepszeniu: " : "Dostaniesz: ") + skill.effect(level + 1), WindowArt.SOFT));
        }
        if (!open) {
            notes.add(new Note(condition(journal, skill), WindowArt.RED));
        } else if (level == 0 && Skills.points(journal) == 0) {
            notes.add(new Note("Następny punkt za " + left(journal) + " XP.", WindowArt.RED));
        } else if (level == skill.most() && skill.most() == 1) {
            notes.add(new Note("Umiesz to!", WindowArt.GREEN));
        }
        return notes;
    }

    private static String condition(Journal journal, Skill skill) {
        if (skill.branch.isEmpty()) {
            return "Najpierw zdobądź cztery szczyty.";
        }
        return skill.top()
                ? "Najpierw cała gałąź: " + skill.branch.get().label + "."
                : "Najpierw: " + Skills.missing(journal, skill).getFirst().label + ".";
    }

    private static String left(Journal journal) {
        int level = Practice.level(journal.practice);
        return Market.number(Practice.begins(level + 1) - journal.practice);
    }

    static int colour(Skill skill) {
        return skill.branch.map(branch -> branch.colour).orElse(0x8FF0DC);
    }

    private static String id(Branch branch) {
        return branch.name().toLowerCase(Locale.ROOT);
    }

    @Override
    void fill() {
        for (Skill skill : Skill.values()) {
            put(slot(skill), thing(skill), () -> press(skill, skill == chosen));
        }
        put(HEAD, head(), null);
        List<String> about = about();
        for (int slot = 46; slot <= 48; slot++) {
            if (pictures || slot == 47) {
                put(
                        slot,
                        icon(
                                "gui/blank",
                                Material.EXPERIENCE_BOTTLE,
                                "<#7beb80><b>Poziom " + Practice.level(journal.practice),
                                about),
                        null);
            }
        }
        button(
                50,
                53,
                Skills.full(journal, chosen) ? Material.GOLD_INGOT : Material.LIME_DYE,
                String.format("<#%06x><b>%s", colour(chosen), word(journal, chosen)),
                List.of("<gray>" + chosen.label),
                () -> press(chosen, true));
    }

    private ItemStack thing(Skill skill) {
        int level = journal.level(skill);
        List<String> lore = new ArrayList<>();
        WindowArt.lines(WindowArt.Size.S, skill.words, 130).forEach(line -> lore.add("<gray>" + line));
        notes(journal, skill).forEach(note -> lore.add(String.format("<#%06x>%s", note.colour, note.words)));
        if (Skills.open(journal, skill) && !Skills.full(journal, skill) && Skills.points(journal) > 0) {
            lore.add("");
            lore.add(
                    skill == chosen
                            ? "<#8df07e><b>Kliknij, a się tego nauczysz"
                            : "<yellow>Kliknij, żeby zobaczyć więcej");
        }
        Material plain = level > 0
                ? Material.LIME_DYE
                : Skills.open(journal, skill) ? Material.LIGHT_BLUE_DYE : Material.GRAY_DYE;
        return icon(
                "gui/blank",
                plain,
                String.format("<#%06x><b>%s", colour(skill), skill.label)
                        + (skill.most() > 1 ? "</b> <white>" + level + "/" + skill.most() : ""),
                lore);
    }

    private List<String> about() {
        int level = Practice.level(journal.practice);
        return List.of(
                "<gray>Do następnego poziomu: <white>" + left(journal) + " XP",
                "<gray>Nauczone: <white>" + Skills.spent(journal) + " z " + Skills.ALL,
                "",
                "<gray>XP dostajesz za ryby, nowe gatunki,",
                "<gray>idealne hole, odkryte miejsca i wielkie ryby.",
                level > Skills.ALL ? "<#ffc93c>Masz punkty na całe drzewko!" : "<yellow>Każdy poziom to jeden punkt.");
    }

    /** The tree grows out of it: the head of the player. */
    private ItemStack head() {
        ItemStack head = ItemStack.of(Material.PLAYER_HEAD);
        head.editMeta(SkullMeta.class, meta -> {
            meta.setPlayerProfile(player.getPlayerProfile());
            meta.customName(Component.text(player.getName(), TextColor.color(0x8FF0DC), TextDecoration.BOLD)
                    .decoration(TextDecoration.ITALIC, false));
            meta.lore(about().stream().map(Texts::item).collect(Collectors.toList()));
        });
        return head;
    }

    private void press(Skill skill, boolean again) {
        if (!again) {
            sound(Sound.UI_BUTTON_CLICK, 1.2f);
            new SkillWindow(game, player, journal, skill, before).open();
            return;
        }
        if (Skills.learn(journal, skill) != Skills.Answer.DONE) {
            sound(Skills.full(journal, skill) ? Sound.UI_BUTTON_CLICK : Sound.BLOCK_NOTE_BLOCK_BASS, 0.8f);
            return;
        }
        game.save(player);
        sound(skill.top() ? Sound.UI_TOAST_CHALLENGE_COMPLETE : Sound.ENTITY_PLAYER_LEVELUP, 1.3f);
        SkillWindow bright = new SkillWindow(game, player, journal, skill, before, true);
        bright.open();
        game.getServer()
                .getScheduler()
                .runTaskLater(
                        game,
                        () -> {
                            // Only if the player still looks at it.
                            if (player.getOpenInventory().getTopInventory().getHolder(false) == bright) {
                                new SkillWindow(game, player, journal, skill, before).follow(bright);
                            }
                        },
                        LIGHT);
    }
}
