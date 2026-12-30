package pl.mchosting.server.lowisko;

import java.util.Arrays;
import java.util.List;

/** One of the four boughs of the tree of skills. */
enum Branch {
    /** All about the bar of a fight. "Siła" on the screen is something else, see {@link Might}, and no skill gives any. */
    SILA("Walka", 0xFF8A76),
    SZCZESCIE("Szczęście", 0x7BEB80),
    ZEGLUGA("Żegluga", 0x6FC6FF),
    HANDEL("Handel", 0xFFD257);

    final String label;

    /** Its colour in texts. */
    final int colour;

    Branch(String label, int colour) {
        this.label = label;
        this.colour = colour;
    }

    /** Its skills from the trunk up; the last one is the top. */
    List<Skill> skills() {
        return Arrays.stream(Skill.values())
                .filter(skill -> skill.branch.filter(this::equals).isPresent())
                .toList();
    }
}
